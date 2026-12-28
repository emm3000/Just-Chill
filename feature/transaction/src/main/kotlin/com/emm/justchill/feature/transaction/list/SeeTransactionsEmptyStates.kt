package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import com.emm.justchill.core.ui.atoms.OutlinedCta
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun EmptyNoTransactionsAtAll(modifier: Modifier = Modifier) {
    EmptyMessage(
        title = "Aún sin transacciones",
        hint = "Las que registres aparecerán acá agrupadas por día.",
        icon = Icons.Outlined.Receipt,
        modifier = modifier,
    )
}

@Composable
internal fun EmptyMonth(modifier: Modifier = Modifier) {
    EmptyMessage(
        title = "Sin movimientos este mes",
        hint = "Toca el mes de arriba para cambiarlo.",
        icon = Icons.Outlined.CalendarMonth,
        modifier = modifier,
    )
}

@Composable
internal fun EmptyFilteredNoResults(
    query: String,
    activeCategoryName: String?,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val title: String = when {
        activeCategoryName != null -> "Sin resultados para «$activeCategoryName»"
        query.isNotEmpty() -> "Sin resultados para «$query»"
        else -> "Sin movimientos con esos filtros"
    }

    EmptyMessage(
        title = title,
        hint = "Prueba con otro nombre, otro monto, o limpia los filtros activos.",
        modifier = modifier,
    ) {
        OutlinedCta(
            label = "Limpiar filtros",
            onClick = onClear,
            modifier = Modifier.padding(top = spacing.s3),
            leading = {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = null,
                    tint = LocalEmmColors.current.textPrimary,
                    modifier = Modifier.size(spacing.s5),
                )
            },
        )
    }
}

@Composable
private fun EmptyMessage(
    title: String,
    hint: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        modifier = modifier.padding(horizontal = spacing.s6, vertical = spacing.s8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.s2, Alignment.CenterVertically),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier
                    .padding(bottom = spacing.s2)
                    .size(spacing.s8),
            )
        }
        Text(text = title, style = type.headlineM, color = colors.textPrimary, textAlign = TextAlign.Center)
        Text(text = hint, style = type.bodyM, color = colors.textSecondary, textAlign = TextAlign.Center)
        action?.invoke()
    }
}
