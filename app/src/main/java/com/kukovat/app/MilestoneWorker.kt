package com.kukovat.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.time.LocalDate

class MilestoneWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val ctx = applicationContext
        val store = Store(ctx)
        ContractWidget.updateAll(ctx)
        TripNotifier.refresh(ctx)
        when (store.phase) {
            Phase.CONTRACT -> {
                val c = store.contract() ?: return Result.success()
                val st = computeState(c)
                val reached = listOf(25, 50, 75, 90, 95, 100, 110).lastOrNull { st.percent >= it }
                    ?: return Result.success()
                if (reached > store.notified) {
                    val ok = notify(
                        ctx, 1,
                        "Контракт: ${st.percent.toInt()}%",
                        stageText(stageOf(st))
                    )
                    if (ok) store.notified = reached
                }
            }
            Phase.HOME -> {
                val today = LocalDate.now()
                val hs = homeState(store.homeSinceDate(today), store.leaveTotal(), store.departureDate(), today)
                if (hs.soonSea && !store.callNotified) {
                    val ok = notify(
                        ctx, 2,
                        "Позвоним в компанию?",
                        "Отпуск подходит к концу. Самое время узнать про рейс."
                    )
                    if (ok) store.callNotified = true
                }
            }
            else -> {}
        }
        return Result.success()
    }

    private fun notify(ctx: Context, id: Int, title: String, text: String): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel("milestones", "Вехи контракта и отпуска", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val pi = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = Notification.Builder(ctx, "milestones")
            .setSmallIcon(R.drawable.ic_stat_anchor)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        nm.notify(id, n)
        return true
    }
}
