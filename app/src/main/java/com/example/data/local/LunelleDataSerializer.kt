package com.example.data.local

import com.example.domain.CervicalMucusType
import com.example.domain.FlowLevel
import com.example.domain.LunelleDate
import com.example.domain.MoodType
import com.example.domain.SymptomType
import org.json.JSONArray
import org.json.JSONObject

data class ImportedLunelleData(
  val periods: List<CyclePeriodEntity>,
  val logs: List<DailyLogEntity>,
)

object LunelleDataSerializer {

  fun exportToJson(
    periods: List<CyclePeriodEntity>,
    logs: List<DailyLogEntity>,
    settings: UserSettings,
  ): String {
    val root = JSONObject()
    root.put("app", "Lunelle")
    root.put("schemaVersion", 1)
    root.put("exportedDate", LunelleDate.today().toIsoString())

    val settingsObj = JSONObject().apply {
      put("typicalCycleLength", settings.typicalCycleLength)
      put("typicalPeriodLength", settings.typicalPeriodLength)
      put("typicalLutealLength", settings.typicalLutealLength)
    }
    root.put("settings", settingsObj)

    val periodsArray = JSONArray()
    periods.sortedBy { it.startEpochDay }.forEach { p ->
      periodsArray.put(
        JSONObject().apply {
          put("startDate", LunelleDate(p.startEpochDay).toIsoString())
          if (p.endEpochDay != null) {
            put("endDate", LunelleDate(p.endEpochDay).toIsoString())
          }
          put("isUserConfirmed", p.isUserConfirmed)
        }
      )
    }
    root.put("periods", periodsArray)

    val logsArray = JSONArray()
    logs.sortedBy { it.dateEpochDay }.forEach { log ->
      logsArray.put(
        JSONObject().apply {
          put("date", LunelleDate(log.dateEpochDay).toIsoString())
          put("flow", log.flow.name)
          put("moods", JSONArray(log.moods.map { it.name }))
          put("symptoms", JSONArray(log.symptoms.map { it.name }))
          put("cervicalMucus", log.cervicalMucus.name)
          if (log.bbtCelsius != null) put("bbtCelsius", log.bbtCelsius)
          if (log.sleepHours != null) put("sleepHours", log.sleepHours)
          if (log.notes.isNotBlank()) put("notes", log.notes)
        }
      )
    }
    root.put("dailyLogs", logsArray)
    return root.toString(2)
  }

  fun exportToCsv(logs: List<DailyLogEntity>, periods: List<CyclePeriodEntity>): String {
    val sb = StringBuilder()
    sb.appendLine("date,flow,moods,symptoms,cervical_mucus,bbt_celsius,sleep_hours,period_start,notes")
    val periodStartDays = periods.map { it.startEpochDay }.toSet()
    val logsByDay = logs.associateBy { it.dateEpochDay }
    val allDays = (logsByDay.keys + periodStartDays).toSortedSet()

    for (day in allDays) {
      val log = logsByDay[day]
      val dateStr = LunelleDate(day).toIsoString()
      val flow = log?.flow?.name ?: FlowLevel.NONE.name
      val moods = log?.moods?.joinToString("|") { it.name } ?: ""
      val symptoms = log?.symptoms?.joinToString("|") { it.name } ?: ""
      val mucus = log?.cervicalMucus?.name ?: CervicalMucusType.NONE.name
      val bbt = log?.bbtCelsius?.toString() ?: ""
      val sleep = log?.sleepHours?.toString() ?: ""
      val isStart = if (day in periodStartDays) "true" else "false"
      val notes = csvEscape(log?.notes ?: "")
      sb.appendLine("$dateStr,$flow,$moods,$symptoms,$mucus,$bbt,$sleep,$isStart,$notes")
    }
    return sb.toString()
  }

  fun importFromContent(rawText: String): ImportedLunelleData {
    val trimmed = rawText.trim()
    return if (trimmed.startsWith("{")) {
      importJson(trimmed)
    } else {
      importCsv(trimmed)
    }
  }

  private fun importJson(rawJson: String): ImportedLunelleData {
    val root = JSONObject(rawJson)
    val periods = mutableListOf<CyclePeriodEntity>()
    val periodsArr = root.optJSONArray("periods")
    if (periodsArr != null) {
      for (i in 0 until periodsArr.length()) {
        val obj = periodsArr.getJSONObject(i)
        val start = LunelleDate.parseIsoOrNull(obj.optString("startDate")) ?: continue
        val endStr = obj.optString("endDate", "")
        val end = if (endStr.isNotBlank()) LunelleDate.parseIsoOrNull(endStr) else null
        periods.add(
          CyclePeriodEntity(
            startEpochDay = start.epochDay,
            endEpochDay = end?.epochDay,
            isUserConfirmed = obj.optBoolean("isUserConfirmed", true),
          )
        )
      }
    }

    val logs = mutableListOf<DailyLogEntity>()
    val logsArr = root.optJSONArray("dailyLogs")
    if (logsArr != null) {
      for (i in 0 until logsArr.length()) {
        val obj = logsArr.getJSONObject(i)
        val date = LunelleDate.parseIsoOrNull(obj.optString("date")) ?: continue
        val flow =
          FlowLevel.entries.firstOrNull { it.name == obj.optString("flow") } ?: FlowLevel.NONE
        val moods = mutableListOf<MoodType>()
        obj.optJSONArray("moods")?.let { arr ->
          for (m in 0 until arr.length()) {
            MoodType.entries.firstOrNull { it.name == arr.optString(m) }?.let { moods.add(it) }
          }
        }
        val symptoms = mutableListOf<SymptomType>()
        obj.optJSONArray("symptoms")?.let { arr ->
          for (s in 0 until arr.length()) {
            SymptomType.entries.firstOrNull { it.name == arr.optString(s) }?.let { symptoms.add(it) }
          }
        }
        val mucus =
          CervicalMucusType.entries.firstOrNull { it.name == obj.optString("cervicalMucus") }
            ?: CervicalMucusType.NONE
        val bbt = if (obj.has("bbtCelsius") && !obj.isNull("bbtCelsius")) obj.optDouble("bbtCelsius") else null
        val sleep = if (obj.has("sleepHours") && !obj.isNull("sleepHours")) obj.optDouble("sleepHours") else null
        val notes = obj.optString("notes", "")
        logs.add(
          DailyLogEntity(
            dateEpochDay = date.epochDay,
            flow = flow,
            moods = moods,
            symptoms = symptoms,
            cervicalMucus = mucus,
            bbtCelsius = bbt,
            sleepHours = sleep,
            notes = notes,
          )
        )
      }
    }
    return ImportedLunelleData(periods = periods, logs = logs)
  }

  private fun importCsv(rawCsv: String): ImportedLunelleData {
    val lines = rawCsv.lines().filter { it.isNotBlank() }
    if (lines.isEmpty()) return ImportedLunelleData(emptyList(), emptyList())

    val startIdx = if (lines.first().lowercase().startsWith("date,")) 1 else 0
    val logs = mutableListOf<DailyLogEntity>()
    val periodStartDays = mutableListOf<Long>()

    for (i in startIdx until lines.size) {
      val cols = parseCsvLine(lines[i])
      if (cols.isEmpty()) continue
      val date = LunelleDate.parseIsoOrNull(cols[0]) ?: continue
      val flow =
        cols.getOrNull(1)?.let { token -> FlowLevel.entries.firstOrNull { it.name == token.trim() } }
          ?: FlowLevel.NONE
      val moods =
        cols.getOrNull(2)?.split("|")?.mapNotNull { token ->
          MoodType.entries.firstOrNull { it.name == token.trim() }
        } ?: emptyList()
      val symptoms =
        cols.getOrNull(3)?.split("|")?.mapNotNull { token ->
          SymptomType.entries.firstOrNull { it.name == token.trim() }
        } ?: emptyList()
      val mucus =
        cols.getOrNull(4)?.let { token ->
          CervicalMucusType.entries.firstOrNull { it.name == token.trim() }
        } ?: CervicalMucusType.NONE
      val bbt = cols.getOrNull(5)?.toDoubleOrNull()
      val sleep = cols.getOrNull(6)?.toDoubleOrNull()
      val isStart = cols.getOrNull(7)?.trim()?.equals("true", ignoreCase = true) == true
      val notes = cols.getOrNull(8) ?: ""

      if (isStart) {
        periodStartDays.add(date.epochDay)
      }
      val entry =
        DailyLogEntity(
          dateEpochDay = date.epochDay,
          flow = flow,
          moods = moods,
          symptoms = symptoms,
          cervicalMucus = mucus,
          bbtCelsius = bbt,
          sleepHours = sleep,
          notes = notes,
        )
      if (entry.hasAnyContent()) {
        logs.add(entry)
      }
    }

    val periods = derivePeriodsFromLogsAndStarts(logs, periodStartDays)
    return ImportedLunelleData(periods = periods, logs = logs)
  }

  private fun derivePeriodsFromLogsAndStarts(
    logs: List<DailyLogEntity>,
    explicitStarts: List<Long>,
  ): List<CyclePeriodEntity> {
    val flowDays =
      (logs.filter { it.flow.isMenstrualFlow }.map { it.dateEpochDay } + explicitStarts)
        .toSortedSet()
        .toList()
    if (flowDays.isEmpty()) return emptyList()

    val result = mutableListOf<CyclePeriodEntity>()
    var groupStart = flowDays.first()
    var groupEnd = flowDays.first()

    for (idx in 1 until flowDays.size) {
      val day = flowDays[idx]
      if (day - groupEnd <= 2L) {
        groupEnd = day
      } else {
        result.add(CyclePeriodEntity(startEpochDay = groupStart, endEpochDay = groupEnd))
        groupStart = day
        groupEnd = day
      }
    }
    result.add(CyclePeriodEntity(startEpochDay = groupStart, endEpochDay = groupEnd))
    return result
  }

  private fun csvEscape(value: String): String {
    if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
      return "\"${value.replace("\"", "\"\"")}\""
    }
    return value
  }

  private fun parseCsvLine(line: String): List<String> {
    val result = mutableListOf<String>()
    val current = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < line.length) {
      val ch = line[i]
      if (inQuotes) {
        if (ch == '"') {
          if (i + 1 < line.length && line[i + 1] == '"') {
            current.append('"')
            i++
          } else {
            inQuotes = false
          }
        } else {
          current.append(ch)
        }
      } else {
        when (ch) {
          '"' -> inQuotes = true
          ',' -> {
            result.add(current.toString())
            current.clear()
          }
          else -> current.append(ch)
        }
      }
      i++
    }
    result.add(current.toString())
    return result
  }
}
