# 01 - Initial Dependencies & Git Setup

## 目標
初始化 `backend/triply` 的 Git 儲存庫，並依據技術規格書設定 Spring Boot 4 模組化 Starter、OAuth2 Resource Server、Validation、OpenAPI 與測試依賴。

## 變更內容
1. **Git 初始化**：
   - 於 `backend/triply` 執行 `git init`。
   - 於 `.gitignore` 新增 `.DS_Store` 忽略規則。
2. **更新 `build.gradle.kts`**：
   - Web / JSON / HTTP Client：`spring-boot-starter-webmvc`、`spring-boot-starter-restclient`、`kotlin-reflect`、`tools.jackson.module:jackson-module-kotlin`。
   - 安全與 JWT 驗證：`spring-boot-starter-security`、`spring-boot-starter-security-oauth2-resource-server`。
   - 參數驗證：`spring-boot-starter-validation`。
   - 可觀測與 API 文件：`spring-boot-starter-actuator`、`org.springdoc:springdoc-openapi-starter-webmvc-ui:3.0.0`。
   - 測試套件：`spring-boot-starter-test`、`spring-boot-starter-webmvc-test`、`spring-security-test`、`kotlin-test-junit5`、`io.mockk:mockk:1.14.2`。
   - Compiler Options：加入 `-Xjsr305=strict` 與 `-Xannotation-default-target=param-property`（註：Kotlin 2.4.21 已預設啟用 `param-property` 行為，編譯器會顯示 redundant 提示但不影響功能）。

## 驗證結果
- 執行 `./gradlew test`：`BUILD SUCCESSFUL`，所有依賴皆成功解析，既有 `TriplyApplicationTests.contextLoads` 通過。
