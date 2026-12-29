/*
 * Xaviergram smart tools.
 * Each feature is listed in one canonical location to avoid duplicate settings entries.
 */
package com.exteragram.messenger.preferences

import android.view.View
import com.exteragram.messenger.preferences.chats.InlineResultsPreferencesActivity
import org.telegram.messenger.R
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.util.ArrayList

class ToolsPreferencesActivity : BasePreferencesActivity() {

    private enum class Tool {
        INLINE_TOOLS;
        val id: Int = ordinal + 1
    }

    override fun getTitle(): String = "Инструменты Xaviergram"

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader("Умные инструменты"))
        items.add(uButton(Tool.INLINE_TOOLS, "Инструменты в сообщениях", R.drawable.msg_calculator,
            subtext = "Калькулятор, валюты, единицы измерения и время", linkAlias = "toolsInline"))
        items.add(UItem.asShadow("Настройки AI находятся в разделе «Основные» и функциях чатов. Навигация, свайпы, иконки и плагины настраиваются в своих профильных разделах."))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id == Tool.INLINE_TOOLS.id) {
            presentFragment(InlineResultsPreferencesActivity())
        }
    }
}
