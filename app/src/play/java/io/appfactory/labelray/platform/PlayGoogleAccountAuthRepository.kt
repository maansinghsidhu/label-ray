package io.appfactory.labelray.platform

import android.content.Context
import com.google.firebase.FirebaseException
import io.appfactory.labelray.R
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Google Play flavor account repository combining Android Credential Manager + Google Identity
 * + tenant-isolated Firebase Auth (`label-ray-6znuw`) + named Firestore (`label-ray`).
 */
class PlayGoogleAccountAuthRepository(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : AccountAuthRepository {
    private val appContext = context.applicationContext ?: context
    private val store = PlayAccountStoreHelper(appContext)
    private val initConfigDeferred = CompletableDeferred<PlayCloudRuntimeConfig>()

    private val _state =
        MutableStateFlow(
            AccountAuthState(
                providerMode = AuthProviderMode.PLAY_LOCAL_PREVIEW,
                supportsGoogleSignIn = true,
                supportsEmailAuth = true,
                isLiveCloudConfigured = false,
            ),
        )
    override val state: StateFlow<AccountAuthState> = _state.asStateFlow()

    init {
        scope.launch(Dispatchers.IO) {
            val webClientId = PlayFirebaseEnv.resolveWebClientId(appContext)
            val hasLiveFirebase = PlayFirebaseEnv.isLiveFirebaseReady(appContext)
            val config =
                PlayCloudRuntimeConfig(
                    webClientId = webClientId,
                    hasLiveFirebase = hasLiveFirebase,
                    hasLiveGoogle = hasLiveFirebase && webClientId.isNotBlank(),
                )
            initConfigDeferred.complete(config)
            _state.value =
                _state.value.copy(
                    providerMode =
                    if (hasLiveFirebase) {
                        AuthProviderMode.PLAY_CREDENTIAL_MANAGER_LIVE
                    } else {
                        AuthProviderMode.PLAY_LOCAL_PREVIEW
                    },
                    isLiveCloudConfigured = hasLiveFirebase,
                )
            val restored = store.restoreProfile(hasLiveFirebase)
            if (restored != null && store.writeVersion.get() == restored.first) {
                _state.value = _state.value.copy(currentUser = restored.second)
            }
        }
    }

    private fun str(
        resId: Int,
        vararg args: Any,
    ): String {
        val ctx = AppLocaleManager.localizedContext(appContext)
        return if (args.isEmpty()) ctx.getString(resId) else ctx.getString(resId, *args)
    }

    override suspend fun signInWithGoogle(
        activityContext: Context,
        previewName: String,
        previewEmail: String,
    ): AuthResult {
        _state.value = _state.value.copy(isSigningIn = true, statusMessage = null)
        return try {
            val config = initConfigDeferred.await()
            val activity = PlayFirebaseEnv.unwrapActivity(activityContext)
            if (!config.hasLiveGoogle || activity == null) {
                val profile = activateLocalPreviewProfile(previewName, previewEmail, AuthProvider.GOOGLE, store)
                _state.value =
                    _state.value.copy(
                        currentUser = profile,
                        isSigningIn = false,
                        statusMessage = str(R.string.auth_msg_play_local_signin),
                    )
                AuthResult.Success(profile)
            } else {
                signInGoogleLive(activity, config.webClientId, store) { transform ->
                    _state.value = _state.value.transform()
                }
            }
        } finally {
            if (_state.value.isSigningIn) {
                _state.value = _state.value.copy(isSigningIn = false)
            }
        }
    }

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): AuthResult = executeEmailAuth(
        request = PlayEmailAuthRequest(email.trim(), password, isCreate = false, cleanName = ""),
        deps =
        EmailAuthDeps(
            appContext = appContext,
            initConfigDeferred = initConfigDeferred,
            store = store,
            updateState = { transform -> _state.value = _state.value.transform() },
            isCurrentlySigningIn = { _state.value.isSigningIn },
        ),
    )

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): AuthResult = executeEmailAuth(
        request =
        PlayEmailAuthRequest(
            email = email.trim(),
            password = password,
            isCreate = true,
            cleanName = displayName.trim().take(64),
        ),
        deps =
        EmailAuthDeps(
            appContext = appContext,
            initConfigDeferred = initConfigDeferred,
            store = store,
            updateState = { transform -> _state.value = _state.value.transform() },
            isCurrentlySigningIn = { _state.value.isSigningIn },
        ),
    )

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        if (!PlayFirebaseEnv.EMAIL_PATTERN.matches(cleanEmail)) {
            val msg = str(R.string.auth_error_invalid_email)
            _state.value = _state.value.copy(statusMessage = msg)
            return Result.failure(IllegalArgumentException(msg))
        }
        return try {
            val config = initConfigDeferred.await()
            if (!config.hasLiveFirebase) {
                _state.value = _state.value.copy(statusMessage = str(R.string.auth_msg_play_reset_requires_cloud))
                Result.success(Unit)
            } else {
                PlayFirebaseEnv.tenantAuth().sendPasswordResetEmail(cleanEmail).awaitTask()
                _state.value = _state.value.copy(statusMessage = str(R.string.auth_msg_play_reset_sent, cleanEmail))
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseException) {
            val friendly = PlayAuthErrorMapper.map(e)
            _state.value = _state.value.copy(statusMessage = friendly)
            Result.failure(IllegalStateException(friendly, e))
        } catch (e: IllegalStateException) {
            val friendly = PlayAuthErrorMapper.map(e)
            _state.value = _state.value.copy(statusMessage = friendly)
            Result.failure(IllegalStateException(friendly, e))
        }
    }

    override suspend fun signInLocalProfile(
        displayName: String,
        email: String?,
    ): AuthResult {
        val profile =
            activateLocalPreviewProfile(
                previewName = displayName,
                previewEmail = email ?: "alex.rivera@gmail.com",
                provider = AuthProvider.GOOGLE,
                store = store,
            )
        _state.value =
            _state.value.copy(
                currentUser = profile,
                isSigningIn = false,
                statusMessage = str(R.string.auth_msg_play_local_signin),
            )
        return AuthResult.Success(profile)
    }

    override suspend fun reauthenticate(method: ReauthMethod): Result<Unit> {
        val config = initConfigDeferred.await()
        return reauthenticatePlayAccount(method, config, store)
    }

    override suspend fun syncProfiles(profiles: List<FamilyMemberProfile>): Result<Int> {
        val current =
            _state.value.currentUser
                ?: return Result.failure(IllegalStateException(str(R.string.auth_msg_play_sign_in_to_sync)))
        _state.value = _state.value.copy(isSyncing = true)
        val now = System.currentTimeMillis()
        return try {
            val config = initConfigDeferred.await()
            if (config.hasLiveFirebase && !current.isPreviewAccount) {
                val res = executeLiveProfileSync(current, profiles, now, store)
                res.onSuccess { count ->
                    _state.value =
                        _state.value.copy(
                            isSyncing = false,
                            currentUser = current.copy(lastSyncedEpochMs = now, lastSyncedProfileCount = count),
                            statusMessage = str(R.string.auth_msg_play_synced_cloud, count),
                        )
                }.onFailure { err ->
                    _state.value =
                        _state.value.copy(
                            isSyncing = false,
                            statusMessage = err.message ?: "Cloud sync couldn't complete right now.",
                        )
                }
                res
            } else {
                store.persistSyncedMetadata(now, profiles.size)
                _state.value =
                    _state.value.copy(
                        isSyncing = false,
                        currentUser = current.copy(lastSyncedEpochMs = now, lastSyncedProfileCount = profiles.size),
                        statusMessage = str(R.string.auth_msg_play_synced_preview, profiles.size),
                    )
                Result.success(profiles.size)
            }
        } finally {
            if (_state.value.isSyncing) {
                _state.value = _state.value.copy(isSyncing = false)
            }
        }
    }

    override suspend fun signOut() {
        val targetVersion = store.writeVersion.incrementAndGet()
        clearRemoteGoogleAndFirebaseSessions(appContext)
        store.clearAll()
        if (store.writeVersion.get() == targetVersion) {
            _state.value =
                _state.value.copy(
                    currentUser = null,
                    isSigningIn = false,
                    isSyncing = false,
                    isDeletingAccount = false,
                    statusMessage = str(R.string.auth_msg_play_signed_out),
                )
        }
    }

    override suspend fun deleteAccount(): DeleteAccountResult {
        _state.value = _state.value.copy(isDeletingAccount = true, statusMessage = null)
        return try {
            val config = initConfigDeferred.await()
            if (!config.hasLiveFirebase || _state.value.currentUser?.isPreviewAccount == true) {
                if (_state.value.currentUser == null) {
                    DeleteAccountResult.Failure(str(R.string.auth_msg_play_no_account))
                } else {
                    val targetVersion = store.writeVersion.incrementAndGet()
                    store.clearAll()
                    if (store.writeVersion.get() == targetVersion) {
                        _state.value =
                            _state.value.copy(
                                currentUser = null,
                                isDeletingAccount = false,
                                statusMessage = str(R.string.auth_msg_play_account_deleted),
                            )
                    }
                    DeleteAccountResult.Success
                }
            } else {
                deleteLiveFirebaseAccount(appContext, store) {
                    _state.value =
                        _state.value.copy(
                            currentUser = null,
                            isDeletingAccount = false,
                            statusMessage = str(R.string.auth_msg_play_cloud_deleted),
                        )
                }
            }
        } finally {
            if (_state.value.isDeletingAccount) {
                _state.value = _state.value.copy(isDeletingAccount = false)
            }
        }
    }

    override fun clearStatusMessage() {
        _state.value = _state.value.copy(statusMessage = null)
    }
}

private data class EmailAuthDeps(
    val appContext: Context,
    val initConfigDeferred: CompletableDeferred<PlayCloudRuntimeConfig>,
    val store: PlayAccountStoreHelper,
    val updateState: (AccountAuthState.() -> AccountAuthState) -> Unit,
    val isCurrentlySigningIn: () -> Boolean,
)

private suspend fun executeEmailAuth(
    request: PlayEmailAuthRequest,
    deps: EmailAuthDeps,
): AuthResult {
    val error = validateEmailPassword(request.email, request.password, requireStrongLength = request.isCreate)
    if (error != null) {
        deps.updateState { copy(statusMessage = error) }
        return AuthResult.Error(error)
    }
    deps.updateState { copy(isSigningIn = true, statusMessage = null) }
    return try {
        val config = deps.initConfigDeferred.await()
        if (!config.hasLiveFirebase) {
            val fallback =
                request.cleanName.ifBlank { request.email.substringBefore("@").ifBlank { "LabelRay Member" } }
            val profile = activateLocalPreviewProfile(fallback, request.email, AuthProvider.EMAIL, deps.store)
            val localMsg =
                AppLocaleManager.localizedContext(deps.appContext).getString(R.string.auth_msg_play_local_signin)
            deps.updateState {
                copy(
                    currentUser = profile,
                    isSigningIn = false,
                    statusMessage = localMsg,
                )
            }
            AuthResult.Success(profile)
        } else {
            val (profile, msg) = performFirebaseEmailAuth(request, deps.store)
            deps.updateState { copy(currentUser = profile, isSigningIn = false, statusMessage = msg) }
            AuthResult.Success(profile)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseException) {
        val friendly = PlayAuthErrorMapper.map(e)
        deps.updateState { copy(statusMessage = friendly) }
        AuthResult.Error(friendly)
    } catch (e: IllegalStateException) {
        val friendly = PlayAuthErrorMapper.map(e)
        deps.updateState { copy(statusMessage = friendly) }
        AuthResult.Error(friendly)
    } catch (e: SecurityException) {
        val friendly = PlayAuthErrorMapper.map(e)
        deps.updateState { copy(statusMessage = friendly) }
        AuthResult.Error(friendly)
    } finally {
        if (deps.isCurrentlySigningIn()) {
            deps.updateState { copy(isSigningIn = false) }
        }
    }
}
