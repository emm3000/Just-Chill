package com.emm.justchill.feature.loan.personchooser

import androidx.compose.ui.unit.Dp
import com.emm.justchill.feature.loan.ChipTextRoom

internal const val CHIP_COLUMNS: Int = 2

internal const val OTHER_PERSON_LABEL: String = "Otra persona"

internal data class PersonGridFit(val people: List<String>, val rowHeight: Int, val hasInitials: Boolean) {

    private val rowCount: Int = people.size / CHIP_COLUMNS + 1

    fun heightWith(rowGap: Int): Int = rowHeight * rowCount + rowGap * (rowCount - 1)
}

internal fun ChipTextRoom.gridOf(people: List<String>, chipWidth: Int, initialSize: Dp): PersonGridFit {
    val hasInitials: Boolean = people.all { name: String -> hasRoomForEveryWord(name, chipWidth, initialSize) }
    val tallestOther: Int = heightOf(OTHER_PERSON_LABEL, chipWidth, initialSize)
    return PersonGridFit(
        people = people,
        rowHeight = people.fold(tallestOther) { tallest: Int, name: String ->
            maxOf(tallest, heightOf(name, chipWidth, initialSize.takeIf { hasInitials }))
        },
        hasInitials = hasInitials,
    )
}
