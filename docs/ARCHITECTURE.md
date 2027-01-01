# Architecture and data model

## Goals

- A 7-year-old practices multiplication offline on a phone or tablet.
- Learning rules live in pure Kotlin and are fully unit-tested with an injectable clock
  and random seed.
- All progress is saved after every answer; the UI is a thin Compose/MVVM shell over
  Room and the pure engines.

## Layers

```
UI (Compose)  ──  MainViewModel (AndroidViewModel)  ──  ProgressRepository  ──  Room
                         │                                    │
                         ├── SessionEngine (pure)             └── SettingsStore (SharedPreferences)
                         ├── RaceEngine (pure)
                         └── LearningEngine (pure)
```

- **domain/** — no Android imports. `Catalog` (facts/creatures), `Mastery` (levels,
  stages, intervals), `LearningEngine` (rules, selection, hints, distractors, mixed
  ordering), `SessionEngine` and `RaceEngine` (immutable `SessionState` / `RaceState`
  snapshots, mutable engines).
- **data/** — Room entities (`FactProgressEntity`, `GhostRunEntity`,
  `RaceAttemptEntity`), DAOs, `AppDatabase`, `ProgressRepository` (Flow of progress map,
  save progress, ghost lookup/save, race attempts, reset), `SettingsStore`.
- **ui/** — one `MainViewModel` (screen enum navigation, owns the live engines, writes
  progress on every answer, delays brief correct feedback before advancing) and one
  composable per screen plus reusable art/animation components.
- **audio/** — small PCM synthesizer (`AudioTrack`, sine/triangle notes) for correct,
  wrong, level-up and win sounds; no assets or permissions.

## Catalog and creatures

- 100 ordered facts: id = (a−1)·10 + (b−1), a,b ∈ 1..10.
- 55 creatures: one per unordered pair (lo ≤ hi), ordered lo=1..10 then hi=lo..10.
  `3×7` and `7×3` map to the same creature; squares have one fact.
- New-fact introduction sequence: tables in order `[1, 2, 10, 5, 3, 4, 6, 7, 8, 9]`,
  within a table factors 1..10 (100 rows, each fact once).
- Creature stage = `Stage(min(level(fact a×b), level(fact b×a)))`. A single-fact square
  uses its one level. Undiscovered = no attempts on either fact. Hungry = any fact is due.
- Creature art is procedural: palette id % 10, ear type (id / 10) % 5, eye style
  (id / 5) % 3, pattern id % 3, tail for even ids; stage controls size and adds arms
  (teen), a tuft (teen) or crown/sparkles (adult). Eggs are a bezier shell with spots,
  zigzag band and sparkles.

## Mastery rules (`FactProgress`)

| Field | Meaning |
|---|---|
| `level` | 0..5 |
| `attempts`, `correct`, `totalResponseMs` | parent stats (first attempts only; retries excluded) |
| `lastSeenAt` | time of last first attempt |
| `nextDueAt` | review time for the current level |
| `lastLevelUpDay` | local epoch day of the last level-up (daily cap) |

- Correct first attempt: if `level < 5` and `lastLevelUpDay != today`, level += 1 and
  `lastLevelUpDay = today`; then `nextDueAt = now + intervalDays(level) * 24h`.
  Intervals by level: 1→1, 2→2, 3→4, 4→7, 5→14 days.
- Miss: level = max(0, level − 1); `nextDueAt = now` when level ≥ 1, else 0.
- Due: seen (attempts > 0) and (`level == 0` or `now ≥ nextDueAt`).

## Session content selection

1. `seen` facts are split into due (sorted by level, due time, attempts), weak (level
   1..2 not due, sorted by level, accuracy, age) and the rest (familiar, oldest first).
2. Up to 3 unseen facts are taken from the introduction sequence.
3. The remaining 12 slots are filled from `due + weak + familiar` (cycled if the pool is
   smaller than the slots). With no seen facts, the few new facts repeat to fill 15.
4. `mixOrder` builds a randomized order that never places the same fact twice in a row
   and never places two facts that are consecutive in the introduction sequence next to
   each other. It retries a randomized greedy construction (up to 400 attempts) and
   returns the order with the fewest violations if a perfect one is impossible.

## Neighbor hints (`NeighborHint`)

For a fact a×b, candidate neighbors are `(a, b−1)` (add a row of a), `(a, b+1)` (remove
a row of a), `(a−1, b)` (add a row of b), `(a+1, b)` (remove a row of b). Only facts
with attempts > 0 and level ≥ 1 count as known. The strongest known neighbor wins
(level, then attempts, then "add" over "remove"). The hint stores the neighbor equation,
the row/column counts (`baseRows` × `cols`), whether a row is added or removed, and both
answers. It is shown during the ASK phase for brand-new facts and during the CORRECTING
phase after any miss; if no known neighbor exists the UI falls back to the full dot array.

## Creature session state machine (`SessionEngine`)

Phases: `ASK` → (`CORRECT_BRIEF` → next `ASK`)* → `DONE`, or on a miss:
`ASK` → `CORRECTING` → `CORRECT_BRIEF` → next `ASK`.

- The plan holds 15 `(factId, retry=false)` items.
- `ASK`: non-retry answers increment `scored`. Correct applies a mastery update (and
  counts a level-up), plays brief feedback and either finishes (when `scored ≥ 15`) or
  advances. Wrong applies the miss, increments `misses`, and enters `CORRECTING` with a
  neighbor hint computed from current progress.
- `CORRECTING`: wrong input stays in correction. Correct input inserts
  `(factId, retry=true)` three questions ahead (or immediately if the queue is empty) and
  moves on. Retry items never change mastery and never increment `scored`.
- The session finishes only on a correct answer: if the 15th scored question is missed,
  the correction is followed by the retry question (and any further retries) until a
  correct answer arrives.
- Question mode is chosen per question from the current level: ≤ 1 → multiple choice
  (4 options), ≥ 2 → number pad. Options are built from plausible wrongs: ±a, ±b, ±1,
  a·(b±1), (a±1)·b, ±2, ±10, clamped to 1..100 and shuffled.

## Ghost Race (`RaceEngine`, `RaceRules`)

- Unlock: count of facts with level ≥ 3 ≥ 10.
- Track key = `"v1:" + all level-3+ fact ids joined by ","`; the 10 question ids are a
  deterministic shuffle of that pool seeded by the key hash. Any newly learned level-3
  fact changes the pool and therefore the track key → a new track with no ghost yet.
- `GhostRun` = best run per track key: total time, cumulative splits, wrong count, time.
- Race state: 10 questions, number pad only; wrong input increments `wrongCount` and
  keeps the same question; correct input appends a cumulative split; after the 10th
  split the race finishes with `beatGhost` (strictly faster), `newBest`, `ghostSaved`
  (no previous ghost), and `improvementMs` versus the previous attempt on the track.
- The UI interpolates the ghost position from its splits with the elapsed race time and
  the child's position from question index plus live progress. Races never touch
  `FactProgress`.

## Persistence

- Room DB `multiply_monsters.db`, version 1, three tables (see README).
- Every first attempt in Creature mode is written immediately (`repo.saveProgress`).
- A race finish writes `ghost_runs` only when it is a new best (or first run), and
  always appends a `race_attempts` row.
- Sound preference is in `SharedPreferences("multiply_monsters_settings")`.
- No network permission or networking dependency exists.

## UI notes

- `MainViewModel` exposes `StateFlow<Map<Int, FactProgress>>` from Room, `Screen` state,
  and immutable `SessionState` / `RaceState` snapshots.
- Correct answers show a brief "Yes!" pill and auto-advance after ~650 ms (session) or
  ~450 ms (race).
- Portrait only, `enableEdgeToEdge()` with `systemBarsPadding()` on every screen.
- All strings are in `res/values/strings.xml` (English) and `res/values/strings_zh.xml`
  (Traditional Chinese, `_zh` suffix). `bilingual(enRes, zhRes, args)` in `ui/Bilingual.kt`
  renders both together as two lines; math/number/glyph strings stay single. Creature
  names come from `creature_names` and `creature_names_zh` and are shown together.
- To avoid CJK/English line overlap, multi-line headings set an explicit `lineHeight`
  (≥ 1.15 × fontSize).
