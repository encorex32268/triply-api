package com.lihan.triply.auth.exception

import org.springframework.http.HttpStatus

sealed class AuthException(
    val status: HttpStatus,
    override val message: String
) : RuntimeException(message)

class InvalidCredentialsException(
    message: String = "Invalid credentials."
) : AuthException(HttpStatus.UNAUTHORIZED, message)

class UserAlreadyExistsException(
    message: String = "A user with that email already exists."
) : AuthException(HttpStatus.CONFLICT, message)
