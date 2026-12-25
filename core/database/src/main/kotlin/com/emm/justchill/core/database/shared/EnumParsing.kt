package com.emm.justchill.core.database.shared

import kotlin.enums.enumEntries

inline fun <reified T : Enum<T>> enumValueOrNull(value: String): T? = enumEntries<T>().firstOrNull { it.name == value }
