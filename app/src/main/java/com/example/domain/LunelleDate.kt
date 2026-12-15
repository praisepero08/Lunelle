package com.example.domain

import java.util.Calendar
import java.util.Locale

/**
 * Lightweight, API-24-compatible Gregorian calendar date backed by Unix epoch days (1970-01-01 = 0).
 * Uses Howard Hinnant's civil calendar algorithms for exact date arithmetic without requiring API 26+.
 */
@JvmInline
value class LunelleDate(val epochDay: Long) : Comparable<LunelleDate> {

  val year: Int
    get() = toCivil(epochDay).year

  /** 1..12 */
  val month: Int
    get() = toCivil(epochDay).month

  /** 1..31 */
  val dayOfMonth: Int
    get() = toCivil(epochDay).day

  /** 1 = Monday .. 7 = Sunday (ISO-8601) */
  val dayOfWeek: Int
    get() = (((epochDay + 3) % 7 + 7) % 7).toInt() + 1

  fun plusDays(days: Long): LunelleDate = LunelleDate(epochDay + days)

  fun minusDays(days: Long): LunelleDate = LunelleDate(epochDay - days)

  fun daysUntil(other: LunelleDate): Int = (other.epochDay - epochDay).toInt()

  fun plusMonths(months: Int): LunelleDate {
    val c = toCivil(epochDay)
    val totalMonths = (c.year * 12 + (c.month - 1)) + months
    val newYear = Math.floorDiv(totalMonths, 12)
    val newMonth = Math.floorMod(totalMonths, 12) + 1
    val clampedDay = c.day.coerceAtMost(daysInMonth(newYear, newMonth))
    return of(newYear, newMonth, clampedDay)
  }

  fun withDayOfMonth(day: Int): LunelleDate {
    val c = toCivil(epochDay)
    return of(c.year, c.month, day.coerceIn(1, daysInMonth(c.year, c.month)))
  }

  fun lengthOfMonth(): Int {
    val c = toCivil(epochDay)
    return daysInMonth(c.year, c.month)
  }

  fun toIsoString(): String {
    val c = toCivil(epochDay)
    return String.format(Locale.US, "%04d-%02d-%02d", c.year, c.month, c.day)
  }

  fun formatShortDayDate(): String {
    val dow = SHORT_DAYS[dayOfWeek - 1]
    val c = toCivil(epochDay)
    val mon = SHORT_MONTHS[c.month - 1]
    return "$dow, $mon ${c.day}"
  }

  fun formatMonthDayYear(): String {
    val c = toCivil(epochDay)
    val mon = SHORT_MONTHS[c.month - 1]
    return "$mon ${c.day}, ${c.year}"
  }

  fun formatMonthYear(): String {
    val c = toCivil(epochDay)
    val mon = FULL_MONTHS[c.month - 1]
    return "$mon ${c.year}"
  }

  override fun compareTo(other: LunelleDate): Int = epochDay.compareTo(other.epochDay)

  private data class Civil(val year: Int, val month: Int, val day: Int)

  companion object {
    private val SHORT_DAYS = arrayOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val SHORT_MONTHS =
      arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val FULL_MONTHS =
      arrayOf(
        "January",
        "February",
        "March",
        "April",
        "May",
        "June",
        "July",
        "August",
        "September",
        "October",
        "November",
        "December",
      )

    fun today(): LunelleDate {
      val cal = Calendar.getInstance()
      return of(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
      )
    }

    fun of(year: Int, month: Int, day: Int): LunelleDate {
      return LunelleDate(daysFromCivil(year, month, day))
    }

    fun parseIsoOrNull(iso: String): LunelleDate? {
      val parts = iso.trim().split("-")
      if (parts.size != 3) return null
      val y = parts[0].toIntOrNull() ?: return null
      val m = parts[1].toIntOrNull() ?: return null
      val d = parts[2].toIntOrNull() ?: return null
      if (m !in 1..12) return null
      val maxD = daysInMonth(y, m)
      if (d !in 1..maxD) return null
      return of(y, m, d)
    }

    fun isLeapYear(year: Int): Boolean {
      return (year % 4 == 0) && (year % 100 != 0 || year % 400 == 0)
    }

    fun daysInMonth(year: Int, month: Int): Int {
      return when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
      }
    }

    private fun daysFromCivil(year: Int, month: Int, day: Int): Long {
      val y = if (month <= 2) year - 1 else year
      val era = if (y >= 0) y / 400 else (y - 399) / 400
      val yoe = y - era * 400
      val doy = (153 * (month + (if (month > 2) -3 else 9)) + 2) / 5 + day - 1
      val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
      return era * 146097L + doe - 719468L
    }

    private fun toCivil(z: Long): Civil {
      val shifted = z + 719468L
      val era = if (shifted >= 0) shifted / 146097L else (shifted - 146096L) / 146097L
      val doe = (shifted - era * 146097L).toInt()
      val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
      var y = yoe + era.toInt() * 400
      val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
      val mp = (5 * doy + 2) / 153
      val d = doy - (153 * mp + 2) / 5 + 1
      val m = mp + (if (mp < 10) 3 else -9)
      if (m <= 2) y += 1
      return Civil(y, m, d)
    }
  }
}
