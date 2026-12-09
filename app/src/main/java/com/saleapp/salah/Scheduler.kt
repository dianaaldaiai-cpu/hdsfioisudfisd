package com.saleapp.salah

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat

/** Alarms at each adhan, then follow-ups 10 and 20 minutes later until the user taps "صليت". */
object Scheduler {
    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun alarmPi(ctx: Context, pid: String, name: String, step: Int, code: String = "$pid#$step"): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, code.hashCode(),
            Intent(ctx, AlarmReceiver::class.java).putExtra("pid", pid).putExtra("name", name).putExtra("step", step),
            FLAGS,
        )

    private fun set(ctx: Context, at: Long, pi: PendingIntent) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val show = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), FLAGS)
        try {
            am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi)
        } catch (e: SecurityException) {
            // No exact-alarm permission on this device: fall back to an approximate alarm instead of crashing.
            try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) } catch (e2: SecurityException) { }
        }
    }

    fun scheduleAll(ctx: Context) {
        val m = Model(ctx)
        val now = System.currentTimeMillis()
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (d in 0..3) for (e in m.events(d, now).filter { it.p.isPrayer }) for (step in 0..2) {
            val at = e.at + step * 600_000L
            if (at <= now) continue
            val pi = alarmPi(ctx, e.id, e.p.ar, step)
            if (m.isDone(e.id)) am.cancel(pi) else set(ctx, at, pi)
        }
    }

    fun cancelFollowUps(ctx: Context, pid: String) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (step in 0..2) am.cancel(alarmPi(ctx, pid, "", step))
        am.cancel(alarmPi(ctx, pid, "", 1, "$pid#snooze"))
    }

    fun snooze(ctx: Context, pid: String, name: String) {
        set(ctx, System.currentTimeMillis() + 300_000L, alarmPi(ctx, pid, name, 1, "$pid#snooze"))
    }

    fun test(ctx: Context) {
        set(ctx, System.currentTimeMillis() + 5_000L, alarmPi(ctx, "test", "(تجربة)", 0))
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val pid = intent.getStringExtra("pid") ?: return
        val name = intent.getStringExtra("name") ?: ""
        val step = intent.getIntExtra("step", 0)
        if (Model(ctx).isDone(pid)) return

        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel("salah", "مواقيت الصلاة", NotificationManager.IMPORTANCE_HIGH).apply { enableVibration(true) }
            )
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("pid", pid)
        val openPi = PendingIntent.getActivity(ctx, pid.hashCode(), open, flags)
        fun action(a: String) = PendingIntent.getBroadcast(
            ctx, (a + pid).hashCode(),
            Intent(ctx, ActionReceiver::class.java).setAction(a).putExtra("pid", pid).putExtra("name", name), flags,
        )
        val text = when (step) {
            0 -> "حان وقت صلاة $name. روح صلّ يا حلو."
            1 -> "لسا ما صليت $name؟ قم صلّ يا حلو."
            else -> "صلاة $name تنتظرك. لا تأخرها أكثر."
        }
        val n = NotificationCompat.Builder(ctx, "salah")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("روح صلّ يا حلو").setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH).setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true).setContentIntent(openPi).setFullScreenIntent(openPi, true)
            .addAction(0, "صليت", action("DONE")).addAction(0, "ذكرني بعد 5 دقائق", action("SNOOZE"))
            .build()
        try { nm.notify(pid.hashCode(), n) } catch (e: SecurityException) { }

        // With "display over other apps" allowed, open the app on top of whatever is running.
        if (Settings.canDrawOverlays(ctx)) try { ctx.startActivity(open) } catch (e: Exception) { }
    }
}

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val pid = intent.getStringExtra("pid") ?: return
        when (intent.action) {
            "DONE" -> Model(ctx).markDone(pid)
            "SNOOZE" -> Scheduler.snooze(ctx, pid, intent.getStringExtra("name") ?: "")
        }
        (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(pid.hashCode())
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) { Scheduler.scheduleAll(ctx) }
}
