package app.glow.core

enum class UsageEventType { RESUMED, PAUSED, SCREEN_OFF }

data class UsageEvent(val timeMs: Long, val packageName: String, val type: UsageEventType)

object UsageCalculator {
    /**
     * Foreground time per package inside [fromMs, toMs).
     *
     * Pass events that start before [fromMs] too, so that an app already open at midnight is
     * counted from midnight. An app still open at [toMs] is counted up to [toMs].
     */
    fun foregroundMs(events: List<UsageEvent>, fromMs: Long, toMs: Long): Map<String, Long> {
        val totals = HashMap<String, Long>()
        var current: String? = null
        var since = 0L

        fun close(at: Long) {
            val pkg = current ?: return
            val start = maxOf(since, fromMs)
            val end = minOf(at, toMs)
            if (end > start) totals[pkg] = (totals[pkg] ?: 0L) + (end - start)
            current = null
        }

        for (e in events.sortedBy { it.timeMs }) {
            if (e.timeMs >= toMs) break
            when (e.type) {
                UsageEventType.RESUMED -> if (current != e.packageName) {
                    close(e.timeMs)
                    current = e.packageName
                    since = e.timeMs
                }
                UsageEventType.PAUSED -> if (current == e.packageName) close(e.timeMs)
                UsageEventType.SCREEN_OFF -> close(e.timeMs)
            }
        }
        close(toMs)
        return totals
    }

    /** The package on screen after [events], starting from [previous]. Null means none known. */
    fun foregroundPackage(events: List<UsageEvent>, previous: String?): String? {
        var current = previous
        for (e in events.sortedBy { it.timeMs }) {
            when (e.type) {
                UsageEventType.RESUMED -> current = e.packageName
                // A pause alone is not trusted: the next app's RESUMED follows within milliseconds,
                // and dropping the package in between would let the block screen flicker.
                UsageEventType.PAUSED -> Unit
                UsageEventType.SCREEN_OFF -> current = null
            }
        }
        return current
    }

    fun minutes(ms: Long): Int = (ms / MINUTE_MS).toInt()
}

object Budget {
    const val MIN_MINUTES = 15
    const val MAX_MINUTES = 180
    const val STEP_MINUTES = 5
    const val DEFAULT_MINUTES = 45

    fun clamp(minutes: Int): Int = (minutes.coerceIn(MIN_MINUTES, MAX_MINUTES) / STEP_MINUTES) * STEP_MINUTES
    fun remainingMinutes(usedMinutes: Int, budgetMinutes: Int): Int = (budgetMinutes - usedMinutes).coerceAtLeast(0)
    fun isSpent(usedMs: Long, budgetMinutes: Int): Boolean = usedMs >= budgetMinutes * MINUTE_MS
}
