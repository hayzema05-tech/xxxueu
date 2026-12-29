package com.exteragram.messenger.preferences

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.view.View
import android.widget.FrameLayout
import org.telegram.messenger.AndroidUtilities
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import kotlin.math.sin

private const val FILE = "xaviergram_effects"
private enum class Effect(val ru: String, val en: String, val choices: List<Int> = emptyList(), val initial: Int = 0) {
    SNOW("Снег на экранах", "Snowfall"),
    LIGHTS("Гирлянда", "Festive lights"),
    FPS("Частота кадров", "Frame rate", listOf(15, 30, 60, 90, 120, 144), 1),
    SPEED("Скорость снега", "Snow speed", listOf(50, 75, 100, 150, 200), 2),
    SIZE("Размер снежинок", "Snowflake size", listOf(50, 75, 100, 150, 200), 2),
    COUNT("Количество снежинок", "Snowflake count", listOf(20, 40, 60, 90, 120), 2),
    PALETTE("Цвет лампочек", "Light colors", listOf(0, 1, 2, 3)),
    MOTION("Анимация гирлянды", "Light animation", listOf(0, 1, 2)),
    EDGE("Положение", "Position", listOf(0, 1));

    fun index(p: SharedPreferences) = p.getInt(name, initial).coerceIn(0, choices.lastIndex)
    fun value(p: SharedPreferences) = choices[index(p)]
    fun enabled(p: SharedPreferences) = p.getBoolean(name, false)
}

internal val xavierRussian get() = org.telegram.messenger.LocaleController.getInstance().currentLocale?.language == "ru"

class XavierEffectsActivity : BasePreferencesActivity() {
    private val prefs by lazy { context.getSharedPreferences(FILE, Context.MODE_PRIVATE) }
    override fun getTitle() = if (xavierRussian) "Эффекты" else "Effects"

    private fun options(e: Effect) = e.choices.map {
        when (e) {
            Effect.PALETTE -> if (xavierRussian) listOf("Разноцветная", "Лёд", "Янтарь", "Сирень")[it] else listOf("Rainbow", "Ice", "Amber", "Lilac")[it]
            Effect.MOTION -> if (xavierRussian) listOf("Нет", "Мерцание", "Бегущие огни")[it] else listOf("Static", "Twinkle", "Chase")[it]
            Effect.EDGE -> if (xavierRussian) listOf("Сверху", "Снизу")[it] else listOf("Top", "Bottom")[it]
            Effect.FPS -> "$it FPS"
            Effect.COUNT -> it.toString()
            else -> "$it%"
        }
    }.toTypedArray()

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader(getTitle()))
        for (e in Effect.entries) {
            val label = if (xavierRussian) e.ru else e.en
            val alias = "xavierEffect" + e.name
            if (e.choices.isEmpty()) {
                items.add(uCheck(e, label, e.enabled(prefs), linkAlias = alias))
            } else {
                items.add(uButton(e, label, value = options(e)[e.index(prefs)], linkAlias = alias))
            }
        }
        items.add(UItem.asShadow(if (xavierRussian)
            "Эффекты видны в основном окне Xaviergram. Чем выше частота кадров, тем больше расход батареи."
            else "Effects appear in the main Xaviergram window. Higher frame rates use more battery."))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        val e = Effect.entries.getOrNull(item.id - 1) ?: return
        if (e.choices.isEmpty()) {
            toggleBooleanSettingAndRefresh(item) { prefs.edit().putBoolean(e.name, it).apply() }
        } else {
            showListDialog(item, options(e), item.text.toString(), e.index(prefs)) { index ->
                prefs.edit().putInt(e.name, index).apply()
                listView.adapter.update(true)
            }
        }
    }
}

/** A non-interactive sibling above the activity content. No timer when hidden or idle. */
class XavierEffects private constructor(ctx: Context) : View(ctx),
    SharedPreferences.OnSharedPreferenceChangeListener {
    companion object {
        @JvmStatic fun install(activity: android.app.Activity) {
            activity.addContentView(XavierEffects(activity), FrameLayout.LayoutParams(-1, -1))
        }
    }

    private val prefs = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val unit = resources.displayMetrics.density
    private val colors = intArrayOf(0xffd0abff.toInt(), 0xffffbf73.toInt(), 0xff83ddd9.toInt(), 0xffff89aa.toInt())
    private var snow = false
    private var palette = 0
    private var motion = 0
    private var edge = 0
    private var lights = false
    private var count = 0
    private var speed = 0f
    private var sizeFactor = 0f
    private var delay = 33L

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isClickable = false
        isFocusable = false
        visibility = GONE
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        prefs.registerOnSharedPreferenceChangeListener(this)
        refresh()
    }

    override fun onDetachedFromWindow() {
        prefs.unregisterOnSharedPreferenceChangeListener(this)
        super.onDetachedFromWindow()
    }

    override fun onSharedPreferenceChanged(p: SharedPreferences, key: String?) = refresh()

    private fun refresh() {
        snow = Effect.SNOW.enabled(prefs)
        lights = Effect.LIGHTS.enabled(prefs)
        palette = Effect.PALETTE.value(prefs)
        motion = Effect.MOTION.value(prefs)
        edge = Effect.EDGE.value(prefs)
        count = Effect.COUNT.value(prefs)
        speed = unit * Effect.SPEED.value(prefs) * .00048f
        sizeFactor = unit * Effect.SIZE.value(prefs) / 100f
        delay = 1000L / Effect.FPS.value(prefs)
        visibility = if (snow || lights) VISIBLE else GONE
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (width <= 0 || height <= 0) return
        if (lights) {
            val top = if (edge == 0) AndroidUtilities.statusBarHeight.toFloat() + 2 * unit else height - 28 * unit
            val clock = SystemClock.uptimeMillis()
            val bulbs = (width / (15 * unit)).toInt().coerceAtLeast(1)
            var lastY = top
            paint.strokeWidth = unit
            val step = width.toFloat() / bulbs
            for (i in 1..bulbs) {
                val y = top + unit * 5 * sin(Math.PI * (i % 10) / 10).toFloat()
                paint.color = 0x779591aa
                canvas.drawLine((i - 1) * step, lastY, i * step, y, paint)
                paint.color = when (palette) {
                    1 -> if (i % 2 == 0) 0xff84c5ff.toInt() else 0xffdeefff.toInt()
                    2 -> if (i % 2 == 0) 0xffffab56.toInt() else 0xffffe8ad.toInt()
                    3 -> if (i % 2 == 0) 0xffc0a6ff.toInt() else 0xffffa7cd.toInt()
                    else -> colors[i % colors.size]
                }
                paint.alpha = when (motion) {
                    1 -> (166 + 85 * sin(clock * .003 + i * 1.7)).toInt()
                    2 -> if ((i - clock / 160) % 5L == 0L) 255 else 92
                    else -> 255
                }
                canvas.drawCircle(i * step, y + unit, unit * 1.8f, paint)
                lastY = y
            }
        }
        if (windowVisibility != VISIBLE) return
        if (!snow) {
            if (lights && motion != 0) postInvalidateDelayed(50L)
            return
        }
        val time = SystemClock.uptimeMillis()
        for (i in 0 until count) {
            val depth = .55f + (i * 17 % 23) / 24f
            val x = width * ((i * 137 % 251) / 251f) + unit * 9 * sin(time * .00065 + i).toFloat()
            val y = ((time * speed.toDouble() * depth + i * 197.0 * unit) % height).toFloat()
            paint.color = if (i % 3 == 0) 0x99cfc4f9.toInt() else 0xbbffffff.toInt()
            canvas.drawCircle(x, y, sizeFactor * depth * 1.45f, paint)
        }
        postInvalidateDelayed(delay)
    }
}
