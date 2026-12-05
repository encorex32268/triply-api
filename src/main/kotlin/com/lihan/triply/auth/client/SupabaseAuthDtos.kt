package com.lihan.triply.auth.client

import com.fasterxml.jackson.annotation.JsonProperty

data class SupabaseCredentialsRequest(
    val email: String,
    val password: String
)

data class SupabaseRefreshRequest(
    @JsonProperty("refresh_token")
    val refreshToken: String
)

data class SupabaseTokenResponse(
    @JsonProperty("access_token")
    val accessToken: String? = null,

    @JsonProperty("refresh_token")
    val refreshToken: String? = null
)

data class SupabaseErrorResponse(
    @JsonProperty("error_code")
    val errorCode: String? = null,
    val msg: String? = null,
    @JsonProperty("error_description")
    val errorDescription: String? = null,
    val error: String? = null
)
