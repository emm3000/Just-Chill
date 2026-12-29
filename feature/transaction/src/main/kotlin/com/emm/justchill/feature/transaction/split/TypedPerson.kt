package com.emm.justchill.feature.transaction.split

data class TypedPerson(
    val name: String = "",
    val refusal: NameRefusal? = null,
    val refusalCount: Int = 0,
    val rewriteCount: Int = 0,
    val textThatWentIn: String? = null,
) {

    val isPending: Boolean get() = name.isNotBlank()

    fun told(text: String, rewriteCount: Int): TypedPerson = when {
        rewriteCount != this.rewriteCount -> copy(name = typedAfterGoingIn(text))
        text == name -> this
        else -> copy(name = text, refusal = null)
    }

    fun emptied(textThatWentIn: String? = null): TypedPerson = copy(
        name = "",
        refusal = null,
        rewriteCount = rewriteCount + 1,
        textThatWentIn = textThatWentIn,
    )

    fun withoutRefusal(): TypedPerson = copy(refusal = null)

    fun refusedAs(refusal: NameRefusal, name: String): TypedPerson =
        copy(name = name, refusal = refusal, refusalCount = refusalCount + 1)

    private fun typedAfterGoingIn(text: String): String =
        if (textThatWentIn != null && text.startsWith(textThatWentIn)) text.removePrefix(textThatWentIn) else ""
}
