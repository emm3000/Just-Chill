package com.emm.justchill.feature.profile

import com.emm.justchill.core.presentation.format.wholeSolesFormatted
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.feature.profile.phrase.accountNamesLine
import com.emm.justchill.feature.profile.phrase.daysAgoLabel

sealed interface LastExportUi {

    data object Never : LastExportUi

    data class DaysAgo(val days: Int) : LastExportUi
}

data class ProfileUiState(
    val isExporting: Boolean = false,
    val dialog: ProfileDialog = ProfileDialog.None,
    val csvFailure: CsvExportFailureUi? = null,
    val monthlyLimit: MonthlyLimitUi = MonthlyLimitUi.Reading,
    val categoryCount: Int? = null,
    val hasCategoryReadFailed: Boolean = false,
    val accountNames: List<String>? = null,
    val hasAccountReadFailed: Boolean = false,
    val lastExport: LastExportUi = LastExportUi.Never,
    val driveCopyLine: String? = null,
    val theme: ThemeChoice = ThemeChoice.Dark,
    val isChoosingFile: Boolean = false,
) : UiState {

    val limitLine: String?
        get() = when (monthlyLimit) {
            MonthlyLimitUi.Reading -> null
            MonthlyLimitUi.Unreadable -> "No pudimos leer tu límite"
            is MonthlyLimitUi.Answered -> monthlyLimit.amount?.wholeSolesFormatted() ?: "Sin límite"
        }

    val categoriesLine: String?
        get() = when {
            categoryCount != null -> categoryCountLine(categoryCount)
            hasCategoryReadFailed -> "No pudimos leer tus categorías"
            else -> null
        }

    val accountsLine: String?
        get() = when {
            accountNames != null -> accountNamesLine(accountNames)
            hasAccountReadFailed -> "No pudimos leer con qué pagas"
            else -> null
        }

    val hasCsvFailureWithNoSheet: Boolean
        get() = csvFailure != null && dialog != ProfileDialog.Export

    val isSavingFile: Boolean
        get() = isExporting || isChoosingFile

    val exportLine: String
        get() = when {
            isExporting -> "Preparando…"
            lastExport is LastExportUi.DaysAgo -> "La última vez, ${daysAgoLabel(lastExport.days)}"
            else -> "No tenemos registro de uno"
        }
}

private fun categoryCountLine(count: Int): String = when (count) {
    0 -> "Todavía no tienes ninguna"
    1 -> "1 categoría"
    else -> "$count categorías"
}

internal fun ProfileUiState.withDialog(dialog: ProfileDialog): ProfileUiState =
    copy(dialog = dialog, csvFailure = csvFailure?.takeUnless { failure -> failure.isShown })
