package app.glow.core

import java.time.LocalDate

/** What one finished day looked like. [tracked] is false if usage access was missing that day. */
data class DaySummary(val day: LocalDate, val usedMs: Long, val budgetMinutes: Int, val tracked: Boolean)

data class StreakState(val current: Int, val best: Int)

/**
 * A day counts when use stayed within the budget plus a small grace (the block screen can appear a
 * moment late, and that should not cost anyone a streak).
 *
 * A day without tracking neither adds nor breaks, but two in a row end the streak; otherwise
 * switching the permission off would be a free pass.
 */
object StreakEngine {
    const val GRACE_MINUTES = 5
    const val MAX_UNTRACKED_IN_A_ROW = 1

    fun isGood(d: DaySummary): Boolean = d.tracked && d.usedMs <= (d.budgetMinutes + GRACE_MINUTES) * MINUTE_MS

    /**
     * [finished] holds finished days only, in any order. [today] is not counted: it can still go
     * wrong. Days with no row at all are treated as untracked.
     */
    fun compute(finished: List<DaySummary>, today: LocalDate): StreakState {
        val byDay = finished.filter { it.day < today }.associateBy { it.day }
        if (byDay.isEmpty()) return StreakState(0, 0)
        var run = 0
        var best = 0
        var gap = 0
        var day = byDay.keys.min()
        while (day < today) {
            val d = byDay[day]
            if (d == null || !d.tracked) {
                gap++
                if (gap > MAX_UNTRACKED_IN_A_ROW) run = 0
            } else {
                gap = 0
                run = if (isGood(d)) run + 1 else 0
                best = maxOf(best, run)
            }
            day = day.plusDays(1)
        }
        return StreakState(run, best)
    }
}

enum class Outfit(val id: String, val streakDays: Int) {
    PLAIN("plain", 0),
    SCARF("scarf", 3),
    TOPPER("topper", 7),
    ASTRONAUT("astronaut", 21);

    companion object {
        fun byId(id: String?): Outfit = entries.firstOrNull { it.id == id } ?: PLAIN
        /** Earned with the best streak ever, so a broken streak never takes an outfit away. */
        fun unlocked(bestStreak: Int, isPro: Boolean): Set<Outfit> =
            entries.filter { isPro || bestStreak >= it.streakDays }.toSet()
        fun next(bestStreak: Int): Outfit? = entries.filter { it.streakDays > bestStreak }.minByOrNull { it.streakDays }
    }
}
