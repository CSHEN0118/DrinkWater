package com.example.drinkwater

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.tabs.TabLayout

class StatsActivity : AppCompatActivity() {

    private var mode = Stats.Mode.DAY
    private var rows: List<Stats.Row> = emptyList()
    private lateinit var chart: BarChartView
    private lateinit var table: TableLayout
    private lateinit var tvSummary: TextView
    private lateinit var tvChartTitle: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_stats)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        chart = findViewById(R.id.chart)
        table = findViewById(R.id.table)
        tvSummary = findViewById(R.id.tvSummary)
        tvChartTitle = findViewById(R.id.tvChartTitle)

        val tabs = findViewById<TabLayout>(R.id.tabs)
        for (t in listOf("每日", "每周", "每月")) tabs.addTab(tabs.newTab().setText(t))
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                mode = Stats.Mode.values()[tab.position]
                render()
            }

            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
        findViewById<Button>(R.id.btnExport).setOnClickListener { export() }
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun render() {
        rows = Stats.build(this, mode)
        val goal = Prefs.goal(this)
        val labels = rows.map { it.shortLabel }
        when (mode) {
            Stats.Mode.DAY -> {
                tvChartTitle.text = "近 14 天每日饮水量（ml），虚线为当前目标"
                chart.setData(rows.map { it.total }.toIntArray(), labels, goal)
            }
            Stats.Mode.WEEK -> {
                tvChartTitle.text = "近 8 周日均饮水量（ml），虚线为当前目标"
                chart.setData(rows.map { it.average }.toIntArray(), labels, goal)
            }
            Stats.Mode.MONTH -> {
                tvChartTitle.text = "近 6 个月日均饮水量（ml），虚线为当前目标"
                chart.setData(rows.map { it.average }.toIntArray(), labels, goal)
            }
        }

        val days = rows.sumOf { it.days }
        val total = rows.sumOf { it.total }
        val reached = rows.sumOf { it.reachedDays }
        val cups = IntArray(Stats.CUPS.size)
        for (r in rows) for (i in cups.indices) cups[i] += r.counts[i]
        val cupText = Stats.CUPS.indices.joinToString("，") { "${Stats.CUPS[it]}ml×${cups[it]}" }
        tvSummary.text = if (days == 0) {
            "该时段暂无数据"
        } else {
            "统计 $days 天：累计 $total ml，日均 ${total / days} ml，" +
                "达标 $reached 天（${reached * 100 / days}%）\n杯次：$cupText"
        }
        buildTable()
    }

    private fun headers(): List<String> {
        val cupHeaders = Stats.CUPS.map { "${it}ml杯" }
        return when (mode) {
            Stats.Mode.DAY -> listOf("日期") + cupHeaders + listOf("合计ml", "目标ml", "达标")
            Stats.Mode.WEEK -> listOf("周") + cupHeaders + listOf("合计ml", "日均ml", "达标天数")
            Stats.Mode.MONTH -> listOf("月份") + cupHeaders + listOf("合计ml", "日均ml", "达标天数")
        }
    }

    private fun cells(r: Stats.Row): List<String> {
        val base = listOf(r.label) + r.counts.map { it.toString() } + listOf(r.total.toString())
        return if (mode == Stats.Mode.DAY) {
            val flag = when {
                r.days == 0 -> "—"
                r.reachedDays > 0 -> "✔"
                else -> "✘"
            }
            base + listOf(r.goal.toString(), flag)
        } else {
            base + listOf(r.average.toString(), "${r.reachedDays}/${r.days}")
        }
    }

    private fun buildTable() {
        table.removeAllViews()
        table.addView(makeRow(headers(), true))
        for (r in rows.reversed()) table.addView(makeRow(cells(r), false))
    }

    private fun makeRow(values: List<String>, header: Boolean): TableRow {
        val row = TableRow(this)
        for (v in values) {
            val tv = TextView(this)
            tv.text = v
            tv.gravity = Gravity.CENTER
            tv.textSize = 13f
            tv.setPadding(dp(10), dp(8), dp(10), dp(8))
            tv.setBackgroundResource(if (header) R.drawable.cell_header else R.drawable.cell)
            if (header) tv.setTypeface(tv.typeface, Typeface.BOLD)
            row.addView(tv)
        }
        return row
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun export() {
        val sb = StringBuilder()
        sb.append(headers().joinToString(",")).append('\n')
        for (r in rows.reversed()) sb.append(cells(r).joinToString(",")).append('\n')
        val title = when (mode) {
            Stats.Mode.DAY -> "饮水统计-每日"
            Stats.Mode.WEEK -> "饮水统计-每周"
            Stats.Mode.MONTH -> "饮水统计-每月"
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, sb.toString())
        }
        startActivity(Intent.createChooser(send, "导出 $title"))
    }
}
