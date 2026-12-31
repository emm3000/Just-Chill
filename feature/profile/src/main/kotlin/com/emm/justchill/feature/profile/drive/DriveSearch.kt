package com.emm.justchill.feature.profile.drive

import com.emm.justchill.core.domain.shared.error.DomainException

sealed interface DriveSearch {

    data object NotDone : DriveSearch

    data class Done(val copies: List<ListedDriveCopy>) : DriveSearch

    data class Failed(val failure: DomainException) : DriveSearch
}
