package com.tolonio.monitordados

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.tolonio.monitordados.DataUsage.fmt

class UsageWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        Thread {
            try {
                updateAll(context, DataUsage.snapshot(context))
                MonitorService.start(context)
            } finally {
                pending.finish()
            }
        }.start()
    }

    companion object {
        fun updateAll(ctx: Context, s: Snapshot?) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, UsageWidget::class.java))
            if (ids.isEmpty()) return

            val v = RemoteViews(ctx.packageName, R.layout.widget_usage)
            if (s == null) {
                v.setTextViewText(R.id.w_today, "—")
                v.setTextViewText(R.id.w_cycle, "Toque para liberar o acesso")
                v.setViewVisibility(R.id.w_bar, View.GONE)
            } else {
                v.setTextViewText(R.id.w_today, fmt(s.today))
                val cycle = if (s.planBytes > 0) {
                    "Ciclo: ${fmt(s.cycle)} de ${fmt(s.planBytes)} • ${s.daysLeft}d"
                } else {
                    "Ciclo: ${fmt(s.cycle)} • renova em ${s.daysLeft}d"
                }
                v.setTextViewText(R.id.w_cycle, cycle)
                if (s.planBytes > 0) {
                    v.setViewVisibility(R.id.w_bar, View.VISIBLE)
                    v.setProgressBar(R.id.w_bar, 100, s.percent.coerceAtMost(100), false)
                } else {
                    v.setViewVisibility(R.id.w_bar, View.GONE)
                }
            }
            v.setOnClickPendingIntent(R.id.w_root, Notifs.openApp(ctx))
            mgr.updateAppWidget(ids, v)
        }
    }
}
