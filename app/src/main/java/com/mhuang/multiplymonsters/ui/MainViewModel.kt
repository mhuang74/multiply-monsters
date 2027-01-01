package com.mhuang.multiplymonsters.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mhuang.multiplymonsters.MonsterApp
import com.mhuang.multiplymonsters.audio.SoundKind
import com.mhuang.multiplymonsters.domain.Catalog
import com.mhuang.multiplymonsters.domain.FactProgress
import com.mhuang.multiplymonsters.domain.GhostRun
import com.mhuang.multiplymonsters.domain.RaceEngine
import com.mhuang.multiplymonsters.domain.RacePhase
import com.mhuang.multiplymonsters.domain.RaceRules
import com.mhuang.multiplymonsters.domain.RaceState
import com.mhuang.multiplymonsters.domain.RaceTrack
import com.mhuang.multiplymonsters.domain.SessionEngine
import com.mhuang.multiplymonsters.domain.SessionPhase
import com.mhuang.multiplymonsters.domain.SessionState
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class Screen { HOME, SESSION, COLLECTION, RACE, PARENT }

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val monsterApp = app as MonsterApp
    private val repo = monsterApp.repository
    private val settings = monsterApp.settings
    private val sound = monsterApp.sound

    /** Mastery map, kept in sync with Room. */
    val progress: StateFlow<Map<Int, FactProgress>> = repo.progress
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val raceCount: StateFlow<Int> = repo.raceCount
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    var screen by mutableStateOf(Screen.HOME)
        private set

    var sessionState by mutableStateOf<SessionState?>(null)
        private set

    var raceState by mutableStateOf<RaceState?>(null)
        private set

    var raceLoading by mutableStateOf(false)
        private set

    var soundOn by mutableStateOf(settings.soundOn)
        private set

    private var sessionEngine: SessionEngine? = null
    private var raceEngine: RaceEngine? = null
    private var sessionAdvanceJob: Job? = null
    private var raceAdvanceJob: Job? = null
    private var raceToken = 0

    fun now(): Long = System.currentTimeMillis()

    // ---------- Navigation ----------

    fun goHome() {
        screen = Screen.HOME
    }

    fun openCollection() {
        screen = Screen.COLLECTION
    }

    fun openParent() {
        screen = Screen.PARENT
    }

    fun openRace() {
        raceAdvanceJob?.cancel()
        screen = Screen.RACE
        if (!RaceRules.isUnlocked(progress.value)) {
            raceState = null
            return
        }
        val track = RaceRules.trackFor(progress.value)
        if (track == null) {
            raceState = null
            return
        }
        launchRace(track)
    }

    // ---------- Creature session ----------

    fun startSession() {
        sessionAdvanceJob?.cancel()
        val engine = SessionEngine(
            initialProgress = progress.value,
            clock = { System.currentTimeMillis() },
            zone = ZoneId.systemDefault(),
            random = Random(System.nanoTime()),
        )
        sessionEngine = engine
        sessionState = engine.start()
        screen = Screen.SESSION
    }

    fun submitSession(value: Int) {
        val engine = sessionEngine ?: return
        val before = sessionState ?: return
        if (before.phase != SessionPhase.ASK && before.phase != SessionPhase.CORRECTING) return
        val factId = before.factId
        val progressBefore = engine.progressSnapshot()[factId]
        val next = engine.answer(value)
        sessionState = next
        val progressAfter = engine.progressSnapshot()[factId]
        if (progressAfter != null && progressAfter != progressBefore) {
            viewModelScope.launch(Dispatchers.IO) { repo.saveProgress(progressAfter) }
        }

        when (next.phase) {
            SessionPhase.CORRECT_BRIEF -> {
                if (next.levelUps > before.levelUps) {
                    sound.play(SoundKind.LEVEL_UP)
                } else {
                    sound.play(SoundKind.CORRECT)
                }
                scheduleSessionAdvance(engine)
            }
            SessionPhase.CORRECTING -> sound.play(SoundKind.WRONG)
            SessionPhase.DONE -> sound.play(SoundKind.WIN)
            SessionPhase.ASK -> Unit
        }
    }

    private fun scheduleSessionAdvance(engine: SessionEngine) {
        sessionAdvanceJob?.cancel()
        sessionAdvanceJob = viewModelScope.launch {
            delay(650)
            if (sessionEngine !== engine) return@launch
            val next = engine.advance()
            sessionState = next
            if (next.phase == SessionPhase.DONE) {
                sound.play(SoundKind.WIN)
            }
        }
    }

    fun exitSession() {
        sessionAdvanceJob?.cancel()
        sessionEngine = null
        sessionState = null
        screen = Screen.HOME
    }

    /** Continue the celebration when the final answer was correct. */
    fun finishSession() {
        exitSession()
    }

    // ---------- Ghost race ----------

    private fun launchRace(track: RaceTrack) {
        raceAdvanceJob?.cancel()
        raceLoading = true
        raceState = null
        raceEngine = null
        val token = ++raceToken
        viewModelScope.launch {
            val ghost = repo.ghostFor(track.key)
            val lastAttempt = repo.lastAttemptMs(track.key)
            if (token != raceToken) return@launch
            val engine = RaceEngine(
                track = track,
                ghost = ghost,
                previousAttemptMs = lastAttempt,
                clock = { System.currentTimeMillis() },
            )
            raceEngine = engine
            raceState = engine.start()
            raceLoading = false
        }
    }

    fun raceAgain() {
        val track = raceState?.track ?: RaceRules.trackFor(progress.value) ?: return
        launchRace(track)
    }

    /** Child runner position 0..1 for the race track animation. */
    fun raceChildFraction(now: Long): Float = raceEngine?.childFraction(now) ?: 0f

    /** Ghost runner position 0..1, interpolated from the best run's splits. */
    fun raceGhostFraction(now: Long): Float {
        val s = raceState ?: return 0f
        val elapsed = (now - s.startedAt).coerceAtLeast(0)
        return raceEngine?.ghostFraction(elapsed) ?: 0f
    }

    fun submitRace(value: Int) {
        val engine = raceEngine ?: return
        val before = raceState ?: return
        if (before.phase != RacePhase.ASK) return
        val next = engine.answer(value)
        raceState = next
        when {
            next.phase == RacePhase.CORRECT_BRIEF -> {
                sound.play(SoundKind.CORRECT)
                raceAdvanceJob?.cancel()
                raceAdvanceJob = viewModelScope.launch {
                    delay(450)
                    if (raceEngine !== engine) return@launch
                    raceState = engine.advance()
                }
            }
            next.phase == RacePhase.DONE -> {
                sound.play(if (next.beatGhost == true || next.ghostSaved) SoundKind.WIN else SoundKind.LEVEL_UP)
                persistRaceResult(next)
            }
            next.wrongTick > before.wrongTick -> sound.play(SoundKind.WRONG)
        }
    }

    private fun persistRaceResult(state: RaceState) {
        val run = GhostRun(
            trackKey = state.track.key,
            totalMs = state.totalMs,
            splitsMs = state.splits,
            wrongCount = state.wrongCount,
            achievedAt = state.finishedAt,
        )
        viewModelScope.launch(Dispatchers.IO) {
            if (state.newBest) {
                repo.saveGhost(run)
            }
            repo.recordRaceAttempt(
                trackKey = state.track.key,
                totalMs = state.totalMs,
                wrongCount = state.wrongCount,
                finishedAt = state.finishedAt,
            )
        }
    }

    fun leaveRace() {
        raceAdvanceJob?.cancel()
        raceEngine = null
        raceState = null
        raceLoading = false
        raceToken++
        screen = Screen.HOME
    }

    // ---------- Parent view ----------

    fun toggleSound() {
        val newValue = !soundOn
        soundOn = newValue
        settings.soundOn = newValue
        sound.enabled = newValue
        if (newValue) sound.play(SoundKind.TAP)
    }

    fun resetAllProgress() {
        viewModelScope.launch(Dispatchers.IO) { repo.resetAll() }
    }
}
