package com.mhuang.multiplymonsters.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mhuang.multiplymonsters.R
import com.mhuang.multiplymonsters.domain.Catalog
import com.mhuang.multiplymonsters.domain.FactProgress
import com.mhuang.multiplymonsters.domain.GhostRun
import com.mhuang.multiplymonsters.domain.RacePhase
import com.mhuang.multiplymonsters.domain.RaceRules
import com.mhuang.multiplymonsters.domain.RaceState
import com.mhuang.multiplymonsters.domain.Stage
import com.mhuang.multiplymonsters.ui.components.Confetti
import com.mhuang.multiplymonsters.ui.components.CreatureArt
import com.mhuang.multiplymonsters.ui.components.FullWidthButton
import com.mhuang.multiplymonsters.ui.components.GhostArt
import com.mhuang.multiplymonsters.ui.components.NumberPad
import com.mhuang.multiplymonsters.ui.components.RoundIconButton
import com.mhuang.multiplymonsters.ui.theme.Cream
import com.mhuang.multiplymonsters.ui.theme.Ink
import com.mhuang.multiplymonsters.ui.theme.InkSoft
import com.mhuang.multiplymonsters.ui.theme.Mint
import com.mhuang.multiplymonsters.ui.theme.Orange
import com.mhuang.multiplymonsters.ui.theme.OrangeSoft
import com.mhuang.multiplymonsters.ui.theme.Purple
import com.mhuang.multiplymonsters.ui.theme.Teal
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun RaceScreen(vm: MainViewModel, progress: Map<Int, FactProgress>) {
    val state = vm.raceState
    val unlocked = RaceRules.isUnlocked(progress)

    BackHandler { vm.leaveRace() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Cream, Color(0xFFEAF6FF)))),
    ) {
        when {
            !unlocked -> LockedRace(vm, RaceRules.level3Count(progress))
            state == null -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(color = Purple)
                }
            }
            state.phase == RacePhase.DONE -> RaceResult(vm, state)
            else -> RacePlay(vm, state)
        }
    }
}

@Composable
private fun LockedRace(vm: MainViewModel, level3Count: Int) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(22.dp),
    ) {
        RoundIconButton(label = "←", onClick = { vm.leaveRace() })
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .background(Color.White.copy(alpha = 0.7f), CircleShape)
                    .padding(20.dp),
            ) {
                GhostArt(modifier = Modifier.fillMaxSize(), alpha = 0.6f)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = bilingual(R.string.race_locked_title, R.string.race_locked_title_zh),
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = bilingual(R.string.race_locked_body, R.string.race_locked_body_zh, level3Count),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkSoft,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            FullWidthButton(
                text = bilingual(R.string.race_done, R.string.race_done_zh),
                onClick = { vm.leaveRace() },
                color = Purple,
            )
        }
    }
}

@Composable
private fun RacePlay(vm: MainViewModel, state: RaceState) {
    val fact = Catalog.fact(state.track.questionIds[state.index.coerceIn(0, state.total - 1)])
    var input by remember { mutableStateOf("") }
    var showWrong by remember { mutableStateOf(false) }
    var tickNow by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(state.index, state.tick, state.wrongTick) {
        input = ""
    }
    LaunchedEffect(state.wrongTick) {
        if (state.wrongTick > 0) {
            showWrong = true
            delay(750)
            showWrong = false
        }
    }
    LaunchedEffect(state.index, state.phase) {
        if (state.phase == RacePhase.DONE) return@LaunchedEffect
        while (true) {
            tickNow = System.currentTimeMillis()
            delay(50)
        }
    }

    val childFraction = if (state.phase == RacePhase.DONE) 1f else vm.raceChildFraction(tickNow)
    val ghostFraction = if (state.phase == RacePhase.DONE) 1f else vm.raceGhostFraction(tickNow)

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundIconButton(label = "✕", onClick = { vm.leaveRace() })
            Text(
                text = bilingual(R.string.race_title, R.string.race_title_zh),
                modifier = Modifier.weight(1f),
                fontSize = 22.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
            )
            Text(
                text = stringResource(
                    R.string.race_progress,
                    (state.index + 1).coerceAtMost(state.total),
                    state.total,
                ),
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Purple,
            )
        }

        RaceTrackView(
            state = state,
            childFraction = childFraction,
            ghostFraction = ghostFraction,
            modifier = Modifier.fillMaxWidth(),
        )

        Text(
            text = stringResource(R.string.race_question, fact.a, fact.b),
            modifier = Modifier.fillMaxWidth(),
            fontSize = 42.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.weight(1f))

        NumberPad(
            input = if (state.phase == RacePhase.CORRECT_BRIEF) fact.answer.toString() else input,
            enabled = state.phase == RacePhase.ASK,
            onDigit = { d -> if (input.length < 3) input += d.toString() },
            onBackspace = { input = input.dropLast(1) },
            onSubmit = { if (input.isNotEmpty()) vm.submitRace(input.toInt()) },
        )
        Spacer(Modifier.height(2.dp))
    }

    AnimatedVisibility(
        visible = state.phase == RacePhase.CORRECT_BRIEF && !showWrong,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 88.dp),
        enter = fadeIn() + scaleIn(initialScale = 0.6f),
        exit = fadeOut(),
    ) {
        Surface(shape = RoundedCornerShape(50), color = Mint, shadowElevation = 6.dp) {
            Text(
                text = bilingual(R.string.race_yes, R.string.race_yes_zh),
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 10.dp),
                fontSize = 24.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
            )
        }
    }
    AnimatedVisibility(
        visible = showWrong,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 88.dp),
        enter = fadeIn() + scaleIn(initialScale = 0.6f),
        exit = fadeOut(),
    ) {
        Surface(shape = RoundedCornerShape(50), color = OrangeSoft, shadowElevation = 6.dp) {
            Text(
                text = bilingual(R.string.race_try_again, R.string.race_try_again_zh),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                fontSize = 20.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF8A5300),
            )
        }
    }

    // Reference the live clock so the header rebuilds each tick.
    }
}

@Composable
private fun secondsLabel(ms: Long): String {
    val text = String.format(Locale.US, "%.1f", ms.coerceAtLeast(0) / 1000.0)
    return stringResource(R.string.race_seconds, text)
}

@Composable
private fun RaceTrackView(
    state: RaceState,
    childFraction: Float,
    ghostFraction: Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val creatureId = Catalog.fact(state.track.questionIds[state.index.coerceIn(0, state.total - 1)]).creatureId
    val liveMs = (System.currentTimeMillis() - state.startedAt).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .height(184.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color.White),
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        val padStart = with(density) { 34.dp.toPx() }
        val padEnd = with(density) { 34.dp.toPx() }
        val laneY = with(density) { 128.dp.toPx() }

        Canvas(Modifier.fillMaxSize()) {
            val startX = padStart
            val endX = widthPx - padEnd
            drawLine(
                color = Color(0xFFE6E0FA),
                start = Offset(startX, laneY),
                end = Offset(endX, laneY),
                strokeWidth = with(density) { 16.dp.toPx() },
                cap = StrokeCap.Round,
            )
            val doneCount = state.splits.size
            for (i in 0..10) {
                val x = startX + (endX - startX) * (i / 10f)
                val filled = i <= doneCount
                drawCircle(
                    color = if (filled) Purple else Color(0xFFD9D2F7),
                    radius = with(density) { 4.dp.toPx() },
                    center = Offset(x, laneY),
                )
            }
            // Finish flag
            val flagX = endX + with(density) { 2.dp.toPx() }
            drawLine(
                color = Ink,
                start = Offset(flagX, laneY - with(density) { 26.dp.toPx() }),
                end = Offset(flagX, laneY),
                strokeWidth = with(density) { 3.dp.toPx() },
                cap = StrokeCap.Round,
            )
            val flag = androidx.compose.ui.graphics.Path().apply {
                moveTo(flagX, laneY - with(density) { 26.dp.toPx() })
                lineTo(flagX + with(density) { 22.dp.toPx() }, laneY - with(density) { 20.dp.toPx() })
                lineTo(flagX, laneY - with(density) { 13.dp.toPx() })
                close()
            }
            drawPath(flag, Orange)
        }

        // Header labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val ghost = state.ghost
            if (ghost != null) {
                Text(
                    text = bilingual(R.string.race_ghost_time, R.string.race_ghost_time_zh, secondsLabel(ghost.totalMs)),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkSoft,
                )
            } else {
                Text(
                    text = bilingual(R.string.race_set_ghost, R.string.race_set_ghost_zh),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Purple,
                )
            }
            Text(
                text = bilingual(R.string.race_you_time, R.string.race_you_time_zh, secondsLabel(liveMs)),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Teal,
            )
        }

        // Ghost runner
        val ghost = state.ghost
        if (ghost != null) {
            val gx = padStart + (widthPx - padStart - padEnd) * ghostFraction.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (gx - with(density) { 25.dp.toPx() }).roundToInt(),
                            (laneY - with(density) { 86.dp.toPx() }).roundToInt(),
                        )
                    }
                    .size(50.dp),
            ) {
                GhostArt(modifier = Modifier.fillMaxSize(), alpha = 0.72f)
            }
        }

        // Child runner
        val cx = padStart + (widthPx - padStart - padEnd) * childFraction.coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (cx - with(density) { 29.dp.toPx() }).roundToInt(),
                        (laneY - with(density) { 84.dp.toPx() }).roundToInt(),
                    )
                }
                .size(58.dp),
        ) {
            CreatureArt(
                creatureId = creatureId,
                stage = Stage.TEEN,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun RaceResult(vm: MainViewModel, state: RaceState) {
    val ghost: GhostRun? = state.ghost
    val seconds = secondsLabel(state.totalMs)
    val ghostSeconds = ghost?.let { secondsLabel(it.totalMs) } ?: seconds
    val showConfetti = state.ghostSaved || state.beatGhost == true || state.newBest
    val creatureId = Catalog.fact(state.track.questionIds.last()).creatureId

    val behindMs = ghost?.let { state.totalMs - it.totalMs } ?: 0L
    val title: String
    val body: String
    when {
        state.ghostSaved || ghost == null -> {
            title = bilingual(R.string.race_ghost_saved_title, R.string.race_ghost_saved_title_zh)
            body = bilingual(R.string.race_ghost_saved_body, R.string.race_ghost_saved_body_zh, seconds)
        }
        state.beatGhost == true -> {
            title = bilingual(R.string.race_beat_ghost_title, R.string.race_beat_ghost_title_zh)
            body = bilingual(
                R.string.race_beat_ghost_body,
                R.string.race_beat_ghost_body_zh,
                seconds,
                ghostSeconds,
                secondsLabel(ghost.totalMs - state.totalMs),
            )
        }
        behindMs > 3000 -> {
            title = bilingual(R.string.race_done_title, R.string.race_done_title_zh)
            body = bilingual(R.string.race_slower_body, R.string.race_slower_body_zh, seconds, ghostSeconds)
        }
        else -> {
            title = bilingual(R.string.race_close_title, R.string.race_close_title_zh)
            body = bilingual(
                R.string.race_close_body,
                R.string.race_close_body_zh,
                seconds,
                ghostSeconds,
                secondsLabel(behindMs.coerceAtLeast(0)),
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Cream, Color(0xFFEAF6FF))))
            .systemBarsPadding(),
    ) {
        if (showConfetti) {
            Confetti(trigger = 1, modifier = Modifier.fillMaxSize())
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.size(170.dp)) {
                CreatureArt(
                    creatureId = creatureId,
                    stage = Stage.ADULT,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 30.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Purple,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = body,
                fontSize = 18.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
                textAlign = TextAlign.Center,
            )
            if (state.newBest && !state.ghostSaved) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = bilingual(R.string.race_new_best, R.string.race_new_best_zh),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Teal,
                )
            }
            val improved = state.improvementMs
            if (improved != null && improved > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = bilingual(R.string.race_improved, R.string.race_improved_zh, secondsLabel(improved)),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Teal,
                )
            }
            Spacer(Modifier.height(22.dp))
            FullWidthButton(
                text = bilingual(R.string.race_again, R.string.race_again_zh),
                onClick = { vm.raceAgain() },
                color = Purple,
            )
            Spacer(Modifier.height(10.dp))
            FullWidthButton(
                text = bilingual(R.string.race_done, R.string.race_done_zh),
                onClick = { vm.leaveRace() },
                color = Color.White,
                contentColor = Ink,
            )
        }
    }
}
