# LostLink: Campus Lost and Found Management Platform

> **Tagline:** *Lost something? Find your way back to it.*  
> **Academic Project:** Java Mini Project (Ex12 / Coursework)  
> **Technology Stack:** Java 21 / 25, Spring Boot 3.5.6, Spring Security 6, Thymeleaf, MySQL 8.0, JdbcTemplate, HTML5, CSS3, JavaScript.

---

## 1. Resolution of the `/items/my-reports` 500 Whitelabel Error

In the earlier version of the application, navigating to `localhost:8080/items/my-reports` resulted in:
```
Whitelabel Error Page
There was an unexpected error (type=Internal Server Error, status=500).
```

### Exact Causes Identified & Resolved:
1. **Unresolved / Untyped Principal**: Previous code attempted to cast `Authentication.getPrincipal()` or looked up the user without checking for nulls or mismatches between string usernames and integer IDs. In LostLink, `CustomUserDetails` implements Spring Security's `UserDetails` and holds the persistent `userId` directly. In `ItemController`:
   ```java
   @GetMapping("/my-reports")
   public String viewMyReports(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) { ... }
   ```
2. **Defensive JDBC RowMapper**: The previous `RowMapper` lacked safe conversions for nullable SQL types and `DATE` vs `java.time.LocalDate` and `TIMESTAMP` vs `LocalDateTime`. In `ItemRepository`, `itemRowMapper` safely handles nulls for `brand`, `colour`, `image_path`, and `storage_location`.
3. **Thymeleaf Null-Safety**: Replaced unescaped expressions with safe Thymeleaf navigation (`${item.reportDate != null ? #temporals.format(...) : 'N/A'}`) and provided default empty lists when no records exist.
4. **Global Exception Handler**: Added `@ControllerAdvice GlobalExceptionHandler` which routes any unhandled error to a dark-themed `error.html` page with diagnostics, eliminating raw Whitelabel pages.

---

## 2. Premium Dark Theme UI Design System

The application has been styled with a high-contrast dark theme:
- **Canvas Base:** `#0B0F19` (Deep Obsidian)
- **Surfaces & Cards:** `#141D2E` and `#182338` (Rich Charcoal Slate)
- **Primary Brand Accent:** `#38BDF8` (Electric Sky Blue)
- **Status Accents:**
  - Emerald Green (`#10B981`) for Found items, Active status, and Strong Matches (≥80%).
  - Amber Flame (`#F59E0B`) for Lost items and Possible Matches (50–79%).
  - Royal Indigo (`#6366F1`) for Claimed / Recovered items.
  - Rose Alert (`#EF4444`) for Rejections and Admin alerts.
- **Glassmorphic Navigation:** Sticky dark sidebar with active indicators, unread notification counter badges, and responsive item grid cards.

---

## 3. Java Programming Lab Syllabus Coverage Mapping

| Lab Syllabus Topic | Implementation in LostLink | File / Location |
|---|---|---|
| **Classes & Objects** | User, Student, Admin, Item, LostItem, FoundItem, Claim, Match, Notification | `com.lostlink.model.*` |
| **Constructors** | Default and parameterized constructors for all models | `Item.java`, `User.java` |
| **Encapsulation** | Private instance variables with protected accessors and validation | All model classes |
| **Inheritance** | `Student extends User`, `Admin extends User`, `LostItem extends Item`, `FoundItem extends Item` | `com.lostlink.model.*` |
| **Method Overriding** | Subclasses override `getDashboardRedirect()`, `isClaimable()`, `getDisplayBadge()` | `Student.java`, `FoundItem.java` |
| **Polymorphism** | Dynamic method dispatch during item listing, claim checks, and row mapping | `ItemController.java`, `ItemRepository.java` |
| **Abstract Classes** | Abstract base classes `User` and `Item` capturing core schema state | `User.java`, `Item.java` |
| **Interfaces** | `Matchable` interface declaring the rule-based matching contract | `com.lostlink.service.Matchable` |
| **Static Members** | Static constants for rule-based match weights (`WEIGHT_CATEGORY = 30`, etc.) | `SmartMatchingEngine.java` |
| **Generics** | `GenericRepository<T, ID>` with typed CRUD contracts | `com.lostlink.repository.GenericRepository` |
| **ArrayList** | In-memory filtering and dynamic search results collection | `ItemService.java`, `ItemRepository.java` |
| **LinkedList** | FIFO pending claim queue for administrative verification | `ClaimRepository.findPendingClaimsQueue()` |
| **HashMap** | In-memory frequency grouping of campus reports by category and location | `AdminService.getDashboardStatistics()` |
| **Comparable** | Natural ordering of `Item` reports by date descending | `Item.java (implements Comparable<Item>)` |
| **Comparator** | Custom ranking of matches by score descending (`MatchScoreComparator`) | `com.lostlink.service.MatchScoreComparator` |
| **Iterators** | Explicit iteration during cross-matching of active reports | `MatchingService.java` |
| **Database & JDBC** | `JdbcTemplate` with parameterized `PreparedStatement` to eliminate SQL injection | `com.lostlink.repository.*` |
| **Transactions** | `@Transactional` on claim approval, recovery log update, and conflicting claim rejection | `ClaimService.java` |
| **Networking** | Spring MVC Client-Server model, REST endpoints, multipart file uploads | `com.lostlink.controller.*` |
| **Multithreading** | Spring `@Async("matchExecutor")` thread pool for background match calculations | `AsyncMatchWorker.java`, `AppConfig.java` |
| **OS Concurrency** | Dedicated lab demo of thread lifecycle, `join()`, `synchronized`, `wait()`/`notify()`, deadlock avoidance | `com.lostlink.demo.JavaLabSyllabusDemo` |

---

## 4. Default Credentials for Evaluation

When the application boots, default demo accounts are seeded automatically:

| Role | Email | Password | Access Level |
|---|---|---|---|
| **Student** | `student@lostlink.edu` | `student123` | Student Dashboard, Report Lost/Found, Browse, My Reports, Claims |
| **Admin** | `admin@lostlink.edu` | `admin123` | Administrator Portal, Verify Claims, Handover Audit, User Moderation |

---

## 5. How to Run the Application

### Option 1: Run with Maven Wrapper (Standard)
```powershell
cd C:\Users\surya\LostLink
.\mvnw.cmd spring-boot:run
```

### Option 2: Run Standalone Packaged JAR
```powershell
cd C:\Users\surya\LostLink
java -jar target\lostlink-1.0.0.jar
```
The application will be accessible at: **`http://localhost:8080`**

### Option 3: Run the Test Suite (All 11 Tests)
```powershell
.\mvnw.cmd test
```

### Option 4: Run the Standalone Java Lab Concepts Demonstration
```powershell
java -cp target\classes com.lostlink.demo.JavaLabSyllabusDemo
```
This prints the thread lifecycle, `join()`, synchronized race condition prevention, `wait()` / `notifyAll()` queue, and deadlock avoidance demonstrations directly to the terminal.

