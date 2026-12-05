package com.lihan.triply.common.error

import com.lihan.triply.auth.dto.RegisterRequest
import com.lihan.triply.auth.exception.AuthProviderException
import com.lihan.triply.auth.exception.AuthRateLimitException
import com.lihan.triply.auth.exception.EmailNotConfirmedException
import com.lihan.triply.auth.exception.InvalidCredentialsException
import com.lihan.triply.auth.exception.UserAlreadyExistsException
import jakarta.validation.Valid
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

class GlobalValidationHandlerTest {

    private val handler = GlobalValidationHandler()

    @RestController
    class DummyController {
        @PostMapping("/dummy")
        fun submit(@Valid @RequestBody request: RegisterRequest): String = "ok"
    }

    private val mockMvc: MockMvc = MockMvcBuilders
        .standaloneSetup(DummyController())
        .setControllerAdvice(handler)
        .build()

    @Test
    fun `should return 400 with errors array when validation fails`() {
        mockMvc.post("/dummy") {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {
                  "email": "bad-email",
                  "password": "short",
                  "confirmPassword": "other"
                }
            """.trimIndent()
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.errors") { isArray() }
            jsonPath("$.errors.length()") { value(3) }
        }
    }

    @Test
    fun `should map each AuthException to expected status and ErrorResponse`() {
        val cases = listOf(
            InvalidCredentialsException() to HttpStatus.UNAUTHORIZED,
            EmailNotConfirmedException() to HttpStatus.FORBIDDEN,
            UserAlreadyExistsException() to HttpStatus.CONFLICT,
            AuthRateLimitException() to HttpStatus.TOO_MANY_REQUESTS,
            AuthProviderException() to HttpStatus.BAD_GATEWAY
        )

        cases.forEach { (exception, expectedStatus) ->
            val response = handler.handleAuthException(exception)
            assertEquals(expectedStatus, response.statusCode)
            assertTrue(response.body?.errors == listOf(exception.message))
        }
    }
}
