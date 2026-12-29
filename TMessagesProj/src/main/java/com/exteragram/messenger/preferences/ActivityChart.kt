package com.exteragram.messenger.preferences

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

internal class ActivityChart(ctx: Context, private val values: IntArray) : View(ctx) {
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private val unit = resources.displayMetrics.density
    private val peak = values.take(14).maxOrNull()?.coerceAtLeast(1) ?: 1
    init { contentDescription = values.take(14).reversed().joinToString() }
    override fun onMeasure(w: Int, h: Int) {
        setMeasuredDimension(MeasureSpec.getSize(w), resolveSize((140 * unit).toInt(), h))
    }
    override fun onDraw(canvas: Canvas) {
        val step = (width - 40 * unit) / 14
        val floor = height - 30 * unit
        for (i in 0..13) {
            val x = 20 * unit + step * i
            ink.color = if (i == 13) 0xff428ffd.toInt() else 0xff85add9.toInt()
            val bar = (values[13-i].toFloat() / peak * (floor - 12 * unit)).coerceAtLeast(2 * unit)
            canvas.drawRoundRect(x, floor - bar, x + .64f * step, floor, 4 * unit, 4 * unit, ink)
        }
        ink.textSize = 11 * unit
        canvas.drawText("13 дней назад", 20 * unit, height - 9 * unit, ink)
        canvas.drawText("Сегодня", width - 72 * unit, height - 9 * unit, ink)
    }
}
