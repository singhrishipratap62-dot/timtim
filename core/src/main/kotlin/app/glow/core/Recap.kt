package app.glow.core

import java.time.LocalDate

/** One finished day, with what the weekly recap needs. */
data class RecapDay(val summary: DaySummary, val sessions: Int)

/**
 * The seven days before today against the seven before those. Today is left out, because it is not over.
 * Days without tracking are left out of the averages, and [changeMinutes] is null when either week is too thin to compare.
 */
data class Recap(
    val daysTracked: Int,
    val daysInside: Int,
    val averageMinutes: Int,
    val changeMinutes: Int?,
    val sessions: Int,
) {
    companion object {
        const val MIN_DAYS = 3
        /** Smaller than this is noise, and the card says "about the same". */
        const val SAME_MINUTES = 5

        fun of(days: List<RecapDay>, today: LocalDate): Recap? {
            fun week(from: Long, to: Long) = days.filter { it.summary.day >= today.minusDays(from) && it.summary.day <= today.minusDays(to) }
            fun List<RecapDay>.tracked() = filter { it.summary.tracked }
            fun List<RecapDay>.average() = UsageCalculator.minutes(sumOf { it.summary.usedMs } / size)
            val now = week(7, 1)
            val good = now.tracked()
            if (good.size < MIN_DAYS) return null
            val before = week(14, 8).tracked()
            return Recap(
                daysTracked = good.size,
                daysInside = good.count { StreakEngine.isGood(it.summary) },
                averageMinutes = good.average(),
                changeMinutes = if (before.size >= MIN_DAYS) good.average() - before.average() else null,
                sessions = now.sumOf { it.sessions },
            )
        }
    }
}
