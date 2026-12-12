package com.dedsec.lab.feature.profiler

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.sp
import com.dedsec.lab.core.design.Cyan
import com.dedsec.lab.core.design.DedSecRed
import com.dedsec.lab.core.design.DedSecYellow
import com.dedsec.lab.core.design.MatrixGreen
import com.dedsec.lab.core.design.Muted
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val WORLD_W = 1000f
private const val WORLD_H = 760f

@Composable
fun ForceGraph(
    nodes: List<GraphNode>,
    edges: List<GraphEdge>,
    modifier: Modifier = Modifier
) {
    val positions = remember(nodes.map { it.id }, edges) { layout(nodes, edges) }
    val pulse = rememberInfiniteTransition(label = "edge").animateFloat(
        initialValue = 0f,
        targetValue = 17f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "dash"
    )
    val borderPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            textSize = 19f
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (nodes.isEmpty()) return@Canvas
        val scale = min(size.width / WORLD_W, size.height / WORLD_H)
        val offsetX = (size.width - WORLD_W * scale) / 2f
        val offsetY = (size.height - WORLD_H * scale) / 2f
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), pulse.value)

        withTransform({
            translate(offsetX, offsetY)
            scale(scale, scale, Offset.Zero)
        }) {
            edges.forEach { edge ->
                val a = positions[edge.from] ?: return@forEach
                val b = positions[edge.to] ?: return@forEach
                drawLine(
                    color = DedSecYellow.copy(alpha = 0.18f),
                    start = a,
                    end = b,
                    strokeWidth = 2f,
                    pathEffect = dash
                )
            }
            // Repaint a brighter short segment to suggest packet flow.
            edges.forEach { edge ->
                val a = positions[edge.from] ?: return@forEach
                val b = positions[edge.to] ?: return@forEach
                val t = ((pulse.value / 17f) + (edge.to.hashCode() and 7) / 8f) % 1f
                val x = a.x + (b.x - a.x) * t
                val y = a.y + (b.y - a.y) * t
                drawCircle(MatrixGreen.copy(alpha = 0.8f), 3.2f, Offset(x, y))
            }
            nodes.forEach { node ->
                val p = positions[node.id] ?: return@forEach
                val color = when (node.type) {
                    "ROOT" -> DedSecYellow
                    "FOUND" -> MatrixGreen
                    "MAYBE" -> Muted
                    "HINT" -> Cyan
                    "BREACH" -> DedSecRed
                    else -> DedSecYellow
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(color.copy(alpha = 0.20f), Color.Transparent),
                        center = p,
                        radius = 46f
                    ),
                    radius = 46f,
                    center = p
                )
                val radius = if (node.type == "ROOT") 27f else 18f
                drawPath(
                    path = hexagon(p, radius),
                    color = Color(0xFF0A0A0A),
                    style = androidx.compose.ui.graphics.drawscope.Fill
                )
                drawPath(
                    path = hexagon(p, radius),
                    color = color,
                    style = Stroke(width = if (node.type == "ROOT") 3f else 2f)
                )
                drawCircle(color, if (node.type == "ROOT") 5f else 3f, p)
                borderPaint.color = android.graphics.Color.argb(230, 255, 255, 255)
                borderPaint.textAlign = Paint.Align.CENTER
                val label = if (node.label.length > 22) node.label.take(21) + "..." else node.label
                drawContext.canvas.nativeCanvas.drawText(label, p.x, p.y + radius + 22f, borderPaint)
            }
        }
    }
}

private fun hexagon(center: Offset, radius: Float): Path {
    val path = Path()
    for (i in 0..5) {
        val angle = Math.toRadians(60.0 * i - 30.0)
        val x = center.x + radius * cos(angle).toFloat()
        val y = center.y + radius * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun layout(nodes: List<GraphNode>, edges: List<GraphEdge>): Map<String, Offset> {
    if (nodes.isEmpty()) return emptyMap()
    val positions = HashMap<String, Offset>(nodes.size)
    val center = Offset(WORLD_W / 2f, WORLD_H / 2f)
    val area = WORLD_W * WORLD_H
    val k = sqrt(area / nodes.size) * 0.72f
    nodes.forEachIndexed { index, node ->
        if (node.type == "ROOT") {
            positions[node.id] = center
        } else {
            val angle = (index.toFloat() / nodes.size) * Math.PI * 2.0
            positions[node.id] = center + Offset(
                (cos(angle) * k * 1.1).toFloat(),
                (sin(angle) * k * 1.1).toFloat()
            )
        }
    }
    repeat(140) {
        val disp = nodes.associate { it.id to Offset.Zero }.toMutableMap()
        for (i in nodes.indices) {
            for (j in i + 1 until nodes.size) {
                val a = nodes[i]
                val b = nodes[j]
                val pa = positions[a.id] ?: continue
                val pb = positions[b.id] ?: continue
                var delta = pa - pb
                var dist = delta.getDistance()
                if (dist < 1f) {
                    delta = Offset(1f, 1f)
                    dist = 1.414f
                }
                val force = (k * k / dist).coerceAtMost(160f)
                val direction = delta / dist
                disp[a.id] = (disp[a.id] ?: Offset.Zero) + direction * force
                disp[b.id] = (disp[b.id] ?: Offset.Zero) - direction * force
            }
        }
        edges.forEach { edge ->
            val pa = positions[edge.from] ?: return@forEach
            val pb = positions[edge.to] ?: return@forEach
            val delta = pa - pb
            val dist = delta.getDistance().coerceAtLeast(1f)
            val force = (dist * dist / k).coerceAtMost(120f)
            val direction = delta / dist
            disp[edge.from] = (disp[edge.from] ?: Offset.Zero) - direction * force
            disp[edge.to] = (disp[edge.to] ?: Offset.Zero) + direction * force
        }
        nodes.forEach { node ->
            val p = positions[node.id] ?: return@forEach
            val toCenter = center - p
            val gravity = toCenter * 0.026f
            val d = (disp[node.id] ?: Offset.Zero) + gravity
            val length = d.getDistance().coerceAtLeast(0.001f)
            val step = min(length, 16f)
            positions[node.id] = p + (d / length) * step
        }
        positions.forEach { (id, p) ->
            positions[id] = Offset(
                p.x.coerceIn(50f, WORLD_W - 50f),
                p.y.coerceIn(50f, WORLD_H - 50f)
            )
        }
    }
    return positions
}
