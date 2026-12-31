package app.glow.service

import android.accessibilityservice.AccessibilityService
import android.app.NotificationManager
import android.graphics.Rect
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.core.app.NotificationCompat
import app.glow.App
import app.glow.BuildConfig
import app.glow.R
import app.glow.core.Box
import app.glow.core.FeedHealth
import app.glow.core.FeedHit
import app.glow.core.FeedRule
import app.glow.core.Feeds
import app.glow.data.Settings
import app.glow.graph
import app.glow.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Notices when Reels, Shorts and the like are on screen, so that only they are covered.
 *
 * What it may do is kept as small as we can make it: Android sends it news only from the apps the
 * person picked, it asks those apps only for the few parts named in the rule files, it keeps and logs
 * nothing it sees, and it does two things only: it presses Back, and, for people who said yes to that as
 * well, it closes the floating video of an app that is blocked right now.
 */
class FeedService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val thread = HandlerThread("feeds").apply { start() }
    private val worker by lazy { Handler(thread.looper) }

    // Everything below is touched only on the worker thread: asking another app can take a while
    private var rules: Map<String, FeedRule> = emptyMap()
    private val seen = LinkedHashMap<Int, FeedRule>()
    private val health = HashMap<String, FeedHealth>()
    private var lastLook = 0L
    private val lookJob = Runnable { look() }
    /** Floating windows we asked to close, and how often. Android gives each new one a new number. */
    private val asked = HashMap<Int, Int>()

    override fun onServiceConnected() {
        instance = this
        scope.launch {
            graph.store.settings.map { watched(it) }.distinctUntilChanged().collect { r ->
                listenTo(r)
                worker.post { rules = r.associateBy { it.packageName }; seen.clear(); health.clear(); graph.engine.feed.value = null }
            }
        }
    }

    private fun watched(s: Settings): List<FeedRule> {
        val picked = if (s.feedConsent) s.feeds.mapNotNull(Feeds::byKey) else emptyList()
        // Test builds also accept the pretend feed that the automatic tests bring along
        val pretend = if (BuildConfig.DEBUG) picked.filter { it.key == "youtube" }.map { it.copy(packageName = "$packageName.test") } else emptyList()
        return picked + pretend
    }

    private fun listenTo(r: List<FeedRule>) {
        val info = serviceInfo ?: return
        // An empty list of apps would mean every app, so with nothing picked it listens for nothing at all
        info.eventTypes = if (r.isEmpty()) 0 else EVENTS
        info.packageNames = if (r.isEmpty()) arrayOf(packageName) else r.map { it.packageName }.toTypedArray()
        serviceInfo = info
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        val pkg = e.packageName?.toString() ?: return
        val window = e.windowId
        worker.post {
            val rule = rules[pkg] ?: return@post
            seen.remove(window)
            seen[window] = rule
            if (seen.size > MAX_WINDOWS) seen.remove(seen.keys.first())
            lookSoon()
        }
    }

    /** At once when it has been quiet, otherwise as soon as the last look is old enough. Never piles up. */
    private fun lookSoon(gap: Long = GAP_MS) {
        worker.removeCallbacks(lookJob)
        worker.postDelayed(lookJob, (lastLook + gap - SystemClock.uptimeMillis()).coerceAtLeast(0))
    }

    private fun look() {
        val hit = runCatching { find() }.onFailure { Log.w(TAG, "Could not look", it) }.getOrNull()
        lastLook = SystemClock.uptimeMillis()
        graph.engine.feed.value = hit
        if (hit != null) {
            if (!GuardService.running) GuardService.start(this)
            // Leaving an app sends us nothing, so keep checking that the feed is still there
            lookSoon(RECHECK_MS)
        }
    }

    /** Reads one thing from a floating window: which app it belongs to. */
    private fun closeBlockedFloating() {
        val floating = windows.filter { it.isInPictureInPictureMode }
        asked.keys.retainAll(floating.map { it.id }.toSet())
        for (w in floating) {
            val times = asked[w.id] ?: 0
            if (times >= MAX_ASKS) continue
            val root = w.root
            val pkg = root?.packageName?.toString()
            if (root == null || pkg == null) { Log.i(TAG, "A floating video did not say which app it belongs to"); continue }
            if (!graph.engine.blocks(pkg)) continue
            asked[w.id] = times + 1
            // Android lets accessibility services close these the way a person does by dragging it away
            Log.i(TAG, "Closing a floating video: ${root.performAction(AccessibilityNodeInfo.ACTION_DISMISS)}")
        }
    }

    private fun find(): FeedHit? {
        if (seen.isEmpty()) return null
        var hit: FeedHit? = null
        // Only windows that a picked app has told us about. We never open anyone else's.
        for (w in windows) {
            val rule = seen[w.id] ?: continue
            if (w.type != AccessibilityWindowInfo.TYPE_APPLICATION || w.isInPictureInPictureMode) continue
            val root = w.root ?: continue
            if (root.packageName?.toString() != rule.packageName) continue
            val screen = Rect().also(w::getBoundsInScreen).box()
            val found = rule.ids.firstNotNullOfOrNull { rule.find(root.byId(rule, it), screen) }
                ?: rule.labels.firstNotNullOfOrNull { rule.find(root.byLabel(it), screen) }
            checkHealth(rule, root, screen, found != null)
            if (found != null) hit = found
        }
        return hit
    }

    private fun AccessibilityNodeInfo.byId(rule: FeedRule, id: String, ok: (AccessibilityNodeInfo) -> Boolean = { true }): List<Box> =
        findAccessibilityNodeInfosByViewId("${rule.packageName}:id/$id").orEmpty().visible(ok)

    /** Android matches part of a label, so check that it is the whole one. */
    private fun AccessibilityNodeInfo.byLabel(label: String, ok: (AccessibilityNodeInfo) -> Boolean = { true }): List<Box> =
        findAccessibilityNodeInfosByText(label).orEmpty().visible { it.contentDescription?.toString() == label && ok(it) }

    /** Reads each part again first: Android's copy can be a moment old, and these views move. */
    private fun List<AccessibilityNodeInfo>.visible(ok: (AccessibilityNodeInfo) -> Boolean) =
        filter { it.refresh() && it.isVisibleToUser && ok(it) }.map { n -> Rect().also(n::getBoundsInScreen).box() }

    private fun Rect.box() = Box(left, top, right, bottom)

    private fun checkHealth(rule: FeedRule, root: AccessibilityNodeInfo, screen: Box, found: Boolean) {
        val s = graph.store.now
        if (found) {
            if (s.feedBroken.any { it.startsWith("${rule.key}:") }) graph.store.update { x -> x.copy(feedBroken = x.feedBroken.filterNot { it.startsWith("${rule.key}:") }.toSet()) }
        }
        val chosen: (AccessibilityNodeInfo) -> Boolean = { it.isSelected }
        val tab = !found && (rule.tabIds.any { id -> root.byId(rule, id, chosen).any { rule.isTab(it, screen) } } ||
            rule.tabLabels.any { l -> root.byLabel(l, chosen).any { rule.isTab(it, screen) } })
        if (!health.getOrPut(rule.key, ::FeedHealth).see(SystemClock.uptimeMillis(), tab, found)) {
            // Nothing else may happen on a feed page that does not load, so look again by ourselves
            if (tab) lookSoon(RECHECK_MS)
            return
        }
        @Suppress("DEPRECATION") // the replacement needs API 28
        val appVersion = runCatching { packageManager.getPackageInfo(rule.packageName, 0).versionCode }.getOrDefault(0)
        val key = "${rule.key}:${rule.version}:$appVersion"
        if (key !in s.feedBroken || key !in s.feedTold) graph.store.update { it.copy(feedBroken = it.feedBroken + key, feedTold = it.feedTold + key) }
        if (key !in s.feedTold) tell(rule)
    }

    private fun tell(rule: FeedRule) = getSystemService(NotificationManager::class.java).notify(
        NOTE_ID + Feeds.keys.indexOf(rule.key),
        NotificationCompat.Builder(this, App.CHANNEL_NEWS)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(tr(R.string.feed_missing_title, rule.feedName, rule.appName))
            .setContentText(tr(R.string.feed_missing_short))
            .setStyle(NotificationCompat.BigTextStyle().bigText(tr(R.string.feed_missing_long, rule.appName, rule.feedName)))
            .setContentIntent(GuardService.openApp(this))
            .setAutoCancel(true)
            .build(),
    )

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        instance = null
        graph.engine.feed.value = null
        scope.cancel()
        worker.removeCallbacksAndMessages(null)
        thread.quitSafely()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "Feeds"
        private const val NOTE_ID = 20
        private const val GAP_MS = 250L
        private const val RECHECK_MS = 1_000L
        private const val MAX_WINDOWS = 12
        private const val MAX_ASKS = 3
        private const val EVENTS = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or AccessibilityEvent.TYPE_VIEW_SCROLLED

        @Volatile private var instance: FeedService? = null
        val running: Boolean get() = instance != null

        /** The one thing it presses. Used when someone taps "Back to Instagram". */
        fun back(): Boolean = instance?.performGlobalAction(GLOBAL_ACTION_BACK) == true

        /** For when a picked app is open but quiet, such as right after unlocking the phone. */
        fun lookAgain(pkg: String?) {
            val s = instance ?: return
            s.worker.post { if (s.rules.containsKey(pkg) && SystemClock.uptimeMillis() - s.lastLook > RECHECK_MS) s.lookSoon() }
        }

        /** Call while a block is running and the person asked for this. */
        fun closeFloating() {
            val s = instance ?: return
            s.worker.post { runCatching { s.closeBlockedFloating() }.onFailure { Log.w(TAG, "Could not close it", it) } }
        }

        /** Gives the access back to Android. Turning it on again takes a visit to Android's settings. */
        fun turnOff() { instance?.disableSelf() }
    }
}
