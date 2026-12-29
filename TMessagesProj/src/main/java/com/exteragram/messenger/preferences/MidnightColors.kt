package com.exteragram.messenger.preferences

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.ActionBar.XavierPalette
import org.telegram.ui.ActionBar.INavigationLayout.REBUILD_FLAG_REBUILD_LAST
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import kotlin.math.roundToInt

class MidnightColors : BasePreferencesActivity() {
    private val labels = listOf("Мои сообщения", "Сообщения собеседника", "Текст моих сообщений",
        "Текст собеседника", "Ссылки", "Отправка и микрофон", "Счётчики", "Имена в списке чатов",
        "Текст в списке чатов", "Фон чата", "Фон приложения")
    private val tones = listOf("FFFFFF","101522","26334B","916DFF","BC9FFF","5EBBFF","3C76DF","55DACC",
        "8BE17D","FADD62","FF995E","FF667E","E487CC","0A182F","101F34","274B74","243154","143E42","402441")
    private val prefs by lazy { context.getSharedPreferences("xaviergram_interface_studio", Context.MODE_PRIVATE) }
    private val colors by lazy { IntArray(labels.size) { prefs.getInt("palette_" + it, 0) } }
    private fun px(i: Int) = (context.resources.displayMetrics.density * i).roundToInt()
    override fun getTitle() = "Палитра Midnight"

    private fun strip(index: Int): View {
        val line = LinearLayout(context).apply { setPadding(px(10), 0, px(10), 0) }
        val values = listOf(0) + tones.map { Color.parseColor("#" + it) }
        values.forEachIndexed { pos, color ->
            val chip = TextView(context).apply {
                gravity = android.view.Gravity.CENTER
                textSize = 12f
                text = if (pos == 0) "Авто" else ""
                contentDescription = if (pos == 0) "Авто" else "#" + tones[pos - 1]
                setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
                isSelected = colors[index] == color
                background = GradientDrawable().apply {
                    cornerRadius = px(20).toFloat()
                    setColor(if (pos == 0) Theme.getColor(Theme.key_windowBackgroundWhite) else color)
                    if (colors[index] == color) setStroke(px(3), if (color == Color.WHITE) Color.BLUE else 0xff93c5ff.toInt())
                }
                setOnClickListener {
                    colors[index] = color
                    val scroll = line.parent as HorizontalScrollView
                    val x = scroll.scrollX
                    val replacement = (strip(index) as HorizontalScrollView)
                    val next = replacement.getChildAt(0)
                    replacement.removeAllViews()
                    scroll.removeAllViews()
                    scroll.addView(next)
                    scroll.post { scroll.scrollTo(x, 0) }
                }
            }
            line.addView(chip, LinearLayout.LayoutParams(px(if (pos == 0) 62 else 40), px(40)).apply { setMargins(px(4), px(4), px(4), px(4)) })
        }
        return HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false; addView(line) }
    }

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asShadow("Выберите цвета. «Авто» возвращает цвет текущего стиля. Для фона выбирайте оттенок, контрастный тексту."))
        labels.forEachIndexed { i, title ->
            items.add(UItem.asHeader(title))
            items.add(UItem.asCustomShadow(strip(i), 48))
        }
        items.add(uButton(1, if (XavierPalette.active) "Применить" else "Включить Midnight и применить", accent = true, searchable = false))
        items.add(uButton(2, "Сбросить все цвета", searchable = false))
        items.add(uButton(3, "Отмена", searchable = false))
        items.add(UItem.asShadow())
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        when (item.id) {
            1 -> {
                val editor = prefs.edit()
                colors.forEachIndexed { i, value -> editor.putInt("palette_" + i, value) }
                editor.apply()
                if (XavierPalette.active) Theme.refreshThemeColors()
                else Theme.applyTheme(Theme.getTheme("Dark Blue"), true, false)
                parentLayout.rebuildFragments(REBUILD_FLAG_REBUILD_LAST)
            }
            2 -> { colors.fill(0); listView.adapter.update(false) }
            3 -> finishFragment()
        }
    }
}
