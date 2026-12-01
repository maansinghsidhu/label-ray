package io.appfactory.labelray.platform

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.labelray.BuildConfig
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private val Context.playAccountStore by preferencesDataStore(
    name = "play_google_account",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Google Play flavor account repository combining Android Credential Manager + Google Identity
 * + Firebase Auth & Firestore profile sync.
 *
 * Resolves the Google OAuth Web Client ID from [BuildConfig.GOOGLE_WEB_CLIENT_ID] or
 * Firebase's generated `default_web_client_id` string resource (`src/play/google-services.json`).
 * Falls back cleanly to [AuthProviderMode.PLAY_LOCAL_PREVIEW] when running under Robolectric,
 * without an Activity host, or when OAuth/Firebase configuration is absent.
 */
class PlayGoogleAccountAuthRepository(
    private val context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : AccountAuthRepository {
    private val userIdKey = stringPreferencesKey("user_id")
    private val nameKey = stringPreferencesKey("display_name")
    private val emailKey = stringPreferencesKey("email")
    private val photoKey = stringPreferencesKey("photo_url")
    private val previewKey = booleanPreferencesKey("is_preview")
    private val syncedAtKey = longPreferencesKey("synced_at")

    private val isRobolectric: Boolean = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    private val initConfigDeferred = CompletableDeferred<Pair<String, Boolean>>()
    private val storeMutex = Mutex()
    private val writeVersion = AtomicLong(0L)

    private val _state =
        MutableStateFlow(
            AccountAuthState(
                providerMode = AuthProviderMode.PLAY_LOCAL_PREVIEW,
                supportsGoogleSignIn = true,
            ),
        )
    override val state: StateFlow<AccountAuthState> = _state.asStateFlow()

    init {
        scope.launch(Dispatchers.IO) {
            val webClientId = resolveWebClientId(context)
            val hasLive =
                !isRobolectric &&
                    webClientId.isNotBlank() &&
                    ensureFirebaseInitialized(context)
            initConfigDeferred.complete(webClientId to hasLive)
            _state.value =
                _state.value.copy(
                    providerMode =
                    if (hasLive) {
                        AuthProviderMode.PLAY_CREDENTIAL_MANAGER_LIVE
                    } else {
                        AuthProviderMode.PLAY_LOCAL_PREVIEW
                    },
                )
            restoreSession()
        }
    }

    override suspend fun signInWithGoogle(
        activityContext: Context,
        previewName: String,
        previewEmail: String,
    ): AuthResult {
        _state.value = _state.value.copy(isSigningIn = true, statusMessage = null)
        return try {
            val (webClientId, hasLiveFirebaseAndClient) = initConfigDeferred.await()
            val canUseLive =
                hasLiveFirebaseAndClient &&
                    activityContext is Activity
            if (!canUseLive) {
                signInLocalPreview(previewName, previewEmail)
            } else {
                signInLiveCredentialManager(activityContext, webClientId)
            }
        } finally {
            if (_state.value.isSigningIn) {
                _state.value = _state.value.copy(isSigningIn = false)
            }
        }
    }

    override suspend fun signInLocalProfile(
        displayName: String,
        email: String?,
    ): AuthResult = signInLocalPreview(
        previewName = displayName,
        previewEmail = email ?: "shopper.preview@gmail.com",
    )

    override suspend fun syncProfiles(profiles: List<FamilyMemberProfile>): Result<Int> {
        val current = _state.value.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        _state.value = _state.value.copy(isSyncing = true)
        val now = System.currentTimeMillis()
        return try {
            val (_, hasLiveFirebaseAndClient) = initConfigDeferred.await()
            if (hasLiveFirebaseAndClient && !current.isPreviewAccount) {
                syncProfilesFirestore(current, profiles, now)
            } else {
                persistSyncedTimestamp(now)
                _state.value =
                    _state.value.copy(
                        isSyncing = false,
                        currentUser = current.copy(lastSyncedEpochMs = now),
                        statusMessage = "Synced ${profiles.size} profile(s) in Google + Firebase Preview mode.",
                    )
                Result.success(profiles.size)
            }
        } finally {
            if (_state.value.isSyncing) {
                _state.value = _state.value.copy(isSyncing = false)
            }
        }
    }

    private fun tenantAuth(): FirebaseAuth = FirebaseAuth.getInstance().apply {
        val configuredTenantId = BuildConfig.FIREBASE_TENANT_ID.trim()
        if (configuredTenantId.isNotEmpty() && tenantId != configuredTenantId) {
            setTenantId(configuredTenantId)
        }
    }

    private fun tenantFirestore(): FirebaseFirestore {
        val databaseId = BuildConfig.FIRESTORE_DATABASE_ID.trim()
        return if (databaseId.isNotEmpty()) {
            FirebaseFirestore.getInstance(FirebaseApp.getInstance(), databaseId)
        } else {
            FirebaseFirestore.getInstance()
        }
    }

    private suspend fun syncProfilesFirestore(
        current: AccountProfile,
        profiles: List<FamilyMemberProfile>,
        now: Long,
    ): Result<Int> = try {
        val firestore = tenantFirestore()
        val batch = firestore.batch()
        val col = firestore.collection("users").document(current.id).collection("profiles")
        for (profile in profiles) {
            val doc = col.document(profile.id.toString())
            batch.set(
                doc,
                mapOf(
                    "name" to profile.name,
                    "presets" to profile.presets.map { it.id },
                    "customAvoid" to profile.customAvoidTerms,
                    "isActive" to profile.isActive,
                    "updatedAt" to now,
                ),
            )
        }
        batch.commit().awaitTask()
        persistSyncedTimestamp(now)
        _state.value =
            _state.value.copy(
                isSyncing = false,
                currentUser = current.copy(lastSyncedEpochMs = now),
                statusMessage = "Synced ${profiles.size} profile(s) to Firebase Firestore.",
            )
        Result.success(profiles.size)
    } catch (e: FirebaseException) {
        _state.value =
            _state.value.copy(
                isSyncing = false,
                statusMessage = "Firestore sync deferred offline: ${e.localizedMessage ?: "error"}",
            )
        Result.failure(e)
    } catch (e: IllegalStateException) {
        _state.value =
            _state.value.copy(
                isSyncing = false,
                statusMessage = "Firestore sync unavailable: ${e.localizedMessage ?: "error"}",
            )
        Result.failure(e)
    }

    override suspend fun signOut() {
        val targetVersion = writeVersion.incrementAndGet()
        runCatching {
            if (!isRobolectric && FirebaseApp.getApps(context).isNotEmpty()) {
                tenantAuth().signOut()
            }
        }
        runCatching {
            if (!isRobolectric) {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                context.playAccountStore.edit { it.clear() }
            }
        }
        if (writeVersion.get() == targetVersion) {
            _state.value =
                _state.value.copy(
                    currentUser = null,
                    isSigningIn = false,
                    isSyncing = false,
                    statusMessage = "Signed out of Google account.",
                )
        }
    }

    override fun clearStatusMessage() {
        _state.value = _state.value.copy(statusMessage = null)
    }

    private suspend fun signInLiveCredentialManager(
        activityContext: Context,
        webClientId: String,
    ): AuthResult {
        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val option =
                GetSignInWithGoogleOption
                    .Builder(webClientId)
                    .setNonce(hashedNonce())
                    .build()
            val request =
                GetCredentialRequest
                    .Builder()
                    .addCredentialOption(option)
                    .build()
            val response = credentialManager.getCredential(activityContext, request)
            val custom = response.credential as? CustomCredential
            if (custom?.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                _state.value =
                    _state.value.copy(
                        isSigningIn = false,
                        statusMessage = "Unsupported credential type returned.",
                    )
                return AuthResult.Error("Unsupported credential type")
            }

            val googleCred = GoogleIdTokenCredential.createFrom(custom.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = tenantAuth().signInWithCredential(firebaseCred).awaitTask()
            val fbUser = authResult.user
            val displayName = fbUser?.displayName ?: googleCred.displayName ?: "Google Shopper"
            val email = fbUser?.email ?: googleCred.id
            val profile =
                AccountProfile(
                    id = fbUser?.uid ?: googleCred.id,
                    displayName = displayName,
                    email = email,
                    avatarInitials = computeInitials(displayName),
                    photoUrl = (fbUser?.photoUrl ?: googleCred.profilePictureUri)?.toString(),
                    isPreviewAccount = false,
                    lastSyncedEpochMs = System.currentTimeMillis(),
                )
            saveSession(profile)
            _state.value =
                _state.value.copy(
                    currentUser = profile,
                    isSigningIn = false,
                    statusMessage = "Signed in with Google + Firebase Auth.",
                )
            AuthResult.Success(profile)
        } catch (_: GetCredentialCancellationException) {
            _state.value =
                _state.value.copy(
                    isSigningIn = false,
                    statusMessage = "Google Sign-In cancelled.",
                )
            AuthResult.Cancelled
        } catch (e: GoogleIdTokenParsingException) {
            val msg = "Invalid Google ID token: ${e.localizedMessage ?: "parse error"}"
            _state.value = _state.value.copy(isSigningIn = false, statusMessage = msg)
            AuthResult.Error(msg)
        } catch (e: GetCredentialException) {
            val msg = e.localizedMessage ?: "Credential Manager sign-in failed"
            _state.value = _state.value.copy(isSigningIn = false, statusMessage = msg)
            AuthResult.Error(msg)
        } catch (e: FirebaseException) {
            val msg = e.localizedMessage ?: "Firebase Google auth failed"
            _state.value = _state.value.copy(isSigningIn = false, statusMessage = msg)
            AuthResult.Error(msg)
        } catch (e: IllegalStateException) {
            val msg = e.localizedMessage ?: "Credential or Firebase configuration unavailable"
            _state.value = _state.value.copy(isSigningIn = false, statusMessage = msg)
            AuthResult.Error(msg)
        }
    }

    private suspend fun signInLocalPreview(
        previewName: String,
        previewEmail: String,
    ): AuthResult {
        val cleanName = previewName.trim().ifEmpty { "Alex Rivera" }
        val cleanEmail = previewEmail.trim().ifEmpty { "alex.rivera@gmail.com" }
        val now = System.currentTimeMillis()
        val profile =
            AccountProfile(
                id = "google-preview-uid",
                displayName = cleanName,
                email = cleanEmail,
                avatarInitials = computeInitials(cleanName),
                isPreviewAccount = true,
                lastSyncedEpochMs = now,
            )
        saveSession(profile)
        _state.value =
            _state.value.copy(
                currentUser = profile,
                isSigningIn = false,
                statusMessage = "Signed in via Google + Firebase Preview (offline-ready).",
            )
        return AuthResult.Success(profile)
    }

    private suspend fun saveSession(profile: AccountProfile) {
        writeVersion.incrementAndGet()
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                context.playAccountStore.edit { prefs ->
                    prefs[userIdKey] = profile.id
                    prefs[nameKey] = profile.displayName
                    if (profile.email != null) prefs[emailKey] = profile.email else prefs.remove(emailKey)
                    if (profile.photoUrl != null) prefs[photoKey] = profile.photoUrl else prefs.remove(photoKey)
                    prefs[previewKey] = profile.isPreviewAccount
                    if (profile.lastSyncedEpochMs != null) prefs[syncedAtKey] = profile.lastSyncedEpochMs
                }
            }
        }
    }

    private suspend fun persistSyncedTimestamp(epochMs: Long) {
        writeVersion.incrementAndGet()
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                context.playAccountStore.edit { it[syncedAtKey] = epochMs }
            }
        }
    }

    private suspend fun restoreSession() {
        val versionBefore = writeVersion.get()
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                if (writeVersion.get() != versionBefore) return@withLock
                val prefs =
                    try {
                        context.playAccountStore.data.first()
                    } catch (_: IOException) {
                        return@withLock
                    }
                if (writeVersion.get() != versionBefore) return@withLock
                val name = prefs[nameKey] ?: return@withLock
                val id = prefs[userIdKey] ?: return@withLock
                if (writeVersion.get() == versionBefore) {
                    _state.value =
                        _state.value.copy(
                            currentUser =
                            AccountProfile(
                                id = id,
                                displayName = name,
                                email = prefs[emailKey],
                                avatarInitials = computeInitials(name),
                                photoUrl = prefs[photoKey],
                                isPreviewAccount = prefs[previewKey] ?: true,
                                lastSyncedEpochMs = prefs[syncedAtKey],
                            ),
                        )
                }
            }
        }
    }

    private fun hashedNonce(): String {
        val raw = UUID.randomUUID().toString()
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private companion object {
        fun resolveWebClientId(context: Context): String {
            if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) {
                return BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
            }
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            return if (resId != 0) context.getString(resId).trim() else ""
        }

        fun ensureFirebaseInitialized(context: Context): Boolean = runCatching {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        }.getOrDefault(false)
    }
}

internal suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exc ->
        if (cont.isActive) cont.resumeWithException(exc)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}
