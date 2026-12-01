package io.appfactory.labelray.platform

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.labelray.BuildConfig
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

private val Context.entitlementDataStore by preferencesDataStore(
    name = "entitlements",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Local DataStore-backed EntitlementRepository for pre-Play-Console builds and FOSS builds.
 * Lets users and QA toggle between FREE and PRO_PREVIEW at runtime with zero billing dependency.
 */
class LocalPreviewEntitlementRepository(
    private val context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : EntitlementRepository {
    private val tierKey = stringPreferencesKey("preview_tier")
    private val mutex = Mutex()
    private val writeVersion = AtomicLong(0L)
    private val _tier = MutableStateFlow(AppTier.FREE)
    private val _source = MutableStateFlow(EntitlementSource.DEFAULT_FREE)

    override val tier: StateFlow<AppTier> = _tier.asStateFlow()
    override val source: StateFlow<EntitlementSource> = _source.asStateFlow()
    override val isBillingLive: Boolean = BuildConfig.BILLING_ENABLED

    init {
        scope.launch { refreshEntitlements() }
    }

    override suspend fun setPreviewTier(tier: AppTier) {
        val targetVersion = writeVersion.incrementAndGet()
        withContext(Dispatchers.IO) {
            mutex.withLock {
                context.entitlementDataStore.edit { prefs ->
                    prefs[tierKey] = tier.name
                }
                if (writeVersion.get() == targetVersion) {
                    applyTier(tier)
                }
            }
        }
    }

    override suspend fun refreshEntitlements() {
        val versionBefore = writeVersion.get()
        withContext(Dispatchers.IO) {
            mutex.withLock {
                if (writeVersion.get() != versionBefore) return@withLock
                val saved =
                    try {
                        context.entitlementDataStore.data.first()[tierKey]
                    } catch (_: IOException) {
                        null
                    }
                if (writeVersion.get() != versionBefore) return@withLock
                val parsed = runCatching { AppTier.valueOf(saved ?: AppTier.FREE.name) }.getOrDefault(AppTier.FREE)
                applyTier(parsed)
            }
        }
    }

    private fun applyTier(newTier: AppTier) {
        _tier.value = newTier
        _source.value =
            if (newTier == AppTier.PRO) {
                EntitlementSource.LOCAL_PREVIEW_UNLOCK
            } else {
                EntitlementSource.DEFAULT_FREE
            }
    }
}
