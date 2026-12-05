package com.lihan.triply.auth.service

import com.lihan.triply.auth.client.SupabaseAuthClient
import com.lihan.triply.auth.dto.AuthRequest
import com.lihan.triply.auth.dto.RefreshRequest
import com.lihan.triply.auth.dto.RegisterRequest
import com.lihan.triply.auth.dto.TokenPair
import org.springframework.stereotype.Service

@Service
class AuthService(
    private val supabaseAuthClient: SupabaseAuthClient
) {

    fun register(request: RegisterRequest): TokenPair {
        val normalizedEmail = request.email.trim().lowercase()
        return supabaseAuthClient.signUp(normalizedEmail, request.password)
    }

    fun login(request: AuthRequest): TokenPair {
        val normalizedEmail = request.email.trim().lowercase()
        return supabaseAuthClient.signInWithPassword(normalizedEmail, request.password)
    }

    fun refresh(request: RefreshRequest): TokenPair {
        return supabaseAuthClient.refreshToken(request.refreshToken)
    }

    fun logout(authorizationHeader: String) {
        supabaseAuthClient.logout(authorizationHeader)
    }
}
