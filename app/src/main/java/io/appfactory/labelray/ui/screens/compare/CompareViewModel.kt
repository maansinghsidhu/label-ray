package io.appfactory.labelray.ui.screens.compare

import android.content.ActivityNotFoundException
import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.labelray.AppContainer
import io.appfactory.labelray.R
import io.appfactory.labelray.data.catalog.IngredientCatalogRepository
import io.appfactory.labelray.data.preferences.LabelRayPreferencesRepository
import io.appfactory.labelray.data.repository.FamilyProfileRepository
import io.appfactory.labelray.data.repository.ScanHistoryRepository
import io.appfactory.labelray.data.repository.resolveEffectiveProfilesForScan
import io.appfactory.labelray.domain.engine.ScanMetadata
import io.appfactory.labelray.domain.engine.ShelfComparisonEngine
import io.appfactory.labelray.domain.engine.ShelfComparisonResult
import io.appfactory.labelray.domain.export.PantryAuditExporter
import io.appfactory.labelray.domain.model.BarcodeMemoryRecord
import io.appfactory.labelray.domain.model.DemoLabelBenchSamples
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import io.appfactory.labelray.domain.model.LabelScanAnalysis
import io.appfactory.labelray.domain.model.SavedScanRecord
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.domain.session.ActiveLabelSession
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.platform.EntitlementRepository
import io.appfactory.labelray.platform.PdfAuditPrinter
import io.appfactory.labelray.platform.ShareExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

enum class CompareTab(
    val label: String,
    @StringRes val labelRes: Int,
) {
    SHELF_AB("Shelf A/B", R.string.compare_tab_shelf_ab),
    HISTORY("History", R.string.compare_tab_history),
    BARCODES("Barcodes", R.string.compare_tab_barcodes),
}

sealed interface CompareAction {
    data class SelectTab(val tab: CompareTab) : CompareAction

    data object LoadDemoPair : CompareAction

    data object SwapShelves : CompareAction

    data class AssignScanToShelf(val record: SavedScanRecord, val isSlotA: Boolean) : CompareAction

    data class TogglePantryAudit(val scanId: Long, val inAudit: Boolean) : CompareAction

    data class DeleteScan(val scanId: Long) : CompareAction

    data class DeleteBarcode(val barcode: String) : CompareAction

    data object UnlockProPreview : CompareAction

    data class ExportMarkdown(val context: Context) : CompareAction

    data class ExportCsv(val context: Context) : CompareAction

    data class ExportPdf(val context: Context) : CompareAction

    data object ClearFeedback : CompareAction
}

data class CompareUiState(
    val selectedTab: CompareTab = CompareTab.SHELF_AB,
    val tier: AppTier = AppTier.FREE,
    val isBillingLive: Boolean = false,
    val shelfLeft: LabelScanAnalysis? = null,
    val shelfRight: LabelScanAnalysis? = null,
    val comparison: ShelfComparisonResult? = null,
    val savedScans: List<SavedScanRecord> = emptyList(),
    val pantryAuditItems: List<SavedScanRecord> = emptyList(),
    val barcodeMemory: List<BarcodeMemoryRecord> = emptyList(),
    val activeProfileSummary: String = "Default Shopper",
    val exportFeedback: String? = null,
)

class CompareViewModel(
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val catalogRepository: IngredientCatalogRepository get() = container.catalogRepository
    private val profileRepository: FamilyProfileRepository get() = container.profileRepository
    private val scanHistoryRepository: ScanHistoryRepository get() = container.scanHistoryRepository
    private val preferencesRepository: LabelRayPreferencesRepository get() = container.preferencesRepository
    private val entitlementRepository: EntitlementRepository get() = container.entitlementRepository
    private val activeSession: ActiveLabelSession get() = container.activeSession

    private val selectedTab = MutableStateFlow(restoreTab(savedStateHandle))
    private val exportFeedback = MutableStateFlow<String?>(null)

    private val localCombined =
        combine(
            selectedTab,
            entitlementRepository.tier,
            activeSession.shelfLeft,
            activeSession.shelfRight,
            exportFeedback,
        ) { tab, tier, left, right, feedback ->
            LocalCompareState(tab, tier, left, right, feedback)
        }

    val uiState: StateFlow<CompareUiState> =
        combine(
            localCombined,
            scanHistoryRepository.observeSavedScans(),
            scanHistoryRepository.observePantryAudit(),
            scanHistoryRepository.observeBarcodeMemory(),
            profileRepository.observeProfiles(),
        ) { local, scans, audit, barcodes, profiles ->
            val comparison =
                if (local.left != null && local.right != null) {
                    ShelfComparisonEngine.compare(local.left, local.right)
                } else {
                    null
                }
            val activeNames =
                profiles
                    .filter { it.isActive }
                    .joinToString(", ") { it.name }
                    .ifEmpty { container.localizedContext().getString(R.string.scan_my_profile) }
            CompareUiState(
                selectedTab = local.tab,
                tier = local.tier,
                isBillingLive = entitlementRepository.isBillingLive,
                shelfLeft = local.left,
                shelfRight = local.right,
                comparison = comparison,
                savedScans = scans,
                pantryAuditItems = audit,
                barcodeMemory = barcodes,
                activeProfileSummary = activeNames,
                exportFeedback = local.feedback,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CompareUiState(),
        )

    init {
        viewModelScope.launch {
            restoreShelvesIfCleared(
                handle = savedStateHandle,
                catalogRepository = catalogRepository,
                profiles = resolveCurrentEffectiveProfiles(),
                activeSession = activeSession,
            )
            combine(activeSession.shelfLeft, activeSession.shelfRight) { left, right ->
                left to right
            }.collect { (left, right) ->
                persistShelfSnapshot(savedStateHandle, left, right)
            }
        }
    }

    fun dispatch(action: CompareAction) {
        when (action) {
            is CompareAction.SelectTab -> {
                selectedTab.value = action.tab
                savedStateHandle[KEY_TAB] = action.tab.name
            }
            CompareAction.LoadDemoPair -> loadDemoPairForComparison()
            CompareAction.SwapShelves -> activeSession.swapShelves()
            is CompareAction.AssignScanToShelf -> assignSavedScanToShelf(action.record, action.isSlotA)
            is CompareAction.TogglePantryAudit ->
                viewModelScope.launch { scanHistoryRepository.togglePantryAudit(action.scanId, action.inAudit) }
            is CompareAction.DeleteScan ->
                viewModelScope.launch { scanHistoryRepository.deleteScan(action.scanId) }
            is CompareAction.DeleteBarcode ->
                viewModelScope.launch { scanHistoryRepository.deleteBarcode(action.barcode) }
            CompareAction.UnlockProPreview ->
                viewModelScope.launch { entitlementRepository.setPreviewTier(AppTier.PRO) }
            is CompareAction.ExportMarkdown -> exportAudit(action.context, ExportFormat.MARKDOWN)
            is CompareAction.ExportCsv -> exportAudit(action.context, ExportFormat.CSV)
            is CompareAction.ExportPdf -> exportAudit(action.context, ExportFormat.PDF)
            CompareAction.ClearFeedback -> exportFeedback.value = null
        }
    }

    private suspend fun resolveCurrentEffectiveProfiles(): List<FamilyMemberProfile> {
        val all = profileRepository.getProfilesOnce()
        val settings = preferencesRepository.settings.first()
        return resolveEffectiveProfilesForScan(entitlementRepository.tier.value, all, settings)
    }

    private fun loadDemoPairForComparison() {
        viewModelScope.launch {
            val (analyzedA, analyzedB) =
                withContext(Dispatchers.Default) {
                    val matcher = catalogRepository.ensureSeededAndGetMatcher()
                    val profiles = resolveCurrentEffectiveProfiles()
                    val sampleA = DemoLabelBenchSamples.samples[0]
                    val sampleB = DemoLabelBenchSamples.samples[2]
                    val ctx = container.localizedContext()
                    val a =
                        matcher.analyze(
                            rawText = sampleA.rawText,
                            scanMode = sampleA.scanMode,
                            profiles = profiles,
                            metadata = ScanMetadata(sampleA.barcode, ctx.getString(sampleA.titleRes), "Demo Bench"),
                        )
                    val b =
                        matcher.analyze(
                            rawText = sampleB.rawText,
                            scanMode = sampleB.scanMode,
                            profiles = profiles,
                            metadata = ScanMetadata(sampleB.barcode, ctx.getString(sampleB.titleRes), "Demo Bench"),
                        )
                    a to b
                }
            activeSession.assignShelfA(analyzedA)
            activeSession.assignShelfB(analyzedB)
            persistShelfSnapshot(savedStateHandle, analyzedA, analyzedB)
            exportFeedback.value =
                container.localizedContext().getString(R.string.compare_banner_loaded_demo_pair)
        }
    }

    private fun assignSavedScanToShelf(
        record: SavedScanRecord,
        isSlotA: Boolean,
    ) {
        viewModelScope.launch {
            val analyzed =
                withContext(Dispatchers.Default) {
                    val matcher = catalogRepository.ensureSeededAndGetMatcher()
                    val profiles = resolveCurrentEffectiveProfiles()
                    matcher.analyze(
                        rawText = record.rawText,
                        scanMode = record.scanMode,
                        profiles = profiles,
                        metadata = ScanMetadata(record.barcode, record.productName, "Saved History"),
                    )
                }
            if (isSlotA) activeSession.assignShelfA(analyzed) else activeSession.assignShelfB(analyzed)
            persistShelfSnapshot(savedStateHandle, activeSession.shelfLeft.value, activeSession.shelfRight.value)
            selectedTab.value = CompareTab.SHELF_AB
            savedStateHandle[KEY_TAB] = CompareTab.SHELF_AB.name
            exportFeedback.value =
                container.localizedContext().getString(
                    if (isSlotA) {
                        R.string.compare_banner_loaded_slot_a
                    } else {
                        R.string.compare_banner_loaded_slot_b
                    },
                    record.productName,
                )
        }
    }

    private fun exportAudit(
        context: Context,
        format: ExportFormat,
    ) {
        val localizedCtx = io.appfactory.labelray.platform.AppLocaleManager.localizedContext(context)
        viewModelScope.launch {
            val state = uiState.value
            val items = state.pantryAuditItems.ifEmpty { state.savedScans }
            exportFeedback.value = runSafeAuditExport(localizedCtx, format, items, state.activeProfileSummary)
        }
    }

    private enum class ExportFormat { MARKDOWN, CSV, PDF }

    private data class LocalCompareState(
        val tab: CompareTab,
        val tier: AppTier,
        val left: LabelScanAnalysis?,
        val right: LabelScanAnalysis?,
        val feedback: String?,
    )

    companion object {
        private const val MAX_SHELF_SAVED_CHARS = 4_096
        private const val KEY_TAB = "compare_selected_tab"
        private const val KEY_LEFT_RAW = "compare_left_raw"
        private const val KEY_LEFT_MODE = "compare_left_mode"
        private const val KEY_LEFT_TITLE = "compare_left_title"
        private const val KEY_LEFT_BARCODE = "compare_left_barcode"
        private const val KEY_RIGHT_RAW = "compare_right_raw"
        private const val KEY_RIGHT_MODE = "compare_right_mode"
        private const val KEY_RIGHT_TITLE = "compare_right_title"
        private const val KEY_RIGHT_BARCODE = "compare_right_barcode"

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>,
                extras: CreationExtras,
            ): T = createInstance(container, extras.createSavedStateHandle()) as T

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val handle = SavedStateHandle()
                return createInstance(container, handle) as T
            }
        }

        private fun createInstance(
            container: AppContainer,
            savedStateHandle: SavedStateHandle,
        ): CompareViewModel = CompareViewModel(
            container = container,
            savedStateHandle = savedStateHandle,
        )

        private fun restoreTab(savedStateHandle: SavedStateHandle): CompareTab {
            val name = savedStateHandle.get<String>(KEY_TAB) ?: return CompareTab.SHELF_AB
            return runCatching { CompareTab.valueOf(name) }.getOrDefault(CompareTab.SHELF_AB)
        }

        private fun persistShelfSnapshot(
            handle: SavedStateHandle,
            left: LabelScanAnalysis?,
            right: LabelScanAnalysis?,
        ) {
            handle[KEY_LEFT_RAW] = left?.rawText?.take(MAX_SHELF_SAVED_CHARS)
            handle[KEY_LEFT_MODE] = left?.scanMode?.name
            handle[KEY_LEFT_TITLE] = left?.knownBarcodeProductName ?: left?.structuredFields?.productTitleGuess
            handle[KEY_LEFT_BARCODE] = left?.detectedBarcode
            handle[KEY_RIGHT_RAW] = right?.rawText?.take(MAX_SHELF_SAVED_CHARS)
            handle[KEY_RIGHT_MODE] = right?.scanMode?.name
            handle[KEY_RIGHT_TITLE] = right?.knownBarcodeProductName ?: right?.structuredFields?.productTitleGuess
            handle[KEY_RIGHT_BARCODE] = right?.detectedBarcode
        }

        private suspend fun restoreShelvesIfCleared(
            handle: SavedStateHandle,
            catalogRepository: IngredientCatalogRepository,
            profiles: List<FamilyMemberProfile>,
            activeSession: ActiveLabelSession,
        ) {
            if (activeSession.shelfLeft.value == null) {
                restoreShelfSlot(handle, "left", catalogRepository, profiles)
                    ?.let { activeSession.assignShelfA(it) }
            }
            if (activeSession.shelfRight.value == null) {
                restoreShelfSlot(handle, "right", catalogRepository, profiles)
                    ?.let { activeSession.assignShelfB(it) }
            }
        }

        private suspend fun restoreShelfSlot(
            handle: SavedStateHandle,
            slot: String,
            catalogRepository: IngredientCatalogRepository,
            profiles: List<FamilyMemberProfile>,
        ): LabelScanAnalysis? {
            val raw = handle.get<String>("compare_${slot}_raw")
            val barcode = handle.get<String>("compare_${slot}_barcode")
            if (raw.isNullOrBlank() && barcode.isNullOrBlank()) return null
            val mode =
                runCatching { ScanMode.valueOf(handle.get<String>("compare_${slot}_mode").orEmpty()) }
                    .getOrDefault(ScanMode.FOOD)
            val title = handle.get<String>("compare_${slot}_title")
            return withContext(Dispatchers.Default) {
                val matcher = catalogRepository.ensureSeededAndGetMatcher()
                matcher.analyze(
                    rawText = raw.orEmpty(),
                    scanMode = mode,
                    profiles = profiles,
                    metadata = ScanMetadata(detectedBarcode = barcode, knownBarcodeProductName = title),
                )
            }
        }

        private suspend fun runSafeAuditExport(
            context: Context,
            format: ExportFormat,
            items: List<SavedScanRecord>,
            profileSummary: String,
        ): String = try {
            val payload =
                when (format) {
                    ExportFormat.MARKDOWN -> {
                        val md =
                            withContext(Dispatchers.Default) {
                                PantryAuditExporter.toMarkdown(items, profileSummary)
                            }
                        val f = ShareExportHelper.writeCacheTextFile(context, "labelray-pantry-audit.md", md)
                        ExportPayload(
                            file = f,
                            mime = "text/markdown",
                            title = context.getString(R.string.compare_export_title_md),
                            message = context.getString(R.string.compare_export_msg_md, items.size),
                        )
                    }
                    ExportFormat.CSV -> {
                        val csv = withContext(Dispatchers.Default) { PantryAuditExporter.toCsv(items) }
                        val f = ShareExportHelper.writeCacheTextFile(context, "labelray-pantry-audit.csv", csv)
                        ExportPayload(
                            file = f,
                            mime = "text/csv",
                            title = context.getString(R.string.compare_export_title_csv),
                            message = context.getString(R.string.compare_export_msg_csv, items.size),
                        )
                    }
                    ExportFormat.PDF -> {
                        val f = PdfAuditPrinter.writeAuditPdf(context, items, profileSummary)
                        ExportPayload(
                            file = f,
                            mime = "application/pdf",
                            title = context.getString(R.string.compare_export_title_pdf),
                            message = context.getString(R.string.compare_export_msg_pdf, items.size),
                        )
                    }
                }
            val launched = ShareExportHelper.launchFileShare(context, payload.file, payload.mime, payload.title)
            if (launched) {
                payload.message
            } else {
                context.getString(R.string.compare_export_no_app)
            }
        } catch (_: IOException) {
            context.getString(R.string.compare_export_err_io)
        } catch (_: IllegalArgumentException) {
            context.getString(R.string.compare_export_err_uri)
        } catch (_: ActivityNotFoundException) {
            context.getString(R.string.compare_export_no_app)
        } catch (_: SecurityException) {
            context.getString(R.string.compare_export_err_security)
        } catch (_: IllegalStateException) {
            context.getString(R.string.compare_export_err_state)
        } catch (_: RuntimeException) {
            context.getString(R.string.compare_export_err_runtime)
        }
    }

    private data class ExportPayload(
        val file: File,
        val mime: String,
        val title: String,
        val message: String,
    )
}
