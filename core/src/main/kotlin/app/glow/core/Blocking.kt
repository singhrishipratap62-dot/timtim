package app.glow.core

import java.time.LocalDateTime

enum class BlockReason {
    FOCUS_LOCK, FOCUS_SESSION, FOCUS_WINDOW, BUDGET_SPENT,
    /** Only the endless short videos inside an app. The rest of that app stays open. */
    SHORT_FEED,
}

/** A short permission to use blocked apps. */
data class BreakPass(val grantedAt: Stamp, val durationMs: Long) {
    fun remainingMs(now: Stamp): Long = (durationMs - now.elapsedSince(grantedAt)).coerceAtLeast(0L)
    fun isActive(now: Stamp): Boolean = remainingMs(now) > 0L

    fun encode(): String = "${grantedAt.wallMs},${grantedAt.elapsedMs},${grantedAt.bootCount},$durationMs"

    companion object {
        fun decode(s: String?): BreakPass? = runCatching {
            val p = s!!.split(",")
            BreakPass(Stamp(p[0].toLong(), p[1].toLong(), p[2].toInt()), p[3].toLong())
        }.getOrNull()
    }
}

data class BlockInput(
    val foreground: String?,
    val chosenApps: Set<String>,
    val neverBlock: Set<String>,
    val usedMs: Long,
    val budgetMinutes: Int,
    val session: FocusSession?,
    val windows: List<FocusWindow>,
    val pass: BreakPass?,
    val now: Stamp,
    val localTime: LocalDateTime,
)

object BlockDecider {
    /** Null means let the app open. */
    fun decide(i: BlockInput): BlockReason? {
        val pkg = i.foreground ?: return null
        if (pkg in i.neverBlock || pkg !in i.chosenApps) return null
        if (i.pass?.isActive(i.now) == true) return null
        return activeRule(i)
    }

    /**
     * Like [decide], for an app that is itself allowed but has a switched-off feed on screen.
     * A focus lock still counts as a lock, so a quick break can't be used to get round it.
     */
    fun decideFeed(i: BlockInput): BlockReason? {
        val pkg = i.foreground ?: return null
        if (pkg in i.neverBlock || i.pass?.isActive(i.now) == true) return null
        return if (activeRule(i) == BlockReason.FOCUS_LOCK) BlockReason.FOCUS_LOCK else BlockReason.SHORT_FEED
    }

    /** The rule in force now, whichever app is open. */
    fun activeRule(i: BlockInput): BlockReason? {
        val s = i.session?.takeUnless { it.isFinished(i.now) }
        return when {
            s != null && s.isLock -> BlockReason.FOCUS_LOCK
            s != null -> BlockReason.FOCUS_SESSION
            i.windows.any { it.isActive(i.localTime) } -> BlockReason.FOCUS_WINDOW
            Budget.isSpent(i.usedMs, i.budgetMinutes) -> BlockReason.BUDGET_SPENT
            else -> null
        }
    }
}

/** Ways to get a break, in the order the screen shows them. */
sealed interface BreakOption {
    val minutes: Int

    /** Opt-in rewarded video. */
    data class WatchAd(override val minutes: Int = BreakPolicy.BREAK_MINUTES) : BreakOption
    /** Pro: a short breathing pause, no ad. */
    data class Breathe(override val minutes: Int = BreakPolicy.BREAK_MINUTES, val seconds: Int = 15) : BreakOption
    /** Always there and always free: breathe for a minute, then type a sentence. */
    data class SlowUnlock(override val minutes: Int = BreakPolicy.SLOW_BREAK_MINUTES, val seconds: Int = 60) : BreakOption
    /** The pass a person chose for themselves before the lock began. */
    data class BuyPass(val pledge: Pledge, override val minutes: Int = BreakPolicy.PASS_MINUTES) : BreakOption
    /** Ends the whole lock after a ten minute wait. Free. */
    data class SlowExit(override val minutes: Int = 0) : BreakOption
}

object BreakPolicy {
    const val BREAK_MINUTES = 10
    const val SLOW_BREAK_MINUTES = 5
    const val PASS_MINUTES = 15
    const val MAX_BREAKS_PER_DAY = 3

    fun options(
        reason: BlockReason,
        session: FocusSession?,
        isPro: Boolean,
        adReady: Boolean,
        breaksUsedToday: Int,
    ): List<BreakOption> {
        if (reason == BlockReason.FOCUS_LOCK) {
            val pledge = session?.pledge
            return listOfNotNull(pledge?.let { BreakOption.BuyPass(it) }, BreakOption.SlowExit())
        }
        val quick = breaksUsedToday < MAX_BREAKS_PER_DAY
        return listOfNotNull(
            if (quick && isPro) BreakOption.Breathe() else null,
            if (quick && !isPro && adReady) BreakOption.WatchAd() else null,
            BreakOption.SlowUnlock(),
        )
    }
}
