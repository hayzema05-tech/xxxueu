/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.preferences

import android.content.Context
import android.view.View
import com.exteragram.messenger.plugins.PluginsController
import com.exteragram.messenger.plugins.ui.PluginsActivity
import com.exteragram.messenger.preferences.appearance.AppearancePreferencesActivity
import com.exteragram.messenger.appicons.ui.AppIconsActivity
import com.exteragram.messenger.preferences.chats.ChatsPreferencesActivity
import com.exteragram.messenger.preferences.components.HeaderSettingsCell
import com.exteragram.messenger.utils.addIf
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.BuildVars
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import org.telegram.ui.LaunchActivity
import org.telegram.ui.PrivacySettingsActivity

import java.util.ArrayList

class MainPreferencesActivity : BasePreferencesActivity() {

    enum class PreferenceItem {
        HEADER_CELL,
        GENERAL_CATEGORY,
        CHATS_CATEGORY,
        APPEARANCE_CATEGORY,
        SECURITY_CATEGORY,
        APP_ICON_CATEGORY,
        TOOLS_CATEGORY,
        INTERFACE_STUDIO,
        OTHER_CATEGORY,
        PLUGINS_CATEGORY;

        val id: Int = ordinal + 1
    }

    private lateinit var headerSettingsCell: HeaderSettingsCell

    override fun getTitle(): String = getString(R.string.Preferences)
    override fun needHideTitle(): Boolean = true

    override fun createView(context: Context): View {
        headerSettingsCell = HeaderSettingsCell(context)
        fragmentView = super.createView(context)
        if (parentLayout?.isRightLayout == true) actionBar.setBackButtonImage(R.drawable.ic_ab_close)
        return fragmentView
    }

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asCustomShadow(headerSettingsCell, 198).setId(PreferenceItem.HEADER_CELL.id))

        items.add(UItem.asHeader(getString(R.string.Categories)))
        items.add(uButton(PreferenceItem.GENERAL_CATEGORY, getString(R.string.General), R.drawable.msg_settings, linkAlias = "general"))
        items.add(uButton(PreferenceItem.CHATS_CATEGORY, getString(R.string.SettingsChat), R.drawable.msg_discussion, linkAlias = "chats"))
        items.add(uButton(PreferenceItem.APPEARANCE_CATEGORY, getString(R.string.Appearance), R.drawable.msg_theme, linkAlias = "appearance"))
        items.add(uButton(PreferenceItem.SECURITY_CATEGORY, "Защита и приватность", R.drawable.settings_privacy, subtext = "Режимы видимости и контроль доступа", linkAlias = "security"))
        items.add(uButton(PreferenceItem.APP_ICON_CATEGORY, "Иконка приложения", R.drawable.menu_edit_appearance, subtext = "Фирменные варианты Xaviergram", linkAlias = "appIcon"))
        items.add(uButton(PreferenceItem.TOOLS_CATEGORY, "Инструменты Xaviergram", R.drawable.msg_plugins, subtext = "AI, быстрые действия, навигация и расширения", linkAlias = "tools"))
        items.add(uButton(PreferenceItem.INTERFACE_STUDIO, "Xaviergram Customization Studio", R.drawable.menu_edit_appearance, subtext = "4 стиля интерфейса и детальная настройка", linkAlias = "interfaceStudio"))
        items.add(uButton(PreferenceItem.OTHER_CATEGORY, getString(R.string.LocalOther), R.drawable.msg_archive, linkAlias = "other"))
        items.addIf(PluginsController.isPluginEngineSupported(), uButton(PreferenceItem.PLUGINS_CATEGORY, getString(R.string.Plugins), R.drawable.msg_plugins, linkAlias = "plugins"))
        items.add(UItem.asShadow())
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id <= 0 || item.id > PreferenceItem.entries.size) return
        when (PreferenceItem.entries[item.id - 1]) {
            PreferenceItem.HEADER_CELL -> if (!BuildVars.PM_BUILD) (parentActivity as? LaunchActivity)?.checkAppUpdate(true)
            PreferenceItem.GENERAL_CATEGORY -> presentFragment(GeneralPreferencesActivity())
            PreferenceItem.CHATS_CATEGORY -> presentFragment(ChatsPreferencesActivity())
            PreferenceItem.APPEARANCE_CATEGORY -> presentFragment(AppearancePreferencesActivity())
            PreferenceItem.SECURITY_CATEGORY -> presentFragment(PrivacySettingsActivity())
            PreferenceItem.APP_ICON_CATEGORY -> presentFragment(AppIconsActivity())
            PreferenceItem.TOOLS_CATEGORY -> presentFragment(ToolsPreferencesActivity())
            PreferenceItem.INTERFACE_STUDIO -> presentFragment(InterfaceStudioActivity())
            PreferenceItem.OTHER_CATEGORY -> presentFragment(OtherPreferencesActivity())
            PreferenceItem.PLUGINS_CATEGORY -> presentFragment(PluginsActivity())
        }
    }

    override fun getListTopPadding(topInset: Int): Int =
        topInset + ActionBar.getCurrentActionBarHeight() - AndroidUtilities.dp(20f)
}
