/*
 * Xaviergram tools hub.
 * Existing feature screens are reused; new tools can be added here without changing navigation.
 */
package com.exteragram.messenger.preferences

import android.view.View
import com.exteragram.messenger.ai.ui.activities.AiPreferencesActivity
import com.exteragram.messenger.appicons.ui.AppIconsActivity
import com.exteragram.messenger.plugins.PluginsController
import com.exteragram.messenger.plugins.ui.PluginsActivity
import com.exteragram.messenger.preferences.appearance.AppNavigationPreferencesActivity
import com.exteragram.messenger.preferences.chats.InlineResultsPreferencesActivity
import com.exteragram.messenger.preferences.chats.SwipeActionsPreferencesActivity
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.util.ArrayList

class ToolsPreferencesActivity : BasePreferencesActivity() {

    private enum class Tool {
        AI, INLINE_TOOLS, SWIPE_ACTIONS, NAVIGATION, APP_ICON, PLUGINS;
        val id: Int = ordinal + 1
    }

    override fun getTitle(): String = "Инструменты Xaviergram"

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader("Умные функции"))
        items.add(uButton(Tool.AI, "AI-помощник", R.drawable.ai_chat, subtext = "Сервисы, роли, история и параметры ответов", linkAlias = "toolsAi"))
        items.add(uButton(Tool.INLINE_TOOLS, "Инструменты в сообщениях", R.drawable.msg_calculator, subtext = "Калькулятор, валюты, единицы и время", linkAlias = "toolsInline"))

        items.add(UItem.asHeader("Управление интерфейсом"))
        items.add(uButton(Tool.NAVIGATION, "Навигация приложения", R.drawable.msg_newphone, subtext = "Панель вкладок, меню и переходы", linkAlias = "toolsNavigation"))
        items.add(uButton(Tool.APP_ICON, "Иконка приложения", R.drawable.menu_edit_appearance, subtext = "Выбор фирменного значка Xaviergram", linkAlias = "toolsAppIcon"))

        items.add(UItem.asHeader("Управление сообщениями"))
        items.add(uButton(Tool.SWIPE_ACTIONS, "Действия свайпом", R.drawable.msg_discussion, subtext = "Настройка быстрых жестов в чатах", linkAlias = "toolsSwipe"))

        if (PluginsController.isPluginEngineSupported()) {
            items.add(UItem.asHeader("Расширения"))
            items.add(uButton(Tool.PLUGINS, getString(R.string.Plugins), R.drawable.msg_plugins, subtext = "Установленные плагины и управление ими", linkAlias = "toolsPlugins"))
        }
        items.add(UItem.asShadow("Раздел расширяется: новые инструменты Xaviergram будут добавляться сюда отдельными карточками."))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id <= 0 || item.id > Tool.entries.size) return
        when (Tool.entries[item.id - 1]) {
            Tool.AI -> presentFragment(AiPreferencesActivity())
            Tool.INLINE_TOOLS -> presentFragment(InlineResultsPreferencesActivity())
            Tool.SWIPE_ACTIONS -> presentFragment(SwipeActionsPreferencesActivity())
            Tool.NAVIGATION -> presentFragment(AppNavigationPreferencesActivity())
            Tool.APP_ICON -> presentFragment(AppIconsActivity())
            Tool.PLUGINS -> if (PluginsController.isPluginEngineSupported()) presentFragment(PluginsActivity())
        }
    }
}
