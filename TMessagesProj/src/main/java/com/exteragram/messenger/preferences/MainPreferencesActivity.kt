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
import com.exteragram.messenger.preferences.chats.ChatsPreferencesActivity
import com.exteragram.messenger.preferences.components.HeaderSettingsCell
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.BuildVars
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import org.telegram.ui.LaunchActivity

import java.util.ArrayList

class MainPreferencesActivity : BasePreferencesActivity() {

    enum class PreferenceItem {
        HEADER_CELL,
        GENERAL_CATEGORY,
        CHATS_CATEGORY,
        APPEARANCE_CATEGORY,
        OTHER_CATEGORY,
        PLUGINS_CATEGORY,
        EFFECTS,
        PET,
        RUN,
        TASK,
        LIVE,
        GHOST,
        LOG,
        MORE,
        SERVER;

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
        val categories = buildList<UItem> {
            add(uButton(PreferenceItem.PET, "Питомец", R.drawable.xv_pet, linkAlias = "xavierPET"))
            add(uButton(PreferenceItem.RUN, "Стрики", R.drawable.xv_fire, linkAlias = "xavierRUN"))
            add(uButton(PreferenceItem.TASK, "Задания", R.drawable.xv_cup, linkAlias = "xavierTASK"))
            add(uButton(PreferenceItem.LIVE, "Кто печатает", R.drawable.xv_live, linkAlias = "xavierLIVE"))
            add(uButton(PreferenceItem.GHOST, "Защита", R.drawable.xv_lock, linkAlias = "xavierGHOST"))
            add(uButton(PreferenceItem.LOG, "Архив", R.drawable.xv_archive, linkAlias = "xavierLOG"))
            add(uButton(PreferenceItem.MORE, "Xaviergram", R.drawable.xv_design, linkAlias = "xavierMORE"))
            add(uButton(PreferenceItem.SERVER, "Онлайн", R.drawable.xv_cloud, linkAlias = "xavierSERVER"))
            add(uButton(PreferenceItem.GENERAL_CATEGORY, getString(R.string.General), R.drawable.xv_settings, linkAlias = "general"))
            add(uButton(PreferenceItem.CHATS_CATEGORY, getString(R.string.SettingsChat), R.drawable.xv_chats, linkAlias = "chats"))
            add(uButton(PreferenceItem.APPEARANCE_CATEGORY, getString(R.string.Appearance), R.drawable.xv_design, linkAlias = "appearance"))
            add(uButton(PreferenceItem.OTHER_CATEGORY, getString(R.string.LocalOther), R.drawable.xv_archive, linkAlias = "other"))
            if (PluginsController.isPluginEngineSupported()) add(uButton(PreferenceItem.PLUGINS_CATEGORY, getString(R.string.Plugins), R.drawable.xv_plug, linkAlias = "plugins"))
            add(uButton(PreferenceItem.EFFECTS, if (xavierRussian) "Эффекты" else "Effects",
                R.drawable.xv_effects, linkAlias = "xavierEffects"))
        }
        XavierCards(headerSettingsCell.context).rows(categories) { item, view ->
            onClick(item, view, 0, 0f, 0f)
        }.forEach { row -> items.add(UItem.asCustomShadow(row, -2)) }
        items.add(UItem.asShadow())
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id <= 0 || item.id > PreferenceItem.entries.size) return
        when (PreferenceItem.entries[item.id - 1]) {
            PreferenceItem.PET -> presentFragment(XavierHub(HubPage.PET))
            PreferenceItem.RUN -> presentFragment(XavierHub(HubPage.RUN))
            PreferenceItem.TASK -> presentFragment(XavierHub(HubPage.TASK))
            PreferenceItem.LIVE -> presentFragment(XavierHub(HubPage.LIVE))
            PreferenceItem.GHOST -> presentFragment(XavierHub(HubPage.GHOST))
            PreferenceItem.LOG -> presentFragment(XavierHub(HubPage.LOG))
            PreferenceItem.MORE -> presentFragment(XavierHub(HubPage.MORE))
            PreferenceItem.SERVER -> presentFragment(XavierHub(HubPage.SERVER))
            PreferenceItem.HEADER_CELL -> if (!BuildVars.PM_BUILD) (parentActivity as? LaunchActivity)?.checkAppUpdate(true)
            PreferenceItem.GENERAL_CATEGORY -> presentFragment(GeneralPreferencesActivity())
            PreferenceItem.CHATS_CATEGORY -> presentFragment(ChatsPreferencesActivity())
            PreferenceItem.APPEARANCE_CATEGORY -> presentFragment(AppearancePreferencesActivity())
            PreferenceItem.OTHER_CATEGORY -> presentFragment(OtherPreferencesActivity())
            PreferenceItem.EFFECTS -> presentFragment(XavierEffectsActivity())
            PreferenceItem.PLUGINS_CATEGORY -> presentFragment(PluginsActivity())
        }
    }

    override fun getListTopPadding(topInset: Int): Int =
        topInset + ActionBar.getCurrentActionBarHeight() - AndroidUtilities.dp(20f)
}
