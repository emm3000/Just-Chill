package com.emm.justchill.core.domain.shared.backup

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.previousOrSame
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

data class RetentionCandidate(val id: String, val takenAtEpochMillis: Long)

object SnapshotRetention {

    fun expired(candidates: List<RetentionCandidate>, now: Instant, zone: TimeZone): List<String> {
        val nowMillis: Long = now.toEpochMilliseconds()
        val aDayAgoMillis: Long = (now - 1.days).toEpochMilliseconds()
        val [future, eligible] = candidates.partition { it.takenAtEpochMillis > nowMillis }

        val survivors: MutableSet<String> = mutableSetOf()
        survivors += eligible.filter { it.takenAtEpochMillis >= aDayAgoMillis }.map { it.id }
        survivors += eligible.newestPerSlot(zone)
        survivors += future.newestPerSlot(zone)

        return candidates.sortedWith(CHRONOLOGICAL).map { it.id }.filter { it !in survivors }
    }

    const val DAILY_SLOTS: Int = 7

    const val WEEKLY_SLOTS: Int = 8

    const val MONTHLY_SLOTS: Int = 12
}

private fun List<RetentionCandidate>.newestPerSlot(zone: TimeZone): List<String> =
    newestPerBucket(SnapshotRetention.DAILY_SLOTS, zone) { day -> day } +
        newestPerBucket(SnapshotRetention.WEEKLY_SLOTS, zone) { day -> day.previousOrSame(DayOfWeek.MONDAY) } +
        newestPerBucket(SnapshotRetention.MONTHLY_SLOTS, zone) { day -> LocalDate(day.year, day.month, 1) }

private fun List<RetentionCandidate>.newestPerBucket(
    slots: Int,
    zone: TimeZone,
    bucketOf: (LocalDate) -> LocalDate,
): List<String> = groupBy { bucketOf(it.dayIn(zone)) }
    .entries
    .sortedByDescending { it.key }
    .take(slots)
    .map { [_, inBucket] -> inBucket.maxWith(CHRONOLOGICAL).id }

private fun RetentionCandidate.dayIn(zone: TimeZone): LocalDate =
    Instant.fromEpochMilliseconds(takenAtEpochMillis).toLocalDateTime(zone).date

private val CHRONOLOGICAL: Comparator<RetentionCandidate> =
    compareBy({ it.takenAtEpochMillis }, { it.id })
