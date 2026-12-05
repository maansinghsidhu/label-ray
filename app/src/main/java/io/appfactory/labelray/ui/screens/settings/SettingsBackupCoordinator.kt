package io.appfactory.labelray.ui.screens.settings

import android.content.Context
import android.database.sqlite.SQLiteException
import android.net.Uri
import io.appfactory.labelray.data.repository.FamilyProfileRepository
import io.appfactory.labelray.data.repository.ScanHistoryRepository
import io.appfactory.labelray.data.repository.getBarcodeMemoryOnce
import io.appfactory.labelray.data.repository.getSavedScansOnce
import io.appfactory.labelray.data.repository.upsertImportedProfiles
import io.appfactory.labelray.domain.export.LabelRayBackupExporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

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
                    val stream =
                        appContext.contentResolver.openInputStream(uri) ?: throw IOException("Missing stream")
                    stream.use { readBoundedUtf8(it, MAX_IMPORT_BYTES) }
                }
            if (raw == null) {
                return "Selected backup file exceeds the 4 MB import limit."
            }
            val parsed =
                withContext(Dispatchers.Default) {
                    LabelRayBackupExporter.decodeSnapshot(raw)
                }.getOrNull()
            if (parsed == null) {
                "Selected file isn't a valid LabelRay backup."
            } else {
                val importedProfiles = profileRepository.upsertImportedProfiles(parsed.profiles)
                val (restoredScans, _) = scanHistoryRepository.restoreBackup(parsed.scans, parsed.barcodes)
                "Restored $importedProfiles new profile(s) and $restoredScans new scan(s)."
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: OutOfMemoryError) {
            "Selected backup file is too large for available memory."
        } catch (_: IOException) {
            "Couldn't read the selected backup file."
        } catch (_: SecurityException) {
            "Access to the selected backup file was denied."
        } catch (_: SQLiteException) {
            "Database storage error while restoring backup."
        } catch (_: RuntimeException) {
            "Couldn't restore the selected backup file."
        }
    }

    private fun readBoundedUtf8(
        stream: InputStream,
        maxBytes: Int,
    ): String? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8_192)
        var total = 0
        while (true) {
            val read = stream.read(buf)
            if (read < 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buf, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private const val MAX_IMPORT_BYTES = 4 * 1024 * 1024
}
