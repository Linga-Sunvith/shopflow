# Seven days: learn the implementation by changing it
Target: transition from Java Android to modern Kotlin Android; build enough Spring Boot/React skills to qualify for backup roles. Keep applying while learning. Daily 2–3 hours: 90 minutes project, 30 minutes interview/DSA, 30 minutes applications plus targeted hiring-manager outreach. Do not memorize claims you haven't verified.

| Day | Study and hands-on task | Interview checkpoint |
|---|---|---|
| 1 — Kotlin & Compose | Run the stack, run Android, read Models.kt and ShopFlow.kt. Add an "out of stock" filter. Understand data classes, nullable values, collections, recomposition, state and modifiers. | Explain val/var, data class, State vs recomposition; demonstrate your filter. |
| 2 — Architecture & DI | Trace login and product refresh through ShopViewModel, ShopRepository, ShopApi, DataModule. Convert a small function to return a sealed result; add a user-visible state. | Explain MVVM, state hoisting, Hilt injection, repository, Retrofit. |
| 3 — Coroutines/Flow | Trace suspend networking, ViewModel scope and Room Flow. Demonstrate cancellation; add a category filter via StateFlow. | suspend vs thread, Flow vs StateFlow vs LiveData, scope, cancellation, dispatcher. |
| 4 — Offline reliability | Trace queue and SyncWorker. Reproduce network disconnect/reconnect and rejected stock. Add a test for a signed correction and record an offline demo. | Why WorkManager vs Handler? Why persistent Room outbox? Idempotency vs retries, conflict. |
| 5 — Java backend & SQL | Trace POST adjustment through JWT, InventoryController, InventoryService, ProductRepository and SQL. Add another integration test (same SKU, rollback or concurrency). Run queries against local PostgreSQL. | Controller/service/repository, JPA, transactions, row locks, indexes, HTTP 409. |
| 6 — React & delivery | Trace admin API client, forms and filters; add a category-level low-stock count. Inspect GitHub Actions and Docker Compose. Publish public *demo* using Pages, after reviewing the repo. | JWT vs session, CORS, REST, component state, Docker vs VM, CI pipeline. |
| 7 — Interview & showcase | Rebuild one feature unaided, draw architecture from memory and narrate 90-second video. Do a timed mock interview, correct weak areas, verify links. | Explain actual code and trade-offs in plain English; demonstrate confirmed cross-client and offline behavior. |

## Outreach
- Apply in parallel to Java/Kotlin Android jobs first, Java backend/full-stack backup second.
- Each day target 5 relevant applications and 3–5 personalized recruiter/hiring-manager messages.
- Before sharing, publish the repo and demo only after testing. Use the working URL.
- Suggested message: "Hi [Name], I'm an Android developer working on production POS applications and Java SDK integrations. I'm exploring Android Developer opportunities and have been expanding into modern Kotlin and full-stack development with ShopFlow, an AI-assisted portfolio project using Compose, Spring Boot and React. Here's the project demo and repo: [verified links]. Would you be open to considering my profile for your team?"
- Never represent this portfolio as employer production work. Be transparent about AI-assisted creation and describe the parts you have independently reviewed, tested and modified.
