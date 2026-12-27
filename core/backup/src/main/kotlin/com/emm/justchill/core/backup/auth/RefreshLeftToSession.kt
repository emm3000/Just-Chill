package com.emm.justchill.core.backup.auth

import kotlin.coroutines.CoroutineContext

internal object RefreshLeftToSession : CoroutineContext.Element, CoroutineContext.Key<RefreshLeftToSession> {

    override val key: CoroutineContext.Key<RefreshLeftToSession> get() = this
}
