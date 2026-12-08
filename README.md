**English** | [繁體中文](./README.zh-TW.md) | [日本語](./README.ja.md)

# Triply Backend

[![CI](https://github.com/encorex32268/triply-api/actions/workflows/ci.yml/badge.svg)](https://github.com/encorex32268/triply-api/actions/workflows/ci.yml)

Backend service for Triply built with Kotlin and Spring Boot 4, using Spring Security's built-in JWT (`HS256`) authentication and PostgreSQL (Supabase).

Mobile Client (KMP): [Triply](https://github.com/encorex32268/Triply)

## Tech Stack

- **Language & Runtime**: Kotlin 2.4.21, Java 21
- **Framework**: Spring Boot 4.2.0 (WebMVC, Validation, Actuator)
- **Security & Auth**: Spring Security OAuth2 Resource Server (built-in `NimbusJwtEncoder` / `NimbusJwtDecoder` `HS256` + `BCryptPasswordEncoder`)
- **Database**: Spring Data JPA + PostgreSQL (Supabase)
- **API Docs**: Springdoc OpenAPI 3 (Swagger UI)
- **Testing**: JUnit 5, Spring Boot Test, MockK, H2 (PostgreSQL compatibility mode)

---

## Roadmap / Feature Scope

- ✅ **Phase 1**: Auth & JWT Token Lifecycle (Register / Login / Refresh / Logout / Me)
- 🚧 **Phase 2**: Trips CRUD & AI Itinerary Generation

---

## Architecture & Auth Flow

### Request Architecture

```mermaid
flowchart LR
    Client["Triply Client (KMP)"] --> Filter["Spring Security\nOAuth2 Resource Server\n(HS256 NimbusJwtDecoder)"]
    Filter --> Controller["AuthController"]
    Controller --> Service["AuthService / JwtService"]
    Service --> JPA["Spring Data JPA\n(User & RefreshToken Repos)"]
    JPA --> DB[("PostgreSQL\n(Supabase)")]
```

### JWT Access / Refresh Token Flow

```mermaid
sequenceDiagram
    participant Client as Triply Client (KMP)
    participant Filter as Spring Security JWT Filter
    participant Controller as AuthController
    participant Service as AuthService / JwtService
    participant DB as PostgreSQL (Supabase)

    Client->>Controller: POST /auth/login (or /auth/register)
    Controller->>Service: Validate credentials (BCrypt)
    Service->>DB: Save hashed refreshToken
    Service-->>Client: 200 OK (accessToken + refreshToken)

    Client->>Filter: GET /auth/me (Authorization: Bearer accessToken)
    Filter->>Filter: Verify HS256 JWT signature & expiry
    Filter->>Controller: Authenticated principal
    Controller-->>Client: 200 OK (userId + email)

    Note over Client,DB: When accessToken expires (401 Unauthorized)
    Client->>Controller: POST /auth/refresh (refreshToken)
    Controller->>Service: Verify token hash & expiry
    Service->>DB: Revoke old refreshToken & save new hash
    Service-->>Client: 200 OK (rotated TokenPair)

    Client->>Filter: POST /auth/logout (Authorization: Bearer accessToken)
    Filter->>Controller: Authenticated principal
    Controller->>Service: Revoke all active refresh tokens
    Service->>DB: Mark user's refresh tokens revoked
    Controller-->>Client: 204 No Content
```

---

## Local Environment Setup

1. Copy `.env.example` to `.env` (`.env` is ignored by `.gitignore`; never commit it to Git):

```bash
cp .env.example .env
```

2. Edit `.env` with your JWT secret and PostgreSQL credentials:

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

> **Connection Notes**
> - **IPv4 / IPv6 Networks**: Supabase Direct Connection (`db.<ref>.supabase.co`) resolves to IPv6 only. If your local or deployment network is IPv4-only, go to Supabase Dashboard → **Connect** → select **Session pooler** (e.g., `aws-1-ap-southeast-2.pooler.supabase.com:5432`, user `postgres.<project_ref>`).
> - **JWT Secret**: `JWT_SECRET` must be at least 32 bytes for `HS256`.

---

## Running & Testing

```bash
# Start the local development server (default: http://localhost:8080)
./gradlew bootRun

# Run all tests (uses in-memory H2 in PostgreSQL mode; works offline)
./gradlew test
```

### Docker

```bash
docker build -t triply-api .
docker run --rm -p 8080:8080 --env-file .env triply-api
```

---

## Swagger / OpenAPI Documentation

Once the server is running, access the API documentation at the URLs below (note that **Spring Boot 4 disables trailing-slash matching by default**):

- **Swagger UI**: `http://localhost:8080/swagger-ui/index.html` (or `http://localhost:8080/swagger-ui.html`)
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs` (**do not append a trailing `/`**)

![Swagger UI](./docs/images/swagger-ui.png)

### Testing Protected Endpoints in Swagger UI
1. Call `POST /auth/login` or `POST /auth/register` to obtain an `accessToken`.
2. Click the **Authorize** button at the top right of Swagger UI.
3. Paste the `accessToken` (without a `Bearer ` prefix) and confirm.
4. You can now invoke `GET /auth/me` and `POST /auth/logout` directly.

---

## API Endpoints

| Method | Path | Bearer Token Required | Description |
| --- | --- | --- | --- |
| `POST` | `/auth/register` | No | Register a new user and return `TokenPair` |
| `POST` | `/auth/login` | No | Sign in with email/password and return `TokenPair` |
| `POST` | `/auth/refresh` | No | Exchange `refreshToken` for a new `TokenPair` |
| `POST` | `/auth/logout` | Yes | Log out the current session (`204 No Content`) |
| `GET` | `/auth/me` | Yes | Get the authenticated user's `userId` and `email` |
| `GET` | `/actuator/health` | No | Service health check |

---

## App Integration Guide

Client apps only need to talk to this backend API and **should not** embed JWT secrets or database credentials.

1. **Local Base URLs**:
   - **iOS Simulator**: `http://localhost:8080`
   - **Android Emulator**: `http://10.0.2.2:8080`
   - **Physical Device**: Use your machine's LAN IP (e.g., `http://192.168.x.x:8080`)
2. **Token Usage & Refresh Flow**:
   - Store `accessToken` and `refreshToken` after login or registration.
   - Send `Authorization: Bearer <accessToken>` on protected requests.
   - On `401 Unauthorized`, call `POST /auth/refresh` with `refreshToken` to obtain a new `TokenPair`; if refresh fails, redirect the user to sign in again.
3. **Unified Error Format**:
   - All `4xx` responses return a consistent JSON structure:
   ```json
   {
     "errors": [
       "Invalid credentials."
     ]
   }
   ```
