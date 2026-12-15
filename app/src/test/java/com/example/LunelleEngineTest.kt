package com.example

import com.example.data.local.CyclePeriodEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.LunelleDataSerializer
import com.example.data.local.UserSettings
import com.example.domain.CervicalMucusType
import com.example.domain.CyclePhase
import com.example.domain.CyclePredictionEngine
import com.example.domain.FlowLevel
import com.example.domain.LunelleDate
import com.example.domain.MoodType
import com.example.domain.PersonalizedInsightsEngine
import com.example.domain.SymptomType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LunelleEngineTest {

  @Test
  fun `gregorian date arithmetic handles leap year and formatting`() {
    val feb28 = LunelleDate.of(2024, 2, 28)
    val nextDay = feb28.plusDays(1)
    assertEquals(29, nextDay.dayOfMonth)
    assertEquals(2, nextDay.month)
    assertEquals("2024-02-29", nextDay.toIsoString())
    assertEquals(feb28.plusDays(2), LunelleDate.of(2024, 3, 1))
  }

  @Test
  fun `cycle prediction computes fertile window and regularity accurately`() {
    val today = LunelleDate.of(2026, 12, 15)
    val p1Start = LunelleDate.of(2026, 10, 20).epochDay
    val p2Start = LunelleDate.of(2026, 11, 17).epochDay
    val p3Start = LunelleDate.of(2026, 12, 4).epochDay // Day 12 on Dec 15

    val periods =
      listOf(
        CyclePeriodEntity(id = 1, startEpochDay = p1Start, endEpochDay = p1Start + 4),
        CyclePeriodEntity(id = 2, startEpochDay = p2Start, endEpochDay = p2Start + 4),
        CyclePeriodEntity(id = 3, startEpochDay = p3Start, endEpochDay = p3Start + 4),
      )

    val settings = UserSettings(onboardingCompleted = true, typicalCycleLength = 28, typicalPeriodLength = 5)
    val snapshot = CyclePredictionEngine.buildSnapshot(today, periods, emptyList(), settings)

    assertTrue(snapshot.hasAnyPeriodData)
    assertEquals(12, snapshot.currentCycleDay)
    assertTrue(snapshot.isFertileWindowActive)
    assertEquals(CyclePhase.FERTILE, snapshot.currentPhase)
  }

  @Test
  fun `bbt thermal shift refines ovulation and generates insight`() {
    val start = LunelleDate.of(2026, 11, 1)
    val periods = listOf(CyclePeriodEntity(id = 1, startEpochDay = start.epochDay, endEpochDay = start.epochDay + 4))
    val logs =
      listOf(
        DailyLogEntity(start.plusDays(8).epochDay, bbtCelsius = 36.20),
        DailyLogEntity(start.plusDays(9).epochDay, bbtCelsius = 36.22),
        DailyLogEntity(start.plusDays(10).epochDay, bbtCelsius = 36.18),
        DailyLogEntity(start.plusDays(11).epochDay, bbtCelsius = 36.21, cervicalMucus = CervicalMucusType.EGG_WHITE),
        DailyLogEntity(start.plusDays(12).epochDay, bbtCelsius = 36.52, symptoms = listOf(SymptomType.CRAMPS), sleepHours = 6.2, moods = listOf(MoodType.TIRED)),
        DailyLogEntity(start.plusDays(13).epochDay, bbtCelsius = 36.55),
      )

    val today = start.plusDays(14)
    val settings = UserSettings(onboardingCompleted = true)
    val snapshot = CyclePredictionEngine.buildSnapshot(today, periods, logs, settings)
    assertTrue(snapshot.ovulationRefinedByBioCues)

    val insights = PersonalizedInsightsEngine.generate(today, periods, logs, snapshot, settings)
    assertTrue(insights.personalizedInsights.any { it.id == "bbt_shift" })
    assertTrue(insights.personalizedInsights.any { it.id == "symptom_phase" })
  }

  @Test
  fun `json and csv export import roundtrip preserves logs and periods`() {
    val start = LunelleDate.of(2026, 12, 1)
    val periods = listOf(CyclePeriodEntity(id = 1, startEpochDay = start.epochDay, endEpochDay = start.plusDays(3).epochDay))
    val logs =
      listOf(
        DailyLogEntity(
          dateEpochDay = start.epochDay,
          flow = FlowLevel.MEDIUM,
          moods = listOf(MoodType.CALM),
          symptoms = listOf(SymptomType.CRAMPS, SymptomType.FATIGUE),
          cervicalMucus = CervicalMucusType.DRY,
          bbtCelsius = 36.4,
          sleepHours = 7.5,
          notes = "Day 1 check-in",
        )
      )

    val json = LunelleDataSerializer.exportToJson(periods, logs, UserSettings())
    val importedJson = LunelleDataSerializer.importFromContent(json)
    assertEquals(1, importedJson.periods.size)
    assertEquals(1, importedJson.logs.size)
    assertEquals(FlowLevel.MEDIUM, importedJson.logs.first().flow)
    assertEquals("Day 1 check-in", importedJson.logs.first().notes)

    val csv = LunelleDataSerializer.exportToCsv(logs, periods)
    val importedCsv = LunelleDataSerializer.importFromContent(csv)
    assertEquals(1, importedCsv.periods.size)
    assertEquals(1, importedCsv.logs.size)
    assertNotNull(importedCsv.logs.first().bbtCelsius)
  }
}
