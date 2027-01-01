package com.mhuang.multiplymonsters.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mhuang.multiplymonsters.R
import com.mhuang.multiplymonsters.domain.Stage
import com.mhuang.multiplymonsters.ui.bilingual
import com.mhuang.multiplymonsters.ui.theme.Ink
import com.mhuang.multiplymonsters.ui.theme.Purple

@Composable
fun stageLabel(stage: Stage): String = when (stage) {
    Stage.EGG -> bilingual(R.string.creature_stage_egg, R.string.creature_stage_egg_zh)
    Stage.BABY -> bilingual(R.string.creature_stage_baby, R.string.creature_stage_baby_zh)
    Stage.TEEN -> bilingual(R.string.creature_stage_teen, R.string.creature_stage_teen_zh)
    Stage.ADULT -> bilingual(R.string.creature_stage_adult, R.string.creature_stage_adult_zh)
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Purple,
    contentColor: Color = Color.White,
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 56.dp),
        shape = RoundedCornerShape(24.dp),
        color = color,
        contentColor = contentColor,
        shadowElevation = 4.dp,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 26.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                color = contentColor,
                fontSize = 21.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun RoundIconButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = Color.White,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        shape = CircleShape,
        color = background,
        shadowElevation = 2.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = label, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        }
    }
}

@Composable
fun FullWidthButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Purple,
    contentColor: Color = Color.White,
    enabled: Boolean = true,
) {
    PrimaryButton(
        text = text,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        color = color,
        contentColor = contentColor,
        enabled = enabled,
    )
}
