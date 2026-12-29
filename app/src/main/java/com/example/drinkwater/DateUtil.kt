package com.example.drinkwater

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtil {
    private fun cal(t: Long): Calendar = Calendar.getInstance().apply { timeInMillis = t }

    fun startOfDay(t: Long): Long = cal(t).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun addDays(t: Long, n: Int): Long = cal(t).apply { add(Calendar.DAY_OF_MONTH, n) }.timeInMillis

    fun addMonths(t: Long, n: Int): Long = cal(t).apply { add(Calendar.MONTH, n) }.timeInMillis

    /** 周一为一周的第一天 */
    fun startOfWeek(t: Long): Long {
        var d = startOfDay(t)
        while (cal(d).get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) d = addDays(d, -1)
        return d
    }

    fun startOfMonth(t: Long): Long =
        cal(startOfDay(t)).apply { set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis

    fun minuteOfDay(t: Long): Int {
        val c = cal(t)
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    fun atMinute(day: Long, minute: Int): Long = cal(startOfDay(day)).apply {
        set(Calendar.HOUR_OF_DAY, minute / 60)
        set(Calendar.MINUTE, minute % 60)
    }.timeInMillis

    fun dayKey(t: Long): String = fmt("yyyy-MM-dd", t)

    fun fmt(pattern: String, t: Long): String =
        SimpleDateFormat(pattern, Locale.CHINA).format(Date(t))

    fun hm(minute: Int): String =
        String.format(Locale.US, "%02d:%02d", minute / 60, minute % 60)
}
