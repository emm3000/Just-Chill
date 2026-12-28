package com.emm.justchill.core.presentation.amount

private const val LARGEST_DIGIT: Int = 9

sealed interface KeypadKey {

    data class Digit(val value: Int) : KeypadKey {
        init {
            require(value in 0..LARGEST_DIGIT) { "$value is not one digit" }
        }
    }

    data object Point : KeypadKey

    data object DeleteLast : KeypadKey

    data object DeleteAll : KeypadKey
}
