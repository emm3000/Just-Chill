package com.emm.justchill.feature.transaction.capture

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.then
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmType
import kotlin.math.roundToInt

internal const val PAD_FRAME_TAG: String = "frame"

internal val PAD_WINDOWS: List<Pair<Int, Int>> = listOf(
    360 to 728,
    360 to 720,
    360 to 640,
    360 to 568,
    320 to 640,
)

internal fun ComposeContentTestRule.showPad(
    width: Int,
    height: Int,
    fontScale: Float,
    state: () -> AddTransactionUiState = { populatedCaptureState() },
    keyboardHeight: () -> Dp = { 0.dp },
    onIntent: (AddTransactionIntent) -> Unit = {},
    onAmountHero: (TextStyle, Density) -> Unit = { _, _ -> },
) {
    setContent {
        DeviceConfigurationOverride(
            DeviceConfigurationOverride.ForcedSize(DpSize(width.dp, height.dp)) then
                DeviceConfigurationOverride.FontScale(fontScale) then
                DeviceConfigurationOverride.WindowInsets(keyboardInsets(keyboardHeight())),
        ) {
            EmmTheme {
                onAmountHero(LocalEmmType.current.amountHero, LocalDensity.current)
                Box(modifier = Modifier.fillMaxSize().testTag(PAD_FRAME_TAG)) {
                    AddTransactionScreenContent(
                        state = state(),
                        onIntent = onIntent,
                        onClose = {},
                        onOpenTransactions = {},
                        onSave = {},
                    )
                }
            }
        }
    }
}

private fun keyboardInsets(height: Dp): WindowInsetsCompat = WindowInsetsCompat.Builder()
    .setInsets(
        WindowInsetsCompat.Type.ime(),
        Insets.of(0, 0, 0, height.value.roundToInt()),
    )
    .build()
