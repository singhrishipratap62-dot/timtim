package app.glow.core

import java.time.DayOfWeek
import java.time.LocalDateTime

/**
 * A repeating time block, e.g. 8 AM to 1 PM on weekdays. [endMinute] <= [startMinute] means it runs
 * past midnight and belongs to the day it starts on. Equal times mean a full 24 hours.
 */
data class FocusWindow(
    val id: Long,
    val days: Set<DayOfWeek>,
    val startMinute: Int,
    val endMinute: Int,
    val enabled: Boolean = true,
) {
    init {
        require(startMinute in 0 until DAY && endMinute in 0 until DAY) { "minute of day out of range" }
    }

    fun isActive(at: LocalDateTime): Boolean {
        if (!enabled) return false
        val m = at.hour * 60 + at.minute
        val today = at.dayOfWeek
        return if (startMinute < endMinute) {
            today in days && m in startMinute until endMinute
        } else {
            (today in days && m >= startMinute) || (today.minus(1) in days && m < endMinute)
        }
    }

    fun lengthMinutes(): Int = if (startMinute < endMinute) endMinute - startMinute else DAY - startMinute + endMinute

    /** One line per window, for simple storage: "id|1,2,3|480|780|1". */
    fun encode(): String = listOf(id, days.map { it.value }.sorted().joinToString(","), startMinute, endMinute, if (enabled) 1 else 0).joinToString("|")

    companion object {
        const val DAY = 24 * 60

        fun decode(s: String): FocusWindow? = runCatching {
            val p = s.split("|")
            FocusWindow(
                id = p[0].toLong(),
                days = p[1].split(",").filter { it.isNotBlank() }.map { DayOfWeek.of(it.toInt()) }.toSet(),
                startMinute = p[2].toInt(),
                endMinute = p[3].toInt(),
                enabled = p[4] == "1",
            )
        }.getOrNull()
    }
}
