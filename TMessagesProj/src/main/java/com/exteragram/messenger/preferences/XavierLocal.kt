package com.exteragram.messenger.preferences

import android.content.SharedPreferences
import android.content.Context
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.DialogObject
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.NotificationCenter as NC
import org.telegram.messenger.UserConfig
import java.util.TimeZone

object XavierLocal {
    fun prefs(account: Int): SharedPreferences = ApplicationLoader.applicationContext
        .getSharedPreferences("xavier_life_" + account, Context.MODE_PRIVATE)

    @JvmStatic fun clear(account: Int) {
        prefs(account).edit().clear().apply()
        LocalHistory.wipe(account)
        PetNotice.cancel(account)
    }

    @JvmStatic fun hide(account: Int, key: String): Boolean {
        val p = prefs(account)
        return p.getBoolean("ghost", false) && p.getBoolean(key, true)
    }

    // Calendar days, including the short and long days at daylight saving transitions.
    fun day(ms: Long = System.currentTimeMillis()): Int =
        ((ms + TimeZone.getDefault().getOffset(ms)) / 86400000L).toInt()

    fun visit(account: Int) {
        val p = prefs(account)
        val today = day()
        val previous = p.getInt("lastVisit", 0)
        if (p.getBoolean("remind", false) && p.getBoolean("track", false) &&
            java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) >= 22 &&
            p.getInt("reminded", 0) != today && p.all.any { (key, value) ->
                key.startsWith("date_") && value == today - 1 && p.getInt("days_" + key.removePrefix("date_"), 0) >= 3
            }) {
            p.edit().putInt("reminded", today).apply()
            android.widget.Toast.makeText(ApplicationLoader.applicationContext,
                "До полуночи меньше двух часов. Проверьте свои стрики", android.widget.Toast.LENGTH_LONG).show()
        }
        if (previous >= today) return
        val run = if (previous == today - 1) p.getInt("run", 0) + 1 else 1
        p.edit().putInt("lastVisit", today).putInt("run", run)
            .putInt("best", maxOf(run, p.getInt("best", 0))).apply()
    }

    fun mark(p: SharedPreferences, key: String, points: Int): Boolean {
        if (p.getInt(key, 0) == day()) return false
        p.edit().putInt(key, day()).putInt("xp", p.getInt("xp", 0) + points).apply()
        return true
    }

    private val lastTyped = mutableMapOf<Int, Long>()
    @JvmStatic fun typingChanged(account: Int, mc: MessagesController) {
        if (account != UserConfig.selectedAccount || ApplicationLoader.mainInterfacePaused ||
            !prefs(account).getBoolean("typingPop", false) || org.telegram.messenger.SharedConfig.appLocked) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - (lastTyped[account] ?: -20000L) < 12000L) return
        for (peer in mc.printingUsers.keys) {
            if (!DialogObject.isUserDialog(peer)) continue
            val status = mc.getPrintingString(peer, 0L, true) ?: continue
            val user = mc.getUser(peer) ?: continue
            lastTyped[account] = now
            android.widget.Toast.makeText(ApplicationLoader.applicationContext,
                org.telegram.messenger.UserObject.getUserName(user) + " · " + status, android.widget.Toast.LENGTH_SHORT).show()
            break
        }
    }

    private fun activity(account: Int, id: Long, sent: Boolean, timestamp: Long, messageId: Int) {
        val p = prefs(account)
        if (!p.getBoolean("track", false) || !DialogObject.isUserDialog(id) ||
            id == UserConfig.getInstance(account).clientUserId || day(timestamp) != day()) return
        val user = MessagesController.getInstance(account).getUser(id) ?: return
        if (user.bot || user.deleted || user.self) return
        val today = day()
        val mine = if (sent) "out_" else "in_"
        val other = if (sent) "in_" else "out_"
        if (messageId <= p.getInt("max_" + mine + id, 0)) return
        val edit = p.edit().putInt("max_" + mine + id, messageId)
        val bucket = "stat_" + id + "_" + (today % 30)
        val count = if (p.getInt(bucket + "_day", 0) == today) p.getInt(bucket, 0) else 0
        edit.putInt(bucket, count + 1).putInt(bucket + "_day", today)
            .putInt("total_$id", p.getInt("total_$id", 0) + 1)
        if (p.getInt(mine + id, 0) == today) { edit.apply(); return }
        edit.putInt(mine + id, today)
        if (p.getInt(other + id, 0) == today) {
            val run = if (p.getInt("date_" + id, 0) == today - 1) p.getInt("days_" + id, 0) + 1 else 1
            edit.putInt("date_" + id, today).putInt("days_" + id, run)
                .putInt("record_" + id, maxOf(run, p.getInt("record_" + id, 0)))
        }
        edit.apply()
    }

    @JvmStatic fun event(account: Int, event: Int, args: Array<out Any?>) {
        if (account < 0) return
        if (event == NC.appDidLogout) {
            clear(account)
            return
        }
        if (event == NC.messageReceivedByServer) {
            if (args.getOrNull(6) != true) (args.getOrNull(3) as? Long)?.let {
                activity(account, it, true, System.currentTimeMillis(), args.getOrNull(1) as? Int ?: return)
            }
            return
        }
        val p = prefs(account)
        val archive = p.getBoolean("archive", false)
        if (event == NC.messagesDeleted) {
            if (archive && args.getOrNull(2) != true) {
                val ids = (args.getOrNull(0) as? List<*>)?.filterIsInstance<Int>() ?: return
                val channel = (args.getOrNull(1) as? Number)?.toLong() ?: return
                LocalHistory.deleted(account, channel, ids)
            }
            return
        }
        if (!archive && (event != NC.didReceiveNewMessages || !p.getBoolean("track", false))) return
        if (event == NC.didReceiveNewMessages && args.getOrNull(2) == true) return
        if (event == NC.messagesDidLoad && args.getOrNull(14) != 0) return
        val items = args.getOrNull(if (event == NC.messagesDidLoad) 2 else 1) as? List<*> ?: return
        val copies = ArrayList<LocalHistory.Copy>()
        for (obj in items) {
            val msg = obj as? MessageObject ?: continue
            val m = msg.messageOwner ?: continue
            val id = msg.dialogId
            if (id == 0L || DialogObject.isEncryptedDialog(id) || msg.id <= 0 ||
                m.action != null || msg.isSponsored || m.peer_id == null) continue
            if (event == NC.didReceiveNewMessages && !msg.isOut) activity(account, id, false, m.date * 1000L, msg.id)
            if (!archive || msg.isOut || m.message.isNullOrBlank() || m.noforwards ||
                m.ttl != 0 || m.ttl_period != 0 || msg.isSecretMedia || (m.media?.ttl_seconds ?: 0) != 0) continue
            val mc = MessagesController.getInstance(account)
            if (mc.isPeerNoForwards(id) || (mc.getDialog(id)?.ttl_period ?: 0) != 0) continue
            val chat = if (id < 0) mc.getChat(-id) ?: continue else null
            val scope = when {
                id > 0 -> "private"
                chat?.broadcast == true && !chat.megagroup -> "channels"
                else -> "groups"
            }
            if (!p.getBoolean(scope + "_edit", scope == "private") && !p.getBoolean(scope + "_delete", scope == "private")) continue
            copies.add(LocalHistory.Copy(id, m.peer_id.channel_id, msg.id, m.edit_date, m.message.take(4096), scope))
        }
        if (copies.isNotEmpty()) LocalHistory.accept(account, copies)
    }
}
