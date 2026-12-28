package com.emm.justchill.core.presentation.amount

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.KeypadKey.DeleteAll
import com.emm.justchill.core.presentation.amount.KeypadKey.DeleteLast
import com.emm.justchill.core.presentation.amount.KeypadKey.Digit
import com.emm.justchill.core.presentation.amount.KeypadKey.Point
import com.emm.justchill.core.presentation.format.NumberFormatEs
import com.emm.justchill.core.presentation.format.formatNeutral

private const val MAX_WHOLE_DIGITS: Int = 7
private const val MAX_DECIMALS: Int = 2
private const val CENTS_PER_SOL: Long = 100L
private const val POINT: Char = '.'
private const val ZERO: String = "0"

private val WRITTEN_BY_THE_KEYS: Regex = Regex("""((0|[1-9]\d*)(\.\d{0,$MAX_DECIMALS})?)?""")

data class TypedAmount(val text: String = "", val refusedKeyCount: Int = 0) {

    init {
        require(WRITTEN_BY_THE_KEYS.matches(text)) { "The keys cannot write \"$text\"" }
    }

    private val hasPoint: Boolean
        get() = POINT in text

    private val wholeDigits: String
        get() = text.substringBefore(POINT)

    private val decimals: String
        get() = text.substringAfter(POINT, missingDelimiterValue = "")

    private val hasRoomForADigit: Boolean
        get() = if (hasPoint) decimals.length < MAX_DECIMALS else wholeDigits.length < MAX_WHOLE_DIGITS

    private val wholeSoles: Long
        get() = if (text.isEmpty()) 0L else wholeDigits.toLong()

    val money: Money
        get() = Money(wholeSoles * CENTS_PER_SOL + decimals.padEnd(MAX_DECIMALS, '0').toLong())

    val shown: String
        get() = NumberFormatEs.integer(wholeSoles) + text.removePrefix(wholeDigits)

    val spoken: String
        get() = when {
            text.isEmpty() -> "Sin monto"
            text.endsWith(POINT) -> "${formatNeutral(shown.dropLast(1))}, punto"
            else -> formatNeutral(shown)
        }

    fun after(key: KeypadKey): TypedAmount {
        val next: String = when (key) {
            is Digit -> textWithDigit(key.value)
            Point -> textWithPoint()
            DeleteLast -> text.dropLast(1)
            DeleteAll -> ""
        }
        return if (next == text) copy(refusedKeyCount = refusedKeyCount + 1) else copy(text = next)
    }

    private fun textWithDigit(digit: Int): String = when {
        text == ZERO -> digit.toString()
        hasRoomForADigit -> "$text$digit"
        else -> text
    }

    private fun textWithPoint(): String = when {
        hasPoint -> text
        text.isEmpty() -> "$ZERO$POINT"
        else -> "$text$POINT"
    }
}

fun Money.toTypedAmount(): TypedAmount {
    val wholeSoles: Long = cents / CENTS_PER_SOL
    val centsOfASol: Long = cents % CENTS_PER_SOL
    val text: String = when {
        cents == 0L -> ""
        centsOfASol == 0L -> wholeSoles.toString()
        else -> "$wholeSoles$POINT${centsOfASol.toString().padStart(MAX_DECIMALS, '0')}"
    }
    return TypedAmount(text)
}

fun typedAmountOrNull(text: String): TypedAmount? {
    val withPoint: String = text.trim().replace(',', POINT)
    val whole: String = withPoint.substringBefore(POINT).trimStart('0')
    val hasZeroAlone: Boolean = whole.isEmpty() && withPoint.isNotEmpty()
    val written: String = (if (hasZeroAlone) ZERO else whole) + withPoint.dropWhile { char: Char -> char != POINT }
    val fits: Boolean = whole.length <= MAX_WHOLE_DIGITS && WRITTEN_BY_THE_KEYS.matches(written)
    return if (fits) TypedAmount(written) else null
}
