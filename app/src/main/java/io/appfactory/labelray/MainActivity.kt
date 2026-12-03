package io.appfactory.labelray

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.labelray.data.preferences.UserSettings
import io.appfactory.labelray.platform.AppLocaleManager
import io.appfactory.labelray.ui.LabelRayApp
import io.appfactory.labelray.ui.theme.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: AppContainer
    private val launchModeSignal = MutableStateFlow<String?>(null)
    private val sharedImageUriSignal = MutableStateFlow<Uri?>(null)
    private val sharedTextSignal = MutableStateFlow<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appContainer = AppContainer.from(applicationContext)
        if (savedInstanceState == null) {
            handleLaunchIntent(intent)
        }

        setContent {
            val windowSize = calculateWindowSizeClass(this)
            val settings by appContainer.preferencesRepository.settings.collectAsStateWithLifecycle(UserSettings())
            val isSystemDark =
                (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
            val darkTheme =
                when (settings.themePreference) {
                    ThemePreference.SYSTEM -> isSystemDark
                    ThemePreference.LIGHT -> false
                    ThemePreference.DARK -> true
                }
            LaunchedEffect(darkTheme) {
                val barStyle =
                    if (darkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }
            LabelRayApp(
                container = appContainer,
                widthSizeClass = windowSize.widthSizeClass,
                launchModeSignal = launchModeSignal,
                sharedImageUriSignal = sharedImageUriSignal,
                sharedTextSignal = sharedTextSignal,
                onConsumeLaunchIntent = {
                    launchModeSignal.value = null
                    sharedImageUriSignal.value = null
                    sharedTextSignal.value = null
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(incoming: Intent?) {
        if (incoming == null) return
        val mode = incoming.getStringExtra(EXTRA_LAUNCH_MODE)
        if (!mode.isNullOrBlank()) {
            launchModeSignal.value = mode
        }
        if (incoming.action == Intent.ACTION_SEND) {
            val mime = incoming.type.orEmpty()
            if (mime.startsWith("image/")) {
                val uri =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        incoming.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        incoming.getParcelableExtra(Intent.EXTRA_STREAM)
                    }
                if (uri != null) {
                    sharedImageUriSignal.value = uri
                }
            } else if (mime.startsWith("text/")) {
                val shared = incoming.getStringExtra(Intent.EXTRA_TEXT)
                if (!shared.isNullOrBlank()) {
                    sharedTextSignal.value = shared.take(MAX_SHARED_TEXT_CHARS)
                }
            }
        }
    }

    companion object {
        const val MAX_SHARED_TEXT_CHARS: Int = 32_768
        const val EXTRA_LAUNCH_MODE: String = "extra_launch_mode"
        const val MODE_SCAN_FOOD: String = "scan_food"
        const val MODE_SCAN_COSMETIC: String = "scan_cosmetic"
        const val MODE_SWITCH_PROFILE: String = "switch_profile"
    }
}
