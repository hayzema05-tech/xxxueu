package com.exteragram.messenger.preferences

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.R
import org.telegram.ui.LaunchActivity

internal object PetNotice {
    private const val CHANNEL = "xavier_pet_local"
    private const val BASE = 751920
    fun cancel(account: Int) = NotificationManagerCompat.from(ApplicationLoader.applicationContext).cancel(BASE + account)
    fun update(account: Int): Boolean {
        val p = XavierLocal.prefs(account)
        if (!p.getBoolean("notice", false)) {
            cancel(account)
            return true
        }
        val ctx = ApplicationLoader.applicationContext
        val manager = NotificationManagerCompat.from(ctx)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= 26) {
            val service = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            service.createNotificationChannel(NotificationChannel(CHANNEL, "Питомец Xaviergram", NotificationManager.IMPORTANCE_LOW))
            if (service.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE) return false
        }
        val intent = Intent(ctx, LaunchActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val open = PendingIntent.getActivity(ctx, BASE + account, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val fed = p.getInt("feed", 0) == XavierLocal.day()
        val happy = p.getInt("stroke", 0) == XavierLocal.day()
        val status = if (happy && fed) "Мурчу от счастья" else if (fed) "Погладь меня!" else "Пора перекусить"
        val note = NotificationCompat.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.xv_pet)
            .setContentTitle(p.getString("pet", "Луна")).setContentText("$status · Уровень ${1 + p.getInt("xp", 0) / 50}")
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true).setContentIntent(open)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).build()
        return try { manager.notify(BASE + account, note); true } catch (_: SecurityException) { false }
    }
}
