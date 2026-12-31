package app.glow.service

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.util.DisplayMetrics
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.AbstractComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.glow.core.BlockReason
import app.glow.core.FeedHit
import app.glow.core.Feeds
import app.glow.core.Lines
import app.glow.graph
import app.glow.ui.BlockScreen
import app.glow.ui.BreakActivity
import app.glow.ui.GlowTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime

/** The full-screen block window. Ads and purchases never happen here, only inside [BreakActivity]. */
class BlockOverlay(private val context: Context) {
    private val windows = context.getSystemService(WindowManager::class.java)
    private val audio = context.getSystemService(AudioManager::class.java)
    private val quiet = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).build()
    private var root: Root? = null
    private var showing: Pair<String, BlockReason>? = null
    private var params: WindowManager.LayoutParams? = null
    private val scope = MainScope()
    private var leaving: Job? = null

    /** With [feed] only that part of the app is covered, and the app underneath keeps the Back button. */
    fun show(pkg: String, reason: BlockReason, feed: FeedHit? = null) {
        val (width, height) = sizeFor(feed)
        val old = root
        val p0 = params
        if (old != null && p0 != null && showing == pkg to reason && (p0.flags and NOT_FOCUSABLE != 0) == (feed != null)) {
            if (p0.height != height || p0.width != width) { p0.height = height; p0.width = width; runCatching { windows.updateViewLayout(old, p0) } }
            return
        }
        hide()
        val g = context.graph
        if (!g.device.canDrawOver()) return
        val snap = g.engine.snapshot.value
        val s = g.store.now
        val line = Lines.pick(s.talk, s.goal, snap.stage, LocalTime.now().hour, reason, snap.score, s.recentLines, System.nanoTime())
        g.store.update { it.copy(recentLines = (it.recentLines + line.text).takeLast(RECENT)) }
        val view = Root(context) {
            GlowTheme {
                BlockScreen(
                    appName = g.device.label(pkg), reason = reason, snapshot = snap, settings = s,
                    line = Lines.render(line, snap.score), stamp = g.device::stamp,
                    feedName = feed?.let { Feeds.byKey(it.key)?.feedName },
                    onBack = { if (feed == null) goHome() else leaveFeed() },
                    onBreak = {
                        context.startActivity(BreakActivity.intent(context, pkg, reason).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    },
                )
            }
        }
        val p = WindowManager.LayoutParams(
            width, height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or
                (if (feed != null) NOT_FOCUSABLE else 0),
            PixelFormat.OPAQUE,
        )
        p.gravity = Gravity.TOP or Gravity.LEFT
        // Cover the strips behind the clock and the navigation bar too; the screen keeps its own content clear of them
        if (Build.VERSION.SDK_INT >= 30) {
            p.fitInsetsTypes = 0
            p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        try {
            view.start()
            windows.addView(view, p)
            root = view
            showing = pkg to reason
            params = p
            // Most players pause when something else takes the sound, so a Reel does not talk on behind the screen
            audio.requestAudioFocus(quiet)
        } catch (e: RuntimeException) {
            Log.w("BlockOverlay", "Could not show the block screen", e)
            view.stop()
        }
    }

    fun hide() {
        val v = root ?: return
        root = null
        showing = null
        params = null
        leaving?.cancel()
        runCatching { windows.removeView(v) }
        v.stop()
        audio.abandonAudioFocusRequest(quiet)
    }

    private fun sizeFor(feed: FeedHit?): Pair<Int, Int> {
        if (feed == null) return WindowManager.LayoutParams.MATCH_PARENT to WindowManager.LayoutParams.MATCH_PARENT
        val m = DisplayMetrics()
        @Suppress("DEPRECATION") // the replacement needs API 30
        windows.defaultDisplay.getRealMetrics(m)
        // See FeedHit for why a hair of the feed stays free
        return minOf(feed.right, m.widthPixels) - HAIR_PX to minOf(feed.coverTo, m.heightPixels)
    }

    /** Presses Back inside the app, which leaves the feed. If the app won't go, the home screen always works. */
    private fun leaveFeed() {
        if (leaving?.isActive == true) return
        leaving = scope.launch {
            repeat(2) {
                if (!FeedService.back()) return@repeat
                // The guard closes this window, and with it this job, as soon as the feed is gone
                delay(LEAVE_MS)
            }
            goHome()
        }
    }

    /** Goes home. The window closes by itself once Android reports that the home screen is open. */
    private fun goHome() {
        context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** A Compose view that lives outside any activity needs its own lifecycle. */
    private inner class Root(c: Context, private val ui: @Composable () -> Unit) : AbstractComposeView(c), LifecycleOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val saved = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

        init {
            saved.performRestore(null)
            setViewTreeLifecycleOwner(this)
            setViewTreeSavedStateRegistryOwner(this)
        }

        fun start() { registry.currentState = Lifecycle.State.RESUMED }
        fun stop() { registry.currentState = Lifecycle.State.DESTROYED }

        @Composable
        override fun Content() = ui()

        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                if (event.action == KeyEvent.ACTION_UP) goHome()
                return true
            }
            return super.dispatchKeyEvent(event)
        }
    }

    private companion object {
        const val RECENT = 12
        const val HAIR_PX = 2
        const val LEAVE_MS = 1_500L
        const val NOT_FOCUSABLE = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
    }
}
