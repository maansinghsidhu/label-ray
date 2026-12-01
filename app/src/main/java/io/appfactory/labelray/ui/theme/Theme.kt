package io.appfactory.labelray.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext

enum class ThemePreference(val label: String) {
    SYSTEM("Follow System"),
    LIGHT("Warm Parchment (Light)"),
    DARK("Slate-Forest (Dark)"),
}

object LabelRayTheme {
    val semantic: LabelRaySemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLabelRaySemanticColors.current
}

@Composable
fun LabelRayTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme =
        when (themePreference) {
            ThemePreference.SYSTEM -> isSystemInDarkTheme()
            ThemePreference.LIGHT -> false
            ThemePreference.DARK -> true
        }

    val colorScheme =
        if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else if (darkTheme) {
            LabelRayDarkColorScheme
        } else {
            LabelRayLightColorScheme
        }

    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalLabelRaySemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LabelRayTypography,
            shapes = LabelRayShapes,
            content = content,
        )
    }
}
