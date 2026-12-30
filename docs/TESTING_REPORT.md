# CampusConnect — Testing Report

Date: 2026-12-30  
Environment: Java 21.0.13 LTS (Temurin), Apache Maven 3.9.16, Spring Boot 3.4.5, H2 (`MODE=MySQL`)

## 1. Automated Test Suite (`mvn test`)

**Result: `Tests run: 10, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS`**

| Test Class | Tests | Status | What Was Verified |
|---|---|---|---|
| `AttendanceServiceTest` | 4 | PASS | Shortage calculation (`11/16 → need 4` for 75%), safe-skip calculation (`18/20 → can miss 4`), exact threshold boundary, invalid input rejection (`BadRequestException`) |
| `FileValidationTest` | 3 | PASS | Valid PDF storage with UUID filename, executable (`.exe`) upload rejection, path-traversal (`../../etc/passwd.txt`) rejection |
| `CampusWorkflowIntegrationTest` | 3 | PASS | 401 on unauthenticated protected routes, student registration & duplicate roll-number 409 conflict, 403 RBAC blocking student from `/api/v1/admin/**`, student dashboard & attendance calculator API, AI assistant returning `configured: false` without `AI_API_KEY`, admin department creation, event creation → student registration → real ZXing PNG QR code response (`image/png`), public stats & contact form |

## 2. Executable JAR Build (`mvn package -DskipTests`)
- Artifact: `target/campusconnect-1.0.0.jar` — **BUILD SUCCESS**

## 3. Live Server Smoke Test (`SPRING_PROFILES_ACTIVE=demo`)

Verified every page and major REST module against the running JAR on `http://127.0.0.1:18089` (stopped cleanly after verification):

- **Health Check:** `/actuator/health` → `UP`
- **Public Pages (HTTP 200):** `/`, `/about.html`, `/features.html`, `/contact.html`, `/login.html`, `/faculty-login.html`, `/register.html`, `/forgot-password.html`, `/privacy.html`, `/terms.html`
- **Dashboards & Docs (HTTP 200):** `/student/dashboard.html`, `/faculty/dashboard.html`, `/admin/dashboard.html`, `/v3/api-docs`
- **Public Stats:** `students=4, faculty=2, depts=3, events=3, books=4, demo=True`
- **Student Dashboard:** `overallAtt=81.25%, pendingAsg=2, todayClasses=2, shortages=1`
- **Faculty Dashboard:** `subjects=3, students=9, pendingSubs=1`
- **Admin Dashboard:** `students=4, faculty=2, depts=3, active=7`
- **Community / Campus APIs:** `AI configured=False`, `MAP_LOCATIONS=8 (demo=True)`, `COMMUNITY_POSTS=3`, `MARKETPLACE=3`, `LOST_FOUND=2`, `BOOKS=4`, `PLACEMENTS=2`

## 4. Issue Found & Fixed During Testing
- **Binary response charset:** `server.servlet.encoding.force: true` appended `;charset=UTF-8` to `image/png` QR responses. Changed to `enabled: true` (default Spring Boot behavior) and updated integration test assertion to `contentTypeCompatibleWith(MediaType.IMAGE_PNG)`.
- **Hibernate H2Dialect deprecation warning:** Removed explicit `database-platform: org.hibernate.dialect.H2Dialect` from `demo` and `test` profiles so Hibernate auto-detects cleanly.
- **Surefire Windows root-mismatch note:** Added `maven-surefire-plugin` configuration (`-Djdk.net.URLClassPath.disableClassPathURLCheck=true -XX:+EnableDynamicAgentLoading`) in `pom.xml` so `mvn test` runs smoothly across Windows drive letters.

## 5. Pending / Environment-Dependent Checks
- **Live MySQL 8 verification:** MySQL server is not installed on this local machine, so `database/schema-mysql.sql` and `application-mysql.yml` have been carefully aligned to the 45 JPA entities (with Hibernate `MODE=MySQL` tests passing), but should be executed once against a running MySQL 8 instance during deployment.
- **External AI API call:** Intentionally unconfigured (`AI_API_KEY` not set); verified honest `configured: false` response.
- **SMTP email delivery:** Not configured locally; forgot-password generates a real DB-backed expiring reset token and clearly notes local demo mode.
