package com.emm.justchill.core.presentation.format

import com.emm.justchill.core.domain.shared.Money
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WIDEST: Int = 4

class CompactSolesTest {

    @Test
    fun `an amount under one sol never reads as zero`() {
        assertEquals(listOf("<1", "<1", "1"), shown(1L, 99L, 100L))
    }

    @Test
    fun `soles are rounded to the nearest one`() {
        assertEquals(listOf("270", "270", "271"), shown(27_006L, 27_049L, 27_050L))
    }

    @Test
    fun `thousands keep one decimal under ten thousand`() {
        assertEquals(listOf("1k", "1.2k", "1.3k", "9.9k"), shown(100_000L, 123_456L, 125_000L, 994_900L))
    }

    @Test
    fun `thousands are whole from ten thousand on`() {
        assertEquals(listOf("10k", "12k", "999k"), shown(1_000_000L, 1_249_900L, 99_949_900L))
    }

    @Test
    fun `an amount that rounds up to the next unit is written in it`() {
        assertEquals(listOf("1k", "10k", "1M", "10M"), shown(99_950L, 995_000L, 99_950_000L, 995_000_000L))
    }

    @Test
    fun `millions keep one decimal under ten million`() {
        assertEquals(listOf("1.2M", "12M"), shown(123_456_789L, 1_234_567_890L))
    }

    @Test
    fun `no amount up to a hundred million soles takes more than four characters`() {
        val everyMagnitude: List<Long> = generateSequence(1L) { cents: Long -> cents * 10L }
            .takeWhile { cents: Long -> cents < 100_000_000_00L }
            .flatMap { cents: Long -> listOf(cents, cents * 5L - 1L, cents * 9L, cents * 10L - 1L) }
            .filter { cents: Long -> cents < 100_000_000_00L }
            .toList()

        everyMagnitude.forEach { cents: Long ->
            val text: String = Money(cents).compactSoles()
            assertEquals(true, text.length <= WIDEST, "$cents reads $text")
        }
    }

    private fun shown(vararg cents: Long): List<String> = cents.map { Money(it).compactSoles() }
}
