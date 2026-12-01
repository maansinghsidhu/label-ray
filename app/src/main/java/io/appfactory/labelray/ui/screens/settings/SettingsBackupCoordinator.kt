package io.appfactory.labelray.ui.screens.settings

import android.content.Context
import android.net.Uri
import io.appfactory.labelray.data.repository.FamilyProfileRepository
import io.appfactory.labelray.data.repository.ScanHistoryRepository
import io.appfactory.labelray.data.repository.getBarcodeMemoryOnce
import io.appfactory.labelray.data.repository.getSavedScansOnce
import io.appfactory.labelray.data.repository.insertScanRecord
import io.appfactory.labelray.data.repository.upsertBarcodeRecord
import io.appfactory.labelray.data.repository.upsertImportedProfiles
import io.appfactory.labelray.domain.export.LabelRayBackupExporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

internal object SettingsBackupCoordinator {
    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        profileRepository: FamilyProfileRepository,
        scanHistoryRepository: ScanHistoryRepository,
    ): String {
        val appContext = context.applicationContext
        return try {
            val profiles = profileRepository.getProfilesOnce()
            val scans = scanHistoryRepository.getSavedScansOnce()
            val barcodes = scanHistoryRepository.getBarcodeMemoryOnce()
            val payload =
                withContext(Dispatchers.Default) {
                    LabelRayBackupExporter.encodeSnapshot(profiles, scans, barcodes)
                }
            withContext(Dispatchers.IO) {
                appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(payload.toByteArray(Charsets.UTF_8))
                } ?: throw IOException("Unable to open backup destination")
            }
            "Exported ${profiles.size} profile(s) and ${scans.size} saved scan(s)."
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            "Couldn't write backup file. Check available storage and try again."
        } catch (_: SecurityException) {
            "Storage permission was declined for that destination."
        }
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        profileRepository: FamilyProfileRepository,
        scanHistoryRepository: ScanHistoryRepository,
    ): String {
        val appContext = context.applicationContext
        return try {
            val raw =
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IOException("Empty input stream")
                }
            val parsed =
                withContext(Dispatchers.Default) {
                    LabelRayBackupExporter.decodeSnapshot(raw)
                }.getOrNull()
            if (parsed == null) {
                "Selected file isn't a valid LabelRay backup."
            } else {
                val importedProfiles = profileRepository.upsertImportedProfiles(parsed.profiles)
                parsed.scans.forEach { scanHistoryRepository.insertScanRecord(it) }
                parsed.barcodes.forEach { scanHistoryRepository.upsertBarcodeRecord(it) }
                "Restored $importedProfiles new profile(s) and ${parsed.scans.size} scan(s)."
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            "Couldn't read the selected backup file."
        } catch (_: SecurityException) {
            "Access to the selected backup file was denied."
        }
    }
}
