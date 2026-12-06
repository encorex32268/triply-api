package com.lihan.triply.auth.service

import com.lihan.triply.auth.dto.AuthRequest
import com.lihan.triply.auth.dto.RefreshRequest
import com.lihan.triply.auth.dto.RegisterRequest
import com.lihan.triply.auth.dto.TokenPair
import com.lihan.triply.auth.entity.RefreshTokenEntity
import com.lihan.triply.auth.entity.UserEntity
import com.lihan.triply.auth.exception.InvalidCredentialsException
import com.lihan.triply.auth.exception.UserAlreadyExistsException
import com.lihan.triply.auth.repository.RefreshTokenRepository
import com.lihan.triply.auth.repository.UserRepository
import java.time.Instant
import java.util.UUID
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val refreshTokenRepository: RefreshTokenRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtService: JwtService
) {

    @Transactional
    fun register(request: RegisterRequest): TokenPair {
        val normalizedEmail = request.email.trim().lowercase()
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw UserAlreadyExistsException()
        }

        val encodedPassword = passwordEncoder.encode(request.password)
            ?: error("Password encoding failed.")
        val user = try {
            userRepository.save(
                UserEntity(
                    email = normalizedEmail,
                    passwordHash = encodedPassword
                )
            )
        } catch (ex: DataIntegrityViolationException) {
            throw UserAlreadyExistsException()
        }

        return issueTokenPair(user)
    }

    @Transactional
    fun login(request: AuthRequest): TokenPair {
        val normalizedEmail = request.email.trim().lowercase()
        val user = userRepository.findByEmail(normalizedEmail)
            ?: throw InvalidCredentialsException()

        if (!passwordEncoder.matches(request.password, user.passwordHash)) {
            throw InvalidCredentialsException()
        }

        return issueTokenPair(user)
    }

    @Transactional
    fun refresh(request: RefreshRequest): TokenPair {
        val tokenHash = jwtService.hashRefreshToken(request.refreshToken)
        val existing = refreshTokenRepository.findByTokenHash(tokenHash)
            ?: throw InvalidCredentialsException("Invalid or expired refresh token.")

        if (existing.revoked || existing.expiresAt.isBefore(Instant.now())) {
            throw InvalidCredentialsException("Invalid or expired refresh token.")
        }

        val user = userRepository.findById(existing.userId).orElse(null)
            ?: throw InvalidCredentialsException("Invalid or expired refresh token.")

        existing.revoked = true
        refreshTokenRepository.save(existing)

        return issueTokenPair(user)
    }

    @Transactional
    fun logout(userId: UUID) {
        refreshTokenRepository.revokeAllActiveByUserId(userId)
    }

    private fun issueTokenPair(user: UserEntity): TokenPair {
        val now = Instant.now()
        val accessToken = jwtService.generateAccessToken(user, now)
        val rawRefreshToken = jwtService.generateRefreshToken()
        val refreshTokenHash = jwtService.hashRefreshToken(rawRefreshToken)

        refreshTokenRepository.save(
            RefreshTokenEntity(
                userId = user.id,
                tokenHash = refreshTokenHash,
                expiresAt = jwtService.refreshTokenExpiresAt(now)
            )
        )

        return TokenPair(
            accessToken = accessToken,
            refreshToken = rawRefreshToken
        )
    }
}
