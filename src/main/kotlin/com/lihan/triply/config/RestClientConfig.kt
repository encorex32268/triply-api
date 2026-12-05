package com.lihan.triply.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.web.client.RestClient

@Configuration
class RestClientConfig {

    @Bean
    fun supabaseAuthRestClient(
        builder: RestClient.Builder,
        supabaseProperties: SupabaseProperties
    ): RestClient {
        return builder
            .baseUrl(supabaseProperties.url)
            .defaultHeader("apikey", supabaseProperties.publishableKey)
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .build()
    }
}
