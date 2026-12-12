package com.dedsec.lab.core.design

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.min
import kotlin.random.Random

private class RainColumn(
    var x: Float,
    var y: Float,
    var speed: Float,
    val trail: Int,
    var glyph: Char
)

/**
 * Matrix rain with a fixed object pool.
 *
 * 96 columns are drawn with one path each. Only the lead glyph uses a text draw,
 * so a full screen costs 96 paths and 96 glyphs, not thousands of draw calls.
 */
@Composable
fun MatrixRain(
    modifier: Modifier = Modifier,
    columnsCount: Int = 96,
    alpha: Float = 0.28f,
    color: Color = MatrixGreen
) {
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val textSizePx = with(density) { 13.sp.toPx() }
    val random = remember { Random(System.nanoTime()) }
    val columns = remember {
        Array(columnsCount) { i ->
            RainColumn(
                x = i.toFloat(),
                y = random.nextFloat() * 1800f,
                speed = 36f + random.nextFloat() * 150f,
                trail = 7 + random.nextInt(14),
                glyph = randomGlyph(random)
            )
        }
    }
    var running by remember { androidx.compose.runtime.mutableStateOf(true) }
    var tick by remember { mutableLongStateOf(0L) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            running = event != Lifecycle.Event.ON_STOP && event != Lifecycle.Event.ON_PAUSE
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = 0L
        while (running) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val dt = min((now - last) / 1_000_000_000f, 0.05f)
                last = now
                for (column in columns) {
                    column.y += column.speed * dt
                    if (column.y > 1800f + column.trail * 24f) {
                        column.y = -random.nextFloat() * 300f
                        column.speed = 36f + random.nextFloat() * 150f
                        column.glyph = randomGlyph(random)
                    }
                }
                tick = now
            }
        }
    }

    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.argb(
                (255 * alpha).toInt(),
                0,
                255,
                65
            )
            textSize = textSizePx
            typeface = android.graphics.Typeface.MONOSPACE
        }
    }

    Canvas(modifier = modifier) {
        // Reading tick is intentional: each frame draws the current particle state.
        @Suppress("UNUSED_EXPRESSION")
        tick
        if (columns.isEmpty()) return@Canvas
        val columnWidth = size.width / columns.size
        val rowHeight = textSizePx * 1.22f
        val path = Path()
        for ((index, column) in columns.withIndex()) {
            val x = (index + 0.5f) * columnWidth
            val headY = column.y % (size.height + rowHeight * column.trail)
            if (headY < 0f) continue
            path.reset()
            path.moveTo(x, (headY - column.trail * rowHeight).coerceAtLeast(0f))
            path.lineTo(x, headY)
            drawPath(
                path = path,
                color = color.copy(alpha = alpha * 0.20f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.25f)
            )
            drawCircle(
                color = color.copy(alpha = alpha * 0.55f),
                radius = 2.1f,
                center = Offset(x, headY)
            )
            paint.alpha = (255 * min(alpha * 2.2f, 0.9f)).toInt()
            drawContext.canvas.nativeCanvas.drawText(column.glyph.toString(), x, headY, paint)
        }
    }
}

private fun randomGlyph(random: Random): Char {
    val glyphs = "01ｱｲｳｴｵｶｷｸｹｺｻｼｽｾｿﾀﾁﾂﾃﾄﾅﾆﾇﾈﾉﾊﾋﾌﾍﾎ0123456789"
    return glyphs[random.nextInt(glyphs.length)]
}
