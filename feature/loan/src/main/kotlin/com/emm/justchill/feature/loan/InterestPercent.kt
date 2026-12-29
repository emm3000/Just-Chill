package com.emm.justchill.feature.loan

private const val BPS_PER_PERCENT_POINT = 100
private const val PERCENT_DECIMALS = 2

internal fun percentTextToBps(rawText: String): Int {
    val normalized = rawText.replace(',', '.')
    val digitsAndDot = normalized.filter { it.isDigit() || it == '.' }
    val integerPart = digitsAndDot.substringBefore('.')
    val fractionPart = if ('.' in digitsAndDot) {
        digitsAndDot.substringAfter('.').filter(Char::isDigit)
    } else {
        ""
    }
    val twoDecimals = fractionPart.take(PERCENT_DECIMALS).padEnd(PERCENT_DECIMALS, '0')
    val combined = integerPart.ifEmpty { "0" } + twoDecimals
    return (combined.toLongOrNull() ?: Int.MAX_VALUE.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
}

internal fun bpsToPercentText(bps: Int): String {
    val whole = bps / BPS_PER_PERCENT_POINT
    val fraction = bps % BPS_PER_PERCENT_POINT
    val decimals: String = fraction.toString().padStart(PERCENT_DECIMALS, '0').trimEnd('0')
    return if (decimals.isEmpty()) whole.toString() else "$whole.$decimals"
}

internal fun sanitizeInterestPercentInput(rawText: String): String {
    val builder = StringBuilder()
    var hasSeparator = false
    var fractionDigits = 0
    for (ch in rawText) {
        when {
            ch.isDigit() && !hasSeparator -> builder.append(ch)

            ch.isDigit() && fractionDigits < PERCENT_DECIMALS -> {
                builder.append(ch)
                fractionDigits++
            }

            (ch == '.' || ch == ',') && !hasSeparator -> {
                builder.append(ch)
                hasSeparator = true
            }
        }
    }
    return builder.toString()
}
