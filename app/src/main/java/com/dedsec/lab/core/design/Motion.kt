package com.dedsec.lab.core.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

object ArcMotion {
    val Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    const val Duration = 320
}

val SheetSpring = spring<IntOffset>(
    dampingRatio = 0.75f,
    stiffness = Spring.StiffnessMediumLow * 2.2f
)

val FadeThrough = tween<Float>(durationMillis = 260, easing = ArcMotion.Easing)
