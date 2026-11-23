package com.denberg28.buildmaker

import com.denberg28.buildmaker.data.SampleProjectFactory
import com.denberg28.buildmaker.domain.ReadinessEvaluator
import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.model.CaptureRole
import com.denberg28.buildmaker.model.MediaAsset
import com.denberg28.buildmaker.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadinessEvaluatorTest {

    @Test
    fun emptyDraftScoresZero() {
        val draft = BuildProject(title = "Minimal")
        val report = ReadinessEvaluator.evaluate(draft)
        assertEquals(0, report.scorePercent)
        assertFalse(report.isMarketingReady)
    }

    @Test
    fun completeProjectWithPhotoAndVideoScores100AndIsReady() {
        val sample = SampleProjectFactory.createSampleProject().copy(
            mediaAssets = listOf(
                MediaAsset(
                    type = MediaType.PHOTO,
                    role = CaptureRole.HERO_SHOT,
                    relativePath = "media/demo/hero.jpg",
                    caption = "Hero shot"
                ),
                MediaAsset(
                    type = MediaType.VIDEO,
                    role = CaptureRole.BENCH_DEMO,
                    relativePath = "media/demo/clip.mp4",
                    caption = "Bench demo"
                )
            )
        )
        val report = ReadinessEvaluator.evaluate(sample)
        assertEquals(100, report.scorePercent)
        assertEquals(0, report.blockingSchematicErrors)
        assertTrue(report.isMarketingReady)
    }
}
