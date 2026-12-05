package com.lihan.triply.auth.controller

import com.lihan.triply.auth.dto.TokenPair
import com.lihan.triply.auth.exception.AuthRateLimitException
import com.lihan.triply.auth.exception.EmailNotConfirmedException
import com.lihan.triply.auth.exception.InvalidCredentialsException
import com.lihan.triply.auth.exception.UserAlreadyExistsException
import com.lihan.triply.auth.service.AuthService
import com.lihan.triply.common.error.GlobalValidationHandler
import com.lihan.triply.config.CorsProperties
import com.lihan.triply.config.SecurityConfig
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

@WebMvcTest(AuthController::class)
@Import(SecurityConfig::class, GlobalValidationHandler::class)
@EnableConfigurationProperties(CorsProperties::class)
class AuthControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var authService: AuthService

    @MockitoBean
    private lateinit var jwtDecoder: JwtDecoder

    @Test
    fun `POST register should return 201 and TokenPair on valid request`() {
        val request = com.lihan.triply.auth.dto.RegisterRequest(
            email = "user@example.com",
            password = "Password123",
            confirmPassword = "Password123"
        )
        given(authService.register(request)).willReturn(TokenPair("access-123", "refresh-123"))

        mockMvc.post("/auth/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {
                  "email": "user@example.com",
                  "password": "Password123",
                  "confirmPassword": "Password123"
                }
            """.trimIndent()
        }.andExpect {
            status { isCreated() }
            jsonPath("$.accessToken") { value("access-123") }
            jsonPath("$.refreshToken") { value("refresh-123") }
        }
    }

    @Test
    fun `POST register should return 400 with errors array when validation fails`() {
        mockMvc.post("/auth/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {
                  "email": "not-an-email",
                  "password": "weak",
                  "confirmPassword": "mismatch"
                }
            """.trimIndent()
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.errors") { isArray() }
            jsonPath("$.errors.length()") { value(3) }
        }
    }

    @Test
    fun `POST register should return 409 when user already exists`() {
        val request = com.lihan.triply.auth.dto.RegisterRequest(
            email = "user@example.com",
            password = "Password123",
            confirmPassword = "Password123"
        )
        given(authService.register(request)).willThrow(UserAlreadyExistsException())

        mockMvc.post("/auth/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {
                  "email": "user@example.com",
                  "password": "Password123",
                  "confirmPassword": "Password123"
                }
            """.trimIndent()
        }.andExpect {
            status { isConflict() }
            jsonPath("$.errors[0]") { value("A user with that email already exists.") }
        }
    }

    @Test
    fun `POST login should return 200 and TokenPair`() {
        val request = com.lihan.triply.auth.dto.AuthRequest("user@example.com", "Password123")
        given(authService.login(request)).willReturn(TokenPair("access-abc", "refresh-abc"))

        mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"user@example.com","password":"Password123"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.accessToken") { value("access-abc") }
            jsonPath("$.refreshToken") { value("refresh-abc") }
        }
    }

    @Test
    fun `POST login should return 401 on invalid credentials`() {
        val request = com.lihan.triply.auth.dto.AuthRequest("user@example.com", "WrongPass1")
        given(authService.login(request)).willThrow(InvalidCredentialsException())

        mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"user@example.com","password":"WrongPass1"}"""
        }.andExpect {
            status { isUnauthorized() }
            jsonPath("$.errors[0]") { value("Invalid credentials.") }
        }
    }

    @Test
    fun `POST login should return 403 when email is not confirmed`() {
        val request = com.lihan.triply.auth.dto.AuthRequest("user@example.com", "Password123")
        given(authService.login(request)).willThrow(EmailNotConfirmedException())

        mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"user@example.com","password":"Password123"}"""
        }.andExpect {
            status { isForbidden() }
            jsonPath("$.errors[0]") { value("Email is not confirmed.") }
        }
    }

    @Test
    fun `POST refresh should return 200 on valid token and 429 on rate limit`() {
        val validRequest = com.lihan.triply.auth.dto.RefreshRequest("v1.refresh")
        given(authService.refresh(validRequest)).willReturn(TokenPair("new-access", "new-refresh"))

        mockMvc.post("/auth/refresh") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken":"v1.refresh"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.accessToken") { value("new-access") }
            jsonPath("$.refreshToken") { value("new-refresh") }
        }

        val limitedRequest = com.lihan.triply.auth.dto.RefreshRequest("v1.limited")
        given(authService.refresh(limitedRequest)).willThrow(AuthRateLimitException())

        mockMvc.post("/auth/refresh") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken":"v1.limited"}"""
        }.andExpect {
            status { isTooManyRequests() }
            jsonPath("$.errors[0]") { value("Too many requests. Please try again later.") }
        }
    }

    @Test
    fun `POST logout should return 204 when authenticated and 401 when unauthenticated`() {
        mockMvc.post("/auth/logout")
            .andExpect {
                status { isUnauthorized() }
            }

        val mockJwt = Jwt.withTokenValue("test-token")
            .header("alg", "ES256")
            .subject("550e8400-e29b-41d4-a716-446655440000")
            .build()
        given(jwtDecoder.decode("test-token")).willReturn(mockJwt)

        mockMvc.post("/auth/logout") {
            header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
        }.andExpect {
            status { isNoContent() }
        }

        verify(authService).logout("Bearer test-token")
    }

    @Test
    fun `GET me should return userId and email when authenticated and 401 when unauthenticated`() {
        mockMvc.get("/auth/me")
            .andExpect {
                status { isUnauthorized() }
            }

        mockMvc.get("/auth/me") {
            with(
                jwt().jwt { builder ->
                    builder.subject("550e8400-e29b-41d4-a716-446655440000")
                    builder.claim("email", "user@example.com")
                }
            )
        }.andExpect {
            status { isOk() }
            jsonPath("$.userId") { value("550e8400-e29b-41d4-a716-446655440000") }
            jsonPath("$.email") { value("user@example.com") }
        }
    }
}
