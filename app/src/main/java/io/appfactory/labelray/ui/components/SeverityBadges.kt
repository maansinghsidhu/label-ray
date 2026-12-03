package io.appfactory.labelray.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.appfactory.labelray.R
import io.appfactory.labelray.domain.model.IngredientSeverity
import io.appfactory.labelray.domain.model.OverallVerdict
import io.appfactory.labelray.ui.theme.LabelRayTheme
import io.appfactory.labelray.ui.theme.MonoCodeStyle

private data class BadgeStyle(
    val bg: Color,
    val fg: Color,
    val icon: ImageVector,
    val label: String,
    val spokenLabel: String,
)

@Composable
fun SeverityBadge(
    severity: IngredientSeverity,
    modifier: Modifier = Modifier,
    isCrossContact: Boolean = false,
    clearSemantics: Boolean = false,
) {
    val semantic = LabelRayTheme.semantic
    val style =
        when (severity) {
            IngredientSeverity.AVOID ->
                BadgeStyle(
                    semantic.avoidContainer,
                    semantic.onAvoidContainer,
                    Icons.Outlined.ReportProblem,
                    stringResource(R.string.badge_avoid),
                    stringResource(R.string.badge_avoid_cd),
                )
            IngredientSeverity.AMBIGUOUS ->
                BadgeStyle(
                    semantic.ambiguousContainer,
                    semantic.onAmbiguousContainer,
                    Icons.AutoMirrored.Outlined.HelpOutline,
                    stringResource(if (isCrossContact) R.string.badge_may_contain else R.string.badge_check),
                    stringResource(if (isCrossContact) R.string.badge_may_contain_cd else R.string.badge_check_cd),
                )
            IngredientSeverity.SAFE ->
                BadgeStyle(
                    semantic.safeContainer,
                    semantic.onSafeContainer,
                    Icons.Outlined.CheckCircle,
                    stringResource(R.string.badge_safe),
                    stringResource(R.string.badge_safe_cd),
                )
        }

    val semanticsModifier =
        if (clearSemantics) {
            Modifier.clearAndSetSemantics {}
        } else {
            Modifier.semantics(mergeDescendants = true) { contentDescription = style.spokenLabel }
        }
    Surface(
        modifier = modifier.then(semanticsModifier),
        color = style.bg,
        contentColor = style.fg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, style.fg.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(imageVector = style.icon, contentDescription = null, modifier = Modifier.size(13.dp))
            Text(
                text = style.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

@Composable
fun VerdictSummaryBanner(
    verdict: OverallVerdict,
    avoidCount: Int,
    ambiguousCount: Int,
    safeCount: Int,
    modifier: Modifier = Modifier,
) {
    val semantic = LabelRayTheme.semantic
    val targetBg =
        when (verdict) {
            OverallVerdict.AVOID -> semantic.avoidContainer
            OverallVerdict.CHECK -> semantic.ambiguousContainer
            OverallVerdict.SAFE -> semantic.safeContainer
            OverallVerdict.NEUTRAL -> MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val targetFg =
        when (verdict) {
            OverallVerdict.AVOID -> semantic.onAvoidContainer
            OverallVerdict.CHECK -> semantic.onAmbiguousContainer
            OverallVerdict.SAFE -> semantic.onSafeContainer
            OverallVerdict.NEUTRAL -> MaterialTheme.colorScheme.onSurface
        }
    val bg by animateColorAsState(targetValue = targetBg, animationSpec = tween(180), label = "verdictBg")
    val fg by animateColorAsState(targetValue = targetFg, animationSpec = tween(180), label = "verdictFg")

    val verdictLabel = stringResource(verdict.labelRes)
    val bannerCd = stringResource(R.string.verdict_banner_cd, verdictLabel, avoidCount, ambiguousCount, safeCount)
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = bg,
        contentColor = fg,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier =
            Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = bannerCd
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector =
                    when (verdict) {
                        OverallVerdict.AVOID -> Icons.Outlined.ReportProblem
                        OverallVerdict.CHECK -> Icons.Outlined.WarningAmber
                        OverallVerdict.SAFE -> Icons.Outlined.CheckCircle
                        OverallVerdict.NEUTRAL -> Icons.Outlined.AutoAwesome
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${verdict.glyph} $verdictLabel",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
            AnimatedContent(
                targetState = Triple(avoidCount, ambiguousCount, safeCount),
                label = "verdictCounts",
            ) { (a, c, s) ->
                Text(
                    text = stringResource(R.string.verdict_counts_format, a, c, s),
                    style = MonoCodeStyle,
                    color = fg,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
        }
    }
}

@Composable
fun ProPreviewCalloutCard(
    featureTitle: String,
    featureDescription: String,
    @Suppress("UNUSED_PARAMETER") isBillingLive: Boolean = false,
    onUnlockPreview: () -> Unit,
    modifier: Modifier = Modifier,
    ctaLabel: String = stringResource(R.string.cta_explore_pro),
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.pro_callout_title_format, featureTitle),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            Text(
                text = featureDescription,
                style = MaterialTheme.typography.bodySmall,
            )
            Button(
                onClick = onUnlockPreview,
                modifier = Modifier.heightIn(min = 48.dp),
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                ),
            ) {
                Text(ctaLabel)
            }
        }
    }
}
