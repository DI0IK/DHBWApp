package dev.dominikstahl.dhbwapp.ui.nextcloud

import dev.dominikstahl.dhbwapp.data.remote.NextcloudFile
import org.junit.Assert.assertEquals
import org.junit.Test

class NextcloudSortingTest {

    @Test
    fun `sortFiles always places directories before files regardless of sort mode`() {
        val files = listOf(
            NextcloudFile(path = "/z.pdf", name = "z.pdf", isDirectory = false, size = 500, lastModified = "2026-12-01", contentType = "application/pdf"),
            NextcloudFile(path = "/a-dir", name = "a-dir", isDirectory = true, size = 0, lastModified = "2026-11-01", contentType = null),
            NextcloudFile(path = "/b.txt", name = "b.txt", isDirectory = false, size = 100, lastModified = "2026-12-10", contentType = "text/plain"),
            NextcloudFile(path = "/m-dir", name = "m-dir", isDirectory = true, size = 0, lastModified = "2026-10-01", contentType = null),
        )

        val byName = NextcloudViewModel.sortFiles(files, NextcloudSortOrder.NAME)
        assertEquals(listOf("a-dir", "m-dir", "b.txt", "z.pdf"), byName.map { it.name })

        val byDate = NextcloudViewModel.sortFiles(files, NextcloudSortOrder.DATE)
        assertEquals(listOf("a-dir", "m-dir", "b.txt", "z.pdf"), byDate.map { it.name })

        val bySize = NextcloudViewModel.sortFiles(files, NextcloudSortOrder.SIZE)
        assertEquals(listOf("a-dir", "m-dir", "z.pdf", "b.txt"), bySize.map { it.name })
    }
}
