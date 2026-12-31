package com.emm.justchill.feature.profile

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    modifier: Modifier = Modifier,
    appVersion: String = "",
    onLimitClick: () -> Unit = {},
    onCategoriesClick: () -> Unit = {},
    onAccountsClick: () -> Unit = {},
    onExportClick: () -> Unit = {},
    onCopyExportClick: () -> Unit = {},
    onCsvExportClick: () -> Unit = {},
    onCsvFailureShow: () -> Unit = {},
    onDriveCopyClick: () -> Unit = {},
    onBringCopyClick: () -> Unit = {},
    onPrivacyClick: () -> Unit = {},
    onDialogDismiss: () -> Unit = {},
    onThemeClick: () -> Unit = {},
    onThemeChoose: (ThemeChoice) -> Unit = {},
    onBack: () -> Unit = {},
) {
    val scrollState: ScrollState = rememberScrollState()

    when (val dialog: ProfileDialog = state.dialog) {
        ProfileDialog.None -> Unit

        ProfileDialog.Export -> ExportSheet(
            isExporting = state.isExporting,
            csvFailure = state.csvFailure,
            actions = ExportActions(
                onCopy = onCopyExportClick,
                onCsv = onCsvExportClick,
                onCsvFailureShow = onCsvFailureShow,
            ),
            onDismiss = onDialogDismiss,
        )

        ProfileDialog.Theme -> ThemeSheet(chosen = state.theme, onChoose = onThemeChoose, onDismiss = onDialogDismiss)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LocalEmmColors.current.bg)
            .verticalScroll(scrollState),
    ) {
        ScreenHeader(title = "Ajustes", exit = HeaderExit.Back(onBack))
        MonthSection(
            state = state,
            onLimitClick = onLimitClick,
            onCategoriesClick = onCategoriesClick,
            onAccountsClick = onAccountsClick,
        )
        DataSection(
            state = state,
            onExportClick = onExportClick,
            onDriveCopyClick = onDriveCopyClick,
            onBringCopyClick = onBringCopyClick,
        )
        AppSection(theme = state.theme, onThemeClick = onThemeClick, onPrivacyClick = onPrivacyClick)
        AppVersion(appVersion)
    }
}

@Composable
private fun AppVersion(appVersion: String) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    Text(
        text = "Versión $appVersion",
        style = LocalEmmType.current.bodyM,
        color = LocalEmmColors.current.textSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.s5, vertical = spacing.s6),
    )
}

@Preview
@Composable
private fun ProfileScreenDarkPreview() {
    ProfileScreenPreview(isDark = true)
}

@Preview
@Composable
private fun ProfileScreenLightPreview() {
    ProfileScreenPreview(isDark = false)
}

private val previewLimit: Money = Money(180_000L)

@Composable
private fun ProfileScreenPreview(isDark: Boolean) {
    EmmTheme(isDark = isDark) {
        ProfileScreen(
            state = ProfileUiState(
                monthlyLimit = MonthlyLimitUi.Answered(previewLimit),
                categoryCount = 15,
                accountNames = listOf("Yape", "Efectivo", "BCP"),
                driveCopyLine = "La última, 30 dic, 21:40",
            ),
            appVersion = "2.7.0",
        )
    }
}
