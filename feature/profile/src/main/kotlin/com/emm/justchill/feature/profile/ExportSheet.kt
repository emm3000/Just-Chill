package com.emm.justchill.feature.profile

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import com.emm.justchill.core.domain.transaction.TransactionsCsvScope
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.atoms.SectionLevel
import com.emm.justchill.core.ui.atoms.rememberExpandedSheetState
import kotlinx.coroutines.flow.first

internal class ExportActions(
    val onOpen: () -> Unit,
    val onBackup: () -> Unit,
    val onCsv: (TransactionsCsvScope) -> Unit,
    val onCsvFailureShow: () -> Unit,
)

@Composable
internal fun ExportSheet(
    op: ProfileOp,
    csvFailure: CsvExportFailureUi?,
    actions: ExportActions,
    onDismiss: () -> Unit,
) {
    val sheetState: SheetState = rememberExpandedSheetState()
    val idle: Boolean = op == ProfileOp.None
    val isFailureWaiting: Boolean = csvFailure?.isShown == false
    val shownFailureScope: TransactionsCsvScope? = csvFailure?.takeIf { failure -> failure.isShown }?.scope

    LaunchedEffect(isFailureWaiting) {
        if (isFailureWaiting) {
            sheetState.awaitStaying()
            actions.onCsvFailureShow()
        }
    }

    EmmSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        SectionHeader(title = "Exportar", level = SectionLevel.Group)
        ProfileRow(
            icon = Icons.Outlined.FileDownload,
            label = "Respaldo completo",
            meta = "Un archivo para restaurar todo",
            enabled = idle,
            onClick = actions.onBackup,
        )
        CsvExportRow(
            icon = Icons.Outlined.CalendarMonth,
            label = "Movimientos de este mes",
            meta = "CSV para Excel",
            isEnabled = idle,
            hasFailed = shownFailureScope == TransactionsCsvScope.CurrentMonth,
            onClick = { actions.onCsv(TransactionsCsvScope.CurrentMonth) },
        )
        CsvExportRow(
            icon = Icons.Outlined.TableChart,
            label = "Todos los movimientos",
            meta = "CSV con todo tu historial",
            isEnabled = idle,
            hasFailed = shownFailureScope == TransactionsCsvScope.Everything,
            onClick = { actions.onCsv(TransactionsCsvScope.Everything) },
        )
    }
}

private suspend fun SheetState.awaitStaying() {
    snapshotFlow { targetValue }.first { target -> target != SheetValue.Hidden }
}
