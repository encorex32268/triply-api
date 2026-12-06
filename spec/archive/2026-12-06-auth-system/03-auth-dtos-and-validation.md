# 03 - Auth DTOs & Custom Validation

## 目標
實作認證系統所需的請求／回應 DTO（Kotlin Data Classes）與類別層級自訂驗證 `@PasswordMatches`。

## 變更內容
1. **自訂驗證（`auth/validation/PasswordMatches.kt`）**：
   - 定義類別層級 Annotation `@PasswordMatches` 與 `PasswordMatchesValidator`，驗證 `RegisterRequest.password == RegisterRequest.confirmPassword`。
2. **DTO 定義（`auth/dto/AuthDtos.kt`）**：
   - `RegisterRequest`：驗證 Email 格式（含 `@NotBlank` 防空字串）、密碼強度（至少 9 碼且含大小寫與數字）、`confirmPassword` 必填及 `@PasswordMatches`。
   - `AuthRequest`：登入請求（`email`、`password`）。
   - `RefreshRequest`：換發 Token 請求（`refreshToken`）。
   - `TokenPair`：統一的存取／刷新 Token 回應格式（`accessToken`、`refreshToken`）。
   - `UserProfileResponse`：`/auth/me` 回應格式（`userId`、`email`）。
3. **單元測試（`AuthDtoValidationTest.kt`）**：
   - 驗證合法與各種無效輸入（錯誤 Email、密碼長度不足／缺大寫／缺小寫／缺數字、確認密碼不一致／空白等）。

## 驗證結果
- 執行 `./gradlew test`：`BUILD SUCCESSFUL`，所有 DTO 驗證單元測試全數通過。
