package app.glow.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import app.glow.R
import app.glow.graph
import app.glow.service.GuardService
import app.glow.tr
import app.glow.ui.MascotCanvas
import app.glow.ui.minutesText

class GlowWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        Thread {
            runCatching { context.graph.engine.refresh(); draw(context, manager, ids) }
            pending.finish()
        }.start()
        GuardService.start(context)
    }

    companion object {
        fun update(context: Context) {
            val m = AppWidgetManager.getInstance(context) ?: return
            val ids = m.getAppWidgetIds(ComponentName(context, GlowWidget::class.java))
            if (ids.isNotEmpty()) draw(context, m, ids)
        }

        private fun draw(context: Context, m: AppWidgetManager, ids: IntArray) {
            val snap = context.graph.engine.snapshot.value
            val s = context.graph.store.now
            val left = (s.budgetMinutes - snap.usedMinutes).coerceAtLeast(0)
            val v = RemoteViews(context.packageName, R.layout.widget).apply {
                setImageViewBitmap(R.id.widget_mascot, MascotCanvas.bitmap(snap.score, s.outfit, 240, 280))
                setTextViewText(R.id.widget_title, "${snap.score}%")
                setTextViewText(R.id.widget_sub, if (!snap.tracking) tr(R.string.widget_set_up) else if (left == 0) tr(R.string.widget_done) else tr(R.string.widget_left, minutesText(left)))
                setOnClickPendingIntent(R.id.widget_root, GuardService.openApp(context))
            }
            m.updateAppWidget(ids, v)
        }
    }
}
