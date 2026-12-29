/*
 * Xaviergram Interface Studio.
 * The selected design profile and its customization values are persisted locally.
 * Copyright notices and upstream license terms remain in the repository.
 */
package com.exteragram.messenger.preferences

import android.content.Context
import android.view.View
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.ActionBar.INavigationLayout.REBUILD_FLAG_REBUILD_LAST
import com.exteragram.messenger.preferences.BasePreferencesActivity
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.util.ArrayList

class InterfaceStudioActivity : BasePreferencesActivity() {

    private enum class Item {
        STYLE, ACCENT, CORNER, DENSITY, BADGE, CARD_SURFACE, ANIMATION, RESET
    }

    private val prefs by lazy {
        context.getSharedPreferences("xaviergram_interface_studio", Context.MODE_PRIVATE)
    }

    private val styles = arrayOf("Xavier Cards", "Material 3", "Glass", "Fluent")
    private val accents = arrayOf("Фиолетовый", "Синий", "Бирюзовый", "Зелёный", "Оранжевый", "Розовый", "Монохромный")
    private val corners = arrayOf("Компактные", "Средние", "Большие", "Максимально скруглённые")
    private val densities = arrayOf("Компактная", "Стандартная", "Свободная")
    private val badges = arrayOf("Заливка", "Контур", "Мягкая плашка", "Минималистичные")
    private val surfaces = arrayOf("Плоские", "Приподнятые", "С границей", "Полупрозрачные")

    override fun getTitle(): String = "Дизайн Xaviergram"

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader("Тип интерфейса"))
        items.add(button(Item.STYLE, "Стиль интерфейса", styles[selected(Item.STYLE, 0)], "Выбери одну из четырёх визуальных систем"))
        items.add(UItem.asShadow("Выбор стиля включает тёмно-синюю тему Xaviergram. Вернуться к другой теме можно в настройках чатов."))

        items.add(UItem.asHeader("Цветовая система"))
        items.add(button(Item.ACCENT, "Акцентный цвет", accents[selected(Item.ACCENT, 1)]))
        items.add(UItem.asShadow("Цвет применяется к активным элементам, выделениям и бейджам."))

        items.add(UItem.asHeader("Карточки и панели"))
        items.add(button(Item.CORNER, "Скругление углов", corners[selected(Item.CORNER, 1)]))
        items.add(button(Item.DENSITY, "Плотность интерфейса", densities[selected(Item.DENSITY, 1)]))
        items.add(button(Item.CARD_SURFACE, "Поверхность карточек", surfaces[selected(Item.CARD_SURFACE, 2)]))

        items.add(UItem.asHeader("Бейджи"))
        items.add(button(Item.BADGE, "Стиль бейджей", badges[selected(Item.BADGE, 0)]))
        items.add(UItem.asShadow("Оформление значков на карточках настроек."))

        items.add(UItem.asHeader("Анимации"))
        items.add(button(Item.ANIMATION, "Отклик карточек при нажатии", if (prefs.getBoolean("animations", true)) "Включены" else "Выключены"))
        items.add(UItem.asShadow())
        items.add(button(Item.RESET, "Сбросить настройки студии", "По умолчанию"))
    }

    private fun selected(item: Item, default: Int): Int =
        prefs.getInt(key(item), default).coerceIn(0, options(item).lastIndex)

    private fun key(item: Item): String = when (item) {
        Item.STYLE -> "style"
        Item.ACCENT -> "accent"
        Item.CORNER -> "corner"
        Item.DENSITY -> "density"
        Item.BADGE -> "badge"
        Item.CARD_SURFACE -> "surface"
        else -> item.name.lowercase()
    }

    private fun options(item: Item): Array<String> = when (item) {
        Item.STYLE -> styles
        Item.ACCENT -> accents
        Item.CORNER -> corners
        Item.DENSITY -> densities
        Item.BADGE -> badges
        Item.CARD_SURFACE -> surfaces
        Item.ANIMATION -> arrayOf("Включены", "Выключены")
        else -> arrayOf("По умолчанию")
    }

    private fun button(item: Item, title: String, value: String, subtitle: String? = null): UItem =
        if (subtitle == null) uButton(item, title, value = value, linkAlias = "studio" + item.name.lowercase())
        else uButton(item, title, value = value, subtext = subtitle, linkAlias = "studio" + item.name.lowercase())

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id <= 0 || item.id > Item.entries.size) return
        val selectedItem = Item.entries[item.id - 1]
        when (selectedItem) {
            Item.RESET -> {
                prefs.edit().clear().apply()
                applyStudio()
            }
            Item.ANIMATION -> {
                prefs.edit().putBoolean("animations", !prefs.getBoolean("animations", true)).apply()
                applyStudio()
            }
            else -> {
                val values = options(selectedItem)
                showListDialog(item, values, item.text.toString(), selected(selectedItem, defaultFor(selectedItem))) { index ->
                    prefs.edit().putInt(key(selectedItem), index).apply()
                    applyStudio()
                }
            }
        }
    }

    private fun applyStudio() {
        if (org.telegram.ui.ActionBar.XavierPalette.active) {
            Theme.refreshThemeColors()
        } else {
            Theme.applyTheme(Theme.getTheme("Dark Blue"), true, false)
        }
        parentLayout.rebuildFragments(REBUILD_FLAG_REBUILD_LAST)
    }

    private fun defaultFor(item: Item): Int = when (item) {
        Item.ACCENT, Item.CORNER, Item.DENSITY -> 1
        Item.CARD_SURFACE -> 2
        else -> 0
    }
}
