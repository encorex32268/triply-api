# 04 - Error Handling & Auth Exceptions

## 目標
建立統一的錯誤回應格式 `{"errors": [...]}`，並實作 `GlobalValidationHandler` 與對應技術規格書第 6 節的語意化認證例外類別。

## 變更內容
1. **統一錯誤回應模型（`common/error/ErrorResponse.kt`）**：
   - 定義 `ErrorResponse(val errors: List<String>)`。
2. **語意化認證例外（`auth/exception/AuthExceptions.kt`）**：
   - `InvalidCredentialsException` (`401 Unauthorized`)
   - `EmailNotConfirmedException` (`403 Forbidden`)
   - `UserAlreadyExistsException` (`409 Conflict`)
   - `AuthRateLimitException` (`429 Too Many Requests`)
   - `AuthProviderException` (`502 Bad Gateway`)
3. **全域例外攔截（`common/error/GlobalValidationHandler.kt`）**：
   - `@RestControllerAdvice` 處理 `MethodArgumentNotValidException`，收集所有 `fieldErrors` 與 `globalErrors`（包含 `@PasswordMatches`），去重後回傳 `400 Bad Request` 與 `ErrorResponse`。
   - 攔截 `AuthException` 並回傳對應 HTTP Status 與 `ErrorResponse`。
4. **單元測試（`GlobalValidationHandlerTest.kt`）**：
   - 使用獨立 `MockMvcBuilders.standaloneSetup` 驗證 `400` 驗證錯誤格式，以及各 `AuthException` 映射結果。

## 驗證結果
- 執行 `./gradlew test`：`BUILD SUCCESSFUL`，全數測試通過。
