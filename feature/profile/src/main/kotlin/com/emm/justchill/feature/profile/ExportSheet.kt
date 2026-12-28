package com.emm.justchill.feature.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.FailureLine
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.rememberExpandedSheetState
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import kotlinx.coroutines.flow.first

@Composable
internal fun ExportSheet(
    op: ProfileOp,
    csvFailure: CsvExportFailureUi?,
    actions: ExportActions,
    onDismiss: () -> Unit,
) {
    val sheetState: SheetState = rememberExpandedSheetState()
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val isIdle: Boolean = op == ProfileOp.None
    val isFailureWaiting: Boolean = csvFailure?.isShown == false

    LaunchedEffect(isFailureWaiting) {
        if (isFailureWaiting) {
            sheetState.awaitStaying()
            actions.onCsvFailureShow()
        }
    }

    EmmSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            SheetTitle(text = "Guardar en un archivo")
            Text(
                text = "Tú eliges dónde queda. No sale de tu teléfono si no lo envías.",
                style = LocalEmmType.current.bodyL,
                color = LocalEmmColors.current.textSecondary,
                modifier = Modifier.padding(horizontal = spacing.s5).padding(bottom = spacing.s2),
            )
            ExportRow(
                icon = Icons.Rounded.Download,
                title = "Copia completa",
                secondLine = "Para volver a traerla a JustChill",
                action = LabeledAction(label = "Guardar la copia", onClick = actions.onCopy).takeIf { isIdle },
            )
            ExportRow(
                icon = Icons.Rounded.TableChart,
                title = "Tabla para Excel",
                secondLine = "Todos tus movimientos, en CSV",
                action = LabeledAction(label = "Enviar la tabla", onClick = actions.onCsv).takeIf { isIdle },
            )
            FailureLine(
                message = ProfileMessage.CsvExportFailed.toText().takeIf { csvFailure?.isShown == true },
                failureCount = 0,
                modifier = Modifier.padding(horizontal = spacing.s5).padding(bottom = spacing.s4),
            )
        }
    }
}

@Composable
private fun ExportRow(icon: ImageVector, title: String, secondLine: String, action: LabeledAction?) {
    ListRow(
        title = title,
        secondLine = secondLine,
        end = if (action == null) RowEnd.Bare else RowEnd.Chevron,
        lead = { IconPlate(icon = icon) },
        action = action,
    )
}

private suspend fun SheetState.awaitStaying() {
    snapshotFlow { targetValue }.first { target -> target != SheetValue.Hidden }
}
