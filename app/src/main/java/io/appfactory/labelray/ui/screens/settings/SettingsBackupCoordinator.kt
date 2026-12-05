package io.appfactory.labelray.ui.screens.settings

import android.content.Context
import android.database.sqlite.SQLiteException
import android.net.Uri
import io.appfactory.labelray.R
import io.appfactory.labelray.data.repository.FamilyProfileRepository
import io.appfactory.labelray.data.repository.ScanHistoryRepository
import io.appfactory.labelray.data.repository.getBarcodeMemoryOnce
import io.appfactory.labelray.data.repository.getSavedScansOnce
import io.appfactory.labelray.data.repository.upsertImportedProfiles
import io.appfactory.labelray.domain.export.LabelRayBackupExporter
import io.appfactory.labelray.platform.AppLocaleManager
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
        val localizedCtx = AppLocaleManager.localizedContext(context)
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
            localizedCtx.getString(R.string.backup_exported_format, profiles.size, scans.size)
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            localizedCtx.getString(R.string.backup_err_write)
        } catch (_: SecurityException) {
            localizedCtx.getString(R.string.backup_err_permission_dest)
        }
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        profileRepository: FamilyProfileRepository,
        scanHistoryRepository: ScanHistoryRepository,
    ): String {
        val localizedCtx = AppLocaleManager.localizedContext(context)
        val appContext = context.applicationContext
        return try {
            val raw =
                withContext(Dispatchers.IO) {
                    val stream =
                        appContext.contentResolver.openInputStream(uri) ?: throw IOException("Missing stream")
                    stream.use { readBoundedUtf8(it, MAX_IMPORT_BYTES) }
                }
            if (raw == null) {
                return localizedCtx.getString(R.string.backup_err_too_large_limit)
            }
            val parsed =
                withContext(Dispatchers.Default) {
                    LabelRayBackupExporter.decodeSnapshot(raw)
                }.getOrNull()
            if (parsed == null) {
                localizedCtx.getString(R.string.backup_err_invalid_format)
            } else {
                val importedProfiles = profileRepository.upsertImportedProfiles(parsed.profiles)
                val (restoredScans, _) = scanHistoryRepository.restoreBackup(parsed.scans, parsed.barcodes)
                localizedCtx.getString(R.string.backup_restored_format, importedProfiles, restoredScans)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: OutOfMemoryError) {
            localizedCtx.getString(R.string.backup_err_oom)
        } catch (_: IOException) {
            localizedCtx.getString(R.string.backup_err_read)
        } catch (_: SecurityException) {
            localizedCtx.getString(R.string.backup_err_access_denied)
        } catch (_: SQLiteException) {
            localizedCtx.getString(R.string.backup_err_sqlite)
        } catch (_: RuntimeException) {
            localizedCtx.getString(R.string.backup_err_restore_failed)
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
