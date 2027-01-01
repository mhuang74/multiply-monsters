package com.mhuang.multiplymonsters.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mhuang.multiplymonsters.R
import com.mhuang.multiplymonsters.ui.theme.Ink
import com.mhuang.multiplymonsters.ui.theme.OrangeSoft
import com.mhuang.multiplymonsters.ui.theme.PurpleSoft
import com.mhuang.multiplymonsters.ui.theme.Teal
import kotlin.math.min

internal val DotRowColors = listOf(
    Color(0xFF7C6CF5), Color(0xFFFF8FB8), Color(0xFF37C9A6), Color(0xFFFFB84D),
    Color(0xFF5BB8FF), Color(0xFFB58CFF), Color(0xFFFF7A6B), Color(0xFF8FD45A),
    Color(0xFF4FD1C5), Color(0xFFFFD34E),
)

/** Dot array that shows a x b as rows of dots (row = a, columns = b). */
@Composable
fun DotArray(a: Int, b: Int, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val maxW = maxWidth
        val maxH = 150.dp
        val cell = minOf(
            maxW / b.coerceAtLeast(1).toFloat(),
            maxH / a.coerceAtLeast(1).toFloat(),
            56.dp,
        )
        val w = cell * b.toFloat()
        val h = cell * a.toFloat()
        Canvas(Modifier.size(w, h)) {
            val cw = size.width / b
            val ch = size.height / a
            val r = minOf(cw, ch) * 0.33f
            for (row in 0 until a) {
                for (col in 0 until b) {
                    drawCircle(
                        color = DotRowColors[row % DotRowColors.size],
                        radius = r,
                        center = Offset(cw * (col + 0.5f), ch * (row + 0.5f)),
                    )
                }
            }
        }
    }
}

/**
 * Large number pad with a big answer display, backspace and a check key.
 * Digits are capped at 3 so answers up to 100 fit comfortably.
 */
@Composable
fun NumberPad(
    input: String,
    enabled: Boolean = true,
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(2.dp, PurpleSoft, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = input.ifEmpty { "?" },
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
            )
        }
        val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))
        for (row in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (digit in row) {
                    PadKey(digit.toString(), Modifier.weight(1f), Color.White, Ink, enabled) {
                        onDigit(digit)
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PadKey(stringResource(R.string.session_backspace), Modifier.weight(1f), OrangeSoft, Ink, enabled) {
                onBackspace()
            }
            PadKey("0", Modifier.weight(1f), Color.White, Ink, enabled) {
                onDigit(0)
            }
            PadKey(stringResource(R.string.session_check), Modifier.weight(1f), Teal, Color.White, enabled) {
                onSubmit()
            }
        }
    }
}

@Composable
private fun PadKey(
    label: String,
    modifier: Modifier,
    background: Color,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(18.dp),
        color = background,
        contentColor = contentColor,
        shadowElevation = 2.dp,
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(text = label, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

/** 2x2 grid of big answer buttons used for multiple choice (levels 0-1). */
@Composable
fun ChoiceGrid(
    options: List<Int>,
    correctAnswer: Int?,
    enabled: Boolean,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fills = listOf(PurpleSoft, Color(0xFFE4F8F2), OrangeSoft, Color(0xFFFFE9F2))
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (rowIndex in 0 until 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                for (colIndex in 0 until 2) {
                    val index = rowIndex * 2 + colIndex
                    val value = options.getOrNull(index) ?: continue
                    val isCorrect = correctAnswer == value
                    val fill = if (isCorrect) Color(0xFFB8F0D0) else fills[index % fills.size]
                    Surface(
                        onClick = { if (enabled) onPick(value) },
                        enabled = enabled,
                        modifier = Modifier
                            .weight(1f)
                            .height(78.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = fill,
                        contentColor = Ink,
                        shadowElevation = 2.dp,
                    ) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(text = value.toString(), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

/** Shared padding helper for the 2x2 grid when only 3 columns would leave a gap. */
@Composable
fun DotArrayCard(a: Int, b: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        DotArray(a = a, b = b)
    }
}
