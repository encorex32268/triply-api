package com.lihan.triply.auth.controller

import com.lihan.triply.auth.dto.AuthRequest
import com.lihan.triply.auth.dto.RefreshRequest
import com.lihan.triply.auth.dto.RegisterRequest
import com.lihan.triply.auth.dto.TokenPair
import com.lihan.triply.auth.dto.UserProfileResponse
import com.lihan.triply.auth.service.AuthService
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

@RestController
@RequestMapping("/auth")
class AuthController(
    private val authService: AuthService
) {

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@Valid @RequestBody request: RegisterRequest): TokenPair {
        return authService.register(request)
    }

    @PostMapping("/login")
    fun login(@Valid @RequestBody request: AuthRequest): TokenPair {
        return authService.login(request)
    }

    @PostMapping("/refresh")
    fun refresh(@Valid @RequestBody request: RefreshRequest): TokenPair {
        return authService.refresh(request)
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(@RequestHeader(HttpHeaders.AUTHORIZATION) authorizationHeader: String) {
        authService.logout(authorizationHeader)
    }

    @GetMapping("/me")
    fun me(@AuthenticationPrincipal jwt: Jwt): UserProfileResponse {
        return UserProfileResponse(
            userId = jwt.subject ?: "",
            email = jwt.getClaimAsString("email") ?: ""
        )
    }
}
