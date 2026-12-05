package com.lihan.triply.auth.client

import com.lihan.triply.auth.dto.TokenPair
import com.lihan.triply.auth.exception.AuthProviderException
import com.lihan.triply.auth.exception.AuthRateLimitException
import com.lihan.triply.auth.exception.EmailNotConfirmedException
import com.lihan.triply.auth.exception.InvalidCredentialsException
import com.lihan.triply.auth.exception.UserAlreadyExistsException
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException
import tools.jackson.databind.ObjectMapper

@Component
class SupabaseAuthClient(
    private val supabaseAuthRestClient: RestClient,
    private val objectMapper: ObjectMapper
) {

    fun signUp(email: String, password: String): TokenPair {
        val response = executeAuthRequest {
            supabaseAuthRestClient.post()
                .uri("/auth/v1/signup")
                .body(SupabaseCredentialsRequest(email = email, password = password))
                .retrieve()
                .body(SupabaseTokenResponse::class.java)
        }
        return toTokenPair(response)
    }

    fun signInWithPassword(email: String, password: String): TokenPair {
        val response = executeAuthRequest {
            supabaseAuthRestClient.post()
                .uri("/auth/v1/token?grant_type=password")
                .body(SupabaseCredentialsRequest(email = email, password = password))
                .retrieve()
                .body(SupabaseTokenResponse::class.java)
        }
        return toTokenPair(response)
    }

    fun refreshToken(refreshToken: String): TokenPair {
        val response = executeAuthRequest {
            supabaseAuthRestClient.post()
                .uri("/auth/v1/token?grant_type=refresh_token")
                .body(SupabaseRefreshRequest(refreshToken = refreshToken))
                .retrieve()
                .body(SupabaseTokenResponse::class.java)
        }
        return toTokenPair(response)
    }

    fun logout(authorizationHeader: String) {
        executeAuthRequest {
            supabaseAuthRestClient.post()
                .uri("/auth/v1/logout")
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .retrieve()
                .toBodilessEntity()
        }
    }

    private inline fun <T> executeAuthRequest(block: () -> T): T {
        return try {
            block()
        } catch (ex: RestClientResponseException) {
            throw mapSupabaseException(ex)
        }
    }

    private fun toTokenPair(response: SupabaseTokenResponse?): TokenPair {
        val accessToken = response?.accessToken?.takeIf { it.isNotBlank() }
        val refreshToken = response?.refreshToken?.takeIf { it.isNotBlank() }

        if (accessToken == null || refreshToken == null) {
            throw AuthProviderException("Supabase Auth did not return a valid token pair.")
        }

        return TokenPair(accessToken = accessToken, refreshToken = refreshToken)
    }

    private fun mapSupabaseException(ex: RestClientResponseException): RuntimeException {
        val parsed = parseErrorBody(ex.responseBodyAsString)
        val code = parsed?.errorCode ?: parsed?.error

        return when (code) {
            "invalid_credentials",
            "invalid_grant",
            "refresh_token_not_found",
            "refresh_token_already_used" -> InvalidCredentialsException()
            "email_not_confirmed" -> EmailNotConfirmedException()
            "user_already_exists", "email_exists" -> UserAlreadyExistsException()
            "over_request_rate_limit", "over_email_send_rate_limit" -> AuthRateLimitException()
            else -> when (ex.statusCode.value()) {
                401 -> InvalidCredentialsException()
                403 -> EmailNotConfirmedException()
                409 -> UserAlreadyExistsException()
                429 -> AuthRateLimitException()
                else -> AuthProviderException(
                    parsed?.msg ?: parsed?.errorDescription ?: "Authentication provider error."
                )
            }
        }
    }

    private fun parseErrorBody(body: String): SupabaseErrorResponse? {
        if (body.isBlank()) return null
        return runCatching {
            objectMapper.readValue(body, SupabaseErrorResponse::class.java)
        }.getOrNull()
    }
}
