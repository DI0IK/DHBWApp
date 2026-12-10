package dev.dominikstahl.dhbwapp.data.local

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.dominikstahl.dhbwapp.MainActivity
import dev.dominikstahl.dhbwapp.R
import dev.dominikstahl.dhbwapp.data.local.db.AppDatabase
import dev.dominikstahl.dhbwapp.data.repository.TimetableRepository
import dev.dominikstahl.dhbwapp.data.repository.MensaRepository
import dev.dominikstahl.dhbwapp.data.remote.ApiClient
import dev.dominikstahl.dhbwapp.data.remote.DualisClient
import dev.dominikstahl.dhbwapp.data.remote.DualisHtmlParser
import dev.dominikstahl.dhbwapp.data.remote.DualisSemester
import dev.dominikstahl.dhbwapp.data.remote.DualisSemesterCourse
import dev.dominikstahl.dhbwapp.data.local.MoodleSessionManager
import dev.dominikstahl.dhbwapp.data.local.NextcloudSessionManager
import dev.dominikstahl.dhbwapp.data.remote.MoodleClient
import dev.dominikstahl.dhbwapp.data.remote.NextcloudClient as NextcloudClientRemote
import dev.dominikstahl.dhbwapp.data.repository.MoodleRepository
import dev.dominikstahl.dhbwapp.data.repository.NextcloudRepository
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.first
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class DataSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        const val CHANNEL_ID = "dualis_updates"
        private const val NOTIFICATION_ID = 1001

        internal fun findGradeChanges(
            oldSemesters: List<DualisSemester>,
            newSemesters: List<DualisSemester>
        ): List<GradeChange> {
            val oldCoursesBySemAndKey = mutableMapOf<Pair<String, String>, DualisSemesterCourse>()
            val oldBestGradeByKey = mutableMapOf<String, String>()

            for (oldSem in oldSemesters) {
                for (oldCourse in oldSem.courses) {
                    val courseKey = "${oldCourse.number.trim().lowercase()}|${oldCourse.name.trim().lowercase()}"
                    oldCoursesBySemAndKey[oldSem.value to courseKey] = oldCourse
                    if (DualisHtmlParser.isMeaningfulGrade(oldCourse.grade)) {
                        oldBestGradeByKey[courseKey] = oldCourse.grade.trim()
                    }
                }
            }

            val changes = linkedMapOf<Pair<String, String>, GradeChange>()

            for (newSem in newSemesters) {
                for (newCourse in newSem.courses) {
                    val rawNewGrade = newCourse.grade.trim()
                    if (!DualisHtmlParser.isMeaningfulGrade(rawNewGrade)) continue

                    val courseKey = "${newCourse.number.trim().lowercase()}|${newCourse.name.trim().lowercase()}"
                    val oldCourse = oldCoursesBySemAndKey[newSem.value to courseKey]
                    val knownGrade = oldCourse?.grade?.trim()?.takeIf { DualisHtmlParser.isMeaningfulGrade(it) }
                        ?: oldBestGradeByKey[courseKey]

                    val formattedNewGrade = if (rawNewGrade.equals("b", ignoreCase = true) || rawNewGrade.equals("bestanden", ignoreCase = true)) {
                        "Bestanden"
                    } else {
                        rawNewGrade
                    }

                    when {
                        knownGrade == null -> {
                            changes[newCourse.name.trim().lowercase() to formattedNewGrade] =
                                GradeChange(newCourse.name, formattedNewGrade, isNew = true)
                        }
                        knownGrade != rawNewGrade -> {
                            changes[newCourse.name.trim().lowercase() to formattedNewGrade] =
                                GradeChange(newCourse.name, formattedNewGrade, isNew = false)
                        }
                    }
                }
            }
            return changes.values.toList()
        }
    }

    override suspend fun doWork(): Result {
        val userPreferences = UserPreferences(applicationContext)
        val selectedSite = userPreferences.selectedSite.first()
        val selectedCourse = userPreferences.selectedCourse.first()

        val httpClient = HttpClient {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                })
            }
        }

        val apiClient = ApiClient(httpClient)
        val database = AppDatabase.getDatabase(applicationContext)
        val timetableRepository = TimetableRepository(apiClient, database.lectureDao())
        val mensaRepository = MensaRepository(apiClient, database.mensaDao())

        var hasFailure = false

        // 1. Sync Timetable if configured
        if (!selectedCourse.isNullOrBlank()) {
            try {
                timetableRepository.syncLectures(selectedCourse)
                userPreferences.setLecturesLastSyncTime(System.currentTimeMillis())
            } catch (e: Exception) {
                e.printStackTrace()
                hasFailure = true
            }
        }

        // 2. Sync Mensa menu if configured
        if (!selectedSite.isNullOrBlank()) {
            try {
                mensaRepository.syncMensaMenu(selectedSite)
                userPreferences.setMensaLastSyncTime(System.currentTimeMillis())
            } catch (e: Exception) {
                e.printStackTrace()
                hasFailure = true
            }
        }

        // 3. Sync Dualis grades if credentials exist and auto-login is not paused
        val credentialsManager = DualisCredentialsManager(applicationContext)
        val creds = credentialsManager.getCredentials()
        if (creds != null && credentialsManager.canAutoLogin()) {
            val dualisClient = DualisClient(httpClient)
            try {
                // Log in
                val session = dualisClient.login(creds.first, creds.second)
                credentialsManager.recordLoginSuccess()

                // Get semesters
                val semesters = dualisClient.getSemesters(session)
                val updatedSemesters = mutableListOf<DualisSemester>()

                // Get courses for each semester
                for (sem in semesters) {
                    val courses = dualisClient.getCourses(session, sem.value)
                    updatedSemesters.add(sem.copy(courses = courses))
                }

                // Retrieve cache
                val cachedJson = userPreferences.dualisCoursesCache.first()
                val cachedSemesters = if (!cachedJson.isNullOrBlank()) {
                    try {
                        Json.decodeFromString<List<DualisSemester>>(cachedJson)
                    } catch (e: Exception) {
                        emptyList()
                    }
                } else {
                    emptyList()
                }

                // Compare & Find changes
                val changes = findGradeChanges(cachedSemesters, updatedSemesters)

                // Update cache
                val newCacheJson = Json.encodeToString(updatedSemesters)
                userPreferences.setDualisCoursesCache(newCacheJson)

                // Process changes (only if it is not the first sync/missing cache)
                if (cachedSemesters.isNotEmpty() && changes.isNotEmpty()) {
                    val newestChange = changes.first()
                    val gradeDisplay = if (newestChange.grade.equals("b", ignoreCase = true) || newestChange.grade.equals("bestanden", ignoreCase = true)) {
                        "✓ Bestanden"
                    } else {
                        newestChange.grade
                    }
                    userPreferences.setNewestGradeInfo("${newestChange.courseName} ($gradeDisplay)")

                    sendNotifications(changes)
                }

                userPreferences.setLastSyncTime(System.currentTimeMillis())
            } catch (e: dev.dominikstahl.dhbwapp.data.remote.DualisAuthException) {
                e.printStackTrace()
                credentialsManager.recordAuthFailure()
                // Do not mark as retryable failure to avoid locking the Dualis account
            } catch (e: Exception) {
                e.printStackTrace()
                hasFailure = true
            }
        }

        // 4. Sync Moodle if session exists
        val moodleSessionManager = MoodleSessionManager(applicationContext)
        val moodleSession = moodleSessionManager.getSession()
        if (moodleSession != null) {
            val moodleClient = MoodleClient(httpClient)
            val moodleRepository = MoodleRepository(moodleClient, database.moodleDao())
            try {
                moodleRepository.syncMoodle(moodleSession.siteUrl, moodleSession.token, moodleSession.userId)
                userPreferences.setMoodleLastSyncTime(System.currentTimeMillis())
            } catch (e: Exception) {
                e.printStackTrace()
                hasFailure = true
            }
        }

        // 5. Sync Nextcloud if session exists
        val nextcloudSessionManager = NextcloudSessionManager(applicationContext)
        val nextcloudConfig = nextcloudSessionManager.getConfig()
        if (nextcloudConfig != null) {
            val nextcloudHttpClient = HttpClient(io.ktor.client.engine.okhttp.OkHttp) {
                engine { config { followRedirects(true) } }
            }
            val nextcloudClient = NextcloudClientRemote(nextcloudHttpClient)
            val nextcloudRepository = NextcloudRepository(nextcloudClient, nextcloudSessionManager, database.nextcloudDao())
            try {
                nextcloudRepository.syncAllFilesRecursive()
                userPreferences.setNextcloudLastSyncTime(System.currentTimeMillis())
            } catch (e: Exception) {
                e.printStackTrace()
                hasFailure = true
            } finally {
                nextcloudHttpClient.close()
            }
        }

        httpClient.close()

        return if (hasFailure) {
            Result.retry()
        } else {
            Result.success()
        }
    }

    private fun sendNotifications(changes: List<GradeChange>) {
        if (ActivityCompat.checkSelfPermission(
                applicationContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notificationManager = NotificationManagerCompat.from(applicationContext)

        if (changes.size == 1) {
            val change = changes.first()
            val text = if (change.isNew) {
                "Neue Note eingetragen: ${change.grade}"
            } else {
                "Note aktualisiert: ${change.grade}"
            }
            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info) // System default icon
                .setContentTitle(change.courseName)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            notificationManager.notify(NOTIFICATION_ID, notification)
        } else {
            val title = "Neue Noten in Dualis"
            val text = "${changes.size} Änderungen bei Ihren Noten gefunden."
            val inboxStyle = NotificationCompat.InboxStyle().setBigContentTitle(title)
            for (change in changes) {
                inboxStyle.addLine("${change.courseName}: ${change.grade}")
            }

            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(inboxStyle)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            notificationManager.notify(NOTIFICATION_ID, notification)
        }
    }

    internal data class GradeChange(
        val courseName: String,
        val grade: String,
        val isNew: Boolean
    )
}
