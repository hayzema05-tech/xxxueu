package com.exteragram.messenger.preferences

import android.app.AlertDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputFilter
import android.view.View
import android.widget.EditText
import android.widget.Toast
import com.exteragram.messenger.formatTimeWithSeconds
import org.telegram.messenger.LocaleController
import org.telegram.messenger.UserObject
import org.telegram.ui.ActionBar.INavigationLayout.REBUILD_FLAG_REBUILD_LAST
import org.telegram.ui.ChatActivity
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import org.telegram.ui.DataSettingsActivity
import org.telegram.ui.LanguageSelectActivity
import org.telegram.ui.PrivacySettingsActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class HubPage(val title: String) {
    PET("Питомец"), RUN("Стрики"), TASK("Задания"), LIVE("Кто печатает"),
    GHOST("Режим призрака"), LOG("Архив сообщений"), MORE("Возможности Xaviergram"),
    SERVER("Требуется релиз")
}

class XavierHub(private val page: HubPage = HubPage.MORE) : BasePreferencesActivity() {
    private val p get() = XavierLocal.prefs(currentAccount)
    private val handler = Handler(Looper.getMainLooper())
    private var resumed = false
    private val tick = object : Runnable {
        override fun run() {
            if (!resumed) return
            listView.adapter.update(false)
            handler.postDelayed(this, 1500)
        }
    }
    private var query = ""
    private var filter = 0
    private var limit = 30
    private var details = false
    private var loading = false
    private var failed = false
    private var entries: List<LocalHistory.Entry> = emptyList()
    private val filters = arrayOf("Все", "Удалённые", "Изменённые")
    private val actions = HashMap<Int, () -> Unit>()
    private val characters = arrayOf("Добряк", "Соня", "Озорник", "Ворчун", "Обжора", "Скромник")
    private val faces = arrayOf("( ◕‿◕ )", "( ᴗ.ᴗ ) zZ", "( •̀ᴗ•́ )", "( ಠ_ಠ )", "( '༥' )", "( ˶ᵔ ᵕ ᵔ˶ )")
    private var generation = 0
    override fun getTitle() = page.title

    override fun onResume() {
        XavierLocal.visit(currentAccount)
        super.onResume()
        resumed = true
        if (page == HubPage.LIVE) handler.post(tick)
        if (page == HubPage.LOG) reload()
    }

    override fun onPause() {
        resumed = false
        handler.removeCallbacks(tick)
        generation++
        super.onPause()
    }

    private fun reload() {
        val version = ++generation
        if (!p.getBoolean("archive", false)) {
            entries = emptyList()
            loading = false
            listView.adapter.update(false)
            return
        }
        loading = true
        LocalHistory.list(currentAccount, filter, query) { result ->
            if (resumed && generation == version) {
                entries = result.orEmpty()
                loading = false
                failed = result == null
                listView.adapter.update(false)
            }
        }
    }

    private fun name(id: Long): String {
        val mc = messagesController
        val label = if (id > 0) mc.getUser(id)?.let { UserObject.getUserName(it) } else mc.getChat(-id)?.title
        return label?.toString()?.takeIf { it.isNotBlank() } ?: "Чат $id"
    }

    private fun open(id: Long) {
        val args = Bundle()
        if (id > 0) args.putLong("user_id", id) else args.putLong("chat_id", -id)
        if (messagesController.checkCanOpenChat(args, this)) presentFragment(ChatActivity(args))
    }

    private fun prompt(title: String, initial: String, length: Int, done: (String) -> Unit) {
        val field = EditText(context)
        field.setSingleLine(true)
        field.filters = arrayOf(InputFilter.LengthFilter(length))
        field.setText(initial)
        field.selectAll()
        showDialog(AlertDialog.Builder(context).setTitle(title).setView(field)
            .setNegativeButton("Отмена", null).setPositiveButton("Готово") { _, _ ->
                done(field.text.toString().trim())
            }.create())
    }

    private fun chooseAlerts() {
        val selected = p.getStringSet("alwaysNotify", emptySet()).orEmpty().toMutableSet()
        val targets = messagesController.allDialogs.asSequence().map { it.id }
            .filter { it != 0L && !org.telegram.messenger.DialogObject.isEncryptedDialog(it) &&
                it != userConfig.clientUserId && (if (it > 0) messagesController.getUser(it) != null else messagesController.getChat(-it) != null) }
            .distinct().map { it.toString() to name(it) }.toList()
        val search = EditText(context).apply { hint = "Поиск чата"; setSingleLine(true) }
        val choices = android.widget.ListView(context).apply { choiceMode = android.widget.ListView.CHOICE_MODE_MULTIPLE }
        val column = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            addView(search)
            addView(choices, android.widget.LinearLayout.LayoutParams(-1, (context.resources.displayMetrics.density * 300).toInt()))
        }
        fun render(query: String) {
            val visible = targets.filter { it.second.contains(query, true) }
            choices.clearChoices()
            choices.adapter = android.widget.ArrayAdapter<String>(context, android.R.layout.simple_list_item_multiple_choice, visible.map { it.second })
            visible.forEachIndexed { i, entry -> choices.setItemChecked(i, entry.first in selected) }
            choices.setOnItemClickListener { _, _, i, _ ->
                val key = visible[i].first
                if (choices.isItemChecked(i)) selected.add(key) else selected.remove(key)
            }
        }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) { render(s.toString()) }
        })
        render("")
        showDialog(AlertDialog.Builder(context).setTitle("Всегда уведомлять").setView(column)
            .setNegativeButton("Отмена", null).setNeutralButton("Снять все") { _, _ ->
                p.edit().remove("alwaysNotify").apply()
                listView.adapter.update(false)
            }.setPositiveButton("Готово") { _, _ ->
                p.edit().putStringSet("alwaysNotify", selected).apply()
                listView.adapter.update(false)
            }.create())
    }

    private fun confirm(title: String, message: String, action: () -> Unit) {
        showDialog(AlertDialog.Builder(context).setTitle(title).setMessage(message)
            .setNegativeButton("Отмена", null).setPositiveButton("Продолжить") { _, _ -> action() }.create())
    }

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        actions.clear()
        fun row(title: String, value: String? = null, description: String? = null, action: () -> Unit) {
            val key = 100 + actions.size
            actions[key] = action
            items.add(uButton(key, title, value = value, subtext = description, searchable = false))
        }
        fun note(text: String) { items.add(UItem.asShadow(text)) }
        fun heading(text: String) { items.add(UItem.asHeader(text)) }
        fun go(target: HubPage) { presentFragment(XavierHub(target)) }
        fun refresh() {
            if (page == HubPage.PET || page == HubPage.TASK) {
                if (!PetNotice.update(currentAccount)) {
                    p.edit().putBoolean("notice", false).apply()
                    Toast.makeText(context, "Разрешите уведомления в настройках Android", Toast.LENGTH_SHORT).show()
                }
            }
            listView.adapter.update(false)
        }
        fun toggle(key: String, label: String, default: Boolean = false, after: () -> Unit = {}) {
            val id = 100 + actions.size
            val checked = p.getBoolean(key, default)
            actions[id] = {
                p.edit().putBoolean(key, !checked).apply()
                after()
                refresh()
            }
            items.add(uCheck(id, label, checked, searchable = false))
        }
        val today = XavierLocal.day()
        val xp = p.getInt("xp", 0)
        val pet = p.getString("pet", "Луна") ?: "Луна"
        when (page) {
            HubPage.PET -> {
                val type = p.getInt("character", 0).coerceIn(0, 5)
                val fed = p.getInt("feed", 0) == today
                val stroked = p.getInt("stroke", 0) == today
                val mood = when {
                    fed && stroked -> "Счастье • 100%"
                    fed -> "Хочу ласки"
                    stroked -> "Пора перекусить"
                    else -> "Соскучился"
                }
                items.add(UItem.asCustomShadow(PetView(context, pet, type, fed, stroked), 160))
                heading("$pet   ·   Уровень ${1 + xp / 50}")
                note("${faces[type]}   $mood\nДо следующего уровня — ${50 - xp % 50} XP")
                fun care(key: String, reply: String) {
                    val reward = XavierLocal.mark(p, key, 5)
                    Toast.makeText(context, reply + if (reward) "  +5 XP" else "", Toast.LENGTH_SHORT).show()
                    refresh()
                }
                row("Погладить", if (stroked) "✓" else "+5 XP") {
                    care("stroke", listOf("Мурр!", "Ещё пять минут…", "Лови лапу!", "Ладно, ещё раз", "А где вкусное?", "Спасибо…")[type])
                }
                row("Покормить", if (fed) "✓" else "+5 XP") { care("feed", if (fed) "Я уже сыт" else "Вкусно!") }
                row("Имя", pet) { prompt("Имя питомца", pet, 18) {
                    if (it.isNotBlank()) p.edit().putString("pet", it).apply()
                    refresh()
                } }
                row("Характер", characters[type]) {
                    showDialog(AlertDialog.Builder(context).setTitle("Характер").setItems(characters) { _, i ->
                        p.edit().putInt("character", i).apply()
                        refresh()
                    }.create())
                }
                toggle("notice", "Постоянное уведомление")
                row("Задания", "$xp XP") { go(HubPage.TASK) }
                note("Опыт за каждое действие начисляется один раз в день.")
            }
            HubPage.RUN -> {
                heading("Входы подряд")
                note("Сейчас — ${p.getInt("run", 1)} дн.   ·   Рекорд — ${p.getInt("best", 1)} дн.")
                toggle("track", "Считать стрики переписки")
                toggle("remind", "Напомнить при входе после 22:00")
                note("Серия начинается после трёх дней подряд. Оба собеседника должны написать в течение местных суток. Учитываются новые события на этом устройстве. Хранятся ID, даты и счётчики без текста.")
                if (p.getBoolean("track", false)) {
                    val contacts = p.all.keys.filter { it.startsWith("date_") || it.startsWith("in_") || it.startsWith("out_") }
                        .mapNotNull { it.substringAfter('_').toLongOrNull() }.distinct()
                        .sortedByDescending { p.getInt("date_$it", 0) }
                    if (contacts.isEmpty()) note("Начните диалог с другом, чтобы появилась первая серия.")
                    for (id in contacts.take(80)) {
                        val last = p.getInt("date_$id", 0)
                        val days = if (last >= today - 1) p.getInt("days_$id", 0) else 0
                        val status = when {
                            last == today -> "Продлено сегодня"
                            p.getInt("in_$id", 0) == today -> "Ваш ход"
                            p.getInt("out_$id", 0) == today -> "Ждём ответа"
                            else -> "Рекорд ${p.getInt("record_$id", 0)} дн."
                        }
                        row(name(id), description = if (days >= 3) "🔥 $days дн. · $status" else "$days из 3 дней · $status") {
                            val values = IntArray(30) { index ->
                                val date = today - index
                                val key = "stat_" + id + "_" + (date % 30)
                                if (p.getInt(key + "_day", 0) == date) p.getInt(key, 0) else 0
                            }
                            val summary = "Сегодня  ·  ${values[0]}\nЗа 7 дней  ·  ${values.take(7).sum()}\nЗа 30 дней  ·  ${values.sum()}\nВсего  ·  ${p.getInt("total_$id", 0)}\n\nАктивность за 14 дней"
                            showDialog(AlertDialog.Builder(context).setTitle(name(id)).setMessage(summary)
                                .setView(ActivityChart(context, values)).setNegativeButton("Закрыть", null)
                                .setPositiveButton("В чат") { _, _ -> open(id) }.create())
                        }
                    }
                }
                row("Сбросить серии переписки") {
                    confirm("Сбросить серии?", "Счётчики и рекорды переписки будут удалены.") {
                        val editor = p.edit()
                        p.all.keys.filter { it.substringBefore('_') in setOf("date", "days", "record", "in", "out", "max", "stat", "total") }.forEach { editor.remove(it) }
                        editor.apply()
                        refresh()
                    }
                }
            }
            HubPage.TASK -> {
                heading("Уровень ${xp / 50 + 1}   ·   $xp XP")
                row("Зайти сегодня", if (today == p.getInt("reward", 0)) "Получено" else "Забрать 10 XP") {
                    XavierLocal.mark(p, "reward", 10)
                    refresh()
                }
                row("Покормить питомца", if (today == p.getInt("feed", 0)) "✓" else "+5 XP") { go(HubPage.PET) }
                row("Погладить питомца", if (today == p.getInt("stroke", 0)) "✓" else "+5 XP") { go(HubPage.PET) }
                val mutual = p.all.any { it.key.startsWith("date_") && it.value == today }
                row("Обменяться сообщениями", if (p.getInt("pair", 0) == today) "✓" else if (mutual) "Забрать 15 XP" else "К стрикам") {
                    if (mutual) { XavierLocal.mark(p, "pair", 15); refresh() } else go(HubPage.RUN)
                }
                note("Задания обновляются в полночь. За каждые 50 XP питомец получает уровень.")
            }
            HubPage.LIVE -> {
                toggle("typingPop", "Показывать подсказки в приложении")
                heading("Активные диалоги")
                var found = false
                val mc = messagesController
                for (id in mc.printingUsers.keys.toList()) {
                    if (id == 0L || org.telegram.messenger.DialogObject.isEncryptedDialog(id)) continue
                    val status = mc.getPrintingString(id, 0L, true) ?: continue
                    found = true
                    row(name(id), description = status.toString()) { open(id) }
                }
                if (!found) note("Пока тихо")
                note("Только текущие статусы, которые Telegram передаёт этому аккаунту. История не сохраняется.")
            }
            HubPage.GHOST -> {
                toggle("ghost", "Режим призрака")
                toggle("typing", "Не отправлять «печатает…»", true)
                toggle("online", "Не отправлять статус «в сети»", true)
                toggle("reads", "Не подтверждать прочтение в личке", true)
                note("Опции действуют при включённом режиме. Статус может оставаться видимым после отправки сообщения или с другого устройства. Просмотры историй, медиа и групп не скрываются. Обычное чтение позже может подтвердить предыдущие сообщения.")
                row("Скрытый просмотр историй", description = "Режим невидимки Telegram Premium") {
                    showDialog(org.telegram.ui.Stories.StealthModeAlert(context, 0f,
                        org.telegram.ui.Stories.StealthModeAlert.TYPE_FROM_DIALOGS, resourceProvider))
                }
                row("Конфиденциальность Telegram") { presentFragment(PrivacySettingsActivity()) }
                row("Архив сообщений") { go(HubPage.LOG) }
            }
            HubPage.LOG -> {
                val enabled = p.getBoolean("archive", false)
                row("Локальный архив", if (enabled) "Включён" else "Выключен") {
                    confirm(if (enabled) "Выключить архив и стереть копии?" else "Включить архив?",
                        if (enabled) "Локальный кэш и журнал будут удалены."
                        else "Входящий текст из выбранных чатов сохраняется в памяти приложения без дополнительного шифрования. До 2000 исходных текстов и 500 событий. Записи старше 30 дней очищаются при обращении к архиву.") {
                        p.edit().putBoolean("archive", !enabled).apply()
                        if (enabled) LocalHistory.wipe(currentAccount)
                        reload()
                        refresh()
                    }
                }
                note("Только текст, доступный на устройстве после включения. Секретные чаты, защищённые сообщения и таймеры исключены. Удаление может быть выполнено любой стороной.")
                if (enabled) {
                    val scopes = mapOf("private" to "Личные чаты", "groups" to "Группы", "channels" to "Каналы")
                    toggle("notify", "Подсказки в приложении")
                    row("Всегда уведомлять", p.getStringSet("alwaysNotify", emptySet()).orEmpty().size.toString()) { chooseAlerts() }
                    row("Настройки по типам чатов", if (details) "Свернуть" else "Открыть") { details = !details; refresh() }
                    if (details) for ((key, title) in scopes) {
                        heading(title)
                        toggle(key + "_delete", "Сохранять удалённые", key == "private")
                        toggle(key + "_edit", "Сохранять изменённые", key == "private")
                        if (p.getBoolean("notify", false)) {
                            toggle("alert_" + key + "_delete", "Уведомлять об удалении", true)
                            toggle("alert_" + key + "_edit", "Уведомлять о правках", true)
                        }
                    }
                    val marks = arrayOf("Удалено", "🗑", "×", "Призрак", "Запрещено", "Исчезло", "🔥", "Пустота", "Внимание", "Стерто", "Без метки")
                    val mark = p.getInt("mark", 0).coerceIn(marks.indices)
                    row("Метка в архиве", marks[mark]) {
                        showDialog(AlertDialog.Builder(context).setItems(marks) { _, i ->
                            p.edit().putInt("mark", i).apply()
                            refresh()
                        }.create())
                    }
                    note("Исключения действуют для записей архива даже при выключенных подсказках. Настройки категорий применяются к новым копиям.")
                    row("Фильтр", filters[filter]) {
                        showDialog(AlertDialog.Builder(context).setItems(filters) { _, i ->
                            filter = i; limit = 30; reload()
                        }.create())
                    }
                    row("Поиск по тексту", query.ifEmpty { "Все" }) {
                        prompt("Поиск по тексту", query, 100) { query = it; limit = 30; reload() }
                    }
                    row("Очистить архив") {
                        confirm("Удалить копии?", "История и кэш будут очищены только на этом устройстве.") {
                            LocalHistory.wipe(currentAccount)
                            entries = emptyList()
                            reload()
                            refresh()
                        }
                    }
                    heading("Записи · ${entries.size}")
                    if (failed) note("Архив недоступен") else if (entries.isEmpty()) note(if (loading) "Загрузка…" else "Нет записей")
                    val fmt = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault())
                    entries.take(limit).forEach { entry ->
                        val status = if (entry.kind == 0) marks[mark] else "До правки"
                        val title = if (entry.kind == 0 && mark == marks.lastIndex) name(entry.peer) else "$status · ${name(entry.peer)}"
                        row(title, description = fmt.format(Date(entry.time)) + "  " + entry.body.take(85)) {
                            showDialog(AlertDialog.Builder(context).setTitle(title).setMessage(entry.body)
                                .setPositiveButton("Закрыть", null).create())
                        }
                    }
                    if (entries.size > limit) row("Показать ещё") { limit += 30; refresh() }
                }
            }
            HubPage.MORE -> {
                heading("Xaviergram")
                toggle("badge", "Локальные галочки X✓", true) {
                    parentLayout.rebuildFragments(REBUILD_FLAG_REBUILD_LAST)
                }
                note("Галочка видна только здесь у аккаунтов этого устройства. Она не подтверждает личность или верификацию Telegram.")
                row("Секунды в сообщениях", if (formatTimeWithSeconds) "Вкл." else "Выкл.") {
                    formatTimeWithSeconds = !formatTimeWithSeconds
                    LocaleController.getInstance().recreateFormatters()
                    parentLayout.rebuildFragments(REBUILD_FLAG_REBUILD_LAST)
                }
                row("Дизайн Xavier Midnight") { presentFragment(InterfaceStudioActivity()) }
                row("Инструменты в сообщениях") { presentFragment(ToolsPreferencesActivity()) }
                val banners = arrayOf("Стандартный", "Полночь", "Туманность", "Полярное сияние", "Закат")
                row("Баннер профиля", banners[p.getInt("banner", 0).coerceIn(0, 4)]) {
                    showDialog(AlertDialog.Builder(context).setTitle("Локальный баннер в тёмной теме")
                        .setItems(banners) { _, i ->
                            p.edit().putInt("banner", i).apply()
                            parentLayout.rebuildFragments(REBUILD_FLAG_REBUILD_LAST)
                        }.create())
                }
                row("Иконка приложения") { presentFragment(com.exteragram.messenger.appicons.ui.AppIconsActivity()) }
                row("Прокси Telegram") { presentFragment(org.telegram.ui.ProxyListActivity()) }
                row("Язык приложения") { presentFragment(LanguageSelectActivity()) }
                row("Данные и память") { presentFragment(DataSettingsActivity()) }
                row("Расшифровка на устройстве", description = "Выбрать язык и модель") {
                    val screen = com.exteragram.messenger.preferences.chats.ChatsPreferencesActivity()
                    presentFragment(screen)
                    handler.postDelayed({ screen.scrollToItem(com.exteragram.messenger.preferences.chats.ChatsPreferencesActivity.ChatsItem.SPEECH_RECOGNITION_LANGUAGE.ordinal + 1) }, 400)
                }
                row("Ускорение загрузки") {
                    val screen = GeneralPreferencesActivity()
                    presentFragment(screen)
                    handler.postDelayed({ screen.scrollToItem(GeneralPreferencesActivity.GeneralItem.DOWNLOAD_SPEED_BOOST.ordinal + 1) }, 400)
                }
                heading("Перенос оформления")
                row("Скопировать код оформления") {
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Xavier Midnight", StyleCode.encode(context)))
                    Toast.makeText(context, "Код оформления скопирован", Toast.LENGTH_SHORT).show()
                }
                row("Ввести код оформления") {
                    prompt("Код оформления", "", 1024) {
                        val draft = StyleCode.decode(it)
                        if (draft == null) Toast.makeText(context, "Некорректный код", Toast.LENGTH_SHORT).show()
                        else presentFragment(InterfaceStudioActivity().previewCode(draft))
                    }
                }
                note("Цвета, карточки, облачка и навигация. Перед применением откроется предпросмотр.")
                row("Экспорт настроек exteraGram") { com.exteragram.messenger.backup.PreferencesUtils.getInstance().exportSettings(this) }
                row("Сетевые функции", "Требуется релиз") { go(HubPage.SERVER) }
            }
            HubPage.SERVER -> {
                heading("Требуется релиз")
                note("Сервер Xaviergram ещё не подключён. Перечисленные функции пока недоступны.")
                for ((title, info) in listOf(
                    "Связать аккаунт" to "Подтверждение через бота Xaviergram, сохранение квестов и инвентаря на сервере.",
                    "Галочки Xaviergram" to "Выдача выбранным аккаунтам и отображение у других участников.",
                    "Общие стрики" to "Синхронизация серий и наград между друзьями.",
                    "Питомцы друзей" to "Совместная забота и синхронизация прогресса.",
                    "Баннеры сообщества" to "Публикация и модерация баннеров профиля.",
                    "Расшифровка Xaviergram" to "Серверное распознавание голосовых сообщений.",
                    "Прокси Xaviergram" to "Список доступных серверов и автоматический выбор.",
                    "Обновления Xaviergram" to "Проверка версий и загрузка подписанных сборок."
                )) {
                    row(title, description = "Требуется релиз") {
                        showDialog(AlertDialog.Builder(context).setTitle(title).setMessage(info + "\n\nТребуется релиз.")
                            .setPositiveButton("Понятно", null).create())
                    }
                }
            }
        }
        items.add(UItem.asShadow())
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        actions[item.id]?.invoke()
    }
}
