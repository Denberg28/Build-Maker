package com.denberg28.buildmaker

import com.denberg28.buildmaker.data.LocalProjectRepository
import com.denberg28.buildmaker.data.SampleProjectFactory
import com.denberg28.buildmaker.domain.ProjectImportResult
import com.denberg28.buildmaker.domain.ProjectWorkflowHelper
import com.denberg28.buildmaker.domain.ProjectWorkflowLimits
import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.model.CaptureRole
import com.denberg28.buildmaker.model.ComponentCatalog
import com.denberg28.buildmaker.model.MediaAsset
import com.denberg28.buildmaker.model.MediaType
import com.denberg28.buildmaker.model.ProjectStatus
import com.denberg28.buildmaker.model.SchematicDiagram
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ProjectWorkflowHelperTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun cloneForNewRevisionAdvancesLetterAndClearsMediaLinks() {
        val original = SampleProjectFactory.createSampleProject().copy(
            revision = "Rev B",
            status = ProjectStatus.VALIDATED,
            mediaAssets = listOf(
                MediaAsset(
                    type = MediaType.PHOTO,
                    role = CaptureRole.HERO_SHOT,
                    relativePath = "media/old/hero.jpg"
                )
            )
        )

        val cloned = ProjectWorkflowHelper.cloneForNewRevision(original)
        assertNotEquals(original.id, cloned.id)
        assertEquals("Rev C", cloned.revision)
        assertEquals(ProjectStatus.DRAFT, cloned.status)
        assertTrue(cloned.mediaAssets.isEmpty())
        assertEquals(original.bomItems.size, cloned.bomItems.size)
        assertEquals(original.schematic.wires.size, cloned.schematic.wires.size)
    }

    @Test
    fun syncSchematicToBomAddsMissingCatalogModulesWithoutDuplicates() {
        val mcu = ComponentCatalog.instantiate(
            ComponentCatalog.templates.first { it.id == "esp32_c3_supermini" },
            x = 20f,
            y = 40f
        )
        val buck = ComponentCatalog.instantiate(
            ComponentCatalog.templates.first { it.id == "buck_5v_3v3" },
            x = 320f,
            y = 40f
        )
        val project = BuildProject(
            title = "Power Node",
            schematic = SchematicDiagram(nodes = listOf(mcu, buck))
        )

        val firstSync = ProjectWorkflowHelper.syncSchematicToBom(project)
        assertEquals(2, firstSync.addedCount)
        assertEquals(2, firstSync.project.bomItems.size)
        assertEquals(3.25, firstSync.project.totalBomCostUsd, 0.001)

        val secondSync = ProjectWorkflowHelper.syncSchematicToBom(firstSync.project)
        assertEquals(0, secondSync.addedCount)
        assertEquals(2, secondSync.project.bomItems.size)
    }

    @Test
    fun parseImportedProjectJsonRestoresDataAndRejectsOversizedOrUnsupportedSchema() {
        val repo = LocalProjectRepository(tempFolder.newFolder("import_test"))
        val sample = SampleProjectFactory.createSampleProject().copy(
            mediaAssets = listOf(
                MediaAsset(
                    type = MediaType.PHOTO,
                    role = CaptureRole.HERO_SHOT,
                    relativePath = "media/orig/hero.jpg"
                )
            )
        )
        val encoded = repo.encodeProjectJson(sample)

        val imported = ProjectWorkflowHelper.parseImportedProjectJson(encoded)
        assertTrue(imported is ProjectImportResult.Success)
        val success = imported as ProjectImportResult.Success
        assertNotEquals(sample.id, success.project.id)
        assertEquals(sample.title, success.project.title)
        assertEquals(1, success.droppedMediaCount)
        assertTrue(success.project.mediaAssets.isEmpty())

        val futureSchema = encoded.replace("\"schemaVersion\": 1", "\"schemaVersion\": 99")
        assertTrue(ProjectWorkflowHelper.parseImportedProjectJson(futureSchema) is ProjectImportResult.Failure)

        val oversized = " ".repeat(ProjectWorkflowLimits.MAX_IMPORT_JSON_BYTES + 16)
        assertTrue(ProjectWorkflowHelper.parseImportedProjectJson(oversized) is ProjectImportResult.Failure)
    }

    @Test
    fun autoArrangePositionsModulesIntoCleanTwoColumnGrid() {
        val sample = SampleProjectFactory.createSampleProject()
        val arranged = ProjectWorkflowHelper.autoArrangeSchematic(sample)
        assertEquals(40f, arranged.schematic.nodes[0].x, 0.01f)
        assertEquals(360f, arranged.schematic.nodes[1].x, 0.01f)
        assertEquals(40f, arranged.schematic.nodes[2].x, 0.01f)
        assertEquals(280f, arranged.schematic.nodes[2].y, 0.01f)
    }
}
