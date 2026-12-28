package com.emm.justchill.feature.transaction.capture

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.ui.preview.PreviewWindowEdges
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.LocalTime

@PreviewTest
@PreviewWindowEdges
@Composable
internal fun AddTransactionPopulatedScreenshot() {
    EmmTheme(isDark = isSystemInDarkTheme()) {
        AddTransactionScreenContent(
            state = populatedCaptureState(),
            onIntent = {},
            onClose = {},
        )
    }
}

@PreviewTest
@Preview(name = "360x640", device = "spec:width=360dp,height=640dp,dpi=320")
@Preview(
    name = "360x640 dark",
    device = "spec:width=360dp,height=640dp,dpi=320",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
internal fun AddTransactionNoAccountsScreenshot() {
    EmmTheme(isDark = isSystemInDarkTheme()) {
        AddTransactionScreenContent(
            state = noAccountsCaptureState(),
            onIntent = {},
            onClose = {},
        )
    }
}

@Preview(name = "360x568 font 130%", device = "spec:width=360dp,height=568dp,dpi=320", fontScale = 1.3f)
@Preview(
    name = "360x568 font 130% dark",
    device = "spec:width=360dp,height=568dp,dpi=320",
    fontScale = 1.3f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
internal annotation class PreviewSmallestPhoneLargerFont

@PreviewTest
@PreviewSmallestPhoneLargerFont
@Composable
internal fun AddTransactionLongestScreenshot() {
    EmmTheme(isDark = isSystemInDarkTheme()) {
        AddTransactionScreenContent(
            state = longestCaptureState(),
            onIntent = {},
            onClose = {},
        )
    }
}

@PreviewTest
@PreviewSmallestPhoneLargerFont
@Composable
internal fun AddTransactionIncomeScreenshot() {
    EmmTheme(isDark = isSystemInDarkTheme()) {
        AddTransactionScreenContent(
            state = incomeCaptureState(),
            onIntent = {},
            onClose = {},
        )
    }
}

@PreviewTest
@PreviewSmallestPhoneLargerFont
@Composable
internal fun AddTransactionTakenBackScreenshot() {
    EmmTheme(isDark = isSystemInDarkTheme()) {
        AddTransactionScreenContent(
            state = populatedCaptureState().copy(takenBackTime = LocalTime(hour = 14, minute = 30)),
            onIntent = {},
            onClose = {},
        )
    }
}

@PreviewTest
@PreviewSmallestPhoneLargerFont
@Composable
internal fun AddTransactionTakenBackIncomeScreenshot() {
    EmmTheme(isDark = isSystemInDarkTheme()) {
        AddTransactionScreenContent(
            state = incomeCaptureState().copy(takenBackTime = LocalTime(hour = 14, minute = 30)),
            onIntent = {},
            onClose = {},
        )
    }
}

@PreviewTest
@PreviewSmallestPhoneLargerFont
@Composable
internal fun AddTransactionSaveFailedScreenshot() {
    EmmTheme(isDark = isSystemInDarkTheme()) {
        AddTransactionScreenContent(
            state = longestCaptureState().copy(attempt = SaveAttempt.Failed),
            onIntent = {},
            onClose = {},
        )
    }
}

@PreviewTest
@PreviewSmallestPhoneLargerFont
@Composable
internal fun AddTransactionAmountMissingScreenshot() {
    EmmTheme(isDark = isSystemInDarkTheme()) {
        AddTransactionScreenContent(
            state = populatedCaptureState().copy(
                typed = TypedAmount(),
                attempt = SaveAttempt.Refused(MissingField.Amount),
            ),
            onIntent = {},
            onClose = {},
        )
    }
}

@PreviewTest
@PreviewSmallestPhoneLargerFont
@Composable
internal fun AddTransactionUnreadScreenshot() {
    EmmTheme(isDark = isSystemInDarkTheme()) {
        AddTransactionScreenContent(
            state = populatedCaptureState().copy(catalog = PadCatalog.Unread(isRetrying = false)),
            onIntent = {},
            onClose = {},
        )
    }
}
