package com.exteragram.messenger.preferences

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.text.TextPaint
import android.text.TextUtils
import android.view.View
import org.telegram.ui.ActionBar.XavierPalette as Palette

internal class StudioDraft(
    var style: Int, var accent: Int, var corner: Int, var density: Int,
    var badge: Int, var surface: Int, var motion: Boolean,
    var bubble: Int, var nav: Int, var tails: Boolean
) {
    fun reset() {
        style = 0; accent = 1; corner = 1; density = 1
        badge = 0; surface = 2; motion = true
        bubble = 18; nav = 2; tails = false
    }
}

/** Synthetic data only. No conversations are fetched or cached by this view. */
internal class StudioPreview(context: Context, private val state: StudioDraft) : View(context) {
    private val ink = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val tail = Path()
    init { contentDescription = "Пример списка чатов, сообщений и нижней панели" }

    override fun onDraw(c: Canvas) {
        val scale = resources.displayMetrics.density
        val w = width / scale
        val fg = Palette.TEXT
        val muted = Palette.SECONDARY
        val base = Palette.background(state.style)
        val accent = Palette.accentColor(state.accent)
        val card = Palette.cardColor(state.style)
        val panel = Palette.panelColor(state.style)
        val radius = Palette.corner(state.style, state.corner).toFloat()
        val gap = Palette.spacing(state.density).toFloat()
        c.save()
        c.scale(scale, scale)
        fun box(x: Float, y: Float, right: Float, bottom: Float, r: Float, color: Int) {
            ink.color = color
            c.drawRoundRect(x, y, right, bottom, r, r, ink)
        }
        fun label(s: String, x: Float, y: Float, limit: Float, size: Float, color: Int, bold: Boolean = false) {
            ink.color = color
            ink.isFakeBoldText = bold
            ink.textSize = size * resources.configuration.fontScale.coerceIn(.9f, 1.3f)
            val str = TextUtils.ellipsize(s, ink, limit.coerceAtLeast(1f), TextUtils.TruncateAt.END)
            c.drawText(str.toString(), x, y, ink)
        }
        box(0f, 0f, w, 242f, 20f, base)
        for (i in 0..1) {
            val y = 6f + i * 49f
            if (state.surface == 1) box(12f, y + gap + 2, w - 12, y + 51 - gap, radius, 0x66000000)
            val fill = if (state.surface == 3) androidx.core.graphics.ColorUtils.setAlphaComponent(card, 150) else card
            box(12f, y + gap, w - 12, y + 49 - gap, radius, fill)
            if (state.surface == 2) {
                ink.style = Paint.Style.STROKE
                ink.strokeWidth = 1f
                box(12f, y + gap, w - 12, y + 49 - gap, radius, androidx.core.graphics.ColorUtils.setAlphaComponent(accent, 45))
                ink.style = Paint.Style.FILL
            }
            box(20f, y + 9, 51f, y + 40, if (state.badge == 3) 8f else 16f, if (i == 0) accent else muted)
            label(if (i == 0) "М" else "А", 30f, y + 29, 20f, 12f, base, true)
            label(if (i == 0) "Мастерская дизайна" else "Аня", 59f, y + 20, w - 134, 12f, fg, true)
            label(if (i == 0) "Макет уже готов" else "До завтра!", 59f, y + 36, w - 130, 10f, muted)
            label(if (i == 0) "19:42" else "18:20", w - 60, y + 18, 43f, 10f, muted)
            if (i == 0) {
                box(w - 61, y + 22, w - 20, y + 39, 9f, accent)
                label("999+", w - 56, y + 35, 35f, 10f, base, true)
            }
        }
        for (i in 0..1) {
            val y = 109f + i * 39f
            val x = if (i == 0) 14f else w * .36f
            val end = if (i == 0) w * .64f else w - 14
            val color = if (i == 0) panel else Palette.OUTGOING
            box(x, y, end, y + 36, state.bubble.toFloat(), color)
            if (state.tails) {
                val edge = if (i == 0) x else end
                val sign = if (i == 0) 1f else -1f
                tail.reset()
                tail.moveTo(edge + sign * 3, y + 19)
                tail.lineTo(edge - sign * 5, y + 36)
                tail.lineTo(edge + sign * 19, y + 35)
                tail.close()
                c.drawPath(tail, ink)
            }
            label(if (i == 0) "Встреча в шесть?" else "Да, буду!", x + 12, y + 23, end - x - 24, 12f, fg)
        }
        if (state.nav != 1) {
            val inset = if (state.nav == 2) 12f else 0f
            val step = (w - 2 * inset) / 3
            box(inset, 192f, w - inset, if (state.nav == 2) 234f else 242f, if (state.nav == 2) 21f else 0f, panel)
            box(inset + 3, 195f, inset + step, 231f, 18f, Palette.tabColor(accent))
            listOf("Чаты", "Звонки", "Профиль").forEachIndexed { i, text ->
                label(text, inset + step * i + 13, 218f, step - 20, 11f, if (i == 0) accent else muted, i == 0)
            }
        }
        c.restore()
    }
}
