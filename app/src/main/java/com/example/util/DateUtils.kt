package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {
  private const val MILLIS_PER_DAY = 86_400_000L

  fun todayEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = nowMillis
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH)
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    utcCal.clear()
    utcCal.set(year, month, day, 0, 0, 0)
    return utcCal.timeInMillis / MILLIS_PER_DAY
  }

  fun epochDayFromMillis(millis: Long): Long = todayEpochDay(millis)

  fun epochDayToDisplay(epochDay: Long): String {
    val utcMillis = epochDay * MILLIS_PER_DAY
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(utcMillis))
  }

  fun epochDayToIso(epochDay: Long): String {
    val utcMillis = epochDay * MILLIS_PER_DAY
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(utcMillis))
  }

  fun parseIsoToEpochDay(isoDate: String): Long? {
    val trimmed = isoDate.trim()
    if (!Regex("""^\d{4}-\d{2}-\d{2}$""").matches(trimmed)) return null
    val parts = trimmed.split("-")
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    if (month !in 1..12 || day !in 1..31) return null
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    utcCal.isLenient = false
    utcCal.clear()
    utcCal.set(year, month - 1, day, 0, 0, 0)
    return try {
      utcCal.timeInMillis / MILLIS_PER_DAY
    } catch (_: Exception) {
      null
    }
  }

  fun formatDateTime(epochMs: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy • h:mm a", Locale.US)
    return sdf.format(Date(epochMs))
  }

  fun formatTimeOnly(epochMs: Long): String {
    val sdf = SimpleDateFormat("h:mm a", Locale.US)
    return sdf.format(Date(epochMs))
  }

  fun formatShortDay(epochDay: Long): String {
    val utcMillis = epochDay * MILLIS_PER_DAY
    val sdf = SimpleDateFormat("MM/dd", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(utcMillis))
  }

  fun formatCurrencyCents(cents: Long): String {
    val format = NumberFormat.getCurrencyInstance(Locale.US)
    return format.format(cents / 100.0)
  }

  fun currentMonthRange(today: Long = todayEpochDay()): Pair<Long, Long> {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    utcCal.timeInMillis = today * MILLIS_PER_DAY
    utcCal.set(Calendar.DAY_OF_MONTH, 1)
    val start = utcCal.timeInMillis / MILLIS_PER_DAY
    val maxDay = utcCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    utcCal.set(Calendar.DAY_OF_MONTH, maxDay)
    val end = utcCal.timeInMillis / MILLIS_PER_DAY
    return start to end
  }
}
