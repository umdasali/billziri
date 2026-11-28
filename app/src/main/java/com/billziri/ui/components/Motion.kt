package com.billziri.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Fades and slides content up when it first appears. Give siblings rising [index] values for a
 * staggered cascade (each one starts 70 ms after the previous).
 */
fun Modifier.entrance(index: Int, offset: Dp = 28.dp): Modifier = composed {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(index * 70L); visible = true }
    val progress by animateFloatAsState(if (visible) 1f else 0f, tween(520, easing = FastOutSlowInEasing), label = "entrance")
    graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * offset.toPx()
    }
}

/** Clickable that springs down to 96% while pressed, instead of a ripple. */
fun Modifier.bounceClick(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = null, onClick = onClick)
}

/**
 * Counts from the previously shown value to [target] whenever it changes (from 0 the first time).
 * Always lands exactly on [target].
 */
@Composable
fun rememberCountUp(target: Long, durationMs: Int = 900): Long {
    val progress = remember { Animatable(1f) }
    var from by remember { mutableLongStateOf(0L) }
    var to by remember { mutableLongStateOf(0L) }
    LaunchedEffect(target) {
        from += ((to - from) * progress.value.toDouble()).toLong() // wherever the last animation had got to
        to = target
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMs, easing = FastOutSlowInEasing))
    }
    return from + ((to - from) * progress.value.toDouble()).toLong()
}
