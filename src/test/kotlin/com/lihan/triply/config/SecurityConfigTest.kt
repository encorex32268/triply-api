package com.lihan.triply.config

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletRequest

class SecurityConfigTest {

    @Test
    fun `corsConfigurationSource should allow configured origins and standard methods`() {
        val corsProperties = CorsProperties(allowedOrigins = listOf("http://localhost:3000", "https://triply.app"))
        val securityConfig = SecurityConfig(corsProperties)

        val source = securityConfig.corsConfigurationSource()
        val config = source.getCorsConfiguration(MockHttpServletRequest("GET", "/auth/me"))

        assertNotNull(config)
        assertEquals(listOf("http://localhost:3000", "https://triply.app"), config?.allowedOrigins)
        assertEquals(listOf("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"), config?.allowedMethods)
        assertEquals(listOf("*"), config?.allowedHeaders)
        assertTrue(config?.allowCredentials == true)
    }
}
