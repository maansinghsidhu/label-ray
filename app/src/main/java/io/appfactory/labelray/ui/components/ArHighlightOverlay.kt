package io.appfactory.labelray.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.appfactory.labelray.R
import io.appfactory.labelray.domain.model.IngredientSeverity
import io.appfactory.labelray.domain.model.MatchedIngredientHighlight
import io.appfactory.labelray.domain.model.NormalizedBoundingBox
import io.appfactory.labelray.ui.theme.JetBrainsMono
import io.appfactory.labelray.ui.theme.LabelRaySemanticColors
import io.appfactory.labelray.ui.theme.LabelRayTheme
import kotlin.math.roundToInt

/**
 * Custom Compose Canvas AR Bounding-Box HUD.
 * Draws glowing Emerald / Amber Ochre / Coral Red highlight frames with registration ticks
 * over matched ingredients and exposes >= 48dp accessible tap targets for inspecting any compound.
 */
@Composable
fun ArHighlightOverlay(
    highlights: List<MatchedIngredientHighlight>,
    isScanningActive: Boolean,
    selectedHighlightId: String?,
    onSelectHighlight: (MatchedIngredientHighlight) -> Unit,
    modifier: Modifier = Modifier,
    cornerBracketColor: Color = Color.White.copy(alpha = 0.6f),
) {
    val semantic = LabelRayTheme.semantic
    val scanLineFraction = rememberScanLineFraction(isScanningActive)
    val boxItems =
        highlights
            .sortedByDescending { priorityOrder(it.severity) }
            .flatMap { match -> match.boxes.take(3).map { box -> match to box } }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }.takeIf { it.isFinite() && it > 0f } ?: 0f
            val heightPx = with(density) { maxHeight.toPx() }.takeIf { it.isFinite() && it > 0f } ?: 0f

            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                if (isScanningActive) {
                    drawScanLaserLine(semantic, scanLineFraction)
                }
                drawHudCornerBrackets(cornerBracketColor)
                for ((match, normBox) in boxItems) {
                    drawHighlightBox(
                        match = match,
                        normBox = normBox,
                        boxColor = severityColor(match.severity, semantic),
                        isSelected = match.id == selectedHighlightId,
                    )
                }
            }

            if (widthPx > 0f && heightPx > 0f) {
                ArTapTargetsLayer(
                    boxItems = boxItems,
                    dimensionsPx = widthPx to heightPx,
                    selectedHighlightId = selectedHighlightId,
                    onSelectHighlight = onSelectHighlight,
                )
            }
        }
    }
}

@Composable
private fun rememberScanLineFraction(isScanningActive: Boolean): Float {
    if (!isScanningActive) return 0.5f
    val transition = rememberInfiniteTransition(label = "arPulse")
    val animated by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec =
        infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scanLine",
    )
    return animated
}

@Composable
private fun ArTapTargetsLayer(
    boxItems: List<Pair<MatchedIngredientHighlight, NormalizedBoundingBox>>,
    dimensionsPx: Pair<Float, Float>,
    selectedHighlightId: String?,
    onSelectHighlight: (MatchedIngredientHighlight) -> Unit,
) {
    val semantic = LabelRayTheme.semantic
    val (widthPx, heightPx) = dimensionsPx
    for ((match, normBox) in boxItems) {
        ArBoxTapTargetAndTag(
            match = match,
            normBox = normBox,
            widthPx = widthPx,
            heightPx = heightPx,
            isSelected = match.id == selectedHighlightId,
            boxColor = severityColor(match.severity, semantic),
            onBoxColor = onSeverityColor(match.severity, semantic),
            onSelect = { onSelectHighlight(match) },
        )
    }
}

@Composable
private fun ArBoxTapTargetAndTag(
    match: MatchedIngredientHighlight,
    normBox: NormalizedBoundingBox,
    widthPx: Float,
    heightPx: Float,
    isSelected: Boolean,
    boxColor: Color,
    onBoxColor: Color,
    onSelect: () -> Unit,
) {
    val density = LocalDensity.current
    val minTapPx = with(density) { 48.dp.toPx() }
    val pillGapPx = with(density) { (22f * density.fontScale.coerceIn(1f, 1.5f)).dp.roundToPx() }
    val pillScale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "arPillScale",
    )

    val safeLeft = normBox.left.finiteIn(0f, 1f)
    val safeTop = normBox.top.finiteIn(0f, 1f)
    val safeRight = normBox.right.finiteIn(safeLeft, 1f)
    val safeBottom = normBox.bottom.finiteIn(safeTop, 1f)

    val pxLeft = (safeLeft * widthPx).roundToInt().coerceAtLeast(2)
    val boxTop = (safeTop * heightPx).roundToInt()
    val tagTop = (boxTop - pillGapPx).coerceAtLeast(4)
    val boxH = ((safeBottom - safeTop) * heightPx).coerceAtLeast(0f)
    val combinedH = (boxTop + boxH - tagTop).coerceAtLeast(minTapPx)
    val pxW = ((safeRight - safeLeft) * widthPx).coerceAtLeast(minTapPx)

    val glyph = severityGlyph(match)
    val spokenSeverity = stringResource(severitySpokenLabelRes(match))
    val highlightDescription = stringResource(R.string.ar_highlight_cd, match.canonicalName, spokenSeverity)

    Box(
        modifier =
        Modifier
            .absoluteOffset { IntOffset(pxLeft, tagTop) }
            .size(
                width = with(density) { pxW.toDp() },
                height = with(density) { combinedH.toDp() },
            ).semantics(mergeDescendants = true) {
                contentDescription = highlightDescription
            }.clickable(onClick = onSelect),
    ) {
        Surface(
            modifier =
            Modifier
                .clearAndSetSemantics {}
                .graphicsLayer {
                    scaleX = pillScale
                    scaleY = pillScale
                }.padding(bottom = 2.dp),
            color = boxColor,
            contentColor = onBoxColor,
            shape = RoundedCornerShape(6.dp),
            tonalElevation = if (pillScale > 1.01f) 4.dp else 1.dp,
        ) {
            Text(
                text = "$glyph ${match.code ?: match.canonicalName.take(14)}",
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun Float.finiteIn(
    min: Float,
    max: Float,
): Float = if (isFinite()) coerceIn(min, max) else min

private fun priorityOrder(severity: IngredientSeverity): Int = when (severity) {
    IngredientSeverity.AVOID -> 0
    IngredientSeverity.AMBIGUOUS -> 1
    IngredientSeverity.SAFE -> 2
}

private fun severityGlyph(match: MatchedIngredientHighlight): String = when (match.severity) {
    IngredientSeverity.AVOID -> "▲"
    IngredientSeverity.AMBIGUOUS -> if (match.isCrossContactWarning) "⚠" else "◆"
    IngredientSeverity.SAFE -> "●"
}

private fun severitySpokenLabelRes(match: MatchedIngredientHighlight): Int = when (match.severity) {
    IngredientSeverity.AVOID -> R.string.ar_status_avoid
    IngredientSeverity.AMBIGUOUS ->
        if (match.isCrossContactWarning) R.string.ar_status_may_contain else R.string.ar_status_check
    IngredientSeverity.SAFE -> R.string.ar_status_safe
}

private fun severityColor(
    severity: IngredientSeverity,
    semantic: LabelRaySemanticColors,
): Color = when (severity) {
    IngredientSeverity.AVOID -> semantic.avoid
    IngredientSeverity.AMBIGUOUS -> semantic.ambiguous
    IngredientSeverity.SAFE -> semantic.safe
}

private fun onSeverityColor(
    severity: IngredientSeverity,
    semantic: LabelRaySemanticColors,
): Color = when (severity) {
    IngredientSeverity.AVOID -> semantic.onAvoid
    IngredientSeverity.AMBIGUOUS -> semantic.onAmbiguous
    IngredientSeverity.SAFE -> semantic.onSafe
}

private fun DrawScope.drawScanLaserLine(
    semantic: LabelRaySemanticColors,
    fraction: Float,
) {
    val rayY = size.height * fraction
    drawLine(
        brush =
        Brush.horizontalGradient(
            colors =
            listOf(
                Color.Transparent,
                semantic.safe.copy(alpha = 0.72f),
                semantic.ambiguous.copy(alpha = 0.78f),
                semantic.safe.copy(alpha = 0.72f),
                Color.Transparent,
            ),
        ),
        start = Offset(size.width * 0.06f, rayY),
        end = Offset(size.width * 0.94f, rayY),
        strokeWidth = 3.dp.toPx(),
    )
}

private fun DrawScope.drawHudCornerBrackets(bracketColor: Color) {
    val pad = 16.dp.toPx()
    val arm = 22.dp.toPx().coerceAtMost(minOf(size.width, size.height) * 0.25f)
    if (size.width <= pad * 2f || size.height <= pad * 2f) return
    val strokeW = 2.5.dp.toPx()
    drawLine(bracketColor, Offset(pad, pad), Offset(pad + arm, pad), strokeW)
    drawLine(bracketColor, Offset(pad, pad), Offset(pad, pad + arm), strokeW)
    drawLine(bracketColor, Offset(size.width - pad, pad), Offset(size.width - pad - arm, pad), strokeW)
    drawLine(bracketColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + arm), strokeW)
    drawLine(bracketColor, Offset(pad, size.height - pad), Offset(pad + arm, size.height - pad), strokeW)
    drawLine(bracketColor, Offset(pad, size.height - pad), Offset(pad, size.height - pad - arm), strokeW)
    drawLine(
        bracketColor,
        Offset(size.width - pad, size.height - pad),
        Offset(size.width - pad - arm, size.height - pad),
        strokeW,
    )
    drawLine(
        bracketColor,
        Offset(size.width - pad, size.height - pad),
        Offset(size.width - pad, size.height - pad - arm),
        strokeW,
    )
}

private fun DrawScope.drawHighlightBox(
    match: MatchedIngredientHighlight,
    normBox: NormalizedBoundingBox,
    boxColor: Color,
    isSelected: Boolean,
) {
    val left = (normBox.left.finiteIn(0f, 1f) * size.width).coerceIn(0f, size.width)
    val top = (normBox.top.finiteIn(0f, 1f) * size.height).coerceIn(0f, size.height)
    val rawRight = (normBox.right.finiteIn(0f, 1f) * size.width).coerceIn(left, size.width)
    val rawBottom = (normBox.bottom.finiteIn(0f, 1f) * size.height).coerceIn(top, size.height)
    val minBoxW = minOf(8f, size.width - left)
    val minBoxH = minOf(8f, size.height - top)
    val right = rawRight.coerceAtLeast(left + minBoxW)
    val bottom = rawBottom.coerceAtLeast(top + minBoxH)

    drawRoundRect(
        color = boxColor.copy(alpha = if (isSelected) 0.34f else 0.20f),
        topLeft = Offset(left, top),
        size = Size(right - left, bottom - top),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
    )

    val strokeStyle =
        if (match.isCrossContactWarning) {
            Stroke(
                width = if (isSelected) 3.dp.toPx() else 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f),
            )
        } else {
            Stroke(width = if (isSelected) 3.2.dp.toPx() else 2.2.dp.toPx())
        }
    drawRoundRect(
        color = boxColor,
        topLeft = Offset(left, top),
        size = Size(right - left, bottom - top),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        style = strokeStyle,
    )

    val tickArm = minOf(6.dp.toPx(), (right - left) * 0.28f, (bottom - top) * 0.28f)
    if (tickArm >= 2f) {
        val tickW = 2.4.dp.toPx()
        drawLine(boxColor, Offset(left, top), Offset(left + tickArm, top), tickW)
        drawLine(boxColor, Offset(left, top), Offset(left, top + tickArm), tickW)
        drawLine(boxColor, Offset(right, bottom), Offset(right - tickArm, bottom), tickW)
        drawLine(boxColor, Offset(right, bottom), Offset(right, bottom - tickArm), tickW)
    }
}
