package com.memoise.ledger.ui.ledger

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.memoise.ledger.data.repository.EntryRepository
import com.memoise.ledger.data.preferences.ThemePreference
import com.memoise.ledger.data.preferences.UserPreferencesRepository
import com.memoise.ledger.data.preferences.DriveBackupSettings
import com.memoise.ledger.data.backup.DriveBackupScheduler
import com.memoise.ledger.data.backup.DriveBackupService
import com.memoise.ledger.domain.model.DatePurpose
import com.memoise.ledger.domain.model.EntryStatus
import com.memoise.ledger.domain.model.LedgerEntry
import com.memoise.ledger.domain.model.LedgerActivity
import com.memoise.ledger.domain.model.LedgerChecklistItem
import com.memoise.ledger.domain.model.LedgerDescriptionBlock
import com.memoise.ledger.domain.model.LedgerNote
import com.memoise.ledger.domain.model.LedgerReminder
import com.memoise.ledger.domain.model.CaptureReminderDraft
import com.memoise.ledger.domain.model.LedgerRelationship
import com.memoise.ledger.domain.model.LedgerRecurrenceSeries
import com.memoise.ledger.domain.model.RecurrenceFrequency
import com.memoise.ledger.domain.model.RelationshipType
import com.memoise.ledger.domain.model.LedgerSearchMatch
import com.memoise.ledger.domain.model.SearchDateFilter
import com.memoise.ledger.domain.model.SearchRelationshipFilter
import com.memoise.ledger.domain.model.LedgerRestorePreview
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class EntryViewModel @Inject constructor(
    private val repository: EntryRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private var pendingRestoreJson: String? = null
    private var pendingDatabaseRestore: java.io.File? = null
    private val timelineAnchorGeneration = MutableStateFlow(0)
    val timelineEntries: Flow<PagingData<LedgerEntry>> = timelineAnchorGeneration
        .flatMapLatest { repository.observeTimelineEntries(LocalDate.now()) }
        .cachedIn(viewModelScope)

    fun reloadTimelineAroundToday() {
        timelineAnchorGeneration.update { it + 1 }
    }

    val entries: StateFlow<List<LedgerEntry>> = repository.observeEntries().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )
    val themePreference: StateFlow<ThemePreference> = userPreferencesRepository.themePreference.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemePreference.SYSTEM,
    )
    val recentSearches: StateFlow<List<String>> = userPreferencesRepository.recentSearches.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )
    val defaultReminderMinute: StateFlow<Int> = userPreferencesRepository.defaultReminderMinute.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 9 * 60,
    )
    val defaultDatePurpose: StateFlow<DatePurpose> = userPreferencesRepository.defaultDatePurpose.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DatePurpose.EVENT,
    )
    val driveBackupSettings: StateFlow<DriveBackupSettings> = userPreferencesRepository.driveBackupSettings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DriveBackupSettings(),
    )
    private val mutableDriveBackupInProgress = MutableStateFlow(false)
    val driveBackupInProgress: StateFlow<Boolean> = mutableDriveBackupInProgress

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch { userPreferencesRepository.setThemePreference(preference) }
    }

    fun rememberSearch(query: String) {
        viewModelScope.launch { userPreferencesRepository.rememberSearch(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { userPreferencesRepository.clearRecentSearches() }
    }

    fun setDefaultReminderMinute(minute: Int) {
        viewModelScope.launch { userPreferencesRepository.setDefaultReminderMinute(minute) }
    }

    fun setDefaultDatePurpose(purpose: DatePurpose) {
        viewModelScope.launch { userPreferencesRepository.setDefaultDatePurpose(purpose) }
    }

    fun setDriveBackupFolder(uri: Uri) {
        viewModelScope.launch {
            userPreferencesRepository.setDriveBackupFolder(uri.toString())
            DriveBackupScheduler.configure(context, userPreferencesRepository.driveBackupSettings.first())
        }
    }

    fun setDailyDriveBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setDailyDriveBackupEnabled(enabled)
            DriveBackupScheduler.configure(context, userPreferencesRepository.driveBackupSettings.first())
        }
    }

    fun setDriveBackupWindow(startMinute: Int, endMinute: Int) {
        viewModelScope.launch {
            userPreferencesRepository.setDriveBackupWindow(startMinute, endMinute)
            DriveBackupScheduler.configure(context, userPreferencesRepository.driveBackupSettings.first())
        }
    }

    fun backUpToDrive(onFinished: (Boolean, String?) -> Unit) {
        val folderUri = driveBackupSettings.value.folderUri?.let(Uri::parse)
        if (folderUri == null) {
            onFinished(false, "Choose a Google Drive folder first.")
            return
        }
        if (mutableDriveBackupInProgress.value) return
        viewModelScope.launch {
            mutableDriveBackupInProgress.value = true
            try {
                withContext(Dispatchers.IO) {
                    DriveBackupService(context, userPreferencesRepository).createBackup(folderUri)
                }
                onFinished(true, null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                onFinished(false, error.message ?: "Could not save the backup.")
            } finally {
                mutableDriveBackupInProgress.value = false
            }
        }
    }

    fun searchEntries(
        query: String,
        status: EntryStatus?,
        datePurpose: DatePurpose?,
        dateFilter: SearchDateFilter,
        dateFrom: LocalDate?,
        dateTo: LocalDate?,
        relationshipFilter: SearchRelationshipFilter,
    ) = repository.searchEntries(query, status, datePurpose, dateFilter, dateFrom, dateTo, relationshipFilter)

    fun exportJson(destination: Uri, onFinished: (Boolean) -> Unit) {
        viewModelScope.launch {
            val saved = try {
                val json = repository.exportJson()
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(destination, "wt")
                        ?: error("Could not open the selected file")
                    output.bufferedWriter(Charsets.UTF_8).use { it.write(json) }
                }
                true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                false
            }
            onFinished(saved)
        }
    }

    fun exportDatabaseSnapshot(destination: Uri, onFinished: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            var snapshot: java.io.File? = null
            try {
                val snapshotFile = withContext(Dispatchers.IO) { repository.createDatabaseSnapshot() }
                snapshot = snapshotFile
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(destination, "wt")
                        ?: error("Could not open the selected file")
                    output.use { stream -> snapshotFile.inputStream().use { it.copyTo(stream) } }
                }
                onFinished(true, null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                onFinished(false, error.message ?: "Could not create the database backup.")
            } finally {
                snapshot?.let { file ->
                    withContext(NonCancellable + Dispatchers.IO) { file.delete() }
                }
            }
        }
    }

    fun prepareRestore(uri: Uri, onPrepared: (LedgerRestorePreview?, String?) -> Unit) {
        viewModelScope.launch {
            try {
                pendingDatabaseRestore?.delete()
                pendingDatabaseRestore = null
                val json = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: error("Could not open the selected file")
                    input.bufferedReader(Charsets.UTF_8).use { it.readText() }
                }
                val preview = withContext(Dispatchers.Default) { repository.inspectBackup(json) }
                pendingRestoreJson = json
                onPrepared(preview, null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                pendingRestoreJson = null
                onPrepared(null, error.message ?: "Could not read this backup file.")
            }
        }
    }

    fun discardPreparedRestore() {
        pendingRestoreJson = null
        pendingDatabaseRestore?.delete()
        pendingDatabaseRestore = null
    }

    fun prepareDatabaseRestore(uri: Uri, onPrepared: (LedgerRestorePreview?, String?) -> Unit) {
        viewModelScope.launch {
            val snapshot = java.io.File(context.cacheDir, "memoise-import-${UUID.randomUUID()}.db")
            try {
                pendingRestoreJson = null
                pendingDatabaseRestore?.delete()
                pendingDatabaseRestore = null
                withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: error("Could not open the selected file")
                    input.use { source -> snapshot.outputStream().use { source.copyTo(it) } }
                }
                val preview = withContext(Dispatchers.IO) { repository.inspectDatabaseBackup(snapshot) }
                pendingDatabaseRestore = snapshot
                onPrepared(preview, null)
            } catch (cancelled: CancellationException) {
                snapshot.delete()
                throw cancelled
            } catch (error: Exception) {
                snapshot.delete()
                onPrepared(null, error.message ?: "Could not read this database backup.")
            }
        }
    }

    fun restorePrepared(onFinished: (Boolean, String?) -> Unit) {
        val json = pendingRestoreJson
        val snapshot = pendingDatabaseRestore
        if (json == null && snapshot == null) {
            onFinished(false, "Choose a backup file first.")
            return
        }
        viewModelScope.launch {
            try {
                if (json != null) repository.restoreBackup(json)
                else repository.restoreDatabaseSnapshot(checkNotNull(snapshot))
                pendingRestoreJson = null
                pendingDatabaseRestore?.delete()
                pendingDatabaseRestore = null
                onFinished(true, null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                onFinished(false, error.message ?: "Could not restore this backup.")
            }
        }
    }

    fun create(
        title: String,
        scheduledDate: LocalDate?,
        description: String? = null,
        reminderDraft: CaptureReminderDraft? = null,
        checklistItems: List<String> = emptyList(),
        datePurpose: DatePurpose = DatePurpose.EVENT,
        scheduledTime: LocalTime? = null,
        recurrenceFrequency: RecurrenceFrequency? = null,
        recurrenceEndDate: LocalDate? = null,
    ) {
        val entry = newEntry(title, scheduledDate, datePurpose = datePurpose, scheduledTime = scheduledTime) ?: return
        val reminder = reminderDraft?.let { reminderForCapture(entry, it) }
        viewModelScope.launch {
            repository.create(
                entry,
                description,
                reminder,
                checklistItems,
                recurrenceFrequency,
                recurrenceEndDate,
            )
        }
    }

    fun createRelated(
        parentId: String,
        type: RelationshipType,
        title: String,
        scheduledDate: LocalDate?,
        sourceContentId: String? = null,
        sourceChecklistItemIds: List<String> = emptyList(),
        description: String? = null,
        reminderDraft: CaptureReminderDraft? = null,
        checklistItems: List<String> = emptyList(),
        datePurpose: DatePurpose = DatePurpose.EVENT,
        scheduledTime: LocalTime? = null,
    ) {
        val sourceId = sourceContentId ?: sourceChecklistItemIds.singleOrNull()
        val entry = newEntry(
            title = title,
            scheduledDate = scheduledDate,
            sourceEntryId = if (sourceContentId != null || sourceChecklistItemIds.isNotEmpty()) parentId else null,
            sourceContentId = sourceId,
            datePurpose = datePurpose,
            scheduledTime = scheduledTime,
        ) ?: return
        val reminder = reminderDraft?.let { reminderForCapture(entry, it) }
        viewModelScope.launch {
            repository.createRelated(
                parentId,
                type,
                entry,
                sourceChecklistItemIds,
                description,
                reminder,
                checklistItems,
            )
        }
    }

    fun relationshipsFor(entryId: String) = repository.observeRelationships(entryId)
    fun checklistFor(entryId: String) = repository.observeChecklist(entryId)
    fun activitiesFor(entryId: String) = repository.observeActivities(entryId)
    fun descriptionBlocksFor(entryId: String) = repository.observeDescriptionBlocks(entryId)
    fun notesFor(entryId: String) = repository.observeNotes(entryId)
    fun remindersFor(entryId: String) = repository.observeReminders(entryId)
    fun recurrenceFor(seriesId: String?): Flow<LedgerRecurrenceSeries?> =
        seriesId?.let(repository::observeRecurrence) ?: flowOf(null)

    fun createRecurrence(entryId: String, frequency: RecurrenceFrequency, endDate: LocalDate?) {
        viewModelScope.launch { repository.createRecurrence(entryId, frequency, endDate) }
    }

    fun setRecurrenceEndDate(entryId: String, endDate: LocalDate?) {
        viewModelScope.launch { repository.setRecurrenceEndDate(entryId, endDate) }
    }

    fun stopRecurrence(entryId: String) {
        viewModelScope.launch { repository.stopRecurrence(entryId) }
    }

    fun skipRecurrenceOccurrence(entryId: String) {
        viewModelScope.launch { repository.skipRecurrenceOccurrence(entryId) }
    }

    fun deleteRecurrenceSeries(entryId: String) {
        viewModelScope.launch { repository.deleteRecurrenceSeries(entryId) }
    }

    fun addChecklistItem(entryId: String, title: String) {
        viewModelScope.launch { repository.addChecklistItem(entryId, title) }
    }

    fun updateChecklistItem(item: LedgerChecklistItem) {
        viewModelScope.launch { repository.updateChecklistItem(item) }
    }

    fun deleteChecklistItem(item: LedgerChecklistItem) {
        viewModelScope.launch { repository.deleteChecklistItem(item.id) }
    }

    fun addDescriptionBlock(entryId: String, content: String) {
        viewModelScope.launch { repository.addDescriptionBlock(entryId, content) }
    }

    fun updateDescriptionBlock(block: LedgerDescriptionBlock) {
        viewModelScope.launch { repository.updateDescriptionBlock(block) }
    }

    fun deleteDescriptionBlock(block: LedgerDescriptionBlock) {
        viewModelScope.launch { repository.deleteDescriptionBlock(block.id) }
    }

    fun addNote(entryId: String, content: String) {
        viewModelScope.launch { repository.addNote(entryId, content) }
    }

    fun updateNote(note: LedgerNote) {
        viewModelScope.launch { repository.updateNote(note) }
    }

    fun deleteNote(note: LedgerNote) {
        viewModelScope.launch { repository.deleteNote(note.id) }
    }

    fun addReminder(entryId: String, triggerAt: Long, relativeOffsetDays: Int?, minuteOfDay: Int?) {
        viewModelScope.launch {
            repository.addReminder(entryId, triggerAt, relativeOffsetDays, minuteOfDay)
        }
    }

    fun updateReminder(
        reminder: LedgerReminder,
        triggerAt: Long,
        relativeOffsetDays: Int?,
        minuteOfDay: Int?,
    ) {
        viewModelScope.launch {
            repository.updateReminder(reminder, triggerAt, relativeOffsetDays, minuteOfDay)
        }
    }

    fun setReminderEnabled(reminder: LedgerReminder, enabled: Boolean) {
        viewModelScope.launch { repository.setReminderEnabled(reminder, enabled) }
    }

    fun deleteReminder(reminder: LedgerReminder) {
        viewModelScope.launch { repository.deleteReminder(reminder.id) }
    }

    fun update(entry: LedgerEntry) {
        if (entry.title.isBlank()) return
        viewModelScope.launch {
            repository.save(entry.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun setStatus(entry: LedgerEntry, status: EntryStatus) {
        viewModelScope.launch { repository.setStatus(entry, status) }
    }

    fun setDate(entry: LedgerEntry, date: LocalDate?) {
        update(entry.copy(scheduledDate = date))
    }

    fun setDatePurpose(entry: LedgerEntry, purpose: DatePurpose) {
        update(entry.copy(datePurpose = purpose))
    }

    fun delete(entry: LedgerEntry) {
        viewModelScope.launch { repository.delete(entry.id) }
    }

    private fun newEntry(
        title: String,
        scheduledDate: LocalDate?,
        sourceEntryId: String? = null,
        sourceContentId: String? = null,
        datePurpose: DatePurpose = DatePurpose.EVENT,
        scheduledTime: LocalTime? = null,
    ): LedgerEntry? {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return null
        val now = System.currentTimeMillis()
        return LedgerEntry(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            datePurpose = datePurpose,
            scheduledDate = scheduledDate,
            scheduledTime = scheduledTime.takeIf { scheduledDate != null },
            sourceEntryId = sourceEntryId,
            sourceContentId = sourceContentId,
            createdAt = now,
            updatedAt = now,
        )
    }

    private fun reminderForCapture(
        entry: LedgerEntry,
        draft: CaptureReminderDraft,
    ): LedgerReminder {
        val reminderDate = draft.relativeOffsetDays?.let { offset ->
            requireNotNull(entry.scheduledDate) { "Add an entry date for a relative reminder." }
                .minusDays(offset.toLong())
        } ?: draft.customDate
        val minute = LocalTime.of(draft.minuteOfDay / 60, draft.minuteOfDay % 60)
        val now = System.currentTimeMillis()
        return LedgerReminder(
            id = UUID.randomUUID().toString(),
            entryId = entry.id,
            triggerAt = reminderDate.atTime(minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            enabled = true,
            relativeOffsetDays = draft.relativeOffsetDays,
            relativeMinuteOfDay = draft.relativeOffsetDays?.let { draft.minuteOfDay },
            createdAt = now,
            updatedAt = now,
        )
    }
}
