package com.emm.justchill.core.domain.shared.backup

import kotlin.time.Instant

private val PHONE_AND_TIME: Regex = Regex("""(.+)-(\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}Z)\.json\.gz""")

data class DriveCopyName(val phoneCode: String, val takenAt: Instant) {

    val text: String
        get() = "$phoneCode-${Instant.fromEpochSeconds(takenAt.epochSeconds)}.json.gz"

    companion object {

        fun parse(text: String): DriveCopyName? {
            val [_, phoneCode: String, time: String] = PHONE_AND_TIME.matchEntire(text)?.groupValues ?: return null
            val takenAt: Instant = Instant.parseOrNull(time) ?: return null
            return DriveCopyName(phoneCode, takenAt)
        }
    }
}
