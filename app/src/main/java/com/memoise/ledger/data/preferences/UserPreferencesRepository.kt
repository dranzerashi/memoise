package com.memoise.ledger.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.memoise.ledger.domain.model.DatePurpose
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class DriveBackupSettings(
    val folderUri: String? = null,
    val dailyEnabled: Boolean = false,
    val windowStartMinute: Int = 1 * 60,
    val windowEndMinute: Int = 5 * 60,
    val lastBackupAt: Long? = null,
    val lastBackupError: String? = null,
)

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences",
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val themePreference: Flow<ThemePreference> = context.userPreferencesDataStore.data
        .map { preferences ->
            ThemePreference.fromStoredValue(preferences[THEME_PREFERENCE])
        }
    val recentSearches: Flow<List<String>> = context.userPreferencesDataStore.data
        .map { preferences ->
            preferences[RECENT_SEARCHES]
                ?.lineSequence()
                ?.map(String::trim)
                ?.filter(String::isNotBlank)
                ?.take(MAX_RECENT_SEARCHES)
                ?.toList()
                .orEmpty()
        }
    val defaultReminderMinute: Flow<Int> = context.userPreferencesDataStore.data
        .map { preferences -> preferences[DEFAULT_REMINDER_MINUTE] ?: DEFAULT_REMINDER_TIME }
    val defaultDatePurpose: Flow<DatePurpose> = context.userPreferencesDataStore.data
        .map { preferences ->
            preferences[DEFAULT_DATE_PURPOSE]
                ?.let { stored -> runCatching { DatePurpose.valueOf(stored) }.getOrNull() }
                ?: DatePurpose.EVENT
        }
    val driveBackupSettings: Flow<DriveBackupSettings> = context.userPreferencesDataStore.data
        .map { preferences ->
            DriveBackupSettings(
                folderUri = preferences[DRIVE_BACKUP_FOLDER_URI],
                dailyEnabled = preferences[DRIVE_BACKUP_DAILY_ENABLED] ?: false,
                windowStartMinute = preferences[DRIVE_BACKUP_WINDOW_START] ?: 60,
                windowEndMinute = preferences[DRIVE_BACKUP_WINDOW_END] ?: 300,
                lastBackupAt = preferences[DRIVE_BACKUP_LAST_AT],
                lastBackupError = preferences[DRIVE_BACKUP_LAST_ERROR],
            )
        }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[THEME_PREFERENCE] = preference.storedValue
        }
    }

    suspend fun rememberSearch(query: String) {
        val normalized = query.trim().replace(Regex("\\s+"), " ")
        if (normalized.isBlank()) return
        context.userPreferencesDataStore.edit { preferences ->
            val existing = preferences[RECENT_SEARCHES]
                ?.lineSequence()
                ?.map(String::trim)
                ?.filter(String::isNotBlank)
                .orEmpty()
            val updated = sequenceOf(normalized) + existing.filterNot {
                it.equals(normalized, ignoreCase = true)
            }
            preferences[RECENT_SEARCHES] = updated.take(MAX_RECENT_SEARCHES).joinToString("\n")
        }
    }

    suspend fun clearRecentSearches() {
        context.userPreferencesDataStore.edit { preferences ->
            preferences.remove(RECENT_SEARCHES)
        }
    }

    suspend fun setDefaultReminderMinute(minute: Int) {
        require(minute in 0 until MINUTES_PER_DAY)
        context.userPreferencesDataStore.edit { preferences ->
            preferences[DEFAULT_REMINDER_MINUTE] = minute
        }
    }

    suspend fun setDefaultDatePurpose(purpose: DatePurpose) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[DEFAULT_DATE_PURPOSE] = purpose.name
        }
    }

    suspend fun setDriveBackupFolder(uri: String?) {
        context.userPreferencesDataStore.edit { preferences ->
            if (uri == null) preferences.remove(DRIVE_BACKUP_FOLDER_URI)
            else preferences[DRIVE_BACKUP_FOLDER_URI] = uri
            preferences.remove(DRIVE_BACKUP_LAST_ERROR)
        }
    }

    suspend fun setDailyDriveBackupEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { preferences ->
            preferences[DRIVE_BACKUP_DAILY_ENABLED] = enabled
        }
    }

    suspend fun setDriveBackupWindow(startMinute: Int, endMinute: Int) {
        require(startMinute in 0 until MINUTES_PER_DAY && endMinute in 0 until MINUTES_PER_DAY)
        require(startMinute != endMinute)
        context.userPreferencesDataStore.edit { preferences ->
            preferences[DRIVE_BACKUP_WINDOW_START] = startMinute
            preferences[DRIVE_BACKUP_WINDOW_END] = endMinute
        }
    }

    suspend fun recordDriveBackupResult(completedAt: Long?, error: String?) {
        context.userPreferencesDataStore.edit { preferences ->
            if (completedAt != null) preferences[DRIVE_BACKUP_LAST_AT] = completedAt
            if (error == null) preferences.remove(DRIVE_BACKUP_LAST_ERROR)
            else preferences[DRIVE_BACKUP_LAST_ERROR] = error
        }
    }

    private companion object {
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val DEFAULT_REMINDER_MINUTE = intPreferencesKey("default_reminder_minute")
        val DEFAULT_DATE_PURPOSE = stringPreferencesKey("default_date_purpose")
        val DRIVE_BACKUP_FOLDER_URI = stringPreferencesKey("drive_backup_folder_uri")
        val DRIVE_BACKUP_DAILY_ENABLED = booleanPreferencesKey("drive_backup_daily_enabled")
        val DRIVE_BACKUP_WINDOW_START = intPreferencesKey("drive_backup_window_start")
        val DRIVE_BACKUP_WINDOW_END = intPreferencesKey("drive_backup_window_end")
        val DRIVE_BACKUP_LAST_AT = longPreferencesKey("drive_backup_last_at")
        val DRIVE_BACKUP_LAST_ERROR = stringPreferencesKey("drive_backup_last_error")
        const val MAX_RECENT_SEARCHES = 5
        const val DEFAULT_REMINDER_TIME = 9 * 60
        const val MINUTES_PER_DAY = 24 * 60
    }
}
