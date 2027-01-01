package com.mhuang.multiplymonsters.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.mhuang.multiplymonsters.domain.Stage

/**
 * Procedural, original creature art: every one of the 55 creatures is drawn
 * from shapes and colors derived from its id. No external artwork.
 * Stage 0 is an egg; baby/teen/adult add size, limbs, tufts and a crown.
 */

private val BodyColors = listOf(
    Color(0xFF7C6CF5), // violet
    Color(0xFF37C9A6), // teal
    Color(0xFFFF8FB8), // pink
    Color(0xFFFFB84D), // orange
    Color(0xFF5BB8FF), // sky
    Color(0xFF8FD45A), // lime
    Color(0xFFFF7A6B), // coral
    Color(0xFFB58CFF), // lilac
    Color(0xFF4FD1C5), // aqua
    Color(0xFFFFD34E), // yellow
)

internal val ArtInk = Color(0xFF2D2A4A)
private val ArtWhite = Color(0xFFFFFFFF)
private val ArtPink = Color(0xFFFF8FB8)
private val ArtGold = Color(0xFFFFD34E)
private val ArtTeal = Color(0xFF37C9A6)
private val ArtLeaf = Color(0xFF8FD45A)

private data class Geo(val ox: Float, val oy: Float, val s: Float) {
    fun p(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)
    fun v(x: Float) = x * s
}

internal fun bodyColorOf(creatureId: Int): Color = BodyColors[creatureId % BodyColors.size]

@Composable
fun CreatureArt(creatureId: Int, stage: Stage, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = minOf(size.width, size.height)
        val geo = Geo((size.width - s) / 2f, (size.height - s) / 2f, s)
        if (stage == Stage.EGG) {
            drawEgg(creatureId, geo)
        } else {
            val k = when (stage) {
                Stage.BABY -> 0.80f
                Stage.TEEN -> 0.93f
                Stage.ADULT -> 1.0f
                Stage.EGG -> 1.0f
            }
            withTransform({ scale(k, k, pivot = geo.p(0.5f, 0.82f)) }) {
                drawCreature(creatureId, stage, geo)
            }
        }
    }
}

private fun DrawScope.circle(
    g: Geo, color: Color, x: Float, y: Float, r: Float, alpha: Float = 1f,
) = drawCircle(color, radius = g.v(r), center = g.p(x, y), alpha = alpha)

private fun DrawScope.oval(
    g: Geo, color: Color, cx: Float, cy: Float, rx: Float, ry: Float, alpha: Float = 1f,
) = drawOval(
    color = color,
    topLeft = g.p(cx - rx, cy - ry),
    size = Size(g.v(rx * 2), g.v(ry * 2)),
    alpha = alpha,
)

private fun DrawScope.line(
    g: Geo, color: Color, x1: Float, y1: Float, x2: Float, y2: Float, width: Float,
) = drawLine(
    color = color,
    start = g.p(x1, y1),
    end = g.p(x2, y2),
    strokeWidth = g.v(width),
    cap = StrokeCap.Round,
)

private fun DrawScope.fillPoly(g: Geo, color: Color, vararg points: Pair<Float, Float>) {
    if (points.isEmpty()) return
    val path = Path()
    val first = g.p(points[0].first, points[0].second)
    path.moveTo(first.x, first.y)
    for (i in 1 until points.size) {
        val pt = g.p(points[i].first, points[i].second)
        path.lineTo(pt.x, pt.y)
    }
    path.close()
    drawPath(path, color)
}

private fun DrawScope.sparkle(g: Geo, color: Color, x: Float, y: Float, r: Float) {
    fillPoly(
        g, color,
        x to (y - r),
        (x + r * 0.28f) to (y - r * 0.28f),
        (x + r) to y,
        (x + r * 0.28f) to (y + r * 0.28f),
        x to (y + r),
        (x - r * 0.28f) to (y + r * 0.28f),
        (x - r) to y,
        (x - r * 0.28f) to (y - r * 0.28f),
    )
}

private fun DrawScope.drawEye(g: Geo, x: Float, y: Float, rx: Float, ry: Float) {
    oval(g, ArtWhite, x, y, rx, ry)
    oval(g, ArtInk, x, y + ry * 0.08f, rx * 0.52f, ry * 0.56f)
    circle(g, ArtWhite, x - rx * 0.18f, y - ry * 0.20f, rx * 0.18f)
}

private fun DrawScope.drawEgg(creatureId: Int, g: Geo) {
    val body = bodyColorOf(creatureId)
    val shell = lerp(body, ArtWhite, 0.74f)
    val accent = lerp(body, ArtInk, 0.12f)

    oval(g, Color.Black, 0.5f, 0.88f, 0.22f, 0.05f, alpha = 0.10f)

    fun pt(x: Float, y: Float) = g.p(x, y)
    val egg = Path().apply {
        val p0 = pt(0.5f, 0.84f)
        moveTo(p0.x, p0.y)
        cubicTo(
            pt(0.30f, 0.84f).x, pt(0.30f, 0.84f).y,
            pt(0.25f, 0.62f).x, pt(0.25f, 0.62f).y,
            pt(0.30f, 0.44f).x, pt(0.30f, 0.44f).y,
        )
        cubicTo(
            pt(0.33f, 0.28f).x, pt(0.33f, 0.28f).y,
            pt(0.42f, 0.17f).x, pt(0.42f, 0.17f).y,
            pt(0.5f, 0.17f).x, pt(0.5f, 0.17f).y,
        )
        cubicTo(
            pt(0.58f, 0.17f).x, pt(0.58f, 0.17f).y,
            pt(0.67f, 0.28f).x, pt(0.67f, 0.28f).y,
            pt(0.70f, 0.44f).x, pt(0.70f, 0.44f).y,
        )
        cubicTo(
            pt(0.75f, 0.62f).x, pt(0.75f, 0.62f).y,
            pt(0.70f, 0.84f).x, pt(0.70f, 0.84f).y,
            p0.x, p0.y,
        )
        close()
    }
    drawPath(egg, shell)

    clipPath(egg) {
        circle(g, accent, 0.40f, 0.47f, 0.055f, 0.72f)
        circle(g, accent, 0.61f, 0.56f, 0.045f, 0.72f)
        circle(g, accent, 0.44f, 0.69f, 0.035f, 0.72f)
        circle(g, accent, 0.60f, 0.34f, 0.025f, 0.60f)

        val band = Path()
        val b0 = pt(0.22f, 0.53f)
        band.moveTo(b0.x, b0.y)
        listOf(
            0.32f to 0.46f, 0.42f to 0.53f, 0.52f to 0.46f,
            0.62f to 0.53f, 0.72f to 0.46f, 0.80f to 0.53f,
        ).forEach { (x, y) ->
            val pt = pt(x, y)
            band.lineTo(pt.x, pt.y)
        }
        drawPath(
            band, accent,
            style = Stroke(g.v(0.024f), cap = StrokeCap.Round, join = StrokeJoin.Round),
            alpha = 0.55f,
        )
    }
    oval(g, ArtWhite, 0.41f, 0.33f, 0.05f, 0.085f, alpha = 0.55f)

    // Tiny sparkles so even an egg feels magical
    sparkle(g, ArtGold, 0.80f, 0.30f, 0.045f)
    sparkle(g, ArtGold, 0.20f, 0.66f, 0.035f)
}

private fun DrawScope.drawCreature(creatureId: Int, stage: Stage, g: Geo) {
    val body = bodyColorOf(creatureId)
    val dark = lerp(body, ArtInk, 0.30f)
    val light = lerp(body, ArtWhite, 0.42f)
    val belly = lerp(body, ArtWhite, 0.58f)
    val ear = (creatureId / 10) % 5
    val eyeStyle = (creatureId / 5) % 3
    val pattern = creatureId % 3
    val hasTail = creatureId % 2 == 0
    val adult = stage == Stage.ADULT
    val teen = stage == Stage.TEEN

    if (adult) {
        circle(g, ArtGold, 0.5f, 0.55f, 0.44f, 0.12f)
    }

    oval(g, Color.Black, 0.5f, 0.88f, 0.24f, 0.05f, alpha = 0.10f)

    if (hasTail) {
        val tail = Path().apply {
            val a = g.p(0.72f, 0.72f)
            val b = g.p(0.92f, 0.64f)
            val c = g.p(0.86f, 0.44f)
            moveTo(a.x, a.y)
            quadraticBezierTo(b.x, b.y, c.x, c.y)
        }
        drawPath(tail, dark, style = Stroke(g.v(0.06f), cap = StrokeCap.Round))
        circle(g, dark, 0.86f, 0.43f, 0.05f)
    }

    when (ear) {
        0 -> { // pointed ears
            fillPoly(g, body, 0.30f to 0.48f, 0.25f to 0.21f, 0.46f to 0.36f)
            fillPoly(g, body, 0.70f to 0.48f, 0.75f to 0.21f, 0.54f to 0.36f)
            fillPoly(g, light, 0.32f to 0.43f, 0.29f to 0.28f, 0.41f to 0.36f)
            fillPoly(g, light, 0.68f to 0.43f, 0.71f to 0.28f, 0.59f to 0.36f)
        }
        1 -> { // antennae
            line(g, dark, 0.42f, 0.36f, 0.35f, 0.13f, 0.035f)
            line(g, dark, 0.58f, 0.36f, 0.65f, 0.13f, 0.035f)
            circle(g, body, 0.34f, 0.11f, 0.052f)
            circle(g, body, 0.66f, 0.11f, 0.052f)
            circle(g, ArtWhite, 0.34f, 0.11f, 0.018f, 0.8f)
            circle(g, ArtWhite, 0.66f, 0.11f, 0.018f, 0.8f)
        }
        2 -> { // horns
            fillPoly(g, body, 0.35f to 0.42f, 0.29f to 0.19f, 0.46f to 0.32f)
            fillPoly(g, body, 0.65f to 0.42f, 0.71f to 0.19f, 0.54f to 0.32f)
            fillPoly(g, light, 0.37f to 0.37f, 0.32f to 0.24f, 0.42f to 0.32f)
            fillPoly(g, light, 0.63f to 0.37f, 0.68f to 0.24f, 0.58f to 0.32f)
        }
        3 -> { // round bear ears
            circle(g, body, 0.31f, 0.38f, 0.105f)
            circle(g, body, 0.69f, 0.38f, 0.105f)
            circle(g, light, 0.31f, 0.38f, 0.055f)
            circle(g, light, 0.69f, 0.38f, 0.055f)
        }
        else -> { // leaf sprout
            line(g, dark, 0.50f, 0.36f, 0.50f, 0.24f, 0.035f)
            fillPoly(g, lerp(body, ArtLeaf, 0.55f), 0.50f to 0.26f, 0.35f to 0.16f, 0.47f to 0.30f)
            fillPoly(g, lerp(body, ArtLeaf, 0.55f), 0.50f to 0.26f, 0.67f to 0.14f, 0.56f to 0.30f)
        }
    }

    // Body
    oval(g, body, 0.5f, 0.60f, 0.28f, 0.27f)

    // Patterns clipped to the body
    val bodyPath = Path().apply {
        addOval(Rect(g.p(0.22f, 0.33f), g.p(0.78f, 0.87f)))
    }
    clipPath(bodyPath) {
        when (pattern) {
            0 -> {
                circle(g, dark, 0.30f, 0.50f, 0.045f, 0.55f)
                circle(g, dark, 0.72f, 0.52f, 0.038f, 0.55f)
                circle(g, dark, 0.74f, 0.71f, 0.03f, 0.55f)
                circle(g, dark, 0.27f, 0.70f, 0.028f, 0.55f)
            }
            1 -> {
                line(g, dark, 0.25f, 0.45f, 0.35f, 0.38f, 0.03f)
                line(g, dark, 0.75f, 0.45f, 0.65f, 0.38f, 0.03f)
                line(g, dark, 0.78f, 0.62f, 0.72f, 0.60f, 0.03f)
                line(g, dark, 0.22f, 0.62f, 0.28f, 0.60f, 0.03f)
            }
            else -> {
                // no extra pattern, belly does the work
            }
        }
    }

    // Belly
    oval(g, belly, 0.5f, 0.68f, 0.17f, 0.155f, alpha = 0.95f)

    // Feet
    oval(g, dark, 0.39f, 0.85f, 0.09f, 0.045f)
    oval(g, dark, 0.61f, 0.85f, 0.09f, 0.045f)

    if (teen || adult) {
        oval(g, dark, 0.215f, 0.64f, 0.05f, 0.085f)
        oval(g, dark, 0.785f, 0.64f, 0.05f, 0.085f)
    }

    // Cheeks
    circle(g, ArtPink, 0.335f, 0.655f, 0.038f, 0.5f)
    circle(g, ArtPink, 0.665f, 0.655f, 0.038f, 0.5f)

    // Eyes
    val eyeY = 0.53f
    if (eyeStyle == 2) {
        drawEye(g, 0.385f, eyeY, 0.055f, 0.063f)
        drawEye(g, 0.615f, eyeY, 0.055f, 0.063f)
        drawEye(g, 0.50f, 0.425f, 0.042f, 0.048f)
    } else {
        val rx = if (eyeStyle == 0) 0.072f else 0.064f
        val ry = if (eyeStyle == 0) 0.082f else 0.072f
        drawEye(g, 0.41f, eyeY, rx, ry)
        drawEye(g, 0.59f, eyeY, rx, ry)
    }

    // Smile
    drawArc(
        color = ArtInk,
        startAngle = 20f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = g.p(0.45f, 0.605f),
        size = Size(g.v(0.10f), g.v(0.075f)),
        style = Stroke(width = g.v(0.016f), cap = StrokeCap.Round),
    )

    if (teen) {
        fillPoly(g, dark, 0.45f to 0.35f, 0.50f to 0.26f, 0.53f to 0.35f)
        fillPoly(g, dark, 0.52f to 0.35f, 0.58f to 0.29f, 0.59f to 0.37f)
    }

    if (adult) {
        // Crown
        fillPoly(
            g, ArtGold,
            0.37f to 0.32f, 0.39f to 0.17f, 0.46f to 0.25f,
            0.50f to 0.13f, 0.54f to 0.25f, 0.61f to 0.17f, 0.63f to 0.32f,
        )
        circle(g, ArtPink, 0.50f, 0.27f, 0.022f)
        circle(g, ArtTeal, 0.42f, 0.285f, 0.016f)
        circle(g, ArtTeal, 0.58f, 0.285f, 0.016f)
        drawLine(
            color = lerp(ArtGold, ArtInk, 0.25f),
            start = g.p(0.37f, 0.32f),
            end = g.p(0.63f, 0.32f),
            strokeWidth = g.v(0.018f),
            cap = StrokeCap.Round,
        )
        sparkle(g, ArtGold, 0.15f, 0.30f, 0.06f)
        sparkle(g, ArtGold, 0.86f, 0.38f, 0.05f)
        sparkle(g, ArtPink, 0.85f, 0.74f, 0.04f)
        sparkle(g, ArtTeal, 0.17f, 0.70f, 0.038f)
    }
}
