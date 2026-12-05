**English** | [繁體中文](./README.zh-TW.md) | [日本語](./README.ja.md)

# Triply Backend

Backend service for Triply built with Kotlin and Spring Boot 4, integrating Supabase Auth (local `ES256` JWKS verification) and Supabase PostgreSQL.

## Tech Stack

- **Language & Runtime**: Kotlin 2.4.21, Java 21
- **Framework**: Spring Boot 4.2.0 (WebMVC, RestClient, Validation, Actuator)
- **Security & Auth**: Spring Security OAuth2 Resource Server (Supabase JWKS `ES256` verification)
- **Database**: Spring Data JPA + PostgreSQL (Supabase)
- **API Docs**: Springdoc OpenAPI 3 (Swagger UI)
- **Testing**: JUnit 5, Spring Boot Test, MockK, H2 (PostgreSQL compatibility mode)

---

## Local Environment Setup

1. Copy `.env.example` to `.env` (`.env` is ignored by `.gitignore`; never commit it to Git):

```bash
cp .env.example .env
```

2. Edit `.env` with your Supabase project credentials:

```properties
SUPABASE_PROJECT_REF=your-supabase-project-ref
SUPABASE_PUBLISHABLE_KEY=your-supabase-publishable-key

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
> - **Publishable Key**: Obtain this from Supabase Dashboard → **Project Settings** → **API Keys**.

---

## Running & Testing

```bash
# Start the local development server (default: http://localhost:8080)
./gradlew bootRun

# Run all tests (uses in-memory H2 in PostgreSQL mode; works offline)
./gradlew test
```

---

## Swagger / OpenAPI Documentation

Once the server is running, access the API documentation at the URLs below (note that **Spring Boot 4 disables trailing-slash matching by default**):

- **Swagger UI**: `http://localhost:8080/swagger-ui/index.html` (or `http://localhost:8080/swagger-ui.html`)
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs` (**do not append a trailing `/`**)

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

Client apps only need to talk to this backend API and **should not** embed Supabase URLs, API keys, or database credentials.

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
