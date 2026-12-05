package io.appfactory.labelray.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.appfactory.labelray.R
import io.appfactory.labelray.data.preferences.AppDataStoreProvider
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.atomic.AtomicLong

/**
 * 100% open-source, zero-GMS, zero-Firebase local vault profile repository for F-Droid & GitHub FOSS builds.
 */
class FossLocalAccountRepository(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : AccountAuthRepository {
    private val appContext = context.applicationContext ?: context
    private val dataStore = AppDataStoreProvider.getPreferencesDataStore(appContext, "foss_local_account")
    private val nameKey = stringPreferencesKey("local_display_name")
    private val emailKey = stringPreferencesKey("local_note_email")
    private val syncedAtKey = longPreferencesKey("local_synced_at")
    private val syncedCountKey = intPreferencesKey("local_synced_count")
    private val storeMutex = Mutex()
    private val writeVersion = AtomicLong(0L)

    private val _state =
        MutableStateFlow(
            AccountAuthState(
                providerMode = AuthProviderMode.FOSS_LOCAL_ONLY,
                supportsGoogleSignIn = false,
                supportsEmailAuth = false,
                isLiveCloudConfigured = false,
            ),
        )
    override val state: StateFlow<AccountAuthState> = _state.asStateFlow()

    init {
        scope.launch {
            restoreSavedFossProfile(
                dataStore = dataStore,
                storeMutex = storeMutex,
                writeVersion = writeVersion,
                keys = FossAccountKeys(nameKey, emailKey, syncedAtKey, syncedCountKey),
                onRestored = { profile -> _state.value = _state.value.copy(currentUser = profile) },
            )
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
    ): AuthResult = AuthResult.Error(str(R.string.auth_msg_foss_no_google))

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): AuthResult = AuthResult.Error(str(R.string.auth_msg_foss_no_email))

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): AuthResult = AuthResult.Error(str(R.string.auth_msg_foss_no_email))

    override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.failure(
        UnsupportedOperationException(str(R.string.auth_msg_foss_no_reset)),
    )

    override suspend fun signInLocalProfile(
        displayName: String,
        email: String?,
    ): AuthResult {
        val cleanName = displayName.trim().ifEmpty { "LabelRay Member" }.take(64)
        val cleanEmail = email?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
        val now = System.currentTimeMillis()
        val targetVersion = writeVersion.incrementAndGet()
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                dataStore.edit { prefs ->
                    prefs[nameKey] = cleanName
                    if (cleanEmail != null) prefs[emailKey] = cleanEmail else prefs.remove(emailKey)
                    prefs[syncedAtKey] = now
                    prefs[syncedCountKey] = 1
                }
            }
        }
        val profile =
            AccountProfile(
                id = "foss-local",
                displayName = cleanName,
                email = cleanEmail,
                avatarInitials = computeInitials(cleanName),
                provider = AuthProvider.LOCAL_VAULT,
                isPreviewAccount = false,
                lastSyncedEpochMs = now,
                lastSyncedProfileCount = 1,
            )
        if (writeVersion.get() == targetVersion) {
            _state.value =
                _state.value.copy(
                    currentUser = profile,
                    statusMessage = str(R.string.auth_msg_foss_vault_saved),
                )
        }
        return AuthResult.Success(profile)
    }

    override suspend fun reauthenticate(method: ReauthMethod): Result<Unit> = Result.success(Unit)

    override suspend fun syncProfiles(profiles: List<FamilyMemberProfile>): Result<Int> {
        val current = _state.value.currentUser ?: return Result.success(0)
        val now = System.currentTimeMillis()
        val targetVersion = writeVersion.incrementAndGet()
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                dataStore.edit {
                    it[syncedAtKey] = now
                    it[syncedCountKey] = profiles.size
                }
            }
        }
        if (writeVersion.get() == targetVersion) {
            _state.value =
                _state.value.copy(
                    currentUser = current.copy(lastSyncedEpochMs = now, lastSyncedProfileCount = profiles.size),
                    statusMessage = str(R.string.auth_msg_foss_synced, profiles.size),
                )
        }
        return Result.success(profiles.size)
    }

    override suspend fun signOut() {
        val targetVersion = writeVersion.incrementAndGet()
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                dataStore.edit { it.clear() }
            }
        }
        if (writeVersion.get() == targetVersion) {
            _state.value =
                _state.value.copy(
                    currentUser = null,
                    statusMessage = str(R.string.auth_msg_foss_signed_out),
                )
        }
    }

    override suspend fun deleteAccount(): DeleteAccountResult {
        val targetVersion = writeVersion.incrementAndGet()
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                dataStore.edit { it.clear() }
            }
        }
        if (writeVersion.get() == targetVersion) {
            _state.value =
                _state.value.copy(
                    currentUser = null,
                    statusMessage = str(R.string.auth_msg_foss_deleted),
                )
        }
        return DeleteAccountResult.Success
    }

    override fun clearStatusMessage() {
        _state.value = _state.value.copy(statusMessage = null)
    }
}

private data class FossAccountKeys(
    val nameKey: Preferences.Key<String>,
    val emailKey: Preferences.Key<String>,
    val syncedAtKey: Preferences.Key<Long>,
    val syncedCountKey: Preferences.Key<Int>,
)

private suspend fun restoreSavedFossProfile(
    dataStore: DataStore<Preferences>,
    storeMutex: Mutex,
    writeVersion: AtomicLong,
    keys: FossAccountKeys,
    onRestored: (AccountProfile) -> Unit,
) {
    val versionBefore = writeVersion.get()
    withContext(Dispatchers.IO) {
        storeMutex.withLock {
            if (writeVersion.get() != versionBefore) return@withLock
            val prefs =
                try {
                    dataStore.data.first()
                } catch (_: IOException) {
                    return@withLock
                }
            if (writeVersion.get() != versionBefore) return@withLock
            val savedName = prefs[keys.nameKey] ?: return@withLock
            val profile =
                AccountProfile(
                    id = "foss-local",
                    displayName = savedName,
                    email = prefs[keys.emailKey],
                    avatarInitials = computeInitials(savedName),
                    provider = AuthProvider.LOCAL_VAULT,
                    isPreviewAccount = false,
                    lastSyncedEpochMs = prefs[keys.syncedAtKey],
                    lastSyncedProfileCount = prefs[keys.syncedCountKey],
                )
            if (writeVersion.get() == versionBefore) {
                onRestored(profile)
            }
        }
    }
}
