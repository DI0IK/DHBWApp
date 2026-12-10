package dev.dominikstahl.dhbwapp.data.local

import dev.dominikstahl.dhbwapp.data.remote.DualisSemester
import dev.dominikstahl.dhbwapp.data.remote.DualisSemesterCourse
import org.junit.Assert.assertTrue
import org.junit.Test

class DataSyncWorkerGradeTest {

    @Test
    fun `findGradeChanges does not re-notify when same grade exists in another semester or already cached`() {
        val oldSemesters = listOf(
            DualisSemester(
                name = "WiSe 25/26",
                value = "sem1",
                courses = listOf(
                    DualisSemesterCourse(number = "T3INF3001", name = "Mathematik III", grade = "1,0", credits = "5,0")
                )
            ),
            DualisSemester(
                name = "SoSe 26",
                value = "sem2",
                courses = listOf(
                    DualisSemesterCourse(number = "T3INF3001", name = "Mathematik III", grade = "", credits = "5,0")
                )
            ),
        )

        val newSemesters = listOf(
            DualisSemester(
                name = "WiSe 25/26",
                value = "sem1",
                courses = listOf(
                    DualisSemesterCourse(number = "T3INF3001", name = "Mathematik III", grade = "1,0", credits = "5,0")
                )
            ),
            DualisSemester(
                name = "SoSe 26",
                value = "sem2",
                courses = listOf(
                    DualisSemesterCourse(number = "T3INF3001", name = "Mathematik III", grade = "noch nicht gesetzt", credits = "5,0")
                )
            ),
        )

        val changes = DataSyncWorker.findGradeChanges(oldSemesters, newSemesters)
        assertTrue(changes.isEmpty())
    }
}
