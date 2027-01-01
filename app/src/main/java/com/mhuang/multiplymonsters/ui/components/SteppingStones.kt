package com.mhuang.multiplymonsters.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mhuang.multiplymonsters.R
import com.mhuang.multiplymonsters.domain.Stage
import com.mhuang.multiplymonsters.ui.bilingual
import com.mhuang.multiplymonsters.ui.theme.Ink
import com.mhuang.multiplymonsters.ui.theme.OrangeSoft
import com.mhuang.multiplymonsters.ui.theme.PinkSoft
import com.mhuang.multiplymonsters.ui.theme.Purple
import com.mhuang.multiplymonsters.ui.theme.PurpleSoft
import com.mhuang.multiplymonsters.ui.theme.TealSoft
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val StoneColors = listOf(PurpleSoft, TealSoft, OrangeSoft, PinkSoft)

/**
 * Optional skip-counting "stepping stones" animation for any table 1..10.
 * Ten stones count up by the table; a little creature hops from stone to stone.
 */
@Composable
fun SteppingStonesDialog(initialTable: Int, onDismiss: () -> Unit) {
    var table by remember { mutableStateOf(initialTable.coerceIn(1, 10)) }
    var replay by remember(table) { mutableStateOf(0) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(table, replay) {
        progress.snapTo(0f)
        progress.animateTo(10f, animationSpec = tween(5200, easing = LinearEasing))
    }
    val step by remember { derivedStateOf { progress.value.toInt().coerceIn(0, 10) } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.93f),
            shape = RoundedCornerShape(30.dp),
            color = Color.White,
            shadowElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = bilingual(R.string.skip_count_title, R.string.skip_count_title_zh, table),
                    fontSize = 24.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Purple,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (step < 10) {
                        stringResource(R.string.skip_count_step, step + 1, table, (step + 1) * table)
                    } else {
                        bilingual(R.string.skip_count_done, R.string.skip_count_done_zh, 10 * table)
                    },
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (t in 1..10) {
                        Surface(
                            onClick = { if (t != table) table = t },
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = if (t == table) Purple else PurpleSoft,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = t.toString(),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (t == table) Color.White else Ink,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                ) {
                    val density = LocalDensity.current
                    val w = constraints.maxWidth.toFloat()
                    val h = constraints.maxHeight.toFloat()
                    val padX = with(density) { 38.dp.toPx() }
                    val padTop = with(density) { 92.dp.toPx() }
                    val padBottom = with(density) { 52.dp.toPx() }
                    val stoneW = with(density) { 66.dp.toPx() }
                    val stoneH = with(density) { 46.dp.toPx() }
                    val tokenSize = with(density) { 48.dp.toPx() }
                    val hopHeight = with(density) { 34.dp.toPx() }

                    val positions = remember(w, h) {
                        val xs = (0..4).map { padX + (w - 2 * padX) * (it / 4f) }
                        val yTop = padTop
                        val yBottom = h - padBottom
                        (0 until 10).map { i ->
                            if (i < 5) Offset(xs[i], yTop) else Offset(xs[9 - i], yBottom)
                        }
                    }

                    Canvas(Modifier.fillMaxSize()) {
                        val trail = Path().apply {
                            moveTo(positions[0].x, positions[0].y + stoneH * 0.62f)
                            for (i in 1 until 10) {
                                lineTo(positions[i].x, positions[i].y + stoneH * 0.62f)
                            }
                        }
                        drawPath(
                            path = trail,
                            color = Color(0xFFE3DDFA),
                            style = Stroke(
                                width = with(density) { 6.dp.toPx() },
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 16f)),
                            ),
                        )
                    }

                    val current = progress.value
                    for (i in 0 until 10) {
                        val reached = current >= i
                        val pop = (current - i).coerceIn(0f, 1f)
                        val scale = if (reached) 0.86f + 0.14f * min(1f, pop * 4f) else 0.86f
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (positions[i].x - stoneW / 2f).roundToInt(),
                                        (positions[i].y - stoneH / 2f).roundToInt(),
                                    )
                                }
                                .size(66.dp, 46.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = if (reached) 1f else 0.38f
                                }
                                .clip(RoundedCornerShape(50))
                                .background(StoneColors[i % StoneColors.size]),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = ((i + 1) * table).toString(),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink,
                            )
                        }
                    }

                    val p = current.coerceIn(0f, 9.999f)
                    val idx = p.toInt()
                    val frac = p - idx
                    val from = positions[idx]
                    val to = positions[min(idx + 1, 9)]
                    val tx = from.x + (to.x - from.x) * frac
                    val ty = from.y + (to.y - from.y) * frac -
                        stoneH * 0.55f - tokenSize * 0.55f -
                        sin(frac * PI).toFloat() * hopHeight
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (tx - tokenSize / 2f).roundToInt(),
                                    ty.roundToInt(),
                                )
                            }
                            .size(48.dp),
                    ) {
                        CreatureArt(
                            creatureId = (table - 1).coerceIn(0, 54),
                            stage = Stage.BABY,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PrimaryButton(
                        text = "↻",
                        onClick = { replay++ },
                        modifier = Modifier.weight(0.35f),
                        color = PurpleSoft,
                        contentColor = Ink,
                    )
                    PrimaryButton(
                        text = bilingual(R.string.collection_close, R.string.collection_close_zh),
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.65f),
                        color = Purple,
                    )
                }
            }
        }
    }
}
