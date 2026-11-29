package com.kukovat.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.app.Notification
import android.os.Build
import androidx.work.Worker
import androidx.work.WorkerParameters

class MilestoneWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val ctx = applicationContext
        val store = Store(ctx)
        val c = store.contract() ?: return Result.success()
        val st = computeState(c)
        ContractWidget.updateAll(ctx)
        val reached = listOf(25, 50, 75, 90, 95, 100, 110).lastOrNull { st.percent >= it }
            ?: return Result.success()
        if (reached > store.notified) {
            if (notify(ctx, st)) store.notified = reached
        }
        return Result.success()
    }

    private fun notify(ctx: Context, st: ContractState): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel("milestones", "Вехи контракта", NotificationManager.IMPORTANCE_DEFAULT))
        val pi = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = Notification.Builder(ctx, "milestones")
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Контракт: ${st.percent.toInt()}%")
            .setContentText(stageText(stageOf(st)))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        nm.notify(1, n)
        return true
    }
}
