package com.lihan.triply.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "supabase")
data class SupabaseProperties(
    val url: String,
    val publishableKey: String
)
