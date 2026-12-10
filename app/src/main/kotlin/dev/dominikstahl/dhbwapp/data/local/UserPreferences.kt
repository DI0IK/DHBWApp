package dev.dominikstahl.dhbwapp.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "user_preferences")

class UserPreferences(private val context: Context) {

    companion object {
        private val SELECTED_SITE = stringPreferencesKey("selected_site")
        private val SELECTED_COURSE = stringPreferencesKey("selected_course")
        private val USER_TYPE = stringPreferencesKey("user_type")
        private val DUALIS_COURSES_CACHE = stringPreferencesKey("dualis_courses_cache")
        private val DUALIS_OVERALL_CACHE = stringPreferencesKey("dualis_overall_cache")
        private val DUALIS_GPA_CACHE = stringPreferencesKey("dualis_gpa_cache")
        private val DUALIS_DOCUMENTS_CACHE = stringPreferencesKey("dualis_documents_cache")
        private val NEWEST_GRADE_INFO = stringPreferencesKey("newest_grade_info")
        private val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        private val CALENDAR_VIEW_MODE = booleanPreferencesKey("timetable_calendar_mode")
        private val PINNED_SHORTCUTS = stringSetPreferencesKey("pinned_shortcuts")
        private val DUALIS_LAST_SYNC_TIME = longPreferencesKey("dualis_last_sync_time")
        private val MOODLE_LAST_SYNC_TIME = longPreferencesKey("moodle_last_sync_time")
        private val LECTURES_LAST_SYNC_TIME = longPreferencesKey("lectures_last_sync_time")
        private val MENSA_LAST_SYNC_TIME = longPreferencesKey("mensa_last_sync_time")
        private val NEXTCLOUD_LAST_SYNC_TIME = longPreferencesKey("nextcloud_last_sync_time")
    }

    val selectedSite: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[SELECTED_SITE]
    }

    val selectedCourse: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[SELECTED_COURSE]
    }

    val userType: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[USER_TYPE]
    }

    val dualisCoursesCache: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[DUALIS_COURSES_CACHE]
    }

    val dualisOverallCache: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[DUALIS_OVERALL_CACHE]
    }

    val dualisGpaCache: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[DUALIS_GPA_CACHE]
    }

    val dualisDocumentsCache: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[DUALIS_DOCUMENTS_CACHE]
    }

    val dynamicColorEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[DYNAMIC_COLOR_ENABLED] ?: false
    }

    val calendarViewMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[CALENDAR_VIEW_MODE] ?: true
    }

    val pinnedShortcuts: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[PINNED_SHORTCUTS] ?: setOf("dualis", "rooms", "moodle")
    }

    val newestGradeInfo: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[NEWEST_GRADE_INFO]
    }

    val lastSyncTime: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[DUALIS_LAST_SYNC_TIME]
    }

    val moodleLastSyncTime: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[MOODLE_LAST_SYNC_TIME]
    }

    val lecturesLastSyncTime: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[LECTURES_LAST_SYNC_TIME]
    }

    val mensaLastSyncTime: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[MENSA_LAST_SYNC_TIME]
    }

    val nextcloudLastSyncTime: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[NEXTCLOUD_LAST_SYNC_TIME]
    }

    suspend fun setSelectedSite(site: String) {
        context.dataStore.edit { prefs ->
            prefs[SELECTED_SITE] = site
        }
    }

    suspend fun setSelectedCourse(course: String) {
        context.dataStore.edit { prefs ->
            prefs[SELECTED_COURSE] = course
        }
    }

    suspend fun setSelectedUserType(userType: String) {
        context.dataStore.edit { prefs ->
            prefs[USER_TYPE] = userType
        }
    }

    suspend fun setDualisCoursesCache(cache: String) {
        context.dataStore.edit { prefs ->
            prefs[DUALIS_COURSES_CACHE] = cache
        }
    }

    suspend fun setDualisOverallCache(cache: String) {
        context.dataStore.edit { prefs ->
            prefs[DUALIS_OVERALL_CACHE] = cache
        }
    }

    suspend fun setDualisGpaCache(cache: String) {
        context.dataStore.edit { prefs ->
            prefs[DUALIS_GPA_CACHE] = cache
        }
    }

    suspend fun setDualisDocumentsCache(cache: String) {
        context.dataStore.edit { prefs ->
            prefs[DUALIS_DOCUMENTS_CACHE] = cache
        }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[DYNAMIC_COLOR_ENABLED] = enabled
        }
    }

    suspend fun setCalendarViewMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[CALENDAR_VIEW_MODE] = enabled
        }
    }

    suspend fun togglePinnedShortcut(id: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[PINNED_SHORTCUTS] ?: setOf("dualis", "rooms", "moodle")
            prefs[PINNED_SHORTCUTS] = if (id in current) current - id else current + id
        }
    }

    suspend fun setNewestGradeInfo(info: String) {
        context.dataStore.edit { prefs ->
            prefs[NEWEST_GRADE_INFO] = info
        }
    }

    suspend fun setLastSyncTime(time: Long) {
        context.dataStore.edit { prefs ->
            prefs[DUALIS_LAST_SYNC_TIME] = time
        }
    }

    suspend fun setMoodleLastSyncTime(time: Long) {
        context.dataStore.edit { prefs ->
            prefs[MOODLE_LAST_SYNC_TIME] = time
        }
    }

    suspend fun setLecturesLastSyncTime(time: Long) {
        context.dataStore.edit { prefs ->
            prefs[LECTURES_LAST_SYNC_TIME] = time
        }
    }

    suspend fun setMensaLastSyncTime(time: Long) {
        context.dataStore.edit { prefs ->
            prefs[MENSA_LAST_SYNC_TIME] = time
        }
    }

    suspend fun setNextcloudLastSyncTime(time: Long) {
        context.dataStore.edit { prefs ->
            prefs[NEXTCLOUD_LAST_SYNC_TIME] = time
        }
    }

    suspend fun clearSelectedCourse() {
        context.dataStore.edit { prefs ->
            prefs.remove(SELECTED_COURSE)
        }
    }

    suspend fun clearDualisCache() {
        context.dataStore.edit { prefs ->
            prefs.remove(DUALIS_COURSES_CACHE)
            prefs.remove(DUALIS_OVERALL_CACHE)
            prefs.remove(DUALIS_GPA_CACHE)
            prefs.remove(DUALIS_DOCUMENTS_CACHE)
            prefs.remove(NEWEST_GRADE_INFO)
            prefs.remove(DUALIS_LAST_SYNC_TIME)
        }
    }

    suspend fun clearMoodleCache() {
        context.dataStore.edit { prefs ->
            prefs.remove(MOODLE_LAST_SYNC_TIME)
        }
    }

    suspend fun clearLecturesCache() {
        context.dataStore.edit { prefs ->
            prefs.remove(LECTURES_LAST_SYNC_TIME)
        }
    }

    suspend fun clearMensaCache() {
        context.dataStore.edit { prefs ->
            prefs.remove(MENSA_LAST_SYNC_TIME)
        }
    }

    suspend fun clearNextcloudCache() {
        context.dataStore.edit { prefs ->
            prefs.remove(NEXTCLOUD_LAST_SYNC_TIME)
        }
    }
}
