package com.example.drinkwater

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

object ReminderScheduler {
    const val CHANNEL_ID = "drink_reminder"
    private const val REQ = 1001

    private fun intent(ctx: Context) = Intent(ctx, ReminderReceiver::class.java)

    private fun pendingIntent(ctx: Context): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, REQ, intent(ctx),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(CHANNEL_ID, "喝水提醒", NotificationManager.IMPORTANCE_HIGH)
            ch.description = "按设定间隔提醒喝水"
            nm.createNotificationChannel(ch)
        }
    }

    fun isScheduled(ctx: Context): Boolean {
        val pi = PendingIntent.getBroadcast(
            ctx, REQ, intent(ctx),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        return pi != null && Prefs.nextReminder(ctx) > System.currentTimeMillis()
    }

    /** 以“现在”为起点重新排下一次提醒（每次喝水后调用，即间隔从上一次喝水开始计时） */
    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = pendingIntent(ctx)
        am.cancel(pi)
        if (!Prefs.reminderEnabled(ctx)) {
            Prefs.setNextReminder(ctx, 0L)
            return
        }
        val now = System.currentTimeMillis()
        val today = DateUtil.startOfDay(now)
        var t = nextTrigger(ctx, now)
        if (Prefs.stopWhenReached(ctx) && DateUtil.startOfDay(t) == today) {
            val total = DrinkDb.get(ctx).total(today, DateUtil.addDays(today, 1))
            if (total >= Prefs.goal(ctx)) {
                t = DateUtil.atMinute(DateUtil.addDays(today, 1), Prefs.startMin(ctx))
            }
        }
        // 非精确闹钟：无需 SCHEDULE_EXACT_ALARM 权限，Doze 下也能触发，可能有几分钟偏差
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        Prefs.setNextReminder(ctx, t)
    }

    private fun nextTrigger(ctx: Context, now: Long): Long {
        val start = Prefs.startMin(ctx)
        val end = Prefs.endMin(ctx)
        val t = now + Prefs.intervalMin(ctx) * 60_000L
        val day = DateUtil.startOfDay(t)
        val m = DateUtil.minuteOfDay(t)
        return when {
            m < start -> DateUtil.atMinute(day, start)
            m > end -> DateUtil.atMinute(DateUtil.addDays(day, 1), start)
            else -> t
        }
    }
}
