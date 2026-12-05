# 06 - Spring Security 7 Filter Chain & CORS

## 目標
設定無狀態（Stateless）Spring Security 7 過濾鏈、公開端點與受保護端點權限、CORS 白名單與 OAuth2 Resource Server（Supabase JWT 本地驗證）。

## 變更內容
1. **Security 設定（`config/SecurityConfig.kt`）**：
   - `SessionCreationPolicy.STATELESS`：關閉 HTTP Session。
   - 關閉 CSRF（純 Bearer Token API）。
   - 套用 `CorsProperties.allowedOrigins` 的 `CorsConfigurationSource`。
   - 授權規則：
     - `permitAll()`：`/auth/register`、`/auth/login`、`/auth/refresh`、`/actuator/health`、`/v3/api-docs/**`、`/swagger-ui/**`、`/swagger-ui.html`。
     - `anyRequest().authenticated()`：包含 `/auth/logout`、`/auth/me` 及未來所有業務 API。
   - 啟用 `.oauth2ResourceServer { it.jwt {} }`。
2. **單元測試（`SecurityConfigTest.kt`）**：
   - 驗證 `corsConfigurationSource` 正確反映允許的 Origins、Methods、Headers 與 Credentials 設定。

## 驗證結果
- 執行 `./gradlew test`：`BUILD SUCCESSFUL`，`SecurityConfig` 在離線狀態下與完整 Spring Context 一併通過測試。
