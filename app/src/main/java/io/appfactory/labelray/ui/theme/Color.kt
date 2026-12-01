package io.appfactory.labelray.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Mode — Warm Botanical Parchment
val ParchmentBackground = Color(0xFFFAF8F3)
val ApothecaryLinenSurface = Color(0xFFF3EFE4)
val SpecimenCardWhite = Color(0xFFFFFFFF)
val TrayWarmStone = Color(0xFFE8E2D2)
val SignalEmeraldLight = Color(0xFF15803D)
val EmeraldMintContainerLight = Color(0xFFD1FAE5)
val DeepPineOnContainerLight = Color(0xFF064E3B)
val BotanicalSageLight = Color(0xFF2F4F44)
val SageWashContainerLight = Color(0xFFDCEAE2)
val AmberOchreLight = Color(0xFFD97706)
val AmberCreamContainerLight = Color(0xFFFEF3C7)
val DeepAmberInkLight = Color(0xFF78350F)
val DeepAmberOnSolidLight = Color(0xFF1F1000)
val CoralRedLight = Color(0xFFDC2626)
val CoralBlushContainerLight = Color(0xFFFEE2E2)
val DeepCrimsonInkLight = Color(0xFF7F1D1D)
val PineInkLight = Color(0xFF111A16)
val MossMutedInkLight = Color(0xFF45544D)
val ParchmentOutlineLight = Color(0xFFD6D0C0)

// Dark Mode — Deep Slate-Forest
val SlateForestBackground = Color(0xFF0F1714)
val DeepMossSurface = Color(0xFF15201B)
val ElevatedForestCard = Color(0xFF1A2822)
val ControlForestSurface = Color(0xFF22342C)
val SignalEmeraldDark = Color(0xFF34D399)
val OnEmeraldDark = Color(0xFF052E1E)
val EmeraldDeepContainerDark = Color(0xFF064E3B)
val MintOnContainerDark = Color(0xFFA7F3D0)
val SageSilverDark = Color(0xFF94B8A8)
val SageContainerDark = Color(0xFF1E352B)
val AmberOchreDark = Color(0xFFFBBF24)
val OnAmberDark = Color(0xFF3D2200)
val AmberDeepContainerDark = Color(0xFF451A03)
val CoralRedDark = Color(0xFFF87171)
val OnCoralDark = Color(0xFF450A0A)
val CoralDeepContainerDark = Color(0xFF5C1111)
val BotanicalMistOnSurfaceDark = Color(0xFFEDF5F1)
val SageMutedOnSurfaceDark = Color(0xFFAFC4B9)
val ForestOutlineDark = Color(0xFF2D4037)

val LabelRayLightColorScheme =
    lightColorScheme(
        primary = SignalEmeraldLight,
        onPrimary = Color.White,
        primaryContainer = EmeraldMintContainerLight,
        onPrimaryContainer = DeepPineOnContainerLight,
        secondary = BotanicalSageLight,
        onSecondary = Color.White,
        secondaryContainer = SageWashContainerLight,
        onSecondaryContainer = PineInkLight,
        tertiary = AmberOchreLight,
        onTertiary = DeepAmberOnSolidLight,
        tertiaryContainer = AmberCreamContainerLight,
        onTertiaryContainer = DeepAmberInkLight,
        error = CoralRedLight,
        onError = Color.White,
        errorContainer = CoralBlushContainerLight,
        onErrorContainer = DeepCrimsonInkLight,
        background = ParchmentBackground,
        onBackground = PineInkLight,
        surface = ApothecaryLinenSurface,
        onSurface = PineInkLight,
        surfaceVariant = TrayWarmStone,
        onSurfaceVariant = MossMutedInkLight,
        surfaceContainerLowest = SpecimenCardWhite,
        surfaceContainerLow = SpecimenCardWhite,
        surfaceContainer = ApothecaryLinenSurface,
        surfaceContainerHigh = TrayWarmStone,
        surfaceContainerHighest = Color(0xFFDFD7C4),
        outline = ParchmentOutlineLight,
        outlineVariant = Color(0xFFE6E0D0),
    )

val LabelRayDarkColorScheme =
    darkColorScheme(
        primary = SignalEmeraldDark,
        onPrimary = OnEmeraldDark,
        primaryContainer = EmeraldDeepContainerDark,
        onPrimaryContainer = MintOnContainerDark,
        secondary = SageSilverDark,
        onSecondary = SlateForestBackground,
        secondaryContainer = SageContainerDark,
        onSecondaryContainer = BotanicalMistOnSurfaceDark,
        tertiary = AmberOchreDark,
        onTertiary = OnAmberDark,
        tertiaryContainer = AmberDeepContainerDark,
        onTertiaryContainer = Color(0xFFFDE68A),
        error = CoralRedDark,
        onError = OnCoralDark,
        errorContainer = CoralDeepContainerDark,
        onErrorContainer = Color(0xFFFECACA),
        background = SlateForestBackground,
        onBackground = BotanicalMistOnSurfaceDark,
        surface = DeepMossSurface,
        onSurface = BotanicalMistOnSurfaceDark,
        surfaceVariant = ControlForestSurface,
        onSurfaceVariant = SageMutedOnSurfaceDark,
        surfaceContainerLowest = Color(0xFF0A100D),
        surfaceContainerLow = ElevatedForestCard,
        surfaceContainer = DeepMossSurface,
        surfaceContainerHigh = ControlForestSurface,
        surfaceContainerHighest = Color(0xFF2B4137),
        outline = ForestOutlineDark,
        outlineVariant = Color(0xFF22342C),
    )

/**
 * Calibrated semantic colors for AR ingredient boxes and verdicts.
 * These stay fixed regardless of Material You wallpaper tinting so safety cues are invariant.
 */
@Immutable
data class LabelRaySemanticColors(
    val avoid: Color,
    val onAvoid: Color,
    val avoidContainer: Color,
    val onAvoidContainer: Color,
    val ambiguous: Color,
    val onAmbiguous: Color,
    val ambiguousContainer: Color,
    val onAmbiguousContainer: Color,
    val safe: Color,
    val onSafe: Color,
    val safeContainer: Color,
    val onSafeContainer: Color,
    val hudOverlayBackground: Color,
)

val LightSemanticColors =
    LabelRaySemanticColors(
        avoid = CoralRedLight,
        onAvoid = Color.White,
        avoidContainer = CoralBlushContainerLight,
        onAvoidContainer = DeepCrimsonInkLight,
        ambiguous = AmberOchreLight,
        onAmbiguous = DeepAmberOnSolidLight,
        ambiguousContainer = AmberCreamContainerLight,
        onAmbiguousContainer = DeepAmberInkLight,
        safe = SignalEmeraldLight,
        onSafe = Color.White,
        safeContainer = EmeraldMintContainerLight,
        onSafeContainer = DeepPineOnContainerLight,
        hudOverlayBackground = Color(0xE8FAF8F3),
    )

val DarkSemanticColors =
    LabelRaySemanticColors(
        avoid = CoralRedDark,
        onAvoid = OnCoralDark,
        avoidContainer = CoralDeepContainerDark,
        onAvoidContainer = Color(0xFFFECACA),
        ambiguous = AmberOchreDark,
        onAmbiguous = OnAmberDark,
        ambiguousContainer = AmberDeepContainerDark,
        onAmbiguousContainer = Color(0xFFFDE68A),
        safe = SignalEmeraldDark,
        onSafe = OnEmeraldDark,
        safeContainer = EmeraldDeepContainerDark,
        onSafeContainer = MintOnContainerDark,
        hudOverlayBackground = Color(0xE80F1714),
    )

val LocalLabelRaySemanticColors = staticCompositionLocalOf { LightSemanticColors }
