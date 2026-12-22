# ShopFlow — Offline-First Retail Inventory Management

ShopFlow is a full-stack inventory management system designed for retail operations. It combines a native Android application, a Spring Boot REST API, and a responsive web administration portal.

The system supports offline inventory operations, persistent synchronization, real-time stock management, role-based access control, and transaction-safe inventory updates.

## Features

### Android Application

- Native UI using Kotlin and Jetpack Compose
- Product catalog, search, and inventory tracking
- Offline-first architecture using Room
- Persistent stock adjustment queue
- Background synchronization using WorkManager
- Sale, restock, and stock correction workflows
- Secure authentication and session management
- Stock movement history

### Web Administration Portal

- Inventory dashboard and stock analytics
- Product creation, editing, and archival
- Low-stock monitoring
- Stock adjustment and movement history
- CSV export
- User and role management
- Responsive interface

### Backend

- RESTful APIs with Spring Boot
- JWT authentication and role-based authorization
- PostgreSQL database with Flyway migrations
- Transactional inventory updates
- Idempotent transaction processing
- Concurrent stock adjustment handling
- Request validation and structured error responses

## Technology Stack

| Layer | Technologies |
|---|---|
| Mobile | Kotlin, Jetpack Compose, Material 3 |
| Architecture | MVVM, Repository Pattern, Hilt |
| Asynchronous Programming | Coroutines, Flow, StateFlow |
| Local Storage | Room, SQLite |
| Background Processing | WorkManager |
| Networking | Retrofit, OkHttp |
| Backend | Java 21, Spring Boot, Spring Security |
| Persistence | Spring Data JPA, Hibernate, PostgreSQL |
| Database Migrations | Flyway |
| Frontend | React, TypeScript, Vite |
| Authentication | JWT, BCrypt, RBAC |
| Testing | JUnit, MockMvc, Vitest |
| DevOps | Docker Compose, GitHub Actions |

## System Architecture

```mermaid
flowchart LR
    A[Android Application] --> B[ViewModel]
    B --> C[Repository]
    C --> D[(Room Database)]
    C --> E[Retrofit]
    W[WorkManager] --> C
    F[React Admin Portal] --> G[REST API]
    E --> G
    G --> H[Spring Security]
    H --> I[Service Layer]
    I --> J[JPA Repository]
    J --> K[(PostgreSQL)]
```

The architecture uses a modular monolithic backend with independently structured mobile and web clients.

## Engineering Highlights

### Offline-First Synchronization

Stock adjustments are persisted locally before synchronization. WorkManager processes pending operations when network connectivity becomes available, allowing inventory changes to survive application restarts and temporary connectivity failures.

### Idempotent Transactions

Each inventory operation is assigned a unique identifier that remains unchanged across retries. The backend detects duplicate requests and prevents the same inventory operation from being applied multiple times.

### Concurrency Management

Database-level pessimistic locking serializes concurrent stock adjustments for the same product. Stock validation and movement creation are performed within a single database transaction, preventing inconsistent inventory quantities and overselling.

### Security

- JWT-based authentication
- BCrypt password hashing
- Server-side role authorization
- Android Keystore-backed session storage
- Input validation and database constraints
- Environment-based configuration
- HTTPS required for release API configuration

## Project Structure

```text
shopflow/
├── android/              # Native Android application
├── backend/              # Spring Boot REST API
├── admin/                # React administration portal
├── docs/                 # API and validation documentation
├── .github/workflows/    # Automated build and test pipelines
├── compose.yaml          # Docker Compose configuration
├── .env.example          # Environment configuration template
└── README.md
```

## Getting Started

### Prerequisites

- Docker Desktop
- Android Studio
- Android SDK 35
- JDK 21
- Node.js 22
- Git

### Clone the Repository

```bash
git clone https://github.com/Linga-Sunvith/shopflow.git
cd shopflow
```

### Configure Environment Variables

Create a local `.env` file using `.env.example` as the template.

Configure the database password, JWT secret, and initial administrator credentials.

Never commit the `.env` file or real credentials to version control.

### Start the Backend and Web Application

```bash
docker compose up --build -d
```

| Service | Local URL |
|---|---|
| Administration Portal | http://localhost:3000 |
| Backend API | http://localhost:8080 |
| API Health Endpoint | http://localhost:8080/actuator/health |

Sign in using the administrator credentials configured in your local environment.

### Run the Android Application

1. Open the `android` directory in Android Studio.
2. Complete Gradle synchronization.
3. Start an Android emulator.
4. Build and run the application.
5. Sign in using the configured account.

The Android debug application connects to:

```text
http://10.0.2.2:8080/
```

Ensure the local backend is running before using the Android application.

## Testing

### Backend

```bash
cd backend
mvn test
```

### Web Application

```bash
cd admin
npm ci
npm test
npm run build
```

### Android

```powershell
cd android
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

### Validation

- Android unit tests and debug APK build
- PostgreSQL-backed integration tests
- Authentication and authorization checks
- Duplicate transaction prevention
- Concurrent stock adjustment validation
- Frontend component and interaction tests
- Manual Android-to-web inventory synchronization
- Manual offline persistence and reconnection checks

## CI/CD

GitHub Actions workflows are configured to automate:

- Backend builds and integration testing
- Frontend builds and testing
- Android builds and unit testing
- Debug APK artifact generation
- Static web demo deployment

## Interactive Demo

The web administration portal includes an interactive demonstration mode using synthetic inventory data.

This mode runs independently in the browser without requiring a backend connection. Live inventory operations require the Spring Boot API and PostgreSQL database.

## Documentation

- [API Documentation](docs/API.md)
- [Validation Record](docs/VALIDATION.md)

## Project Status

ShopFlow is a functional development implementation demonstrating modern Android development, full-stack integration, reliable offline synchronization, and transactional inventory management.

Further production hardening would include comprehensive device testing, monitoring, rate limiting, security auditing, and infrastructure resilience.

## Author

**Linga Sunvith**

Android & Software Developer

[GitHub](https://github.com/Linga-Sunvith) | [LinkedIn](https://www.linkedin.com/in/sunvith-linga/)
