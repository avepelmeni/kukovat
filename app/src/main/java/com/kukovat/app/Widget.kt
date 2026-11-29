package com.kukovat.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class ContractWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, build(context)) }
    }

    companion object {
        fun build(ctx: Context): RemoteViews {
            val v = RemoteViews(ctx.packageName, R.layout.widget_contract)
            val c = Store(ctx).contract()
            if (c == null) {
                v.setTextViewText(R.id.widget_title, "Контракт")
                v.setTextViewText(R.id.widget_days, "—")
                v.setTextViewText(R.id.widget_sub, "Открой приложение и выбери дату")
            } else {
                val st = computeState(c)
                val stage = stageOf(st)
                v.setTextViewText(R.id.widget_title, headline(stage))
                v.setTextViewText(R.id.widget_days, "${displayDays(st)} дн.")
                v.setTextViewText(R.id.widget_sub, stageText(stage))
            }
            val pi = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            v.setOnClickPendingIntent(R.id.widget_root, pi)
            return v
        }

        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, ContractWidget::class.java))
            ids.forEach { mgr.updateAppWidget(it, build(ctx)) }
        }
    }
}
