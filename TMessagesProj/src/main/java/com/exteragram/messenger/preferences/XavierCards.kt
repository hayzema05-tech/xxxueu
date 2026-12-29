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
import com.exteragram.messenger.preferences.MainPreferencesActivity.PreferenceItem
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

    private fun hint(id: Int): String = when (id) {
        PreferenceItem.GENERAL_CATEGORY.id -> "Перевод, файлы и профиль"
        PreferenceItem.CHATS_CATEGORY.id -> "Жесты, сообщения и AI"
        PreferenceItem.APPEARANCE_CATEGORY.id -> "Стили, иконки и навигация"
        PreferenceItem.OTHER_CATEGORY.id -> "Экспорт и сброс настроек"
        PreferenceItem.PLUGINS_CATEGORY.id -> "Модули и расширения"
        PreferenceItem.PET.id -> "Погладить и покормить"
        PreferenceItem.RUN.id -> "Серии и рекорды"
        PreferenceItem.TASK.id -> "Опыт и награды"
        PreferenceItem.LIVE.id -> "Активные диалоги"
        PreferenceItem.GHOST.id -> "Режим призрака"
        PreferenceItem.LOG.id -> "Удалённые и изменения"
        PreferenceItem.MORE.id -> "Галочки, язык и данные"
        PreferenceItem.SERVER.id -> "Требуется релиз"
        else -> "Снег и гирлянда"
    }

    private fun tile(item: UItem, open: (UItem, View) -> Unit): View = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(px(pad), px(pad), px(pad), px(pad))
        val tint = when (style) { 1 -> .16f; 2 -> .09f; 3 -> .02f; else -> .065f }
        val fill = if (XavierPalette.active) XavierPalette.cardColor(style) else ColorUtils.blendARGB(paper, accent, tint)
        val bg = shape(ColorUtils.setAlphaComponent(fill, when {
            surface == 3 -> 150
            style == 2 -> 200
            else -> 255
        }), radius, surface == 2 || style == 2)
        background = if (animated) RippleDrawable(ColorStateList.valueOf(
            ColorUtils.setAlphaComponent(accent, 50)), bg, null) else bg
        if (surface == 1) elevation = px(2).toFloat()
        isFocusable = true
        setOnClickListener { open(item, it) }
        val icon = ImageView(ctx).apply {
            setImageResource(item.iconResId)
            val s = px(7)
            setPadding(s, s, s, s)
            if (badge != 3) background = shape(when (badge) {
                0 -> accent
                1 -> Color.TRANSPARENT
                else -> ColorUtils.setAlphaComponent(accent, 42)
            }, if (style == 3) 8 else 18, badge == 1)
            setColorFilter(if (badge != 0) ink else if (ColorUtils.calculateLuminance(accent) > .34) Color.BLACK else Color.WHITE)
        }
        addView(icon, LinearLayout.LayoutParams(px(36), px(36)))
        addView(TextView(ctx).apply {
            text = item.text
            setTextColor(ink)
            textSize = 16f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(0, px(8), 0, px(2))
        })
        if (xavierRussian) addView(TextView(ctx).apply {
            text = hint(item.id)
            setTextColor(ColorUtils.blendARGB(ink, paper, .28f))
            textSize = 13f
        })
    }

    fun rows(items: List<UItem>, open: (UItem, View) -> Unit): List<View> {
        val config = ctx.resources.configuration
        val columns = if (config.screenWidthDp < 340 || config.fontScale > 1.25f) 1 else 2
        return items.chunked(columns).map { group ->
            LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(px(10), px(4), px(10), px(4))
                group.forEach { entry ->
                    addView(tile(entry, open), LinearLayout.LayoutParams(0, -1, 1f).apply {
                        setMargins(px(4), 0, px(4), 0)
                    })
                }
            }
        }
    }
}
