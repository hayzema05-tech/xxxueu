package com.exteragram.messenger.preferences

import android.content.Context
import org.telegram.ui.ActionBar.XavierPalette
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.UItem
import kotlin.math.roundToInt

/** Read the studio values on each adapter refresh, including return from the editor. */
internal class XavierCards(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("xaviergram_interface_studio", Context.MODE_PRIVATE)
    private val style = prefs.getInt("style", 0).coerceIn(0, 3)
    private val surface = prefs.getInt("surface", 2)
    private val badge = prefs.getInt("badge", 0)
    private val animated = prefs.getBoolean("animations", true)
    private val pad = listOf(10, 14, 18).getOrElse(prefs.getInt("density", 1)) { 14 }
    private val radius = XavierPalette.corner(style, prefs.getInt("corner", 1).coerceIn(0, 3))
    private val paper = Theme.getColor(Theme.key_windowBackgroundWhite)
    private val ink = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText)
    private val accent = XavierPalette.accentColor(prefs.getInt("accent", 1).coerceIn(0, 6))

    private fun px(n: Int) = (ctx.resources.displayMetrics.density * n).roundToInt()
    private fun shape(fill: Int, corner: Int, border: Boolean) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = px(corner).toFloat()
        if (border) setStroke(px(1), ColorUtils.setAlphaComponent(accent, 45))
    }

    fun rows(items: List<UItem>, open: (UItem, View) -> Unit): List<View> {
        val fill = if (XavierPalette.active) XavierPalette.cardColor(style)
            else ColorUtils.blendARGB(paper, accent, .055f)
        val group = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            clipToOutline = true
            background = shape(if (surface == 3) ColorUtils.setAlphaComponent(fill, 175) else fill,
                radius, surface == 2)
            if (surface == 1) elevation = px(2).toFloat()
        }
        items.forEachIndexed { index, item ->
            if (index > 0) group.addView(View(ctx).apply {
                setBackgroundColor(ColorUtils.setAlphaComponent(ink, 22))
            }, LinearLayout.LayoutParams(-1, 1).apply { marginStart = px(64) })
            val row = LinearLayout(ctx).apply {
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = px(54)
                setPadding(px(14), px(pad - 4), px(14), px(pad - 4))
                isFocusable = true
                if (animated) background = RippleDrawable(ColorStateList.valueOf(
                    ColorUtils.setAlphaComponent(accent, 48)), null, shape(Color.WHITE, 0, false))
                setOnClickListener { open(item, it) }
            }
            row.addView(ImageView(ctx).apply {
                setImageResource(item.iconResId)
                val inset = px(6)
                setPadding(inset, inset, inset, inset)
                if (badge != 3) background = shape(when (badge) {
                    0 -> accent
                    1 -> Color.TRANSPARENT
                    else -> ColorUtils.setAlphaComponent(accent, 42)
                }, if (style == 3) 8 else 12, badge == 1)
                setColorFilter(if (badge != 0) ink else if (ColorUtils.calculateLuminance(accent) > .34)
                    Color.BLACK else Color.WHITE)
            }, LinearLayout.LayoutParams(px(34), px(34)))
            val labels = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(ctx).apply {
                    text = item.text
                    setTextColor(ink)
                    textSize = 16f
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                })
                if (!item.subtext.isNullOrEmpty()) addView(TextView(ctx).apply {
                    text = item.subtext
                    setTextColor(ColorUtils.blendARGB(ink, fill, .26f))
                    textSize = 13f
                })
            }
            row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = px(14) })
            group.addView(row, LinearLayout.LayoutParams(-1, -2))
        }
        return listOf(LinearLayout(ctx).apply {
            setPadding(px(12), px(3), px(12), px(8))
            addView(group, LinearLayout.LayoutParams(-1, -2))
        })
    }
}
