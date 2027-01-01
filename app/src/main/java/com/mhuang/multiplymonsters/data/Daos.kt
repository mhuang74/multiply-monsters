package com.mhuang.multiplymonsters.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FactProgressDao {
    @Query("SELECT * FROM fact_progress")
    fun observeAll(): Flow<List<FactProgressEntity>>

    @Query("SELECT * FROM fact_progress")
    suspend fun getAll(): List<FactProgressEntity>

    @Upsert
    suspend fun upsert(entity: FactProgressEntity)

    @Query("DELETE FROM fact_progress")
    suspend fun clear()
}

@Dao
interface GhostRunDao {
    @Query("SELECT * FROM ghost_runs WHERE trackKey = :key")
    suspend fun get(key: String): GhostRunEntity?

    @Upsert
    suspend fun upsert(entity: GhostRunEntity)

    @Query("SELECT COUNT(*) FROM ghost_runs")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM ghost_runs")
    suspend fun clear()
}

@Dao
interface RaceAttemptDao {
    @Insert
    suspend fun insert(entity: RaceAttemptEntity): Long

    @Query("SELECT * FROM race_attempts WHERE trackKey = :key ORDER BY finishedAt DESC, id DESC LIMIT 1")
    suspend fun lastForTrack(key: String): RaceAttemptEntity?

    @Query("SELECT COUNT(*) FROM race_attempts")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM race_attempts")
    suspend fun clear()
}
