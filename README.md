# Restaurant Management System

A full-stack restaurant operations portfolio built with Java, Spring Boot, Spring Security, JPA, MySQL, and a responsive HTML/CSS/JavaScript interface.

## Features

- Employee authentication, password changes, and CSRF-protected requests
- Menu catalog management with active/inactive items
- Table availability viewing and dining-session management, including guest counts and checkout
- Order creation, grouped orders by dining session, item quantity updates, and cancellation
- Payment recording, duplicate-payment protection, and unpaid-bill tracking
- Dashboard summaries for restaurant operations

## Technology

- Java 17
- Spring Boot 4.1.1, Spring MVC, Spring Security, Spring Data JPA, Bean Validation
- MySQL for local development
- H2 in-memory database for automated tests
- HTML, CSS, and vanilla JavaScript
- Maven

## Run locally

1. Install Java 17, Maven, and MySQL.
2. Create a MySQL database named `restaurant_management_system`.
3. Copy the safe development profile template:

   ```powershell
   Copy-Item src/main/resources/application-dev.example.properties src/main/resources/application-dev.properties
   ```

4. Set database credentials in the environment. For PowerShell:

   ```powershell
   $env:DB_USERNAME = "root"
   $env:DB_PASSWORD = "your-local-database-password"
   ```

5. Start the application with the `dev` profile:

   ```powershell
   .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
   ```

   If the Maven Wrapper is unavailable, run the same Maven goal with `mvn` instead of `.\mvnw.cmd` (for example, `mvn spring-boot:run "-Dspring-boot.run.profiles=dev"`).

6. Open [http://localhost:8080/login.html](http://localhost:8080/login.html).

The development profile uses `DB_USERNAME` (default: `root`) and requires `DB_PASSWORD`. Override the database URL with `SPRING_DATASOURCE_URL` when needed. An enabled employee record must already exist to sign in. In the `dev` profile, `APP_EMPLOYEE_INITIAL_PASSWORD` can initialize employee ID 1's password if that record does not already have a BCrypt password. Keep credentials in environment variables and never commit local secrets.

## Architecture

```mermaid
flowchart LR
    Browser[HTML, CSS, JavaScript] --> Security[Spring Security]
    Security --> Controllers[REST Controllers]
    Controllers --> Services[Business Services]
    Services --> Repositories[Spring Data JPA]
    Repositories --> MySQL[(MySQL development database)]
    Repositories --> H2[(H2 test database)]
```

Controllers handle HTTP requests and validation; services enforce restaurant workflow rules; repositories persist the domain entities. Automated tests use a separate in-memory H2 database.

## Run tests

The `test` profile uses an isolated H2 in-memory database. The integration tests do not connect to or modify the local development MySQL database.

Run the full suite:

```powershell
.\mvnw.cmd test
```

Run only the service and controller tests (matching test classes ending in `ServiceTest` or `ControllerTest`):

```powershell
.\mvnw.cmd -Dtest="*ServiceTest,*ControllerTest" test
```

The suite includes service/controller tests and Spring Boot integration flows covering order creation through payment and checkout, duplicate payment prevention, payment rollback, and unpaid departure/table reuse. The latest verified run on 2026-12-04 passed **105/105 tests (0 failures, 0 errors)**.

## Main workflows

1. Sign in as an employee.
2. Create or activate menu items and review table availability. Table records are currently read-only through the REST API; dining-session workflows update table availability.
3. Start a dining session when guests are seated.
4. Add one or more orders to the active session and update order progress.
5. Record payment, or register an unpaid departure when required.
6. End the dining session to release the table for the next guests.

## Project layout

```text
src/main/java/com/example/demo/
  config/       Security and application configuration
  controller/   REST endpoints
  dto/          Request and response models
  entity/       JPA entities and domain enums
  repository/   Spring Data repositories
  service/      Business rules and transaction workflows
src/main/resources/static/
  *.html        Application pages
  js/           Page interactions and API requests
src/test/java/  Unit, MVC, and integration tests
```

## Notes

- This is a portfolio/demo application. Use a dedicated database and non-production credentials for local demonstrations.
- Payment methods are recorded by the application; no external payment processor is connected.
- Set `DB_USERNAME`, `DB_PASSWORD`, and, when needed, `SPRING_DATASOURCE_URL` in the deployment environment before hosting the application.
