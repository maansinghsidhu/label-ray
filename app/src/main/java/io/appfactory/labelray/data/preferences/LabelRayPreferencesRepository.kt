package io.appfactory.labelray.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.ui.theme.ThemePreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException

data class UserSettings(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val useDynamicColor: Boolean = false,
    val allergenHapticsEnabled: Boolean = true,
    val familySweepEnabled: Boolean = false,
    val activeSingleProfileId: Long = 1L,
    val autoSaveScans: Boolean = false,
    val defaultScanMode: ScanMode = ScanMode.FOOD,
)

class LabelRayPreferencesRepository(
    context: Context,
) {
    internal val appContext: Context = context.applicationContext ?: context
    private val dataStore = AppDataStoreProvider.getPreferencesDataStore(appContext, "labelray_settings")

    private val themeKey = stringPreferencesKey("theme_preference")
    private val dynamicColorKey = booleanPreferencesKey("use_dynamic_color")
    private val hapticsKey = booleanPreferencesKey("allergen_haptics")
    private val familySweepKey = booleanPreferencesKey("family_sweep_enabled")
    private val activeProfileIdKey = longPreferencesKey("active_profile_id")
    private val autoSaveKey = booleanPreferencesKey("auto_save_scans")
    private val defaultScanModeKey = stringPreferencesKey("default_scan_mode")

    val settings: Flow<UserSettings> =
        dataStore.data
            .catch { err ->
                if (err is IOException) emit(emptyPreferences()) else throw err
            }.map { prefs ->
                UserSettings(
                    themePreference =
                    runCatching {
                        ThemePreference.valueOf(prefs[themeKey] ?: ThemePreference.SYSTEM.name)
                    }.getOrDefault(ThemePreference.SYSTEM),
                    useDynamicColor = prefs[dynamicColorKey] ?: false,
                    allergenHapticsEnabled = prefs[hapticsKey] ?: true,
                    familySweepEnabled = prefs[familySweepKey] ?: false,
                    activeSingleProfileId = prefs[activeProfileIdKey] ?: 1L,
                    autoSaveScans = prefs[autoSaveKey] ?: false,
                    defaultScanMode =
                    runCatching {
                        ScanMode.valueOf(prefs[defaultScanModeKey] ?: ScanMode.FOOD.name)
                    }.getOrDefault(ScanMode.FOOD),
                )
            }

    suspend fun setThemePreference(preference: ThemePreference) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[themeKey] = preference.name }
        }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[dynamicColorKey] = enabled }
        }
    }

    suspend fun setAllergenHaptics(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[hapticsKey] = enabled }
        }
    }

    suspend fun setFamilySweepEnabled(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[familySweepKey] = enabled }
        }
    }

    suspend fun setActiveSingleProfileId(id: Long) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[activeProfileIdKey] = id }
        }
    }

    suspend fun setAutoSaveScans(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[autoSaveKey] = enabled }
        }
    }

    suspend fun setDefaultScanMode(mode: ScanMode) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[defaultScanModeKey] = mode.name }
        }
    }
}
