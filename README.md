# LostLink

LostLink is a campus lost-and-found web application. Students report lost or found items, browse suggested matches and submit claims. Administrators review claims and record handovers.

## Run the local demo on Windows

Start Docker Desktop in Linux container mode. Open PowerShell in the project folder and run:

```powershell
docker compose up --build
```

The first run downloads the Java and MySQL images and builds the application. Open [LostLink](http://localhost:8080) once Spring Boot finishes starting. Use the demo buttons on the login page, or register a student account.

| Demo role | Email | Password |
|---|---|---|
| Student | suryajith@lostlink.edu | student123 |
| Administrator | admin@lostlink.edu | admin123 |

The demo listens on your laptop's loopback address. MySQL records and uploaded images persist in Docker volumes. Press Ctrl+C to stop. Use `docker compose up` to start again.

## Run with your own MySQL server

Install a Java 21 JDK and start MySQL 8. Create a database named `lostlink_db` and a MySQL user with permissions to create tables and read and write data in that database. In PowerShell, set the credentials and run:

```powershell
$env:DB_USERNAME = "your_mysql_user"
$env:DB_PASSWORD = Read-Host "MySQL password"
.\mvnw.cmd spring-boot:run
```

For a remote server or different schema, set `DB_URL` to its JDBC URL. For a fresh local demo you can set `LOSTLINK_DEMO=true` before startup to seed the demonstration accounts. For a shared deployment, leave demo mode off and replace any demo credentials that already exist in the database.

## Run the tests

With Docker Desktop running and a Java 21 JDK selected, run `.\mvnw.cmd verify` on Windows or `./mvnw verify` on Linux or macOS. Testcontainers creates a temporary MySQL instance. The suite covers authentication, database initialization, item reports, matching, claim review and recovery history.

## Project structure

| Component | Location |
|---|---|
| Spring MVC routes and form handling | `LostLinkController.java` |
| JDBC operations, claim transactions and startup data | `LostLinkService.java` |
| Weighted item matching | `SmartMatchingEngine.java` |
| Java inheritance, comparators and domain objects | `model/` |
| Background audit work | `LostLinkThreadWorker.java` |
| Database tables | `src/main/resources/schema.sql` |
| Thymeleaf pages | `src/main/resources/templates/` |

Java Programming Lab project by Suryajith S V and Sham Nithish, Shiv Nadar University Chennai.
