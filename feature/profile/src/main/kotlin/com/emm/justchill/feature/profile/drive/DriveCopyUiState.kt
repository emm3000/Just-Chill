package com.emm.justchill.feature.profile.drive

import com.emm.justchill.core.presentation.mvi.UiState

data class DriveCopyUiState(
    val page: DriveCopyPage = DriveCopyPage.Reading,
    val isConnecting: Boolean = false,
    val isCountingCopies: Boolean = false,
    val deletion: DriveCopyDeletion? = null,
) : UiState
