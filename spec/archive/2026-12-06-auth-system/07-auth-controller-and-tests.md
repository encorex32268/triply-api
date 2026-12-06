# 07 - AuthController & Endpoint Tests

## 目標
實作 `/auth` 對外 API 端點（Presentation / Controller 層），並透過 `@WebMvcTest` 整合 `SecurityConfig` 與 `GlobalValidationHandler` 完成完整的端點與安全權限單元測試。

## 變更內容
1. **Controller（`auth/controller/AuthController.kt`）**：
   - `POST /auth/register` -> 回傳 `201 Created` 與 `TokenPair`。
   - `POST /auth/login` -> 回傳 `200 OK` 與 `TokenPair`。
   - `POST /auth/refresh` -> 回傳 `200 OK` 與 `TokenPair`。
   - `POST /auth/logout` -> 接收 `Authorization` Header 並委派登出，回傳 `204 No Content`。
   - `GET /auth/me` -> 由 `@AuthenticationPrincipal jwt: Jwt` 讀取 `subject` 與 `email`，回傳 `200 OK` 與 `UserProfileResponse`。
2. **端點測試（`auth/controller/AuthControllerTest.kt`）**：
   - 使用 `@WebMvcTest(AuthController::class)` 載入 `SecurityConfig`、`GlobalValidationHandler` 與 `CorsProperties`，並以 `@MockitoBean` 模擬 `AuthService` 與 `JwtDecoder`。
   - 覆蓋案例：
     - `/auth/register`：`201` 成功、`400` 驗證錯誤（`errors` 陣列）、`409` 信箱已存在。
     - `/auth/login`：`200` 成功、`401` 帳密錯誤、`403` 信箱未驗證。
     - `/auth/refresh`：`200` 成功、`429` 速率限制。
     - `/auth/logout`：未認證 `401`、帶有效 Bearer Token `204` 並轉送 Header。
     - `/auth/me`：未認證 `401`、使用 `SecurityMockMvcRequestPostProcessors.jwt()` 驗證回傳 `userId` 與 `email`。

## 驗證結果
- 執行 `./gradlew clean test`：`BUILD SUCCESSFUL`，所有單元測試與端點安全測試全數通過。
