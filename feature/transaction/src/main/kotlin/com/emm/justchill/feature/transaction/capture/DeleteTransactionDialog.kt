package com.emm.justchill.feature.transaction.capture

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.formatCentsForDisplay
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.ui.atoms.CategoryTag
import com.emm.justchill.core.ui.atoms.EmmDialog
import com.emm.justchill.core.ui.atoms.IconBtnTone
import com.emm.justchill.core.ui.preview.PreviewRedmi15CWidth
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.core.ui.theme.TagHue

@Suppress("LongParameterList")
@Composable
internal fun DeleteTransactionDialog(
    type: TransactionType,
    amountCents: String,
    accountName: String?,
    categoryName: String?,
    categoryHue: TagHue?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors: EmmColors = LocalEmmColors.current
    val typography: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    val isSpend: Boolean = type == TransactionType.Spend
    val title: String = if (isSpend) "¿Eliminar este gasto?" else "¿Eliminar este ingreso?"

    EmmDialog(
        title = title,
        confirmLabel = "Eliminar",
        onConfirm = onConfirm,
        dismissLabel = "Cancelar",
        onDismiss = onDismiss,
        confirmTone = IconBtnTone.Danger,
    ) {
        Text(
            text = "Esta acción no se puede deshacer.",
            style = typography.bodyM,
            color = colors.textSecondary,
        )
        TransactionSummaryRow(
            isSpend = isSpend,
            amountCents = amountCents,
            accountName = accountName,
            categoryName = categoryName,
            categoryHue = categoryHue,
            modifier = Modifier.padding(top = spacing.s3),
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun TransactionSummaryRow(
    isSpend: Boolean,
    amountCents: String,
    accountName: String?,
    categoryName: String?,
    categoryHue: TagHue?,
    modifier: Modifier = Modifier,
) {
    val colors: EmmColors = LocalEmmColors.current
    val typography: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    val amountColor: Color = if (isSpend) colors.textPrimary else colors.success
    val amountDisplay: String = formatNeutral(formatCentsForDisplay(amountCents))

    Column(verticalArrangement = Arrangement.spacedBy(spacing.s1), modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.s2),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (categoryName != null && categoryHue != null) CategoryTag(name = categoryName, hue = categoryHue)
            }
            Text(text = amountDisplay, style = typography.amountM, color = amountColor, maxLines = 1)
        }
        if (accountName != null) {
            Text(text = accountName, style = typography.bodyM, color = colors.textSecondary)
        }
    }
}

@Preview
@Composable
private fun DeleteTransactionDialogPreview() {
    EmmTheme {
        val colors: EmmColors = LocalEmmColors.current
        DeleteTransactionDialog(
            type = TransactionType.Spend,
            amountCents = "8540",
            accountName = "Yape",
            categoryName = "Comida",
            categoryHue = colors.terracotta,
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview
@PreviewRedmi15CWidth
@Composable
private fun DeleteTransactionDialogOverflowPreview() {
    EmmTheme {
        val colors: EmmColors = LocalEmmColors.current
        DeleteTransactionDialog(
            type = TransactionType.Spend,
            amountCents = "99999999",
            accountName = "Tarjeta de crédito BCP",
            categoryName = "Cuidado personal y salud",
            categoryHue = colors.terracotta,
            onConfirm = {},
            onDismiss = {},
        )
    }
}
