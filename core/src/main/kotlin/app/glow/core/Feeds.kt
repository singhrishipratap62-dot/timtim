package app.glow.core

import java.util.Properties

/** A box on the screen, in pixels. */
data class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width get() = (right - left).coerceAtLeast(0)
    val height get() = (bottom - top).coerceAtLeast(0)
    fun inside(o: Box) = Box(maxOf(left, o.left), maxOf(top, o.top), minOf(right, o.right), minOf(bottom, o.bottom))
    fun holds(x: Int, y: Int) = x in left until right && y in top until bottom
}

/**
 * A short-video feed that is open right now. The cover goes from the top of the screen to [coverTo].
 *
 * It must leave a hair of the feed itself free, just left of [right]: Android calls a view invisible once
 * other windows hide all of it, and then we could no longer tell whether the feed is still open.
 */
data class FeedHit(val key: String, val packageName: String, val coverTo: Int, val right: Int)

/**
 * How to spot one app's endless short videos, read from a rule file in resources/feeds.
 *
 * Other apps change without telling us, so a rule must fail safe: when nothing matches, nothing is
 * blocked. It is never enough that a marker exists. It must fill most of the window, because these
 * apps also keep the feed ready off screen and show small rows of short videos on their home page.
 */
data class FeedRule(
    val key: String,
    val packageName: String,
    val appName: String,
    /** What the app calls it: Reels, Shorts, Spotlight. */
    val feedName: String,
    val version: Int,
    /** View ids inside the app, without the package in front. */
    val ids: List<String>,
    /** Exact screen-reader labels, for apps that hide their ids. */
    val labels: List<String>,
    /** The feed's own tab. Only used to notice that the rule stopped working. */
    val tabIds: List<String>,
    val tabLabels: List<String>,
    val minWidth: Double,
    val minHeight: Double,
) {
    /** [boxes] are the visible views that carry one of our markers. Null means this is not the feed. */
    fun find(boxes: List<Box>, window: Box): FeedHit? {
        if (window.width == 0 || window.height == 0) return null
        val x = (window.left + window.right) / 2
        val y = (window.top + window.bottom) / 2
        val feed = boxes.map { it.inside(window) }.filter {
            it.holds(x, y) && it.width >= window.width * minWidth && it.height >= window.height * minHeight
        }.maxByOrNull { it.height } ?: return null
        // Leave the app's own tab bar free, so someone who lands on the feed can still go to their messages
        val below = window.bottom - feed.bottom
        val tabBar = below >= window.height * TAB_BAR_MIN && below <= window.height * TAB_BAR_MAX
        return FeedHit(key, packageName, if (tabBar) feed.bottom else window.bottom, feed.right)
    }

    /** The app's own tab for this feed sits at the bottom. A "Shorts" button on a channel page does not. */
    fun isTab(box: Box, window: Box): Boolean = box.top >= window.bottom - window.height * TAB_BAR_MAX && box.width < window.width / 2

    companion object {
        const val TAB_BAR_MIN = 0.03
        const val TAB_BAR_MAX = 0.16

        /** Null when the file is not usable. One broken file must never stop the others, or the app. */
        fun parse(key: String, text: String): FeedRule? = runCatching {
            val p = Properties().apply { load(text.reader()) }
            fun need(k: String) = p.getProperty(k)?.trim()?.takeIf { it.isNotEmpty() } ?: error("$key: no $k")
            fun list(k: String) = p.getProperty(k).orEmpty().split("|").map { it.trim() }.filter { it.isNotEmpty() }
            fun share(k: String) = need(k).toDouble().also { require(it in 0.5..1.0) { "$key: $k is too loose" } }
            FeedRule(
                key, need("package"), need("app"), need("feed"), need("version").toInt(),
                list("ids"), list("labels"), list("tab.ids"), list("tab.labels"), share("minWidth"), share("minHeight"),
            ).also { require(it.ids.isNotEmpty() || it.labels.isNotEmpty()) { "$key: nothing to look for" } }
        }.getOrNull()
    }
}

object Feeds {
    /** In the order the app lists them. Each has a file resources/feeds/<key>.properties. */
    val keys = listOf("instagram", "youtube", "snapchat", "facebook")

    val all: List<FeedRule> by lazy {
        keys.mapNotNull { k ->
            Feeds::class.java.getResourceAsStream("/feeds/$k.properties")?.use { FeedRule.parse(k, it.readBytes().decodeToString()) }
        }
    }

    fun byKey(key: String): FeedRule? = all.firstOrNull { it.key == key }
}

/**
 * Notices that a rule has stopped working: the feed's own tab is selected, yet the feed is not found.
 * That has to last a while, because a tab is selected a moment before its videos arrive.
 */
class FeedHealth {
    private var since: Long? = null
    private var looks = 0

    /** True when it is time to tell the person. The caller makes sure they hear it only once. */
    fun see(nowMs: Long, tabSelected: Boolean, found: Boolean): Boolean {
        if (found || !tabSelected) { since = null; looks = 0; return false }
        val start = since ?: nowMs.also { since = it }
        looks++
        return looks >= MIN_LOOKS && nowMs - start >= WAIT_MS
    }

    companion object {
        const val WAIT_MS = 10_000L
        const val MIN_LOOKS = 5
    }
}
