package com.denberg28.buildmaker

import com.denberg28.buildmaker.data.LocalProjectRepository
import com.denberg28.buildmaker.data.SampleProjectFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File

class LocalProjectRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun upsertReloadAndDeletePersistsCleanly() {
        val repo = LocalProjectRepository(tempFolder.newFolder("bm_store"))
        val sample = SampleProjectFactory.createSampleProject()

        repo.upsertProject(sample)
        val loaded = repo.loadAll()

        assertNull(loaded.recoveryNotice)
        assertEquals(1, loaded.projects.size)
        assertEquals(sample.title, loaded.projects.first().title)
        assertEquals(sample.schematic.wires.size, loaded.projects.first().schematic.wires.size)

        val (mediaFile, relPath) = repo.importMediaStream(
            projectId = sample.id,
            prefix = "hero",
            extension = "jpg",
            input = ByteArrayInputStream(byteArrayOf(1, 2, 3, 4))
        )
        assertTrue(mediaFile.exists())
        assertNotNull(repo.resolveMediaFile(relPath))
        assertNull(repo.resolveMediaFile("../outside.txt"))

        repo.deleteProject(sample.id)
        assertTrue(repo.loadAll().projects.isEmpty())
        assertTrue(!mediaFile.exists())
    }

    @Test
    fun quarantinesCorruptJsonAndRecoversGracefully() {
        val dir = tempFolder.newFolder("bm_corrupt")
        File(dir, LocalProjectRepository.STORE_FILENAME).writeText("{corrupt_json:::", Charsets.UTF_8)

        val repo = LocalProjectRepository(dir)
        val loaded = repo.loadAll()

        assertTrue(loaded.projects.isEmpty())
        assertNotNull(loaded.recoveryNotice)
        val backups = dir.listFiles { f -> f.name.startsWith("projects.corrupt.") }
        assertTrue(backups != null && backups.isNotEmpty())
    }
}
