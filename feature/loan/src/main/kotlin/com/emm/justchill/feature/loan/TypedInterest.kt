package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.MAX_INTEREST_BPS

data class TypedInterest(val text: String = "", val isLastEditRefused: Boolean = false, val refusalCount: Int = 0) {

    val bps: Int get() = percentTextToBps(text)

    fun edited(newText: String): TypedInterest {
        val writable: String = sanitizeInterestPercentInput(newText)
        return if (percentTextToBps(writable) > MAX_INTEREST_BPS) {
            copy(isLastEditRefused = true, refusalCount = refusalCount + 1)
        } else {
            copy(text = writable, isLastEditRefused = false)
        }
    }
}

internal fun typedInterestOf(bps: Int): TypedInterest = TypedInterest(if (bps == 0) "" else bpsToPercentText(bps))

internal val TypedInterest.percentLabel: String?
    get() = if (bps == 0) null else "${bpsToPercentText(bps)}%"
