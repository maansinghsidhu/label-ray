package io.appfactory.labelray

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import io.appfactory.labelray.data.repository.FamilyProfileRepository
import io.appfactory.labelray.data.repository.getSavedScansOnce
import io.appfactory.labelray.domain.export.LabelRayBackupExporter
import io.appfactory.labelray.domain.export.PantryAuditExporter
import io.appfactory.labelray.domain.model.BarcodeMemoryRecord
import io.appfactory.labelray.domain.model.DietaryPreset
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import io.appfactory.labelray.domain.model.OverallVerdict
import io.appfactory.labelray.domain.model.SavedScanRecord
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.platform.BillingPlan
import io.appfactory.labelray.ui.screens.settings.SettingsAction
import io.appfactory.labelray.ui.screens.settings.SettingsViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackupAndDomainSanitizationTest {
    private lateinit var context: Context
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        container = AppContainer(context)
    }

    @After
    fun tearDown() {
        container.database.close()
        container.visionEngine.close()
    }

    @Test
    fun backupExporter_roundTripsSnapshotAndRejectsOversizedOrInvalidPayloads() {
        val profiles =
            listOf(
                FamilyMemberProfile(
                    id = 5L,
                    name = "Maya",
                    avatarColorHex = "#2F4F44",
                    presets = setOf(DietaryPreset.VEGAN, DietaryPreset.GLUTEN_FREE),
                    customAvoidTerms = listOf("annatto", "palm|kernel"),
                    isActive = false,
                ),
            )
        val scans =
            listOf(
                SavedScanRecord(
                    id = 9L,
                    productName = "Oat & Berry Bar",
                    barcode = "5012345000011",
                    scanMode = ScanMode.FOOD,
                    overallVerdict = OverallVerdict.CHECK,
                    avoidCount = 0,
                    ambiguousCount = 1,
                    safeCount = 4,
                    rawText = "Ingredients: Oats, natural flavor.",
                    summaryNotes = "CHECK: Natural Flavor",
                    isInPantryAudit = true,
                    createdAtEpochMs = 1_700_000_500_000L,
                ),
            )
        val barcodes =
            listOf(
                BarcodeMemoryRecord(
                    barcode = "5012345000011",
                    productName = "Oat & Berry Bar",
                    brand = "Northmill",
                    scanMode = ScanMode.FOOD,
                    lastRawIngredients = "Oats, natural flavor",
                    lastVerdict = OverallVerdict.CHECK,
                    updatedAtEpochMs = 1_700_000_500_000L,
                ),
            )

        val encoded = LabelRayBackupExporter.encodeSnapshot(profiles, scans, barcodes)
        val decoded = LabelRayBackupExporter.decodeSnapshot(encoded).getOrThrow()

        assertEquals(1, decoded.profiles.size)
        assertEquals("Maya", decoded.profiles.first().name)
        assertEquals(setOf(DietaryPreset.VEGAN, DietaryPreset.GLUTEN_FREE), decoded.profiles.first().presets)
        assertEquals(listOf("annatto", "palm|kernel"), decoded.profiles.first().customAvoidTerms)
        assertFalse(decoded.profiles.first().isActive)

        assertEquals(1, decoded.scans.size)
        assertEquals("Oat & Berry Bar", decoded.scans.first().productName)
        assertEquals(OverallVerdict.CHECK, decoded.scans.first().overallVerdict)
        assertTrue(decoded.scans.first().isInPantryAudit)

        assertEquals(1, decoded.barcodes.size)
        assertEquals("Northmill", decoded.barcodes.first().brand)

        assertTrue(LabelRayBackupExporter.decodeSnapshot("").isFailure)
        assertTrue(LabelRayBackupExporter.decodeSnapshot("   ").isFailure)
        assertTrue(LabelRayBackupExporter.decodeSnapshot("{invalid json").isFailure)
        val oversized = "a".repeat(2 * 1024 * 1024 + 1)
        assertTrue(LabelRayBackupExporter.decodeSnapshot(oversized).isFailure)
    }

    @Test
    fun familyProfileRepository_clampsNameAndCustomAvoidTermsBounds() {
        runBlocking {
            val oversizedName = "N".repeat(150)
            val oversizedTerms = (1..120).map { "watchword_$it" }
            val memberId =
                container.profileRepository.addFamilyMember(
                    name = oversizedName,
                    presets = setOf(DietaryPreset.VEGAN),
                    customAvoidTerms = oversizedTerms,
                )
            val member = container.profileRepository.getProfilesOnce().first { it.id == memberId }
            assertEquals(FamilyProfileRepository.MAX_PROFILE_NAME_LENGTH, member.name.length)
            assertEquals(FamilyProfileRepository.MAX_CUSTOM_AVOID_TERMS, member.customAvoidTerms.size)

            assertFalse(container.profileRepository.addCustomAvoidTerm(memberId, "additional_over_limit"))

            val emptyTermsId =
                container.profileRepository.addFamilyMember(
                    name = "Bounds Check",
                    presets = setOf(DietaryPreset.DAIRY_FREE),
                    customAvoidTerms = emptyList(),
                )
            val longTerm = "x".repeat(160)
            assertTrue(container.profileRepository.addCustomAvoidTerm(emptyTermsId, longTerm))
            val updated = container.profileRepository.getProfilesOnce().first { it.id == emptyTermsId }
            assertEquals(1, updated.customAvoidTerms.size)
            assertEquals(FamilyProfileRepository.MAX_TERM_LENGTH, updated.customAvoidTerms.first().length)
        }
    }

    @Test
    fun pantryAuditExporter_toMarkdownSanitizesNewlinesInNamesAndNotes() {
        val record =
            SavedScanRecord(
                id = 12L,
                productName = "Oat\r\nCookie\nSpecial",
                barcode = "12345\n67890",
                scanMode = ScanMode.FOOD,
                overallVerdict = OverallVerdict.AVOID,
                avoidCount = 1,
                ambiguousCount = 0,
                safeCount = 2,
                rawText = "Ingredients:\nOats,\r\nwhey",
                summaryNotes = "Avoid:\nWhey\r\nPowder",
                isInPantryAudit = true,
                createdAtEpochMs = 1_700_000_000_000L,
            )

        val markdown = PantryAuditExporter.toMarkdown(listOf(record), "Family")
        assertTrue(markdown.contains("| Oat Cookie Special | FOOD |"))
        assertTrue(markdown.contains("### Oat Cookie Special"))
        assertTrue(markdown.contains("- **Barcode**: `12345 67890`"))
        assertTrue(markdown.contains("- **Flags**: Avoid: Whey Powder"))
        assertFalse(markdown.contains("Oat\nCookie"))
        assertFalse(markdown.contains("Avoid:\nWhey"))
    }

    @Test
    fun restoreBackup_deduplicatesRepeatedImportsAndGetEntryByIdFindsUnindexedId() {
        runBlocking {
            val scan =
                SavedScanRecord(
                    productName = "Dedup Snack",
                    barcode = "0011223344",
                    scanMode = ScanMode.FOOD,
                    overallVerdict = OverallVerdict.SAFE,
                    avoidCount = 0,
                    ambiguousCount = 0,
                    safeCount = 3,
                    rawText = "Oats, water, salt",
                    summaryNotes = "",
                    isInPantryAudit = false,
                    createdAtEpochMs = 1_700_000_001_000L,
                )
            val first = container.scanHistoryRepository.restoreBackup(listOf(scan), emptyList())
            val second = container.scanHistoryRepository.restoreBackup(listOf(scan), emptyList())
            assertEquals(1, first.first)
            assertEquals(0, second.first)
            val dedupCount =
                container.scanHistoryRepository.getSavedScansOnce().count { it.productName == "Dedup Snack" }
            assertEquals(1, dedupCount)

            val entry = container.catalogRepository.getEntryById("inci_parfum")
            assertNotNull(entry)
            assertEquals("inci_parfum", entry?.id)
        }
    }

    @Test
    fun settingsViewModel_persistsSelectedPlanAcrossSavedStateHandle() {
        val handle = SavedStateHandle()
        val vm1 =
            SettingsViewModel(
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                accountAuthRepository = container.accountAuthRepository,
                profileRepository = container.profileRepository,
                scanHistoryRepository = container.scanHistoryRepository,
                savedStateHandle = handle,
            )
        vm1.dispatch(SettingsAction.SelectPlan(BillingPlan.LIFETIME))

        val vm2 =
            SettingsViewModel(
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                accountAuthRepository = container.accountAuthRepository,
                profileRepository = container.profileRepository,
                scanHistoryRepository = container.scanHistoryRepository,
                savedStateHandle = handle,
            )
        assertEquals(BillingPlan.LIFETIME, vm2.uiState.value.selectedPlan)
    }
}
