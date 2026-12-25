package com.emm.justchill.core.backup.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal suspend fun SupabaseClient.settled(): SupabaseClient = also { it.auth.awaitInitialization() }

internal val DISABLED_REQUEST_TIMEOUT: Duration = Duration.INFINITE

internal val HANG_BOUND: Duration = 10.seconds
