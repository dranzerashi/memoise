package com.memoise.ledger.data.backup

import androidx.room.RoomDatabase
import java.io.File
import java.util.UUID

object DatabaseSnapshotCreator {
    fun create(database: RoomDatabase, cacheDirectory: File): File {
        val db = database.openHelper.writableDatabase
        val cursor = db.query("SELECT sqlite_version()")
        val sqliteVersion = cursor.use { if (it.moveToFirst()) it.getString(0) else "0.0.0" }
        val version = sqliteVersion.split('.')
            .map { component -> component.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val major = version.getOrElse(0) { 0 }
        val minor = version.getOrElse(1) { 0 }
        check(major > 3 || major == 3 && minor >= 27) {
            "Complete database snapshots need a newer SQLite version. Use Export JSON instead."
        }

        val snapshot = File(cacheDirectory, "memoise-snapshot-${UUID.randomUUID()}.db")
        val escapedPath = snapshot.absolutePath.replace("'", "''")
        try {
            db.execSQL("VACUUM INTO '$escapedPath'")
            check(snapshot.isFile && snapshot.length() > 0L) {
                "The database snapshot could not be created."
            }
            return snapshot
        } catch (error: Exception) {
            snapshot.delete()
            throw error
        }
    }
}
