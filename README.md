# LostLink: Campus Lost and Found Management Platform

> **Tagline:** *Lost something? Find your way back to it.*  
> **Academic Project:** 25CS2831 – Java Programming Lab Mini Project (Shiv Nadar University Chennai)  
> **Technology Stack:** Java 21, Spring Boot 3.5.6, Spring Security 6, Thymeleaf, MySQL 8.0, Spring JDBC (`JdbcTemplate`), HTML5, CSS3.

---

## 1. Key Features

- **Role-Based Access Control:** Separate Student and Administrator workflows backed by BCrypt password hashing and Spring Security (`SecurityConfig`).
- **Lost & Found Reporting:** Report misplaced or found belongings with campus zone presets, optional photo uploads (`/uploads/**`), and safe custody location tracking.
- **Anti-Fraud Proof Masking:** Public catalog listings and item detail views mask sensitive identifying details on `FoundItem` reports (`FoundItem.getPublicMaskedDescription()`) so only rightful owners can prove ownership.
- **Weighted Smart Matching Engine:** `SmartMatchingEngine` correlates active lost and found items on a `0–100%` confidence scale using Category (`25%`), Tokenized Name/Keyword Similarity (`30%`), Brand (`15%`), Colour (`10%`), Campus Location Proximity (`12%`), and Chronological Timeline (`8%`), with false-positive guardrails.
- **FIFO Claim Verification & Digital Pickup Pass:** Admins review pending claims strictly in First-In-First-Out order (`LinkedList`), approve/reject only `PENDING` claims atomically, auto-reject competing claims on approval, record audit logs in `recovery_history`, and generate verifiable pickup pass codes (`LL-XXXX`).
- **Dual Catalog Sorting:** Browse items sorted naturally by newest date (`Comparable<Item>`) or alphabetically by item name (`Comparator<Item> Item.BY_NAME`).

---

## 2. Project Structure & Java Lab Syllabus Mapping

| Lab Syllabus Topic | Implementation in LostLink | File / Location |
|---|---|---|
| **Classes & Objects** | `User`, `Student`, `Admin`, `Item`, `LostItem`, `FoundItem`, `Claim`, `Match`, `Notification`, `RecoveryHistory` | `src/main/java/com/lostlink/model/` |
| **Abstraction & Inheritance** | Abstract base classes `User` and `Item`; concrete subclasses `Student`, `Admin`, `LostItem`, `FoundItem` | `src/main/java/com/lostlink/model/` |
| **Method Overriding & Polymorphism** | Subclasses override `getDashboardRedirect()`, `isClaimable()`, `getDisplayBadge()`, `getPublicDescription()` | `Student.java`, `Admin.java`, `LostItem.java`, `FoundItem.java` |
| **Static Members** | `Item.DEFAULT_CATEGORIES`, synchronized `Item.incrementItemCounter()`, `SmartMatchingEngine` weights | `Item.java`, `SmartMatchingEngine.java` |
| **Collections (`ArrayList`, `LinkedList`, `HashMap`)** | `ArrayList` search filters, `LinkedList` FIFO claims queue, `HashMap` category analytics, `HashSet` token similarity | `LostLinkService.java`, `SmartMatchingEngine.java` |
| **Sorting (`Comparable` & `Comparator`)** | Chronological sorting (`Item.compareTo`, `Match.compareTo`) and alphabetical sorting (`Item.BY_NAME`) | `Item.java`, `Match.java`, `LostLinkController.java` |
| **Database, JDBC & Transactions** | Parameterized SQL with `JdbcTemplate` and atomic `@Transactional` claim approvals/rejections | `LostLinkService.java`, `src/main/resources/schema.sql` |
| **Networking (TCP Sockets)** | Startup `java.net.Socket` connectivity probe against the MySQL host and port | `LostLinkApplication.java` |
| **Multithreading & Concurrency** | `LostLinkThreadWorker` (`implements Runnable`) with `synchronized` action counters | `LostLinkThreadWorker.java` |
| **Exception Handling** | `@ControllerAdvice` global exception handler rendering `error.html` | `GlobalExceptionHandler.java` |

---

## 3. Configuring MySQL from a Fresh Clone

1. **Prerequisites:** Java 21+ and MySQL 8.0+ running locally (or reachable remotely).
2. **Clone the repository:**
   ```bash
   git clone https://github.com/SuryajithSV/LostLink.git
   cd LostLink
   ```
3. **Configure database credentials** using **either** environment variables or a local gitignored `application-local.properties` file in the project root:

   **Option A — Environment Variables:**
   ```powershell
   $env:DB_URL="jdbc:mysql://localhost:3306/lostlink_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Asia/Kolkata&allowPublicKeyRetrieval=true"
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="your_mysql_password"
   ```

   **Option B — `application-local.properties` (automatically loaded & gitignored):**
   ```properties
   spring.datasource.password=your_mysql_password
   # Optional: enable seeded demo accounts locally
   spring.profiles.active=demo
   ```

   On startup, `spring.sql.init.mode=always` executes [`src/main/resources/schema.sql`](src/main/resources/schema.sql) automatically to create all 7 tables (`users`, `items`, `matches`, `claims`, `notifications`, `item_images`, `recovery_history`).

---

## 4. Account Setup & Running the Application

### Security Note: Production vs. Demo Mode
- **Production / Default Mode:** No hardcoded demo accounts or passwords are created automatically. Provide your initial administrator credentials via environment variables on first boot:
  ```powershell
  $env:LOSTLINK_ADMIN_EMAIL="admin@yourdomain.edu"
  $env:LOSTLINK_ADMIN_PASSWORD="your_strong_admin_password"
  .\mvnw.cmd spring-boot:run
  ```
- **Demo / Lab Evaluation Mode (`--spring.profiles.active=demo`):**
  Activating the `demo` profile seeds sample accounts for evaluation:

  | Role | Name | Email | Password |
  |---|---|---|---|
  | **Admin** | Campus Administrator | `admin@lostlink.edu` | `admin123` |
  | **Student** | Suryajith S V | `suryajith@lostlink.edu` | `student123` |
  | **Student** | Sham Nithish T | `sham@lostlink.edu` | `student123` |
  | **Student** | Nitin K Y | `nitin@lostlink.edu` | `student123` |
  | **Student** | Rithvic Raj | `rithvic@lostlink.edu` | `student123` |

### Run Commands

- **Using Maven Wrapper (Demo Mode):**
  ```powershell
  .\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=demo
  ```
- **Using 1-Click Windows Script (`run.bat`):**
  Double-click `run.bat` (launches with `--spring.profiles.active=demo`).
- **Build & Run Packaged Executable JAR:**
  ```powershell
  .\mvnw.cmd clean package
  java -jar target\lostlink-1.0.0.jar --spring.profiles.active=demo
  ```
- **Open in Browser:** `http://localhost:8080` (Health endpoint: `http://localhost:8080/health`)

---

## 5. Running the Automated Test Suite (11 Tests)

Tests use an isolated disposable database (`lostlink_test_db` configured in `src/test/resources/application.properties`) so your main database (`lostlink_db`) is never modified during test runs:

```powershell
.\mvnw.cmd test
```

- `AuthModuleTest` (3 tests): OOP inheritance/polymorphism, BCrypt student registration, duplicate email guard, per-test cleanup
- `DatabaseConnectionTest` (1 test): JDBC connectivity & table validation
- `ItemModuleTest` (3 tests): Lost/Found reporting, polymorphic checks, public description masking, withdrawal
- `EndToEndWorkflowTest` (1 test): Multi-student reporting, FIFO claims queue, approval transactions, notifications, recovery history, sorting
- `SmartMatchingTest` (3 tests): Weighted match scoring, auto-match persistence, duplicate claim guard, `PENDING`-only claim approval/rejection state transitions
