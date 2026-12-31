package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.feature.profile.drive.DriveSearch
import com.emm.justchill.feature.profile.replace.ReplaceQuestion
import com.emm.justchill.feature.profile.replace.ReplaceStep

data class BringCopyUiState(
    val isDriveOffered: Boolean = false,
    val isSearchingDrive: Boolean = false,
    val driveSearch: DriveSearch = DriveSearch.NotDone,
    val driveCopyOnItsWay: DriveCopy? = null,
    val isBringing: Boolean = false,
    val isChoosingFile: Boolean = false,
    val sheet: BringCopySheet = BringCopySheet.None,
) : UiState

internal fun BringCopyUiState.questionAt(step: ReplaceStep): ReplaceQuestion? =
    (sheet as? BringCopySheet.Replace)?.question?.takeIf { question: ReplaceQuestion -> question.step == step }

internal fun BringCopyUiState.withQuestion(change: ReplaceQuestion.() -> ReplaceQuestion): BringCopyUiState =
    when (sheet) {
        is BringCopySheet.Replace -> copy(sheet = BringCopySheet.Replace(sheet.question.change()))

        BringCopySheet.None,
        is BringCopySheet.FileRefused,
        -> this
    }
