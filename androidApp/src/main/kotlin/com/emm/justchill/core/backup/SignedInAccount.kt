package com.emm.justchill.core.backup

import kotlin.concurrent.Volatile

internal class SignedInAccount {

    @Volatile
    var userId: String? = null
}
