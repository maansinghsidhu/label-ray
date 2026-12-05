package io.appfactory.labelray.ui.screens.profiles

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.labelray.R
import io.appfactory.labelray.domain.model.DietaryPreset
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import io.appfactory.labelray.domain.model.IngredientEntry
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.ui.components.ProPreviewCalloutCard
import io.appfactory.labelray.ui.screens.scan.localizedProfileName
import io.appfactory.labelray.ui.theme.MonoCodeStyle
import kotlinx.coroutines.delay

@Composable
fun ProfilesScreen(
    viewModel: ProfilesViewModel,
    onExploreProPlans: () -> Unit = { viewModel.dispatch(ProfilesAction.UnlockProPreview) },
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddMemberDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteMemberId by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(state.statusMessage) {
        if (state.statusMessage != null) {
            delay(2_800)
            viewModel.dispatch(ProfilesAction.ClearStatusMessage)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding().imePadding().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ProfilesHeaderSection(state, viewModel::dispatch) }

        if (state.subTab == ProfilesSubTab.PROFILES) {
            item {
                FamilySweepHeaderCard(
                    state = state,
                    onAction = viewModel::dispatch,
                    onExploreProPlans = onExploreProPlans,
                    onAddMemberClick = { showAddMemberDialog = true },
                    onRequestDeleteMember = { pendingDeleteMemberId = it },
                )
            }
            val selectedProfile =
                state.profiles.firstOrNull { it.id == state.selectedProfileId } ?: state.profiles.firstOrNull()
            if (selectedProfile != null) {
                item { ProfilePresetEditorCard(selectedProfile, viewModel::dispatch) }
            }
        } else {
            item { GlossarySearchHeader(state, viewModel::dispatch) }
            if (state.glossaryResults.isEmpty()) {
                item {
                    GlossaryEmptyStateCard(
                        query = state.glossaryQuery,
                        onClearSearch = {
                            viewModel.dispatch(ProfilesAction.UpdateGlossaryQuery(""))
                            viewModel.dispatch(ProfilesAction.SelectGlossaryFilter(GlossaryFilter.ALL))
                        },
                    )
                }
            } else {
                items(state.glossaryResults, key = { it.id }) { entry ->
                    GlossaryEntryRow(entry) { viewModel.dispatch(ProfilesAction.SelectGlossaryEntry(entry)) }
                }
            }
        }

        item { Spacer(modifier = Modifier.padding(bottom = 16.dp)) }
    }

    ProfilesDialogsHost(
        state = state,
        showAddMemberDialog = showAddMemberDialog,
        pendingDeleteMemberId = pendingDeleteMemberId,
        onAction = viewModel::dispatch,
        onDismissAddMember = { showAddMemberDialog = false },
        onDismissDeleteMember = { pendingDeleteMemberId = null },
    )
}

@Composable
private fun ProfilesDialogsHost(
    state: ProfilesUiState,
    showAddMemberDialog: Boolean,
    pendingDeleteMemberId: Long?,
    onAction: (ProfilesAction) -> Unit,
    onDismissAddMember: () -> Unit,
    onDismissDeleteMember: () -> Unit,
) {
    if (showAddMemberDialog) {
        AddFamilyMemberDialog(
            onDismiss = onDismissAddMember,
            onAdd = { name, presets, customTerms ->
                onDismissAddMember()
                onAction(ProfilesAction.AddFamilyMember(name, presets, customTerms))
            },
        )
    }
    val memberToDelete = state.profiles.firstOrNull { it.id == pendingDeleteMemberId }
    if (memberToDelete != null) {
        AlertDialog(
            onDismissRequest = onDismissDeleteMember,
            title = { Text(stringResource(R.string.profiles_remove_dialog_title)) },
            text = {
                Text(
                    stringResource(R.string.profiles_remove_dialog_body, memberToDelete.name),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissDeleteMember()
                        onAction(ProfilesAction.DeleteMember(memberToDelete.id))
                    },
                    colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.action_remove)) }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissDeleteMember,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
    state.selectedGlossaryEntry?.let { entry ->
        GlossaryDetailDialog(entry) { onAction(ProfilesAction.SelectGlossaryEntry(null)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfilesHeaderSection(
    state: ProfilesUiState,
    onAction: (ProfilesAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.profiles_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (tab in ProfilesSubTab.entries) {
                FilterChip(
                    selected = state.subTab == tab,
                    onClick = { onAction(ProfilesAction.SelectSubTab(tab)) },
                    label = { Text(stringResource(tab.labelRes)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        state.statusMessage?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(msg, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(10.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FamilySweepHeaderCard(
    state: ProfilesUiState,
    onAction: (ProfilesAction) -> Unit,
    onExploreProPlans: () -> Unit,
    onAddMemberClick: () -> Unit,
    onRequestDeleteMember: (Long) -> Unit,
) {
    if (state.tier != AppTier.PRO) {
        ProPreviewCalloutCard(
            featureTitle = stringResource(R.string.profiles_pro_family_title),
            featureDescription = stringResource(R.string.profiles_pro_family_desc),
            isBillingLive = state.isBillingLive,
            onUnlockPreview = onExploreProPlans,
        )
        return
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = state.familySweepEnabled,
                        role = Role.Switch,
                        onValueChange = { onAction(ProfilesAction.SetFamilySweep(it)) },
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        stringResource(R.string.profiles_family_sweep_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        stringResource(R.string.profiles_family_sweep_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = state.familySweepEnabled,
                    onCheckedChange = null,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (member in state.profiles) {
                    FamilyMemberChip(member, state, onAction, onRequestDeleteMember)
                }
            }
            OutlinedButton(onClick = onAddMemberClick, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.profiles_btn_add_member))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FamilyMemberChip(
    member: FamilyMemberProfile,
    state: ProfilesUiState,
    onAction: (ProfilesAction) -> Unit,
    onRequestDeleteMember: (Long) -> Unit,
) {
    val selected = member.id == state.selectedProfileId
    val displayName = localizedProfileName(member.name)
    val sweepStateWord =
        stringResource(
            if (member.isActive) R.string.profiles_sweep_state_on else R.string.profiles_sweep_state_off,
        )
    val sweepChipCd = stringResource(R.string.profiles_sweep_chip_cd, displayName, sweepStateWord)
    Surface(
        color =
        if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        shape = MaterialTheme.shapes.small,
        border =
        BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        FlowRow(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilterChip(
                selected = selected,
                onClick = { onAction(ProfilesAction.SelectProfile(member.id)) },
                label = {
                    Text(
                        text = "$displayName (${member.presets.size})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp),
            )
            if (state.familySweepEnabled) {
                FilterChip(
                    selected = member.isActive,
                    onClick = { onAction(ProfilesAction.ToggleMemberActive(member.id)) },
                    label = {
                        Text(
                            stringResource(
                                if (member.isActive) R.string.profiles_toggle_on else R.string.profiles_toggle_off,
                            ),
                        )
                    },
                    modifier =
                    Modifier
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = sweepChipCd },
                )
            }
            if (state.profiles.size > 1) {
                IconButton(
                    onClick = { onRequestDeleteMember(member.id) },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.profiles_cd_delete_member, displayName),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfilePresetEditorCard(
    profile: FamilyMemberProfile,
    onAction: (ProfilesAction) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val displayName = localizedProfileName(profile.name)
    var customInput by rememberSaveable(profile.id) { mutableStateOf("") }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.profiles_editing_format, displayName),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.profiles_editing_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (preset in DietaryPreset.entries) {
                    FilterChip(
                        selected = profile.presets.contains(preset),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAction(ProfilesAction.TogglePreset(profile.id, preset))
                        },
                        label = { Text(stringResource(preset.displayNameRes)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            HorizontalDivider()
            CustomAvoidWatchwordSection(
                terms = profile.customAvoidTerms,
                inputValue = customInput,
                onInputChange = { customInput = it },
                onAdd = {
                    onAction(ProfilesAction.AddCustomAvoid(profile.id, customInput))
                    customInput = ""
                },
                onRemove = { term -> onAction(ProfilesAction.RemoveCustomAvoid(profile.id, term)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomAvoidWatchwordSection(
    terms: List<String>,
    inputValue: String,
    onInputChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
) {
    Text(stringResource(R.string.profiles_watchwords_title), style = MaterialTheme.typography.titleSmall)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = inputValue,
            onValueChange = onInputChange,
            label = { Text(stringResource(R.string.profiles_watchwords_hint)) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        Button(onClick = onAdd, enabled = inputValue.isNotBlank(), modifier = Modifier.heightIn(min = 52.dp)) {
            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.profiles_cd_add_watchword))
        }
    }
    if (terms.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (term in terms) {
                val removeCd = stringResource(R.string.profiles_cd_remove_watchword, term)
                FilterChip(
                    selected = true,
                    onClick = { onRemove(term) },
                    label = { Text(term) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp).clearAndSetSemantics {},
                        )
                    },
                    modifier =
                    Modifier
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = removeCd },
                )
            }
        }
    }
}

@Composable
private fun GlossarySearchHeader(
    state: ProfilesUiState,
    onAction: (ProfilesAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.glossary_indexed_count_format, state.totalIndexedTermsCount),
            style = MonoCodeStyle,
            color = MaterialTheme.colorScheme.secondary,
        )
        OutlinedTextField(
            value = state.glossaryQuery,
            onValueChange = { onAction(ProfilesAction.UpdateGlossaryQuery(it)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.glossary_search_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (filter in GlossaryFilter.entries) {
                FilterChip(
                    selected = state.glossaryFilter == filter,
                    onClick = { onAction(ProfilesAction.SelectGlossaryFilter(filter)) },
                    label = { Text(stringResource(filter.labelRes)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

@Composable
private fun GlossaryEmptyStateCard(
    query: String,
    onClearSearch: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.SearchOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(stringResource(R.string.glossary_empty_title), style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text =
                if (query.isNotBlank()) {
                    stringResource(R.string.glossary_empty_query_format, query)
                } else {
                    stringResource(R.string.glossary_empty_filter)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onClearSearch, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.glossary_btn_clear_search))
            }
        }
    }
}

@Composable
private fun GlossaryEntryRow(
    entry: IngredientEntry,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(entry.canonicalName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                entry.code?.let { Text(it, style = MonoCodeStyle, color = MaterialTheme.colorScheme.primary) }
            }
            Text(
                text = "${stringResource(entry.origin.labelRes)} • ${entry.plainEnglishSummary}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddFamilyMemberDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Set<DietaryPreset>, List<String>) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var selectedPresetIdsCsv by rememberSaveable { mutableStateOf(DietaryPreset.DAIRY_FREE.name) }
    var customText by rememberSaveable { mutableStateOf("") }
    val selectedPresets =
        selectedPresetIdsCsv
            .split(',')
            .mapNotNull { token -> runCatching { DietaryPreset.valueOf(token) }.getOrNull() }
            .toSet()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profiles_new_member_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.profiles_new_member_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (preset in DietaryPreset.entries) {
                        val active = selectedPresets.contains(preset)
                        FilterChip(
                            selected = active,
                            onClick = {
                                val next = if (active) selectedPresets - preset else selectedPresets + preset
                                selectedPresetIdsCsv = next.joinToString(",") { it.name }
                            },
                            label = { Text(stringResource(preset.shortLabelRes)) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = customText,
                    onValueChange = { customText = it },
                    label = { Text(stringResource(R.string.profiles_new_member_extras_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val extras = customText.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    onAdd(name, selectedPresets, extras)
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun GlossaryDetailDialog(
    entry: IngredientEntry,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${entry.canonicalName}${entry.code?.let { " ($it)" }.orEmpty()}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(R.string.origin_label_format, stringResource(entry.origin.labelRes)),
                    style = MonoCodeStyle,
                )
                Text(entry.plainEnglishSummary, style = MaterialTheme.typography.bodyMedium)
                if (entry.ambiguityNote.isNotBlank()) {
                    Text(
                        stringResource(R.string.glossary_ambiguity_notes_format, entry.ambiguityNote),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (entry.synonyms.isNotEmpty()) {
                    Text(
                        stringResource(R.string.glossary_synonyms_format, entry.synonyms.joinToString(", ")),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_done))
            }
        },
    )
}
