package com.mhuang.multiplymonsters.data

import com.mhuang.multiplymonsters.domain.FactProgress
import com.mhuang.multiplymonsters.domain.GhostRun
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProgressRepository(private val db: AppDatabase) {
    private val factDao = db.factProgressDao()
    private val ghostDao = db.ghostRunDao()
    private val attemptDao = db.raceAttemptDao()

    val progress: Flow<Map<Int, FactProgress>> =
        factDao.observeAll().map { list -> list.associate { it.factId to it.toDomain() } }

    val ghostCount: Flow<Int> = ghostDao.observeCount()
    val raceCount: Flow<Int> = attemptDao.observeCount()

    suspend fun getProgressSnapshot(): Map<Int, FactProgress> =
        factDao.getAll().associate { it.factId to it.toDomain() }

    suspend fun saveProgress(progress: FactProgress) {
        factDao.upsert(progress.toEntity())
    }

    suspend fun ghostFor(trackKey: String): GhostRun? =
        ghostDao.get(trackKey)?.toDomain()

    suspend fun saveGhost(run: GhostRun) {
        ghostDao.upsert(run.toEntity())
    }

    suspend fun lastAttemptMs(trackKey: String): Long? =
        attemptDao.lastForTrack(trackKey)?.totalMs

    suspend fun recordRaceAttempt(trackKey: String, totalMs: Long, wrongCount: Int, finishedAt: Long) {
        attemptDao.insert(
            RaceAttemptEntity(
                trackKey = trackKey,
                totalMs = totalMs,
                wrongCount = wrongCount,
                finishedAt = finishedAt,
            )
        )
    }

    suspend fun resetAll() {
        factDao.clear()
        ghostDao.clear()
        attemptDao.clear()
    }
}
