package com.kukovat.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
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
            var timerTarget = -1L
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
                Phase.ROAD_HOME, Phase.ROAD_SEA -> {
                    val toHome = store.phase == Phase.ROAD_HOME
                    val trip = store.trip()
                    if (trip == null) {
                        title = if (toHome) "В пути домой" else "В пути на судно"
                        days = if (toHome) "🧳" else "🚢"
                        sub = if (toHome) "Скоро будешь дома" else "Скоро на борту"
                    } else {
                        val now = System.currentTimeMillis()
                        val ts = tripStatus(trip, now)
                        val tv = tripView(ts, trip.segments[ts.seg], toHome, today, now)
                        title = tv.headline
                        sub = tv.line
                        if (ts.kind == Kind.DONE) {
                            days = "🏁"
                        } else {
                            timerTarget = ts.targetMs
                        }
                    }
                }
                Phase.NONE -> {}
            }
            v.setTextViewText(R.id.widget_title, title)
            v.setTextViewText(R.id.widget_days, days)
            v.setTextViewText(R.id.widget_sub, sub)
            if (timerTarget > 0) {
                v.setViewVisibility(R.id.widget_days, View.GONE)
                v.setViewVisibility(R.id.widget_timer, View.VISIBLE)
                v.setChronometerCountDown(R.id.widget_timer, true)
                v.setChronometer(
                    R.id.widget_timer,
                    SystemClock.elapsedRealtime() + (timerTarget - System.currentTimeMillis()),
                    null,
                    true
                )
            } else {
                v.setViewVisibility(R.id.widget_timer, View.GONE)
                v.setViewVisibility(R.id.widget_days, View.VISIBLE)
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
