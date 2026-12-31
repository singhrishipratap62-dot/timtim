package app.glow.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDateTime

class FeedsTest {
    private val window = Box(0, 0, 1080, 2400)
    private val rule = Feeds.byKey("youtube")!!
    private fun find(vararg b: Box) = rule.find(b.toList(), window)

    @Test fun `every rule file loads`() = assertEquals(Feeds.keys, Feeds.all.map { it.key })

    @Test fun `a full screen feed is covered to the bottom`() = assertEquals(2400, find(window)!!.coverTo)
    @Test fun `the app's tab bar stays free`() = assertEquals(2240, find(Box(0, 0, 1080, 2240))!!.coverTo)
    @Test fun `a sliver below is covered too`() = assertEquals(2400, find(Box(0, 0, 1080, 2380))!!.coverTo)
    @Test fun `a comment sheet does not count as a tab bar`() = assertEquals(2400, find(Box(0, 0, 1080, 1700))!!.coverTo)

    @Test fun `nothing found means nothing blocked`() = assertNull(find())
    @Test fun `a feed waiting off screen is not open`() {
        assertNull(find(Box(1080, 0, 2160, 2400)))
        assertNull(find(Box(0, 2400, 1080, 4800)))
    }
    @Test fun `a row of shorts on the home page is not the feed`() = assertNull(find(Box(0, 900, 1080, 1700)))
    @Test fun `a small floating player is not the feed`() = assertNull(find(Box(400, 1000, 1000, 2100)))
    @Test fun `half way through a swipe is not the feed yet`() = assertNull(find(Box(500, 0, 1580, 2400)))
    @Test fun `an empty window is ignored`() = assertNull(rule.find(listOf(window), Box(0, 0, 0, 0)))
    @Test fun `split screen is measured inside its own half`() {
        val half = Box(0, 1200, 1080, 2400)
        assertNotNull(rule.find(listOf(half), half))
        assertNull(rule.find(listOf(Box(0, 0, 1080, 1200)), half))
    }

    @Test fun `only the tab at the bottom counts as the tab`() {
        assertTrue(rule.isTab(Box(216, 2230, 432, 2400), window))
        assertFalse("a Shorts button on a channel page", rule.isTab(Box(216, 800, 432, 900), window))
        assertFalse("a whole bar", rule.isTab(Box(0, 2230, 1080, 2400), window))
    }

    @Test fun `a bad rule file is skipped`() {
        val good = "version=1\npackage=a\napp=A\nfeed=F\nids=x\nminWidth=0.9\nminHeight=0.6"
        assertNotNull(FeedRule.parse("k", good))
        assertNull(FeedRule.parse("k", ""))
        assertNull("no markers", FeedRule.parse("k", good.replace("ids=x", "ids= | ")))
        assertNull("would match small things", FeedRule.parse("k", good.replace("0.6", "0.1")))
        assertNull(FeedRule.parse("k", good.replace("version=1", "version=one")))
    }

    @Test fun `ids are plain names`() = Feeds.all.forEach { r ->
        (r.ids + r.tabIds).forEach { assertTrue("$it in ${r.key}", it.matches(Regex("[a-z0-9_]+"))) }
    }

    /** Android must be told the same apps, or the service would never hear from them (or hear from others). */
    @Test fun `the service listens to exactly these apps`() {
        val xml = listOf("..", ".").map { File(it, "app/src/main/res/xml/feed_service.xml") }.first { it.exists() }.readText()
        val named = Regex("android:packageNames=\"([^\"]+)\"").find(xml)!!.groupValues[1].split(",").toSet()
        assertEquals(Feeds.all.map { it.packageName }.toSet(), named)
        assertFalse("not an accessibility tool", xml.contains("isAccessibilityTool"))
    }

    @Test fun `a broken rule is noticed after a while`() {
        val h = FeedHealth()
        for (s in 0L..9L) assertFalse(h.see(s * 1000, tabSelected = true, found = false))
        assertTrue(h.see(10_000, tabSelected = true, found = false))
    }
    @Test fun `a slow start is not a broken rule`() {
        val h = FeedHealth()
        for (s in 0L..8L) h.see(s * 1000, tabSelected = true, found = false)
        assertFalse(h.see(9_000, tabSelected = true, found = true))
        assertFalse(h.see(12_000, tabSelected = true, found = false))
    }
    @Test fun `one late look is not enough`() {
        val h = FeedHealth()
        h.see(0, tabSelected = true, found = false)
        assertFalse(h.see(60_000, tabSelected = true, found = false))
    }

    private val now = Stamp(1_000_000, 1_000_000, 1)
    private val base = BlockInput("yt", emptySet(), emptySet(), 0, 45, null, emptyList(), null, now, LocalDateTime.of(2027, 1, 4, 12, 0))

    @Test fun `a feed is blocked even when its app has no limit`() {
        assertNull(BlockDecider.decide(base))
        assertEquals(BlockReason.SHORT_FEED, BlockDecider.decideFeed(base))
    }
    @Test fun `a break opens the feed too`() = assertNull(BlockDecider.decideFeed(base.copy(pass = BreakPass(now, MINUTE_MS))))
    @Test fun `a lock covers the feed as a lock`() =
        assertEquals(BlockReason.FOCUS_LOCK, BlockDecider.decideFeed(base.copy(session = FocusSession(now, 25 * MINUTE_MS, Pledge.TEN))))
    @Test fun `strict mode keeps feeds off while a block runs`() {
        assertFalse(StrictMode.allows(SettingChange.AllowFeed("youtube"), true, BlockReason.FOCUS_WINDOW))
        assertTrue(StrictMode.allows(SettingChange.AllowFeed("youtube"), false, null))
    }
    @Test fun `feed lines do not talk about closing the app`() {
        val c = Lines.candidates(Talk.HINGLISH, Goal.LESS_SCROLL, GlowStage.BRIGHT, 12, BlockReason.SHORT_FEED)
        assertTrue(c.size >= 6 && c.all { it.tag == LineTag.FEED })
    }
}
