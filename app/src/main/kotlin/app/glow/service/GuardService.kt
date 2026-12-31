package app.glow.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.glow.App
import app.glow.BuildConfig
import app.glow.R
import app.glow.Snapshot
import app.glow.core.BlockReason
import app.glow.graph
import app.glow.ui.MainActivity
import app.glow.ui.minutesText
import app.glow.widget.GlowWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Watches which app is open while the screen is on, and shows the block screen when a rule says so.
 * Sleeps completely while the screen is off.
 */
class GuardService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var loop: Job? = null
    private lateinit var overlay: BlockOverlay
    private var lastRefresh = 0L
    private var lastWidget = ""

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action == Intent.ACTION_SCREEN_OFF) { loop?.cancel(); loop = null; overlay.hide() } else startLoop()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        overlay = BlockOverlay(this)
        ContextCompat.registerReceiver(
            this, screen,
            IntentFilter().apply { addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF) },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            ServiceCompat.startForeground(this, NOTE_ID, note(graph.engine.snapshot.value), if (android.os.Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0)
        } catch (e: RuntimeException) {
            // Android can refuse a start from the background; the next app open or reboot tries again
            Log.w(TAG, "Could not start in the foreground", e)
            stopSelf()
            return START_NOT_STICKY
        }
        running = true
        if (graph.device.screenOn) startLoop()
        return START_STICKY
    }

    private fun startLoop() {
        if (loop?.isActive == true) return
        lastRefresh = 0
        loop = scope.launch {
            while (isActive) {
                tick()
                delay(TICK_MS)
            }
        }
    }

    private suspend fun tick() {
        val g = graph
        if (!g.store.now.needsGuard) return stopSelf()
        val result = withContext(Dispatchers.Default) {
            runCatching {
                val done = g.engine.completeSessionIfDue()
                val now = System.currentTimeMillis()
                val (pkg, _) = g.engine.check()
                val every = if (g.engine.isChosen(pkg)) 5_000L else 30_000L
                if (now - lastRefresh > every || now < lastRefresh) {
                    g.engine.refresh()
                    lastRefresh = now
                }
                Triple(done, g.engine.check(), g.engine.snapshot.value)
            }.onFailure { Log.w(TAG, "Check failed", it) }.getOrNull()
        } ?: return
        val (done, open, snap) = result
        if (done) sessionDone(snap)
        val (pkg, reason) = open
        if (reason != null && pkg != null && snap.tracking) overlay.show(pkg, reason) else overlay.hide()
        updateOutside(snap)
    }

    private fun updateOutside(s: Snapshot) {
        val key = "${s.day}|${s.score}|${s.usedMinutes}|${s.rule}|${s.tracking}|${graph.store.now.outfit}|${graph.store.now.budgetMinutes}"
        if (key == lastWidget) return
        lastWidget = key
        getSystemService(NotificationManager::class.java).notify(NOTE_ID, note(s))
        GlowWidget.update(this)
    }

    private fun note(s: Snapshot): Notification {
        val left = (graph.store.now.budgetMinutes - s.usedMinutes).coerceAtLeast(0)
        val text = when {
            !s.tracking -> "Usage access is off. Tap to fix it."
            s.rule == BlockReason.FOCUS_LOCK || s.rule == BlockReason.FOCUS_SESSION -> "Focus session running"
            s.rule == BlockReason.FOCUS_WINDOW -> "Focus hours are on"
            s.rule == BlockReason.BUDGET_SPENT -> "Today's limit is used up"
            else -> "${minutesText(left)} left today"
        }
        return NotificationCompat.Builder(this, App.CHANNEL_GUARD)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle("Glow ${s.score}%")
            .setContentText(text)
            .setContentIntent(openApp(this))
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun sessionDone(s: Snapshot) {
        val n = NotificationCompat.Builder(this, App.CHANNEL_NEWS)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle("Session complete!")
            .setContentText("${BuildConfig.MASCOT} is glowing at ${s.score}%. Take a real break.")
            .setContentIntent(openApp(this))
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java).notify(NOTE_DONE, n)
    }

    override fun onDestroy() {
        running = false
        unregisterReceiver(screen)
        overlay.hide()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "Guard"
        private const val NOTE_ID = 1
        private const val NOTE_DONE = 2
        private const val TICK_MS = 1_000L

        /** For the "is it running?" line in the app. Same process, so a plain flag is enough. */
        @Volatile var running = false
            private set

        fun openApp(c: Context): PendingIntent = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)

        /** Starts the guard if there is something to guard. Call it whenever the app is on screen. */
        fun start(c: Context) {
            val g = c.graph
            if (!g.store.now.needsGuard || !g.device.hasUsageAccess()) return
            runCatching { ContextCompat.startForegroundService(c, Intent(c, GuardService::class.java)) }
                .onFailure { Log.w(TAG, "Start refused", it) }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) GuardService.start(context)
    }
}
