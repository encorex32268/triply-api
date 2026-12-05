# 02 - Supabase & Application Configuration

## 目標
完成 Supabase Auth、OAuth2 Resource Server、CORS 與 `RestClient` 的組態設定，並確保在未連接真實 Supabase 的離線環境下也能正常啟動與通過測試。

## 變更內容
1. **設定檔改用 `application.yml`**（移除 `application.properties`）：
   - 設定 `spring.security.oauth2.resourceserver.jwt.issuer-uri` 與 `jwk-set-uri`（提供 `demo-project` 預設值，同時設定 `jwk-set-uri` 以避免啟動時發起外部 OIDC Discovery 請求）。
   - 設定 `supabase.url` 與 `supabase.publishable-key`（提供離線預設值）。
   - 設定 `app.cors.allowed-origins`（預設 `http://localhost:3000`）與 Actuator `health,info`。
2. **強型別設定類別（`config/`）**：
   - `SupabaseProperties.kt`：`@ConfigurationProperties(prefix = "supabase")`。
   - `CorsProperties.kt`：`@ConfigurationProperties(prefix = "app.cors")`。
   - `TriplyApplication.kt`：加入 `@ConfigurationPropertiesScan`。
3. **HTTP Client（`config/RestClientConfig.kt`）**：
   - 建立 `supabaseAuthRestClient` Bean，預先注入 `baseUrl`、`apikey`（使用 `publishable-key`，不使用 `service_role`）與 `Content-Type: application/json`。
4. **測試**：
   - 新增 `AppConfigPropertiesTest.kt`，驗證離線狀態下屬性綁定與 `supabaseAuthRestClient` Bean 建立成功。

## 驗證結果
- 執行 `./gradlew test`：`BUILD SUCCESSFUL`（包含 `TriplyApplicationTests` 與 `AppConfigPropertiesTest` 全數通過）。
