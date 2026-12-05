package com.lihan.triply.auth.controller

import com.lihan.triply.auth.dto.AuthRequest
import com.lihan.triply.auth.dto.RefreshRequest
import com.lihan.triply.auth.dto.RegisterRequest
import com.lihan.triply.auth.dto.TokenPair
import com.lihan.triply.auth.dto.UserProfileResponse
import com.lihan.triply.auth.service.AuthService
import com.lihan.triply.common.error.ErrorResponse
import com.lihan.triply.config.OpenApiConfig
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@Tag(name = "Auth", description = "Authentication and session endpoints")
@RestController
@RequestMapping("/auth")
class AuthController(
    private val authService: AuthService
) {

    @Operation(summary = "Register a new user")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "201", description = "User registered successfully"),
            ApiResponse(
                responseCode = "400",
                description = "Validation failed",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]
            ),
            ApiResponse(
                responseCode = "409",
                description = "User already exists",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]
            ),
            ApiResponse(
                responseCode = "429",
                description = "Rate limit exceeded",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]
            )
        ]
    )
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@Valid @RequestBody request: RegisterRequest): TokenPair {
        return authService.register(request)
    }

    @Operation(summary = "Login with email and password")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Login successful"),
            ApiResponse(
                responseCode = "400",
                description = "Validation failed",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]
            ),
            ApiResponse(
                responseCode = "401",
                description = "Invalid credentials",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]
            ),
            ApiResponse(
                responseCode = "403",
                description = "Email not confirmed",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]
            ),
            ApiResponse(
                responseCode = "429",
                description = "Rate limit exceeded",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]
            )
        ]
    )
    @PostMapping("/login")
    fun login(@Valid @RequestBody request: AuthRequest): TokenPair {
        return authService.login(request)
    }

    @Operation(summary = "Refresh access and refresh tokens")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Tokens refreshed successfully"),
            ApiResponse(
                responseCode = "400",
                description = "Validation failed",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]
            ),
            ApiResponse(
                responseCode = "401",
                description = "Invalid or expired refresh token",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]
            ),
            ApiResponse(
                responseCode = "429",
                description = "Rate limit exceeded",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]
            )
        ]
    )
    @PostMapping("/refresh")
    fun refresh(@Valid @RequestBody request: RefreshRequest): TokenPair {
        return authService.refresh(request)
    }

    @Operation(
        summary = "Logout current user session",
        security = [SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)]
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "204", description = "Logged out successfully"),
            ApiResponse(
                responseCode = "401",
                description = "Unauthorized",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]
            )
        ]
    )
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(
        @Parameter(hidden = true)
        @RequestHeader(HttpHeaders.AUTHORIZATION) authorizationHeader: String
    ) {
        authService.logout(authorizationHeader)
    }

    @Operation(
        summary = "Get current authenticated user profile",
        security = [SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)]
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "User profile retrieved"),
            ApiResponse(
                responseCode = "401",
                description = "Unauthorized",
                content = [Content(mediaType = "application/json", schema = Schema(implementation = ErrorResponse::class))]
            )
        ]
    )
    @GetMapping("/me")
    fun me(@AuthenticationPrincipal jwt: Jwt): UserProfileResponse {
        return UserProfileResponse(
            userId = jwt.subject ?: "",
            email = jwt.getClaimAsString("email") ?: ""
        )
    }
}
