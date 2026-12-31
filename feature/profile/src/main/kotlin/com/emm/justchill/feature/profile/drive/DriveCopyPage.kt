package com.emm.justchill.feature.profile.drive

import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure

sealed interface DriveCopyPage {

    data object Reading : DriveCopyPage

    data object Unreadable : DriveCopyPage

    data object Off : DriveCopyPage

    sealed interface On : DriveCopyPage {
        val lastCopy: String?
    }

    data class NothingToKeep(override val lastCopy: String?) : On

    data class Copying(override val lastCopy: String?) : On

    data class Waiting(override val lastCopy: String?, val isUpToDate: Boolean, val failure: DriveCopyFailure?) : On
}
