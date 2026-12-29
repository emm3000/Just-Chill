package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.feature.loan.TypedInterest

internal fun EditLoanPage.Editing.following(told: EditLoanIntent.FieldTold): EditLoanPage.Editing = when (told) {
    is EditLoanIntent.OtherPersonNameChanged -> typing(told.name)

    is EditLoanIntent.InterestChanged -> charging { typed(told.percentText) }

    is EditLoanIntent.InterestRefused -> charging { refusing(told.percentText) }

    is EditLoanIntent.InterestClosed ->
        if (sheet == EditLoanSheet.Interest) charging { closedWith(told.percentText) }.withoutSheet() else this
}

internal fun EditLoanPage.Editing.typing(name: String): EditLoanPage.Editing =
    if (sheet != EditLoanSheet.OtherPerson || name == otherPersonName) {
        this
    } else {
        copy(otherPersonName = name, readerRefusals = 0)
    }

private fun EditLoanPage.Editing.charging(change: TypedInterest.() -> TypedInterest): EditLoanPage.Editing {
    val changed: TypedInterest = interest.change()
    return if (sheet != EditLoanSheet.Interest || changed == interest) {
        this
    } else {
        copy(
            edits = edits.copy(interest = changed),
            writing = if (writing.isRunning) writing else writing.withoutFailure(),
        )
    }
}
