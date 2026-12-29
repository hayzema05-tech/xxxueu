/*
 * Xaviergram Interface Studio.
 * The selected design profile and its customization values are persisted locally.
 * Copyright notices and upstream license terms remain in the repository.
 */
package com.exteragram.messenger.preferences

import android.content.Context
import android.view.View
import com.exteragram.messenger.config.getMode
import com.exteragram.messenger.config.setMode
import com.exteragram.messenger.drawer.ensureSettingsVisibility
import com.exteragram.messenger.preferences as exteraPreferences
import com.exteragram.messenger.removeMessageTail
import org.telegram.messenger.MessagesController
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.SharedConfig
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.ActionBar.XavierPalette
import org.telegram.ui.ActionBar.INavigationLayout.REBUILD_FLAG_REBUILD_LAST
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.util.ArrayList

class InterfaceStudioActivity : BasePreferencesActivity() {
    // Keep the original ordinals and aliases for existing links.
    private enum class Item {
        STYLE, ACCENT, CORNER, DENSITY, BADGE, CARD_SURFACE, ANIMATION, RESET,
        BUBBLE, NAV, TAIL, EXTRA, APPLY, CANCEL, PALETTE
    }

    private val prefs by lazy {
        context.getSharedPreferences("xaviergram_interface_studio", Context.MODE_PRIVATE)
    }

    private val styles = arrayOf("Xavier Midnight", "Material 3", "Glass", "Fluent")
    private val accents = arrayOf("Фиолетовый", "Синий", "Бирюзовый", "Зелёный", "Оранжевый", "Розовый", "Монохромный")
    private val corners = arrayOf("Компактные", "Средние", "Большие", "Максимально скруглённые")
    private val densities = arrayOf("Компактная", "Стандартная", "Свободная")
    private val badges = arrayOf("Заливка", "Контур", "Мягкая плашка", "Минималистичные")
    private val surfaces = arrayOf("Плоские", "Приподнятые", "С границей", "Полупрозрачные")

    override fun getTitle(): String = "Дизайн Xaviergram"

    private var imported: StudioDraft? = null

    internal fun previewCode(data: StudioDraft): InterfaceStudioActivity {
        imported = data
        return this
    }

    private val draft by lazy {
        imported ?: StudioDraft(
            style = prefs.getInt("style", 0).coerceIn(0, 3),
            accent = prefs.getInt("accent", 1).coerceIn(0, 6),
            corner = prefs.getInt("corner", 1).coerceIn(0, 3),
            density = prefs.getInt("density", 1).coerceIn(0, 2),
            badge = prefs.getInt("badge", 0).coerceIn(0, 3),
            surface = prefs.getInt("surface", 2).coerceIn(0, 3),
            motion = prefs.getBoolean("animations", true),
            bubble = SharedConfig.bubbleRadius, nav = getMode(), tails = !removeMessageTail
        )
    }
    private var advanced = false
    private var sample: StudioPreview? = null
    private var resetRequested = false
    private val navLabels = arrayOf("Обычная", "Скрытая", "Плавающая")

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        val preview = sample?.takeIf { it.context === context } ?: StudioPreview(context, draft).also { sample = it }
        preview.invalidate()
        items.add(UItem.asCustomShadow(preview, 242))
        fun row(id: Item, title: String, value: String) {
            items.add(uButton(id, title, value = value, linkAlias = "studio" + id.name.lowercase()))
        }
        row(Item.ACCENT, "Акцент", accents[draft.accent])
        row(Item.DENSITY, "Плотность", densities[draft.density])
        row(Item.BUBBLE, "Радиус облачков", "${draft.bubble} dp")
        row(Item.NAV, "Навигация", navLabels[draft.nav])
        items.add(uButton(Item.PALETTE, "Палитра элементов", linkAlias = "xavierPalette"))
        row(Item.EXTRA, "Дополнительно", if (advanced) "Свернуть" else "Раскрыть")
        if (advanced) {
            row(Item.STYLE, "Стиль", styles[draft.style])
            row(Item.CORNER, "Углы карточек", corners[draft.corner])
            row(Item.BADGE, "Значки", badges[draft.badge])
            row(Item.CARD_SURFACE, "Поверхность", surfaces[draft.surface])
            items.add(uCheck(Item.TAIL, "Хвостики сообщений", draft.tails))
            items.add(uCheck(Item.ANIMATION, "Отклик карточек", draft.motion, linkAlias = "studioanimation"))
        }
        items.add(UItem.asShadow(if (XavierPalette.active) "Изменения видны только в примере до применения."
            else "При применении текущую тему заменит Xavier Midnight."))
        items.add(uButton(Item.APPLY, if (XavierPalette.active) "Применить" else "Перейти на Xavier Midnight", accent = true))
        items.add(uButton(Item.CANCEL, "Отмена"))
        items.add(uButton(Item.RESET, "Сбросить", linkAlias = "studioreset"))
        items.add(UItem.asShadow())
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        fun choose(values: Array<String>, index: Int, change: (Int) -> Unit) {
            showListDialog(item, values, item.text.toString(), index) { change(it); sample?.invalidate() }
        }
        when (Item.entries.getOrNull(item.id - 1)) {
            Item.STYLE -> choose(styles, draft.style) { draft.style = it }
            Item.ACCENT -> choose(accents, draft.accent) { draft.accent = it }
            Item.CORNER -> choose(corners, draft.corner) { draft.corner = it }
            Item.DENSITY -> choose(densities, draft.density) { draft.density = it }
            Item.BADGE -> choose(badges, draft.badge) { draft.badge = it }
            Item.CARD_SURFACE -> choose(surfaces, draft.surface) { draft.surface = it }
            Item.BUBBLE -> choose(arrayOf("12 dp", "18 dp"), listOf(12, 18).indexOf(draft.bubble)) {
                draft.bubble = if (it == 0) 12 else 18
            }
            Item.NAV -> choose(navLabels, draft.nav) { draft.nav = it }
            Item.PALETTE -> presentFragment(MidnightColors())
            Item.CANCEL -> finishFragment()
            Item.APPLY -> saveDraft()
            null -> return
            else -> {
                when (Item.entries[item.id - 1]) {
                    Item.RESET -> { draft.reset(); resetRequested = true }
                    Item.EXTRA -> advanced = !advanced
                    Item.ANIMATION -> draft.motion = !draft.motion
                    Item.TAIL -> draft.tails = !draft.tails
                    else -> return
                }
                listView.adapter.update(false)
            }
        }
    }

    private fun saveDraft() {
        val oldDensity = prefs.getInt("density", 1)
        prefs.edit().putInt("style", draft.style).putInt("accent", draft.accent)
            .putInt("corner", draft.corner).putInt("density", draft.density)
            .putInt("badge", draft.badge).putInt("surface", draft.surface)
            .putBoolean("animations", draft.motion).apply()
        if (SharedConfig.bubbleRadius != draft.bubble) {
            SharedConfig.bubbleRadius = draft.bubble
            MessagesController.getGlobalMainSettings().edit().putInt("bubbleRadius", draft.bubble).apply()
        }
        if (oldDensity != draft.density || resetRequested || imported != null) {
            SharedConfig.setUseThreeLinesLayout(draft.density != 0)
        }
        removeMessageTail = !draft.tails
        if (draft.nav != getMode()) {
            exteraPreferences.edit().putInt("bottomNavigationBarMode", draft.nav).apply()
            setMode(draft.nav)
            ensureSettingsVisibility()
            notificationCenter.postNotificationName(NotificationCenter.mainUserInfoChanged)
        }
        if (XavierPalette.active) Theme.refreshThemeColors()
        else Theme.applyTheme(Theme.getTheme("Dark Blue"), true, false)
        resetRequested = false
        parentLayout.rebuildFragments(REBUILD_FLAG_REBUILD_LAST)
    }
}
