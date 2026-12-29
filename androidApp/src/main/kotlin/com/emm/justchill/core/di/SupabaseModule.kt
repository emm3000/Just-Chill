package com.emm.justchill.core.di

import com.emm.justchill.core.SupabaseConfig
import com.emm.justchill.core.backup.auth.DefaultAuthRepository
import com.emm.justchill.core.backup.auth.SessionBoundWork
import com.emm.justchill.core.backup.auth.keepSessionOnRefusedRefresh
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.logging.LogLevel
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import kotlin.time.Clock

val supabaseModule: Module = module {
    single { provideSupabaseClient(get(), get(), get(), OkHttp.create()) }

    singleOf(::SessionBoundWork)

    factoryOf(::DefaultAuthRepository) { bind<AuthRepository>() }
    factoryOf(::GetSessionStatusUseCase)
}

internal fun provideSupabaseClient(
    config: SupabaseConfig,
    sessions: SessionManager,
    clock: Clock,
    engine: HttpClientEngine,
): SupabaseClient = createSupabaseClient(supabaseUrl = config.url, supabaseKey = config.anonKey) {
    httpEngine = engine
    defaultLogLevel = LogLevel.NONE
    @OptIn(SupabaseInternal::class)
    httpConfig { install(keepSessionOnRefusedRefresh(clock)) }
    install(Auth) {
        sessionManager = sessions
        enableLifecycleCallbacks = false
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
}
