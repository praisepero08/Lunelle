package com.example.domain

import com.example.data.local.CyclePeriodEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.UserSettings
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class CompletedCycle(
  val startEpochDay: Long,
  val cycleLengthDays: Int,
  val periodLengthDays: Int,
)

data class CycleSnapshot(
  val hasAnyPeriodData: Boolean,
  val isOnPeriodToday: Boolean,
  val currentCycleDay: Int,
  val expectedCycleLength: Int,
  val expectedPeriodLength: Int,
  val currentPhase: CyclePhase,
  val nextPeriodDate: LunelleDate,
  val daysUntilNextPeriod: Int,
  val ovulationDate: LunelleDate,
  val daysUntilOvulation: Int,
  val fertileStartDate: LunelleDate,
  val fertileEndDate: LunelleDate,
  val isFertileWindowActive: Boolean,
  val ovulationRefinedByBioCues: Boolean,
)

enum class CalendarDayState {
  LOGGED_PERIOD,
  PREDICTED_PERIOD,
  OVULATION,
  FERTILE,
  LUTEAL,
  FOLLICULAR,
}

data class CalendarDayInfo(
  val date: LunelleDate,
  val state: CalendarDayState,
  val cycleDay: Int?,
  val hasDailyLog: Boolean,
  val log: DailyLogEntity?,
)

object CyclePredictionEngine {

  fun computeCompletedCycles(
    periods: List<CyclePeriodEntity>,
    typicalPeriodLength: Int,
  ): List<CompletedCycle> {
    val sorted = periods.sortedBy { it.startEpochDay }
    if (sorted.size < 2) return emptyList()
    val result = mutableListOf<CompletedCycle>()
    for (i in 0 until sorted.size - 1) {
      val current = sorted[i]
      val next = sorted[i + 1]
      val cycleLen = (next.startEpochDay - current.startEpochDay).toInt()
      if (cycleLen in 18..60) {
        val periodLen =
          if (current.endEpochDay != null && current.endEpochDay >= current.startEpochDay) {
            (current.endEpochDay - current.startEpochDay + 1).toInt().coerceIn(1, 14)
          } else {
            typicalPeriodLength
          }
        result.add(
          CompletedCycle(
            startEpochDay = current.startEpochDay,
            cycleLengthDays = cycleLen,
            periodLengthDays = periodLen,
          )
        )
      }
    }
    return result
  }

  fun computeAverageCycleLength(
    completedCycles: List<CompletedCycle>,
    typicalCycleLength: Int,
  ): Int {
    if (completedCycles.isEmpty()) return typicalCycleLength.coerceIn(21, 45)
    val recent = completedCycles.takeLast(6)
    // Weighted moving average giving slightly higher weight to recent cycles
    var weightedSum = 0.0
    var weightTotal = 0.0
    recent.forEachIndexed { index, cycle ->
      val weight = (index + 1).toDouble()
      weightedSum += cycle.cycleLengthDays * weight
      weightTotal += weight
    }
    return (weightedSum / weightTotal).roundToInt().coerceIn(21, 45)
  }

  fun computeAveragePeriodLength(
    periods: List<CyclePeriodEntity>,
    typicalPeriodLength: Int,
  ): Int {
    val measured =
      periods.mapNotNull { p ->
        val end = p.endEpochDay
        if (end != null && end >= p.startEpochDay) {
          (end - p.startEpochDay + 1).toInt().coerceIn(1, 12)
        } else {
          null
        }
      }
    if (measured.isEmpty()) return typicalPeriodLength.coerceIn(2, 10)
    return measured.takeLast(6).average().roundToInt().coerceIn(2, 10)
  }

  fun computeRegularity(completedCycles: List<CompletedCycle>): Pair<String, String> {
    if (completedCycles.size < 2) {
      return "Baseline" to "Log 2+ cycles to measure variability"
    }
    val lengths = completedCycles.takeLast(6).map { it.cycleLengthDays.toDouble() }
    val mean = lengths.average()
    val variance = lengths.map { (it - mean).pow(2) }.average()
    val stdDev = sqrt(variance)
    return when {
      stdDev <= 2.5 -> "Regular" to "Cycle variation is within ±2 days"
      stdDev <= 5.0 -> "Slightly variable" to "Cycle varies by 3–5 days"
      else -> "Variable" to "Cycle length varies by more than 5 days"
    }
  }

  fun computeCycleRangeLabel(
    completedCycles: List<CompletedCycle>,
    expectedCycleLength: Int,
  ): String {
    if (completedCycles.isEmpty()) return "${expectedCycleLength} d"
    val recent = completedCycles.takeLast(6).map { it.cycleLengthDays }
    val min = recent.min()
    val max = recent.max()
    return if (min == max) "$min d" else "$min–$max d"
  }

  fun buildSnapshot(
    today: LunelleDate,
    periods: List<CyclePeriodEntity>,
    logs: List<DailyLogEntity>,
    settings: UserSettings,
  ): CycleSnapshot {
    val sortedPeriods = periods.sortedBy { it.startEpochDay }
    val completed = computeCompletedCycles(sortedPeriods, settings.typicalPeriodLength)
    val avgCycle = computeAverageCycleLength(completed, settings.typicalCycleLength)
    val avgPeriod = computeAveragePeriodLength(sortedPeriods, settings.typicalPeriodLength)
    val lutealLen = settings.typicalLutealLength.coerceIn(10, 17)

    val latestPeriod = sortedPeriods.lastOrNull()
    if (latestPeriod == null) {
      val fallbackNextPeriod = today.plusDays(avgCycle.toLong())
      val fallbackOvulation = fallbackNextPeriod.minusDays(lutealLen.toLong())
      return CycleSnapshot(
        hasAnyPeriodData = false,
        isOnPeriodToday = false,
        currentCycleDay = 1,
        expectedCycleLength = avgCycle,
        expectedPeriodLength = avgPeriod,
        currentPhase = CyclePhase.FOLLICULAR,
        nextPeriodDate = fallbackNextPeriod,
        daysUntilNextPeriod = avgCycle,
        ovulationDate = fallbackOvulation,
        daysUntilOvulation = today.daysUntil(fallbackOvulation),
        fertileStartDate = fallbackOvulation.minusDays(5),
        fertileEndDate = fallbackOvulation.plusDays(1),
        isFertileWindowActive = false,
        ovulationRefinedByBioCues = false,
      )
    }

    val latestEnd =
      latestPeriod.endEpochDay ?: (latestPeriod.startEpochDay + avgPeriod - 1)
    val todayLog = logs.firstOrNull { it.dateEpochDay == today.epochDay }
    val isOnPeriodToday =
      (today.epochDay in latestPeriod.startEpochDay..latestEnd) ||
        (todayLog?.flow?.isMenstrualFlow == true)

    val rawDaysSinceStart = (today.epochDay - latestPeriod.startEpochDay).toInt() + 1
    // If today is far past expected cycle length, project wrapped cycle estimate while keeping raw awareness
    val effectiveCycleDay = rawDaysSinceStart.coerceAtLeast(1)

    // Standard predicted next period and ovulation
    var nextPeriod = LunelleDate(latestPeriod.startEpochDay).plusDays(avgCycle.toLong())
    while (nextPeriod.epochDay < today.epochDay - 3) {
      nextPeriod = nextPeriod.plusDays(avgCycle.toLong())
    }
    var ovulationDate = nextPeriod.minusDays(lutealLen.toLong())
    var refinedByBioCues = false

    // Refine ovulation estimate if user logged BBT thermal shift or peak egg-white mucus in current cycle
    val currentCycleLogs =
      logs
        .filter { it.dateEpochDay >= latestPeriod.startEpochDay && it.dateEpochDay <= today.epochDay }
        .sortedBy { it.dateEpochDay }

    val shiftDay = detectBbtThermalShiftDay(currentCycleLogs)
    if (shiftDay != null) {
      // Ovulation typically occurs the day before sustained BBT rise
      val bbtEstimatedOv = LunelleDate(shiftDay - 1)
      if (bbtEstimatedOv.epochDay in (latestPeriod.startEpochDay + 7)..(latestPeriod.startEpochDay + avgCycle - 7)) {
        ovulationDate = bbtEstimatedOv
        nextPeriod = ovulationDate.plusDays(lutealLen.toLong())
        refinedByBioCues = true
      }
    } else {
      val peakMucusDay =
        currentCycleLogs
          .lastOrNull { it.cervicalMucus == CervicalMucusType.EGG_WHITE }
          ?.dateEpochDay
      if (peakMucusDay != null &&
        peakMucusDay in (latestPeriod.startEpochDay + 7)..(latestPeriod.startEpochDay + avgCycle - 8)
      ) {
        ovulationDate = LunelleDate(peakMucusDay)
        nextPeriod = ovulationDate.plusDays(lutealLen.toLong())
        refinedByBioCues = true
      }
    }

    val fertileStart = ovulationDate.minusDays(5)
    val fertileEnd = ovulationDate.plusDays(1)
    val isFertileActive = today.epochDay in fertileStart.epochDay..fertileEnd.epochDay

    val phase =
      when {
        isOnPeriodToday -> CyclePhase.MENSTRUAL
        today.epochDay == ovulationDate.epochDay -> CyclePhase.OVULATION
        isFertileActive -> CyclePhase.FERTILE
        today.epochDay >= nextPeriod.epochDay -> CyclePhase.PREDICTED_PERIOD
        today.epochDay > fertileEnd.epochDay -> CyclePhase.LUTEAL
        else -> CyclePhase.FOLLICULAR
      }

    return CycleSnapshot(
      hasAnyPeriodData = true,
      isOnPeriodToday = isOnPeriodToday,
      currentCycleDay = effectiveCycleDay,
      expectedCycleLength = avgCycle,
      expectedPeriodLength = avgPeriod,
      currentPhase = phase,
      nextPeriodDate = nextPeriod,
      daysUntilNextPeriod = today.daysUntil(nextPeriod),
      ovulationDate = ovulationDate,
      daysUntilOvulation = today.daysUntil(ovulationDate),
      fertileStartDate = fertileStart,
      fertileEndDate = fertileEnd,
      isFertileWindowActive = isFertileActive,
      ovulationRefinedByBioCues = refinedByBioCues,
    )
  }

  /**
   * Classifies any calendar day (past, present, or up to 6 months in the future) for CalendarView.
   */
  fun classifyDate(
    date: LunelleDate,
    periods: List<CyclePeriodEntity>,
    logsByDay: Map<Long, DailyLogEntity>,
    snapshot: CycleSnapshot,
    settings: UserSettings,
  ): CalendarDayInfo {
    val log = logsByDay[date.epochDay]
    val hasLog = log != null && log.hasAnyContent()

    // 1. Check confirmed / logged periods
    val sortedPeriods = periods.sortedBy { it.startEpochDay }
    for (p in sortedPeriods) {
      val end = p.endEpochDay ?: (p.startEpochDay + snapshot.expectedPeriodLength - 1)
      if (date.epochDay in p.startEpochDay..end) {
        return CalendarDayInfo(
          date = date,
          state = CalendarDayState.LOGGED_PERIOD,
          cycleDay = (date.epochDay - p.startEpochDay + 1).toInt(),
          hasDailyLog = hasLog,
          log = log,
        )
      }
    }
    if (log?.flow?.isMenstrualFlow == true) {
      return CalendarDayInfo(
        date = date,
        state = CalendarDayState.LOGGED_PERIOD,
        cycleDay = null,
        hasDailyLog = true,
        log = log,
      )
    }

    val latestPeriod = sortedPeriods.lastOrNull()
    if (latestPeriod == null) {
      return CalendarDayInfo(
        date = date,
        state = CalendarDayState.FOLLICULAR,
        cycleDay = null,
        hasDailyLog = hasLog,
        log = log,
      )
    }

    val cycleLen = snapshot.expectedCycleLength
    val periodLen = snapshot.expectedPeriodLength
    val lutealLen = settings.typicalLutealLength.coerceIn(10, 17)

    // 2. Check historical cycles before latestPeriod
    if (date.epochDay < latestPeriod.startEpochDay) {
      val owningPeriod = sortedPeriods.lastOrNull { it.startEpochDay <= date.epochDay }
      if (owningPeriod != null) {
        val nextStart =
          sortedPeriods.firstOrNull { it.startEpochDay > owningPeriod.startEpochDay }?.startEpochDay
            ?: latestPeriod.startEpochDay
        val thisCycleLen = (nextStart - owningPeriod.startEpochDay).toInt()
        val cycleDay = (date.epochDay - owningPeriod.startEpochDay + 1).toInt()
        val ovDay = nextStart - lutealLen
        val state =
          when {
            thisCycleLen > 60 -> CalendarDayState.FOLLICULAR
            date.epochDay == ovDay -> CalendarDayState.OVULATION
            date.epochDay in (ovDay - 5)..(ovDay + 1) -> CalendarDayState.FERTILE
            date.epochDay > ovDay + 1 -> CalendarDayState.LUTEAL
            else -> CalendarDayState.FOLLICULAR
          }
        return CalendarDayInfo(
          date = date,
          state = state,
          cycleDay = cycleDay,
          hasDailyLog = hasLog,
          log = log,
        )
      }
      return CalendarDayInfo(
        date = date,
        state = CalendarDayState.FOLLICULAR,
        cycleDay = null,
        hasDailyLog = hasLog,
        log = log,
      )
    }

    // 3. Current cycle & future projected cycles
    // Anchor first predicted cycle around snapshot.nextPeriodDate
    val firstCycleOv = snapshot.ovulationDate.epochDay
    if (date.epochDay < snapshot.nextPeriodDate.epochDay) {
      val cycleDay = (date.epochDay - latestPeriod.startEpochDay + 1).toInt()
      val state =
        when {
          date.epochDay == firstCycleOv -> CalendarDayState.OVULATION
          date.epochDay in (firstCycleOv - 5)..(firstCycleOv + 1) -> CalendarDayState.FERTILE
          date.epochDay > firstCycleOv + 1 -> CalendarDayState.LUTEAL
          else -> CalendarDayState.FOLLICULAR
        }
      return CalendarDayInfo(
        date = date,
        state = state,
        cycleDay = cycleDay,
        hasDailyLog = hasLog,
        log = log,
      )
    }

    // Future cycle index (0 = nextPeriodDate cycle, 1 = cycle after, etc.)
    val daysFromNext = (date.epochDay - snapshot.nextPeriodDate.epochDay).toInt()
    val dayInProjected = Math.floorMod(daysFromNext, cycleLen) + 1
    val ovDayInProjected = (cycleLen - lutealLen + 1).coerceIn(8, cycleLen - 5)

    val state =
      when {
        dayInProjected <= periodLen -> CalendarDayState.PREDICTED_PERIOD
        dayInProjected == ovDayInProjected -> CalendarDayState.OVULATION
        dayInProjected in (ovDayInProjected - 5)..(ovDayInProjected + 1) -> CalendarDayState.FERTILE
        dayInProjected > ovDayInProjected + 1 -> CalendarDayState.LUTEAL
        else -> CalendarDayState.FOLLICULAR
      }

    return CalendarDayInfo(
      date = date,
      state = state,
      cycleDay = dayInProjected,
      hasDailyLog = hasLog,
      log = log,
    )
  }

  /**
   * Detects a 3-over-6-like basal body temperature rise (>= +0.20 C above prior 6-reading median/avg).
   */
  fun detectBbtThermalShiftDay(sortedLogs: List<DailyLogEntity>): Long? {
    val bbtLogs = sortedLogs.filter { it.bbtCelsius != null }
    if (bbtLogs.size < 5) return null
    for (i in 3 until bbtLogs.size) {
      val baselineWindow = bbtLogs.subList((i - 6).coerceAtLeast(0), i)
      if (baselineWindow.size < 3) continue
      val baselineAvg = baselineWindow.mapNotNull { it.bbtCelsius }.average()
      val currentTemp = bbtLogs[i].bbtCelsius ?: continue
      val nextTemp = bbtLogs.getOrNull(i + 1)?.bbtCelsius
      if (currentTemp - baselineAvg >= 0.20 && (nextTemp == null || nextTemp - baselineAvg >= 0.15)) {
        return bbtLogs[i].dateEpochDay
      }
    }
    return null
  }
}
