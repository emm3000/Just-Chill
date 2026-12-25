package com.emm.justchill.core.backup.shared

import kotlin.enums.enumEntries

inline fun <reified T : Enum<T>> enumValueOrNull(value: String): T? = enumEntries<T>().firstOrNull { it.name == value }
