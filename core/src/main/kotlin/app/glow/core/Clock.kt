package app.glow.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

const val MINUTE_MS: Long = 60_000L

/**
 * A moment recorded on two clocks.
 *
 * The wall clock can be moved by the user in Settings; [elapsedMs] (time since boot) cannot.
 * While the phone has not rebooted ([bootCount] unchanged) we measure with [elapsedMs], so moving
 * the clock forward does not end a focus lock early. After a reboot the wall clock is all we have.
 */
data class Stamp(val wallMs: Long, val elapsedMs: Long, val bootCount: Int) {
    fun elapsedSince(earlier: Stamp): Long {
        val diff = if (bootCount == earlier.bootCount) elapsedMs - earlier.elapsedMs else wallMs - earlier.wallMs
        return diff.coerceAtLeast(0L)
    }
}

fun dayOf(wallMs: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(wallMs).atZone(zone).toLocalDate()

fun startOfDayMs(day: LocalDate, zone: ZoneId): Long = day.atStartOfDay(zone).toInstant().toEpochMilli()

fun localDateTime(wallMs: Long, zone: ZoneId): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(wallMs), zone)
