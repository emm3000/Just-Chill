package com.emm.justchill.feature.profile.cloud

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.ui.theme.EmmColors

internal fun CloudCopyStatus.icon(): ImageVector = when (severity()) {
    CloudCopySeverity.Danger -> Icons.Rounded.Error

    CloudCopySeverity.Warning ->
        if (this == CloudCopyStatus.ConsentPending) Icons.Rounded.Info else Icons.Rounded.Warning

    CloudCopySeverity.Normal -> calmIcon()
}

private fun CloudCopyStatus.calmIcon(): ImageVector = when (this) {
    CloudCopyStatus.NeedsAccount -> Icons.Rounded.CloudOff

    is CloudCopyStatus.UpToDate,
    is CloudCopyStatus.BroughtBack,
    -> Icons.Rounded.CloudDone

    else -> Icons.Rounded.CloudUpload
}

internal fun CloudCopyStatus.tint(colors: EmmColors): Color = when (severity()) {
    CloudCopySeverity.Danger -> colors.danger
    CloudCopySeverity.Warning -> colors.warning
    CloudCopySeverity.Normal -> calmTint(colors)
}

private fun CloudCopyStatus.calmTint(colors: EmmColors): Color = when (this) {
    CloudCopyStatus.Uploading,
    is CloudCopyStatus.UpToDate,
    is CloudCopyStatus.BroughtBack,
    -> colors.textPrimary

    else -> colors.textSecondary
}
