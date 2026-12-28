package com.emm.justchill.shell

internal fun copyFile(name: String): String =
    checkNotNull(AppHostRule::class.java.getResource("/backup/$name")) { "No copy is called $name" }.readText()
