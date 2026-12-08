[English](./README.md) | **繁體中文** | [日本語](./README.ja.md)

# Triply Backend

[![CI](https://github.com/encorex32268/triply-api/actions/workflows/ci.yml/badge.svg)](https://github.com/encorex32268/triply-api/actions/workflows/ci.yml)

Triply 後端服務，使用 Kotlin 與 Spring Boot 4 建構，採用 Spring Security 內建 JWT（`HS256`）認證機制與 PostgreSQL（Supabase）。

Mobile Client (KMP)：[Triply](https://github.com/encorex32268/Triply)

## 技術棧

- **語言與執行環境**：Kotlin 2.4.21、Java 21
- **框架**：Spring Boot 4.2.0（WebMVC、Validation、Actuator）
- **安全與驗證**：Spring Security OAuth2 Resource Server（內建 `NimbusJwtEncoder` / `NimbusJwtDecoder` `HS256` 簽發與驗簽 + `BCryptPasswordEncoder`）
- **資料庫**：Spring Data JPA + PostgreSQL（Supabase）
- **API 文件**：Springdoc OpenAPI 3（Swagger UI）
- **測試**：JUnit 5、Spring Boot Test、MockK、H2（PostgreSQL 相容模式）

---

## Roadmap / 功能範圍

- ✅ **Phase 1**：Auth 與 JWT Token 生命週期（Register / Login / Refresh / Logout / Me）
- 🚧 **Phase 2**：Trips CRUD 與 AI 行程規劃產生（AI Itinerary Generation）

---

## 架構與 Auth 流程

### 請求架構

```mermaid
flowchart LR
    Client["Triply Client (KMP)"] --> Filter["Spring Security\nOAuth2 Resource Server\n(HS256 NimbusJwtDecoder)"]
    Filter --> Controller["AuthController"]
    Controller --> Service["AuthService / JwtService"]
    Service --> JPA["Spring Data JPA\n(User & RefreshToken Repos)"]
    JPA --> DB[("PostgreSQL\n(Supabase)")]
```

### JWT Access / Refresh Token 換發流程

```mermaid
sequenceDiagram
    participant Client as Triply Client (KMP)
    participant Filter as Spring Security JWT Filter
    participant Controller as AuthController
    participant Service as AuthService / JwtService
    participant DB as PostgreSQL (Supabase)

    Client->>Controller: POST /auth/login (或 /auth/register)
    Controller->>Service: 驗證帳號密碼 (BCrypt)
    Service->>DB: 儲存雜湊後的 refreshToken
    Service-->>Client: 200 OK (accessToken + refreshToken)

    Client->>Filter: GET /auth/me (Authorization: Bearer accessToken)
    Filter->>Filter: 驗證 HS256 JWT 簽章與過期時間
    Filter->>Controller: 已驗證的使用者身分
    Controller-->>Client: 200 OK (userId + email)

    Note over Client,DB: 當 accessToken 過期時 (401 Unauthorized)
    Client->>Controller: POST /auth/refresh (refreshToken)
    Controller->>Service: 驗證 token hash 與過期時間
    Service->>DB: 撤銷舊 refreshToken 並儲存新 hash
    Service-->>Client: 200 OK (輪換後的 TokenPair)

    Client->>Filter: POST /auth/logout (Authorization: Bearer accessToken)
    Filter->>Controller: 已驗證的使用者身分
    Controller->>Service: 撤銷所有有效的 refresh tokens
    Service->>DB: 將該使用者的 refresh tokens 標記為 revoked
    Controller-->>Client: 204 No Content
```

---

## 本機環境設定

1. 複製 `.env.example` 為 `.env`（`.env` 已被 `.gitignore` 忽略，請勿提交到 Git）：

```bash
cp .env.example .env
```

2. 編輯 `.env` 填入 JWT 密鑰與資料庫連線設定：

```properties
JWT_SECRET=replace-with-a-random-secret-key-at-least-32-bytes-long
JWT_ISSUER=triply
JWT_ACCESS_TOKEN_EXPIRATION_SECONDS=900
JWT_REFRESH_TOKEN_EXPIRATION_SECONDS=2592000

SUPABASE_DB_HOST=aws-0-<region>.pooler.supabase.com
SUPABASE_DB_PORT=5432
SUPABASE_DB_NAME=postgres
SUPABASE_DB_USER=postgres.your-supabase-project-ref
SUPABASE_DB_PASSWORD=your-database-password
SUPABASE_DB_SSLMODE=require

FRONTEND_ORIGIN=http://localhost:3000
```

> **連線注意事項**
> - **IPv4 / IPv6 網路**：Supabase Direct Connection（`db.<ref>.supabase.co`）僅提供 IPv6。若開發環境僅有 IPv4 路由，請至 Supabase Dashboard → **Connect** → 選擇 **Session pooler**（如 `aws-1-ap-southeast-2.pooler.supabase.com:5432`，User 為 `postgres.<project_ref>`）。
> - **JWT 密鑰**：`JWT_SECRET` 長度至少需 32 bytes（用於 `HS256` 簽章）。

---

## 啟動與測試

```bash
# 啟動本地開發伺服器（預設 http://localhost:8080）
./gradlew bootRun

# 執行全部測試（使用 H2 PostgreSQL 相容模式，可離線執行）
./gradlew test
```

### Docker

```bash
docker build -t triply-api .
docker run --rm -p 8080:8080 --env-file .env triply-api
```

---

## Swagger / OpenAPI 文件

啟動伺服器後可存取以下端點（注意 **Spring Boot 4 預設不匹配尾端斜線 `/`**）：

- **Swagger UI**：`http://localhost:8080/swagger-ui/index.html`（或 `http://localhost:8080/swagger-ui.html`）
- **OpenAPI JSON**：`http://localhost:8080/v3/api-docs`（**請勿加上尾端斜線 `/`**）

![Swagger UI](./docs/images/swagger-ui.png)

### 在 Swagger UI 測試受保護的 API
1. 先呼叫 `POST /auth/login` 或 `POST /auth/register` 取得 `accessToken`。
2. 點擊 Swagger UI 右上角的 **Authorize** 按鈕。
3. 貼上 `accessToken`（不需要手動加 `Bearer ` 前綴）並確認。
4. 即可直接測試 `GET /auth/me` 與 `POST /auth/logout`。

---

## API 端點一覽

| Method | Path | 需帶 Bearer Token | 說明 |
| --- | --- | --- | --- |
| `POST` | `/auth/register` | 否 | 註冊新使用者，回傳 `TokenPair` |
| `POST` | `/auth/login` | 否 | Email / 密碼登入，回傳 `TokenPair` |
| `POST` | `/auth/refresh` | 否 | 使用 `refreshToken` 換發新 `TokenPair` |
| `POST` | `/auth/logout` | 是 | 登出目前 Session（`204 No Content`） |
| `GET` | `/auth/me` | 是 | 取得目前登入使用者的 `userId` 與 `email` |
| `GET` | `/actuator/health` | 否 | 服務健康檢查 |

---

## App 端串接指南

App 端只需對接本後端 API，**不需要**在 App 端存放 JWT 密鑰或資料庫密碼。

1. **本機測試 Base URL**：
   - **iOS 模擬器**：`http://localhost:8080`
   - **Android 模擬器**：`http://10.0.2.2:8080`
   - **實體手機**：使用電腦於同一區網的 IP（例如 `http://192.168.x.x:8080`）
2. **Token 攜帶與刷新**：
   - 登入/註冊成功後保存 `accessToken` 與 `refreshToken`。
   - 呼叫需驗證的端點時，於 Header 帶入 `Authorization: Bearer <accessToken>`。
   - 若收到 `401 Unauthorized`，呼叫 `POST /auth/refresh` 換發新的 `TokenPair`；若刷新也失敗，導回登入畫面。
3. **統一錯誤格式**：
   - 所有 `4xx` 錯誤皆回傳統一格式，可直接顯示於前端提示：
   ```json
   {
     "errors": [
       "Invalid credentials."
     ]
   }
   ```
