# ShopFlow — retail inventory operations

A portfolio project combining a native Android stock-management app, a Java REST API and a responsive administrator workspace. The system tracks inventory changes, keeps a local catalog available offline, and reconciles mobile adjustments when connectivity returns. It uses a single PostgreSQL database and a modular monolith instead of unnecessary microservices.

**Status:** Portfolio implementation, not an independently audited or production-certified retail system. The browser demo uses synthetic data; live mode requires the backend and database. No proprietary Nukkad Shops source, live customer data or employer credentials are included.

## What it does

| App | Features |
|---|---|
| Android staff app | Authenticated access, cached product catalog, search and low-stock filter, overview, sale/restock/correction, persistent offline outbox, WorkManager sync, rejected-change review, latest server movement history |
| Web admin | Overview with inventory value, stock-by-category and reorder watchlist; product catalog creation/editing/archive, filtering, CSV export, stock adjustments, paginated movement audit trail, team account creation and ADMIN/STAFF access |
| Backend | Spring Security JWT/BCrypt, role authorization, request validation, PostgreSQL/Flyway schema constraints, transactional stock adjustments, row locking, idempotent operations, immutable movement endpoint, structured validation/conflict errors |

## Stack
- Android: Kotlin, Jetpack Compose / Material 3, Compose Navigation, Hilt, MVVM, ViewModel, StateFlow, Coroutines, Retrofit/OkHttp, Room/SQLite, WorkManager, Android Keystore, JUnit.
- API: Java 21, Spring Boot, Spring MVC, Spring Data JPA/Hibernate, Spring Security, JWT, Bean Validation, Flyway, PostgreSQL, Maven, MockMvc/JUnit.
- Admin: React, TypeScript, Vite, Lucide, responsive CSS, Vitest.
- Tooling: Docker Compose, GitHub Actions, API contract and setup documentation.

## Architecture
```mermaid
flowchart LR
  M[Android Compose screen] --> V[ViewModel / StateFlow]
  V --> R[Repository]
  R --> L[(Room cache + outbox)]
  W[WorkManager] --> R
  R --> A[Retrofit HTTPS]
  U[React admin] --> A2[REST HTTPS]
  A --> B[Spring Boot controllers]
  A2 --> B
  B --> S[Security + inventory services]
  S --> J[JPA repositories]
  J --> P[(PostgreSQL)]
```

## Run locally on Windows

### 1. Install tools
- Docker Desktop (with Docker Compose). Android Studio with Android SDK 35. For source builds, install JDK 21 and Node.js 22.
- Extract this repository and open PowerShell in its root.

### 2. Create private local environment configuration

```powershell
Copy-Item .env.example .env
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$rng.Dispose()
notepad .env
```

Replace `JWT_SECRET` with that generated Base64 value, choose a unique strong DB password and a strong bootstrap admin password. Do **not** commit .env. DEMO_ENABLED=true seeds six sample products only if the catalog is empty. Set false for a blank store. Bootstrap runs only when the account table is empty; changing the environment password after first launch does not change existing accounts.

```powershell
docker compose up --build -d
docker compose logs -f api
```

Wait for the Spring Boot startup message, then open http://localhost:3000 and log in with your bootstrap credentials. API health: http://localhost:8080/actuator/health. The admin container’s nginx forwards API requests to the backend. If you prefer a browser-only sample demo, click "Explore interactive demo"; no backend or account is needed for that mode.

### 3. Android
1. Open the **android/** subfolder in Android Studio, not the repository root.
2. Use the bundled Gradle wrapper and a JDK 21/17 Gradle JVM. Install the requested SDK components via SDK Manager.
3. Run on an Android emulator (API 26+). The debug base URL is `http://10.0.2.2:8080/`.
4. Login with the same credentials used by the admin portal. Try the seeded catalog. Add an adjustment, refresh admin, and inspect the history.
5. For a physical phone, the API binding in compose is localhost by design. Either use USB and `adb reverse tcp:8080 tcp:8080` plus debug property `SHOPFLOW_DEBUG_API_URL=http://127.0.0.1:8080/`, or configure a private-network binding/firewall intentionally. Do not expose the debug HTTP API to the internet.
6. Release builds require a configured HTTPS base URL: `-PSHOPFLOW_API_URL=https://your-api-domain/`; the example.invalid default is deliberately nonfunctional.

### 4. Verify the offline behavior

- Sign in and load catalog **while online**.
- Turn off Wi-Fi and mobile data in the emulator, queue a restock, and verify it appears in Sync.
- Close and reopen the app, confirm the queue is retained.
- Reconnect. WorkManager schedules synchronization. Refresh admin: exactly one movement appears for that operation.
- Test conflicting stock from two clients: backend rejects a second oversell; mobile shows rejected adjustment. Review server stock before discarding.
- A session expiring offline requires online sign-in before another change can sync. Pending operations are scoped to their original account.

### 5. Build/tests (without Docker)
```powershell
cd backend
mvn test
cd ../admin
npm ci
npm test
npm run build
npm run dev
cd ../android
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```
Backend integration tests use H2 by default and can target PostgreSQL using TEST_DB_URL, TEST_DB_USER and TEST_DB_PASSWORD. The three tests were also run successfully against PostgreSQL 17.12, including concurrent sales. The configured GitHub CI runs PostgreSQL integration tests, admin tests/build, and Android tests/build on pushes. Docker and on-device offline scenarios still need local verification.

## Share with recruiters

1. Create a new **personal** GitHub repository named `shopflow`. Review the source first; don't upload a .env, APK signing keys, or employer material.
2. Push the source. Repository includes CI and a manual GitHub Pages workflow. Under Settings → Pages choose **GitHub Actions**, then run **Publish recruiter demo** from Actions.
3. Share the URL printed by the successful Pages deployment, not an assumed link. The Pages build is an interactive, browser-local mock of the real admin UI and intentionally labeled demo; it is not the hosted Spring Boot API.
4. Run real Android + backend locally. Record a 60–90 second screen recording showing live cross-client stock changes and offline/reconnect replay. Add it to your README and LinkedIn Featured after verifying it.
5. Do not claim Play Store release, production deployment, client adoption, cloud hosting, or independently authored AI-assisted code. Describe what you actually tested, understood, and modified.

## Key engineering decisions

**API-owned inventory:** Client doesn't change server stock locally. Local UI shows confirmed stock plus queued changes separately. Server validates delta and prevents negative stock. Stock adjustment and movement entry are in one database transaction.

**Idempotent retries:** A UUID is generated once when a mobile adjustment is persisted. The same UUID is sent on all retries; the server locks the product and checks for an existing movement. Exact repeats return the prior movement and current product; conflicting reuse is rejected. This handles response-loss retry without double decrementing stock.

**Concurrency:** A pessimistic write lock serializes stock changes for one product; an operation ID is a database primary key. Product version guards cache updates. This is intentionally a single-store modular monolith.

**Security:** JWT expiration and issuer validation; BCrypt hashes, server-side authorization, input constraints and database checks. Android stores session with Keystore-backed AES-GCM. Web stores live token in process memory, so reload requires login. Production HTTPS is required. Debug cleartext is restricted to the debug manifest.

**Offline:** Room is local source of truth for the catalog and outbox. WorkManager jobs require connectivity, retry transient failures, preserve request IDs, and stop on invalid sessions; permanent business failures require review. This is not a full conflict-free distributed database.

## Before real production
Expand the PostgreSQL integration test suite, add rate-limiting and abuse controls at gateway, managed TLS, backups/restore drills, secure account reset/revocation and disabled-user model, operational metrics/alerts, load and security testing, Android instrumentation/device compatibility testing, database upgrade testing and independent security review. Single-store only; not a payment processor, customer storefront, multi-tenant ERP or actual invoicing product. Inventory valuation is retail price × units, not accounting COGS.

See [API contract](docs/API.md), [seven-day study plan](docs/LEARNING.md), and [validation record](docs/VALIDATION.md).
