package com.mhuang.multiplymonsters.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mhuang.multiplymonsters.R
import com.mhuang.multiplymonsters.domain.AnswerMode
import com.mhuang.multiplymonsters.domain.Catalog
import com.mhuang.multiplymonsters.domain.FactProgress
import com.mhuang.multiplymonsters.domain.Mastery
import com.mhuang.multiplymonsters.domain.SessionPhase
import com.mhuang.multiplymonsters.domain.Stage
import com.mhuang.multiplymonsters.ui.components.ChoiceGrid
import com.mhuang.multiplymonsters.ui.components.Confetti
import com.mhuang.multiplymonsters.ui.components.CreatureArt
import com.mhuang.multiplymonsters.ui.components.CreatureBubble
import com.mhuang.multiplymonsters.ui.components.DotArray
import com.mhuang.multiplymonsters.ui.components.NeighborHintPanel
import com.mhuang.multiplymonsters.ui.components.NumberPad
import com.mhuang.multiplymonsters.ui.components.PrimaryButton
import com.mhuang.multiplymonsters.ui.components.RoundIconButton
import com.mhuang.multiplymonsters.ui.components.SteppingStonesDialog
import com.mhuang.multiplymonsters.ui.theme.Cream
import com.mhuang.multiplymonsters.ui.theme.Ink
import com.mhuang.multiplymonsters.ui.theme.InkSoft
import com.mhuang.multiplymonsters.ui.theme.Mint
import com.mhuang.multiplymonsters.ui.theme.Purple
import com.mhuang.multiplymonsters.ui.theme.Teal

@Composable
fun SessionScreen(vm: MainViewModel, progress: Map<Int, FactProgress>) {
    val state = vm.sessionState
    if (state == null) {
        LaunchedEffect(Unit) { vm.goHome() }
        return
    }

    val fact = Catalog.fact(state.factId)
    val creature = Catalog.creature(fact.creatureId)
    val creatureLevel = creature.factIds.minOf { progress[it]?.level ?: 0 }
    val stage = Mastery.stage(creatureLevel)
    val correctAnswer = fact.answer

    var input by remember { mutableStateOf("") }
    var showExit by remember { mutableStateOf(false) }
    var showSkip by remember { mutableStateOf(false) }

    BackHandler {
        if (state.finished) vm.finishSession() else showExit = true
    }

    LaunchedEffect(state.factId, state.phase, state.feedbackTick) {
        if (state.phase == SessionPhase.ASK || state.phase == SessionPhase.CORRECTING) {
            input = ""
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Cream, Color(0xFFF1ECFF)))),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RoundIconButton(label = "✕", onClick = { showExit = true })
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White),
                ) {
                    val fraction = (state.scored.toFloat() / state.target).coerceIn(0f, 1f)
                    if (fraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .background(Purple),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.session_progress, state.scored.coerceAtMost(state.target), state.target),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
            }

            // Creature, neighbor hint, or dot array while correcting a miss
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val hint = state.hint
                val showHint = hint != null &&
                    (state.phase == SessionPhase.CORRECTING ||
                        (state.phase == SessionPhase.ASK && state.introducing))
                when {
                    showHint && hint != null -> {
                        NeighborHintPanel(
                            hint = hint,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 34.dp, bottom = 2.dp),
                        )
                    }
                    state.phase == SessionPhase.CORRECTING -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = Color.White,
                                shadowElevation = 2.dp,
                            ) {
                                Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                    DotArray(a = fact.a, b = fact.b)
                                }
                            }
                            Text(
                                text = bilingual(R.string.session_count_dots, R.string.session_count_dots_zh),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Purple,
                            )
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(1f, matchHeightConstraintsFirst = true),
                            contentAlignment = Alignment.Center,
                        ) {
                            CreatureBubble(
                                creatureId = fact.creatureId,
                                stage = stage,
                                feedbackTick = state.feedbackTick,
                                lastCorrect = state.lastCorrect,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                Surface(
                    onClick = { showSkip = true },
                    modifier = Modifier.align(Alignment.TopEnd),
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    shadowElevation = 2.dp,
                ) {
                    Text(
                        text = bilingual(R.string.skip_count_button, R.string.skip_count_button_zh, fact.a),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Purple,
                    )
                }
            }

            Text(
                text = stringResource(R.string.session_question, fact.a, fact.b),
                modifier = Modifier.fillMaxWidth(),
                fontSize = 44.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                textAlign = TextAlign.Center,
            )

            // Answer area
            when {
                state.phase == SessionPhase.CORRECTING -> {
                    NumberPad(
                        input = input,
                        enabled = true,
                        onDigit = { d -> if (input.length < 3) input += d.toString() },
                        onBackspace = { input = input.dropLast(1) },
                        onSubmit = { if (input.isNotEmpty()) vm.submitSession(input.toInt()) },
                    )
                }
                state.mode == AnswerMode.CHOICE -> {
                    ChoiceGrid(
                        options = state.options,
                        correctAnswer = if (state.phase == SessionPhase.CORRECT_BRIEF) correctAnswer else null,
                        enabled = state.phase == SessionPhase.ASK,
                        onPick = { value -> vm.submitSession(value) },
                    )
                }
                else -> {
                    NumberPad(
                        input = if (state.phase == SessionPhase.CORRECT_BRIEF) correctAnswer.toString() else input,
                        enabled = state.phase == SessionPhase.ASK,
                        onDigit = { d -> if (input.length < 3) input += d.toString() },
                        onBackspace = { input = input.dropLast(1) },
                        onSubmit = { if (input.isNotEmpty()) vm.submitSession(input.toInt()) },
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
        }

        // Brief "Yes!" feedback after a correct answer
        AnimatedVisibility(
            visible = state.phase == SessionPhase.CORRECT_BRIEF && !state.finished,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 88.dp),
            enter = fadeIn() + scaleIn(initialScale = 0.6f),
            exit = fadeOut(),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Mint,
                shadowElevation = 6.dp,
            ) {
                Text(
                    text = bilingual(R.string.session_yes, R.string.session_yes_zh),
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 10.dp),
                    fontSize = 24.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
            }
        }

        if (state.finished) {
            SessionCelebration(vm, state.factId, state.misses, state.levelUps, state.target, progress)
        }
    }

    if (showExit) {
        AlertDialog(
            onDismissRequest = { showExit = false },
            containerColor = Color.White,
            title = {
                Text(
                    text = bilingual(R.string.session_exit_title, R.string.session_exit_title_zh),
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                )
            },
            text = { Text(bilingual(R.string.session_exit_body, R.string.session_exit_body_zh), color = InkSoft) },
            confirmButton = {
                TextButton(onClick = {
                    showExit = false
                    vm.exitSession()
                }) {
                    Text(
                        text = bilingual(R.string.session_exit_leave, R.string.session_exit_leave_zh),
                        fontWeight = FontWeight.ExtraBold,
                        color = Purple,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showExit = false }) {
                    Text(
                        text = bilingual(R.string.session_exit_stay, R.string.session_exit_stay_zh),
                        fontWeight = FontWeight.Bold,
                        color = InkSoft,
                    )
                }
            },
        )
    }

    if (showSkip) {
        SteppingStonesDialog(
            initialTable = fact.a,
            onDismiss = { showSkip = false },
        )
    }
}

@Composable
private fun SessionCelebration(
    vm: MainViewModel,
    lastFactId: Int,
    misses: Int,
    levelUps: Int,
    target: Int,
    progress: Map<Int, FactProgress>,
) {
    val fact = Catalog.fact(lastFactId)
    val creature = Catalog.creature(fact.creatureId)
    val level = creature.factIds.minOf { progress[it]?.level ?: 0 }
    val stage = Mastery.stage(level)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Cream, Color(0xFFF1ECFF))))
            .systemBarsPadding(),
    ) {
        Confetti(trigger = 1, modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.size(200.dp)) {
                CreatureArt(
                    creatureId = fact.creatureId,
                    stage = if (stage == Stage.EGG) Stage.BABY else stage,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = bilingual(R.string.session_finish_title, R.string.session_finish_title_zh),
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Purple,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = bilingual(R.string.session_finish_subtitle, R.string.session_finish_subtitle_zh, target - misses, target),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
                textAlign = TextAlign.Center,
            )
            Text(
                text = bilingual(R.string.session_finish_levelups, R.string.session_finish_levelups_zh, levelUps),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkSoft,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                text = bilingual(R.string.session_done, R.string.session_done_zh),
                onClick = { vm.finishSession() },
                modifier = Modifier.fillMaxWidth(),
                color = Purple,
            )
        }
    }
}
