package com.emm.justchill.feature.home.limitpad.components

internal data class LimitPadHeights(val question: Int, val amount: Int, val keypad: Int, val keypadMargin: Int)

internal fun limitPadHeights(
    room: Int,
    question: Int,
    amount: IntRange,
    keypad: IntRange,
    widestKeypadMargin: Int,
): LimitPadHeights {
    val questionHeight: Int = question.coerceAtMost(room - amount.first - keypad.first).coerceAtLeast(0)
    val amountHeight: Int = (room - questionHeight - keypad.first).coerceIn(amount)
    val keypadHeight: Int = (room - questionHeight - amountHeight).coerceIn(keypad)
    val spare: Int = room - questionHeight - amountHeight - keypadHeight
    return LimitPadHeights(
        question = questionHeight,
        amount = amountHeight,
        keypad = keypadHeight,
        keypadMargin = (spare / 2).coerceIn(0, widestKeypadMargin),
    )
}
