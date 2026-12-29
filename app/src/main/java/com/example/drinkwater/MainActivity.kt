package com.example.drinkwater

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {

    private lateinit var db: DrinkDb
    private lateinit var tvTotal: TextView
    private lateinit var tvGoal: TextView
    private lateinit var tvPercent: TextView
    private lateinit var tvRemain: TextView
    private lateinit var tvNext: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var progress: CircularProgressIndicator
    private lateinit var listToday: LinearLayout
    private val cupButtons = LinkedHashMap<Int, Button>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        db = DrinkDb.get(this)

        tvTotal = findViewById(R.id.tvTotal)
        tvGoal = findViewById(R.id.tvGoal)
        tvPercent = findViewById(R.id.tvPercent)
        tvRemain = findViewById(R.id.tvRemain)
        tvNext = findViewById(R.id.tvNext)
        tvEmpty = findViewById(R.id.tvEmpty)
        progress = findViewById(R.id.progress)
        listToday = findViewById(R.id.listToday)

        cupButtons[200] = findViewById(R.id.btn200)
        cupButtons[250] = findViewById(R.id.btn250)
        cupButtons[350] = findViewById(R.id.btn350)
        cupButtons[550] = findViewById(R.id.btn550)
        for ((ml, btn) in cupButtons) btn.setOnClickListener { drink(ml) }

        findViewById<Button>(R.id.btnUndo).setOnClickListener { undoLast() }
        findViewById<Button>(R.id.btnStats).setOnClickListener {
            startActivity(Intent(this, StatsActivity::class.java))
        }
        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        ReminderScheduler.ensureChannel(this)
        if (Build.VERSION.SDK_INT >= 33 && !Notifier.canNotify(this)) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
        }
        if (!ReminderScheduler.isScheduled(this)) ReminderScheduler.schedule(this)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun todayRange(): Pair<Long, Long> {
        val s = DateUtil.startOfDay(System.currentTimeMillis())
        return Pair(s, DateUtil.addDays(s, 1))
    }

    private fun drink(ml: Int) {
        val goal = Prefs.goal(this)
        val (s, e) = todayRange()
        val before = db.total(s, e)
        val now = System.currentTimeMillis()
        val id = db.add(ml, now)
        db.saveGoal(DateUtil.dayKey(now), goal)
        Notifier.cancel(this)
        ReminderScheduler.schedule(this)
        refresh()
        val msg = if (before < goal && before + ml >= goal) "今日目标已完成！" else "已记录 $ml ml"
        Snackbar.make(findViewById(android.R.id.content), msg, Snackbar.LENGTH_LONG)
            .setAction("撤销") {
                db.delete(id)
                ReminderScheduler.schedule(this)
                refresh()
            }
            .show()
    }

    private fun undoLast() {
        val (s, e) = todayRange()
        val last = db.records(s, e).firstOrNull()
        if (last == null) {
            Toast.makeText(this, "今天还没有记录", Toast.LENGTH_SHORT).show()
            return
        }
        confirmDelete(last)
    }

    private fun confirmDelete(d: Drink) {
        AlertDialog.Builder(this)
            .setTitle("删除记录")
            .setMessage("删除 ${DateUtil.fmt("HH:mm", d.ts)} 的 ${d.ml} ml？")
            .setPositiveButton("删除") { _, _ ->
                db.delete(d.id)
                ReminderScheduler.schedule(this)
                refresh()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun refresh() {
        val (s, e) = todayRange()
        val recs = db.records(s, e)
        val total = recs.sumOf { it.ml }
        val goal = Prefs.goal(this)
        val pct = if (goal > 0) total * 100 / goal else 0

        tvTotal.text = total.toString()
        tvGoal.text = "/ $goal ml"
        tvPercent.text = "$pct%"
        progress.setProgressCompat(minOf(pct, 100), true)
        tvRemain.text = if (total >= goal) "今日目标已完成" else "还差 ${goal - total} ml"

        for ((ml, btn) in cupButtons) {
            val c = recs.count { it.ml == ml }
            btn.text = if (c > 0) "$ml ml\n今日 × $c" else "$ml ml"
        }

        listToday.removeAllViews()
        tvEmpty.visibility = if (recs.isEmpty()) View.VISIBLE else View.GONE
        for (r in recs) {
            val tv = layoutInflater.inflate(R.layout.item_record, listToday, false) as TextView
            tv.text = "${DateUtil.fmt("HH:mm", r.ts)}      ${r.ml} ml"
            tv.setOnLongClickListener {
                confirmDelete(r)
                true
            }
            listToday.addView(tv)
        }

        val next = Prefs.nextReminder(this)
        tvNext.text = when {
            !Prefs.reminderEnabled(this) -> "喝水提醒：已关闭"
            next > 0 -> "下次提醒：" + DateUtil.fmt("MM-dd HH:mm", next)
            else -> "喝水提醒：未设置"
        }
    }
}
