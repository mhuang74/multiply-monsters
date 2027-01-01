package com.mhuang.multiplymonsters.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import com.mhuang.multiplymonsters.domain.Stage
import com.mhuang.multiplymonsters.ui.theme.Gold
import com.mhuang.multiplymonsters.ui.theme.Orange
import com.mhuang.multiplymonsters.ui.theme.Pink
import com.mhuang.multiplymonsters.ui.theme.Purple
import com.mhuang.multiplymonsters.ui.theme.Teal
import kotlin.math.sin

/**
 * Creature art with a gentle idle float plus a bounce on correct answers
 * and a quick shake on misses.
 */
@Composable
fun CreatureBubble(
    creatureId: Int,
    stage: Stage,
    feedbackTick: Int,
    lastCorrect: Boolean?,
    modifier: Modifier = Modifier,
) {
    val scale = remember { Animatable(1f) }
    val shake = remember { Animatable(0f) }

    LaunchedEffect(feedbackTick) {
        if (feedbackTick <= 0) return@LaunchedEffect
        when (lastCorrect) {
            true -> {
                scale.snapTo(1f)
                scale.animateTo(1.14f, animationSpec = tween(110))
                scale.animateTo(1f, animationSpec = spring(dampingRatio = 0.38f, stiffness = 320f))
            }
            false -> {
                repeat(2) {
                    shake.animateTo(-14f, animationSpec = tween(55))
                    shake.animateTo(14f, animationSpec = tween(55))
                }
                shake.animateTo(0f, animationSpec = tween(55))
            }
            null -> Unit
        }
    }

    val transition = rememberInfiniteTransition(label = "float")
    val floatY by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "floatY",
    )

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            translationX = shake.value
            translationY = floatY
        },
        contentAlignment = Alignment.Center,
    ) {
        CreatureArt(creatureId = creatureId, stage = stage, modifier = Modifier.matchParentSize())
    }
}

/** Falling confetti overlay, triggered by an increasing counter. */
@Composable
fun Confetti(trigger: Int, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(2300, easing = androidx.compose.animation.core.LinearEasing))
        }
    }
    val colors = listOf(Purple, Orange, Teal, Pink, Gold, Color(0xFFFF7A6B))
    Canvas(modifier) {
        val p = progress.value
        if (p <= 0f || p >= 1f) return@Canvas
        val count = 70
        for (i in 0 until count) {
            val seed = (i * 7919 % 1000) / 1000f
            val x = ((i * 37) % 100) / 100f * size.width
            val delay = seed * 0.35f
            val local = ((p - delay) / (1f - delay)).coerceIn(0f, 1f)
            if (local <= 0f) continue
            val y = -30f + local * (size.height + 60f)
            val drift = sin(i * 1.7f + local * 6f) * 40f
            val alpha = if (local > 0.8f) ((1f - local) / 0.2f).coerceIn(0f, 1f) else 1f
            rotate(degrees = local * 720f + i * 23f, pivot = Offset(x + drift, y)) {
                drawRoundRect(
                    color = colors[i % colors.size].copy(alpha = alpha),
                    topLeft = Offset(x + drift - 7f, y - 4f),
                    size = Size(14f, 8f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
            }
        }
    }
}

/** Cute little ghost used as the race opponent. */
@Composable
fun GhostArt(modifier: Modifier = Modifier, alpha: Float = 0.82f) {
    Canvas(modifier) {
        val s = minOf(size.width, size.height)
        val ox = (size.width - s) / 2f
        val oy = (size.height - s) / 2f
        fun p(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)
        val path = androidx.compose.ui.graphics.Path().apply {
            val start = p(0.22f, 0.78f)
            moveTo(start.x, start.y)
            val up = p(0.22f, 0.48f)
            lineTo(up.x, up.y)
            cubicTo(
                p(0.22f, 0.17f).x, p(0.22f, 0.17f).y,
                p(0.78f, 0.17f).x, p(0.78f, 0.17f).y,
                p(0.78f, 0.48f).x, p(0.78f, 0.48f).y,
            )
            lineTo(p(0.78f, 0.78f).x, p(0.78f, 0.78f).y)
            val bumps = listOf(
                Triple(0.71f, 0.90f, 0.64f to 0.82f),
                Triple(0.57f, 0.90f, 0.50f to 0.82f),
                Triple(0.43f, 0.90f, 0.36f to 0.82f),
                Triple(0.29f, 0.90f, 0.22f to 0.78f),
            )
            for ((cx, cy, end) in bumps) {
                val c = p(cx, cy)
                val e = p(end.first, end.second)
                quadraticBezierTo(c.x, c.y, e.x, e.y)
            }
            close()
        }
        drawPath(path, Color(0xFFE6E0FF).copy(alpha = alpha.coerceIn(0f, 1f)))
        drawPath(
            path = path,
            color = Color(0xFF8B7EF0).copy(alpha = 0.55f * alpha.coerceIn(0f, 1f)),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = s * 0.022f),
        )
        drawCircle(ArtInk.copy(alpha = 0.8f), radius = s * 0.045f, center = p(0.405f, 0.48f))
        drawCircle(ArtInk.copy(alpha = 0.8f), radius = s * 0.045f, center = p(0.595f, 0.48f))
        drawOval(
            color = ArtInk.copy(alpha = 0.7f),
            topLeft = p(0.47f, 0.58f),
            size = Size(s * 0.06f, s * 0.045f),
        )
    }
}
