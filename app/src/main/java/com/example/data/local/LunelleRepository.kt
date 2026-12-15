package com.example.data.local

import com.example.domain.FlowLevel
import com.example.domain.LunelleDate
import com.example.domain.ThemeMode
import com.example.domain.TrackingGoal
import kotlinx.coroutines.flow.Flow

class LunelleRepository(
  private val dao: LunelleDao,
  private val preferences: LunellePreferences,
) {
  val allDailyLogs: Flow<List<DailyLogEntity>> = dao.observeAllDailyLogs()
  val allPeriods: Flow<List<CyclePeriodEntity>> = dao.observeAllPeriods()
  val userSettings: Flow<UserSettings> = preferences.settingsFlow

  suspend fun completeOnboarding(
    typicalCycleLength: Int,
    typicalPeriodLength: Int,
    lastPeriodStart: LunelleDate?,
    trackingGoal: TrackingGoal,
  ) {
    preferences.completeOnboarding(typicalCycleLength, typicalPeriodLength, trackingGoal)
    if (lastPeriodStart != null) {
      val existing = dao.getAllPeriodsOnce()
      if (existing.isEmpty()) {
        val endEpoch =
          (lastPeriodStart.epochDay + typicalPeriodLength - 1)
            .coerceAtMost(LunelleDate.today().epochDay)
        dao.upsertPeriod(
          CyclePeriodEntity(
            startEpochDay = lastPeriodStart.epochDay,
            endEpochDay = endEpoch,
            isUserConfirmed = true,
          )
        )
        // Also seed light/medium flow log on start date so calendar & daily log agree
        dao.upsertDailyLog(
          DailyLogEntity(
            dateEpochDay = lastPeriodStart.epochDay,
            flow = FlowLevel.MEDIUM,
          )
        )
      }
    }
  }

  suspend fun saveDailyLog(log: DailyLogEntity, typicalPeriodLength: Int) {
    if (log.hasAnyContent()) {
      dao.upsertDailyLog(log.copy(updatedAtMillis = System.currentTimeMillis()))
    } else {
      dao.deleteDailyLog(log.dateEpochDay)
    }
    syncPeriodFromFlow(log.dateEpochDay, log.flow, typicalPeriodLength)
  }

  suspend fun deleteDailyLog(dateEpochDay: Long, typicalPeriodLength: Int) {
    dao.deleteDailyLog(dateEpochDay)
    syncPeriodFromFlow(dateEpochDay, FlowLevel.NONE, typicalPeriodLength)
  }

  /**
   * One-tap "Period started" / "End period" toggle for today.
   */
  suspend fun togglePeriodToday(today: LunelleDate, typicalPeriodLength: Int) {
    val periods = dao.getAllPeriodsOnce().sortedBy { it.startEpochDay }
    val activeOrRecent =
      periods.lastOrNull { period ->
        val effectiveEnd = period.endEpochDay ?: (period.startEpochDay + typicalPeriodLength - 1)
        today.epochDay in period.startEpochDay..effectiveEnd
      }

    if (activeOrRecent != null) {
      if (activeOrRecent.startEpochDay == today.epochDay) {
        // User tapped again on day 1 to undo accidental tap
        dao.deletePeriodById(activeOrRecent.id)
        val existingLog = dao.getDailyLog(today.epochDay)
        if (existingLog != null) {
          val updated = existingLog.copy(flow = FlowLevel.NONE)
          if (updated.hasAnyContent()) dao.upsertDailyLog(updated)
          else dao.deleteDailyLog(today.epochDay)
        }
      } else {
        // Mark period ended yesterday
        dao.upsertPeriod(activeOrRecent.copy(endEpochDay = today.epochDay - 1))
        val existingLog = dao.getDailyLog(today.epochDay)
        if (existingLog != null && existingLog.flow.isMenstrualFlow) {
          val updated = existingLog.copy(flow = FlowLevel.NONE)
          if (updated.hasAnyContent()) dao.upsertDailyLog(updated)
          else dao.deleteDailyLog(today.epochDay)
        }
      }
    } else {
      // Start new period today
      dao.upsertPeriod(
        CyclePeriodEntity(
          startEpochDay = today.epochDay,
          endEpochDay = null,
          isUserConfirmed = true,
        )
      )
      val existingLog = dao.getDailyLog(today.epochDay)
      val newLog =
        existingLog?.copy(flow = if (existingLog.flow.isMenstrualFlow) existingLog.flow else FlowLevel.MEDIUM)
          ?: DailyLogEntity(dateEpochDay = today.epochDay, flow = FlowLevel.MEDIUM)
      dao.upsertDailyLog(newLog)
    }
  }

  private suspend fun syncPeriodFromFlow(
    epochDay: Long,
    flow: FlowLevel,
    typicalPeriodLength: Int,
  ) {
    val periods = dao.getAllPeriodsOnce().sortedBy { it.startEpochDay }
    if (flow.isMenstrualFlow) {
      // Find a period within [-2, +2] days of its range
      val matching =
        periods.firstOrNull { period ->
          val end = period.endEpochDay ?: (period.startEpochDay + typicalPeriodLength - 1)
          epochDay in (period.startEpochDay - 2)..(end + 2)
        }
      if (matching != null) {
        val newStart = minOf(matching.startEpochDay, epochDay)
        val currentEnd = matching.endEpochDay ?: matching.startEpochDay
        val newEnd = maxOf(currentEnd, epochDay)
        if (newStart != matching.startEpochDay || newEnd != matching.endEpochDay) {
          dao.upsertPeriod(matching.copy(startEpochDay = newStart, endEpochDay = newEnd))
        }
      } else {
        dao.upsertPeriod(
          CyclePeriodEntity(
            startEpochDay = epochDay,
            endEpochDay = epochDay,
            isUserConfirmed = true,
          )
        )
      }
    } else {
      // If flow removed on start or end boundary of a period, shrink or remove if single day
      val containing = periods.firstOrNull { p ->
        val end = p.endEpochDay ?: p.startEpochDay
        epochDay in p.startEpochDay..end
      }
      if (containing != null) {
        val end = containing.endEpochDay ?: containing.startEpochDay
        if (containing.startEpochDay == epochDay && end == epochDay) {
          dao.deletePeriodById(containing.id)
        } else if (epochDay == end) {
          dao.upsertPeriod(containing.copy(endEpochDay = end - 1))
        } else if (epochDay == containing.startEpochDay) {
          dao.upsertPeriod(containing.copy(startEpochDay = containing.startEpochDay + 1))
        }
      }
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)

  suspend fun setCycleDefaults(cycleLength: Int, periodLength: Int, lutealLength: Int) =
    preferences.setCycleDefaults(cycleLength, periodLength, lutealLength)

  suspend fun setHideNotificationContent(hide: Boolean) =
    preferences.setHideNotificationContent(hide)

  suspend fun setBlockScreenshots(block: Boolean) = preferences.setBlockScreenshots(block)

  suspend fun setRemindersEnabled(enabled: Boolean) = preferences.setRemindersEnabled(enabled)

  suspend fun enablePinLock(pin: String) = preferences.enablePinLock(pin)

  suspend fun disablePinLock() = preferences.disablePinLock()

  suspend fun verifyPin(pin: String): Boolean = preferences.verifyPin(pin)

  suspend fun exportJson(settings: UserSettings): String {
    val periods = dao.getAllPeriodsOnce()
    val logs = dao.getAllDailyLogsOnce()
    return LunelleDataSerializer.exportToJson(periods, logs, settings)
  }

  suspend fun exportCsv(): String {
    val periods = dao.getAllPeriodsOnce()
    val logs = dao.getAllDailyLogsOnce()
    return LunelleDataSerializer.exportToCsv(logs, periods)
  }

  suspend fun importFromText(rawContent: String): Pair<Int, Int> {
    val parsed = LunelleDataSerializer.importFromContent(rawContent)
    parsed.periods.forEach { period ->
      val existing = dao.getAllPeriodsOnce()
      val duplicate = existing.any { it.startEpochDay == period.startEpochDay }
      if (!duplicate) {
        dao.upsertPeriod(period)
      }
    }
    parsed.logs.forEach { log ->
      dao.upsertDailyLog(log)
    }
    return parsed.periods.size to parsed.logs.size
  }

  suspend fun deleteAllUserData() {
    dao.clearAllDailyLogs()
    dao.clearAllPeriods()
    preferences.clearAll()
  }
}
