package com.emm.justchill.feature.profile.drive

import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.domain.shared.backup.DriveCopyMemory
import com.emm.justchill.core.domain.shared.backup.DriveCopyName
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.feature.profile.replace.copyMomentText
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class DriveCopyCatalog(
    private val copies: DriveCopies,
    private val memory: DriveCopyMemory,
    private val todayFlow: TodayFlow,
    private val zone: TimeZone,
) {

    suspend fun newestFirst(): List<ListedDriveCopy> = copies.all()
        .mapNotNull { copy: DriveCopy -> DriveCopyName.parse(copy.name)?.let { name: DriveCopyName -> copy to name } }
        .sortedByDescending { [_, name: DriveCopyName] -> name.takenAt }
        .map { [copy: DriveCopy, name: DriveCopyName] ->
            ListedDriveCopy(
                copy = copy,
                moment = copyMomentText(name.takenAt.toLocalDateTime(zone), todayFlow.today()),
                isFromThisPhone = name.phoneCode == memory.phoneCode,
            )
        }
}
