package com.dedsec.lab.core.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun GlitchText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineLarge,
    color: Color = GlacierWhite,
    trigger: Int = 0,
    glitchOnStart: Boolean = true
) {
    var glitching by remember { mutableStateOf(glitchOnStart) }
    var cycle by remember { mutableIntStateOf(0) }
    LaunchedEffect(trigger, cycle) {
        glitching = true
        delay(180)
        glitching = false
    }
    val offset = if (glitching) (if (cycle % 2 == 0) 2f else -2f) else 0f
    Box(modifier) {
        if (glitching) {
            Text(
                text = text,
                style = style,
                color = DedSecRed,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer {
                    translationX = offset
                    alpha = 0.85f
                }
            )
            Text(
                text = text,
                style = style,
                color = Cyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer {
                    translationX = -offset
                    alpha = 0.75f
                }
            )
        }
        Text(
            text = text,
            style = style,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    accent: Color = Hairline,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .background(Surface.copy(alpha = 0.92f), CutCornerShape(topEnd = 8.dp))
            .border(1.dp, accent.copy(alpha = 0.55f), CutCornerShape(topEnd = 8.dp))
            .padding(14.dp)
    ) {
        content()
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = DedSecYellow) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).background(color))
        Spacer(Modifier.width(8.dp))
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.width(10.dp))
        Box(Modifier.height(1.dp).weight(1f).background(Hairline))
    }
}

@Composable
fun DedSecButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = false,
    color: Color = DedSecYellow,
    leading: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .background(
                if (filled && enabled) color else Color.Transparent,
                CutCornerShape(topEnd = 8.dp)
            )
            .border(
                1.dp,
                if (enabled) color else Dim,
                CutCornerShape(topEnd = 8.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        leading?.invoke()
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = if (filled && enabled) VoidBlack else if (enabled) color else Dim,
            maxLines = 1
        )
    }
}

@Composable
fun StatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .border(1.dp, color.copy(alpha = 0.5f), CutCornerShape(2.dp))
            .background(color.copy(alpha = 0.08f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(5.dp).background(color))
        Spacer(Modifier.width(6.dp))
        Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
fun HexGridBackground(
    modifier: Modifier = Modifier,
    parallax: Float = 0f,
    alpha: Float = 0.05f
) {
    Canvas(modifier) {
        val radius = 28.dp.toPx()
        val width = radius * 1.732f
        val height = radius * 2f
        val path = Path()
        val shiftY = (parallax % height)
        var row = -1
        var y = -height + shiftY
        while (y < size.height + height) {
            var x = if (row % 2 == 0) 0f else width / 2f
            while (x < size.width + width) {
                path.reset()
                for (i in 0..5) {
                    val angle = Math.toRadians(60.0 * i - 30.0)
                    val px = x + radius * Math.cos(angle).toFloat()
                    val py = y + radius * Math.sin(angle).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawPath(path, color = DedSecYellow.copy(alpha = alpha), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f))
                x += width
            }
            y += height * 0.75f
            row++
        }
    }
}

@Composable
fun ScanlineOverlay(modifier: Modifier = Modifier, alpha: Float = 0.035f) {
    Canvas(modifier) {
        var y = 0f
        while (y < size.height) {
            drawRect(
                color = Color.Black.copy(alpha = alpha),
                topLeft = Offset(0f, y),
                size = Size(size.width, 1f)
            )
            y += 3f
        }
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color.Transparent, DedSecYellow.copy(alpha = 0.018f), Color.Transparent)
            ),
            size = size
        )
    }
}

@Composable
fun LoadingGlyph(text: String = "PROCESSING", modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(
            modifier = Modifier.size(14.dp),
            color = DedSecYellow,
            strokeWidth = 1.5.dp
        )
        Spacer(Modifier.width(10.dp))
        Text(
            "$text...",
            style = MaterialTheme.typography.labelMedium,
            color = DedSecYellow
        )
    }
}

@Composable
fun PulseDot(color: Color = MatrixGreen, modifier: Modifier = Modifier) {
    val pulse = remember { Animatable(0.35f) }
    LaunchedEffect(Unit) {
        pulse.animateTo(1f, tween(900, easing = LinearEasing))
        pulse.animateTo(0.35f, tween(900, easing = LinearEasing))
    }
    Canvas(modifier.size(8.dp)) {
        drawCircle(color.copy(alpha = pulse.value), radius = size.minDimension / 2f)
        drawCircle(color.copy(alpha = pulse.value * 0.25f), radius = size.minDimension / 1.5f)
    }
}

@Composable
fun ScoreBar(score: Int, modifier: Modifier = Modifier, color: Color = DedSecYellow) {
    val animated = remember { Animatable(0f) }
    LaunchedEffect(score) { animated.animateTo(score / 100f, tween(700)) }
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("EXPOSURE", style = MaterialTheme.typography.labelSmall, color = Muted)
            Text("${(animated.value * 100).roundToInt()}", style = MaterialTheme.typography.labelMedium, color = color)
        }
        Spacer(Modifier.height(5.dp))
        Box(Modifier.fillMaxWidth().height(4.dp).background(Hairline)) {
            Box(
                Modifier
                    .fillMaxWidth(animated.value)
                    .height(4.dp)
                    .background(color)
            )
        }
    }
}

@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("◇", color = Dim, fontSize = 32.sp)
        Spacer(Modifier.height(8.dp))
        Text(title.uppercase(), style = MaterialTheme.typography.titleMedium, color = Muted)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodySmall, color = Dim)
    }
}
