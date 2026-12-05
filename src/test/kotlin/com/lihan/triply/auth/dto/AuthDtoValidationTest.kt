package com.lihan.triply.auth.dto

import jakarta.validation.Validation
import jakarta.validation.Validator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AuthDtoValidationTest {

    private val validator: Validator = Validation.buildDefaultValidatorFactory().validator

    @Test
    fun `RegisterRequest should pass when all fields are valid`() {
        val request = RegisterRequest(
            email = "user@example.com",
            password = "Password123",
            confirmPassword = "Password123"
        )

        val violations = validator.validate(request)
        assertTrue(violations.isEmpty())
    }

    @Test
    fun `RegisterRequest should fail on invalid email`() {
        val request = RegisterRequest(
            email = "invalid-email",
            password = "Password123",
            confirmPassword = "Password123"
        )

        val messages = validator.validate(request).map { it.message }
        assertEquals(listOf("Invalid email format."), messages)
    }

    @Test
    fun `RegisterRequest should fail when password violates policy`() {
        val shortPassword = RegisterRequest("user@example.com", "Pass1", "Pass1")
        val noUppercase = RegisterRequest("user@example.com", "password123", "password123")
        val noLowercase = RegisterRequest("user@example.com", "PASSWORD123", "PASSWORD123")
        val noDigit = RegisterRequest("user@example.com", "PasswordOnly", "PasswordOnly")

        val expected = "Password must be at least 9 characters long and contain at least one digit, uppercase and lowercase character."
        listOf(shortPassword, noUppercase, noLowercase, noDigit).forEach { req ->
            val messages = validator.validate(req).map { it.message }
            assertTrue(messages.contains(expected))
        }
    }

    @Test
    fun `RegisterRequest should fail when passwords do not match`() {
        val request = RegisterRequest(
            email = "user@example.com",
            password = "Password123",
            confirmPassword = "DifferentPassword123"
        )

        val messages = validator.validate(request).map { it.message }
        assertEquals(listOf("Passwords do not match."), messages)
    }

    @Test
    fun `RegisterRequest should fail when confirmPassword is blank`() {
        val request = RegisterRequest(
            email = "user@example.com",
            password = "Password123",
            confirmPassword = ""
        )

        val messages = validator.validate(request).map { it.message }.toSet()
        assertTrue(messages.contains("Confirm password is required."))
        assertTrue(messages.contains("Passwords do not match."))
    }

    @Test
    fun `AuthRequest should validate email and password`() {
        val valid = AuthRequest(email = "user@example.com", password = "Password123")
        assertTrue(validator.validate(valid).isEmpty())

        val invalid = AuthRequest(email = "not-an-email", password = "")
        val messages = validator.validate(invalid).map { it.message }.toSet()
        assertTrue(messages.contains("Invalid email format."))
        assertTrue(messages.contains("Password is required."))
    }

    @Test
    fun `RefreshRequest should fail when refreshToken is blank`() {
        val valid = RefreshRequest(refreshToken = "v1.refresh-token")
        assertTrue(validator.validate(valid).isEmpty())

        val invalid = RefreshRequest(refreshToken = "   ")
        val messages = validator.validate(invalid).map { it.message }
        assertEquals(listOf("Refresh token is required."), messages)
    }
}
