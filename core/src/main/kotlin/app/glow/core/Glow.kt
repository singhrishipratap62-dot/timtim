package app.glow.core

import kotlin.math.roundToInt

/** The five moods of the mascot. Ranges are inclusive and cover 0..100 with no gaps. */
enum class GlowStage(val range: IntRange) {
    BRIGHT(80..100),
    STEADY(60..79),
    FLICKER(40..59),
    DIM(20..39),
    EMBER(0..19);

    companion object {
        fun of(score: Int): GlowStage = entries.first { score.coerceIn(0, 100) in it.range }
    }
}

/**
 * Glow score, 0..100, recalculated from today's facts every time. Nothing is accumulated, so a
 * missed update or a restart can never corrupt it.
 *
 *  - no use of the chosen apps: 100
 *  - daily budget exactly used up: 40 (the top edge of "dim" territory)
 *  - twice the budget: 0
 *  - each finished focus session: +10, at most +30 a day
 */
object GlowEngine {
    const val AT_BUDGET = 40
    const val PER_SESSION = 10
    const val MAX_SESSION_BONUS = 30

    fun score(usedMs: Long, budgetMinutes: Int, completedSessions: Int): Int {
        require(budgetMinutes > 0) { "budget must be positive" }
        val ratio = usedMs.coerceAtLeast(0L).toDouble() / (budgetMinutes * MINUTE_MS)
        val base = if (ratio <= 1.0) 100.0 - (100 - AT_BUDGET) * ratio else AT_BUDGET * (2.0 - ratio)
        val bonus = (completedSessions.coerceAtLeast(0) * PER_SESSION).coerceAtMost(MAX_SESSION_BONUS)
        return (base.coerceAtLeast(0.0).roundToInt() + bonus).coerceIn(0, 100)
    }
}
