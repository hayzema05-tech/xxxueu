package com.exteragram.messenger.preferences

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.text.InputFilter
import android.view.View
import android.widget.EditText
import android.widget.Toast
import com.exteragram.messenger.newPlayerStyle
import com.exteragram.messenger.player.PlayerLauncher
import org.json.JSONObject
import org.telegram.messenger.*
import org.telegram.tgnet.TLRPC
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.io.File
import java.io.InputStream
import java.util.UUID
import java.util.concurrent.Executors

private fun tr(ru: String, en: String) = if (xavierRussian) ru else en
private val app get() = ApplicationLoader.applicationContext
private fun library(uid: Long) = app.getSharedPreferences("xavier_audio_$uid", Context.MODE_PRIVATE)
private fun folder(uid: Long) = File(app.noBackupFilesDir, "xavier_audio_$uid")
private fun toast(message: String) = Toast.makeText(app, message, Toast.LENGTH_SHORT).show()

object XavierMusic {
    private val worker = Executors.newSingleThreadExecutor()

    @JvmStatic fun clear(uid: Long) {
        if (uid <= 0) return
        library(uid).edit().clear().apply()
        worker.execute { folder(uid).deleteRecursively() }
    }

    @JvmStatic fun saveLabel() = tr("Сохранить в «Мою музыку»", "Save to My music")

    @JvmStatic fun canSave(m: MessageObject): Boolean =
        m.isMusic() && m.id > 0 && !m.isSecretMedia() && !m.isEphemeral() &&
            !m.messageOwner.noforwards && !DialogObject.isEncryptedDialog(m.dialogId) &&
            !MessagesController.getInstance(m.currentAccount).isPeerNoForwards(m.dialogId)

    @JvmStatic fun save(m: MessageObject) {
        if (!canSave(m)) return
        val doc = m.getDocument() ?: return
        val file = m.messageOwner.attachPath?.let { File(it) }?.takeIf { it.isFile }
            ?: FileLoader.getInstance(m.currentAccount).getPathToMessage(m.messageOwner)
        if (!file.isFile || file.length() < doc.size) {
            toast(tr("Сначала скачайте трек полностью", "Download the full track first"))
            return
        }
        val ext = FileLoader.getFileExtension(file).orEmpty().lowercase().takeIf { it.matches(Regex("[a-z0-9]{1,6}")) } ?: "mp3"
        copy(m.currentAccount, "tg_${doc.id}.$ext", m.getMusicTitle(), m.getMusicAuthor(), m.getDuration(),
            doc.mime_type ?: "audio/mpeg", { file.inputStream() }) {}
    }

    internal fun copy(account: Int, key: String, title: String?, artist: String?, seconds: Double,
                      mime: String, source: () -> InputStream?, done: () -> Unit) {
        val uid = UserConfig.getInstance(account).clientUserId
        if (uid <= 0) return
        val prefs = library(uid)
        worker.execute {
            val dir = folder(uid)
            val target = File(dir, key)
            val temp = File(dir, "$key.part")
            val result = runCatching {
                if (target.isFile && prefs.contains(key)) return@runCatching null
                check(dir.isDirectory || dir.mkdirs())
                requireNotNull(source()).use { input -> temp.outputStream().use { input.copyTo(it) } }
                check(temp.length() > 0)
                val data = JSONObject()
                val reader = MediaMetadataRetriever()
                try {
                    reader.setDataSource(temp.absolutePath)
                    fun meta(id: Int) = reader.extractMetadata(id)?.takeIf { it.isNotBlank() }
                    val length = meta(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.div(1000.0) ?: seconds
                    require(length > 0)
                    data.put("seconds", length)
                    data.put("title", meta(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: title ?: "MP3")
                    data.put("artist", meta(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: artist.orEmpty())
                    data.put("mime", meta(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) ?: mime)
                    data.put("time", System.currentTimeMillis())
                } finally { reader.release() }
                check(temp.renameTo(target))
                data.toString()
            }
            temp.delete()
            AndroidUtilities.runOnUIThread {
                if (UserConfig.getInstance(account).clientUserId != uid) return@runOnUIThread
                val data = result.getOrNull()
                when {
                    result.isFailure -> toast(tr("Не удалось сохранить аудио", "Could not save audio"))
                    data == null -> toast(tr("Уже в библиотеке", "Already saved"))
                    else -> {
                        prefs.edit().putString(key, data).apply()
                        toast(tr("Трек сохранён", "Track saved"))
                    }
                }
                done()
            }
        }
    }
}

private class Track(val key: String, val data: JSONObject, val file: File) {
    val title = data.optString("title")
    val artist = data.optString("artist")
    val seconds = data.optDouble("seconds", 0.0)

    // Use the same local message format as Telegram's audio attachment picker.
    fun message(account: Int, uid: Long, localId: Int): MessageObject {
        val msg = TLRPC.TL_message()
        msg.out = true
        msg.id = localId
        msg.peer_id = TLRPC.TL_peerUser().apply { user_id = uid }
        msg.from_id = TLRPC.TL_peerUser().apply { user_id = uid }
        msg.date = (data.optLong("time") / 1000).toInt()
        msg.message = ""
        msg.attachPath = file.absolutePath
        msg.flags = TLRPC.MESSAGE_FLAG_HAS_MEDIA or TLRPC.MESSAGE_FLAG_HAS_FROM_ID
        msg.media = TLRPC.TL_messageMediaDocument()
        msg.media.flags = 3
        val doc = TLRPC.TL_document()
        doc.file_reference = ByteArray(0)
        doc.date = msg.date
        doc.size = file.length()
        doc.mime_type = data.optString("mime", "audio/mpeg")
        val audio = TLRPC.TL_documentAttributeAudio()
        audio.flags = 3
        audio.title = title
        audio.performer = artist
        audio.duration = seconds
        doc.attributes.add(audio)
        doc.attributes.add(TLRPC.TL_documentAttributeFilename().apply { file_name = file.name })
        msg.media.document = doc
        return MessageObject(account, msg, false, true)
    }
}

class XavierMusicActivity(private val playlist: String? = null) : BasePreferencesActivity() {
    private val uid by lazy { UserConfig.getInstance(currentAccount).clientUserId }
    private val prefs get() = library(uid)
    private val clicks = mutableMapOf<Int, () -> Unit>()
    private val holds = mutableMapOf<Int, () -> Unit>()
    private val lists get() = prefs.all.keys.filter { it.startsWith("list:") }.sorted()
    private fun members(key: String): List<String> {
        val a = org.json.JSONArray(prefs.getString(key, "[]") ?: "[]")
        return List(a.length()) { a.getString(it) }
    }
    private fun setMembers(key: String, tracks: List<String>) {
        prefs.edit().putString(key, org.json.JSONArray(tracks).toString()).apply()
    }

    override fun getTitle() = playlist?.removePrefix("list:") ?: tr("Моя музыка", "My music")
    private fun refresh() {
        if (fragmentView != null) listView.adapter?.update(false)
    }

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        clicks.clear()
        holds.clear()
        fun row(title: String, icon: Int, detail: String? = null, hold: (() -> Unit)? = null, click: () -> Unit) {
            val id = 100 + clicks.size
            clicks[id] = click
            if (hold != null) holds[id] = hold
            items.add(uButton(id, title, icon, subtext = detail, searchable = false))
        }
        val all = prefs.all.mapNotNull { (key, value) ->
            if (key.startsWith("list:") || value !is String) return@mapNotNull null
            val file = File(folder(uid), key)
            Track(key, JSONObject(value), file)
        }.sortedByDescending { it.data.optLong("time") }
        val byKey = all.associateBy { it.key }
        val tracks = if (playlist == null) all else members(playlist).mapNotNull { byKey[it] }
        if (playlist == null) {
            items.add(uCheck(1, tr("Новый плеер", "Modern player"), newPlayerStyle, searchable = false))
            row(tr("Импортировать MP3", "Import MP3"), R.drawable.menu_download_round) {
                startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "audio/mpeg"
                }, 4827)
            }
            items.add(UItem.asShadow())
            items.add(UItem.asHeader(tr("Плейлисты", "Playlists")))
            row(tr("Создать плейлист", "Create playlist"), R.drawable.xv_music_library) { create(null) }
            lists.forEach { key ->
                row(key.removePrefix("list:"), R.drawable.xv_music_library,
                    tr("Треков: ", "Tracks: ") + members(key).size) {
                    presentFragment(XavierMusicActivity(key))
                }
            }
        } else {
            row(tr("Добавить трек", "Add track"), R.drawable.xv_music_library) {
                val choices = all.filterNot { it in tracks }
                if (choices.isEmpty()) toast(tr("Нет других сохранённых треков", "No other saved tracks"))
                else choose(getTitle(), choices.map { it.title + " · " + it.artist }) {
                    add(playlist, choices[it].key)
                }
            }
            row(tr("Удалить плейлист", "Delete playlist"), R.drawable.msg_delete) {
                confirm(tr("Удалить плейлист? Треки останутся.", "Delete playlist? Tracks will be kept.")) {
                    prefs.edit().remove(playlist).apply()
                    finishFragment()
                }
            }
        }
        items.add(UItem.asShadow())
        items.add(UItem.asHeader(tr("Треки", "Tracks") + " · " + tracks.size))
        tracks.forEachIndexed { index, track ->
            val length = track.seconds.toInt()
            val time = "%d:%02d".format(length / 60, length % 60)
            row(track.title, R.drawable.xv_music_library,
                listOf(track.artist, time).filter { it.isNotBlank() }.joinToString(" · "),
                { options(track) }) {
                if (!track.file.isFile) {
                    toast(tr("Файл недоступен", "File unavailable"))
                    return@row
                }
                val queue = ArrayList<MessageObject>()
                val base = nextId.getAndAdd(-tracks.size)
                tracks.forEachIndexed { i, t ->
                    // MediaController sorts local IDs descending, then steps backwards by default.
                    val offset = if (SharedConfig.playOrderReversed) i else tracks.lastIndex - i
                    queue.add(t.message(currentAccount, uid, base - offset))
                }
                val selected = queue[index]
                if (MediaController.getInstance().setPlaylist(queue, selected, 0L, false, null)) {
                    parentActivity?.let { showDialog(PlayerLauncher.create(it, resourceProvider)) }
                }
            }
        }
        items.add(UItem.asShadow(if (tracks.isEmpty())
            tr("Импортируйте MP3 или выберите «Сохранить в Мою музыку» в меню плеера.",
                "Import an MP3 or choose Save to My music in the player menu.")
            else tr("Нажмите для воспроизведения. Удерживайте для управления треком.",
                "Tap to play. Hold to manage a track.")))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (item.id == 1) {
            newPlayerStyle = !newPlayerStyle
            refresh()
        } else clicks[item.id]?.invoke()
    }

    override fun onLongClick(item: UItem, view: View, position: Int, x: Float, y: Float): Boolean {
        val action = holds[item.id] ?: return false
        action()
        return true
    }

    override fun onActivityResultFragment(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResultFragment(requestCode, resultCode, data)
        if (requestCode != 4827 || resultCode != Activity.RESULT_OK) return
        val uri = data?.data ?: return
        if (uri.scheme != "content") return
        XavierMusic.copy(currentAccount, UUID.randomUUID().toString() + ".mp3",
            uri.lastPathSegment?.substringAfterLast('/'), null, 0.0, "audio/mpeg",
            { app.contentResolver.openInputStream(uri) }) { refresh() }
    }

    private fun choose(title: String, choices: List<String>, action: (Int) -> Unit) {
        val ctx = parentActivity ?: return
        showDialog(AlertDialog.Builder(ctx).setTitle(title)
            .setItems(choices.toTypedArray()) { _, index -> action(index) }.create())
    }

    private fun confirm(title: String, action: () -> Unit) {
        val ctx = parentActivity ?: return
        showDialog(AlertDialog.Builder(ctx).setTitle(title)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ -> action() }.create())
    }

    private fun create(track: String?) {
        val ctx = parentActivity ?: return
        val field = EditText(ctx).apply {
            setSingleLine()
            filters = arrayOf(InputFilter.LengthFilter(60))
            hint = tr("Название", "Name")
        }
        showDialog(AlertDialog.Builder(ctx).setTitle(tr("Новый плейлист", "New playlist"))
            .setView(field).setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val name = field.text.toString().trim()
                val key = "list:$name"
                if (name.isEmpty() || lists.any { it.equals(key, true) }) {
                    toast(tr("Укажите уникальное название", "Enter a unique name"))
                } else {
                    setMembers(key, listOfNotNull(track))
                    refresh()
                }
            }.create())
    }

    private fun add(key: String, track: String) {
        setMembers(key, (members(key) + track).distinct())
        refresh()
        toast(tr("Добавлено в плейлист", "Added to playlist"))
    }

    private fun options(track: Track) {
        val remove = if (playlist == null) tr("Удалить с устройства", "Delete offline copy")
            else tr("Убрать из плейлиста", "Remove from playlist")
        choose(track.title, listOf(tr("Добавить в плейлист", "Add to playlist"), remove)) { index ->
            if (index == 0) {
                val choices = lists.filterNot { track.key in members(it) }
                choose(track.title, listOf(tr("Создать плейлист", "New playlist")) +
                    choices.map { it.removePrefix("list:") }) {
                    if (it == 0) create(track.key) else add(choices[it - 1], track.key)
                }
            } else if (playlist != null) {
                setMembers(playlist, members(playlist) - track.key)
                refresh()
            } else confirm(tr("Удалить копию из библиотеки и всех плейлистов?",
                "Remove the offline copy from your library and all playlists?")) {
                if (track.file.delete() || !track.file.exists()) {
                    lists.forEach { setMembers(it, members(it) - track.key) }
                    prefs.edit().remove(track.key).apply()
                    refresh()
                } else toast(tr("Не удалось удалить файл", "Could not delete file"))
            }
        }
    }

    private companion object {
        val nextId = java.util.concurrent.atomic.AtomicInteger(-1000000000)
    }
}
