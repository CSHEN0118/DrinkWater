package com.example.drinkwater

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import java.util.Locale

/** 简单柱状图：达到目标的柱子为深蓝，其余为浅蓝，橙色虚线为目标 */
class BarChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var values: IntArray = IntArray(0)
    private var labels: List<String> = emptyList()
    private var goal = 0
    private val density = resources.displayMetrics.density
    private val rect = RectF()

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#90CAF9") }
    private val okPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E88E5") }
    private val goalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF7043")
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
        pathEffect = DashPathEffect(floatArrayOf(6f * density, 4f * density), 0f)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#607D8B")
        textSize = 10f * density
        textAlign = Paint.Align.CENTER
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#263238")
        textSize = 9f * density
        textAlign = Paint.Align.CENTER
    }
    private val goalTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF7043")
        textSize = 10f * density
        textAlign = Paint.Align.RIGHT
    }

    fun setData(values: IntArray, labels: List<String>, goal: Int) {
        this.values = values
        this.labels = labels
        this.goal = goal
        invalidate()
    }

    private fun short(v: Int): String =
        if (v >= 1000) String.format(Locale.US, "%.1fL", v / 1000f) else v.toString()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.isEmpty()) return
        val top = 22f * density
        val bottom = height - 20f * density
        val left = 6f * density
        val right = width - 6f * density
        val maxV = maxOf(values.maxOrNull() ?: 0, goal, 1) * 1.1f
        val slot = (right - left) / values.size
        val bw = slot * 0.6f

        for (i in values.indices) {
            val v = values[i]
            val cx = left + slot * (i + 0.5f)
            val h = (bottom - top) * v / maxV
            if (v > 0) {
                rect.set(cx - bw / 2, bottom - h, cx + bw / 2, bottom)
                canvas.drawRoundRect(rect, 3f * density, 3f * density,
                    if (goal > 0 && v >= goal) okPaint else barPaint)
                canvas.drawText(short(v), cx, bottom - h - 3f * density, valuePaint)
            }
            if (i < labels.size) canvas.drawText(labels[i], cx, height - 5f * density, labelPaint)
        }
        if (goal > 0) {
            val y = bottom - (bottom - top) * goal / maxV
            canvas.drawLine(left, y, right, y, goalPaint)
            canvas.drawText("目标 $goal", right, y - 4f * density, goalTextPaint)
        }
    }
}
