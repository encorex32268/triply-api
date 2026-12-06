package com.lihan.triply.auth

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import tools.jackson.databind.ObjectMapper

@SpringBootTest
@AutoConfigureMockMvc
class AuthIntegrationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Test
    fun `full auth lifecycle with spring built-in HS256 JWT`() {
        val email = "integration@example.com"
        val password = "Password123"

        // 1. Register
        val registerResult = mockMvc.post("/auth/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {
                  "email": "$email",
                  "password": "$password",
                  "confirmPassword": "$password"
                }
            """.trimIndent()
        }.andExpect {
            status { isCreated() }
            jsonPath("$.accessToken") { exists() }
            jsonPath("$.refreshToken") { exists() }
        }.andReturn()

        val registerJson = objectMapper.readTree(registerResult.response.contentAsString)
        val accessToken = registerJson.get("accessToken").asText()
        val refreshToken = registerJson.get("refreshToken").asText()
        assertFalse(accessToken.isBlank())
        assertFalse(refreshToken.isBlank())

        // 2. Access /auth/me with issued JWT
        mockMvc.get("/auth/me") {
            header(HttpHeaders.AUTHORIZATION, "Bearer $accessToken")
        }.andExpect {
            status { isOk() }
            jsonPath("$.userId") { exists() }
            jsonPath("$.email") { value(email) }
        }

        // 3. Duplicate register returns 409
        mockMvc.post("/auth/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {
                  "email": "$email",
                  "password": "$password",
                  "confirmPassword": "$password"
                }
            """.trimIndent()
        }.andExpect {
            status { isConflict() }
        }

        // 4. Login with wrong password returns 401
        mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"WrongPassword1"}"""
        }.andExpect {
            status { isUnauthorized() }
        }

        // 5. Login with valid password returns 200
        val loginResult = mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"$password"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.accessToken") { exists() }
            jsonPath("$.refreshToken") { exists() }
        }.andReturn()

        val loginJson = objectMapper.readTree(loginResult.response.contentAsString)
        val loginRefreshToken = loginJson.get("refreshToken").asText()

        // 6. Refresh rotates token and invalidates old refresh token
        val refreshResult = mockMvc.post("/auth/refresh") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken":"$loginRefreshToken"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.accessToken") { exists() }
            jsonPath("$.refreshToken") { exists() }
        }.andReturn()

        val rotatedRefreshToken = objectMapper.readTree(refreshResult.response.contentAsString)
            .get("refreshToken").asText()
        assertTrue(rotatedRefreshToken != loginRefreshToken)

        mockMvc.post("/auth/refresh") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken":"$loginRefreshToken"}"""
        }.andExpect {
            status { isUnauthorized() }
        }

        // 7. Logout revokes all active refresh tokens for user
        mockMvc.post("/auth/logout") {
            header(HttpHeaders.AUTHORIZATION, "Bearer $accessToken")
        }.andExpect {
            status { isNoContent() }
        }

        mockMvc.post("/auth/refresh") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken":"$rotatedRefreshToken"}"""
        }.andExpect {
            status { isUnauthorized() }
        }
    }
}
