package io.appfactory.labelray.data.preferences

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.labelray.ui.theme.ThemePreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.settingsDataStore by preferencesDataStore(
    name = "labelray_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

data class UserSettings(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val useDynamicColor: Boolean = false,
    val allergenHapticsEnabled: Boolean = true,
    val familySweepEnabled: Boolean = false,
    val activeSingleProfileId: Long = 1L,
    val autoSaveScans: Boolean = false,
)

class LabelRayPreferencesRepository(
    private val context: Context,
) {
    private val themeKey = stringPreferencesKey("theme_preference")
    private val dynamicColorKey = booleanPreferencesKey("use_dynamic_color")
    private val hapticsKey = booleanPreferencesKey("allergen_haptics")
    private val familySweepKey = booleanPreferencesKey("family_sweep_enabled")
    private val activeProfileIdKey = longPreferencesKey("active_profile_id")
    private val autoSaveKey = booleanPreferencesKey("auto_save_scans")

    val settings: Flow<UserSettings> =
        context.settingsDataStore.data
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
                )
            }

    suspend fun setThemePreference(preference: ThemePreference) {
        withContext(Dispatchers.IO) {
            context.settingsDataStore.edit { it[themeKey] = preference.name }
        }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.settingsDataStore.edit { it[dynamicColorKey] = enabled }
        }
    }

    suspend fun setAllergenHaptics(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.settingsDataStore.edit { it[hapticsKey] = enabled }
        }
    }

    suspend fun setFamilySweepEnabled(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.settingsDataStore.edit { it[familySweepKey] = enabled }
        }
    }

    suspend fun setActiveSingleProfileId(id: Long) {
        withContext(Dispatchers.IO) {
            context.settingsDataStore.edit { it[activeProfileIdKey] = id }
        }
    }

    suspend fun setAutoSaveScans(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.settingsDataStore.edit { it[autoSaveKey] = enabled }
        }
    }
}
