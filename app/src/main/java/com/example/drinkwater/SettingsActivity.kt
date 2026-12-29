package com.example.drinkwater

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

class SettingsActivity : AppCompatActivity() {

    private val intervals = intArrayOf(30, 45, 60, 90, 120)
    private var startMin = 0
    private var endMin = 0
    private lateinit var etGoal: EditText
    private lateinit var swReminder: SwitchCompat
    private lateinit var swStop: SwitchCompat
    private lateinit var spInterval: Spinner
    private lateinit var btnStart: Button
    private lateinit var btnEnd: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        etGoal = findViewById(R.id.etGoal)
        swReminder = findViewById(R.id.swReminder)
        swStop = findViewById(R.id.swStop)
        spInterval = findViewById(R.id.spInterval)
        btnStart = findViewById(R.id.btnStart)
        btnEnd = findViewById(R.id.btnEnd)

        etGoal.setText(Prefs.goal(this).toString())
        val presets = mapOf(
            R.id.btnGoal1500 to 1500, R.id.btnGoal1700 to 1700,
            R.id.btnGoal2000 to 2000, R.id.btnGoal2500 to 2500
        )
        for ((id, v) in presets) {
            findViewById<Button>(id).setOnClickListener { etGoal.setText(v.toString()) }
        }

        spInterval.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            intervals.map { "$it 分钟" }
        )
        spInterval.setSelection(intervals.indexOf(Prefs.intervalMin(this)).coerceAtLeast(0))
        swReminder.isChecked = Prefs.reminderEnabled(this)
        swStop.isChecked = Prefs.stopWhenReached(this)

        startMin = Prefs.startMin(this)
        endMin = Prefs.endMin(this)
        updateTimeButtons()
        btnStart.setOnClickListener { pickTime(startMin) { startMin = it; updateTimeButtons() } }
        btnEnd.setOnClickListener { pickTime(endMin) { endMin = it; updateTimeButtons() } }

        findViewById<Button>(R.id.btnSave).setOnClickListener { save() }
        findViewById<Button>(R.id.btnTest).setOnClickListener { testNotification() }
        findViewById<Button>(R.id.btnAppSettings).setOnClickListener {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            )
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun pickTime(initial: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(this, { _, h, m -> onPicked(h * 60 + m) }, initial / 60, initial % 60, true).show()
    }

    private fun updateTimeButtons() {
        btnStart.text = "开始 " + DateUtil.hm(startMin)
        btnEnd.text = "结束 " + DateUtil.hm(endMin)
    }

    private fun testNotification() {
        if (!Notifier.canNotify(this)) {
            Toast.makeText(this, "通知权限未开启，请在系统应用设置中允许通知", Toast.LENGTH_LONG).show()
            return
        }
        val s = DateUtil.startOfDay(System.currentTimeMillis())
        val total = DrinkDb.get(this).total(s, DateUtil.addDays(s, 1))
        Notifier.show(this, total, Prefs.goal(this))
    }

    private fun save() {
        val goal = etGoal.text.toString().trim().toIntOrNull()
        if (goal == null || goal < 500 || goal > 6000) {
            etGoal.error = "请输入 500–6000 之间的数值"
            return
        }
        if (startMin >= endMin) {
            Toast.makeText(this, "提醒结束时间需晚于开始时间", Toast.LENGTH_SHORT).show()
            return
        }
        Prefs.save(
            this, goal, swReminder.isChecked, intervals[spInterval.selectedItemPosition],
            startMin, endMin, swStop.isChecked
        )
        DrinkDb.get(this).saveGoal(DateUtil.dayKey(System.currentTimeMillis()), goal)
        ReminderScheduler.schedule(this)
        Toast.makeText(this, "已保存", Toast.LENGTH_SHORT).show()
        finish()
    }
}
