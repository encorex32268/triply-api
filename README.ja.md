[English](./README.md) | [繁體中文](./README.zh-TW.md) | **日本語**

# Triply Backend

Kotlin と Spring Boot 4 で構築された Triply のバックエンドサービスです。Spring Security 組み込みの JWT（`HS256`）認証と PostgreSQL（Supabase）を使用しています。

## 技術スタック

- **言語・ランタイム**: Kotlin 2.4.21、Java 21
- **フレームワーク**: Spring Boot 4.2.0（WebMVC、Validation、Actuator）
- **セキュリティ・認証**: Spring Security OAuth2 Resource Server（組み込み `NimbusJwtEncoder` / `NimbusJwtDecoder` `HS256` + `BCryptPasswordEncoder`）
- **データベース**: Spring Data JPA + PostgreSQL（Supabase）
- **API ドキュメント**: Springdoc OpenAPI 3（Swagger UI）
- **テスト**: JUnit 5、Spring Boot Test、MockK、H2（PostgreSQL 互換モード）

---

## ローカル環境セットアップ

1. `.env.example` を `.env` にコピーします（`.env` は `.gitignore` で除外されているため、Git にコミットしないでください）：

```bash
cp .env.example .env
```

2. `.env` を編集し、JWT シークレットとデータベース接続情報を設定します：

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

> **接続に関する注意点**
> - **IPv4 / IPv6 ネットワーク**: Supabase の Direct Connection（`db.<ref>.supabase.co`）は IPv6 のみに対応しています。開発環境が IPv4 のみの場合は、Supabase Dashboard → **Connect** → **Session pooler** を選択してください（例：`aws-1-ap-southeast-2.pooler.supabase.com:5432`、ユーザー名は `postgres.<project_ref>`）。
> - **JWT シークレット**: `JWT_SECRET` は `HS256` 用に 32 バイト以上である必要があります。

---

## 起動とテスト

```bash
# ローカル開発サーバーを起動（デフォルト: http://localhost:8080）
./gradlew bootRun

# 全テストを実行（インメモリ H2 の PostgreSQL 互換モードを使用するためオフライン実行可能）
./gradlew test
```

---

## Swagger / OpenAPI ドキュメント

サーバー起動後、以下の URL から API ドキュメントを参照できます（**Spring Boot 4 では末尾スラッシュ `/` のマッチングがデフォルトで無効**です）：

- **Swagger UI**: `http://localhost:8080/swagger-ui/index.html`（または `http://localhost:8080/swagger-ui.html`）
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`（**末尾に `/` を付けないでください**）

### Swagger UI で認証が必要な API をテストする手順
1. まず `POST /auth/login` または `POST /auth/register` を呼び出して `accessToken` を取得します。
2. Swagger UI 右上の **Authorize** ボタンをクリックします。
3. `accessToken` を貼り付けて（`Bearer ` プレフィックスは不要）確定します。
4. これで `GET /auth/me` や `POST /auth/logout` をそのまま実行できます。

---

## API エンドポイント一覧

| Method | Path | Bearer Token 必須 | 説明 |
| --- | --- | --- | --- |
| `POST` | `/auth/register` | いいえ | 新規ユーザー登録、`TokenPair` を返却 |
| `POST` | `/auth/login` | いいえ | メール・パスワードでログイン、`TokenPair` を返却 |
| `POST` | `/auth/refresh` | いいえ | `refreshToken` を使用して新しい `TokenPair` を発行 |
| `POST` | `/auth/logout` | はい | 現在のセッションからログアウト（`204 No Content`） |
| `GET` | `/auth/me` | はい | 認証済みユーザーの `userId` と `email` を取得 |
| `GET` | `/actuator/health` | いいえ | サービスヘルスチェック |

---

## アプリ側連携ガイド

クライアントアプリはこのバックエンド API のみと通信するため、アプリ側に JWT シークレットや DB パスワードを持たせる**必要はありません**。

1. **ローカルテスト用 Base URL**:
   - **iOS シミュレータ**: `http://localhost:8080`
   - **Android エミュレータ**: `http://10.0.2.2:8080`
   - **実機端末**: 同一 LAN 上の PC の IP アドレス（例：`http://192.168.x.x:8080`）
2. **トークンの利用とリフレッシュ**:
   - ログイン／登録成功後に `accessToken` と `refreshToken` を保存します。
   - 認証が必要なリクエストでは `Authorization: Bearer <accessToken>` ヘッダーを付与します。
   - `401 Unauthorized` を受け取った場合は、`POST /auth/refresh` に `refreshToken` を送信して新しい `TokenPair` を取得し、リフレッシュにも失敗した場合はログイン画面へ戻します。
3. **統一エラーレスポンス形式**:
   - すべての `4xx` エラーは以下の統一 JSON 形式で返却されます：
   ```json
   {
     "errors": [
       "Invalid credentials."
     ]
   }
   ```
