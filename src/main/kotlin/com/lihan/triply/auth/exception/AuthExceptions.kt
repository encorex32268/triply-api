package com.lihan.triply.auth.exception

import org.springframework.http.HttpStatus

sealed class AuthException(
    val status: HttpStatus,
    override val message: String
) : RuntimeException(message)

class InvalidCredentialsException(
    message: String = "Invalid credentials."
) : AuthException(HttpStatus.UNAUTHORIZED, message)

class EmailNotConfirmedException(
    message: String = "Email is not confirmed."
) : AuthException(HttpStatus.FORBIDDEN, message)

class UserAlreadyExistsException(
    message: String = "A user with that email already exists."
) : AuthException(HttpStatus.CONFLICT, message)

class AuthRateLimitException(
    message: String = "Too many requests. Please try again later."
) : AuthException(HttpStatus.TOO_MANY_REQUESTS, message)

class AuthProviderException(
    message: String = "Authentication provider error."
) : AuthException(HttpStatus.BAD_GATEWAY, message)
