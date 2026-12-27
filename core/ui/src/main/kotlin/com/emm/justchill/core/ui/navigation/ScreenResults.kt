package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.saveable.rememberSaveable
import com.emm.justchill.core.domain.shared.YearMonth

@Stable
class ScreenResults(
    val createdCategory: ScreenResult<CreatedCategory>,
    val savedMonth: ScreenResult<YearMonth>,
    val importJson: ScreenResult<String>,
)

@Composable
fun rememberScreenResults(): ScreenResults {
    val createdCategory: MutableState<CreatedCategory?> =
        rememberSaveable(stateSaver = createdCategorySaver) { mutableStateOf(null) }
    val savedMonth: MutableState<YearMonth?> =
        rememberSaveable(stateSaver = savedMonthSaver) { mutableStateOf(null) }
    val importJson: MutableState<String?> = retain { mutableStateOf(null) }
    return remember {
        ScreenResults(
            createdCategory = ScreenResult(createdCategory),
            savedMonth = ScreenResult(savedMonth),
            importJson = ScreenResult(importJson),
        )
    }
}
