package com.memoise.ledger.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.room.Room
import com.memoise.ledger.data.database.MemoiseDatabase
import com.memoise.ledger.data.preferences.UserPreferencesRepository
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException

class DriveBackupService(
    private val context: Context,
    private val preferences: UserPreferencesRepository,
) {
    suspend fun createBackup(folderUri: Uri): Long {
        var snapshot: java.io.File? = null
        var backupDocument: Uri? = null
        val database = Room.databaseBuilder(
            context,
            MemoiseDatabase::class.java,
            "memoise-ledger.db",
        ).addMigrations(*MemoiseDatabase.ALL_MIGRATIONS).build()

        try {
            val rootDocumentId = DocumentsContract.getTreeDocumentId(folderUri)
            val rootDocumentUri = DocumentsContract.buildDocumentUriUsingTree(folderUri, rootDocumentId)
            val fileName = "Memoise-backup-${LocalDateTime.now().format(FILE_TIMESTAMP)}.db"
            val snapshotFile = DatabaseSnapshotCreator.create(database, context.cacheDir)
            snapshot = snapshotFile
            val createdDocument = DocumentsContract.createDocument(
                context.contentResolver,
                rootDocumentUri,
                "application/octet-stream",
                fileName,
            ) ?: error("Could not create a backup in the selected folder.")
            backupDocument = createdDocument

            val output = context.contentResolver.openOutputStream(createdDocument, "w")
                ?: error("Could not write to the selected folder.")
            output.use { destination ->
                snapshotFile.inputStream().use { source -> source.copyTo(destination) }
            }
            val completedAt = System.currentTimeMillis()
            preferences.recordDriveBackupResult(completedAt, null)
            return completedAt
        } catch (cancelled: CancellationException) {
            backupDocument?.let { runCatching { DocumentsContract.deleteDocument(context.contentResolver, it) } }
            throw cancelled
        } catch (error: Exception) {
            backupDocument?.let { runCatching { DocumentsContract.deleteDocument(context.contentResolver, it) } }
            val message = error.message?.takeIf(String::isNotBlank)
                ?: "Could not save a backup to the selected folder."
            preferences.recordDriveBackupResult(null, message)
            throw error
        } finally {
            snapshot?.delete()
            database.close()
        }
    }

    private companion object {
        val FILE_TIMESTAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss", Locale.ROOT)
    }
}
