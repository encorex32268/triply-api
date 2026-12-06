package com.lihan.triply.auth.service

import com.lihan.triply.auth.dto.AuthRequest
import com.lihan.triply.auth.dto.RefreshRequest
import com.lihan.triply.auth.dto.RegisterRequest
import com.lihan.triply.auth.entity.RefreshTokenEntity
import com.lihan.triply.auth.entity.UserEntity
import com.lihan.triply.auth.exception.InvalidCredentialsException
import com.lihan.triply.auth.exception.UserAlreadyExistsException
import com.lihan.triply.auth.repository.RefreshTokenRepository
import com.lihan.triply.auth.repository.UserRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.time.Instant
import java.util.Optional
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.security.crypto.password.PasswordEncoder

class AuthServiceTest {

    private val userRepository: UserRepository = mockk()
    private val refreshTokenRepository: RefreshTokenRepository = mockk()
    private val passwordEncoder: PasswordEncoder = mockk()
    private val jwtService: JwtService = mockk()
    private val authService = AuthService(userRepository, refreshTokenRepository, passwordEncoder, jwtService)

    @Test
    fun `register should normalize email, hash password, save user and refresh token`() {
        val savedUserSlot = slot<UserEntity>()
        val savedTokenSlot = slot<RefreshTokenEntity>()
        val expiresAt = Instant.now().plusSeconds(3600)

        every { userRepository.existsByEmail("user@example.com") } returns false
        every { passwordEncoder.encode("Password123") } returns "hashed-pw"
        every { userRepository.save(capture(savedUserSlot)) } answers { savedUserSlot.captured }
        every { jwtService.generateAccessToken(any(), any()) } returns "access-jwt"
        every { jwtService.generateRefreshToken() } returns "raw-refresh"
        every { jwtService.hashRefreshToken("raw-refresh") } returns "hashed-refresh"
        every { jwtService.refreshTokenExpiresAt(any()) } returns expiresAt
        every { refreshTokenRepository.save(capture(savedTokenSlot)) } answers { savedTokenSlot.captured }

        val result = authService.register(
            RegisterRequest(
                email = "  User@Example.COM ",
                password = "Password123",
                confirmPassword = "Password123"
            )
        )

        assertEquals("access-jwt", result.accessToken)
        assertEquals("raw-refresh", result.refreshToken)
        assertEquals("user@example.com", savedUserSlot.captured.email)
        assertEquals("hashed-pw", savedUserSlot.captured.passwordHash)
        assertEquals("hashed-refresh", savedTokenSlot.captured.tokenHash)
        assertEquals(savedUserSlot.captured.id, savedTokenSlot.captured.userId)
    }

    @Test
    fun `register should throw UserAlreadyExistsException on duplicate email`() {
        every { userRepository.existsByEmail("user@example.com") } returns true

        assertThrows(UserAlreadyExistsException::class.java) {
            authService.register(RegisterRequest("User@Example.com", "Password123", "Password123"))
        }
    }

    @Test
    fun `login should normalize email and return TokenPair on valid credentials`() {
        val user = UserEntity(email = "user@example.com", passwordHash = "hashed-pw")
        val expiresAt = Instant.now().plusSeconds(3600)

        every { userRepository.findByEmail("user@example.com") } returns user
        every { passwordEncoder.matches("Password123", "hashed-pw") } returns true
        every { jwtService.generateAccessToken(user, any()) } returns "access-jwt"
        every { jwtService.generateRefreshToken() } returns "raw-refresh"
        every { jwtService.hashRefreshToken("raw-refresh") } returns "hashed-refresh"
        every { jwtService.refreshTokenExpiresAt(any()) } returns expiresAt
        every { refreshTokenRepository.save(any()) } answers { firstArg() }

        val result = authService.login(AuthRequest(" USER@Example.com ", "Password123"))

        assertEquals("access-jwt", result.accessToken)
        assertEquals("raw-refresh", result.refreshToken)
    }

    @Test
    fun `login should throw InvalidCredentialsException when user not found or password mismatches`() {
        every { userRepository.findByEmail("missing@example.com") } returns null
        assertThrows(InvalidCredentialsException::class.java) {
            authService.login(AuthRequest("missing@example.com", "Password123"))
        }

        val user = UserEntity(email = "user@example.com", passwordHash = "hashed-pw")
        every { userRepository.findByEmail("user@example.com") } returns user
        every { passwordEncoder.matches("WrongPass1", "hashed-pw") } returns false
        assertThrows(InvalidCredentialsException::class.java) {
            authService.login(AuthRequest("user@example.com", "WrongPass1"))
        }
    }

    @Test
    fun `refresh should revoke existing token and issue new TokenPair`() {
        val user = UserEntity(email = "user@example.com", passwordHash = "hashed-pw")
        val existing = RefreshTokenEntity(
            userId = user.id,
            tokenHash = "old-hash",
            expiresAt = Instant.now().plusSeconds(300)
        )

        every { jwtService.hashRefreshToken("old-refresh") } returns "old-hash"
        every { refreshTokenRepository.findByTokenHash("old-hash") } returns existing
        every { userRepository.findById(user.id) } returns Optional.of(user)
        every { refreshTokenRepository.save(any()) } answers { firstArg() }
        every { jwtService.generateAccessToken(user, any()) } returns "new-access"
        every { jwtService.generateRefreshToken() } returns "new-refresh"
        every { jwtService.hashRefreshToken("new-refresh") } returns "new-hash"
        every { jwtService.refreshTokenExpiresAt(any()) } returns Instant.now().plusSeconds(3600)

        val result = authService.refresh(RefreshRequest("old-refresh"))

        assertEquals("new-access", result.accessToken)
        assertEquals("new-refresh", result.refreshToken)
        assertTrue(existing.revoked)
        verify(exactly = 2) { refreshTokenRepository.save(any()) }
    }

    @Test
    fun `refresh should reject unknown, revoked, or expired tokens`() {
        every { jwtService.hashRefreshToken("unknown") } returns "unknown-hash"
        every { refreshTokenRepository.findByTokenHash("unknown-hash") } returns null
        assertThrows(InvalidCredentialsException::class.java) {
            authService.refresh(RefreshRequest("unknown"))
        }

        val revoked = RefreshTokenEntity(
            userId = UUID.randomUUID(),
            tokenHash = "revoked-hash",
            expiresAt = Instant.now().plusSeconds(300),
            revoked = true
        )
        every { jwtService.hashRefreshToken("revoked") } returns "revoked-hash"
        every { refreshTokenRepository.findByTokenHash("revoked-hash") } returns revoked
        assertThrows(InvalidCredentialsException::class.java) {
            authService.refresh(RefreshRequest("revoked"))
        }

        val expired = RefreshTokenEntity(
            userId = UUID.randomUUID(),
            tokenHash = "expired-hash",
            expiresAt = Instant.now().minusSeconds(10)
        )
        every { jwtService.hashRefreshToken("expired") } returns "expired-hash"
        every { refreshTokenRepository.findByTokenHash("expired-hash") } returns expired
        assertThrows(InvalidCredentialsException::class.java) {
            authService.refresh(RefreshRequest("expired"))
        }
    }

    @Test
    fun `logout should revoke all active refresh tokens for user`() {
        val userId = UUID.randomUUID()
        every { refreshTokenRepository.revokeAllActiveByUserId(userId) } returns 1

        authService.logout(userId)

        verify(exactly = 1) { refreshTokenRepository.revokeAllActiveByUserId(userId) }
    }
}
