package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LunelleDao {
  @Query("SELECT * FROM daily_logs ORDER BY dateEpochDay DESC")
  fun observeAllDailyLogs(): Flow<List<DailyLogEntity>>

  @Query("SELECT * FROM daily_logs ORDER BY dateEpochDay ASC")
  suspend fun getAllDailyLogsOnce(): List<DailyLogEntity>

  @Query("SELECT * FROM daily_logs WHERE dateEpochDay = :epochDay LIMIT 1")
  suspend fun getDailyLog(epochDay: Long): DailyLogEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDailyLog(log: DailyLogEntity)

  @Query("DELETE FROM daily_logs WHERE dateEpochDay = :epochDay")
  suspend fun deleteDailyLog(epochDay: Long)

  @Query("SELECT * FROM cycle_periods ORDER BY startEpochDay ASC")
  fun observeAllPeriods(): Flow<List<CyclePeriodEntity>>

  @Query("SELECT * FROM cycle_periods ORDER BY startEpochDay ASC")
  suspend fun getAllPeriodsOnce(): List<CyclePeriodEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPeriod(period: CyclePeriodEntity): Long

  @Query("DELETE FROM cycle_periods WHERE id = :id")
  suspend fun deletePeriodById(id: Long)

  @Query("DELETE FROM daily_logs")
  suspend fun clearAllDailyLogs()

  @Query("DELETE FROM cycle_periods")
  suspend fun clearAllPeriods()
}
