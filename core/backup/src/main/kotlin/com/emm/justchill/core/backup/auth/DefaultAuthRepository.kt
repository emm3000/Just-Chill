package com.emm.justchill.core.backup.auth

import com.emm.justchill.core.backup.shared.ioDispatcher
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.auth.SignOutResult
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.exception.SessionRequiredException
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.exceptions.UnauthorizedRestException
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import io.github.jan.supabase.auth.status.SessionStatus as SupabaseSessionStatus

class DefaultAuthRepository(private val client: SupabaseClient) : AuthRepository {

    override val sessionStatus: Flow<SessionStatus>
        get() = client.auth.sessionStatus
            .map { status -> status.toDomain(::storedSessionOrNull) }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    override suspend fun signIn(email: String, password: String): AuthUser = authCall {
        client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        val user = client.auth.currentUserOrNull()
            ?: throw DomainException.Unauthorized("Sign-in succeeded but no session was established")
        user.toDomain()
    }

    override suspend fun signUp(email: String, password: String): AuthUser? = authCall {
        client.auth.signUpWith(Email) {
            this.email = email
            this.password = password
        }
        client.auth.currentUserOrNull()?.toDomain()
    }

    override suspend fun signInWithGoogle(idToken: String, rawNonce: String): AuthUser = authCall {
        client.auth.signInWith(IDToken) {
            this.idToken = idToken
            provider = Google
            nonce = rawNonce
        }
        val user = client.auth.currentUserOrNull()
            ?: throw DomainException.Unauthorized("Sign-in succeeded but no session was established")
        user.toDomain()
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    override suspend fun signOut(): SignOutResult = authCall {
        val isRefreshFailing: Boolean = client.auth.sessionStatus.value is SupabaseSessionStatus.RefreshFailure
        val revoked: Boolean = try {
            client.auth.signOut(SignOutScope.LOCAL)
            !isRefreshFailing
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
        client.auth.clearSession()
        if (revoked) SignOutResult.Revoked else SignOutResult.LocalOnly
    }

    override suspend fun resendConfirmationEmail(email: String): Unit = authCall {
        client.auth.resendEmail(OtpType.Email.SIGNUP, email)
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    override suspend fun deleteAccount(): Unit = authCall {
        requestAccountDeletion()
        try {
            client.auth.signOut(SignOutScope.LOCAL)
        } catch (e: CancellationException) {
            throw e
        } catch (ignoredAsTheAccountIsGone: Exception) {
        } finally {
            withContext(NonCancellable) { client.auth.clearSession() }
        }
    }

    private suspend fun requestAccountDeletion() {
        try {
            client.postgrest.rpc("delete_account")
        } catch (e: SessionRequiredException) {
            if (client.auth.sessionStatus.value is SupabaseSessionStatus.NotAuthenticated) throw e
            throw DomainException.NetworkUnavailable(e)
        }
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private suspend fun storedSessionOrNull(): UserSession? = try {
        client.auth.sessionManager.loadSession()
    } catch (e: CancellationException) {
        throw e
    } catch (unreadableAsSupabaseTreatsIt: Exception) {
        null
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend inline fun <T> authCall(crossinline block: suspend () -> T): T = withContext(ioDispatcher) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: DomainException) {
            throw e
        } catch (e: Throwable) {
            throw e.toAuthDomainException()
        }
    }
}

internal suspend fun SupabaseSessionStatus.toDomain(storedSession: suspend () -> UserSession?): SessionStatus =
    when (this) {
        is SupabaseSessionStatus.Authenticated -> session.toDomainStatus()
        is SupabaseSessionStatus.Initializing -> SessionStatus.Initializing
        is SupabaseSessionStatus.NotAuthenticated -> SessionStatus.NotAuthenticated
        is SupabaseSessionStatus.RefreshFailure -> storedSession().toDomainStatus()
    }

private fun UserSession?.toDomainStatus(): SessionStatus {
    val user: UserInfo = this?.user ?: return SessionStatus.NotAuthenticated
    return SessionStatus.Authenticated(user.toDomain())
}

internal fun UserInfo.toDomain(): AuthUser = AuthUser(userId = id, email = email)

private val VALIDATION_AUTH_CODES: Map<AuthErrorCode, ValidationCode> = mapOf(
    AuthErrorCode.WeakPassword to ValidationCode.PasswordTooWeak,
    AuthErrorCode.EmailExists to ValidationCode.EmailAlreadyRegistered,
    AuthErrorCode.UserAlreadyExists to ValidationCode.EmailAlreadyRegistered,
    AuthErrorCode.EmailAddressInvalid to ValidationCode.EmailInvalid,
    AuthErrorCode.ValidationFailed to ValidationCode.Unspecified,
    AuthErrorCode.SamePassword to ValidationCode.PasswordUnchanged,
)

internal fun Throwable.toAuthDomainException(): DomainException = when (this) {
    is AuthRestException -> VALIDATION_AUTH_CODES[errorCode]?.let { validationCode ->
        DomainException.ValidationError(
            message = errorDescription,
            code = validationCode,
            cause = this,
        )
    } ?: DomainException.Unauthorized(
        message = "Authentication error: $errorDescription",
        cause = this,
    )

    is UnauthorizedRestException -> DomainException.Unauthorized(
        message = description ?: "Unauthorized",
        cause = this,
    )

    is SessionRequiredException -> DomainException.Unauthorized(
        message = "Postgrest call required a session but none was attached",
        cause = this,
    )

    is RestException -> DomainException.RemoteRejected(
        message = "The auth server rejected the request: HTTP $statusCode: $error.",
        statusCode = statusCode,
        cause = this,
    )

    is HttpRequestException,
    is HttpRequestTimeoutException,
    -> DomainException.NetworkUnavailable(this)

    else -> DomainException.Unknown(this)
}
