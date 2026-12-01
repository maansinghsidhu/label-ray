package io.appfactory.labelray.platform

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.appfactory.labelray.data.preferences.AppDataStoreProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.atomic.AtomicLong

internal class PlayAccountStoreHelper(
    appContext: Context,
) {
    private val dataStore = AppDataStoreProvider.getPreferencesDataStore(appContext, "play_google_account")
    private val userIdKey = stringPreferencesKey("user_id")
    private val nameKey = stringPreferencesKey("display_name")
    private val emailKey = stringPreferencesKey("email")
    private val photoKey = stringPreferencesKey("photo_url")
    private val providerKey = stringPreferencesKey("auth_provider")
    private val previewKey = booleanPreferencesKey("is_preview")
    private val syncedAtKey = longPreferencesKey("synced_at")
    private val syncedCountKey = intPreferencesKey("synced_count")
    private val lastAuthAtKey = longPreferencesKey("last_auth_at")

    private val storeMutex = Mutex()
    val writeVersion = AtomicLong(0L)

    suspend fun saveSession(
        profile: AccountProfile,
        authTimestampMs: Long,
    ) {
        writeVersion.incrementAndGet()
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                dataStore.edit { prefs ->
                    prefs[userIdKey] = profile.id
                    prefs[nameKey] = profile.displayName
                    if (profile.email != null) prefs[emailKey] = profile.email else prefs.remove(emailKey)
                    if (profile.photoUrl != null) prefs[photoKey] = profile.photoUrl else prefs.remove(photoKey)
                    prefs[providerKey] = profile.provider.name
                    prefs[previewKey] = profile.isPreviewAccount
                    prefs[lastAuthAtKey] = authTimestampMs
                }
            }
        }
    }

    suspend fun persistSyncedMetadata(
        epochMs: Long,
        count: Int,
    ) {
        writeVersion.incrementAndGet()
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                dataStore.edit {
                    it[syncedAtKey] = epochMs
                    it[syncedCountKey] = count
                }
            }
        }
    }

    suspend fun persistLastAuthTimestamp(epochMs: Long) {
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                dataStore.edit { it[lastAuthAtKey] = epochMs }
            }
        }
    }

    suspend fun readLastAuthTimestamp(): Long = withContext(Dispatchers.IO) {
        storeMutex.withLock {
            runCatching { dataStore.data.first()[lastAuthAtKey] ?: 0L }.getOrDefault(0L)
        }
    }

    suspend fun clearAll() {
        withContext(Dispatchers.IO) {
            storeMutex.withLock {
                dataStore.edit { it.clear() }
            }
        }
    }

    suspend fun restoreProfile(hasLiveFirebase: Boolean): Pair<Long, AccountProfile>? {
        val versionBefore = writeVersion.get()
        return withContext(Dispatchers.IO) {
            storeMutex.withLock {
                if (writeVersion.get() != versionBefore) return@withLock null
                val prefs =
                    try {
                        dataStore.data.first()
                    } catch (_: IOException) {
                        return@withLock null
                    }
                if (writeVersion.get() != versionBefore) return@withLock null
                val profile = buildRestoredProfile(hasLiveFirebase, prefs) ?: return@withLock null
                versionBefore to profile
            }
        }
    }

    private fun buildRestoredProfile(
        hasLiveFirebase: Boolean,
        prefs: Preferences,
    ): AccountProfile? {
        val liveUser =
            if (hasLiveFirebase) runCatching { PlayFirebaseEnv.tenantAuth().currentUser }.getOrNull() else null
        return if (liveUser != null) {
            val name =
                liveUser.displayName?.takeIf { it.isNotBlank() }
                    ?: prefs[nameKey]
                    ?: liveUser.email?.substringBefore("@")
                    ?: "LabelRay Member"
            AccountProfile(
                id = liveUser.uid,
                displayName = name,
                email = liveUser.email ?: prefs[emailKey],
                avatarInitials = computeInitials(name),
                photoUrl = liveUser.photoUrl?.toString() ?: prefs[photoKey],
                provider = PlayFirebaseEnv.resolveProvider(liveUser),
                isPreviewAccount = false,
                lastSyncedEpochMs = prefs[syncedAtKey],
                lastSyncedProfileCount = prefs[syncedCountKey],
            )
        } else if (!hasLiveFirebase) {
            val name = prefs[nameKey] ?: return null
            val id = prefs[userIdKey] ?: return null
            val prov =
                prefs[providerKey]?.let { raw -> runCatching { AuthProvider.valueOf(raw) }.getOrNull() }
                    ?: AuthProvider.GOOGLE
            AccountProfile(
                id = id,
                displayName = name,
                email = prefs[emailKey],
                avatarInitials = computeInitials(name),
                photoUrl = prefs[photoKey],
                provider = prov,
                isPreviewAccount = prefs[previewKey] ?: true,
                lastSyncedEpochMs = prefs[syncedAtKey],
                lastSyncedProfileCount = prefs[syncedCountKey],
            )
        } else {
            null
        }
    }
}
