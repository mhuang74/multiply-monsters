# Multiply Monsters

An offline Android app that helps a 7-year-old learn the 1×1 to 10×10 times tables
through a creature-collecting game with "ghost races".

- **Kotlin, Jetpack Compose, Room, MVVM, single module**
- **Fully offline:** no accounts, ads, analytics, purchases, or `INTERNET` permission
- **Portrait**, phones and tablets (built and verified on the Huawei MatePad T 10, API 29)
- **Bilingual at the same time:** every label, button, sentence and creature name shows
  **English + Traditional Chinese together** (two lines), not a locale switch. English
  strings live in `res/values/strings.xml`; the Chinese mirror lives in
  `res/values/strings_zh.xml` with `_zh` keys and is combined by `ui/Bilingual.kt`.
  Math such as `7 × 8 =` and pure numbers stay single, so they are not printed twice.

## Install

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

```sh
# 1. Build and run the unit tests
cd ~/Projects/huawei-tablet/multiply-monsters
./gradlew testDebugUnitTest assembleDebug

# 2. Install on the connected tablet (adb lives at /opt/platform-tools/adb here)
/opt/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk

# 3. Launch
/opt/platform-tools/adb shell am start -W -n com.mhuang.multiplymonsters/.MainActivity
```

Requirements: JDK 17 and the Android SDK at `/home/mhuang/bin/android-sdk`
(`local.properties`). The Gradle wrapper (8.10.2) is included; no system `gradle` is needed.

## How the game works

### Content

- 100 ordered facts (1×1 … 10×10) belonging to 55 creatures. 3×7 and 7×3 are two
  separate facts that share one creature; 1×1, 2×2 … 10×10 are single-fact creatures.
- New tables are introduced in the order **1, 2, 10, 5, 3, 4, 6, 7, 8, 9**.
- All 55 creatures are drawn procedurally from shapes and colors (no image assets and
  no copyrighted characters): eggs at level 0, then baby, teen and adult forms with
  ears, horns, antennae, tails, tufts and a crown.

### Creature mode (learning)

- About 5 minutes / **15 scored questions** per session.
- Mastery level 0–5 per fact: **egg** (0), **baby** (1–2), **teen** (3–4), **adult** (5).
  A creature's stage uses the **lower** of its two fact levels, so both orders must be
  learned for it to grow up.
- A correct answer raises the level by 1, **at most once per fact per day**.
  A miss lowers it by 1 (never below 0).
- Review intervals after reaching levels 1–5: **1, 2, 4, 7, 14 days**. Due facts make
  their creature look **hungry** (and the home screen shows how many are hungry).
- Session selection: up to **3 new facts** (in table order) + previously seen facts,
  prioritizing due facts, then weak facts, then the rest, so roughly 70%+ of the session
  is review. When there are fewer facts than slots, facts repeat (first session = 3 new
  facts × 5) so every session still has 15 questions.
- **Mixed order:** the plan is shuffled so consecutive questions never follow the
  introduction sequence and never repeat the same fact, until the pool makes that
  impossible.
- Levels 0–1 use **multiple choice** with 4 plausible options (correct answer plus
  off-by-one-factor / off-by-one-table distractors). Level 2+ uses a **large number pad**
  (no timer, no lives, no penalties).
- **Neighbor hints:** whenever a new fact is introduced, or right after a miss, the app
  links the fact to a known neighbor (mastery level ≥ 1), shows the neighbor's array and
  animates **adding or removing one row**. Example: for 7×4 with known 7×3 = 21, it shows
  3 rows of 7 = 21 and adds one row of 7 to make 28. If no neighbor is known yet, it falls
  back to the plain dot array. A ↻ button replays the animation.
- **Stepping stones (optional):** the "Skip count by N" button opens a skip-counting
  animation for the current table: ten stones pop up one at a time (N, 2N … 10N) while a
  little creature hops along them. A 1–10 selector lets the child explore any table.
- On a miss: the child sees the array/hint, enters the correct answer (number pad), and
  that fact is asked again a few questions later. Retry answers do not change mastery.
- Every session ends on a correct answer with confetti and a small celebration. Progress
  is saved to Room after every answer.

### Collection

- Grid of all 55 creatures: undiscovered ones are dimmed mystery eggs ("???"), discovered
  ones show name, stage and a **Hungry** badge when due. Tapping a creature shows its
  facts and levels (e.g. `3 × 7 — Lv 2`).

### Ghost Race (fluency)

- Unlocks when **10 facts reach level 3+**.
- 10 questions on known facts (facts at level 3+), **number pad only**.
- Wrong answers must be corrected before moving on; the race clock keeps running.
- The child races a replay of their **best run** on the same question set. The ghost's
  cumulative splits drive a little ghost runner along the track.
- Tracks are fingerprinted from **all** level-3+ facts, so each newly learned fact at
  level 3 creates a fresh track with a new ghost to set.
- First run records the ghost ("Ghost saved!"). Later runs praise improvement and
  beating the ghost; losing only ever says "So close!" / "Great racing!".
- Races never change mastery levels or the daily level-up cap.

### Parent view

- Behind an adult gate (`13 × 3 = ?` with 4 choices).
- Shows accuracy, average response time, facts seen, facts at level 3+, mastered (level
  5), ghost race count, and the 8 weakest facts (accuracy, level, average time).
- Cheerful-sounds toggle and a confirm-guarded "Reset all progress".

## Architecture

```
app/src/main/java/com/mhuang/multiplymonsters/
├── domain/            pure Kotlin, no Android imports (unit-tested)
│   ├── Catalog.kt        100 facts, 55 creatures, table order, introduction sequence
│   ├── Models.kt         FactProgress, CreatureStatus, NeighborHint, Stage, Mastery
│   ├── LearningEngine.kt mastery rules, scheduling, session selection, mixed order,
│   │                     neighbor hints, multiple choice, creature states
│   ├── SessionEngine.kt  Creature-mode state machine (15 questions, correction, retries)
│   └── RaceEngine.kt     Ghost Race rules, track fingerprinting, splits, ghost replay
├── data/              Room database + repository + SharedPreferences settings
│   ├── Entities.kt / Daos.kt / AppDatabase.kt
│   ├── ProgressRepository.kt
│   └── SettingsStore.kt
├── audio/SoundEffects.kt   tiny PCM synthesizer (AudioTrack) – no audio assets
├── ui/                Compose screens + MVVM ViewModel
│   ├── MainViewModel.kt   session/race lifecycle, persistence, navigation
│   ├── HomeScreen.kt, SessionScreen.kt, CollectionScreen.kt,
│   │   RaceScreen.kt, ParentScreen.kt, AppRoot.kt
│   ├── components/   CreatureArt, CreatureBubble, Confetti, DotArray, NumberPad,
│   │                 ChoiceGrid, SteppingArray/NeighborHintPanel, SteppingStones
│   └── theme/Theme.kt
├── MainActivity.kt
└── MonsterApp.kt      Application: database, repository, settings, sounds
```

See `docs/ARCHITECTURE.md` for the data model, state machines, and selection algorithms.

### Data model (Room, `multiply_monsters.db`, version 1)

| Table | Key | Fields |
|---|---|---|
| `fact_progress` | `factId` (0–99) | `level` (0–5), `attempts`, `correct`, `totalResponseMs`, `lastSeenAt`, `nextDueAt`, `lastLevelUpDay` (epoch day) |
| `ghost_runs` | `trackKey` | `totalMs`, `splits` (cumulative ms CSV), `wrongCount`, `achievedAt` — the best run per track |
| `race_attempts` | `id` auto | `trackKey`, `totalMs`, `wrongCount`, `finishedAt` — race history/praise |

Creatures are derived from `Catalog` + `fact_progress`; settings (sound on/off) use a
private `SharedPreferences` file. Reset clears all three tables.

### Pure engine + deterministic tests

`LearningEngine`, `SessionEngine` and `RaceEngine` take an injectable **clock**
(`() -> Long`), **time zone** and **Random seed**, so all rules are tested on the JVM
without Android. `./gradlew testDebugUnitTest` runs 36 tests covering:

- catalog shape (100 facts / 55 creatures / both orders share a creature / table order)
- mastery: +1 per day cap, miss −1 floor 0, stage thresholds, review intervals
- session selection: ≤3 new facts in table order, due/weak priority, repeats, no
  sequential/repeated adjacent questions
- multiple choice plausibility and uniqueness
- neighbor hints: add-row and remove-row, neighbor preference, no-neighbor fallback,
  consistency for every fact
- Creature session: MC vs number pad, miss → dot array → retry later, retry does not
  change mastery, always ends on a correct answer, daily cap within repeated facts
- Ghost Race: unlock at 10 level-3 facts, deterministic tracks and new tracks on new
  facts, wrong answers must be corrected, first run saves ghost, beat/slower runs,
  split interpolation

## Notes for future work

- **Adding another language:** every visible string is called through
  `bilingual(enRes, zhRes, ...)` (in `ui/Bilingual.kt`) or is math/symbol-only. To add a
  third language, add another `_xx` string set and extend that helper. Creature names
  are the `creature_names` / `creature_names_zh` string-arrays. No user-facing text is
  hardcoded in composables (only glyphs such as `←`, `✕`, `↻`, `✓`).
- No network code or permission exists anywhere in the manifest or dependencies.
- The tablet used for verification has the system animator scale set to 0; the app's
  Compose animations respect that system setting and play normally when animations are
  enabled.
