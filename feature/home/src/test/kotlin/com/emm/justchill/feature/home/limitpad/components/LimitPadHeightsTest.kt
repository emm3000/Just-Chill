package com.emm.justchill.feature.home.limitpad.components

import kotlin.test.Test
import kotlin.test.assertEquals

class LimitPadHeightsTest {

    private val amount: IntRange = 40..106
    private val keypad: IntRange = 192..224

    @Test
    fun `everything has its own height where it fits`() {
        assertEquals(
            LimitPadHeights(question = 100, amount = 106, keypad = 224, keypadMargin = 0),
            heightsIn(room = 430),
        )
    }

    @Test
    fun `the keys give way before the amount`() {
        assertEquals(
            LimitPadHeights(question = 100, amount = 106, keypad = 223, keypadMargin = 0),
            heightsIn(room = 429),
        )
    }

    @Test
    fun `the amount gives way once the keys are at their shortest`() {
        assertEquals(
            LimitPadHeights(question = 100, amount = 105, keypad = 192, keypadMargin = 0),
            heightsIn(room = 397),
        )
    }

    @Test
    fun `the question is whole until the amount is at its shortest`() {
        assertEquals(
            LimitPadHeights(question = 100, amount = 40, keypad = 192, keypadMargin = 0),
            heightsIn(room = 332),
        )
    }

    @Test
    fun `the question gives way last`() {
        assertEquals(
            LimitPadHeights(question = 99, amount = 40, keypad = 192, keypadMargin = 0),
            heightsIn(room = 331),
        )
    }

    @Test
    fun `room to spare parts the keys from what is above them as from what is below`() {
        assertEquals(
            LimitPadHeights(question = 100, amount = 106, keypad = 224, keypadMargin = 11),
            heightsIn(room = 452),
        )
    }

    @Test
    fun `the keys are parted no more than their margin`() {
        assertEquals(12, heightsIn(room = 454).keypadMargin)
        assertEquals(12, heightsIn(room = 800).keypadMargin)
    }

    private fun heightsIn(room: Int): LimitPadHeights = limitPadHeights(
        room = room,
        question = 100,
        amount = amount,
        keypad = keypad,
        widestKeypadMargin = 12,
    )
}
