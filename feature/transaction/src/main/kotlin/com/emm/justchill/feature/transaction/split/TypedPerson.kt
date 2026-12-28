package com.emm.justchill.feature.transaction.split

data class TypedPerson(val name: String = "", val isAlreadyIn: Boolean = false, val refusalCount: Int = 0) {

    val isPending: Boolean get() = name.isNotBlank()

    fun renamed(name: String): TypedPerson = copy(name = name, isAlreadyIn = false)

    fun refused(): TypedPerson = copy(isAlreadyIn = true, refusalCount = refusalCount + 1)
}
