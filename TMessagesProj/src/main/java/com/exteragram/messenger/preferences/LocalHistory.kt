package com.exteragram.messenger.preferences

import android.database.sqlite.SQLiteDatabase
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLog
import java.io.File
import java.util.concurrent.Executors

/** All database work is serialized, including logout and explicit deletion. */
internal object LocalHistory {
    data class Copy(val peer: Long, val channel: Long, val id: Int, val edit: Int, val body: String, val scope: String)
    data class Entry(val peer: Long, val time: Long, val kind: Int, val body: String)
    private val queue = Executors.newSingleThreadExecutor()
    private fun file(a: Int) = File(ApplicationLoader.applicationContext.noBackupFilesDir, "xv_history_${a}.db")

    private fun run(a: Int, error: () -> Unit = {}, block: (SQLiteDatabase) -> Unit) {
        queue.execute {
            try {
                SQLiteDatabase.openOrCreateDatabase(file(a), null).use { db ->
                    db.rawQuery("PRAGMA secure_delete=ON", null).use { it.moveToFirst() }
                    db.execSQL("CREATE TABLE IF NOT EXISTS seen (peer INTEGER, ch INTEGER, mid INTEGER, ver INTEGER, body TEXT, stamp INTEGER, category TEXT, PRIMARY KEY(ch,mid))")
                    db.execSQL("CREATE TABLE IF NOT EXISTS log (peer INTEGER, stamp INTEGER, kind INTEGER, body TEXT)")
                    db.beginTransaction()
                    try {
                        val cutoff = System.currentTimeMillis() - 30L * 86400000
                        db.execSQL("DELETE FROM seen WHERE stamp < ?", arrayOf(cutoff))
                        db.execSQL("DELETE FROM log WHERE stamp < ?", arrayOf(cutoff))
                        block(db)
                        db.setTransactionSuccessful()
                    } finally { db.endTransaction() }
                }
            } catch (e: Exception) {
                FileLog.e(e)
                error()
            }
        }
    }

    private fun record(a: Int, db: SQLiteDatabase, peer: Long, kind: Int, text: String, scope: String) {
        val p = XavierLocal.prefs(a)
        val key = scope + if (kind == 0) "_delete" else "_edit"
        if (!p.getBoolean("archive", false) || !p.getBoolean(key, scope == "private")) return
        db.execSQL("INSERT INTO log VALUES(?,?,?,?)", arrayOf(peer, System.currentTimeMillis(), kind, text))
        val always = p.getStringSet("alwaysNotify", emptySet()).orEmpty().contains(peer.toString())
        if (always || p.getBoolean("notify", false) && p.getBoolean("alert_" + key, true)) {
            AndroidUtilities.runOnUIThread {
                if (!ApplicationLoader.mainInterfacePaused && !org.telegram.messenger.SharedConfig.appLocked &&
                    org.telegram.messenger.UserConfig.selectedAccount == a && p.getBoolean("archive", false)) {
                    android.widget.Toast.makeText(ApplicationLoader.applicationContext,
                        if (kind == 0) "Удалённое сообщение в архиве" else "Сохранена предыдущая версия",
                        android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun accept(a: Int, batch: List<Copy>) = run(a) { db ->
        val now = System.currentTimeMillis()
        for (m in batch) {
            var save = true
            db.rawQuery("SELECT ver,body FROM seen WHERE ch=? AND mid=?", arrayOf(m.channel.toString(), m.id.toString())).use { c ->
                if (c.moveToFirst()) {
                    val version = c.getInt(0)
                    val old = c.getString(1)
                    if (m.edit < version || old == m.body && version == m.edit) save = false
                    else if (old != m.body && m.edit > 0) {
                        record(a, db, m.peer, 1, old, m.scope)
                    }
                }
            }
            if (save) db.execSQL("INSERT OR REPLACE INTO seen VALUES(?,?,?,?,?,?,?)",
                arrayOf(m.peer, m.channel, m.id, m.edit, m.body, now, m.scope))
        }
        db.execSQL("DELETE FROM seen WHERE rowid IN (SELECT rowid FROM seen ORDER BY rowid DESC LIMIT -1 OFFSET 2000)")
        trim(db)
    }

    fun deleted(a: Int, channel: Long, ids: List<Int>) = run(a) { db ->
        for (id in ids) {
            db.rawQuery("SELECT peer,body,category FROM seen WHERE ch=? AND mid=?", arrayOf(channel.toString(), id.toString())).use { c ->
                if (c.moveToFirst()) record(a, db, c.getLong(0), 0, c.getString(1), c.getString(2))
            }
            db.execSQL("DELETE FROM seen WHERE ch=? AND mid=?", arrayOf(channel, id))
        }
        trim(db)
    }

    private fun trim(db: SQLiteDatabase) {
        db.execSQL("DELETE FROM log WHERE rowid IN (SELECT rowid FROM log ORDER BY rowid DESC LIMIT -1 OFFSET 500)")
    }

    fun list(a: Int, kind: Int, query: String, callback: (List<Entry>?) -> Unit) =
        run(a, { AndroidUtilities.runOnUIThread { callback(null) } }) { db ->
            val rows = ArrayList<Entry>()
            db.rawQuery("SELECT peer,stamp,kind,body FROM log ORDER BY rowid DESC", null).use { c ->
                while (c.moveToNext()) {
                    if (kind != 0 && kind != c.getInt(2) + 1) continue
                    val text = c.getString(3)
                    if (text.contains(query, ignoreCase = true)) rows.add(Entry(c.getLong(0), c.getLong(1), c.getInt(2), text))
                }
            }
            AndroidUtilities.runOnUIThread { callback(rows) }
        }

    fun wipe(a: Int) {
        queue.execute {
            val target = file(a)
            if (target.exists()) SQLiteDatabase.deleteDatabase(target)
        }
    }
}
