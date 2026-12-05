package com.lihan.triply.config

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.web.client.RestClient

@SpringBootTest
class AppConfigPropertiesTest {

    @Autowired
    private lateinit var supabaseProperties: SupabaseProperties

    @Autowired
    private lateinit var corsProperties: CorsProperties

    @Autowired
    private lateinit var supabaseAuthRestClient: RestClient

    @Test
    fun `should bind default offline supabase and cors properties`() {
        assertEquals("https://demo-project.supabase.co", supabaseProperties.url)
        assertEquals("demo-publishable-key", supabaseProperties.publishableKey)
        assertEquals(listOf("http://localhost:3000"), corsProperties.allowedOrigins)
        assertNotNull(supabaseAuthRestClient)
    }
}
