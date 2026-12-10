package dev.dominikstahl.dhbwapp.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DualisHtmlParserTest {

    @Test
    fun `deduplicateSemesterCourses merges graded and ungraded duplicates`() {
        val input = listOf(
            DualisSemesterCourse(
                number = "T3INF1001",
                name = "Mathematik I",
                grade = "",
                credits = "5,0",
                examLink = "/link-ungraded",
            ),
            DualisSemesterCourse(
                number = "T3INF1001",
                name = "Mathematik  I",
                grade = "1,7",
                credits = "",
                examLink = "/link-graded",
            ),
            DualisSemesterCourse(
                number = "T3INF1002",
                name = "Programmieren",
                grade = "noch nicht gesetzt",
                credits = "8,0",
                examLink = null,
            ),
        )

        val result = DualisHtmlParser.deduplicateSemesterCourses(input)

        assertEquals(2, result.size)
        val math = result[0]
        assertEquals("1,7", math.grade)
        assertEquals("5,0", math.credits)
        assertEquals("/link-graded", math.examLink)
        assertEquals("T3INF1002", result[1].number)
    }

    @Test
    fun `deduplicateOverallCourses prefers graded and passed entry`() {
        val input = listOf(
            DualisOverallCourse(
                moduleID = "T3INF2001",
                moduleName = "Software Engineering",
                credits = "6,0",
                grade = "noch nicht gesetzt",
                passed = false,
            ),
            DualisOverallCourse(
                moduleID = "T3INF2001",
                moduleName = "Software Engineering",
                credits = "6,0",
                grade = "2,0",
                passed = true,
            ),
        )

        val result = DualisHtmlParser.deduplicateOverallCourses(input)

        assertEquals(1, result.size)
        assertEquals("2,0", result[0].grade)
        assertTrue(result[0].passed)
    }
}
