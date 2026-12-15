package com.example.domain

import com.example.data.local.CyclePeriodEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.UserSettings
import java.util.Locale

enum class InsightAccent {
  ROSE,
  LAVENDER,
  TEAL,
  AMBER,
}

data class HealthInsight(
  val id: String,
  val title: String,
  val message: String,
  val badge: String,
  val accent: InsightAccent,
)

data class CycleHistoryBar(
  val label: String,
  val days: Int,
)

data class SymptomStat(
  val symptom: SymptomType,
  val count: Int,
  val fractionOfTop: Float,
)

data class InsightsSummary(
  val averageCycleDays: Int,
  val averagePeriodDays: Int,
  val regularityLabel: String,
  val regularitySubtitle: String,
  val cycleRangeLabel: String,
  val cycleHistory: List<CycleHistoryBar>,
  val topSymptoms: List<SymptomStat>,
  val personalizedInsights: List<HealthInsight>,
  val dailyRhythmTip: String,
  val totalLoggedDays: Int,
)

object PersonalizedInsightsEngine {

  fun generate(
    today: LunelleDate,
    periods: List<CyclePeriodEntity>,
    logs: List<DailyLogEntity>,
    snapshot: CycleSnapshot,
    settings: UserSettings,
  ): InsightsSummary {
    val sortedPeriods = periods.sortedBy { it.startEpochDay }
    val completedCycles =
      CyclePredictionEngine.computeCompletedCycles(sortedPeriods, settings.typicalPeriodLength)
    val avgCycle =
      CyclePredictionEngine.computeAverageCycleLength(completedCycles, settings.typicalCycleLength)
    val avgPeriod =
      CyclePredictionEngine.computeAveragePeriodLength(sortedPeriods, settings.typicalPeriodLength)
    val (regularityLabel, regularitySub) =
      CyclePredictionEngine.computeRegularity(completedCycles)
    val cycleRange =
      CyclePredictionEngine.computeCycleRangeLabel(completedCycles, avgCycle)

    val historyBars =
      completedCycles.takeLast(6).map { cycle ->
        val start = LunelleDate(cycle.startEpochDay)
        val monthShort = start.formatMonthDayYear().substringBefore(" ")
        CycleHistoryBar(label = "${cycle.cycleLengthDays}d\n$monthShort", days = cycle.cycleLengthDays)
      }

    // Top symptoms count across all logs
    val symptomCounts = mutableMapOf<SymptomType, Int>()
    logs.forEach { log ->
      log.symptoms.forEach { sym ->
        symptomCounts[sym] = (symptomCounts[sym] ?: 0) + 1
      }
    }
    val sortedSymptoms = symptomCounts.entries.sortedByDescending { it.value }.take(5)
    val topCount = sortedSymptoms.firstOrNull()?.value?.coerceAtLeast(1) ?: 1
    val topSymptoms =
      sortedSymptoms.map { (sym, count) ->
        SymptomStat(symptom = sym, count = count, fractionOfTop = count.toFloat() / topCount.toFloat())
      }

    val insights =
      buildPersonalizedInsights(
        today = today,
        periods = sortedPeriods,
        completedCycles = completedCycles,
        logs = logs,
        snapshot = snapshot,
        settings = settings,
      )

    val todayLog = logs.firstOrNull { it.dateEpochDay == today.epochDay }
    val dailyTip = buildDailyRhythmTip(snapshot, todayLog)

    return InsightsSummary(
      averageCycleDays = avgCycle,
      averagePeriodDays = avgPeriod,
      regularityLabel = regularityLabel,
      regularitySubtitle = regularitySub,
      cycleRangeLabel = cycleRange,
      cycleHistory = historyBars,
      topSymptoms = topSymptoms,
      personalizedInsights = insights,
      dailyRhythmTip = dailyTip,
      totalLoggedDays = logs.count { it.hasAnyContent() },
    )
  }

  private fun buildPersonalizedInsights(
    today: LunelleDate,
    periods: List<CyclePeriodEntity>,
    completedCycles: List<CompletedCycle>,
    logs: List<DailyLogEntity>,
    snapshot: CycleSnapshot,
    settings: UserSettings,
  ): List<HealthInsight> {
    val result = mutableListOf<HealthInsight>()
    val logsByDay = logs.associateBy { it.dateEpochDay }

    // 1. Symptom-by-phase correlation
    if (logs.isNotEmpty() && periods.isNotEmpty()) {
      val phaseSymptomCounts = mutableMapOf<Pair<SymptomType, String>, Int>()
      val periodDayCounts = mutableMapOf<SymptomType, MutableList<Int>>()

      logs.forEach { log ->
        if (log.symptoms.isEmpty()) return@forEach
        val dayInfo =
          CyclePredictionEngine.classifyDate(
            date = LunelleDate(log.dateEpochDay),
            periods = periods,
            logsByDay = logsByDay,
            snapshot = snapshot,
            settings = settings,
          )
        val phaseLabel =
          when (dayInfo.state) {
            CalendarDayState.LOGGED_PERIOD, CalendarDayState.PREDICTED_PERIOD -> "during your period"
            CalendarDayState.FERTILE, CalendarDayState.OVULATION -> "around ovulation"
            CalendarDayState.LUTEAL -> "in your luteal phase"
            CalendarDayState.FOLLICULAR -> "in your follicular phase"
          }
        log.symptoms.forEach { sym ->
          val key = sym to phaseLabel
          phaseSymptomCounts[key] = (phaseSymptomCounts[key] ?: 0) + 1
          if (dayInfo.cycleDay != null && dayInfo.state == CalendarDayState.LOGGED_PERIOD) {
            periodDayCounts.getOrPut(sym) { mutableListOf() }.add(dayInfo.cycleDay)
          }
        }
      }

      val topPattern = phaseSymptomCounts.entries.maxByOrNull { it.value }
      if (topPattern != null && topPattern.value >= 1) {
        val (symptom, phaseLabel) = topPattern.key
        val pDays = periodDayCounts[symptom]
        val detail =
          if (phaseLabel == "during your period" && !pDays.isNullOrEmpty()) {
            val minD = pDays.min()
            val maxD = pDays.max()
            val daySpan = if (minD == maxD) "day $minD" else "day $minD–$maxD"
            "${symptom.label} ${if (symptom == SymptomType.CRAMPS || symptom == SymptomType.CRAVINGS) "are" else "is"} most common on $daySpan of your period (logged ${topPattern.value}x)."
          } else {
            "${symptom.label} tends to appear most often $phaseLabel (${topPattern.value} logged ${if (topPattern.value == 1) "day" else "days"})."
          }
        result.add(
          HealthInsight(
            id = "symptom_phase",
            title = "Symptom timing pattern",
            message = detail,
            badge = "On-device pattern",
            accent = InsightAccent.LAVENDER,
          )
        )
      }
    }

    // 2. Sleep & mood correlation across phases
    val sleepLogs = logs.filter { it.sleepHours != null }
    if (sleepLogs.size >= 2) {
      val lowSleepLogs = sleepLogs.filter { (it.sleepHours ?: 8.0) < 6.8 }
      val tiredOrSensitiveCount =
        lowSleepLogs.count { MoodType.TIRED in it.moods || MoodType.SENSITIVE in it.moods || SymptomType.FATIGUE in it.symptoms }
      val avgSleep = sleepLogs.mapNotNull { it.sleepHours }.average()
      val msg =
        if (lowSleepLogs.isNotEmpty() && tiredOrSensitiveCount > 0) {
          String.format(
            Locale.US,
            "Your average logged sleep is %.1f hrs. On nights under 6.8 hrs, fatigue or sensitive mood appeared %d%% of the time.",
            avgSleep,
            ((tiredOrSensitiveCount.toFloat() / lowSleepLogs.size) * 100).toInt(),
          )
        } else {
          String.format(
            Locale.US,
            "Your average logged sleep across %d days is %.1f hrs—steady rest helps regulate luteal mood shifts.",
            sleepLogs.size,
            avgSleep,
          )
        }
      result.add(
        HealthInsight(
          id = "sleep_mood",
          title = "Sleep & mood rhythm",
          message = msg,
          badge = "Sleep analysis",
          accent = InsightAccent.TEAL,
        )
      )
    }

    // 3. BBT thermal shift or cervical mucus ovulation insight
    val sortedRecentLogs = logs.sortedBy { it.dateEpochDay }
    val bbtShiftDay = CyclePredictionEngine.detectBbtThermalShiftDay(sortedRecentLogs)
    if (bbtShiftDay != null) {
      val shiftDate = LunelleDate(bbtShiftDay)
      result.add(
        HealthInsight(
          id = "bbt_shift",
          title = "Ovulatory thermal shift detected",
          message =
            "A sustained basal temperature rise of +0.20°C or more was observed starting ${shiftDate.formatShortDayDate()}, consistent with post-ovulation progesterone rise.",
          badge = "BBT cue",
          accent = InsightAccent.TEAL,
        )
      )
    } else {
      val fertileMucusLog =
        sortedRecentLogs.lastOrNull { it.cervicalMucus.isFertileSign }
      if (fertileMucusLog != null) {
        result.add(
          HealthInsight(
            id = "mucus_cue",
            title = "Fertile mucus cue logged",
            message =
              "You logged ${fertileMucusLog.cervicalMucus.label.lowercase()} cervical mucus on ${LunelleDate(fertileMucusLog.dateEpochDay).formatShortDayDate()}, a natural sign of rising estrogen near ovulation.",
            badge = "Fertility cue",
            accent = InsightAccent.TEAL,
          )
        )
      }
    }

    // 4. Cycle regularity & wellness guidance
    if (completedCycles.size >= 2) {
      val minLen = completedCycles.minOf { it.cycleLengthDays }
      val maxLen = completedCycles.maxOf { it.cycleLengthDays }
      val outOfTypical = completedCycles.any { it.cycleLengthDays < 21 || it.cycleLengthDays > 38 }
      val msg =
        if (outOfTypical) {
          "Your recorded cycles ranged from $minLen to $maxLen days. Cycles consistently under 21 or over 38 days are worth sharing with a healthcare provider."
        } else {
          "Across ${completedCycles.size} completed cycles, your rhythm stayed between $minLen and $maxLen days—well within the typical 21–35 day window."
        }
      result.add(
        HealthInsight(
          id = "regularity_trend",
          title = "Cycle length trend",
          message = msg,
          badge = if (outOfTypical) "Health note" else "Steady rhythm",
          accent = if (outOfTypical) InsightAccent.AMBER else InsightAccent.ROSE,
        )
      )
    }

    // 5. Fallback / starter insight when user has just started tracking
    if (result.isEmpty()) {
      val nextLabel =
        if (snapshot.daysUntilNextPeriod > 0) {
          "Your next period is estimated in ${snapshot.daysUntilNextPeriod} days (${snapshot.nextPeriodDate.formatMonthDayYear()})."
        } else {
          "Your period window is active or approaching."
        }
      result.add(
        HealthInsight(
          id = "baseline_overview",
          title = "Building your personal baseline",
          message =
            "$nextLabel Log daily symptoms, mood, BBT, or sleep to unlock personalized phase correlations—100% calculated on your phone.",
          badge = "Private analytics",
          accent = InsightAccent.LAVENDER,
        )
      )
    }

    // Keep today-aware phase note if less than 2 insights
    if (result.size == 1 && snapshot.hasAnyPeriodData) {
      result.add(
        HealthInsight(
          id = "current_phase_focus",
          title = "${snapshot.currentPhase.label} outlook",
          message =
            when (snapshot.currentPhase) {
              CyclePhase.MENSTRUAL ->
                "On Day ${snapshot.currentCycleDay}, iron-rich meals, hydration, and gentle stretching can ease menstrual discomfort."
              CyclePhase.FOLLICULAR ->
                "As estrogen gradually climbs during Days ${snapshot.expectedPeriodLength + 1}–${snapshot.currentCycleDay.coerceAtLeast(snapshot.expectedPeriodLength + 1)}, energy and focus often feel sharper."
              CyclePhase.FERTILE, CyclePhase.OVULATION ->
                "You're in your estimated fertile window (around ${snapshot.ovulationDate.formatShortDayDate()}). Tracking BBT and cervical mucus helps refine this prediction."
              CyclePhase.LUTEAL, CyclePhase.PREDICTED_PERIOD ->
                "During the luteal phase, progesterone rises and resting heart rate/temperature stay slightly higher. Prioritizing 7.5+ hrs of sleep supports mood stability."
            },
          badge = "Day ${snapshot.currentCycleDay}",
          accent = InsightAccent.ROSE,
        )
      )
    }

    return result
  }

  private fun buildDailyRhythmTip(snapshot: CycleSnapshot, todayLog: DailyLogEntity?): String {
    if (todayLog != null) {
      if (SymptomType.CRAMPS in todayLog.symptoms) {
        return "Warmth on the lower abdomen and light hip stretches can calm uterine muscle tension during cramps."
      }
      if (SymptomType.FATIGUE in todayLog.symptoms || MoodType.TIRED in todayLog.moods) {
        return "Your body flagged lower energy today—short daylight breaks and complex carbs can steady afternoon energy."
      }
      if (todayLog.cervicalMucus.isFertileSign) {
        return "Clear, stretchy cervical mucus indicates estrogen is peaking as your body prepares for ovulation."
      }
    }
    return when (snapshot.currentPhase) {
      CyclePhase.MENSTRUAL ->
        "Restorative movement, warm drinks, and magnesium-rich foods can gently support your body during menstruation."
      CyclePhase.FOLLICULAR ->
        "Rising estrogen in the follicular phase often brings clearer focus—a great window for active routines."
      CyclePhase.FERTILE ->
        "Cervical mucus naturally becomes clearer and stretchier as ovulation approaches."
      CyclePhase.OVULATION ->
        "Around ovulation, luteinizing hormone peaks briefly; a slight BBT rise typically follows within 24–48 hours."
      CyclePhase.LUTEAL ->
        "Progesterone dominates the luteal phase—steady protein and earlier wind-down routines help ease premenstrual shifts."
      CyclePhase.PREDICTED_PERIOD ->
        "Your next cycle is close; logging early spotting or cramps keeps future predictions tailored to your rhythm."
    }
  }
}
