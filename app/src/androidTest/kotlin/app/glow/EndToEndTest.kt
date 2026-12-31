package app.glow

import android.app.NotificationManager
import android.app.UiAutomation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.UiScrollable
import androidx.test.uiautomator.UiSelector
import androidx.test.uiautomator.Until
import app.glow.core.FocusSession
import app.glow.core.Outfit
import app.glow.core.Pledge
import app.glow.core.RestrictedSettings
import app.glow.data.Settings
import app.glow.service.FeedService
import app.glow.service.GuardService
import app.glow.service.SessionAlarm
import app.glow.share.ShareCard
import app.glow.ui.MascotCanvas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.io.File
import java.time.LocalDate

/**
 * Drives the real app on an emulator, opens a real other app and checks that it is really blocked.
 * Saves screenshots to the app's external files folder; tools/emulator-test.sh collects them.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class EndToEndTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val c: Context = inst.targetContext
    // Without this flag Android switches off every accessibility service during a test, ours included
    private val d = Configurator.getInstance().run { uiAutomationFlags = KEEP_SERVICES; UiDevice.getInstance(inst) }
    private val g get() = c.graph
    private val shots = File(c.getExternalFilesDir(null), "shots").apply { mkdirs() }

    /** Any ordinary app will do; which ones exist differs between emulator images. */
    private val target by lazy {
        val all = g.device.apps().map { it.packageName }
        listOf("com.android.chrome", "com.google.android.calendar", "com.google.android.deskclock", "com.android.deskclock").firstOrNull { it in all } ?: all.first()
    }

    @Before
    fun setUp() {
        d.wakeUp()
        d.executeShellCommand("wm dismiss-keyguard")
        d.executeShellCommand("appops set ${c.packageName} GET_USAGE_STATS allow")
        d.executeShellCommand("appops set ${c.packageName} SYSTEM_ALERT_WINDOW allow")
        if (android.os.Build.VERSION.SDK_INT >= 33) d.executeShellCommand("pm grant ${c.packageName} android.permission.POST_NOTIFICATIONS")
        d.pressHome()
    }

    private fun shot(name: String) {
        d.waitForIdle(1500)
        Thread.sleep(700) // the new screen can still be fading in
        val f = File(shots, "$name.png")
        if (d.takeScreenshot(f) && f.length() > 0) return
        // The Android 8 emulator refuses the normal way, so ask its own screenshot tool
        ParcelFileDescriptor.AutoCloseInputStream(inst.getUiAutomation(KEEP_SERVICES).executeShellCommand("screencap -p")).use { i -> f.outputStream().use { o -> i.copyTo(o) } }
        assertTrue("No picture of $name", f.length() > 0)
    }

    private fun open(pkg: String) {
        val i = c.packageManager.getLaunchIntentForPackage(pkg)!!.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        c.startActivity(i)
    }

    private fun see(text: String, ms: Long = 10_000): UiObject2? = d.wait(Until.findObject(By.textContains(text)), ms)

    /** Scrolls slowly down until the text shows, then back up in case it slipped past. Android's own scroller can fly past it. */
    private fun find(text: String): Boolean {
        val x = d.displayWidth / 2; val h = d.displayHeight
        for (down in listOf(true, false)) repeat(14) {
            if (d.hasObject(By.textContains(text))) return true
            val low = h * 13 / 20; val high = h * 7 / 20
            d.swipe(x, if (down) low else high, x, if (down) high else low, 120); d.waitForIdle(1_000)
        }
        return d.hasObject(By.textContains(text))
    }

    /** Finds text, scrolling down if it is below the fold on a small screen. */
    private fun tap(text: String) {
        var o = see(text, 4_000)
        if (o == null) {
            find(text)
            o = see(text, 3_000)
        }
        if (o == null) shot("missing-" + text.filter { it.isLetterOrDigit() })
        assertNotNull("'$text' should be on screen", o)
        // A tap on something that is still moving lands beside it
        var at = o!!.visibleBounds
        for (i in 1..20) { Thread.sleep(150); val now = o.visibleBounds; if (now == at) break; at = now }
        o.click()
        d.waitForIdle()
    }

    /** The break has begun and the other app is really in front, with nothing over it. */
    private fun assertOpened() {
        val end = System.currentTimeMillis() + 10_000
        while (g.store.now.pass == null && System.currentTimeMillis() < end) Thread.sleep(200)
        assertNotNull("the break starts", g.store.now.pass)
        assertTrue("$target opens", d.wait(Until.hasObject(By.pkg(target).depth(0)), 15_000))
        Thread.sleep(5_000)
        assertNull("no block during a break", d.findObject(By.text("Back to focus")))
        assertTrue("$target stays open", d.hasObject(By.pkg(target).depth(0)))
    }

    private fun ready(change: (Settings) -> Settings = { it }) = inst.runOnMainSync {
        g.store.update { change(it.copy(onboarded = true, disclosureAccepted = true, age = app.glow.core.AgeBand.ADULT, apps = listOf(target), session = null, pass = null, isPro = false, since = LocalDate.now().toEpochDay())) }
    }

    @Test
    fun a_onboarding() {
        inst.runOnMainSync { g.store.update { Settings() } }
        open(c.packageName)
        assertNotNull(see("Namaste")); shot("01-welcome")
        tap("Let's start"); tap("Prepare for an exam"); shot("02-goal")
        tap("Next"); assertNotNull(see("Are you 18")); shot("03-age")
        tap("Yes, 18"); tap("Next"); assertNotNull(see("How much is enough")); shot("04-budget")
        tap("Next"); assertNotNull(see("Before I start watching")); shot("05-disclosure")
        tap("I agree"); assertNotNull(see("Usage access")); shot("06-access")
        tap("Choose my apps")
        assertNotNull("home opens", see("Choose apps to limit")); shot("07-home-empty")
        assertTrue(g.store.now.onboarded && g.store.now.disclosureAccepted)
        tap("Choose apps to limit"); assertNotNull(see("Your daily limit"))
        assertTrue("the app list loads", d.wait(Until.gone(By.textStartsWith("Looking at your apps")), 15_000)); shot("08-limits")
    }

    @Test
    fun b_sessionBlocksTheApp() {
        ready()
        open(c.packageName)
        tap("Focus"); assertNotNull(see("Focus session")); shot("10-focus")
        tap("Start 25 min"); assertNotNull(see("End early")); shot("11-running")
        assertTrue("guard runs", GuardService.running)

        open(target)
        assertNotNull("block screen over $target", see("Back to focus", 20_000)); shot("12-blocked")
        tap("Back to focus")
        assertTrue("block screen leaves with the app", d.wait(Until.gone(By.text("Back to focus")), 10_000))

        open(target)
        assertNotNull(see("Back to focus", 20_000))
        tap("I need a short break"); assertNotNull(see("Take a short break?")); shot("13-break")
        tap("breathe 1 minute"); Thread.sleep(1500); shot("14-breathe")
        assertNotNull(see("Type this to open", 75_000)); shot("15-type")
        val line = app.glow.core.Lines.typingSentences(g.store.now.talk).first { d.hasObject(By.text(it)) }
        d.findObject(By.clazz("android.widget.EditText")).text = line
        tap("Open for 5 minutes")
        assertOpened(); shot("16-on-break")
        inst.runOnMainSync { g.store.update { it.copy(pass = null) } }
        assertNotNull("blocked again when the break ends", see("Back to focus", 20_000))
    }

    @Test
    fun c_lockAndPaidPass() {
        ready()
        inst.runOnMainSync { g.engine.startSession(25, Pledge.TWENTY_NINE) }
        assertFalse("a lock does not simply stop", g.engine.stopSession())
        open(c.packageName); Thread.sleep(1500)
        open(target)
        assertNotNull(see("Focus lock is on", 20_000)); shot("20-lock")
        val exit = see("I need to get out")
        assertTrue("the way out shows without scrolling", exit != null && exit.visibleBounds.height() > 20)
        tap("I need to get out"); assertNotNull(see("Leave the lock?")); shot("21-lock-exit")
        tap("Pay ")
        assertOpened()
        assertTrue(g.store.now.redeemed.size >= 1 && g.store.now.session?.isLock == true)
    }

    @Test
    fun d_timeIsCounted() {
        ready { it.copy(budgetMinutes = 15) }
        open(target); Thread.sleep(12_000)
        val s = g.engine.refresh()
        assertTrue("tracking", s.tracking)
        assertTrue("some time counted, got ${s.usedMs}", s.usedMs >= 8_000)
    }

    @Test
    fun f_sessionEndsWithTheScreenOff() {
        ready()
        val notes = c.getSystemService(NotificationManager::class.java)
        notes.cancel(SessionAlarm.NOTE_DONE)
        val before = g.engine.refresh().sessionsToday
        d.sleep(); Thread.sleep(2_000)
        // A 25 minute session with 8 seconds left
        val now = g.device.stamp()
        val length = 25 * 60_000L
        inst.runOnMainSync {
            g.store.update { it.copy(session = FocusSession(now.copy(wallMs = now.wallMs - length + 8_000, elapsedMs = now.elapsedMs - length + 8_000), length)) }
            SessionAlarm.set(c)
        }
        val due = System.currentTimeMillis() + 8_000
        while (g.store.now.session != null && System.currentTimeMillis() < due + 30_000) Thread.sleep(200)
        android.util.Log.i("EndToEnd", "Session ended ${System.currentTimeMillis() - due} ms after it was due")
        assertFalse("the screen stayed off", g.device.screenOn)
        assertNull("the session ended within half a minute", g.store.now.session)
        Thread.sleep(1_500)
        assertTrue("the person is told", notes.activeNotifications.any { it.id == SessionAlarm.NOTE_DONE })
        assertEquals(before + 1, g.engine.refresh().sessionsToday)
        d.wakeUp()
    }

    /** What someone meets when Android greys out the switch for an app from outside the Play Store. */
    @Test
    fun g_helpWhenTheSwitchIsGreyedOut() {
        ready { it }
        val restricts = android.os.Build.VERSION.SDK_INT >= RestrictedSettings.FIRST_SDK
        val help = "Was the switch greyed out?"
        d.executeShellCommand("appops set ${c.packageName} GET_USAGE_STATS ignore")
        open(c.packageName)
        assertNotNull(see("Turn on usage access"))
        assertNull("no help before they tried", see(help, 1_500))

        tap("Turn on usage access")
        assertTrue("Android's settings open", d.wait(Until.hasObject(By.pkg("com.android.settings")), 10_000))
        d.pressBack()
        assertNotNull("back in the app", see("Turn on usage access"))
        assertEquals("help after coming back with it still off", restricts, see(help, 5_000) != null)
        if (restricts) {
            shot("50-restricted-help")
            tap("Open the info page")
            assertTrue("our info page opens", d.wait(Until.hasObject(By.pkg("com.android.settings").textContains(c.graph.device.label(c.packageName))), 10_000))
            shot("51-info-page")
            d.pressBack()
            assertNotNull(see(help))
        }
        tap("Me")
        assertEquals("the same help on Me", restricts, find(help))
        if (restricts) shot("52-restricted-help-me")

        d.executeShellCommand("appops set ${c.packageName} GET_USAGE_STATS allow")
        open(c.packageName)
        assertNotNull(see("Limits"))
        // The page looks again when it comes back to the front, which can be a moment after its text is there
        assertTrue("gone once the access is on", d.wait(Until.gone(By.textContains(help)), 5_000))
    }

    private val cover = "You switched off Shorts"
    private fun pretend(mode: String) = c.startActivity(
        Intent().setClassName("${c.packageName}.test", "app.glow.pretend.PretendVideos").putExtra("mode", mode)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )
    private fun until(ms: Long, what: String, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!ok()) { assertTrue(what, System.currentTimeMillis() < end); Thread.sleep(50) }
    }
    private fun switchService(on: Boolean) {
        d.executeShellCommand("settings put secure enabled_accessibility_services ${if (on) "${c.packageName}/app.glow.service.FeedService" else "null"}")
        d.executeShellCommand("settings put secure accessibility_enabled ${if (on) 1 else 0}")
        until(15_000, "the service turns ${if (on) "on" else "off"}") { FeedService.running == on }
    }

    /** Only the short videos are covered: with a stand-in app, because the real ones want an account. */
    @Test
    fun h_onlyTheShortVideosAreCovered() {
        ready { it.copy(apps = emptyList(), feedConsent = false, feeds = emptySet(), feedBroken = emptySet(), feedTold = emptySet()) }
        // The notice comes before anything else, and saying no changes nothing
        open(c.packageName); tap("Limits"); tap("Block only Reels and Shorts")
        assertNotNull(see("What it needs")); shot("60-feeds-notice")
        tap("No thanks"); assertNotNull(see("Your daily limit"))
        assertFalse(g.store.now.feedConsent)
        tap("Block only Reels and Shorts"); tap("I agree")
        assertNotNull(see("One switch left"))
        assertTrue(g.store.now.feedConsent && !FeedService.running)
        if ("youtube" !in g.store.now.feeds) tap("YouTube Shorts")
        until(3_000, "Shorts is picked") { "youtube" in g.store.now.feeds }
        shot("61-feeds-switch")
        switchService(true)
        d.pressHome(); open(c.packageName); tap("Limits"); tap("Block only Reels and Shorts")
        assertNull(see("One switch left", 1_500)); shot("62-feeds-on")

        // The feed is covered, the rest is not
        pretend("home"); assertNotNull(see("Pretend home page"))
        assertNull("the home page stays open", see(cover, 4_000))
        d.findObject(By.desc("Shorts")).click()
        val from = System.currentTimeMillis()
        until(10_000, "the feed is covered") { d.hasObject(By.textContains(cover)) }
        android.util.Log.i("EndToEnd", "Feed covered after ${System.currentTimeMillis() - from} ms")
        // Android reports a covered view as invisible, which once made the cover blink
        for (i in 1..30) { Thread.sleep(100); assertTrue("the cover stays up", d.hasObject(By.textContains(cover))) }
        shot("63-feed-covered")
        d.findObject(By.desc("Messages")).click()
        assertTrue("the tab bar still works", d.wait(Until.gone(By.textContains(cover)), 5_000))
        assertNotNull(see("Pretend home page"))

        // The button and the phone's own Back both leave the feed and keep the app
        pretend("feed"); assertNotNull(see(cover))
        tap("Back to Pretend videos")
        assertTrue(d.wait(Until.gone(By.textContains(cover)), 5_000)); assertNotNull(see("Pretend home page")); shot("64-feed-left")
        pretend("feed"); assertNotNull(see(cover))
        d.pressBack()
        assertTrue(d.wait(Until.gone(By.textContains(cover)), 5_000)); assertNotNull(see("Pretend home page"))

        // Things that only look like the feed
        for (m in listOf("shelf", "waiting")) { pretend(m); assertNull("$m stays open", see(cover, 5_000)) }

        // Going home while it is covered
        pretend("feed"); assertNotNull(see(cover)); d.pressHome()
        assertTrue(d.wait(Until.gone(By.textContains(cover)), 5_000))

        // A break opens the feed, and the cover comes back when it ends
        inst.runOnMainSync { g.engine.grantBreak(5) }
        pretend("feed"); assertNull("no cover during a break", see(cover, 5_000))
        inst.runOnMainSync { g.store.update { it.copy(pass = null) } }
        assertNotNull("covered again after the break", see(cover))
        tap("I need a short break"); assertNotNull(see("Take a short break?")); shot("65-feed-break")

        // The app changed and the rule finds nothing: leave it open and say so once
        pretend("renamed"); assertNull("never guess", see(cover, 8_000))
        until(15_000, "the broken rule is noticed") { g.store.now.feedBroken.isNotEmpty() }
        assertNull(see(cover, 500))
        fun notes() = c.getSystemService(NotificationManager::class.java).activeNotifications.count { it.notification.extras.getString("android.title").orEmpty().contains("I can't see Shorts") }
        until(5_000, "they are told") { notes() == 1 }
        c.getSystemService(NotificationManager::class.java).cancelAll()
        Thread.sleep(4_000)
        assertEquals("only once", 0, notes())
        open(c.packageName); tap("Limits"); tap("Block only Reels and Shorts"); assertNotNull(see("I couldn't find it last time")); shot("66-feed-broken")

        // Turning it off gives the access back to Android
        tap("Turn this off completely")
        until(10_000, "the service stops") { !FeedService.running }
        assertFalse(g.store.now.feedsOn)
        pretend("feed"); assertNull("nothing covered once it is off", see(cover, 4_000))
    }

    /**
     * Not a pass or fail test: if this phone has the real YouTube, open a Short in it and write down what happened.
     * The real app wants the internet and changes often, so a failure here must not stop a build.
     */
    @Test
    fun i_realYouTubeIfItIsHere() {
        val yt = "com.google.android.youtube"
        val info = runCatching { c.packageManager.getPackageInfo(yt, 0) }.getOrNull()
        val report = File(shots, "real-youtube.txt")
        if (info == null) return report.writeText("YouTube is not on this image")
        ready { it.copy(apps = emptyList(), feedConsent = true, feeds = setOf("youtube")) }
        switchService(true)
        val covered = runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 33) d.executeShellCommand("pm grant $yt android.permission.POST_NOTIFICATIONS")
            open(yt)
            val tab = d.wait(Until.findObject(By.pkg(yt).desc("Shorts")), 30_000)
            Thread.sleep(3_000); shot("70-real-youtube-home")
            val early = d.hasObject(By.textContains(cover))
            if (tab != null) tab.click() else c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/shorts")).setPackage(yt).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            val seen = see(cover, 30_000) != null
            shot("71-real-youtube-shorts"); d.dumpWindowHierarchy(File(shots, "real-youtube.xml"))
            if (seen) { tap("Back to YouTube"); d.wait(Until.gone(By.textContains(cover)), 8_000) }
            shot("72-real-youtube-after")
            "tab found = ${tab != null}, home page covered = $early, Shorts covered = $seen, left after Back = ${seen && !d.hasObject(By.textContains(cover))}"
        }
        report.writeText("YouTube ${info.versionName}: $covered, broken = ${g.store.now.feedBroken}\n")
        switchService(false)
    }

    private fun floating() = inst.getUiAutomation(KEEP_SERVICES).windows.any { it.isInPictureInPictureMode }
    /** Android's list of windows can miss one for a moment. A video that was closed never comes back, so a few looks are fair. */
    private fun assertStillFloats(what: String) = until(3_000, what) { floating() }
    private fun float() { pretend("pip"); until(15_000, "the video floats") { floating() }; Thread.sleep(1_500) }

    /** A blocked app must not go on in a small window, but only for someone who asked for that. */
    @Test
    fun j_floatingVideosOfBlockedAppsClose() {
        ready { it.copy(apps = listOf("${c.packageName}.test"), feedConsent = true, feeds = emptySet(), closeFloating = false) }
        open(c.packageName); tap("Limits"); tap("Block only Reels and Shorts"); tap("Close floating videos too")
        assertNotNull(see("One more thing it may do")); shot("70-floating-notice")
        tap("No thanks"); Thread.sleep(500); assertFalse(g.store.now.closeFloating)
        tap("Close floating videos too"); tap("I agree")
        until(3_000, "the switch is on") { g.store.now.closeFloating }
        shot("71-floating-on")
        if (!c.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
            android.util.Log.i("EndToEnd", "This phone has no floating videos, so closing them was not tested here")
            return
        }
        switchService(true)
        try {
            d.pressHome(); float()
            Thread.sleep(4_000); assertStillFloats("it may float while nothing is blocked"); shot("72-floating")
            val seenAs = inst.getUiAutomation(KEEP_SERVICES).windows.joinToString { "${it.id} type ${it.type} floating ${it.isInPictureInPictureMode} root ${it.root?.packageName}" }
            android.util.Log.i("EndToEnd", "Windows as a test sees them: $seenAs")
            inst.runOnMainSync { g.store.update { it.copy(closeFloating = false, session = FocusSession(g.device.stamp(), 25 * 60_000L)) }; GuardService.start(c) }
            Thread.sleep(5_000); assertStillFloats("it stays for someone who did not ask")
            inst.runOnMainSync { g.store.update { it.copy(closeFloating = true) } }
            val from = System.currentTimeMillis()
            until(15_000, "the floating video of a blocked app closes") { !floating() }
            android.util.Log.i("EndToEnd", "Floating video closed after ${System.currentTimeMillis() - from} ms")
            shot("73-floating-closed")
            inst.runOnMainSync { g.engine.grantBreak(5) }
            float(); Thread.sleep(4_000); assertStillFloats("it may float during a break")
            inst.runOnMainSync { g.store.update { it.copy(pass = null) } }
            until(15_000, "it closes when the break ends") { !floating() }
        } finally {
            inst.runOnMainSync { g.store.update { it.copy(session = null, pass = null) } }
            switchService(false)
            // Back to full size and out of the way, or it would lie over the next test's buttons
            pretend("home"); Thread.sleep(1_500); d.pressHome()
        }
    }

    @Test
    fun k_weeklyRecapAndHowItTalks() {
        ready { it.copy(talk = app.glow.core.Talk.HINGLISH) }
        val today = LocalDate.now()
        val usual = g.engine.recapDay
        try {
            g.history.clear()
            for (i in 1L..14L) g.history.saveUsage(today.minusDays(i), if (i <= 7) 45 * 60_000L else 80 * 60_000L, 60, true)
            for (i in 1L..4L) g.history.addSession(today.minusDays(i))
            g.engine.recapDay = today.dayOfWeek
            inst.runOnMainSync { g.engine.refresh() }
            open(c.packageName)
            assertNotNull(see("Your week", 20_000))
            for (part in listOf("Your week", "less than the week before", "Inside your limit on", "left today")) assertTrue("the week card or the one below says '$part'", find(part))
            d.swipe(d.displayWidth / 2, d.displayHeight * 7 / 20, d.displayWidth / 2, d.displayHeight * 13 / 20, 60); shot("80-week")
        } finally {
            g.engine.recapDay = usual
            g.history.clear()
            inst.runOnMainSync { g.engine.refresh() }
        }
        tap("Me"); tap("English")
        until(3_000, "it talks English") { g.store.now.talk == app.glow.core.Talk.ENGLISH }
        shot("81-talk")
        inst.runOnMainSync { g.store.update { it.copy(talk = app.glow.core.Talk.HINGLISH) } }
    }

    /** Every main screen in Hindi, to see that nothing is cut off. Test builds only, until somebody has read the Hindi. */
    @Test
    fun l_hindi() {
        if (android.os.Build.VERSION.SDK_INT < 33) return
        fun exact(t: String) { val o = d.wait(Until.findObject(By.text(t)), 10_000); assertNotNull("'$t' should be on screen", o); o.click(); d.waitForIdle() }
        ready()
        d.executeShellCommand("cmd locale set-app-locales ${c.packageName} --locales hi")
        try {
            open(c.packageName); assertNotNull("the home page is in Hindi", see("बाकी", 20_000)); shot("90-hi-home")
            exact("लिमिट"); Thread.sleep(1500); shot("91-hi-limits")
            tap("सिर्फ Reels"); shot("92-hi-feeds"); d.pressBack()
            exact("फोकस"); shot("93-hi-focus")
            exact("मैं"); shot("94-hi-me")
            inst.runOnMainSync { g.store.update { it.copy(session = FocusSession(g.device.stamp(), 25 * 60_000L)) }; GuardService.start(c) }
            open(target); assertNotNull(see("फोकस पर वापस", 20_000)); shot("95-hi-block")
            tap("मुझे छोटा ब्रेक"); assertNotNull(see("छोटा ब्रेक लेना")); shot("96-hi-break")
        } finally {
            inst.runOnMainSync { g.store.update { it.copy(session = null) } }
            d.executeShellCommand("cmd locale set-app-locales ${c.packageName} --locales en")
        }
        open(c.packageName); assertNotNull("back in English", see("left today", 20_000))
    }

    private companion object { const val KEEP_SERVICES = UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES }

    @Test
    fun e_screens() {
        ready { it.copy(outfit = Outfit.SCARF) }
        open(c.packageName); assertNotNull(see("left today", 20_000)); shot("30-home")
        tap("Limits"); Thread.sleep(1500); shot("31-limits")
        tap("Focus"); tap("Make it a focus lock"); shot("34-lock-setup")
        tap("Me"); shot("32-me")
        tap("Get Pro"); assertNotNull(see("a year")); shot("33-pro")
        tap("Continue"); Thread.sleep(2500)
        assertTrue("test purchase turns Pro on", g.store.now.isPro)
        fun save(b: Bitmap, n: String) = File(shots, "$n.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        save(ShareCard.draw(c, g.engine.refresh(), Outfit.TOPPER, true), "40-share")
        save(MascotCanvas.bitmap(72, Outfit.PLAIN, 240, 280), "41-widget")
    }
}
