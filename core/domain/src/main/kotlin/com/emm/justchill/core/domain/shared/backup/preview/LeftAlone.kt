package com.emm.justchill.core.domain.shared.backup.preview

data class LeftAlone(val lentDebts: Int, val borrowedDebts: Int, val monthsThatSetLimit: Int) {

    val isNothing: Boolean = lentDebts == 0 && borrowedDebts == 0 && monthsThatSetLimit == 0
}
