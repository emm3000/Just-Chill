package com.emm.justchill.core.backup

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.minimalConfig
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.resumable.MemoryResumableCache
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration

internal class StorageOfTheAccount(private val userId: String) {

    private val objects: MutableList<String> = CopyOnWriteArrayList()

    val copies: List<String>
        get() = objects.filterNot { name: String -> name.endsWith(MANIFEST) }.sorted()

    @Volatile
    var isOffline: Boolean = false

    @Volatile
    var isListingBroken: Boolean = false

    @Volatile
    var listings: Int = 0
        private set

    fun hold(fileName: String) {
        objects += listOf(fileName, fileName + MANIFEST)
    }

    fun dropAllBut(fileName: String) {
        objects.retainAll(listOf(fileName, fileName + MANIFEST))
    }

    fun empty() {
        objects.clear()
    }

    @OptIn(SupabaseExperimental::class)
    suspend fun client(): SupabaseClient = createSupabaseClient(
        supabaseUrl = "https://project.supabase.co",
        supabaseKey = "test-anon-key",
    ) {
        requestTimeout = Duration.INFINITE
        httpEngine = MockEngine { request -> answer(request) }
        install(Auth) { minimalConfig() }
        install(Storage) { resumable { cache = MemoryResumableCache() } }
    }.also { client: SupabaseClient ->
        client.auth.awaitInitialization()
        client.auth.importSession(sessionOf(userId), autoRefresh = false)
    }

    private suspend fun MockRequestHandleScope.answer(request: HttpRequestData): HttpResponseData {
        if (isOffline) throw IOException("offline")
        val body: String = request.body.toByteArray().decodeToString()
        return when {
            request.method == HttpMethod.Delete -> json("[]").also {
                objects.removeIf { name: String -> "\"$userId/$name\"" in body }
            }

            isListingBroken -> respond("{}", HttpStatusCode.InternalServerError)

            "\"offset\":0" in body -> json(objects.toListing()).also { listings++ }

            else -> json("[]")
        }
    }

    private fun MockRequestHandleScope.json(content: String): HttpResponseData =
        respond(content, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))

    private fun List<String>.toListing(): String = joinToString(prefix = "[", postfix = "]") { name: String ->
        """{"name":"$name","id":"$name","metadata":{},""" +
            """"created_at":"$DAY","updated_at":"$DAY","last_accessed_at":"$DAY"}"""
    }

    private companion object {
        const val MANIFEST: String = ".manifest.json"
        const val DAY: String = "2026-12-28T09:00:00Z"

        fun sessionOf(userId: String): UserSession = UserSession(
            accessToken = "access-token",
            refreshToken = "refresh-token",
            expiresIn = 3600L,
            tokenType = "bearer",
            user = UserInfo(id = userId, aud = "authenticated"),
        )
    }
}
