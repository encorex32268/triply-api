# 05 - SupabaseAuthClient & AuthService

## 目標
實作負責與 Supabase Auth（GoTrue）REST API 溝通的 `SupabaseAuthClient`（Data / Integration 層）與負責商業邏輯正規化及流程協調的 `AuthService`（Domain / Service 層）。

## 變更內容
1. **Supabase Auth DTO（`auth/client/SupabaseAuthDtos.kt`）**：
   - `SupabaseCredentialsRequest`、`SupabaseRefreshRequest`、`SupabaseTokenResponse`、`SupabaseErrorResponse`（使用 `@JsonProperty` 對接 GoTrue snake_case 欄位 `access_token`、`refresh_token`、`error_code`）。
2. **Supabase Auth Client（`auth/client/SupabaseAuthClient.kt`）**：
   - `signUp` -> `POST /auth/v1/signup`
   - `signInWithPassword` -> `POST /auth/v1/token?grant_type=password`
   - `refreshToken` -> `POST /auth/v1/token?grant_type=refresh_token`
   - `logout` -> `POST /auth/v1/logout`（轉送使用者 `Authorization` Header）
   - 攔截 `RestClientResponseException` 並將 `invalid_credentials`、`email_not_confirmed`、`user_already_exists`、`over_request_rate_limit` 等錯誤碼映射為對應的 `AuthException`。
3. **AuthService（`auth/service/AuthService.kt`）**：
   - 註冊與登入前統一將 `email` 執行 `.trim().lowercase()` 正規化後再委派 `SupabaseAuthClient`。
4. **單元測試**：
   - `SupabaseAuthClientTest.kt`：使用 `MockRestServiceServer` 離線模擬 GoTrue 成功與錯誤回應，驗證 URI、Header、Body 與例外映射。
   - `AuthServiceTest.kt`：使用 JUnit 5 + MockK 驗證 Email 正規化與委派邏輯。

## 驗證結果
- 執行 `./gradlew test`：`BUILD SUCCESSFUL`，所有單元測試全數通過。
