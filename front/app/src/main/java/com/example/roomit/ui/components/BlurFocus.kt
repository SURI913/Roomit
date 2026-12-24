package com.example.roomit.ui.components

import android.os.Build
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.dp
import kotlin.math.pow

private val focusEase = Easing { t -> (1f - 2f.pow(-10f * t)) / (1f - 1f / 1024f) }

@Composable
internal fun rememberFocus(): State<Float> {
    val time = remember { Animatable(0f) }
    LaunchedEffect(time) {
        if (time.value < 450f) time.animateTo(450f, tween(450, easing = LinearEasing))
    }
    return time.asState()
}

internal fun Modifier.blurFocus(time: State<Float>?) = if (time == null) this else graphicsLayer {
    val remaining = 1f - focusEase.transform(time.value / 450f)
    scaleX = 1f + .03f * remaining
    scaleY = scaleX
    alpha = .6f + .4f * focusEase.transform((time.value / 350f).coerceAtMost(1f))
    val radius = 18.dp.toPx() * remaining
    renderEffect = if (Build.VERSION.SDK_INT >= 31 && radius > .1f)
        BlurEffect(radius, radius, TileMode.Clamp) else null
}

internal fun Modifier.focusFade(time: State<Float>?) = if (time == null) this else graphicsLayer {
    alpha = focusEase.transform((time.value / 300f).coerceAtMost(1f))
}
