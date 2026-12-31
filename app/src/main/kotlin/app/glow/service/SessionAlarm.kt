package app.glow.service

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import app.glow.App
import app.glow.BuildConfig
import app.glow.R
import app.glow.graph
import app.glow.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Ends a focus session, and says so, while the screen is off and [GuardService] is asleep.
 *
 * Android only wakes a sleeping app on time with a permission meant for alarm clocks. This works without it and asks three times:
 * an exact alarm that needs our process to be alive, which the guard's notification keeps it; one with a window of ten
 * minutes; and one that also gets through deep sleep. The first to arrive wins. Only a phone in deep sleep (left lying
 * still for a long time) can still be a few minutes late.
 * An alarm that is no longer needed is harmless, because the engine finishes a session once and only when it is due.
 */
class SessionAlarm : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val wait = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (context.graph.engine.completeSessionIfDue()) tell(context)
            } finally {
                wait.finish()
            }
        }
    }

    companion object {
        const val NOTE_DONE = 2
        private const val WINDOW_MS = 10 * 60_000L

        private val worker by lazy { Handler(HandlerThread("session").apply { start() }.looper) }
        private var exact: AlarmManager.OnAlarmListener? = null

        /** Call whenever a session may have started. Setting it again just replaces the earlier alarm. */
        @Synchronized
        fun set(c: Context) {
            val g = c.graph
            val left = g.store.now.session?.remainingMs(g.device.stamp()) ?: return
            val at = SystemClock.elapsedRealtime() + left + 500
            val alarms = c.getSystemService(AlarmManager::class.java)
            exact?.let(alarms::cancel)
            val app = c.applicationContext
            // Android keeps the phone awake until this returns
            val finish = AlarmManager.OnAlarmListener { if (app.graph.engine.completeSessionIfDue()) tell(app) }
            exact = finish
            alarms.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, "session", finish, worker)
            alarms.setWindow(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, WINDOW_MS, intent(c, 1))
            alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, intent(c, 2))
        }

        private fun intent(c: Context, code: Int) =
            PendingIntent.getBroadcast(c, code, Intent(c, SessionAlarm::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        fun tell(c: Context) {
            val n = NotificationCompat.Builder(c, App.CHANNEL_NEWS)
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(tr(R.string.session_done_title))
                .setContentText(tr(R.string.session_done_text, BuildConfig.MASCOT, c.graph.engine.snapshot.value.score))
                .setContentIntent(GuardService.openApp(c))
                .setAutoCancel(true)
                .build()
            c.getSystemService(NotificationManager::class.java).notify(NOTE_DONE, n)
        }
    }
}
