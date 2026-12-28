package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.atoms.FieldError
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun CsvExportRow(
    icon: ImageVector,
    label: String,
    meta: String,
    isEnabled: Boolean,
    hasFailed: Boolean,
    onClick: () -> Unit,
) {
    ProfileRow(icon = icon, label = label, meta = meta, enabled = isEnabled, onClick = onClick)
    CsvExportFailure(hasFailed = hasFailed)
}

@Composable
private fun CsvExportFailure(hasFailed: Boolean) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        FieldError(
            message = if (hasFailed) ProfileMessage.CsvExportFailed.toText() else null,
            modifier = Modifier
                .padding(start = spacing.s4 + spacing.s5 + spacing.s3, end = spacing.s4)
                .padding(bottom = spacing.s3),
        )
    }
}
