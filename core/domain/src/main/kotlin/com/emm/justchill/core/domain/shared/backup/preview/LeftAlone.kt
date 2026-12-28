package com.emm.justchill.core.domain.shared.backup.preview

data class LeftAlone(val lentDebts: Int, val borrowedDebts: Int, val monthsWithLimit: Int) {

    val isNothing: Boolean = lentDebts == 0 && borrowedDebts == 0 && monthsWithLimit == 0
}
