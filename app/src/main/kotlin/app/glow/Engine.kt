package app.glow

import app.glow.core.AgeBand
import app.glow.core.BlockDecider
import app.glow.core.BlockInput
import app.glow.core.BlockReason
import app.glow.core.BreakPass
import app.glow.core.FeedHit
import app.glow.core.FocusSession
import app.glow.core.GlowEngine
import app.glow.core.GlowStage
import app.glow.core.MINUTE_MS
import app.glow.core.PassLedger
import app.glow.core.Plan
import app.glow.core.Pledge
import app.glow.core.BreakPolicy
import app.glow.core.Recap
import app.glow.core.RecapDay
import app.glow.core.StreakEngine
import app.glow.core.StreakState
import app.glow.core.UsageCalculator
import app.glow.core.dayOf
import app.glow.core.localDateTime
import app.glow.core.startOfDayMs
import app.glow.data.History
import app.glow.data.Settings
import app.glow.data.Store
import app.glow.data.summary
import app.glow.device.Device
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

/** What every screen, the widget and the guard show. Built only by [Engine]. */
data class Snapshot(
    val day: LocalDate,
    val usedMs: Long = 0,
    val perApp: Map<String, Long> = emptyMap(),
    val sessionsToday: Int = 0,
    val breaksToday: Int = 0,
    val streak: StreakState = StreakState(0, 0),
    val score: Int = 100,
    val rule: BlockReason? = null,
    val tracking: Boolean = false,
    val week: List<History.Day> = emptyList(),
    /** The week that just ended. Only set on [Engine.recapDay], and only with enough days to say something. */
    val recap: Recap? = null,
) {
    val stage: GlowStage get() = GlowStage.of(score)
    val usedMinutes: Int get() = UsageCalculator.minutes(usedMs)
}

/** What should happen right now. [feed] is set when only part of an app is covered. */
data class Verdict(val foreground: String?, val reason: BlockReason?, val feed: FeedHit? = null) {
    val blocked: String? get() = feed?.packageName ?: foreground
}

/** Joins the pure rules in :core with what the phone reports. Safe to call from any thread. */
class Engine(private val store: Store, private val history: History, private val device: Device) {
    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val state = MutableStateFlow(Snapshot(LocalDate.now()))
    val snapshot: StateFlow<Snapshot> = state

    /** Set by [app.glow.service.FeedService] while a switched-off feed is on screen. */
    val feed = MutableStateFlow<FeedHit?>(null)

    /** The day the weekly recap shows on the home page. Only tests change it. */
    internal var recapDay = DayOfWeek.SUNDAY

    private var foreground: String? = null
    private var lastEventMs = 0L
    private var neverBlock: Set<String> = emptySet()
    private var neverBlockAt = 0L

    /** Full recalculation from Android's own usage record. A few times a minute is plenty. */
    @Synchronized
    fun refresh(): Snapshot {
        val s = store.now
        val now = System.currentTimeMillis()
        val today = dayOf(now, zone)
        val tracking = device.hasUsageAccess()
        val active = Plan.activeApps(s.apps, s.isPro)
        // A day with nothing to limit is not a good day or a bad one
        val judged = tracking && active.isNotEmpty()
        if (judged && s.onboarded) {
            val first = maxOf(if (s.since > 0) LocalDate.ofEpochDay(s.since) else today, today.minusDays(CATCH_UP_DAYS))
            val stored = history.all().associateBy { it.day }
            // Finish yesterday, and fill in days the app was asleep for (Android keeps events for some days)
            var d = first
            while (d < today) {
                val row = stored[d]
                if (d == today.minusDays(1) || row == null || !row.tracked) {
                    val start = startOfDayMs(d, zone)
                    val end = startOfDayMs(d.plusDays(1), zone)
                    val ev = device.events(start - LOOK_BACK_MS, end)
                    if (ev.any { it.timeMs >= start }) {
                        val used = UsageCalculator.foregroundMs(ev, start, end).filterKeys { it in active }.values.sum()
                        history.saveUsage(d, maxOf(used, row?.usedMs ?: 0), row?.budgetMinutes?.takeIf { it > 0 } ?: s.budgetMinutes, true)
                    }
                }
                d = d.plusDays(1)
            }
        }
        val start = startOfDayMs(today, zone)
        val perApp = if (tracking) UsageCalculator.foregroundMs(device.events(start - LOOK_BACK_MS, now), start, now) else emptyMap()
        val used = perApp.filterKeys { it in active }.values.sum()
        if (s.onboarded) history.saveUsage(today, used, s.budgetMinutes, judged)
        val days = history.all()
        val row = days.lastOrNull { it.day == today }
        val snap = Snapshot(
            day = today,
            usedMs = used,
            perApp = perApp,
            sessionsToday = row?.sessions ?: 0,
            breaksToday = row?.breaks ?: 0,
            streak = StreakEngine.compute(days.map { it.summary() }, today),
            score = GlowEngine.score(used, s.budgetMinutes, row?.sessions ?: 0),
            rule = BlockDecider.activeRule(input(s, null, used)),
            tracking = tracking,
            week = (6 downTo 0L).map { back -> days.firstOrNull { it.day == today.minusDays(back) } ?: History.Day(today.minusDays(back), 0, 0, false, 0, 0) },
            recap = if (today.dayOfWeek == recapDay) Recap.of(days.map { RecapDay(it.summary(), it.sessions) }, today) else null,
        )
        state.value = snap
        return snap
    }

    /** Cheap check, once a second: which app is open, and should it be blocked? */
    @Synchronized
    fun check(): Verdict {
        val now = System.currentTimeMillis()
        val from = if (lastEventMs == 0L) now - LOOK_BACK_MS else lastEventMs - 2_000
        val ev = device.events(from, now)
        foreground = UsageCalculator.foregroundPackage(ev, foreground)
        lastEventMs = now
        if (now - neverBlockAt > 10 * MINUTE_MS || now < neverBlockAt) {
            neverBlock = device.neverBlock()
            neverBlockAt = now
        }
        val i = input(store.now, foreground, state.value.usedMs)
        BlockDecider.decide(i)?.let { return Verdict(foreground, it) }
        // The feed was seen on screen, which is fresher news than Android's usage record
        val hit = feed.value ?: return Verdict(foreground, null)
        val reason = BlockDecider.decideFeed(i.copy(foreground = hit.packageName))
        return Verdict(foreground, reason, hit.takeIf { reason != null })
    }

    /** True when the open app counts against today's budget, so the time should be re-read soon. */
    fun isChosen(pkg: String?): Boolean = pkg != null && pkg in Plan.activeApps(store.now.apps, store.now.isPro)

    /** The rule running this second. [snapshot] can be half a minute old while no limited app is open. */
    @Synchronized
    fun ruleNow(): BlockReason? = BlockDecider.activeRule(input(store.now, null, state.value.usedMs))

    /** Would [pkg] be blocked if it were open right now? For its floating video, which is never the open app. */
    @Synchronized
    fun blocks(pkg: String): Boolean = BlockDecider.decide(input(store.now, pkg, state.value.usedMs)) != null

    private fun input(s: Settings, pkg: String?, usedMs: Long): BlockInput {
        val stamp = device.stamp()
        return BlockInput(
            foreground = pkg,
            chosenApps = Plan.activeApps(s.apps, s.isPro),
            neverBlock = neverBlock,
            usedMs = usedMs,
            budgetMinutes = s.budgetMinutes,
            session = s.session,
            windows = Plan.activeWindows(s.windows, s.isPro),
            pass = s.pass,
            now = stamp,
            localTime = localDateTime(stamp.wallMs, zone),
        )
    }

    // ---- Focus sessions ----

    fun startSession(minutes: Int, pledge: Pledge?) {
        val m = minutes.coerceIn(FocusSession.MIN_MINUTES, FocusSession.MAX_MINUTES)
        store.update { s ->
            if (s.session != null) return@update s
            val allowed = pledge?.takeIf { Plan.pledgeAvailable(s.age ?: AgeBand.UNDER_18, s.isPro) }
            // A leftover break must not open a hole in a session that starts now
            s.copy(session = FocusSession(device.stamp(), m * MINUTE_MS, allowed), pass = null)
        }
        refresh()
    }

    /** Ends a session early. A lock ends only once its slow exit has run. Returns true if it ended. */
    fun stopSession(): Boolean {
        val s = store.now.session ?: return true
        if (!s.canEndNow(device.stamp())) return false
        store.update { it.copy(session = null) }
        refresh()
        return true
    }

    fun requestSlowExit() = store.update { s ->
        val x = s.session
        if (x == null || !x.isLock || x.exitRequestedAt != null) s else s.copy(session = x.copy(exitRequestedAt = device.stamp()))
    }

    /** Counts a finished session once. Returns true the moment one completes. */
    fun completeSessionIfDue(): Boolean {
        val s = store.now.session ?: return false
        val now = device.stamp()
        if (!s.isFinished(now)) {
            if (s.isLock && s.slowExitRemainingMs(now) == 0L) { store.update { it.copy(session = null) }; refresh() }
            return false
        }
        var mine = false
        store.update { if (it.session == s) { mine = true; it.copy(session = null) } else it }
        if (mine) { history.addSession(dayOf(now.wallMs, zone)); refresh() }
        return mine
    }

    // ---- Breaks ----

    fun grantBreak(minutes: Int, counts: Boolean = true) {
        store.update { it.copy(pass = BreakPass(device.stamp(), minutes * MINUTE_MS)) }
        if (counts) history.addBreak(dayOf(System.currentTimeMillis(), zone))
        refresh()
    }

    /** Turns any paid but unused pass into a break. Safe to call any number of times. */
    fun redeemPasses(purchases: List<PassLedger.Purchase>): Boolean {
        val owed = PassLedger.owed(purchases, store.now.redeemed)
        if (owed.isEmpty()) return false
        // Both changes land in one write: the pass is granted exactly when it is marked as used
        store.update { s ->
            val left = s.pass?.remainingMs(device.stamp()) ?: 0L
            s.copy(redeemed = s.redeemed + owed.map { it.transactionId }, pass = BreakPass(device.stamp(), left + owed.size * BreakPolicy.PASS_MINUTES * MINUTE_MS))
        }
        refresh()
        return true
    }

    companion object {
        private const val LOOK_BACK_MS = 6 * 60 * MINUTE_MS
        private const val CATCH_UP_DAYS = 6L
    }
}
