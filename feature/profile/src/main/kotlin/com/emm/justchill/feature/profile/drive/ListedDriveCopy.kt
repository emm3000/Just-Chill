package com.emm.justchill.feature.profile.drive

import com.emm.justchill.core.domain.shared.backup.DriveCopy

data class ListedDriveCopy(val copy: DriveCopy, val moment: String, val isFromThisPhone: Boolean)
