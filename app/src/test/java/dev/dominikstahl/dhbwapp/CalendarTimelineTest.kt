package dev.dominikstahl.dhbwapp.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarTimelineTest {

    private fun event(id: Int, start: String, end: String) = MergedLectureEvent(
        id = id,
        date = "2026-12-10",
        startTime = start,
        endTime = end,
        name = "Lecture $id",
        type = "Vorlesung",
        lecturers = emptyList(),
        rooms = listOf("A1.01"),
        courses = listOf("TINF24B"),
    )

    @Test
    fun `layoutDayEvents assigns single column to sequential events`() {
        val events = listOf(
            event(1, "09:00", "10:30"),
            event(2, "10:30", "12:00"),
        )

        val positioned = layoutDayEvents(events)

        assertEquals(2, positioned.size)
        assertEquals(1, positioned[0].totalColumns)
        assertEquals(0, positioned[0].column)
        assertEquals(1, positioned[1].totalColumns)
        assertEquals(0, positioned[1].column)
        assertEquals(540, positioned[0].startMinutes)
        assertEquals(630, positioned[0].endMinutes)
    }

    @Test
    fun `layoutDayEvents splits overlapping events into side-by-side columns`() {
        val events = listOf(
            event(1, "09:00", "11:00"),
            event(2, "10:00", "12:00"),
            event(3, "13:00", "14:30"),
        )

        val positioned = layoutDayEvents(events)

        assertEquals(3, positioned.size)
        assertEquals(2, positioned[0].totalColumns)
        assertEquals(0, positioned[0].column)
        assertEquals(2, positioned[1].totalColumns)
        assertEquals(1, positioned[1].column)
        assertEquals(1, positioned[2].totalColumns)
        assertEquals(0, positioned[2].column)
    }
}
