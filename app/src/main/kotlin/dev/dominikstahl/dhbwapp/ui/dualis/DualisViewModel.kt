package dev.dominikstahl.dhbwapp.ui.dualis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.dominikstahl.dhbwapp.data.local.DualisCredentialsManager
import dev.dominikstahl.dhbwapp.data.local.UserPreferences
import dev.dominikstahl.dhbwapp.data.remote.DualisClient
import dev.dominikstahl.dhbwapp.data.remote.DualisDocument
import dev.dominikstahl.dhbwapp.data.remote.DualisGPA
import dev.dominikstahl.dhbwapp.data.remote.DualisHtmlParser
import dev.dominikstahl.dhbwapp.data.remote.DualisOverallData
import dev.dominikstahl.dhbwapp.data.remote.DualisSemester
import dev.dominikstahl.dhbwapp.data.remote.DualisSemesterCourse
import dev.dominikstahl.dhbwapp.data.remote.DualisSession
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import androidx.work.WorkManager
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString

enum class DualisFilter(val label: String) {
    ALL("Alle"),
    PASSED("Bestanden"),
    OPEN("Offen"),
}

data class DualisUiState(
    val isLoggedIn: Boolean = false,
    val isAutoLoggingIn: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    val loginError: String? = null,
    val semesters: List<DualisSemester> = emptyList(),
    val selectedSemesterIndex: Int = 0,
    val overallData: DualisOverallData? = null,
    val gpa: DualisGPA? = null,
    val documents: List<DualisDocument> = emptyList(),
    val isLocked: Boolean = false,
    val workerState: String? = null,
    val lastSyncTime: Long? = null,
    val searchQuery: String = "",
    val filter: DualisFilter = DualisFilter.ALL,
)

class DualisViewModel(
    private val dualisClient: DualisClient,
    private val credentialsManager: DualisCredentialsManager,
    private val userPreferences: UserPreferences,
    private val workManager: WorkManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(DualisUiState())
    val uiState: StateFlow<DualisUiState> = _uiState

    private var session: DualisSession? = null

    init {
        checkSavedCredentials()
        viewModelScope.launch {
            workManager.getWorkInfosForUniqueWorkFlow("DualisUpdateWork").collect { workInfos ->
                val stateStr = workInfos.firstOrNull()?.state?.name ?: "Inaktiv"
                _uiState.value = _uiState.value.copy(workerState = stateStr)
            }
        }
        viewModelScope.launch {
            userPreferences.lastSyncTime.collect { time ->
                _uiState.value = _uiState.value.copy(lastSyncTime = time)
            }
        }
        viewModelScope.launch {
            userPreferences.dualisCoursesCache.collect { cacheJson ->
                if (!cacheJson.isNullOrBlank() && _uiState.value.semesters.isEmpty()) {
                    try {
                        val parsed = Json.decodeFromString<List<DualisSemester>>(cacheJson).map { sem ->
                            sem.copy(courses = DualisHtmlParser.deduplicateSemesterCourses(sem.courses))
                        }
                        _uiState.value = _uiState.value.copy(semesters = parsed)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
        viewModelScope.launch {
            userPreferences.dualisOverallCache.collect { cacheJson ->
                if (!cacheJson.isNullOrBlank() && _uiState.value.overallData == null) {
                    try {
                        val parsed = Json.decodeFromString<DualisOverallData>(cacheJson)
                        _uiState.value = _uiState.value.copy(
                            overallData = parsed.copy(
                                courses = DualisHtmlParser.deduplicateOverallCourses(parsed.courses)
                            )
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
        viewModelScope.launch {
            userPreferences.dualisGpaCache.collect { cacheJson ->
                if (!cacheJson.isNullOrBlank() && _uiState.value.gpa == null) {
                    try {
                        val parsed = Json.decodeFromString<DualisGPA>(cacheJson)
                        _uiState.value = _uiState.value.copy(gpa = parsed)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
        viewModelScope.launch {
            userPreferences.dualisDocumentsCache.collect { cacheJson ->
                if (!cacheJson.isNullOrBlank() && _uiState.value.documents.isEmpty()) {
                    try {
                        val parsed = Json.decodeFromString<List<DualisDocument>>(cacheJson)
                        _uiState.value = _uiState.value.copy(documents = parsed)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun updateFilter(filter: DualisFilter) {
        _uiState.value = _uiState.value.copy(filter = filter)
    }

    private fun checkSavedCredentials() {
        val creds = credentialsManager.getCredentials()
        if (creds != null && credentialsManager.canAutoLogin()) {
            _uiState.value = _uiState.value.copy(isLocked = true)
        } else if (creds != null) {
            _uiState.value = _uiState.value.copy(
                isLocked = false,
                loginError = "Automatischer Login pausiert (zu viele Fehlversuche). Bitte Zugangsdaten erneut eingeben."
            )
        }
    }

    fun unlockAndLogin() {
        val creds = credentialsManager.getCredentials()
        if (creds != null) {
            if (!credentialsManager.canAutoLogin()) {
                _uiState.value = _uiState.value.copy(
                    isLocked = false,
                    isAutoLoggingIn = false,
                    loading = false,
                    loginError = "Automatischer Login pausiert (zu viele Fehlversuche). Bitte Zugangsdaten erneut eingeben."
                )
                return
            }
            _uiState.value = _uiState.value.copy(isLocked = false, isAutoLoggingIn = true, loading = true)
            viewModelScope.launch {
                try {
                    val newSession = dualisClient.login(creds.first, creds.second)
                    credentialsManager.recordLoginSuccess()
                    session = newSession
                    _uiState.value = _uiState.value.copy(
                        isLoggedIn = true,
                        isAutoLoggingIn = false,
                        loginError = null
                    )
                    loadData()
                } catch (e: dev.dominikstahl.dhbwapp.data.remote.DualisAuthException) {
                    val disabled = credentialsManager.recordAuthFailure()
                    _uiState.value = _uiState.value.copy(
                        isAutoLoggingIn = false,
                        loading = false,
                        loginError = if (disabled) {
                            "Automatischer Login zum Schutz deines Accounts pausiert. Bitte Zugangsdaten erneut eingeben."
                        } else {
                            "Automatischer Login fehlgeschlagen: ${e.message}"
                        }
                    )
                } catch (e: Exception) {
                    _uiState.value = _uiState.value.copy(
                        isAutoLoggingIn = false,
                        loading = false,
                        loginError = "Automatischer Login fehlgeschlagen: ${e.message}"
                    )
                }
            }
        }
    }

    fun login(email: String, password: String) {
        _uiState.value = _uiState.value.copy(loading = true, loginError = null)
        viewModelScope.launch {
            try {
                val newSession = dualisClient.login(email, password)
                session = newSession
                credentialsManager.saveCredentials(email, password)
                credentialsManager.recordLoginSuccess()
                _uiState.value = _uiState.value.copy(
                    isLoggedIn = true,
                    loading = false,
                    loginError = null
                )
                loadData()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    loginError = e.message ?: "Login fehlgeschlagen"
                )
            }
        }
    }

    fun logout() {
        credentialsManager.clearCredentials()
        session = null
        _uiState.value = DualisUiState()
        viewModelScope.launch {
            userPreferences.clearDualisCache()
        }
    }

    fun loadData() {
        val currentSession = session ?: return
        _uiState.value = _uiState.value.copy(loading = true, error = null)
        viewModelScope.launch {
            try {
                val (semesterList, overall, gpaData, docList) = coroutineScope {
                    val semestersDeferred = async { dualisClient.getSemesters(currentSession) }
                    val overallDeferred = async { dualisClient.getOverallData(currentSession) }
                    val gpaDeferred = async { dualisClient.getGPA(currentSession) }
                    val docsDeferred = async { dualisClient.getDocuments(currentSession) }
                    listOf(
                        semestersDeferred.await(),
                        overallDeferred.await(),
                        gpaDeferred.await(),
                        docsDeferred.await(),
                    )
                }.let {
                    @Suppress("UNCHECKED_CAST")
                    Quad(
                        it[0] as List<DualisSemester>,
                        it[1] as DualisOverallData,
                        it[2] as DualisGPA,
                        it[3] as List<DualisDocument>,
                    )
                }

                val existingByValue = _uiState.value.semesters.associateBy { it.value }
                val mergedSemesters = semesterList.map { sem ->
                    val prev = existingByValue[sem.value]
                    if (sem.courses.isEmpty() && prev != null && prev.courses.isNotEmpty()) {
                        sem.copy(courses = prev.courses)
                    } else {
                        sem
                    }
                }

                _uiState.value = _uiState.value.copy(
                    semesters = mergedSemesters,
                    overallData = overall,
                    gpa = gpaData,
                    documents = docList,
                    selectedSemesterIndex = 0,
                    loading = false
                )

                try {
                    userPreferences.setDualisCoursesCache(Json.encodeToString(mergedSemesters))
                    userPreferences.setDualisOverallCache(Json.encodeToString(overall))
                    userPreferences.setDualisGpaCache(Json.encodeToString(gpaData))
                    userPreferences.setDualisDocumentsCache(Json.encodeToString(docList))
                    userPreferences.setLastSyncTime(System.currentTimeMillis())
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                // Auto-load courses for the first semester if available
                if (semesterList.isNotEmpty()) {
                    loadCoursesForSemester(0)
                }
            } catch (e: Exception) {
                val hasCache = _uiState.value.semesters.isNotEmpty() || _uiState.value.overallData != null
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    error = if (hasCache) null else ("Fehler beim Laden der Daten: ${e.message}")
                )
            }
        }
    }

    fun selectSemester(index: Int) {
        if (index in _uiState.value.semesters.indices) {
            _uiState.value = _uiState.value.copy(selectedSemesterIndex = index)
            loadCoursesForSemester(index)
        }
    }

    private fun loadCoursesForSemester(index: Int) {
        val currentSession = session ?: return
        val semester = _uiState.value.semesters.getOrNull(index) ?: return
        
        // If courses are already loaded, we don't strictly need to reload, but we can do it to refresh
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true)
            try {
                val courses = dualisClient.getCourses(currentSession, semester.value)
                val updatedSemesters = _uiState.value.semesters.toMutableList()
                updatedSemesters[index] = semester.copy(courses = courses)
                
                _uiState.value = _uiState.value.copy(
                    semesters = updatedSemesters,
                    loading = false
                )
                
                // Cache updated semesters (containing course grades)
                try {
                    val cacheJson = Json.encodeToString(updatedSemesters)
                    userPreferences.setDualisCoursesCache(cacheJson)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            } catch (e: Exception) {
                // If it fails, we keep the previous semester list and just clear loading
                _uiState.value = _uiState.value.copy(
                    loading = false
                )
            }
        }
    }

    fun loadExamsForCourse(semesterIndex: Int, courseIndex: Int) {
        val currentSession = session ?: return
        val semester = _uiState.value.semesters.getOrNull(semesterIndex) ?: return
        val course = semester.courses.getOrNull(courseIndex) ?: return
        val link = course.examLink ?: return

        // Skip loading if exams already loaded
        if (course.exams.isNotEmpty()) return

        viewModelScope.launch {
            try {
                val exams = dualisClient.getExams(currentSession, link)
                val updatedCourses = semester.courses.toMutableList()
                updatedCourses[courseIndex] = course.copy(exams = exams)
                
                val updatedSemesters = _uiState.value.semesters.toMutableList()
                updatedSemesters[semesterIndex] = semester.copy(courses = updatedCourses)

                _uiState.value = _uiState.value.copy(
                    semesters = updatedSemesters
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Fehler beim Laden der Prüfungsdetails: ${e.message}"
                )
            }
        }
    }

    class Factory(
        private val dualisClient: DualisClient,
        private val credentialsManager: DualisCredentialsManager,
        private val userPreferences: UserPreferences,
        private val workManager: WorkManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DualisViewModel(dualisClient, credentialsManager, userPreferences, workManager) as T
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
