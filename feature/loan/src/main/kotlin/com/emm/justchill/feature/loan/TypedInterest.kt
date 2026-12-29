package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.MAX_INTEREST_BPS

private const val PERCENT_SIGN: String = "%"

data class TypedInterest(val text: String = "", val isLastEditRefused: Boolean = false, val refusalCount: Int = 0) {

    val bps: Int get() = percentTextToBps(text)

    fun typed(newText: String): TypedInterest =
        if (newText == text) this else copy(text = newText, isLastEditRefused = false)

    fun refusing(refusedText: String): TypedInterest = if (isAboveTheLimit(refusedText)) {
        copy(isLastEditRefused = true, refusalCount = refusalCount + 1)
    } else {
        this
    }

    fun closedWith(shownText: String): TypedInterest = if (isInterest(shownText)) typed(shownText) else this
}

internal fun canChangeInterest(from: String, to: String): Boolean {
    val addsNoNumber: Boolean =
        to.length > from.length && sanitizeInterestPercentInput(to) == sanitizeInterestPercentInput(from)
    return !addsNoNumber && isInterest(to)
}

private fun isInterest(text: String): Boolean = writtenNumberOrNull(text) != null && !isAboveTheLimit(text)

private fun isAboveTheLimit(text: String): Boolean {
    val number: String = writtenNumberOrNull(text) ?: return false
    return percentTextToBps(number) > MAX_INTEREST_BPS
}

private fun writtenNumberOrNull(text: String): String? {
    val number: String = text.trim().removeSuffix(PERCENT_SIGN).trimEnd()
    return number.takeIf { it == sanitizeInterestPercentInput(it) }
}

internal fun typedInterestOf(bps: Int): TypedInterest = TypedInterest(if (bps == 0) "" else bpsToPercentText(bps))

internal val TypedInterest.percentLabel: String?
    get() = if (bps == 0) null else "${bpsToPercentText(bps)}%"
