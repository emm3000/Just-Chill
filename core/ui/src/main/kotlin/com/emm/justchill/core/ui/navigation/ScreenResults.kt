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
    val createdCategory: ResultSlot<CreatedCategory>,
    val savedMonth: ResultSlot<YearMonth>,
    val pickedBackup: ResultSlot<PickedBackup>,
)

@Composable
fun rememberScreenResults(): ScreenResults {
    val createdCategory: MutableState<CreatedCategory?> =
        rememberSaveable(stateSaver = createdCategorySaver) { mutableStateOf(null) }
    val savedMonth: MutableState<YearMonth?> =
        rememberSaveable(stateSaver = savedMonthSaver) { mutableStateOf(null) }
    val pickedBackup: MutableState<PickedBackup?> = retain { mutableStateOf(null) }
    return remember {
        ScreenResults(
            createdCategory = ResultSlot(createdCategory),
            savedMonth = ResultSlot(savedMonth),
            pickedBackup = ResultSlot(pickedBackup),
        )
    }
}
