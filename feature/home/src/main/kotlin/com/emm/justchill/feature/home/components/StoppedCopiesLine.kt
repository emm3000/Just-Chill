package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.backup.StoppedCopies
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun StoppedCopiesLine(reason: StoppedCopies, onOpenDriveCopy: () -> Unit, modifier: Modifier = Modifier) {
    ListRow(
        title = reason.text(),
        isTitleWhole = true,
        end = RowEnd.Chevron,
        lead = {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = LocalEmmColors.current.warning,
                modifier = Modifier.size(LocalEmmSpacing.current.s6),
            )
        },
        action = LabeledAction(label = "Abrir Copia en Google Drive", onClick = onOpenDriveCopy),
        modifier = modifier,
    )
}

private fun StoppedCopies.text(): String = when (this) {
    StoppedCopies.AccessLost -> "Google ya no nos da permiso para guardar copias. Conéctalo otra vez"
    StoppedCopies.DriveFull -> "Tu cuenta de Google está llena. Libera espacio para tus copias"
    StoppedCopies.ChangesWaiting -> "Tus cambios llevan más de un día sin copia. Guárdalos ahora"
}
