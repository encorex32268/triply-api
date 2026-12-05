package com.lihan.triply.auth.dto

import com.lihan.triply.auth.validation.PasswordMatches
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

@PasswordMatches
data class RegisterRequest(
    @field:NotBlank(message = "Invalid email format.")
    @field:Email(message = "Invalid email format.")
    val email: String,

    @field:Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{9,}$",
        message = "Password must be at least 9 characters long and contain at least one digit, uppercase and lowercase character."
    )
    val password: String,

    @field:NotBlank(message = "Confirm password is required.")
    val confirmPassword: String
)

data class AuthRequest(
    @field:NotBlank(message = "Invalid email format.")
    @field:Email(message = "Invalid email format.")
    val email: String,

    @field:NotBlank(message = "Password is required.")
    val password: String
)

data class RefreshRequest(
    @field:NotBlank(message = "Refresh token is required.")
    val refreshToken: String
)

data class TokenPair(
    val accessToken: String,
    val refreshToken: String
)

data class UserProfileResponse(
    val userId: String,
    val email: String
)
