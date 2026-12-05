package com.lihan.triply.auth.validation

import com.lihan.triply.auth.dto.RegisterRequest
import jakarta.validation.Constraint
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import jakarta.validation.Payload
import kotlin.reflect.KClass

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [PasswordMatchesValidator::class])
annotation class PasswordMatches(
    val message: String = "Passwords do not match.",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = []
)

class PasswordMatchesValidator : ConstraintValidator<PasswordMatches, RegisterRequest> {
    override fun isValid(value: RegisterRequest?, context: ConstraintValidatorContext): Boolean {
        if (value == null) return true
        return value.password == value.confirmPassword
    }
}
