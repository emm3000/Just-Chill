package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.IconBtn
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun SearchAndFilterActions(isFilterActive: Boolean, onIntent: (SeeTransactionsIntent) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Row(horizontalArrangement = Arrangement.spacedBy(spacing.s2)) {
        IconBtn(
            icon = Icons.Outlined.Search,
            contentDescription = "Buscar transacciones",
            onClick = { onIntent(SeeTransactionsIntent.ScreenChromeIntent.OnSearchRequested) },
        )
        Box {
            IconBtn(
                icon = Icons.Outlined.FilterList,
                contentDescription = if (isFilterActive) {
                    "Filtrar movimientos, filtro activo"
                } else {
                    "Filtrar movimientos"
                },
                onClick = { onIntent(SeeTransactionsIntent.ScreenChromeIntent.OnFilterSheetRequested) },
            )
            if (isFilterActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(spacing.s2)
                        .size(spacing.s2)
                        .background(LocalEmmColors.current.textPrimary, LocalEmmRadii.current.rFull),
                )
            }
        }
    }
}
