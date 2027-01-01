package com.mhuang.multiplymonsters.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mhuang.multiplymonsters.R
import com.mhuang.multiplymonsters.domain.Catalog
import com.mhuang.multiplymonsters.domain.NeighborHint
import com.mhuang.multiplymonsters.domain.Stage
import com.mhuang.multiplymonsters.ui.bilingual
import com.mhuang.multiplymonsters.ui.theme.InkSoft
import com.mhuang.multiplymonsters.ui.theme.Orange
import com.mhuang.multiplymonsters.ui.theme.Purple
import kotlinx.coroutines.delay
import kotlin.math.min

/**
 * Row-of-dots array that plays a "add one row" or "remove one row" animation.
 * [baseRows] x [cols] is the known neighbor; the target fact has one more row
 * when [adding] and one fewer row otherwise.
 */
@Composable
fun SteppingArray(
    baseRows: Int,
    cols: Int,
    adding: Boolean,
    modifier: Modifier = Modifier,
    replay: Int = 0,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(baseRows, cols, adding, replay) {
        progress.snapTo(0f)
        delay(500)
        progress.animateTo(1f, animationSpec = tween(950, easing = FastOutSlowInEasing))
    }
    Canvas(modifier) {
        val p = progress.value
        val colsSafe = cols.coerceAtLeast(1)
        val baseSafe = baseRows.coerceAtLeast(1)
        val rowsNow = if (adding) baseSafe + p else (baseSafe - p).coerceAtLeast(0.2f)
        val rowH = size.height / rowsNow
        val cellW = size.width / colsSafe
        val radius = min(cellW, rowH) * 0.30f
        val totalRows = if (adding) baseSafe + 1 else baseSafe

        for (row in 0 until totalRows) {
            val isChange = if (adding) row == baseSafe else row == baseSafe - 1
            var alpha = 1f
            var scale = 1f
            if (isChange) {
                if (adding) {
                    alpha = p
                    scale = 0.45f + 0.55f * p
                } else {
                    alpha = 1f - p
                    scale = 1f - 0.55f * p
                }
                val highlight = if (adding) p else 1f - p
                drawRoundRect(
                    color = Orange.copy(alpha = 0.20f * highlight),
                    topLeft = Offset(0f, row * rowH + rowH * 0.08f),
                    size = Size(size.width, rowH * 0.84f),
                    cornerRadius = CornerRadius(rowH * 0.32f, rowH * 0.32f),
                )
            }
            if (alpha <= 0.01f) continue
            for (col in 0 until colsSafe) {
                drawCircle(
                    color = DotRowColors[row % DotRowColors.size].copy(alpha = alpha),
                    radius = radius * scale,
                    center = Offset(cellW * (col + 0.5f), (row + 0.5f) * rowH),
                )
            }
        }
    }
}

/**
 * Teaching panel shown when a fact is introduced or after a miss: the known
 * neighbor equation, the one-row change, and the animated array.
 */
@Composable
fun NeighborHintPanel(hint: NeighborHint, modifier: Modifier = Modifier) {
    var replay by remember(hint) { mutableStateOf(0) }
    val creatureId = remember(hint) { Catalog.fact(hint.factId).creatureId }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        color = Color.White,
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(44.dp)) {
                    CreatureArt(
                        creatureId = creatureId,
                        stage = Stage.BABY,
                        modifier = Modifier.size(44.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.hint_known,
                            hint.neighborA,
                            hint.neighborB,
                            hint.neighborAnswer,
                        ),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkSoft,
                    )
                    Text(
                        text = bilingual(
                            if (hint.adding) R.string.hint_add_row else R.string.hint_remove_row,
                            if (hint.adding) R.string.hint_add_row_zh else R.string.hint_remove_row_zh,
                            hint.cols,
                            hint.factAnswer,
                        ),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Purple,
                    )
                }
                RoundIconButton(label = "↻", onClick = { replay++ })
            }
            SteppingArray(
                baseRows = hint.baseRows,
                cols = hint.cols,
                adding = hint.adding,
                replay = replay,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .padding(top = 4.dp),
            )
        }
    }
}
