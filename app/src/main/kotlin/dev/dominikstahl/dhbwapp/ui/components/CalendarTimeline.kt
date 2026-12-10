package dev.dominikstahl.dhbwapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.dominikstahl.dhbwapp.remote.models.RaplaLectureEvent
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PositionedLecture(
    val event: MergedLectureEvent,
    val startMinutes: Int,
    val endMinutes: Int,
    val column: Int,
    val totalColumns: Int,
)

internal fun parseEventMinutes(isoTime: String): Int? {
    return try {
        val localTime = OffsetDateTime.parse(isoTime)
            .atZoneSameInstant(ZoneId.systemDefault())
            .toLocalTime()
        localTime.hour * 60 + localTime.minute
    } catch (_: Exception) {
        val parts = isoTime.take(5).split(":")
        if (parts.size == 2) {
            val h = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            if (h != null && m != null) h * 60 + m else null
        } else null
    }
}

internal fun layoutDayEvents(events: List<MergedLectureEvent>): List<PositionedLecture> {
    if (events.isEmpty()) return emptyList()

    data class RawEntry(
        val event: MergedLectureEvent,
        val start: Int,
        val end: Int,
    )

    val sorted = events.mapNotNull { event ->
        val s = parseEventMinutes(event.startTime) ?: return@mapNotNull null
        val e = (parseEventMinutes(event.endTime) ?: (s + 90)).coerceAtLeast(s + 15)
        RawEntry(event, s, e)
    }.sortedWith(compareBy<RawEntry> { it.start }.thenBy { it.end })

    if (sorted.isEmpty()) return emptyList()

    // Partition into connected overlap clusters
    val clusters = mutableListOf<MutableList<RawEntry>>()
    var currentCluster = mutableListOf<RawEntry>()
    var clusterMaxEnd = -1

    for (entry in sorted) {
        if (currentCluster.isEmpty() || entry.start < clusterMaxEnd) {
            currentCluster.add(entry)
            clusterMaxEnd = maxOf(clusterMaxEnd, entry.end)
        } else {
            clusters.add(currentCluster)
            currentCluster = mutableListOf(entry)
            clusterMaxEnd = entry.end
        }
    }
    if (currentCluster.isNotEmpty()) {
        clusters.add(currentCluster)
    }

    val result = mutableListOf<PositionedLecture>()
    for (cluster in clusters) {
        val columnEndTimes = mutableListOf<Int>()
        val assignedColumns = mutableListOf<Int>()

        for (entry in cluster) {
            var placedCol = -1
            for (colIdx in columnEndTimes.indices) {
                if (columnEndTimes[colIdx] <= entry.start) {
                    placedCol = colIdx
                    columnEndTimes[colIdx] = entry.end
                    break
                }
            }
            if (placedCol == -1) {
                placedCol = columnEndTimes.size
                columnEndTimes.add(entry.end)
            }
            assignedColumns.add(placedCol)
        }

        val totalCols = columnEndTimes.size.coerceAtLeast(1)
        cluster.forEachIndexed { idx, entry ->
            result.add(
                PositionedLecture(
                    event = entry.event,
                    startMinutes = entry.start,
                    endMinutes = entry.end,
                    column = assignedColumns[idx],
                    totalColumns = totalCols,
                )
            )
        }
    }
    return result
}

@Composable
fun CalendarWeekStrip(
    weekMonday: LocalDate,
    selectedDay: LocalDate,
    weekLectures: Map<LocalDate, List<RaplaLectureEvent>>,
    onDaySelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now() }
    val days = remember(weekMonday) { (0L..5L).map { weekMonday.plusDays(it) } }
    val weekdayFmt = remember { DateTimeFormatter.ofPattern("EE", Locale.GERMANY) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        days.forEach { day ->
            val isSelected = day == selectedDay
            val isToday = day == today
            val dayEvents = weekLectures[day].orEmpty()
            val hasEvents = dayEvents.isNotEmpty()

            val containerColor = when {
                isSelected -> MaterialTheme.colorScheme.primary
                isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                else -> MaterialTheme.colorScheme.surface
            }
            val contentColor = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary
                isToday -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            }

            Surface(
                onClick = { onDaySelect(day) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = containerColor,
                contentColor = contentColor,
                border = if (!isSelected) {
                    BorderStroke(
                        width = if (isToday) 1.5.dp else 1.dp,
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    )
                } else null,
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = day.format(weekdayFmt).take(2),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) contentColor.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    !hasEvents -> androidx.compose.ui.graphics.Color.Transparent
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun DayTimelineGrid(
    day: LocalDate,
    events: List<MergedLectureEvent>,
    onLectureClick: (MergedLectureEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (events.isEmpty()) {
        DhbwEmptyState(
            title = "Freier Tag",
            message = "Am ${day.format(DateTimeFormatter.ofPattern("EEEE, dd.MM.", Locale.GERMANY))} stehen keine Vorlesungen an.",
            icon = Icons.Default.CalendarToday,
            modifier = modifier,
        )
        return
    }

    val positioned = remember(events) { layoutDayEvents(events) }
    val minHour = remember(positioned) {
        val earliest = positioned.minOfOrNull { it.startMinutes / 60 } ?: 8
        minOf(8, earliest)
    }
    val maxHour = remember(positioned) {
        val latest = positioned.maxOfOrNull { (it.endMinutes + 59) / 60 } ?: 19
        maxOf(19, latest)
    }
    val hourHeight = 68.dp
    val totalHeight = hourHeight * (maxHour - minHour)
    val timeLabelWidth = 50.dp
    val isToday = day == LocalDate.now()
    val nowMinutes = remember(day) {
        val now = LocalTime.now()
        now.hour * 60 + now.minute
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight)
        ) {
            // Hour grid lines & labels
            for (hour in minHour..maxHour) {
                val yOffset = hourHeight * (hour - minHour)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = yOffset),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = String.format(Locale.GERMANY, "%02d:00", hour),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(timeLabelWidth),
                    )
                    if (hour < maxHour) {
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 6.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        )
                    }
                }
            }

            // Positioned lecture blocks
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = timeLabelWidth, top = 6.dp),
            ) {
                val availableWidth = maxWidth
                positioned.forEach { item ->
                    val startOffsetMin = item.startMinutes - minHour * 60
                    val durationMin = (item.endMinutes - item.startMinutes).coerceAtLeast(30)
                    val topDp = hourHeight * (startOffsetMin / 60f)
                    val heightDp = (hourHeight * (durationMin / 60f) - 2.dp).coerceAtLeast(36.dp)
                    val colWidth = availableWidth / item.totalColumns
                    val leftDp = colWidth * item.column
                    val accentColor = getLectureColor(item.event.type)

                    Surface(
                        modifier = Modifier
                            .offset(x = leftDp, y = topDp)
                            .width((colWidth - 4.dp).coerceAtLeast(48.dp))
                            .height(heightDp)
                            .clickable { onLectureClick(item.event) },
                        shape = RoundedCornerShape(14.dp),
                        color = accentColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxSize()
                                    .background(accentColor)
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = item.event.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = if (durationMin >= 75) 2 else 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val roomText = item.event.rooms.joinToString(", ")
                                val timeText = "${item.event.startTime.let { parseEventMinutes(it)?.let { m -> String.format(Locale.GERMANY, "%02d:%02d", m / 60, m % 60) } ?: "" }}–${item.event.endTime.let { parseEventMinutes(it)?.let { m -> String.format(Locale.GERMANY, "%02d:%02d", m / 60, m % 60) } ?: "" }}"
                                Text(
                                    text = if (roomText.isNotBlank()) "$timeText • $roomText" else timeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Live current-time line on Today
                if (isToday && nowMinutes in (minHour * 60)..(maxHour * 60)) {
                    val nowOffsetDp = hourHeight * ((nowMinutes - minHour * 60) / 60f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = nowOffsetDp - 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.dp)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        }
    }
}
