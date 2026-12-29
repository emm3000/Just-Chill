package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.saveable.rememberSaveable
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType

@Stable
class ScreenResults(
    val createdCategory: ResultSlot<CreatedCategory>,
    val createdAccount: ResultSlot<CreatedAccount>,
    val savedMonth: ResultSlot<YearMonth>,
    val pickedFile: ResultSlot<PickedFile>,
    val padType: ResultSlot<TransactionType>,
)

@Composable
fun rememberScreenResults(): ScreenResults {
    val createdCategory: MutableState<CreatedCategory?> =
        rememberSaveable(stateSaver = createdCategorySaver) { mutableStateOf(null) }
    val createdAccount: MutableState<CreatedAccount?> =
        rememberSaveable(stateSaver = createdAccountSaver) { mutableStateOf(null) }
    val savedMonth: MutableState<YearMonth?> =
        rememberSaveable(stateSaver = savedMonthSaver) { mutableStateOf(null) }
    val pickedFile: MutableState<PickedFile?> = retain { mutableStateOf(null) }
    val padType: MutableState<TransactionType?> = rememberSaveable { mutableStateOf(null) }
    return remember {
        ScreenResults(
            createdCategory = ResultSlot(createdCategory),
            createdAccount = ResultSlot(createdAccount),
            savedMonth = ResultSlot(savedMonth),
            pickedFile = ResultSlot(pickedFile),
            padType = ResultSlot(padType),
        )
    }
}
