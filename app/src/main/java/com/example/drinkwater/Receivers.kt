package com.example.drinkwater

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

/** 定时提醒触发 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val now = System.currentTimeMillis()
        if (Prefs.reminderEnabled(context)) {
            val s = DateUtil.startOfDay(now)
            val total = DrinkDb.get(context).total(s, DateUtil.addDays(s, 1))
            val goal = Prefs.goal(context)
            val m = DateUtil.minuteOfDay(now)
            // 允许系统省电导致的 30 分钟内延迟
            val inWindow = m >= Prefs.startMin(context) && m <= Prefs.endMin(context) + 30
            val skipBecauseReached = Prefs.stopWhenReached(context) && total >= goal
            if (inWindow && !skipBecauseReached) Notifier.show(context, total, goal)
        }
        ReminderScheduler.schedule(context)
    }
}

/** 通知栏上的“喝了 xx ml”快捷按钮 */
class QuickAddReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ml = intent.getIntExtra(EXTRA_ML, 0)
        if (ml <= 0) return
        val db = DrinkDb.get(context)
        val now = System.currentTimeMillis()
        val goal = Prefs.goal(context)
        db.add(ml, now)
        db.saveGoal(DateUtil.dayKey(now), goal)
        Notifier.cancel(context)
        ReminderScheduler.schedule(context)
        val s = DateUtil.startOfDay(now)
        val total = db.total(s, DateUtil.addDays(s, 1))
        Toast.makeText(context, "已记录 $ml ml，今日 $total / $goal ml", Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_ML = "ml"
    }
}

/** 开机或应用更新后恢复提醒 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            ReminderScheduler.schedule(context)
        }
    }
}
