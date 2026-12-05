package com.lihan.triply.auth.service

import com.lihan.triply.auth.client.SupabaseAuthClient
import com.lihan.triply.auth.dto.AuthRequest
import com.lihan.triply.auth.dto.RefreshRequest
import com.lihan.triply.auth.dto.RegisterRequest
import com.lihan.triply.auth.dto.TokenPair
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AuthServiceTest {

    private val supabaseAuthClient: SupabaseAuthClient = mockk()
    private val authService = AuthService(supabaseAuthClient)

    @Test
    fun `register should normalize email before calling client`() {
        val expected = TokenPair("access", "refresh")
        every { supabaseAuthClient.signUp("user@example.com", "Password123") } returns expected

        val result = authService.register(
            RegisterRequest(
                email = "  User@Example.COM ",
                password = "Password123",
                confirmPassword = "Password123"
            )
        )

        assertEquals(expected, result)
        verify(exactly = 1) { supabaseAuthClient.signUp("user@example.com", "Password123") }
    }

    @Test
    fun `login should normalize email before calling client`() {
        val expected = TokenPair("access", "refresh")
        every { supabaseAuthClient.signInWithPassword("user@example.com", "Password123") } returns expected

        val result = authService.login(
            AuthRequest(
                email = " USER@Example.com ",
                password = "Password123"
            )
        )

        assertEquals(expected, result)
        verify(exactly = 1) { supabaseAuthClient.signInWithPassword("user@example.com", "Password123") }
    }

    @Test
    fun `refresh should delegate to client`() {
        val expected = TokenPair("new-access", "new-refresh")
        every { supabaseAuthClient.refreshToken("old-refresh") } returns expected

        val result = authService.refresh(RefreshRequest("old-refresh"))

        assertEquals(expected, result)
        verify(exactly = 1) { supabaseAuthClient.refreshToken("old-refresh") }
    }

    @Test
    fun `logout should delegate authorization header to client`() {
        justRun { supabaseAuthClient.logout("Bearer jwt-token") }

        authService.logout("Bearer jwt-token")

        verify(exactly = 1) { supabaseAuthClient.logout("Bearer jwt-token") }
    }
}
