package com.emm.justchill.feature.loan

private val blanks: Regex = Regex("\\s+")

internal fun firstName(personName: String): String = personName.trim().split(blanks).first()
