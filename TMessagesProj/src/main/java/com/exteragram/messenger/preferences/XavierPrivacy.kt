package com.exteragram.messenger.preferences

import android.content.SharedPreferences
import android.view.View
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.util.ArrayList

class XavierPrivacyActivity : BasePreferencesActivity() {
    private val prefs: SharedPreferences by lazy { XavierLocal.prefs(currentAccount) }
    private fun label(ru: String, en: String) = if (xavierRussian) ru else en
    override fun getTitle() = label("Настройки приватности", "Privacy settings")
    private enum class Setting(val ru: String, val en: String, val key: String, val default: Boolean) {
        HIDE_TYPING("Скрывать «печатает»", "Hide typing status", "privacyHideTyping", true),
        HIDE_RECORDING("Скрывать «записывает аудио»", "Hide recording status", "privacyHideRecording", true),
        HIDE_READ("Не отправлять статус прочтения", "Do not send read status", "privacyHideRead", false),
        SCREENSHOT("Защита снимков экрана", "Screenshot protection", "privacyScreenshot", true),
        PREVIEW("Скрывать содержимое в списке последних приложений", "Hide preview in recents", "privacyPreview", true),
        SAVE_EDITED("Сохранять историю изменений сообщений", "Keep edited message history", "privacyEditedHistory", true)
    }
    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader(label("Конфиденциальность Xavier", "Xavier privacy")))
        items.add(UItem.asShadow(label("Переключатели работают локально и не отправляют настройки на сторонние серверы.", "These switches are local and never sync to third-party servers.")))
        for (setting in Setting.entries) items.add(uCheck(setting.ordinal + 1, label(setting.ru, setting.en), prefs.getBoolean(setting.key, setting.default), searchable = false))
        items.add(UItem.asShadow(label("Настройки применяются только к Xaviergram на этом устройстве.", "These settings apply only to Xaviergram on this device.")))
    }
    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        val setting = Setting.entries.getOrNull(item.id - 1) ?: return
        toggleBooleanSettingAndRefresh(item) { prefs.edit().putBoolean(setting.key, it).apply() }
    }
}
