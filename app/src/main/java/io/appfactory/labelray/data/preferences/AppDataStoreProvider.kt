package io.appfactory.labelray.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.util.WeakHashMap

/**
 * Provides a single [DataStore] instance per `(applicationContext, storeName)` pair.
 * On Android devices `applicationContext` is process-wide; under Robolectric each test
 * creates a fresh `Application`, preventing stale temp-dir handles across tests in the same JVM.
 */
internal object AppDataStoreProvider {
    private val lock = Any()
    private val storesByContext = WeakHashMap<Context, MutableMap<String, DataStore<Preferences>>>()

    fun getPreferencesDataStore(
        context: Context,
        name: String,
    ): DataStore<Preferences> {
        val appContext = context.applicationContext ?: context
        return synchronized(lock) {
            val perContext = storesByContext.getOrPut(appContext) { mutableMapOf() }
            perContext.getOrPut(name) {
                PreferenceDataStoreFactory.create(
                    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                    scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
                    produceFile = { appContext.preferencesDataStoreFile(name) },
                )
            }
        }
    }
}
