package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class CalendarDayCell(
  val dayOfMonth: Int,
  val dateKey: String,
  val isCurrentMonth: Boolean,
  val isToday: Boolean,
)

object DateUtils {
  private val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
  private val monthTitleFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
  private val readableDateFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

  fun todayKey(): String = keyFormat.format(Calendar.getInstance().time)

  fun currentMonthYear(): Pair<Int, Int> {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
  }

  fun formatMonthTitle(year: Int, monthZeroBased: Int): String {
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, monthZeroBased)
      set(Calendar.DAY_OF_MONTH, 1)
    }
    return monthTitleFormat.format(cal.time)
  }

  fun formatReadableDate(dateKey: String): String {
    return try {
      val date = keyFormat.parse(dateKey) ?: return dateKey
      readableDateFormat.format(date)
    } catch (_: Exception) {
      dateKey
    }
  }

  fun shiftMonth(year: Int, monthZeroBased: Int, delta: Int): Pair<Int, Int> {
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, monthZeroBased)
      set(Calendar.DAY_OF_MONTH, 1)
      add(Calendar.MONTH, delta)
    }
    return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
  }

  fun monthPrefix(year: Int, monthZeroBased: Int): String {
    return String.format(Locale.US, "%04d-%02d", year, monthZeroBased + 1)
  }

  fun buildMonthGrid(year: Int, monthZeroBased: Int): List<CalendarDayCell> {
    val today = todayKey()
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, monthZeroBased)
      set(Calendar.DAY_OF_MONTH, 1)
    }
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1 = Sun .. 7 = Sat
    val leadingBlanks = firstDayOfWeek - Calendar.SUNDAY
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

    val cells = mutableListOf<CalendarDayCell>()
    val prevCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -leadingBlanks) }
    for (i in 0 until leadingBlanks) {
      val key = keyFormat.format(prevCal.time)
      cells.add(
        CalendarDayCell(
          dayOfMonth = prevCal.get(Calendar.DAY_OF_MONTH),
          dateKey = key,
          isCurrentMonth = false,
          isToday = key == today,
        )
      )
      prevCal.add(Calendar.DAY_OF_MONTH, 1)
    }

    for (day in 1..daysInMonth) {
      cal.set(Calendar.DAY_OF_MONTH, day)
      val key = keyFormat.format(cal.time)
      cells.add(
        CalendarDayCell(
          dayOfMonth = day,
          dateKey = key,
          isCurrentMonth = true,
          isToday = key == today,
        )
      )
    }

    val remainder = cells.size % 7
    if (remainder != 0) {
      val nextCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
      for (i in 0 until (7 - remainder)) {
        val key = keyFormat.format(nextCal.time)
        cells.add(
          CalendarDayCell(
            dayOfMonth = nextCal.get(Calendar.DAY_OF_MONTH),
            dateKey = key,
            isCurrentMonth = false,
            isToday = key == today,
          )
        )
        nextCal.add(Calendar.DAY_OF_MONTH, 1)
      }
    }
    return cells
  }

  fun parsePlanDateTimeMillis(dateKey: String, startTime: String): Long {
    return try {
      val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
      fmt.parse("$dateKey $startTime")?.time ?: System.currentTimeMillis()
    } catch (_: Exception) {
      System.currentTimeMillis()
    }
  }
}
