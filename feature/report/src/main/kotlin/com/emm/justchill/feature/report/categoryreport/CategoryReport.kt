package com.emm.justchill.feature.report.categoryreport

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.CategoryTile
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.OutdatedRowsNotice
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.report.ReportFreshness
import com.emm.justchill.feature.report.components.LastMonths
import com.emm.justchill.feature.report.components.SpendHero
import com.emm.justchill.feature.report.components.resolvedCategoryIcon
import com.emm.justchill.feature.report.movementCountText
import com.emm.justchill.feature.report.unsignedFormatted

@Composable
internal fun CategoryReport(
    report: CategoryReportUi,
    freshness: ReportFreshness,
    onRetry: () -> Unit,
    onOpenMovement: (String) -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    LazyColumn(contentPadding = PaddingValues(bottom = spacing.s8), modifier = Modifier.fillMaxSize()) {
        if (freshness != ReportFreshness.UpToDate) {
            item {
                OutdatedRowsNotice(
                    text = "No pudimos volver a leer esta categoría.",
                    isRetrying = freshness == ReportFreshness.RetryingOutdated,
                    onRetry = onRetry,
                    modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s2),
                )
            }
        }
        item { SpendHero(label = report.spendLabel, spend = report.spend, explanation = report.explanation) }
        item { LastMonths(title = report.lastMonthsTitle, months = report.comparedMonths, timing = report.timing) }
        if (report.movements.isEmpty()) {
            item { NoMovements(report.noMovementsText) }
        } else {
            item { SectionTitle(title = report.monthTitle, total = movementCountText(report.movements.size)) }
        }
        items(items = report.movements, key = CategoryMovementUi::transactionId) { movement: CategoryMovementUi ->
            MovementRow(movement = movement, report = report, onOpenMovement = onOpenMovement)
        }
    }
}

@Composable
private fun MovementRow(movement: CategoryMovementUi, report: CategoryReportUi, onOpenMovement: (String) -> Unit) {
    ListRow(
        title = movement.title(report.name),
        secondLine = movement.dayAndAccount(report.today),
        end = RowEnd.Amount(movement.amount.unsignedFormatted()),
        lead = { CategoryTile(icon = resolvedCategoryIcon(report.iconId), colorId = report.colorId) },
        action = LabeledAction(label = "Ver el movimiento", onClick = { onOpenMovement(movement.transactionId) }),
    )
}

@Composable
private fun NoMovements(text: String) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Text(
        text = text,
        style = LocalEmmType.current.bodyL,
        color = LocalEmmColors.current.textSecondary,
        modifier = Modifier.padding(start = spacing.s5, top = spacing.s6, end = spacing.s5),
    )
}
