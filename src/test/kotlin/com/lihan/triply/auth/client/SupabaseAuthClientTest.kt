package com.lihan.triply.auth.client

import com.lihan.triply.auth.exception.AuthProviderException
import com.lihan.triply.auth.exception.AuthRateLimitException
import com.lihan.triply.auth.exception.EmailNotConfirmedException
import com.lihan.triply.auth.exception.InvalidCredentialsException
import com.lihan.triply.auth.exception.UserAlreadyExistsException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.header
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import tools.jackson.databind.json.JsonMapper

class SupabaseAuthClientTest {

    private lateinit var mockServer: MockRestServiceServer
    private lateinit var client: SupabaseAuthClient

    @BeforeEach
    fun setUp() {
        val builder = RestClient.builder()
            .baseUrl("https://demo-project.supabase.co")
            .defaultHeader("apikey", "demo-publishable-key")
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)

        mockServer = MockRestServiceServer.bindTo(builder).build()
        client = SupabaseAuthClient(
            supabaseAuthRestClient = builder.build(),
            objectMapper = JsonMapper.builder().build()
        )
    }

    @Test
    fun `signUp should call signup endpoint and map TokenPair`() {
        mockServer.expect(requestTo("https://demo-project.supabase.co/auth/v1/signup"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("apikey", "demo-publishable-key"))
            .andExpect(content().json("""{"email":"user@example.com","password":"Password123"}"""))
            .andRespond(
                withSuccess(
                    """{"access_token":"jwt-access","refresh_token":"v1.refresh"}""",
                    MediaType.APPLICATION_JSON
                )
            )

        val result = client.signUp("user@example.com", "Password123")

        assertEquals("jwt-access", result.accessToken)
        assertEquals("v1.refresh", result.refreshToken)
        mockServer.verify()
    }

    @Test
    fun `signInWithPassword should call password grant endpoint and map TokenPair`() {
        mockServer.expect(requestTo("https://demo-project.supabase.co/auth/v1/token?grant_type=password"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("apikey", "demo-publishable-key"))
            .andRespond(
                withSuccess(
                    """{"access_token":"login-access","refresh_token":"login-refresh"}""",
                    MediaType.APPLICATION_JSON
                )
            )

        val result = client.signInWithPassword("user@example.com", "Password123")

        assertEquals("login-access", result.accessToken)
        assertEquals("login-refresh", result.refreshToken)
        mockServer.verify()
    }

    @Test
    fun `refreshToken should call refresh_token grant endpoint and map TokenPair`() {
        mockServer.expect(requestTo("https://demo-project.supabase.co/auth/v1/token?grant_type=refresh_token"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().json("""{"refresh_token":"old-refresh"}"""))
            .andRespond(
                withSuccess(
                    """{"access_token":"new-access","refresh_token":"new-refresh"}""",
                    MediaType.APPLICATION_JSON
                )
            )

        val result = client.refreshToken("old-refresh")

        assertEquals("new-access", result.accessToken)
        assertEquals("new-refresh", result.refreshToken)
        mockServer.verify()
    }

    @Test
    fun `logout should forward Authorization header and apikey`() {
        mockServer.expect(requestTo("https://demo-project.supabase.co/auth/v1/logout"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("apikey", "demo-publishable-key"))
            .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer user-jwt"))
            .andRespond(withNoContent())

        client.logout("Bearer user-jwt")

        mockServer.verify()
    }

    @Test
    fun `should map invalid_credentials to InvalidCredentialsException`() {
        mockServer.expect(requestTo("https://demo-project.supabase.co/auth/v1/token?grant_type=password"))
            .andRespond(
                withStatus(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("""{"error_code":"invalid_credentials","msg":"Invalid login credentials"}""")
            )

        assertThrows<InvalidCredentialsException> {
            client.signInWithPassword("user@example.com", "WrongPass1")
        }
    }

    @Test
    fun `should map email_not_confirmed to EmailNotConfirmedException`() {
        mockServer.expect(requestTo("https://demo-project.supabase.co/auth/v1/token?grant_type=password"))
            .andRespond(
                withStatus(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("""{"error_code":"email_not_confirmed","msg":"Email not confirmed"}""")
            )

        assertThrows<EmailNotConfirmedException> {
            client.signInWithPassword("user@example.com", "Password123")
        }
    }

    @Test
    fun `should map user_already_exists to UserAlreadyExistsException`() {
        mockServer.expect(requestTo("https://demo-project.supabase.co/auth/v1/signup"))
            .andRespond(
                withStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("""{"error_code":"user_already_exists","msg":"User already registered"}""")
            )

        assertThrows<UserAlreadyExistsException> {
            client.signUp("user@example.com", "Password123")
        }
    }

    @Test
    fun `should map over_request_rate_limit to AuthRateLimitException`() {
        mockServer.expect(requestTo("https://demo-project.supabase.co/auth/v1/token?grant_type=refresh_token"))
            .andRespond(
                withStatus(HttpStatus.TOO_MANY_REQUESTS)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("""{"error_code":"over_request_rate_limit","msg":"Rate limit exceeded"}""")
            )

        assertThrows<AuthRateLimitException> {
            client.refreshToken("v1.refresh")
        }
    }

    @Test
    fun `should throw AuthProviderException when Supabase returns empty token pair`() {
        mockServer.expect(requestTo("https://demo-project.supabase.co/auth/v1/signup"))
            .andRespond(
                withSuccess("""{"access_token":null,"refresh_token":null}""", MediaType.APPLICATION_JSON)
            )

        assertThrows<AuthProviderException> {
            client.signUp("user@example.com", "Password123")
        }
    }
}
