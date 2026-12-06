# 08 — Spring Built-in JWT Migration (HS256)

- **Date**: 2026-12-06
- **Status**: Completed & Archived

## Summary of Changes
Replaced Supabase Auth / ES256 JWKS verification with self-managed authentication powered by Spring Security's built-in JWT support (`spring-boot-starter-security-oauth2-resource-server`):

- **Configuration & Beans**:
  - `JwtProperties` (`app.jwt.*`: `secret`, `issuer`, `accessTokenExpirationSeconds`, `refreshTokenExpirationSeconds`)
  - `JwtConfig` providing `NimbusJwtEncoder` (`ImmutableSecret`, `HS256`), `NimbusJwtDecoder` (with issuer validation), and `BCryptPasswordEncoder`
  - Removed `SupabaseAuthClient`, `SupabaseAuthDtos`, `SupabaseProperties`, `RestClientConfig`, and `spring-boot-starter-restclient`
  - Retained PostgreSQL datasource (`SUPABASE_DB_*`) with `spring.jpa.hibernate.ddl-auto` (`update` in main, `create-drop` in test)
- **Persistence**:
  - `UserEntity` (`users` table) & `UserRepository`
  - `RefreshTokenEntity` (`refresh_tokens` table, SHA-256 token hash, expiration, revocation) & `RefreshTokenRepository`
- **Service & Controller**:
  - `JwtService` for HS256 access token issuance, random refresh token generation, and SHA-256 hashing
  - `AuthService` & `AuthController` keeping all 5 API endpoints (`/auth/register`, `/auth/login`, `/auth/refresh`, `/auth/logout`, `/auth/me`) and response DTOs (`TokenPair`, `UserProfileResponse`, `ErrorResponse`) unchanged
- **Verification**:
  - Updated unit and WebMvc tests (`AppConfigPropertiesTest`, `GlobalValidationHandlerTest`, `AuthServiceTest`, `AuthControllerTest`)
  - Added end-to-end `AuthIntegrationTest`
  - Verified with `./gradlew clean test` (`BUILD SUCCESSFUL`)
