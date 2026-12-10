package dev.dominikstahl.dhbwapp.ui.mensa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.dominikstahl.dhbwapp.data.remote.ApiClient
import dev.dominikstahl.dhbwapp.remote.models.MenuDay
import dev.dominikstahl.dhbwapp.remote.models.MensaResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

import dev.dominikstahl.dhbwapp.data.repository.MensaRepository
import dev.dominikstahl.dhbwapp.data.local.UserPreferences
import kotlinx.coroutines.Job

data class MensaUiState(
    val menus: List<MensaResponse> = emptyList(),
    val selectedDayIndex: Int = 0,
    val loading: Boolean = false,
    val error: String? = null,
)

class MensaViewModel(
    private val mensaRepository: MensaRepository,
    private val userPreferences: UserPreferences,
    private var site: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MensaUiState())
    val uiState: StateFlow<MensaUiState> = _uiState

    private var currentMenuDays: List<MenuDay> = emptyList()

    private var collectionJob: Job? = null

    init {
        startFlowCollection()
    }

    fun setSite(newSite: String) {
        site = newSite
        startFlowCollection()
    }

    private fun startFlowCollection() {
        collectionJob?.cancel()
        if (site.isBlank()) return
        collectionJob = viewModelScope.launch {
            mensaRepository.getMensaMenu(site).collect { response ->
                currentMenuDays = response.firstOrNull()?.menus ?: emptyList()
                val todayIndex = findTodayIndex(currentMenuDays)
                _uiState.value = MensaUiState(menus = response, selectedDayIndex = todayIndex)
            }
        }
    }

    fun loadMenus() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true)
            try {
                mensaRepository.syncMensaMenu(site)
                userPreferences.setMensaLastSyncTime(System.currentTimeMillis())
                _uiState.value = _uiState.value.copy(loading = false, error = null)
            } catch (e: Exception) {
                val hasCachedData = currentMenuDays.isNotEmpty()
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    error = if (hasCachedData) null else (e.message ?: "Fehler beim Laden der Menüs"),
                )
            }
        }
    }

    fun previousDay() {
        val i = _uiState.value.selectedDayIndex
        if (i > 0) {
            _uiState.value = _uiState.value.copy(selectedDayIndex = i - 1)
        }
    }

    fun nextDay() {
        val i = _uiState.value.selectedDayIndex
        if (i < currentMenuDays.lastIndex) {
            _uiState.value = _uiState.value.copy(selectedDayIndex = i + 1)
        }
    }

    fun selectDay(index: Int) {
        if (index in currentMenuDays.indices) {
            _uiState.value = _uiState.value.copy(selectedDayIndex = index)
        }
    }

    private fun findTodayIndex(days: List<MenuDay>): Int {
        if (days.isEmpty()) return 0
        val today = LocalDate.now()
        return days.indexOfFirst {
            apiDateToLocalDate(it.date) == today
        }.coerceAtLeast(0)
    }

    companion object {
        private val berlinZone = ZoneId.of("Europe/Berlin")

        fun apiDateToLocalDate(dateString: String): LocalDate? {
            return try {
                OffsetDateTime.parse(dateString).atZoneSameInstant(berlinZone).toLocalDate()
            } catch (_: Exception) {
                try {
                    LocalDate.parse(dateString.substringBefore("T"))
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    class Factory(
        private val mensaRepository: MensaRepository,
        private val userPreferences: UserPreferences,
        private val site: String,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MensaViewModel(mensaRepository, userPreferences, site) as T
        }
    }
}
