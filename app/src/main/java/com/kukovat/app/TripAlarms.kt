package com.kukovat.app

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.media.RingtoneManager
import android.os.Build
import java.time.LocalDate

object TripAlarms {
    const val ACTION = "com.kukovat.app.TRIP_ALARM"
    private const val HOUR = 3_600_000L
    private const val MIN30 = 30 * 60_000L

    fun canExact(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    private fun pending(ctx: Context, code: Int, flags: Int, kind: String = "", title: String = "", text: String = ""): PendingIntent? {
        val i = Intent(ctx, AlarmReceiver::class.java).setAction(ACTION)
            .putExtra("kind", kind).putExtra("title", title).putExtra("text", text)
        return PendingIntent.getBroadcast(ctx, code, i, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    fun cancelAll(ctx: Context) {
        val store = Store(ctx)
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        store.alarmCodes.split(",").mapNotNull { it.toIntOrNull() }.forEach { code ->
            val pi = pending(ctx, code, PendingIntent.FLAG_NO_CREATE)
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }
        store.alarmCodes = ""
    }

    private fun set(ctx: Context, code: Int, at: Long, kind: String, title: String, text: String) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pending(ctx, code, PendingIntent.FLAG_UPDATE_CURRENT, kind, title, text) ?: return
        try {
            if (canExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun schedule(ctx: Context, trip: Trip) {
        cancelAll(ctx)
        val now = System.currentTimeMillis()
        val codes = mutableListOf<Int>()
        fun add(at: Long, kind: String, title: String, text: String) {
            if (at <= now) return
            val code = 7000 + codes.size
            codes.add(code)
            set(ctx, code, at, kind, title, text)
        }
        trip.segments.forEachIndexed { i, seg ->
            val dep = trip.departMs(i)
            val arr = trip.arriveMs(i)
            val route = listOf(seg.number, listOf(seg.from, seg.to).filter { it.isNotBlank() }.joinToString(" → "))
                .filter { it.isNotBlank() }.joinToString(" · ")
            when (seg.type) {
                Transport.PLANE -> {
                    add(dep - 3 * HOUR, "loud", "Скоро регистрация", route)
                    add(dep - HOUR, "alert", "Скоро посадка", route)
                }
                Transport.TAXI -> {}
                else -> add(dep - MIN30, "alert", "Пора на посадку", route)
            }
            add(dep, "tick", "", "")
            add(arr, "tick", "", "")
        }
        store(ctx).alarmCodes = codes.joinToString(",")
    }

    private fun store(ctx: Context) = Store(ctx)
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val kind = intent.getStringExtra("kind") ?: "tick"
        val pending = if (kind == "loud") goAsync() else null
        if (kind != "tick") {
            TripNotifier.alert(ctx, kind, intent.getStringExtra("title") ?: "", intent.getStringExtra("text") ?: "")
        }
        TripNotifier.refresh(ctx)
        ContractWidget.updateAll(ctx)
        if (pending != null) {
            TripNotifier.playLoud(ctx) { pending.finish() }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val store = Store(ctx)
        val trip = store.trip()
        if (trip != null) {
            TripAlarms.schedule(ctx, trip)
            TripNotifier.refresh(ctx)
        }
        JokeAlarm.schedule(ctx)
        ContractWidget.updateAll(ctx)
    }
}

object TripNotifier {
    private const val LIVE_ID = 100
    private const val ALERT_BASE = 200

    private fun nm(ctx: Context) = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun allowed(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun open(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 0, Intent(ctx, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    fun alert(ctx: Context, kind: String, title: String, text: String) {
        if (!allowed(ctx)) return
        val m = nm(ctx)
        val channel = if (kind == "loud") {
            // Звук играет сам приложением через громкость будильника, канал только вибрирует
            val c = NotificationChannel("trip_loud_v2", "Громкие напоминания о рейсе", NotificationManager.IMPORTANCE_HIGH)
            c.setSound(null, null)
            c.enableVibration(true)
            c.vibrationPattern = longArrayOf(0, 600, 300, 600, 300, 600)
            c
        } else {
            NotificationChannel("trip_alert_v1", "Напоминания о рейсе", NotificationManager.IMPORTANCE_HIGH)
        }
        m.createNotificationChannel(channel)
        val n = Notification.Builder(ctx, channel.id)
            .setSmallIcon(R.drawable.ic_stat_anchor)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open(ctx))
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .build()
        m.notify(ALERT_BASE + (System.currentTimeMillis() % 1000).toInt(), n)
    }

    /** Играет мелодию будильника на громкости будильника около 10 секунд. */
    fun playLoud(ctx: Context, onDone: () -> Unit) {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val r = RingtoneManager.getRingtone(ctx, uri)
            if (r == null) {
                onDone()
                return
            }
            r.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            if (Build.VERSION.SDK_INT >= 28) r.isLooping = true
            r.play()
            Handler(Looper.getMainLooper()).postDelayed({
                try {
                    r.stop()
                } catch (e: Exception) {
                }
                onDone()
            }, 10_000L)
        } catch (e: Exception) {
            onDone()
        }
    }

    fun cancelLive(ctx: Context) {
        nm(ctx).cancel(LIVE_ID)
    }

    /** Закреплённое уведомление с тикающим таймером. На Android 16+ просим показать его как «живое». */
    fun refresh(ctx: Context) {
        val store = Store(ctx)
        val phase = store.phase
        val trip = store.trip()
        if (trip == null || (phase != Phase.ROAD_HOME && phase != Phase.ROAD_SEA)) {
            cancelLive(ctx)
            return
        }
        if (!allowed(ctx)) return
        val now = System.currentTimeMillis()
        val ts = tripStatus(trip, now)
        if (ts.kind == Kind.DONE) {
            cancelLive(ctx)
            return
        }
        val seg = trip.segments[ts.seg]
        val v = tripView(ts, seg, phase == Phase.ROAD_HOME, LocalDate.now(), now)
        val route = listOf(seg.number, listOf(seg.from, seg.to).filter { it.isNotBlank() }.joinToString(" → "))
            .filter { it.isNotBlank() }.joinToString(" · ")
        val m = nm(ctx)
        val ch = NotificationChannel("trip_live_v1", "Дорога: таймер", NotificationManager.IMPORTANCE_DEFAULT)
        ch.setSound(null, null)
        ch.enableVibration(false)
        m.createNotificationChannel(ch)
        val b = Notification.Builder(ctx, "trip_live_v1")
            .setSmallIcon(R.drawable.ic_stat_anchor)
            .setContentTitle(v.headline)
            .setContentText(if (route.isEmpty()) v.line else route)
            .setSubText(v.unit)
            .setContentIntent(open(ctx))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(ts.targetMs)
            .setShowWhen(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
        try {
            Notification.Builder::class.java
                .getMethod("setRequestPromotedOngoing", java.lang.Boolean.TYPE)
                .invoke(b, true)
        } catch (_: Throwable) {
        }
        m.notify(LIVE_ID, b.build())
    }
}
