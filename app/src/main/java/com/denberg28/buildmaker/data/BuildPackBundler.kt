package com.denberg28.buildmaker.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.denberg28.buildmaker.domain.MarketingExporter
import com.denberg28.buildmaker.domain.ReadinessEvaluator
import com.denberg28.buildmaker.domain.SchematicValidator
import com.denberg28.buildmaker.model.BuildProject
import com.denberg28.buildmaker.model.CaptureRole
import com.denberg28.buildmaker.model.MediaType
import com.denberg28.buildmaker.model.NodeCategory
import com.denberg28.buildmaker.model.PinSide
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

// Export — Native Android PdfDocument datasheet & ZIP Build Pack generator
// Zero third-party PDF/archive dependencies; writes into cache/exports/ for scoped FileProvider sharing.
data class ExportArtifacts(
    val pdfFile: File,
    val zipFile: File,
    val markdownFile: File,
    val svgFile: File
)

class BuildPackBundler(
    private val context: Context,
    private val repository: LocalProjectRepository
) {
    private val exportDir: File
        get() = File(context.cacheDir, "exports").apply { mkdirs() }

    fun generateBuildPack(project: BuildProject): ExportArtifacts {
        val slug = sanitizeSlug(project.title)
        val stamp = System.currentTimeMillis()
        val baseName = "${slug}_${project.revision.replace(Regex("[^A-Za-z0-9]"), "")}_$stamp"

        val mdFile = File(exportDir, "${baseName}_datasheet.md")
        val svgFile = File(exportDir, "${baseName}_schematic.svg")
        val pdfFile = File(exportDir, "${baseName}_datasheet.pdf")
        val zipFile = File(exportDir, "${baseName}_build_pack.zip")

        val markdown = MarketingExporter.buildMarkdownDatasheet(project)
        val marketingCopy = MarketingExporter.buildSocialMarketingCopy(project)
        val svg = MarketingExporter.buildSchematicSvg(project)
        val wiringCsv = MarketingExporter.buildWiringCsv(project)
        val bomCsv = MarketingExporter.buildBomCsv(project)
        val projectJson = repository.encodeProjectJson(project)

        mdFile.writeText(markdown, Charsets.UTF_8)
        svgFile.writeText(svg, Charsets.UTF_8)
        renderDatasheetPdf(project, pdfFile)

        ZipOutputStream(FileOutputStream(zipFile)).use { zip ->
            addTextEntry(zip, "README_DATASHEET.md", markdown)
            addTextEntry(zip, "MARKETING_COPY.txt", marketingCopy)
            addTextEntry(zip, "schematic.svg", svg)
            addTextEntry(zip, "wiring.csv", wiringCsv)
            addTextEntry(zip, "bom.csv", bomCsv)
            addTextEntry(zip, "project.json", projectJson)
            addFileEntry(zip, "datasheet.pdf", pdfFile)

            project.mediaAssets.forEach { asset ->
                val mediaFile = repository.resolveMediaFile(asset.relativePath)
                if (mediaFile != null && mediaFile.exists()) {
                    addFileEntry(zip, "media/${mediaFile.name}", mediaFile)
                }
            }
        }

        return ExportArtifacts(
            pdfFile = pdfFile,
            zipFile = zipFile,
            markdownFile = mdFile,
            svgFile = svgFile
        )
    }

    private fun renderDatasheetPdf(project: BuildProject, targetFile: File) {
        val pageWidth = 595 // A4 @ 72 dpi
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - (margin * 2)

        val document = PdfDocument()
        try {
            // Page 1: Product Datasheet, Hero Photo, Specs, BOM
            val page1Info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page1 = document.startPage(page1Info)
            drawOverviewPage(page1.canvas, project, pageWidth.toFloat(), pageHeight.toFloat(), margin, contentWidth)
            document.finishPage(page1)

            // Page 2: Schematic Diagram, Wiring Table, Telemetry
            val page2Info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
            val page2 = document.startPage(page2Info)
            drawSchematicAndWiringPage(page2.canvas, project, pageWidth.toFloat(), pageHeight.toFloat(), margin, contentWidth)
            document.finishPage(page2)

            FileOutputStream(targetFile).use { out ->
                document.writeTo(out)
            }
        } finally {
            document.close()
        }
    }

    private fun drawOverviewPage(
        canvas: Canvas,
        project: BuildProject,
        pageWidth: Float,
        pageHeight: Float,
        margin: Float,
        contentWidth: Float
    ) {
        val headerBg = Paint().apply { color = Color.parseColor("#0F2942") }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BAE6FD")
            textSize = 11f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2942")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 9f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        // Top banner
        canvas.drawRect(0f, 0f, pageWidth, 86f, headerBg)
        canvas.drawText(project.title.ifBlank { "Untitled Build" }, margin, 36f, titlePaint)
        val metaLine = "${project.sku.ifBlank { "SKU-TBD" }}  |  ${project.revision}  |  ${project.category.displayName}  |  ${project.status.displayName}"
        canvas.drawText(metaLine, margin, 56f, subtitlePaint)
        if (project.tagline.isNotBlank()) {
            canvas.drawText(project.tagline.take(86), margin, 74f, subtitlePaint)
        }

        var y = 106f

        // Optional Hero Photo
        val heroAsset = project.mediaAssets.firstOrNull {
            it.type == MediaType.PHOTO && it.role == CaptureRole.HERO_SHOT
        } ?: project.mediaAssets.firstOrNull { it.type == MediaType.PHOTO }
        val heroFile = heroAsset?.let { repository.resolveMediaFile(it.relativePath) }
        if (heroFile != null && heroFile.exists()) {
            val bitmap = decodeDownsampledBitmap(heroFile, 480, 260)
            if (bitmap != null) {
                val targetH = 140f
                val aspect = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()
                val targetW = (targetH * aspect).coerceAtMost(contentWidth)
                val dest = RectF(margin, y, margin + targetW, y + targetH)
                canvas.drawBitmap(bitmap, null, dest, null)
                bitmap.recycle()
                y += targetH + 16f
            }
        }

        // Overview & Highlights
        if (project.summary.isNotBlank()) {
            canvas.drawText("Product Overview", margin, y, sectionPaint)
            y += 16f
            y = drawWrappedText(canvas, project.summary, margin, y, contentWidth, 14f, bodyPaint, maxLines = 5)
            y += 10f
        }

        if (project.highlights.isNotEmpty()) {
            canvas.drawText("Marketing Highlights", margin, y, sectionPaint)
            y += 15f
            project.highlights.take(5).forEach { h ->
                y = drawWrappedText(canvas, "• $h", margin + 6f, y, contentWidth - 6f, 13f, bodyPaint, maxLines = 2)
            }
            y += 10f
        }

        // Specifications
        canvas.drawText("Technical Specifications", margin, y, sectionPaint)
        y += 6f
        canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
        y += 14f
        if (project.specs.isEmpty()) {
            canvas.drawText("No specifications entered.", margin, y, mutedPaint)
            y += 14f
        } else {
            project.specs.take(10).forEach { spec ->
                canvas.drawText(spec.label.take(36), margin, y, bodyPaint)
                canvas.drawText("${spec.value} ${spec.unit}".trim().take(40), margin + 210f, y, bodyPaint)
                y += 14f
            }
        }
        y += 10f

        // Bill of Materials
        if (y < pageHeight - 110f) {
            val readiness = ReadinessEvaluator.evaluate(project)
            canvas.drawText(
                "Bill of Materials — Est. ${String.format(Locale.US, "$%.2f", project.totalBomCostUsd)}",
                margin,
                y,
                sectionPaint
            )
            y += 6f
            canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
            y += 14f
            if (project.bomItems.isEmpty()) {
                canvas.drawText("No BOM items entered.", margin, y, mutedPaint)
            } else {
                project.bomItems.take(10).forEach { item ->
                    if (y > pageHeight - 48f) return@forEach
                    canvas.drawText("${item.quantity}x ${item.name}".take(34), margin, y, bodyPaint)
                    canvas.drawText(item.partNumber.take(20), margin + 230f, y, mutedPaint)
                    canvas.drawText(
                        String.format(Locale.US, "$%.2f", item.lineTotalUsd),
                        margin + contentWidth - 52f,
                        y,
                        bodyPaint
                    )
                    y += 14f
                }
            }

            canvas.drawText(
                "Generated locally by Build Maker  |  Readiness: ${readiness.scorePercent}%",
                margin,
                pageHeight - 20f,
                mutedPaint
            )
        }
    }

    private fun drawSchematicAndWiringPage(
        canvas: Canvas,
        project: BuildProject,
        pageWidth: Float,
        pageHeight: Float,
        margin: Float,
        contentWidth: Float
    ) {
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2942")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 9f
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        var y = 42f
        canvas.drawText("Schematic & Pinout Diagram — ${project.title.ifBlank { "Build" }}", margin, y, sectionPaint)
        y += 12f

        // Render interactive schematic into a bounded box
        val boxHeight = 290f
        val boxRect = RectF(margin, y, margin + contentWidth, y + boxHeight)
        val bgPaint = Paint().apply { color = Color.parseColor("#F8FAFC") }
        canvas.drawRect(boxRect, bgPaint)
        canvas.drawRect(boxRect, borderPaint)

        if (project.schematic.nodes.isEmpty()) {
            canvas.drawText("No schematic modules placed yet.", margin + 16f, y + 32f, mutedPaint)
        } else {
            drawSchematicIntoRect(canvas, project, boxRect)
        }

        y += boxHeight + 22f

        // Wiring table
        canvas.drawText("Wiring Harness Table (${project.schematic.wires.size} connections)", margin, y, sectionPaint)
        y += 14f
        val nodeById = project.schematic.nodes.associateBy { it.id }
        if (project.schematic.wires.isEmpty()) {
            canvas.drawText("No wires documented yet.", margin, y, mutedPaint)
            y += 14f
        } else {
            project.schematic.wires.take(14).forEach { wire ->
                if (y > pageHeight - 150f) return@forEach
                val fromNode = nodeById[wire.fromNodeId]
                val toNode = nodeById[wire.toNodeId]
                val fromPin = fromNode?.pins?.firstOrNull { it.id == wire.fromPinId }
                val toPin = toNode?.pins?.firstOrNull { it.id == wire.toPinId }
                val rowText = "${fromNode?.label ?: "?"}.${fromPin?.name ?: "?"} -> " +
                    "${toNode?.label ?: "?"}.${toPin?.name ?: "?"}  " +
                    "[${wire.signalType.displayName} | ${wire.wireColor} ${wire.wireGauge}]"
                canvas.drawText(rowText.take(94), margin, y, bodyPaint)
                y += 13f
            }
        }

        // Electrical validation summary
        val issues = SchematicValidator.validate(project.schematic)
        if (issues.isNotEmpty() && y < pageHeight - 110f) {
            y += 8f
            canvas.drawText("Electrical Sanity Warnings (${issues.size})", margin, y, sectionPaint)
            y += 14f
            issues.take(4).forEach { issue ->
                canvas.drawText("[${issue.severity}] ${issue.message}".take(96), margin, y, bodyPaint)
                y += 13f
            }
        }

        // Latest bench telemetry snapshot
        if (project.telemetrySnapshots.isNotEmpty() && y < pageHeight - 70f) {
            y += 10f
            val snap = project.telemetrySnapshots.first()
            canvas.drawText("Latest Bench Telemetry: ${snap.deviceLabel} (${snap.source.displayName})", margin, y, sectionPaint)
            y += 14f
            val summary = snap.readings.joinToString("  |  ") {
                "${it.key}: ${String.format(Locale.US, "%.2f", it.value)} ${it.unit}".trim()
            }
            drawWrappedText(canvas, summary, margin, y, contentWidth, 13f, bodyPaint, maxLines = 3)
        }

        canvas.drawText(
            "Page 2  |  ${project.sku.ifBlank { "Build Maker" }} ${project.revision}",
            margin,
            pageHeight - 20f,
            mutedPaint
        )
    }

    private fun drawSchematicIntoRect(canvas: Canvas, project: BuildProject, rect: RectF) {
        val nodes = project.schematic.nodes
        val wires = project.schematic.wires
        val nodeById = nodes.associateBy { it.id }

        val minX = nodes.minOf { it.x } - 20f
        val minY = nodes.minOf { it.y } - 20f
        val maxX = nodes.maxOf { it.x + MarketingExporter.NODE_WIDTH } + 20f
        val maxY = nodes.maxOf { it.y + MarketingExporter.nodeHeight(it) } + 20f

        val spanW = (maxX - minX).coerceAtLeast(240f)
        val spanH = (maxY - minY).coerceAtLeast(160f)
        val scale = minOf((rect.width() - 16f) / spanW, (rect.height() - 16f) / spanH).coerceAtMost(1.0f)

        canvas.save()
        canvas.clipRect(rect)
        canvas.translate(rect.left + 8f - (minX * scale), rect.top + 8f - (minY * scale))
        canvas.scale(scale, scale)

        val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
        }
        wires.forEachIndexed { idx, wire ->
            val fromNode = nodeById[wire.fromNodeId] ?: return@forEachIndexed
            val toNode = nodeById[wire.toNodeId] ?: return@forEachIndexed
            val start = MarketingExporter.pinAnchor(fromNode, wire.fromPinId) ?: return@forEachIndexed
            val end = MarketingExporter.pinAnchor(toNode, wire.toPinId) ?: return@forEachIndexed
            wirePaint.color = wire.signalType.hexColor.toInt()
            val midX = ((start.first + end.first) / 2f) + ((idx % 3) - 1) * 14f
            canvas.drawLine(start.first, start.second, midX, start.second, wirePaint)
            canvas.drawLine(midX, start.second, midX, end.second, wirePaint)
            canvas.drawLine(midX, end.second, end.first, end.second, wirePaint)
        }

        val boxFill = Paint().apply { color = Color.WHITE }
        val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val headerFill = Paint(Paint.ANTI_ALIAS_FLAG)
        val headerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val pinText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10f
            typeface = Typeface.MONOSPACE
        }
        val pinDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }

        nodes.forEach { node ->
            val h = MarketingExporter.nodeHeight(node)
            val bounds = RectF(node.x, node.y, node.x + MarketingExporter.NODE_WIDTH, node.y + h)
            canvas.drawRoundRect(bounds, 8f, 8f, boxFill)
            headerFill.color = when (node.category) {
                NodeCategory.MCU -> Color.parseColor("#0F4C81")
                NodeCategory.SENSOR -> Color.parseColor("#0F766E")
                NodeCategory.POWER -> Color.parseColor("#B91C1C")
                NodeCategory.DRIVER -> Color.parseColor("#B45309")
                NodeCategory.INTERFACE -> Color.parseColor("#4338CA")
            }
            canvas.drawRoundRect(
                RectF(node.x, node.y, node.x + MarketingExporter.NODE_WIDTH, node.y + MarketingExporter.NODE_HEADER_HEIGHT),
                8f,
                8f,
                headerFill
            )
            canvas.drawRoundRect(bounds, 8f, 8f, boxStroke)
            canvas.drawText(node.label.take(24), node.x + 10f, node.y + 24f, headerText)

            node.pins.forEach { pin ->
                val anchor = MarketingExporter.pinAnchor(node, pin.id) ?: return@forEach
                canvas.drawCircle(anchor.first, anchor.second, 4f, pinDot)
                if (pin.side == PinSide.LEFT) {
                    pinText.textAlign = Paint.Align.LEFT
                    canvas.drawText(pin.name, anchor.first + 8f, anchor.second + 3.5f, pinText)
                } else {
                    pinText.textAlign = Paint.Align.RIGHT
                    canvas.drawText(pin.name, anchor.first - 8f, anchor.second + 3.5f, pinText)
                }
            }
        }

        canvas.restore()
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint,
        maxLines: Int
    ): Float {
        val words = text.trim().split(Regex("\\s+"))
        var currentLine = ""
        var y = startY
        var lines = 0

        for (word in words) {
            val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
            if (paint.measureText(candidate) <= maxWidth) {
                currentLine = candidate
            } else {
                canvas.drawText(currentLine, x, y, paint)
                y += lineHeight
                lines++
                if (lines >= maxLines) return y
                currentLine = word
            }
        }
        if (currentLine.isNotEmpty() && lines < maxLines) {
            canvas.drawText(currentLine, x, y, paint)
            y += lineHeight
        }
        return y
    }

    private fun decodeDownsampledBitmap(file: File, reqWidth: Int, reqHeight: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var inSample = 1
        while ((bounds.outWidth / inSample) > reqWidth * 2 || (bounds.outHeight / inSample) > reqHeight * 2) {
            inSample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = inSample }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    private fun addTextEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun addFileEntry(zip: ZipOutputStream, name: String, file: File) {
        zip.putNextEntry(ZipEntry(name))
        file.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
    }

    private fun sanitizeSlug(title: String): String =
        title.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "build_project" }
}
