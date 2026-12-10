package dev.dominikstahl.dhbwapp.ui.lectures

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.dominikstahl.dhbwapp.data.local.UserPreferences
import dev.dominikstahl.dhbwapp.data.repository.TimetableRepository
import dev.dominikstahl.dhbwapp.ui.components.DhbwEmptyState
import dev.dominikstahl.dhbwapp.ui.components.LectureDetailBottomSheet
import dev.dominikstahl.dhbwapp.ui.components.MergedLectureEvent
import dev.dominikstahl.dhbwapp.ui.components.StatusPill
import dev.dominikstahl.dhbwapp.ui.components.TimetableContent

@Composable
fun LecturesScreen(
    timetableRepository: TimetableRepository,
    userPreferences: UserPreferences,
    course: String,
    onEntityClick: (type: String, name: String) -> Unit,
) {
    val viewModel: LecturesViewModel = viewModel(
        factory = LecturesViewModel.Factory(timetableRepository, userPreferences, course),
    )
    LaunchedEffect(course) {
        viewModel.setCourse(course)
        viewModel.loadLectures()
    }
    val state by viewModel.uiState.collectAsState()
    val selectedWeek = viewModel.lectureWeeks.getOrNull(state.selectedWeekIndex)
    var selectedLecture by remember { mutableStateOf<MergedLectureEvent?>(null) }

    if (!viewModel.hasCourse()) {
        DhbwEmptyState(
            title = "Kein Kurs ausgewählt",
            message = "Wähle deinen Kurs in den Einstellungen aus, um deinen Vorlesungsplan zu sehen.",
            icon = Icons.Default.School,
        )
        return
    }

    val weekLectures = if (selectedWeek != null) viewModel.lecturesForWeek(selectedWeek) else emptyMap()
    val showTodayJump = viewModel.lectureWeeks.isNotEmpty() && state.selectedWeekIndex != state.todayWeekIndex

    Box(modifier = Modifier.fillMaxSize()) {
        TimetableContent(
            loading = state.loading,
            error = state.error,
            selectedWeekIndex = state.selectedWeekIndex,
            lectureWeeks = viewModel.lectureWeeks,
            weekLectures = weekLectures,
            onPreviousWeek = { viewModel.previousWeek() },
            onNextWeek = { viewModel.nextWeek() },
            onRefresh = { viewModel.loadLectures() },
            onRetry = { viewModel.loadLectures() },
            onLectureClick = { selectedLecture = it },
            headerContent = {
                LecturesHeader(
                    course = course,
                    lectureCount = weekLectures.values.sumOf { it.size },
                    showTodayJump = showTodayJump,
                    onJumpToToday = { viewModel.jumpToTodayWeek() },
                )
            }
        )

        if (selectedLecture != null) {
            LectureDetailBottomSheet(
                lecture = selectedLecture!!,
                onEntityClick = onEntityClick,
                onDismissRequest = { selectedLecture = null }
            )
        }
    }
}

@Composable
private fun LecturesHeader(
    course: String,
    lectureCount: Int,
    showTodayJump: Boolean,
    onJumpToToday: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Vorlesungen",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp),
            ) {
                StatusPill(
                    text = course,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                )
                if (lectureCount > 0) {
                    Text(
                        text = "$lectureCount Termine",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (showTodayJump) {
            Surface(
                onClick = onJumpToToday,
                shape = androidx.compose.foundation.shape.CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Default.Today,
                        contentDescription = null,
                        modifier = Modifier.padding(0.dp),
                    )
                    Text(
                        text = "Heute",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
