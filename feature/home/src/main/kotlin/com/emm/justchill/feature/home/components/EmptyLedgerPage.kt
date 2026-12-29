package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.EmptyState
import com.emm.justchill.core.ui.atoms.InlineAction
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.feature.home.ReadFailure

@Composable
internal fun EmptyLedgerPage(
    failure: ReadFailure?,
    onRetry: () -> Unit,
    isBringingCopy: Boolean,
    onBringCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (failure != null) OutdatedPageNotice(failure = failure, onRetry = onRetry)
        EmptyState(
            title = "Todavía no anotas nada",
            text = "Empieza con lo último que gastaste. Aquí verás cuánto llevas en el mes y en qué se va.",
            action = {
                InlineAction(
                    action = LabeledAction(label = "Traer una copia", onClick = onBringCopy),
                    isBusy = isBringingCopy,
                )
            },
            modifier = Modifier.weight(1f),
        )
    }
}
