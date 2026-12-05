package com.lihan.triply.common.error

import com.lihan.triply.auth.exception.AuthException
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class GlobalValidationHandler {

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidationErrors(ex: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val fieldMessages = ex.bindingResult.fieldErrors.mapNotNull { it.defaultMessage }
        val globalMessages = ex.bindingResult.globalErrors.mapNotNull { it.defaultMessage }
        val errors = (fieldMessages + globalMessages).distinct()

        return ResponseEntity.badRequest().body(ErrorResponse(errors))
    }

    @ExceptionHandler(AuthException::class)
    fun handleAuthException(ex: AuthException): ResponseEntity<ErrorResponse> {
        return ResponseEntity.status(ex.status).body(ErrorResponse(listOf(ex.message)))
    }
}
