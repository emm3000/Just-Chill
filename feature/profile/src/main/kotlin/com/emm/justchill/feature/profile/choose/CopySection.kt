package com.emm.justchill.feature.profile.choose

import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

private const val DAYS_OF_A_WEEK: Int = 7

internal class CopySection(val title: String, val copies: List<CloudSnapshot>)

internal fun List<CloudSnapshot>.toSections(today: LocalDate): List<CopySection> {
    val [thisWeek: List<CloudSnapshot>, before: List<CloudSnapshot>] =
        partition { copy: CloudSnapshot -> copy.takenAtLocalTime.date.daysUntil(today) < DAYS_OF_A_WEEK }
    return listOf(CopySection("Esta semana", thisWeek), CopySection("Antes", before))
        .filter { section: CopySection -> section.copies.isNotEmpty() }
}
