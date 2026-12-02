package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.IntegrityEvent
import com.example.data.model.RoundRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface RoundDao {
    @Query("SELECT * FROM round_records ORDER BY timestampMs DESC, id DESC")
    fun observeAllRounds(): Flow<List<RoundRecord>>

    @Query("SELECT * FROM round_records ORDER BY timestampMs DESC, id DESC LIMIT :limit")
    fun observeRecentRounds(limit: Int): Flow<List<RoundRecord>>

    @Query("SELECT * FROM round_records WHERE roundId = :roundId LIMIT 1")
    suspend fun findByRoundId(roundId: String): RoundRecord?

    @Query("SELECT * FROM round_records ORDER BY timestampMs DESC, id DESC LIMIT 1")
    suspend fun getLatestRound(): RoundRecord?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRound(round: RoundRecord): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRounds(rounds: List<RoundRecord>): List<Long>

    @Query("DELETE FROM round_records")
    suspend fun clearAllRounds()

    @Query("SELECT * FROM integrity_events ORDER BY detectedAtMs DESC, id DESC LIMIT 200")
    fun observeIntegrityEvents(): Flow<List<IntegrityEvent>>

    @Insert
    suspend fun insertIntegrityEvent(event: IntegrityEvent)

    @Query("DELETE FROM integrity_events")
    suspend fun clearIntegrityEvents()
}
