package com.lihan.triply.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.jwt")
data class JwtProperties(
    val secret: String,
    val issuer: String = "triply",
    val accessTokenExpirationSeconds: Long = 900,
    val refreshTokenExpirationSeconds: Long = 2_592_000
)
