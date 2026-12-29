package com.example.drinkwater

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private fun sp(c: Context): SharedPreferences =
        c.getSharedPreferences("drink_prefs", Context.MODE_PRIVATE)

    fun goal(c: Context): Int = sp(c).getInt("goal", 2000)
    fun reminderEnabled(c: Context): Boolean = sp(c).getBoolean("reminder_on", true)
    fun intervalMin(c: Context): Int = sp(c).getInt("interval", 60)
    fun startMin(c: Context): Int = sp(c).getInt("start", 8 * 60)
    fun endMin(c: Context): Int = sp(c).getInt("end", 22 * 60)
    fun stopWhenReached(c: Context): Boolean = sp(c).getBoolean("stop_reached", true)
    fun nextReminder(c: Context): Long = sp(c).getLong("next", 0L)

    fun setNextReminder(c: Context, t: Long) {
        sp(c).edit().putLong("next", t).apply()
    }

    fun save(
        c: Context, goal: Int, reminderOn: Boolean, interval: Int,
        start: Int, end: Int, stopWhenReached: Boolean
    ) {
        sp(c).edit()
            .putInt("goal", goal)
            .putBoolean("reminder_on", reminderOn)
            .putInt("interval", interval)
            .putInt("start", start)
            .putInt("end", end)
            .putBoolean("stop_reached", stopWhenReached)
            .apply()
    }
}
