# LostLink — Campus Lost and Found Platform

**LostLink** is a full-stack campus lost-and-found web application built with **Java 21**, **Spring Boot 3.5.6**, **Spring Security**, **Spring JDBC (`JdbcTemplate`)**, **Thymeleaf**, and **MySQL 8.0**.

---

## Key Features

- **Role-Based Access Control:** Separate authenticated workflows for students (`ROLE_STUDENT`) and campus security administrators (`ROLE_ADMIN`) backed by BCrypt password hashing and CSRF protection.
- **Polymorphic Item Reporting & Filtering:** Dedicated reporting forms for `LostItem` and `FoundItem` (including photo uploads and storage custody locations), plus live filtering and sorting by report date, title, category, location, and status.
- **Smart Matching Engine (`SmartMatchingEngine`):** Scores active lost/found pairs across category, item name/description token similarity, brand, colour, location, and date proximity, automatically generating `SUGGESTED` matches and notifying users.
- **FIFO Claim Verification & Atomic State Machine:** Admin verification queue (`LinkedList` FIFO order) with atomic `PENDING`-only transitions on `approveClaim` and `rejectClaim`, pickup pass code generation, duplicate claim suppression, and `recovery_history` logging.
- **Opt-In Demo Mode vs. Production Safety:** Fixed-password demo accounts and the 1-click demo autofill panel on `/login` are disabled by default and only enabled when `LOSTLINK_DEMO=true` or the `demo` Spring profile (`--spring.profiles.active=demo`) is active.

---

## Option 1: Quick Start with Docker Compose (Demo Mode)

If Docker Desktop / Docker Engine is installed:

```bash
git clone https://github.com/SuryajithSV/LostLink.git
cd LostLink
docker compose up -d --build
```

Then open **http://localhost:8080/login** (health check at **http://localhost:8080/health**).
`compose.yaml` starts MySQL 8.0 and sets `LOSTLINK_DEMO="true"` automatically for local evaluation.

---

## Option 2: Fresh Clone with Local MySQL 8.0

### Prerequisites

- **Java 21** (JDK 21)
- **MySQL 8.0+** running locally on port `3306`
- Maven Wrapper (`./mvnw` on macOS/Linux or `.\mvnw.cmd` on Windows)

### 1. Configure Database Credentials

On startup, `src/main/resources/schema.sql` automatically creates tables (`users`, `items`, `matches`, `claims`, `recovery_history`, `notifications`) if they do not exist, and the default JDBC URL includes `createDatabaseIfNotExist=true` for `lostlink_db`.

Provide your local MySQL credentials via environment variables:

```powershell
# PowerShell example (Local Demo Mode)
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:LOSTLINK_DEMO="true"
.\mvnw.cmd spring-boot:run
```

```bash
# macOS / Linux example (Local Demo Mode)
export DB_USERNAME=root
export DB_PASSWORD=your_mysql_password
export LOSTLINK_DEMO=true
./mvnw spring-boot:run
```

Or create a gitignored `application-local.properties` file in the project root:

```properties
spring.datasource.username=root
spring.datasource.password=your_mysql_password
```

And run with the `demo` profile (or `run.bat` on Windows):

```powershell
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=demo
```

### 2. Production Deployment Configuration

In production, keep `LOSTLINK_DEMO` unset/`false` and do **not** activate the `demo` profile. Instead, supply your own database connection and initial admin credentials via environment variables:

```bash
export DB_URL="jdbc:mysql://your-db-host:3306/lostlink_db?useSSL=true&serverTimezone=UTC"
export DB_USERNAME="lostlink_user"
export DB_PASSWORD="strong_db_password"
export LOSTLINK_ADMIN_EMAIL="security-admin@yourdomain.edu"
export LOSTLINK_ADMIN_PASSWORD="strong_initial_admin_password"
java -jar target/lostlink-1.0.0.jar
```

> **Security Note:** If you previously deployed the app with demo mode enabled, immediately change or disable the seeded demo admin account password.

---

## Demo Accounts (When Demo Mode Is Enabled)

Demo accounts are seeded **only** when `LOSTLINK_DEMO=true` or `--spring.profiles.active=demo` is set:

| Role | Name | Email | Password |
| :--- | :--- | :--- | :--- |
| Administrator | Campus Administrator | `admin@lostlink.edu` | `admin123` |
| Student | Suryajith S V | `suryajith@lostlink.edu` | `student123` |
| Student | Sham Nithish T | `sham@lostlink.edu` | `student123` |
| Student | Nitin K Y | `nitin@lostlink.edu` | `student123` |
| Student | Rithvic Raj | `rithvic@lostlink.edu` | `student123` |

---

## Automated Tests

The test suite contains **11 `@Test` methods** across 5 integration test classes (`AuthModuleTest`, `DatabaseConnectionTest`, `EndToEndWorkflowTest`, `ItemModuleTest`, `SmartMatchingTest`) extending `MySqlIntegrationTestBase`:

- When **Docker** is available (such as CI), tests automatically spin up an isolated ephemeral MySQL 8.0 container via **Testcontainers** (`jdbc:tc:mysql:8.0:///lostlink_test`).
- When **Docker is not available locally**, tests fall back to an isolated disposable database `lostlink_test_db` (configurable via `TEST_DB_URL`), keeping your development `lostlink_db` untouched. Each test cleans up only the records it created.

Run the full suite:

```powershell
.\mvnw.cmd clean test
```

Package an executable JAR:

```powershell
.\mvnw.cmd clean package
```

---

## Project Structure

```text
LostLink/
├── pom.xml
├── Dockerfile
├── compose.yaml
├── run.bat
└── src/
    ├── main/
    │   ├── java/com/lostlink/
    │   │   ├── LostLinkApplication.java
    │   │   ├── LostLinkController.java
    │   │   ├── LostLinkService.java
    │   │   ├── SmartMatchingEngine.java
    │   │   ├── LostLinkThreadWorker.java
    │   │   ├── GlobalExceptionHandler.java
    │   │   ├── config/
    │   │   │   ├── AppConfig.java
    │   │   │   ├── CustomUserDetails.java
    │   │   │   ├── CustomUserDetailsService.java
    │   │   │   └── SecurityConfig.java
    │   │   └── model/
    │   │       ├── User.java, Student.java, Admin.java
    │   │       ├── Item.java, LostItem.java, FoundItem.java
    │   │       ├── Match.java, Claim.java, RecoveryHistory.java, Notification.java
    │   └── resources/
    │       ├── application.properties
    │       ├── schema.sql
    │       ├── static/css/style.css
    │       └── templates/ (*.html)
    └── test/
        ├── java/com/lostlink/
        │   ├── MySqlIntegrationTestBase.java
        │   ├── AuthModuleTest.java
        │   ├── DatabaseConnectionTest.java
        │   ├── EndToEndWorkflowTest.java
        │   ├── ItemModuleTest.java
        │   └── SmartMatchingTest.java
        └── resources/application.properties
```
