package com.emm.justchill.feature.transaction.split

data class TypedPerson(val name: String = "", val refusal: NameRefusal? = null, val refusalCount: Int = 0) {

    val isPending: Boolean get() = name.isNotBlank()

    fun renamed(name: String): TypedPerson = copy(name = name, refusal = null)

    fun refusedAs(refusal: NameRefusal): TypedPerson = copy(refusal = refusal, refusalCount = refusalCount + 1)
}
