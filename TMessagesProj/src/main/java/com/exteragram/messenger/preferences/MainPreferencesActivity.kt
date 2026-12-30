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
import org.telegram.messenger.BuildVars
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import org.telegram.ui.LaunchActivity

import java.util.ArrayList

class MainPreferencesActivity(private val life: Boolean = false) : BasePreferencesActivity() {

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
        SERVER,
        STUDIO,
        MUSIC,
        PRIVACY,
        LIFE;

        val id: Int = ordinal + 1
    }

    private lateinit var rowContext: Context
    private fun label(ru: String, en: String) = if (xavierRussian) ru else en
    override fun getTitle() = if (life) label("Питомец и активность", "Pet and activity") else "Xaviergram"

    override fun createView(context: Context): View {
        rowContext = context
        val view = super.createView(context)
        if (parentLayout?.isRightLayout == true) actionBar.setBackButtonImage(R.drawable.ic_ab_close)
        return view
    }

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        val group = ArrayList<UItem>()
        fun flush() {
            if (group.isEmpty()) return
            XavierCards(rowContext).rows(group) { item, view ->
                onClick(item, view, 0, 0f, 0f)
            }.forEach { items.add(UItem.asCustomShadow(it, -2)) }
            group.clear()
        }
        fun row(key: PreferenceItem, name: String, icon: Int, alias: String, detail: String? = null) {
            group.add(uButton(key, name, icon, subtext = detail, linkAlias = alias))
        }
        fun section(ru: String, en: String) {
            flush()
            items.add(UItem.asHeader(label(ru, en)))
        }
        if (life) {
            row(PreferenceItem.PET, label("Питомец", "Pet"), R.drawable.xv_pet, "xavierPET")
            row(PreferenceItem.RUN, label("Серии общения", "Streaks"), R.drawable.xv_fire, "xavierRUN")
            row(PreferenceItem.TASK, label("Задания", "Tasks"), R.drawable.xv_cup, "xavierTASK")
            flush()
            return
        }

        section("Интерфейс", "Interface")
        row(PreferenceItem.STUDIO, label("Студия дизайна", "Design studio"), R.drawable.xv_design, "xavierStudio",
            label("Палитра, скругления и отступы", "Palette, corners and spacing"))
        row(PreferenceItem.APPEARANCE_CATEGORY, getString(R.string.Appearance), R.drawable.xv_settings, "appearance")
        row(PreferenceItem.EFFECTS, label("Эффекты", "Effects"), R.drawable.xv_effects, "xavierEffects")

        section("Чаты и музыка", "Chats and music")
        row(PreferenceItem.CHATS_CATEGORY, getString(R.string.SettingsChat), R.drawable.xv_chats, "chats")
        row(PreferenceItem.MUSIC, label("Моя музыка", "My music"), R.drawable.xv_music_library, "xavierMusic",
            label("Офлайн-треки и плейлисты", "Offline tracks and playlists"))
        row(PreferenceItem.LIVE, label("Кто печатает", "Typing alerts"), R.drawable.xv_live, "xavierLIVE")

        section("Конфиденциальность", "Privacy")
        row(PreferenceItem.GHOST, label("Режим призрака", "Ghost mode"), R.drawable.xv_lock, "xavierGHOST")
        row(PreferenceItem.PRIVACY, label("Настройки приватности", "Privacy settings"), R.drawable.xv_lock, "xavierPrivacy",
            label("Функции AyuGram и локальная защита", "AyuGram-style local controls"))
        row(PreferenceItem.LOG, label("Архив сообщений", "Message archive"), R.drawable.xv_archive, "xavierLOG")

        section("Дополнения", "Extras")
        if (PluginsController.isPluginEngineSupported())
            row(PreferenceItem.PLUGINS_CATEGORY, getString(R.string.Plugins), R.drawable.xv_plug, "plugins")
        row(PreferenceItem.LIFE, label("Питомец и активность", "Pet and activity"), R.drawable.xv_pet, "xavierLife",
            label("Серии общения и задания", "Streaks and tasks"))
        row(PreferenceItem.MORE, label("Профиль и инструменты", "Profile and tools"), R.drawable.xv_cup, "xavierMORE")
        row(PreferenceItem.GENERAL_CATEGORY, getString(R.string.General), R.drawable.xv_settings, "general")
        row(PreferenceItem.OTHER_CATEGORY, getString(R.string.LocalOther), R.drawable.xv_archive, "other")
        flush()
        if (!BuildVars.PM_BUILD) {
            items.add(UItem.asShadow())
            row(PreferenceItem.HEADER_CELL, label("Проверить обновления", "Check for updates"), R.drawable.xv_cloud, "xavierUpdate")
            flush()
        }
        items.add(UItem.asShadow())
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id <= 0 || item.id > PreferenceItem.entries.size) return
        when (PreferenceItem.entries[item.id - 1]) {
            PreferenceItem.LIFE -> presentFragment(MainPreferencesActivity(true))
            PreferenceItem.STUDIO -> presentFragment(InterfaceStudioActivity())
            PreferenceItem.MUSIC -> presentFragment(XavierMusicActivity())
            PreferenceItem.PET -> presentFragment(XavierHub(HubPage.PET))
            PreferenceItem.RUN -> presentFragment(XavierHub(HubPage.RUN))
            PreferenceItem.TASK -> presentFragment(XavierHub(HubPage.TASK))
            PreferenceItem.LIVE -> presentFragment(XavierHub(HubPage.LIVE))
            PreferenceItem.GHOST -> presentFragment(XavierHub(HubPage.GHOST))
            PreferenceItem.PRIVACY -> presentFragment(XavierPrivacyActivity())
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

}
