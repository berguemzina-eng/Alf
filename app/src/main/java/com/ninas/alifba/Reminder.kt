package com.ninas.alifba

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import java.util.Calendar

// يستقبل منبّه التذكير اليومي (وإعادة التشغيل بعد إقلاع الهاتف)
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Reminder.schedule(ctx)
        } else {
            Reminder.show(ctx)
        }
    }
}

// تذكير يومي لطيف بوقت يختاره الوالدان (لا يظهر إن فتح الطفل التطبيق اليوم)
object Reminder {
    private const val CHANNEL = "alifba_daily"
    private const val ACTION = "com.ninas.alifba.REMIND"

    // يطلب إذن الإشعارات (أندرويد 13+) ثم يستدعي الدالة بالنتيجة (يضبطه MainActivity)
    var askNotif: ((Boolean) -> Unit) -> Unit = { cb -> cb(true) }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("alifba", Context.MODE_PRIVATE)

    fun enabled(ctx: Context): Boolean = prefs(ctx).getBoolean("rem_on", false)
    fun hour(ctx: Context): Int = prefs(ctx).getInt("rem_h", 18)

    fun setEnabled(ctx: Context, on: Boolean) {
        prefs(ctx).edit().putBoolean("rem_on", on).apply()
        schedule(ctx)
    }

    fun setHour(ctx: Context, h: Int) {
        prefs(ctx).edit().putInt("rem_h", h).apply()
        schedule(ctx)
    }

    private fun pending(ctx: Context): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java).setAction(ACTION)
        return PendingIntent.getBroadcast(ctx, 77, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pending(ctx)
        am.cancel(pi)
        if (!enabled(ctx)) return
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, hour(ctx))
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        if (cal.timeInMillis <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1)
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
    }

    fun show(ctx: Context) {
        val p = prefs(ctx)
        if (!enabled(ctx)) return
        if (p.getInt("st_last", -1) == Progress.today()) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "تذكير يومي", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val open = PendingIntent.getActivity(
            ctx, 78,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val streak = p.getInt("st_count", 0)
        val body = if (streak > 0) "تَعَالَ نَتَعَلَّمْ اليَوْم! حَافِظْ عَلَى سِلْسِلَتِكَ 🔥 $streak" else "حَانَ وَقْتُ التَّعَلُّمِ وَالأَذْكَار 🌙"
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("أَلِف بَاء")
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try { nm.notify(5001, n) } catch (e: Exception) { }
    }
}
