package app.glow.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

private fun min(m: Int) = m * MINUTE_MS
private fun at(wallMin: Int, elapsedMin: Int = wallMin, boot: Int = 1) = Stamp(min(wallMin), min(elapsedMin), boot)

class UsageTest {
    private fun r(t: Int, p: String) = UsageEvent(min(t), p, UsageEventType.RESUMED)
    private fun p(t: Int, p: String) = UsageEvent(min(t), p, UsageEventType.PAUSED)
    private fun off(t: Int) = UsageEvent(min(t), "", UsageEventType.SCREEN_OFF)

    @Test fun `adds up separate visits`() {
        val m = UsageCalculator.foregroundMs(listOf(r(1, "a"), p(3, "a"), r(5, "a"), p(6, "a")), 0, min(60))
        assertEquals(mapOf("a" to min(3)), m)
    }
    @Test fun `app open at midnight counts only from midnight`() {
        val m = UsageCalculator.foregroundMs(listOf(r(50, "a"), p(70, "a")), min(60), min(120))
        assertEquals(min(10), m["a"])
    }
    @Test fun `app still open counts until now`() =
        assertEquals(min(9), UsageCalculator.foregroundMs(listOf(r(1, "a")), 0, min(10))["a"])
    @Test fun `screen off stops the count when no pause arrives`() =
        assertEquals(min(4), UsageCalculator.foregroundMs(listOf(r(1, "a"), off(5)), 0, min(100))["a"])
    @Test fun `missing pause is closed by the next app`() {
        val m = UsageCalculator.foregroundMs(listOf(r(1, "a"), r(4, "b"), p(6, "b")), 0, min(100))
        assertEquals(min(3), m["a"]); assertEquals(min(2), m["b"])
    }
    @Test fun `moving between screens of one app is one visit`() =
        assertEquals(min(5), UsageCalculator.foregroundMs(listOf(r(1, "a"), r(3, "a"), p(6, "a")), 0, min(100))["a"])
    @Test fun `late pause of the old app does not close the new one`() {
        val m = UsageCalculator.foregroundMs(listOf(r(1, "a"), r(2, "b"), p(2, "a"), p(8, "b")), 0, min(100))
        assertEquals(min(6), m["b"])
    }
    @Test fun `foreground survives a bare pause and clears on screen off`() {
        assertEquals("a", UsageCalculator.foregroundPackage(listOf(r(1, "a"), p(2, "a")), null))
        assertEquals("a", UsageCalculator.foregroundPackage(emptyList(), "a"))
        assertNull(UsageCalculator.foregroundPackage(listOf(off(3)), "a"))
    }
    @Test fun `budget is clamped to steps`() {
        assertEquals(15, Budget.clamp(1)); assertEquals(180, Budget.clamp(999)); assertEquals(45, Budget.clamp(47))
    }
}

class GlowTest {
    @Test fun `anchor points`() {
        assertEquals(100, GlowEngine.score(0, 60, 0))
        assertEquals(70, GlowEngine.score(min(30), 60, 0))
        assertEquals(40, GlowEngine.score(min(60), 60, 0))
        assertEquals(20, GlowEngine.score(min(90), 60, 0))
        assertEquals(0, GlowEngine.score(min(120), 60, 0))
        assertEquals(0, GlowEngine.score(min(1000), 60, 0))
    }
    @Test fun `sessions add ten each up to thirty`() {
        assertEquals(50, GlowEngine.score(min(60), 60, 1))
        assertEquals(70, GlowEngine.score(min(60), 60, 9))
        assertEquals(100, GlowEngine.score(0, 60, 3))
        assertEquals(10, GlowEngine.score(min(1000), 60, 1))
    }
    @Test fun `more use never raises the score`() {
        var last = 101
        for (m in 0..200) { val s = GlowEngine.score(min(m), 45, 0); assertTrue(s <= last); last = s }
    }
    @Test fun `stages cover every score once`() {
        for (s in 0..100) assertEquals(1, GlowStage.entries.count { s in it.range })
        assertEquals(GlowStage.BRIGHT, GlowStage.of(80)); assertEquals(GlowStage.EMBER, GlowStage.of(19))
        assertEquals(GlowStage.EMBER, GlowStage.of(-5))
    }
}

class StreakTest {
    private val d0 = LocalDate.of(2027, 1, 1)
    private fun day(n: Int, used: Int = 10, tracked: Boolean = true) = DaySummary(d0.plusDays(n.toLong()), min(used), 45, tracked)

    @Test fun `good days add up and today is ignored`() =
        assertEquals(StreakState(3, 3), StreakEngine.compute(listOf(day(0), day(1), day(2), day(3, 500)), d0.plusDays(3)))
    @Test fun `a day over budget resets but best stays`() =
        assertEquals(StreakState(1, 2), StreakEngine.compute(listOf(day(0), day(1), day(2, 60), day(3)), d0.plusDays(4)))
    @Test fun `grace covers a slow block screen`() {
        assertTrue(StreakEngine.isGood(day(0, 50))); assertFalse(StreakEngine.isGood(day(0, 51)))
    }
    @Test fun `one missing day pauses, two end it`() {
        assertEquals(2, StreakEngine.compute(listOf(day(0), day(2)), d0.plusDays(3)).current)
        assertEquals(1, StreakEngine.compute(listOf(day(0), day(3)), d0.plusDays(4)).current)
        assertEquals(0, StreakEngine.compute(listOf(day(0)), d0.plusDays(9)).current)
    }
    @Test fun `untracked days behave like missing ones`() =
        assertEquals(StreakState(0, 1), StreakEngine.compute(listOf(day(0), day(1, 0, false), day(2, 0, false)), d0.plusDays(3)))
    @Test fun `no history`() = assertEquals(StreakState(0, 0), StreakEngine.compute(emptyList(), d0))
    @Test fun `outfits unlock by best streak or pro`() {
        assertEquals(setOf(Outfit.PLAIN), Outfit.unlocked(2, false))
        assertEquals(setOf(Outfit.PLAIN, Outfit.SCARF, Outfit.TOPPER), Outfit.unlocked(7, false))
        assertEquals(Outfit.entries.toSet(), Outfit.unlocked(0, true))
        assertEquals(Outfit.ASTRONAUT, Outfit.next(7)); assertNull(Outfit.next(21))
    }
}

class FocusWindowTest {
    private val mon = LocalDateTime.of(2027, 1, 4, 0, 0)
    @Test fun `daytime window has an exclusive end`() {
        val w = FocusWindow(1, setOf(DayOfWeek.MONDAY), 480, 780)
        assertFalse(w.isActive(mon.plusMinutes(479))); assertTrue(w.isActive(mon.plusMinutes(480)))
        assertTrue(w.isActive(mon.plusMinutes(779))); assertFalse(w.isActive(mon.plusMinutes(780)))
        assertFalse(w.isActive(mon.plusDays(1).plusMinutes(500)))
    }
    @Test fun `overnight window belongs to its first day`() {
        val w = FocusWindow(1, setOf(DayOfWeek.MONDAY), 22 * 60, 6 * 60)
        assertTrue(w.isActive(mon.plusHours(23))); assertTrue(w.isActive(mon.plusHours(29)))
        assertFalse(w.isActive(mon.plusHours(30))); assertFalse(w.isActive(mon.plusHours(3)))
        assertEquals(480, w.lengthMinutes())
    }
    @Test fun `sunday night runs into monday`() =
        assertTrue(FocusWindow(1, setOf(DayOfWeek.SUNDAY), 1380, 300).isActive(mon.plusHours(2)))
    @Test fun `disabled never runs`() =
        assertFalse(FocusWindow(1, DayOfWeek.entries.toSet(), 0, 0, false).isActive(mon))
    @Test fun `storage round trip and bad input`() {
        val w = FocusWindow(9, setOf(DayOfWeek.FRIDAY, DayOfWeek.MONDAY), 5, 6, false)
        assertEquals(w, FocusWindow.decode(w.encode())); assertNull(FocusWindow.decode("junk"))
        assertNull(FocusWindow.decode("1|1|9999|0|1"))
    }
}

class SessionTest {
    @Test fun `moving the clock forward does not end a session`() {
        val s = FocusSession(at(0), min(25))
        assertEquals(min(20), s.remainingMs(at(wallMin = 600, elapsedMin = 5)))
        assertTrue(s.isFinished(at(25)))
    }
    @Test fun `after a reboot the wall clock is used`() {
        val s = FocusSession(at(100, 100), min(50))
        assertEquals(min(20), s.remainingMs(at(130, 1, boot = 2)))
    }
    @Test fun `clock moved back after reboot never extends beyond the full length`() =
        assertEquals(min(50), FocusSession(at(100), min(50)).remainingMs(at(10, 1, boot = 2)))
    @Test fun `a lock ends early only through the slow exit`() {
        val s = FocusSession(at(0), min(60), Pledge.FORTY_NINE)
        assertFalse(s.canEndNow(at(5)))
        val asked = s.copy(exitRequestedAt = at(5))
        assertFalse(asked.canEndNow(at(14))); assertTrue(asked.canEndNow(at(15)))
        assertTrue(FocusSession(at(0), min(60)).canEndNow(at(1)))
    }
    @Test fun `storage round trip`() {
        val s = FocusSession(at(1, 2, 3), 99, Pledge.TEN, at(4, 5, 3))
        assertEquals(s, FocusSession.decode(s.encode()))
        val plain = FocusSession(at(1), 5); assertEquals(plain, FocusSession.decode(plain.encode()))
        assertNull(FocusSession.decode(null)); assertNull(FocusSession.decode("x"))
        val b = BreakPass(at(1, 2, 3), 77); assertEquals(b, BreakPass.decode(b.encode())); assertNull(BreakPass.decode(""))
    }
}

class BlockTest {
    private val base = BlockInput("insta", setOf("insta"), setOf("dialer"), 0, 45, null, emptyList(), null, at(10), LocalDateTime.of(2027, 1, 4, 9, 0))

    @Test fun `open while inside budget`() = assertNull(BlockDecider.decide(base))
    @Test fun `blocked at budget`() = assertEquals(BlockReason.BUDGET_SPENT, BlockDecider.decide(base.copy(usedMs = min(45))))
    @Test fun `other apps are left alone`() {
        val i = base.copy(usedMs = min(999))
        assertNull(BlockDecider.decide(i.copy(foreground = "maps"))); assertNull(BlockDecider.decide(i.copy(foreground = null)))
    }
    @Test fun `never-block list beats everything`() =
        assertNull(BlockDecider.decide(base.copy(foreground = "dialer", chosenApps = setOf("dialer"), usedMs = min(999))))
    @Test fun `strongest rule is reported`() {
        val w = FocusWindow(1, setOf(DayOfWeek.MONDAY), 480, 780)
        assertEquals(BlockReason.FOCUS_WINDOW, BlockDecider.decide(base.copy(windows = listOf(w), usedMs = min(99))))
        val s = FocusSession(at(0), min(25))
        assertEquals(BlockReason.FOCUS_SESSION, BlockDecider.decide(base.copy(windows = listOf(w), session = s)))
        assertEquals(BlockReason.FOCUS_LOCK, BlockDecider.decide(base.copy(session = s.copy(pledge = Pledge.TEN))))
        assertNull(BlockDecider.decide(base.copy(session = s, now = at(30))))
    }
    @Test fun `a pass opens the app and then runs out`() {
        val i = base.copy(usedMs = min(99), pass = BreakPass(at(10), min(10)))
        assertNull(BlockDecider.decide(i.copy(now = at(19)))); assertNotNull(BlockDecider.decide(i.copy(now = at(20))))
    }
    @Test fun `turning the clock back does not refill a pass`() {
        val pass = BreakPass(at(100, 100), min(10))
        assertFalse(pass.isActive(at(wallMin = 95, elapsedMin = 120)))
    }
}

class BreakTest {
    private fun o(reason: BlockReason, s: FocusSession? = null, pro: Boolean = false, ad: Boolean = true, used: Int = 0) =
        BreakPolicy.options(reason, s, pro, ad, used)

    @Test fun `free user gets an ad and always a free way`() =
        assertEquals(listOf(BreakOption.WatchAd(), BreakOption.SlowUnlock()), o(BlockReason.BUDGET_SPENT))
    @Test fun `no ad loaded still leaves a way`() = assertEquals(listOf(BreakOption.SlowUnlock()), o(BlockReason.BUDGET_SPENT, ad = false))
    @Test fun `pro never sees an ad`() = assertTrue(o(BlockReason.FOCUS_WINDOW, pro = true).none { it is BreakOption.WatchAd })
    @Test fun `quick breaks run out after three`() = assertEquals(listOf(BreakOption.SlowUnlock()), o(BlockReason.BUDGET_SPENT, used = 3))
    @Test fun `lock offers the chosen price and a free slow exit`() {
        val s = FocusSession(at(0), min(60), Pledge.TWENTY_NINE)
        assertEquals(listOf(BreakOption.BuyPass(Pledge.TWENTY_NINE), BreakOption.SlowExit()), o(BlockReason.FOCUS_LOCK, s))
    }
    @Test fun `every reason has at least one free way out`() {
        for (r in BlockReason.entries) for (pro in listOf(true, false)) for (used in 0..5)
            assertTrue(o(r, FocusSession(at(0), 1, Pledge.TEN), pro, false, used).any { it !is BreakOption.BuyPass })
    }
}

class PlanTest {
    @Test fun `limits`() {
        val apps = listOf("a", "b", "c")
        assertEquals(setOf("a", "b"), Plan.activeApps(apps, false)); assertEquals(apps.toSet(), Plan.activeApps(apps, true))
        assertFalse(Plan.pledgeAvailable(AgeBand.UNDER_18, true)); assertTrue(Plan.pledgeAvailable(AgeBand.ADULT, false))
    }
    @Test fun `strict mode only refuses weakening, only while a rule runs`() {
        val remove = SettingChange.RemoveApp("a")
        assertTrue(StrictMode.allows(remove, true, null))
        assertFalse(StrictMode.allows(remove, true, BlockReason.FOCUS_WINDOW))
        assertTrue(StrictMode.allows(remove, false, BlockReason.FOCUS_WINDOW))
        assertTrue(StrictMode.allows(SettingChange.SetBudget(45, 30), true, BlockReason.FOCUS_SESSION))
        assertFalse(StrictMode.allows(SettingChange.SetBudget(45, 60), true, BlockReason.BUDGET_SPENT))
        assertTrue(StrictMode.allows(SettingChange.SetBudget(45, 60), false, BlockReason.BUDGET_SPENT))
        assertTrue(StrictMode.allows(SettingChange.AddApp("z"), true, BlockReason.FOCUS_LOCK))
    }
    @Test fun `a focus lock is strict for everyone`() =
        assertFalse(StrictMode.allows(SettingChange.RemoveApp("a"), false, BlockReason.FOCUS_LOCK))
    @Test fun `paid but unused passes are found once`() {
        val p = listOf(PassLedger.Purchase("t1", "pass_10"), PassLedger.Purchase("t1", "pass_10"), PassLedger.Purchase("t2", "pass_49"), PassLedger.Purchase("t3", "lifetime_599"))
        assertEquals(listOf("t2"), PassLedger.owed(p, setOf("t1")).map { it.transactionId })
    }
    @Test fun `day helpers respect the zone`() {
        val z = ZoneId.of("Asia/Kolkata"); val d = LocalDate.of(2027, 1, 1)
        assertEquals(d, dayOf(startOfDayMs(d, z), z)); assertEquals(d.minusDays(1), dayOf(startOfDayMs(d, z) - 1, z))
    }
}

class LinesTest {
    private fun each(check: (Talk, List<Line>) -> Unit) = Talk.entries.forEach { check(it, Lines.all(it)) }

    @Test fun `enough lines, none repeated, all short`() = each { _, all ->
        assertTrue(all.size >= 60)
        assertEquals(all.size, all.map { it.text }.toSet().size)
        for (l in all) assertTrue(l.text, Lines.render(l, 100).length <= 90)
    }
    @Test fun `no insults or pay shaming`() {
        val banned = listOf("gadha", "ullu", "bewakoof", "pagal", "stupid", "loser", "paise", "₹", "fail", "brainrot", "nikamma", "lazy", "idiot", "money", "addict", "waste")
        each { _, all -> for (l in all) for (b in banned) assertFalse("${l.text} has $b", l.text.lowercase().contains(b)) }
    }
    @Test fun `percent signs render`() = each { _, all ->
        for (l in all) assertFalse(Lines.render(l, 14).contains(Regex("%d|%%")))
        assertTrue(all.any { Lines.render(it, 14).contains("14%") })
    }
    @Test fun `every situation has several lines and recent ones are skipped`() = each { t, _ ->
        for (g in Goal.entries) for (s in GlowStage.entries) for (h in 0..23) for (r in BlockReason.entries) {
            val c = Lines.candidates(t, g, s, h, r); assertTrue(c.size >= 6)
            val recent = c.take(c.size - 1).map { it.text }
            assertEquals(c.last(), Lines.pick(t, g, s, h, r, 10, recent, -7L))
        }
    }

    @Test fun `budget lines only show when the budget is spent`() = each { t, _ ->
        for (r in BlockReason.entries) for (g in Goal.entries) for (st in GlowStage.entries) for (h in listOf(1, 10, 23)) {
            val c = Lines.candidates(t, g, st, h, r)
            assertEquals(r == BlockReason.BUDGET_SPENT, c.any { it.tag == LineTag.BUDGET })
            assertTrue("at least 6 lines for $r", c.size >= 6)
        }
    }

    @Test fun `the mascot always speaks in the masculine`() =
        Lines.all(Talk.HINGLISH).forEach { assertTrue(it.text, !Regex("(rahi|gayi|jaungi) ?hoon|jaungi").containsMatchIn(it.text)) }

    @Test fun `English mode has no Hindi left in it`() {
        val hindi = Regex("\\b(hai|hoon|ho|ka|ki|ke|ko|se|na|toh|aur|kar|raha|rahi|nahi|bas|yeh|woh|phir|thoda|aaj|kal)\\b", RegexOption.IGNORE_CASE)
        val texts = Lines.all(Talk.ENGLISH).map { it.text } + Lines.typingSentences(Talk.ENGLISH) +
            GlowStage.entries.map { Lines.mood(Talk.ENGLISH, it) } + listOf(true, false).map { Lines.breathe(Talk.ENGLISH, it) } + Lines.shareTitle(Talk.ENGLISH)
        for (t in texts) assertFalse(t, hindi.containsMatchIn(t))
        // The two sets are the same size, so neither language repeats itself sooner
        assertEquals(LineTag.entries.map { k -> Lines.all(Talk.HINGLISH).count { it.tag == k } }, LineTag.entries.map { k -> Lines.all(Talk.ENGLISH).count { it.tag == k } })
    }

    @Test fun `help for greyed out switches shows only when it can be the cause`() {
        fun help(sdk: Int = 36, installer: String? = "com.android.chrome", back: Boolean = true, on: Boolean = false) =
            RestrictedSettings.showHelp(sdk, installer, back, on)
        assertTrue(help()); assertTrue(help(sdk = 33)); assertTrue(help(installer = null))
        assertFalse("older Android has no such block", help(sdk = 32))
        assertFalse("Play installs are never blocked", help(installer = "com.android.vending"))
        assertFalse("not before they tried", help(back = false))
        assertFalse("not once it is on", help(on = true))
    }

    @Test fun `the mascot can be drawn in every mood and outfit`() {
        for (o in Outfit.entries) for (score in 0..100 step 5) for (blink in listOf(false, true))
            assertTrue(MascotScene.build(score, o, 0.3f, blink).isNotEmpty())
    }
}

class RecapTest {
    private val sunday = LocalDate.of(2027, 1, 3)
    private fun day(back: Long, minutes: Int, tracked: Boolean = true, sessions: Int = 1) =
        RecapDay(DaySummary(sunday.minusDays(back), min(minutes), 60, tracked), sessions)

    @Test fun `compares full weeks and leaves today out`() {
        val days = listOf(day(0, 500)) + (1L..7).map { day(it, if (it <= 2) 90 else 40) } + (8L..14).map { day(it, 80) } + day(15, 900)
        val r = Recap.of(days, sunday)!!
        assertEquals(7, r.daysTracked); assertEquals(5, r.daysInside); assertEquals(7, r.sessions)
        assertEquals((2 * 90 + 5 * 40) / 7, r.averageMinutes)
        assertEquals(r.averageMinutes - 80, r.changeMinutes)
    }
    @Test fun `too few days means no card, or no comparison`() {
        assertNull(Recap.of(listOf(day(1, 10), day(2, 10)), sunday))
        assertNull(Recap.of((1L..7).map { day(it, 10, tracked = it < 3) }, sunday))
        val r = Recap.of((1L..7).map { day(it, 10) } + listOf(day(8, 10), day(9, 10)), sunday)!!
        assertNull(r.changeMinutes)
    }
    @Test fun `untracked days do not make the week look better`() {
        val r = Recap.of((1L..7).map { day(it, if (it > 4) 0 else 60, tracked = it <= 4) }, sunday)!!
        assertEquals(60, r.averageMinutes); assertEquals(4, r.daysTracked); assertEquals(4, r.daysInside)
    }
}
