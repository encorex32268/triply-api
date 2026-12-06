package com.lihan.triply.config

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder

@SpringBootTest
class AppConfigPropertiesTest {

    @Autowired
    private lateinit var jwtProperties: JwtProperties

    @Autowired
    private lateinit var corsProperties: CorsProperties

    @Autowired
    private lateinit var jwtEncoder: JwtEncoder

    @Autowired
    private lateinit var jwtDecoder: JwtDecoder

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @Test
    fun `should bind default jwt and cors properties and wire security beans`() {
        assertEquals("triply", jwtProperties.issuer)
        assertEquals(900L, jwtProperties.accessTokenExpirationSeconds)
        assertEquals(2_592_000L, jwtProperties.refreshTokenExpirationSeconds)
        assertTrue(jwtProperties.secret.toByteArray(Charsets.UTF_8).size >= 32)
        assertEquals(listOf("http://localhost:3000"), corsProperties.allowedOrigins)
        assertNotNull(jwtEncoder)
        assertNotNull(jwtDecoder)
        assertNotNull(passwordEncoder)
    }
}
