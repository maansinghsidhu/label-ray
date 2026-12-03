package io.appfactory.labelray.ui.screens.plans

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.labelray.R
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.platform.BillingPlan
import io.appfactory.labelray.platform.DistributionInfo
import io.appfactory.labelray.ui.screens.auth.LabelRayAuthHeroVisual
import io.appfactory.labelray.ui.screens.settings.PrivacyPolicyDialog
import io.appfactory.labelray.ui.screens.settings.SettingsAction
import io.appfactory.labelray.ui.screens.settings.SettingsExternalActions
import io.appfactory.labelray.ui.screens.settings.SettingsUiState
import io.appfactory.labelray.ui.screens.settings.SettingsViewModel
import io.appfactory.labelray.ui.screens.settings.TermsOfServiceDialog
import io.appfactory.labelray.ui.theme.MonoCodeStyle

@Composable
fun SubscriptionScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    var showTerms by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier =
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp),
    ) {
        PlansTopBar(onBack = onBack)
        SubscriptionScrollBody(
            state = state,
            onAction = viewModel::dispatch,
            onManageSubscription = {
                if (!SettingsExternalActions.openManageSubscriptions(context)) {
                    onShowMessage(context.getString(R.string.plans_no_browser_error))
                }
            },
            onOpenPrivacy = { showPrivacy = true },
            onOpenTerms = { showTerms = true },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }

    if (showPrivacy) PrivacyPolicyDialog { showPrivacy = false }
    if (showTerms) TermsOfServiceDialog { showTerms = false }
}

@Composable
private fun SubscriptionScrollBody(
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    onManageSubscription: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CurrentPlanStatusCard(tier = state.tier)
        PlanComparisonMatrixCard()

        Text(
            text = stringResource(R.string.plans_choose_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        for (plan in BillingPlan.entries) {
            PlanOptionCard(
                plan = plan,
                selected = state.selectedPlan == plan,
                onClick = { onAction(SettingsAction.SelectPlan(plan)) },
            )
        }

        val planTitle = stringResource(state.selectedPlan.titleRes)
        Button(
            onClick = { onAction(SettingsAction.ActivateSelectedPlan) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text =
                if (state.tier == AppTier.PRO) {
                    stringResource(R.string.plans_switch_active_preview, planTitle)
                } else {
                    stringResource(R.string.plans_upgrade_with_plan, planTitle, state.selectedPlan.priceLabel)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        PlanActionsFooter(
            isFoss = DistributionInfo.IS_FOSS,
            onRestore = { onAction(SettingsAction.RestorePurchases) },
            onManageSubscription = onManageSubscription,
            onOpenPrivacy = onOpenPrivacy,
            onOpenTerms = onOpenTerms,
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun PlansTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        Text(
            text = stringResource(R.string.plans_top_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun CurrentPlanStatusCard(tier: AppTier) {
    val isPro = tier == AppTier.PRO
    Surface(
        color =
        if (isPro) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        border =
        BorderStroke(
            1.dp,
            if (isPro) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LabelRayAuthHeroVisual(modifier = Modifier.size(64.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text =
                    stringResource(
                        if (isPro) R.string.plans_status_pro_title else R.string.plans_status_free_title,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text =
                    stringResource(
                        if (isPro) R.string.plans_status_pro_desc else R.string.plans_status_free_desc,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PlanComparisonMatrixCard() {
    val freeFeatures =
        listOf(
            stringResource(R.string.plans_free_feature_1),
            stringResource(R.string.plans_free_feature_2),
            stringResource(R.string.plans_free_feature_3),
            stringResource(R.string.plans_free_feature_4),
        )
    val proFeatures =
        listOf(
            stringResource(R.string.plans_pro_feature_1),
            stringResource(R.string.plans_pro_feature_2),
            stringResource(R.string.plans_pro_feature_3),
            stringResource(R.string.plans_pro_feature_4),
            stringResource(R.string.plans_pro_feature_5),
        )
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.plans_free_forever_heading),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            for (line in freeFeatures) {
                FeatureCheckRow(text = line, isProHighlight = false)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.plans_pro_heading),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )
            for (line in proFeatures) {
                FeatureCheckRow(text = line, isProHighlight = true)
            }
        }
    }
}

@Composable
private fun FeatureCheckRow(
    text: String,
    isProHighlight: Boolean,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = if (isProHighlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(top = 2.dp).size(16.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanOptionCard(
    plan: BillingPlan,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color =
        if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border =
        BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint =
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(stringResource(plan.titleRes), style = MaterialTheme.typography.titleSmall)
                    plan.highlightBadgeRes?.let { badgeRes ->
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            shape = MaterialTheme.shapes.extraSmall,
                        ) {
                            Text(
                                text = stringResource(badgeRes),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(plan.summaryRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(plan.priceLabel, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(plan.cadenceRes),
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanActionsFooter(
    isFoss: Boolean,
    onRestore: () -> Unit,
    onManageSubscription: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = onRestore, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.plans_btn_restore))
            }
            if (!isFoss) {
                OutlinedButton(onClick = onManageSubscription, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.plans_btn_manage))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            TextButton(onClick = onOpenTerms, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.legal_terms_title))
            }
            TextButton(onClick = onOpenPrivacy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.legal_privacy_title))
            }
        }
    }
}
