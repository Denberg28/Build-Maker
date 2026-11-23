package com.denberg28.buildmaker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.denberg28.buildmaker.domain.MarketingExporter
import com.denberg28.buildmaker.model.NodeCategory
import com.denberg28.buildmaker.model.PinSide
import com.denberg28.buildmaker.model.SchematicDiagram
import com.denberg28.buildmaker.model.SchematicNode
import com.denberg28.buildmaker.ui.theme.BuildMakerColors

// Schematic — Interactive touch-draggable pinout & wiring canvas with zoom & background pan
// Geometry constants come from MarketingExporter so on-screen layout matches exported SVG and PDF diagrams.
@Composable
fun SchematicCanvas(
    diagram: SchematicDiagram,
    selectedNodeId: String?,
    zoomFactor: Float,
    panOffset: Offset,
    onPanChange: (Offset) -> Unit,
    onSelectNode: (String?) -> Unit,
    onMoveNode: (nodeId: String, newX: Float, newY: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background == BuildMakerColors.SurfaceDark
    val gridColor = if (isDark) BuildMakerColors.CanvasGridDark else BuildMakerColors.CanvasGridLight
    val canvasBg = if (isDark) Color(0xFF0E1B2B) else Color(0xFFF8FAFC)

    var draggingNodeId by remember { mutableStateOf<String?>(null) }
    var dragPositions by remember(diagram.nodes) {
        mutableStateOf(diagram.nodes.associate { it.id to Offset(it.x, it.y) })
    }

    // Base logical schematic width (~660px) scaled by user zoomFactor (0.6x..2.0x)
    val logicalWidth = 660f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(360.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(canvasBg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
    ) {
        if (diagram.nodes.isEmpty()) {
            Text(
                text = "Tap '+ Module' below to place ESP32, sensors, power rails, or custom blocks.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            val headerPaint = remember {
                android.graphics.Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = 22f
                    isAntiAlias = true
                    isFakeBoldText = true
                }
            }
            val subHeaderPaint = remember {
                android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#E2E8F0")
                    textSize = 15f
                    isAntiAlias = true
                }
            }
            val pinPaint = remember {
                android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#0F172A")
                    textSize = 16f
                    isAntiAlias = true
                    typeface = android.graphics.Typeface.MONOSPACE
                }
            }

            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(diagram.nodes, zoomFactor, panOffset) {
                        detectTapGestures { tapOffset ->
                            val scale = ((size.width / logicalWidth) * zoomFactor).coerceAtLeast(0.35f)
                            val lx = (tapOffset.x - panOffset.x) / scale
                            val ly = (tapOffset.y - panOffset.y) / scale
                            val hit = diagram.nodes.lastOrNull { node ->
                                val pos = dragPositions[node.id] ?: Offset(node.x, node.y)
                                val h = MarketingExporter.nodeHeight(node)
                                lx in pos.x..(pos.x + MarketingExporter.NODE_WIDTH) &&
                                    ly in pos.y..(pos.y + h)
                            }
                            onSelectNode(hit?.id)
                        }
                    }
                    .pointerInput(diagram.nodes, zoomFactor, panOffset) {
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                val scale = ((size.width / logicalWidth) * zoomFactor).coerceAtLeast(0.35f)
                                val lx = (startOffset.x - panOffset.x) / scale
                                val ly = (startOffset.y - panOffset.y) / scale
                                val hit = diagram.nodes.lastOrNull { node ->
                                    val pos = dragPositions[node.id] ?: Offset(node.x, node.y)
                                    val h = MarketingExporter.nodeHeight(node)
                                    lx in pos.x..(pos.x + MarketingExporter.NODE_WIDTH) &&
                                        ly in pos.y..(pos.y + h)
                                }
                                draggingNodeId = hit?.id
                                if (hit != null) {
                                    onSelectNode(hit.id)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val id = draggingNodeId
                                if (id != null) {
                                    val scale = ((size.width / logicalWidth) * zoomFactor).coerceAtLeast(0.35f)
                                    val prev = dragPositions[id] ?: return@detectDragGestures
                                    val next = Offset(
                                        (prev.x + dragAmount.x / scale).coerceIn(10f, 1400f),
                                        (prev.y + dragAmount.y / scale).coerceIn(20f, 1200f)
                                    )
                                    dragPositions = dragPositions + (id to next)
                                } else {
                                    // Pan canvas when dragging empty grid space
                                    val nextPan = Offset(
                                        (panOffset.x + dragAmount.x).coerceIn(-1200f, 600f),
                                        (panOffset.y + dragAmount.y).coerceIn(-1200f, 600f)
                                    )
                                    onPanChange(nextPan)
                                }
                            },
                            onDragEnd = {
                                val id = draggingNodeId
                                draggingNodeId = null
                                if (id != null) {
                                    val finalPos = dragPositions[id]
                                    if (finalPos != null) {
                                        onMoveNode(id, finalPos.x, finalPos.y)
                                    }
                                }
                            },
                            onDragCancel = {
                                draggingNodeId = null
                            }
                        )
                    }
            ) {
                val scale = ((size.width / logicalWidth) * zoomFactor).coerceAtLeast(0.35f)

                // Grid lines anchored to panOffset
                val step = (28f * scale).coerceAtLeast(14f)
                var gx = panOffset.x % step
                while (gx < size.width) {
                    if (gx >= 0f) {
                        drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                    }
                    gx += step
                }
                var gy = panOffset.y % step
                while (gy < size.height) {
                    if (gy >= 0f) {
                        drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                    }
                    gy += step
                }

                val liveNodes = diagram.nodes.map { n ->
                    val pos = dragPositions[n.id] ?: Offset(n.x, n.y)
                    n.copy(x = pos.x, y = pos.y)
                }
                val nodeById = liveNodes.associateBy { it.id }

                // Wires
                diagram.wires.forEachIndexed { idx, wire ->
                    val fromNode = nodeById[wire.fromNodeId] ?: return@forEachIndexed
                    val toNode = nodeById[wire.toNodeId] ?: return@forEachIndexed
                    val start = MarketingExporter.pinAnchor(fromNode, wire.fromPinId) ?: return@forEachIndexed
                    val end = MarketingExporter.pinAnchor(toNode, wire.toPinId) ?: return@forEachIndexed
                    val midX = ((start.first + end.first) / 2f) + ((idx % 3) - 1) * 14f

                    val path = Path().apply {
                        moveTo(start.first * scale + panOffset.x, start.second * scale + panOffset.y)
                        lineTo(midX * scale + panOffset.x, start.second * scale + panOffset.y)
                        lineTo(midX * scale + panOffset.x, end.second * scale + panOffset.y)
                        lineTo(end.first * scale + panOffset.x, end.second * scale + panOffset.y)
                    }
                    drawPath(
                        path = path,
                        color = Color(wire.signalType.hexColor),
                        style = Stroke(width = (3.0f * scale).coerceAtLeast(2f))
                    )
                }

                // Component blocks
                headerPaint.textSize = (13.5f * scale).coerceAtLeast(10f)
                subHeaderPaint.textSize = (10f * scale).coerceAtLeast(8.5f)
                pinPaint.textSize = (10.5f * scale).coerceAtLeast(8.5f)

                liveNodes.forEach { node ->
                    drawSchematicNode(
                        node = node,
                        scale = scale,
                        panOffset = panOffset,
                        isSelected = node.id == selectedNodeId,
                        headerPaint = headerPaint,
                        subHeaderPaint = subHeaderPaint,
                        pinPaint = pinPaint
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSchematicNode(
    node: SchematicNode,
    scale: Float,
    panOffset: Offset,
    isSelected: Boolean,
    headerPaint: android.graphics.Paint,
    subHeaderPaint: android.graphics.Paint,
    pinPaint: android.graphics.Paint
) {
    val x = node.x * scale + panOffset.x
    val y = node.y * scale + panOffset.y
    val w = MarketingExporter.NODE_WIDTH * scale
    val h = MarketingExporter.nodeHeight(node) * scale
    val headerH = MarketingExporter.NODE_HEADER_HEIGHT * scale
    val radius = 8f * scale

    drawRoundRect(
        color = Color.White,
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = CornerRadius(radius, radius)
    )

    val headerColor = when (node.category) {
        NodeCategory.MCU -> Color(0xFF0F4C81)
        NodeCategory.SENSOR -> Color(0xFF0F766E)
        NodeCategory.POWER -> Color(0xFFB91C1C)
        NodeCategory.DRIVER -> Color(0xFFB45309)
        NodeCategory.INTERFACE -> Color(0xFF4338CA)
    }
    drawRoundRect(
        color = headerColor,
        topLeft = Offset(x, y),
        size = Size(w, headerH),
        cornerRadius = CornerRadius(radius, radius)
    )

    drawRoundRect(
        color = if (isSelected) BuildMakerColors.AccentAmber else Color(0xFF334155),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(width = if (isSelected) 3.5f else 1.5f)
    )

    drawContext.canvas.nativeCanvas.apply {
        drawText(node.label.take(22), x + 10f * scale, y + 18f * scale, headerPaint)
        if (node.partNumber.isNotBlank()) {
            drawText(node.partNumber.take(24), x + 10f * scale, y + 32f * scale, subHeaderPaint)
        }
    }

    node.pins.forEach { pin ->
        val anchor = MarketingExporter.pinAnchor(node, pin.id) ?: return@forEach
        val px = anchor.first * scale + panOffset.x
        val py = anchor.second * scale + panOffset.y
        drawCircle(
            color = Color(0xFF0F172A),
            radius = (4.5f * scale).coerceAtLeast(3.5f),
            center = Offset(px, py)
        )
        drawContext.canvas.nativeCanvas.apply {
            if (pin.side == PinSide.LEFT) {
                pinPaint.textAlign = android.graphics.Paint.Align.LEFT
                drawText(pin.name, px + 8f * scale, py + 3.5f * scale, pinPaint)
            } else {
                pinPaint.textAlign = android.graphics.Paint.Align.RIGHT
                drawText(pin.name, px - 8f * scale, py + 3.5f * scale, pinPaint)
            }
        }
    }
}
