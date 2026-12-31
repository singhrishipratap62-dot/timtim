package app.glow.service

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import app.glow.App
import app.glow.BuildConfig
import app.glow.R
import app.glow.graph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Ends a focus session, and says so, while the screen is off and [GuardService] is asleep.
 *
 * Android only promises an on-time alarm with a permission meant for alarm clocks, so this asks twice without it:
 * once with a window of ten minutes, and once in the way that also gets through deep sleep. The first to arrive wins.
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

        /** Call whenever a session may have started. Setting it again just replaces the earlier alarm. */
        fun set(c: Context) {
            val g = c.graph
            val left = g.store.now.session?.remainingMs(g.device.stamp()) ?: return
            val at = SystemClock.elapsedRealtime() + left + 500
            val alarms = c.getSystemService(AlarmManager::class.java)
            alarms.setWindow(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, WINDOW_MS, intent(c, 1))
            alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, intent(c, 2))
        }

        private fun intent(c: Context, code: Int) =
            PendingIntent.getBroadcast(c, code, Intent(c, SessionAlarm::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        fun tell(c: Context) {
            val n = NotificationCompat.Builder(c, App.CHANNEL_NEWS)
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle("Session complete!")
                .setContentText("${BuildConfig.MASCOT} is glowing at ${c.graph.engine.snapshot.value.score}%. Take a real break.")
                .setContentIntent(GuardService.openApp(c))
                .setAutoCancel(true)
                .build()
            c.getSystemService(NotificationManager::class.java).notify(NOTE_DONE, n)
        }
    }
}
