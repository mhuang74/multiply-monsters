package com.mhuang.multiplymonsters.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mhuang.multiplymonsters.R
import com.mhuang.multiplymonsters.domain.Catalog
import com.mhuang.multiplymonsters.domain.FactProgress
import com.mhuang.multiplymonsters.ui.components.ChoiceGrid
import com.mhuang.multiplymonsters.ui.components.FullWidthButton
import com.mhuang.multiplymonsters.ui.components.RoundIconButton
import com.mhuang.multiplymonsters.ui.theme.Coral
import com.mhuang.multiplymonsters.ui.theme.Cream
import com.mhuang.multiplymonsters.ui.theme.Ink
import com.mhuang.multiplymonsters.ui.theme.InkSoft
import com.mhuang.multiplymonsters.ui.theme.Purple
import com.mhuang.multiplymonsters.ui.theme.PurpleSoft
import com.mhuang.multiplymonsters.ui.theme.Teal
import com.mhuang.multiplymonsters.ui.theme.TealSoft
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ParentScreen(vm: MainViewModel, progress: Map<Int, FactProgress>) {
    var unlocked by remember { mutableStateOf(false) }
    val raceCount by vm.raceCount.collectAsState()
    BackHandler { vm.goHome() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream),
    ) {
        if (!unlocked) {
            ParentGate(
                onUnlock = { unlocked = true },
                onBack = { vm.goHome() },
            )
        } else {
            ParentContent(
                vm = vm,
                progress = progress,
                raceCount = raceCount,
                onBack = { vm.goHome() },
            )
        }
    }
}

@Composable
private fun ParentGate(onUnlock: () -> Unit, onBack: () -> Unit) {
    var wrong by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
    ) {
        RoundIconButton(
            label = "←",
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = bilingual(R.string.parent_gate_title, R.string.parent_gate_title_zh),
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Purple,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = bilingual(R.string.parent_gate_body, R.string.parent_gate_body_zh),
                fontSize = 34.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (wrong) bilingual(R.string.parent_gate_wrong, R.string.parent_gate_wrong_zh) else " ",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Coral,
            )
            Spacer(Modifier.height(16.dp))
            ChoiceGrid(
                options = listOf(36, 39, 42, 26),
                correctAnswer = null,
                enabled = true,
                onPick = { value ->
                    if (value == 39) onUnlock() else wrong = true
                },
            )
        }
    }
}

@Composable
private fun ParentContent(
    vm: MainViewModel,
    progress: Map<Int, FactProgress>,
    raceCount: Int,
    onBack: () -> Unit,
) {
    var showResetDialog by remember { mutableStateOf(false) }

    val seen = progress.values.filter { it.attempts > 0 }
    val totalAttempts = seen.sumOf { it.attempts }
    val totalCorrect = seen.sumOf { it.correct }
    val accuracy = if (totalAttempts > 0) {
        (totalCorrect * 100f / totalAttempts).roundToInt()
    } else {
        null
    }
    val avgMs = if (totalAttempts > 0) {
        seen.sumOf { it.totalResponseMs } / totalAttempts
    } else {
        null
    }
    val level3 = progress.values.count { it.level >= 3 }
    val mastered = progress.values.count { it.level >= 5 }
    val weakest = seen.sortedWith(
        compareBy({ it.accuracy() }, { it.level }, { -it.attempts }, { it.factId })
    ).take(8)

    val dash = stringResource(R.string.parent_empty_value)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundIconButton(label = "←", onClick = onBack)
            Text(
                text = bilingual(R.string.parent_title, R.string.parent_title_zh),
                fontSize = 26.sp,
                lineHeight = 31.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    label = bilingual(R.string.parent_accuracy, R.string.parent_accuracy_zh),
                    value = accuracy?.let { "$it%" } ?: dash,
                    modifier = Modifier.weight(1f),
                    tint = PurpleSoft,
                )
                StatCard(
                    label = bilingual(R.string.parent_avg_time, R.string.parent_avg_time_zh),
                    value = avgMs?.let { secondsLabel(it) } ?: dash,
                    modifier = Modifier.weight(1f),
                    tint = TealSoft,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    label = bilingual(R.string.parent_seen, R.string.parent_seen_zh),
                    value = stringResource(R.string.parent_fact_seen_of, seen.size, Catalog.FACT_COUNT),
                    modifier = Modifier.weight(1f),
                    tint = PurpleSoft,
                )
                StatCard(
                    label = bilingual(R.string.parent_level3, R.string.parent_level3_zh),
                    value = level3.toString(),
                    modifier = Modifier.weight(1f),
                    tint = TealSoft,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    label = bilingual(R.string.parent_mastered, R.string.parent_mastered_zh),
                    value = mastered.toString(),
                    modifier = Modifier.weight(1f),
                    tint = PurpleSoft,
                )
                StatCard(
                    label = bilingual(R.string.parent_races, R.string.parent_races_zh),
                    value = raceCount.toString(),
                    modifier = Modifier.weight(1f),
                    tint = TealSoft,
                )
            }

            Text(
                text = bilingual(R.string.parent_weakest, R.string.parent_weakest_zh),
                modifier = Modifier.padding(top = 6.dp),
                fontSize = 20.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
            )
            if (weakest.isEmpty()) {
                Text(
                    text = bilingual(R.string.parent_no_weak, R.string.parent_no_weak_zh),
                    fontSize = 15.sp,
                    color = InkSoft,
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        for (p in weakest) {
                            val fact = Catalog.fact(p.factId)
                            val pct = (p.accuracy() * 100f).roundToInt()
                            val avg = p.totalResponseMs / p.attempts
                            Text(
                                text = bilingual(
                                    R.string.parent_weak_row,
                                    R.string.parent_weak_row_zh,
                                    fact.a,
                                    fact.b,
                                    pct,
                                    p.level,
                                    secondsLabel(avg),
                                ),
                                modifier = Modifier.padding(vertical = 6.dp),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Ink,
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = bilingual(R.string.parent_sound, R.string.parent_sound_zh),
                        modifier = Modifier.weight(1f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                    )
                    Switch(
                        checked = vm.soundOn,
                        onCheckedChange = { vm.toggleSound() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Teal,
                        ),
                    )
                }
            }

            FullWidthButton(
                text = bilingual(R.string.parent_reset, R.string.parent_reset_zh),
                onClick = { showResetDialog = true },
                color = Coral,
            )
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    text = bilingual(R.string.parent_reset_confirm_title, R.string.parent_reset_confirm_title_zh),
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
            },
            text = { Text(bilingual(R.string.parent_reset_confirm_body, R.string.parent_reset_confirm_body_zh), color = InkSoft) },
            confirmButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    vm.resetAllProgress()
                }) {
                    Text(
                        text = bilingual(R.string.parent_reset_yes, R.string.parent_reset_yes_zh),
                        fontWeight = FontWeight.ExtraBold,
                        color = Coral,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(
                        text = bilingual(R.string.parent_cancel, R.string.parent_cancel_zh),
                        fontWeight = FontWeight.Bold,
                        color = InkSoft,
                    )
                }
            },
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier, tint: Color) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = tint,
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkSoft,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
            )
        }
    }
}

@Composable
private fun secondsLabel(ms: Long): String {
    val text = String.format(Locale.US, "%.1f", ms.coerceAtLeast(0) / 1000.0)
    return stringResource(R.string.race_seconds, text)
}
