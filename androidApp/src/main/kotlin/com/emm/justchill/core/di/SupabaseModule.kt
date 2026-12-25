package com.emm.justchill.core.di

import com.emm.justchill.core.SupabaseConfig
import com.emm.justchill.core.backup.auth.DefaultAuthRepository
import com.emm.justchill.core.backup.auth.SessionAutoRefresh
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.lifecycle.isInForeground
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
import kotlin.time.Clock

val supabaseModule: Module = module {
    single { provideSupabaseClient(get(), get(), get(), OkHttp.create()) }

    factoryOf(::DefaultAuthRepository) { bind<AuthRepository>() }
    factoryOf(::GetSessionStatusUseCase)
}

// The session manager is injected rather than defaulted: supabase-kt persists the refresh token to
// the platform's default preference store, and each platform needs one the OS will not copy off.
internal fun provideSupabaseClient(
    config: SupabaseConfig,
    sessions: SessionManager,
    clock: Clock,
    engine: HttpClientEngine,
): SupabaseClient = createSupabaseClient(supabaseUrl = config.url, supabaseKey = config.anonKey) {
    httpEngine = engine
    install(Auth) {
        sessionManager = sessions
        autoLoadFromStorage = false
        @OptIn(SupabaseInternal::class)
        autoSetupPlatform = false
    }
    install(Postgrest) {
        @OptIn(SupabaseExperimental::class)
        requireValidSession = true
    }
    install(Storage) {
        @OptIn(SupabaseExperimental::class)
        requireValidSession = true
    }
    defaultSerializer = KotlinXSerializer(
        json = Json {
            ignoreUnknownKeys = true
        },
    )
}.also { client -> client.auth.startSessionAutoRefresh(clock) }

@OptIn(SupabaseInternal::class)
private fun Auth.startSessionAutoRefresh(clock: Clock) {
    val autoRefresh = SessionAutoRefresh(auth = this, clock = clock)
    // Immediate: an expired session has to stop reading as signed in before ON_RESUME starts a backup.
    authScope.launch(Dispatchers.Main.immediate) { autoRefresh.follow(isInForeground()) }
}
