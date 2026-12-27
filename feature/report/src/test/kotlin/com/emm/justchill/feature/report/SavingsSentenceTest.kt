package com.emm.justchill.feature.report

import kotlin.test.Test
import kotlin.test.assertEquals

class SavingsSentenceTest {

    @Test
    fun `a rate above the earlier one says how many points more`() {
        assertEquals(
            "Ahorraste el 44% de lo que entró, 34 puntos más que en los 6 meses previos.",
            savingsSentence(ratePercent = 44, deltaPoints = 34),
        )
    }

    @Test
    fun `a rate below the earlier one says how many points less`() {
        assertEquals(
            "Ahorraste el 20% de lo que entró, 3 puntos menos que en los 6 meses previos.",
            savingsSentence(ratePercent = 20, deltaPoints = -3),
        )
    }

    @Test
    fun `a rate equal to the earlier one says so without a difference`() {
        assertEquals(
            "Ahorraste el 25% de lo que entró, lo mismo que en los 6 meses previos.",
            savingsSentence(ratePercent = 25, deltaPoints = 0),
        )
    }

    @Test
    fun `with no earlier months it says only the rate in its period`() {
        assertEquals(
            "Ahorraste el 30% de lo que entró en los últimos 6 meses.",
            savingsSentence(ratePercent = 30, deltaPoints = null),
        )
    }

    @Test
    fun `a rate below zero says what was spent out of what came in`() {
        assertEquals(
            "Gastaste el 112% de lo que entró en los últimos 6 meses.",
            savingsSentence(ratePercent = -12, deltaPoints = null),
        )
    }

    @Test
    fun `below zero a falling rate is more spent`() {
        assertEquals(
            "Gastaste el 112% de lo que entró, 32 puntos más que en los 6 meses previos.",
            savingsSentence(ratePercent = -12, deltaPoints = -32),
        )
    }

    @Test
    fun `below zero a rising rate is less spent`() {
        assertEquals(
            "Gastaste el 120% de lo que entró, 8 puntos menos que en los 6 meses previos.",
            savingsSentence(ratePercent = -20, deltaPoints = 8),
        )
    }

    @Test
    fun `one point is singular`() {
        assertEquals(
            "Ahorraste el 21% de lo que entró, 1 punto más que en los 6 meses previos.",
            savingsSentence(ratePercent = 21, deltaPoints = 1),
        )
    }

    @Test
    fun `a rate of zero still reads as savings`() {
        assertEquals(
            "Ahorraste el 0% de lo que entró en los últimos 6 meses.",
            savingsSentence(ratePercent = 0, deltaPoints = null),
        )
    }

    @Test
    fun `with nothing in, it says so`() {
        assertEquals(
            "No entró dinero en los últimos 6 meses.",
            savingsSentence(ratePercent = null, deltaPoints = null),
        )
    }
}
