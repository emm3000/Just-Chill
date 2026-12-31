package com.emm.justchill.feature.profile.drive

data class DriveCopyDeletion(val copyCount: Int, val isRunning: Boolean = false, val failure: String? = null)
