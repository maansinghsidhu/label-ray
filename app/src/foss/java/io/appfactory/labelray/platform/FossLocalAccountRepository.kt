package io.appfactory.labelray.platform

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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

private val Context.fossAccountStore by preferencesDataStore(
    name = "foss_local_account",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * 100% open-source, zero-GMS, zero-Firebase local vault profile repository for F-Droid & GitHub FOSS builds.
 */
class FossLocalAccountRepository(
    private val context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : AccountAuthRepository {
    private val nameKey = stringPreferencesKey("local_display_name")
    private val emailKey = stringPreferencesKey("local_note_email")
    private val syncedAtKey = longPreferencesKey("local_synced_at")
    private val storeMutex = Mutex()
    private val writeVersion = AtomicLong(0L)

    private val _state =
        MutableStateFlow(
            AccountAuthState(
                providerMode = AuthProviderMode.FOSS_LOCAL_ONLY,
                supportsGoogleSignIn = false,
            ),
        )
    override val state: StateFlow<AccountAuthState> = _state.asStateFlow()

    init {
        scope.launch { restoreSavedProfile() }
    }

    override suspend fun signInWithGoogle(
        activityContext: Context,
        previewName: String,
        previewEmail: String,
    ): AuthResult = AuthResult.Error(
        "Google Sign-In is excluded from the 100% FOSS build. Use a Local Vault Profile instead.",
    )

    override suspend fun signInLocalProfile(
        displayName: String,
        email: String?,
    ): AuthResult {
        val cleanName = displayName.trim().ifEmpty { "FOSS Shopper" }
        val cleanEmail = email?.trim()?.takeIf { it.isNotEmpty() }
        val now = System.currentTimeMillis()
        val targetVersion = writeVersion.incrementAndGet()
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                context.fossAccountStore.edit { prefs ->
                    prefs[nameKey] = cleanName
                    if (cleanEmail != null) prefs[emailKey] = cleanEmail else prefs.remove(emailKey)
                    prefs[syncedAtKey] = now
                }
            }
        }
        val profile =
            AccountProfile(
                id = "foss-local",
                displayName = cleanName,
                email = cleanEmail,
                avatarInitials = computeInitials(cleanName),
                isPreviewAccount = false,
                lastSyncedEpochMs = now,
            )
        if (writeVersion.get() == targetVersion) {
            _state.value =
                _state.value.copy(
                    currentUser = profile,
                    statusMessage = "Local FOSS vault profile active (100% offline).",
                )
        }
        return AuthResult.Success(profile)
    }

    override suspend fun syncProfiles(profiles: List<FamilyMemberProfile>): Result<Int> {
        val current = _state.value.currentUser ?: return Result.success(0)
        val now = System.currentTimeMillis()
        val targetVersion = writeVersion.incrementAndGet()
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                context.fossAccountStore.edit { it[syncedAtKey] = now }
            }
        }
        if (writeVersion.get() == targetVersion) {
            _state.value =
                _state.value.copy(
                    currentUser = current.copy(lastSyncedEpochMs = now),
                    statusMessage = "Saved ${profiles.size} profile(s) to local Room + DataStore vault.",
                )
        }
        return Result.success(profiles.size)
    }

    override suspend fun signOut() {
        val targetVersion = writeVersion.incrementAndGet()
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                context.fossAccountStore.edit { it.clear() }
            }
        }
        if (writeVersion.get() == targetVersion) {
            _state.value =
                _state.value.copy(
                    currentUser = null,
                    statusMessage = "Cleared local vault profile badge.",
                )
        }
    }

    override fun clearStatusMessage() {
        _state.value = _state.value.copy(statusMessage = null)
    }

    private suspend fun restoreSavedProfile() {
        val versionBefore = writeVersion.get()
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                if (writeVersion.get() != versionBefore) return@withLock
                val prefs =
                    try {
                        context.fossAccountStore.data.first()
                    } catch (_: IOException) {
                        return@withLock
                    }
                if (writeVersion.get() != versionBefore) return@withLock
                val savedName = prefs[nameKey] ?: return@withLock
                val profile =
                    AccountProfile(
                        id = "foss-local",
                        displayName = savedName,
                        email = prefs[emailKey],
                        avatarInitials = computeInitials(savedName),
                        isPreviewAccount = false,
                        lastSyncedEpochMs = prefs[syncedAtKey],
                    )
                if (writeVersion.get() == versionBefore) {
                    _state.value = _state.value.copy(currentUser = profile)
                }
            }
        }
    }
}
