package app.glow.core

/** Amounts a person can choose before a focus lock starts. Prices shown come from Google Play. */
enum class Pledge(val rupees: Int, val productId: String) {
    TEN(10, "pass_10"),
    TWENTY_NINE(29, "pass_29"),
    FORTY_NINE(49, "pass_49"),
    NINETY_NINE(99, "pass_99");

    companion object {
        fun byProductId(id: String?): Pledge? = entries.firstOrNull { it.productId == id }
    }
}

/**
 * A running focus session. With a [pledge] it is a "focus lock": the only ways out are finishing,
 * buying the pass chosen up front, or the free slow exit ([exitRequestedAt] plus a wait).
 */
data class FocusSession(
    val startedAt: Stamp,
    val durationMs: Long,
    val pledge: Pledge? = null,
    val exitRequestedAt: Stamp? = null,
) {
    val isLock: Boolean get() = pledge != null

    fun remainingMs(now: Stamp): Long = (durationMs - now.elapsedSince(startedAt)).coerceAtLeast(0L)
    fun isFinished(now: Stamp): Boolean = remainingMs(now) == 0L

    fun slowExitRemainingMs(now: Stamp): Long? =
        exitRequestedAt?.let { (SLOW_EXIT_MS - now.elapsedSince(it)).coerceAtLeast(0L) }

    /** Ordinary sessions can be stopped at once; locks only after the slow exit has run. */
    fun canEndNow(now: Stamp): Boolean = !isLock || slowExitRemainingMs(now) == 0L

    fun encode(): String {
        fun Stamp.enc() = "$wallMs,$elapsedMs,$bootCount"
        return listOf(startedAt.enc(), durationMs, pledge?.productId ?: "", exitRequestedAt?.enc() ?: "").joinToString("|")
    }

    companion object {
        const val SLOW_EXIT_MS = 10 * MINUTE_MS
        const val MIN_MINUTES = 10
        const val MAX_MINUTES = 180
        val PRESETS = listOf(25, 50)

        fun decode(s: String?): FocusSession? = runCatching {
            fun stamp(x: String) = x.split(",").let { Stamp(it[0].toLong(), it[1].toLong(), it[2].toInt()) }
            val p = s!!.split("|")
            FocusSession(stamp(p[0]), p[1].toLong(), Pledge.byProductId(p[2]), p[3].takeIf { it.isNotEmpty() }?.let(::stamp))
        }.getOrNull()
    }
}
