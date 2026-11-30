package com.kukovat.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.LocalDate

class ContractWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, build(context)) }
    }

    companion object {
        fun build(ctx: Context): RemoteViews {
            val v = RemoteViews(ctx.packageName, R.layout.widget_contract)
            val store = Store(ctx)
            val today = LocalDate.now()
            var title = "Контракт"
            var days = "—"
            var sub = "Открой приложение и выбери дату"
            when (store.phase) {
                Phase.CONTRACT -> {
                    val c = store.contract()
                    if (c != null) {
                        val st = computeState(c, today)
                        val stage = stageOf(st)
                        title = headline(stage)
                        days = "${displayDays(st)} дн."
                        sub = stageText(stage)
                    }
                }
                Phase.HOME -> {
                    val hs = homeState(store.homeSinceDate(today), store.leaveTotal(), store.departureDate(), today)
                    val hv = homeView(hs, today)
                    title = hv.headline
                    days = "${hv.value} дн."
                    sub = hv.line
                }
                Phase.ROAD_HOME -> {
                    title = "В пути домой"
                    days = "🧳"
                    sub = "Скоро будешь дома"
                }
                Phase.ROAD_SEA -> {
                    title = "В пути на судно"
                    days = "🚢"
                    sub = "Скоро на борту"
                }
                Phase.NONE -> {}
            }
            v.setTextViewText(R.id.widget_title, title)
            v.setTextViewText(R.id.widget_days, days)
            v.setTextViewText(R.id.widget_sub, sub)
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
