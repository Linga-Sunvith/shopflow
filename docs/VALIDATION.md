# Validation record — 22 December 2026

## Executed successfully in the build workspace
- Android Gradle 8.11.1, JDK 21, Android SDK / build tools 35.0.0: `app:testDebugUnitTest` and `app:assembleDebug` passed; 5 StockRules unit tests passed. Signed debug APK created; APK signature verified with apksigner. Build emitted non-blocking icon deprecation and test annotation-processor warnings.
- Backend Maven, JDK 21, Flyway/Hibernate: integration tests initially passed against H2 in PostgreSQL mode (2 tests); expanded suite (3 tests) passed against an actual ephemeral PostgreSQL 17.12 instance. Includes valid/invalid authentication, STAFF restrictions, idempotent duplicate submission, conflicting operation reuse, stock underflow and simultaneous sales that cannot oversell.
- Admin: TypeScript production build succeeded; Vitest 5 tests passed (three stock-rule/dashboard tests and two jsdom interaction tests covering product creation, adjustment, movement history and team account creation).
- Static sample-data portal: deployment succeeded at the private Site URL. Demo uses only sample data and browser-local persistence. Browser access reached the owner sign-in gate; a full live browser visual/device QA was not performed.
- Source includes PostgreSQL-backed GitHub Actions CI configuration and a manual GitHub Pages demo workflow; these have not yet run in the user's personal GitHub repository.

## Not verified
- Native Android runtime behavior on emulator or physical hardware, instrumentation tests, offline/reconnect network scenario against the live API, or Play Store publishing.
- Full Docker Compose startup in this workspace (Docker engine not installed); API and database were exercised directly through integration tests.
- Live React-to-Spring browser network integration: component smoke tests used sample-data mode, API integration tests used MockMvc and PostgreSQL. Test both together during Day 1 local setup.
- Real store deployment, scale/load performance, penetration test or full dependency/security audit. No production data, users, revenue or usage metrics.
- A publicly accessible URL or personal GitHub repository until the owner publishes or shares them. Recruiter demo is not the live Java backend.

## Manual acceptance checklist
- [ ] Start Docker Compose with fresh generated .env, verify health and log in with bootstrap admin.
- [ ] Create product, restock, sell, inspect immutable audit trail; compare web and Android stock.
- [ ] Create STAFF account, confirm staff can record stock and cannot create products or admin accounts.
- [ ] Queue adjustment offline, restart app, reconnect; verify exactly one movement for the operation.
- [ ] Cause stale-stock conflict from two clients; confirm UI displays rejected change without negative inventory.
- [ ] Check responsive layouts on actual phone and desktop, confirm expiry handling and logout.
- [ ] Run CI in personal GitHub repo and publish sample-data Pages preview.
