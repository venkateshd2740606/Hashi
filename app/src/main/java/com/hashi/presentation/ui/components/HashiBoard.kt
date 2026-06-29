package com.hashi.presentation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hashi.R
import com.hashi.domain.model.HashiGame
import com.hashi.domain.model.HashiNode
import com.hashi.engine.HashiEngine
import kotlin.math.hypot

@Composable
fun HashiBoard(
    game: HashiGame,
    reducedMotion: Boolean,
    onNodeTap: (Int) -> Unit,
    onBridgeTap: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val boardDescription = stringResource(R.string.color_sort)
    val gridRows = game.level.gridRows
    val gridCols = game.level.gridCols
    val textMeasurer = rememberTextMeasurer()
    val bridgeColor = MaterialTheme.colorScheme.primary
    val nodeFillSelected = MaterialTheme.colorScheme.primary
    val nodeFillSatisfied = MaterialTheme.colorScheme.tertiary
    val nodeFillDefault = MaterialTheme.colorScheme.surface
    val nodeStrokeColor = MaterialTheme.colorScheme.onSurface
    val labelColor = MaterialTheme.colorScheme.onSurface

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp)
            .semantics { contentDescription = boardDescription }
    ) {
        val boardSize = minOf(maxWidth, maxHeight)
        val density = LocalDensity.current
        val cellPx = with(density) { boardSize.toPx() / maxOf(gridRows, gridCols) }
        val nodeRadius = cellPx * 0.34f
        val bridgeWidth = cellPx * 0.14f

        fun cellCenter(node: HashiNode): Offset =
            Offset((node.col + 0.5f) * cellPx, (node.row + 0.5f) * cellPx)

        fun nearestNode(position: Offset): HashiNode? {
            var best: HashiNode? = null
            var bestDist = nodeRadius * 1.4f
            for (node in game.level.nodes) {
                val center = cellCenter(node)
                val dist = hypot(position.x - center.x, position.y - center.y)
                if (dist < bestDist) {
                    bestDist = dist
                    best = node
                }
            }
            return best
        }

        fun nearestEdge(position: Offset): Pair<Int, Int>? {
            var best: Pair<Int, Int>? = null
            var bestDist = cellPx * 0.35f
            for (i in game.level.nodes.indices) {
                for (j in i + 1 until game.level.nodes.size) {
                    val a = game.level.nodes[i]
                    val b = game.level.nodes[j]
                    if (!HashiEngine.areAligned(game.level, a.id, b.id)) continue
                    if (!HashiEngine.hasClearPath(game.level, a.id, b.id)) continue
                    val start = cellCenter(a)
                    val end = cellCenter(b)
                    val dist = distanceToSegment(position, start, end)
                    if (dist < bestDist) {
                        bestDist = dist
                        best = a.id to b.id
                    }
                }
            }
            return best
        }

        Box(
            modifier = Modifier
                .aspectRatio(gridCols.toFloat() / gridRows.toFloat())
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                .pointerInput(game.id, game.bridges, game.selectedNodeId) {
                    detectTapGestures { offset ->
                        nearestNode(offset)?.let { node ->
                            onNodeTap(node.id)
                            return@detectTapGestures
                        }
                        nearestEdge(offset)?.let { (n1, n2) ->
                            onBridgeTap(n1, n2)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                game.bridges.forEach { (key, count) ->
                    if (count <= 0) return@forEach
                    val ends = HashiEngine.parseEdgeKey(key) ?: return@forEach
                    val a = HashiEngine.nodeById(game.level, ends.first) ?: return@forEach
                    val b = HashiEngine.nodeById(game.level, ends.second) ?: return@forEach
                    val start = cellCenter(a)
                    val end = cellCenter(b)
                    val dx = end.x - start.x
                    val dy = end.y - start.y
                    val length = hypot(dx, dy)
                    if (length == 0f) return@forEach
                    val perpX = -dy / length * bridgeWidth
                    val perpY = dx / length * bridgeWidth
                    val offsets = when (count) {
                        1 -> listOf(0f to 0f)
                        else -> listOf(perpX to perpY, -perpX to -perpY)
                    }
                    offsets.forEach { (ox, oy) ->
                        drawLine(
                            color = bridgeColor,
                            start = Offset(start.x + ox, start.y + oy),
                            end = Offset(end.x + ox, end.y + oy),
                            strokeWidth = bridgeWidth,
                            cap = StrokeCap.Round
                        )
                    }
                }

                for (node in game.level.nodes) {
                    val center = cellCenter(node)
                    val selected = game.selectedNodeId == node.id
                    val degree = HashiEngine.nodeDegree(game.bridges, node.id)
                    val satisfied = degree == node.required
                    drawCircle(
                        color = when {
                            selected -> nodeFillSelected
                            satisfied -> nodeFillSatisfied
                            else -> nodeFillDefault
                        },
                        radius = nodeRadius,
                        center = center
                    )
                    drawCircle(
                        color = nodeStrokeColor,
                        radius = nodeRadius,
                        center = center,
                        style = Stroke(width = if (selected) 4f else 2f)
                    )
                    val text = node.required.toString()
                    val fontSize = with(density) { (nodeRadius * 0.55f / density.density).sp }
                    val layout = textMeasurer.measure(
                        text = text,
                        style = TextStyle(
                            fontSize = fontSize,
                            color = labelColor
                        )
                    )
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(
                            center.x - layout.size.width / 2f,
                            center.y - layout.size.height / 2f
                        )
                    )
                }
            }
        }
    }
}

private fun distanceToSegment(point: Offset, start: Offset, end: Offset): Float {
    val dx = end.x - start.x
    val dy = end.y - start.y
    if (dx == 0f && dy == 0f) return hypot(point.x - start.x, point.y - start.y)
    val t = ((point.x - start.x) * dx + (point.y - start.y) * dy) / (dx * dx + dy * dy)
    val clamped = t.coerceIn(0f, 1f)
    val projX = start.x + clamped * dx
    val projY = start.y + clamped * dy
    return hypot(point.x - projX, point.y - projY)
}

@Composable
fun GameStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Text(
        text = "$label: $value",
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier
    )
}
