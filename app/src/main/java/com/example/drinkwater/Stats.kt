package com.example.drinkwater

import android.content.Context

object Stats {
    val CUPS = intArrayOf(200, 250, 350, 550)

    enum class Mode { DAY, WEEK, MONTH }

    class Row(
        val label: String,
        val shortLabel: String,
        val counts: IntArray,   // 各容量杯次数
        val total: Int,         // 合计 ml
        val days: Int,          // 参与统计的天数
        val reachedDays: Int,   // 达标天数
        val goal: Int           // 仅“每日”模式使用：当天目标
    ) {
        val average: Int get() = if (days > 0) total / days else 0
    }

    private class Period(val label: String, val short: String, val start: Long, val end: Long)

    /** 返回按时间从旧到新排列的统计行 */
    fun build(ctx: Context, mode: Mode): List<Row> {
        val db = DrinkDb.get(ctx)
        val now = System.currentTimeMillis()
        val today = DateUtil.startOfDay(now)
        val tomorrow = DateUtil.addDays(today, 1)
        val currentGoal = Prefs.goal(ctx)
        val goals = db.goals()
        val first = db.firstTs()?.let { DateUtil.startOfDay(it) } ?: tomorrow

        val periods = ArrayList<Period>()
        when (mode) {
            Mode.DAY -> for (i in 13 downTo 0) {
                val s = DateUtil.addDays(today, -i)
                periods.add(Period(DateUtil.fmt("MM-dd E", s), DateUtil.fmt("d", s), s, DateUtil.addDays(s, 1)))
            }
            Mode.WEEK -> {
                val w0 = DateUtil.startOfWeek(today)
                for (i in 7 downTo 0) {
                    val s = DateUtil.addDays(w0, -7 * i)
                    val label = DateUtil.fmt("MM/dd", s) + "-" + DateUtil.fmt("MM/dd", DateUtil.addDays(s, 6))
                    periods.add(Period(label, DateUtil.fmt("M/d", s), s, DateUtil.addDays(s, 7)))
                }
            }
            Mode.MONTH -> {
                val m0 = DateUtil.startOfMonth(today)
                for (i in 5 downTo 0) {
                    val s = DateUtil.addMonths(m0, -i)
                    periods.add(Period(DateUtil.fmt("yyyy-MM", s), DateUtil.fmt("M月", s), s, DateUtil.addMonths(s, 1)))
                }
            }
        }

        // 按天汇总：前 4 位为各杯次数，最后一位为当天合计 ml
        val daily = HashMap<String, IntArray>()
        for (d in db.records(periods.first().start, tomorrow)) {
            val arr = daily.getOrPut(DateUtil.dayKey(d.ts)) { IntArray(CUPS.size + 1) }
            val idx = CUPS.indexOf(d.ml)
            if (idx >= 0) arr[idx]++
            arr[CUPS.size] += d.ml
        }

        return periods.map { p ->
            val counts = IntArray(CUPS.size)
            var total = 0
            var days = 0
            var reached = 0
            var d = maxOf(p.start, first)
            val end = minOf(p.end, tomorrow)
            while (d < end) {
                val key = DateUtil.dayKey(d)
                val arr = daily[key]
                val dayTotal = arr?.get(CUPS.size) ?: 0
                if (arr != null) for (i in CUPS.indices) counts[i] += arr[i]
                total += dayTotal
                days++
                if (dayTotal >= (goals[key] ?: currentGoal)) reached++
                d = DateUtil.addDays(d, 1)
            }
            Row(p.label, p.short, counts, total, days, reached, goals[DateUtil.dayKey(p.start)] ?: currentGoal)
        }
    }
}
