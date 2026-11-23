package com.denberg28.buildmaker

import com.denberg28.buildmaker.data.SampleProjectFactory
import com.denberg28.buildmaker.domain.MarketingExporter
import com.denberg28.buildmaker.model.BomItem
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketingExporterTest {

    @Test
    fun generatesCompleteMarkdownAndMarketingCopy() {
        val project = SampleProjectFactory.createSampleProject()
        val md = MarketingExporter.buildMarkdownDatasheet(project)
        val copy = MarketingExporter.buildSocialMarketingCopy(project)

        assertTrue(md.contains("# AirPulse C3 Bench Sensor Node"))
        assertTrue(md.contains("## Technical Specifications"))
        assertTrue(md.contains("## Bill of Materials (BOM)"))
        assertTrue(md.contains("## Wiring & Pinout Table"))
        assertTrue(md.contains("BME280"))
        assertTrue(copy.contains("AirPulse C3 Bench Sensor Node"))
        assertTrue(copy.contains("Low-cost modular BOM"))
    }

    @Test
    fun generatesWellFormedSvgWithNodesAndWires() {
        val project = SampleProjectFactory.createSampleProject()
        val svg = MarketingExporter.buildSchematicSvg(project)

        assertTrue(svg.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"))
        assertTrue(svg.contains("<svg "))
        assertTrue(svg.contains("ESP32-C3 SuperMini"))
        assertTrue(svg.contains("<path d=\"M "))
        assertTrue(svg.trim().endsWith("</svg>"))
    }

    @Test
    fun escapesSpecialCharactersInCsvExport() {
        val project = SampleProjectFactory.createSampleProject().copy(
            bomItems = listOf(
                BomItem(
                    name = "Sensor, \"Pro\" Edition",
                    partNumber = "S-100",
                    quantity = 2,
                    unitCostUsd = 1.5,
                    notes = "Line1, with comma"
                )
            )
        )
        val csv = MarketingExporter.buildBomCsv(project)
        assertTrue(csv.contains("\"Sensor, \"\"Pro\"\" Edition\""))
        assertTrue(csv.contains("\"Line1, with comma\""))
        assertTrue(csv.contains(",3.00,"))
    }
}
