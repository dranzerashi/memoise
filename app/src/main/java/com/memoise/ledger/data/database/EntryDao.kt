package com.memoise.ledger.data.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import androidx.paging.PagingSource
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {
    @Query(
        """SELECT * FROM ledger_entries
            ORDER BY CASE WHEN scheduledDate IS NULL THEN 1 ELSE 0 END,
                     scheduledDate ASC,
                     CASE WHEN scheduledTime IS NULL THEN 1 ELSE 0 END,
                     scheduledTime ASC,
                     createdAt ASC""",
    )
    fun observeAll(): Flow<List<EntryEntity>>

    @Query(
        """SELECT * FROM ledger_entries
            WHERE scheduledDate IS NOT NULL
            ORDER BY scheduledDate ASC,
                     CASE WHEN scheduledTime IS NULL THEN 1 ELSE 0 END,
                     scheduledTime ASC,
                     createdAt ASC,
                     id ASC""",
    )
    fun pageTimeline(): PagingSource<Int, EntryEntity>

    @Query(
        """SELECT * FROM ledger_entries
            WHERE scheduledDate = :epochDay
            ORDER BY CASE WHEN scheduledTime IS NULL THEN 1 ELSE 0 END,
                     scheduledTime ASC,
                     createdAt ASC,
                     id ASC""",
    )
    suspend fun entriesOnDay(epochDay: Long): List<EntryEntity>

    @Query("SELECT COUNT(*) FROM ledger_entries WHERE scheduledDate < :epochDay")
    suspend fun countScheduledBefore(epochDay: Long): Int

    @Query("SELECT id FROM ledger_entries WHERE id = :id LIMIT 1")
    suspend fun findId(id: String): String?

    @Query("SELECT * FROM ledger_entries WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): EntryEntity?

    @Query("SELECT * FROM ledger_entries WHERE recurrenceSeriesId = :seriesId")
    suspend fun findByRecurrenceSeries(seriesId: String): List<EntryEntity>

    @Upsert
    suspend fun upsert(entry: EntryEntity)

    @Query("DELETE FROM ledger_entries WHERE id = :id")
    suspend fun deleteById(id: String)
}
