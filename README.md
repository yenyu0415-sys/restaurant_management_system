# Restaurant Management System
# 餐廳管理系統

A full-stack restaurant management system developed as a portfolio project using Java, Spring Boot, Spring Security, Spring Data JPA, MySQL, and vanilla JavaScript.

本專案是一套全端餐廳管理系統，使用 Java、Spring Boot、Spring Security、Spring Data JPA、MySQL 與原生 JavaScript 開發，作為 Junior Java Backend Engineer 求職作品集。

---

## 1. Project Overview｜專案介紹

The Restaurant Management System is designed to support daily restaurant operations, including employee authentication, menu management, table management, dining sessions, order processing, payments, and unpaid bill management.

本系統以餐廳日常營運流程為核心，提供員工登入、餐點管理、桌位管理、用餐時段管理、訂單處理、付款及未付款帳單管理等功能。

The project focuses on implementing practical backend business logic, RESTful APIs, database relationships, transaction management, and frontend-backend integration.

本專案著重於實作實際的後端商業邏輯、RESTful API、資料庫關聯、交易管理，以及前後端整合。

### Project Goals｜專案目標

- Build a practical backend application using Java and Spring Boot.
- Apply object-oriented programming and layered architecture.
- Implement RESTful APIs and database persistence.
- Handle real-world restaurant workflows.
- Practice authentication, authorization, CSRF protection, and exception handling.
- Prepare a portfolio for Junior Java Backend Engineer positions.

- 使用 Java 與 Spring Boot 建立實際應用程式。
- 練習物件導向程式設計與分層架構。
- 實作 RESTful API 與資料庫持久化。
- 模擬餐廳實際營運流程。
- 練習身分驗證、權限管理、CSRF 防護與例外處理。
- 作為 Junior Java Backend Engineer 求職作品集。

---

## 2. Features｜主要功能

### Employee Authentication｜員工登入與驗證

- Employee login and authentication.
- Password management.
- Spring Security integration.
- CSRF protection for state-changing requests.
- Session-based authentication.

- 員工登入與身分驗證。
- 密碼管理。
- 整合 Spring Security。
- 修改資料時進行 CSRF 防護。
- 使用 Session 管理登入狀態。

### Menu Management｜餐點管理

- Create new menu items.
- View menu items.
- Update menu information, including name, category, and price.
- Activate or deactivate menu items.
- Protect menu records referenced by order history from permanent deletion.

- 新增餐點。
- 查看餐點列表。
- 修改餐點名稱、分類及價格。
- 啟用或停止供應餐點。
- 若餐點已有訂單紀錄，則避免永久刪除，以保護歷史資料。

### Table Management｜桌位管理

- View restaurant tables.
- Check table availability.
- Start and manage dining sessions.
- Track table occupancy.
- Release tables after checkout.

- 查看餐廳桌位。
- 確認桌位使用狀態。
- 建立及管理用餐時段。
- 追蹤桌位使用情況。
- 完成結帳後釋放桌位。

### Order Management｜訂單管理

- Create orders for active dining sessions.
- Add multiple menu items to an order.
- Manage item quantities.
- Track order status.
- Handle item cancellation.
- Calculate order totals.

- 為使用中的用餐時段建立訂單。
- 一筆訂單可包含多項餐點。
- 管理餐點數量。
- 追蹤訂單處理狀態。
- 處理餐點取消。
- 計算訂單金額。

### Payment Management｜付款管理

- Register payments for dining sessions.
- Support multiple payment methods.
- Prevent duplicate payments.
- Calculate payment amounts based on order items.
- Close dining sessions after successful payment.
- Release tables after checkout.

- 登記用餐時段的付款。
- 支援多種付款方式。
- 防止重複付款。
- 根據訂單餐點計算應付金額。
- 付款成功後結束用餐時段。
- 完成結帳後釋放桌位。

### Unpaid Bill Management｜未付款帳單管理

- Record unpaid bills when customers leave without completing payment.
- View unpaid bill records.
- Identify the associated dining session and table.
- Register subsequent payments for unpaid bills.

- 顧客離席但尚未付款時，建立未付款帳單。
- 查看未付款帳單紀錄。
- 查詢相關用餐時段及桌位。
- 收到補付款後更新帳單付款狀態。

### Dashboard｜營運儀表板

- View restaurant operation summaries.
- Access key management pages.
- Navigate between menu, table, order, and payment management.

- 查看餐廳營運摘要。
- 快速進入主要管理頁面。
- 在餐點、桌位、訂單及付款管理頁面之間切換。

---

## 3. Technology Stack｜使用技術

| Category | Technology |
|---|---|
| Language | Java 17 |
| Backend Framework | Spring Boot 4.1.1 |
| Web | Spring MVC |
| Security | Spring Security |
| ORM | Spring Data JPA / Hibernate |
| Database | MySQL |
| Testing Database | H2 |
| Validation | Bean Validation |
| Frontend | HTML5, CSS3, JavaScript |
| Build Tool | Maven |
| IDE | IntelliJ IDEA |
| Database Client | DBeaver |

### 技術說明

- **Java 17** — Backend application development.
- **Spring Boot** — Application configuration and backend development.
- **Spring MVC** — RESTful API and HTTP request handling.
- **Spring Security** — Authentication, authorization, and CSRF protection.
- **Spring Data JPA** — Database access and entity relationship mapping.
- **MySQL** — Development database.
- **H2** — Isolated test database.
- **HTML / CSS / JavaScript** — Frontend interface and API integration.
- **Maven** — Dependency management and build automation.

---

## 4. System Architecture｜系統架構

The project follows a layered architecture to separate HTTP handling, business logic, and database access.

本專案採用分層架構，將 HTTP 請求處理、商業邏輯與資料庫存取分開管理。

```mermaid
flowchart TD
    A["Browser / Frontend<br/>HTML, CSS, JavaScript"]
    B["Spring Security<br/>Authentication / CSRF"]
    C["Controller Layer<br/>REST API"]
    D["Service Layer<br/>Business Logic"]
    E["Repository Layer<br/>Spring Data JPA"]
    F[("MySQL Database")]
    G[("H2 Test Database")]

    A --> B
    B --> C
    C --> D
    D --> E
    E --> F
    E --> G
```

### Layer Responsibilities｜各層職責

**1. Controller Layer｜控制器層**

- Receives HTTP requests.
- Handles request parameters and request bodies.
- Returns API responses.
- Connects frontend requests to service methods.

負責接收 HTTP 請求、處理參數與請求內容，並回傳 API 回應。

**2. Service Layer｜服務層**

- Implements business rules.
- Handles application workflows.
- Coordinates repository operations.
- Performs business validation and transaction-related operations.

負責實作商業規則、管理應用程式流程、協調資料庫操作及處理商業驗證。

**3. Repository Layer｜資料存取層**

- Uses Spring Data JPA.
- Performs database operations.
- Provides query methods for application services.

使用 Spring Data JPA 執行資料庫操作，並提供服務層所需的查詢方法。

**4. Entity Layer｜實體層**

- Represents database tables.
- Defines relationships between entities.
- Maps Java objects to database records.

負責對應資料庫資料表，並定義不同實體之間的關聯。

---

## 5. Database Design｜資料庫設計

The system uses MySQL for development and H2 for isolated automated tests.

開發環境使用 MySQL，測試環境使用獨立的 H2 資料庫。

### Main Database Entities｜主要資料實體

| Entity | Description |
|---|---|
| Employee | Employee information and authentication |
| Menu | Restaurant menu items |
| DiningTable | Restaurant table information |
| DiningSession | Customer dining sessions |
| Order | Customer orders |
| OrderItem | Individual items within an order |
| Payment | Payment records |
| UnpaidBill | Unpaid bill records |

### Main Relationships｜主要資料關聯

- An employee can create multiple orders.
- A dining session can contain multiple orders.
- An order can contain multiple order items.
- Each order item references a menu item.
- A dining session is associated with a restaurant table.
- A dining session can have a payment record.
- Unpaid bill records are associated with dining sessions.

- 一位員工可以建立多筆訂單。
- 一個用餐時段可以包含多筆訂單。
- 一筆訂單可以包含多個訂單明細。
- 每筆訂單明細會關聯一項餐點。
- 用餐時段會關聯一個餐廳桌位。
- 用餐時段可以有付款紀錄。
- 未付款帳單會關聯對應的用餐時段。

---

## 6. Main Business Workflow｜主要營運流程

The system models a typical restaurant workflow:

本系統模擬一般餐廳的基本營運流程：

```mermaid
flowchart TD
    A["Employee Login<br/>員工登入"]
    B["Check Table Availability<br/>確認桌位狀態"]
    C["Start Dining Session<br/>開始用餐時段"]
    D["Create Order<br/>建立訂單"]
    E["Add Order Items<br/>新增餐點明細"]
    F{"Payment Completed?<br/>是否完成付款？"}
    G["Register Payment<br/>登記付款"]
    H["Create Unpaid Bill<br/>建立未付款帳單"]
    I["Close Dining Session<br/>結束用餐時段"]
    J["Release Table<br/>釋放桌位"]
    K["Register Subsequent Payment<br/>補登付款"]

    A --> B
    B --> C
    C --> D
    D --> E
    E --> F
    F -->|Yes| G
    F -->|No| H
    G --> I
    I --> J
    H --> K
```

---

## 7. Security｜安全性

The project integrates Spring Security to protect application resources and state-changing operations.

本專案使用 Spring Security 保護系統資源及資料異動操作。

Security-related implementation includes:

- Employee authentication.
- Session-based access control.
- CSRF protection.
- CSRF tokens for state-changing requests.
- Password handling.
- Protected backend endpoints.

安全性相關實作包含：

- 員工身分驗證。
- Session 登入狀態管理。
- CSRF 防護。
- 資料異動請求使用 CSRF Token。
- 密碼處理。
- 後端 API 存取保護。

---

## 8. Testing｜測試

Automated tests are designed to use an isolated H2 test database rather than the development MySQL database.

自動化測試使用獨立的 H2 測試資料庫，不應直接操作開發環境的 MySQL 資料庫。

The test suite covers application services, controllers, and important business workflows.

測試範圍包含服務層、控制器及重要商業流程。

### Important Test Scenarios｜重要測試情境

- Order creation.
- Order and order item processing.
- Payment processing.
- Duplicate payment prevention.
- Payment failure and rollback behavior.
- Unpaid bill handling.
- Dining session and table status transitions.

- 建立訂單。
- 訂單及訂單明細處理。
- 付款流程。
- 防止重複付款。
- 付款失敗與交易回滾。
- 未付款帳單處理。
- 用餐時段及桌位狀態變更。

### Run Tests｜執行測試

Windows PowerShell:

```powershell
.\mvnw.cmd test
```

macOS / Linux:

```bash
./mvnw test
```

The latest test run confirmed on December 4, 2026 completed with:

```text
BUILD SUCCESS
```

最新一次於 2026 年 12 月 4 日確認的測試執行結果為 `BUILD SUCCESS`。

The exact test count should be confirmed from the corresponding Maven test output.

實際測試數量請以該次 Maven 測試輸出為準。

---

## 9. Run Locally｜本機執行方式

### Prerequisites｜環境需求

- Java 17
- MySQL
- Maven Wrapper
- Git

### Step 1. Clone the Repository｜下載專案

```bash
git clone <YOUR_GITHUB_REPOSITORY_URL>
cd restaurant_management_system
```

Replace `<YOUR_GITHUB_REPOSITORY_URL>` with the actual GitHub repository URL.

請將 `<YOUR_GITHUB_REPOSITORY_URL>` 替換成實際的 GitHub 專案網址。

### Step 2. Create the Database｜建立資料庫

Create a MySQL database:

```sql
CREATE DATABASE restaurant_management_system;
```

建立 MySQL 資料庫：

```sql
CREATE DATABASE restaurant_management_system;
```

### Step 3. Configure Environment Properties｜設定環境變數

Copy the example development configuration:

```powershell
Copy-Item application-dev.example.properties application-dev.properties
```

If the example configuration is located inside the project resources directory, use its actual project path.

如果範例設定檔位於專案的 resources 目錄，請依照實際路徑複製。

Set the database environment variables:

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="YOUR_MYSQL_PASSWORD"
```

請設定自己的 MySQL 帳號與密碼。

Do not commit `application-dev.properties`, database passwords, or other secrets to GitHub.

請勿將 `application-dev.properties`、資料庫密碼或其他機密資訊提交至 GitHub。

### Step 4. Start the Application｜啟動專案

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

The application will start on the default Spring Boot port unless the configuration specifies another port.

若沒有另外修改設定，Spring Boot 預設會使用 8080 Port。

### Step 5. Open the Application｜開啟系統

Open the login page:

[http://localhost:8080/login.html](http://localhost:8080/login.html)

請在瀏覽器開啟登入頁面。

A valid employee account is required to access protected management pages.

進入受保護的管理頁面前，需要使用有效的員工帳號登入。

If the development configuration uses `APP_EMPLOYEE_INITIAL_PASSWORD` to initialize an employee password, follow the project's existing development setup instructions. Do not use production credentials in a local environment.

如果開發設定使用 `APP_EMPLOYEE_INITIAL_PASSWORD` 初始化員工密碼，請依照專案現有的開發環境設定方式操作。請勿在本機環境使用正式環境的帳號密碼。

---

## 10. Project Structure｜專案結構

The project follows a standard Spring Boot application structure.

本專案採用標準 Spring Boot 專案結構。

```text
restaurant_management_system/
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/example/demo/
│   │   │       ├── controller/
│   │   │       ├── service/
│   │   │       ├── repository/
│   │   │       ├── entity/
│   │   │       ├── dto/
│   │   │       ├── exception/
│   │   │       └── config/
│   │   │
│   │   └── resources/
│   │       ├── static/
│   │       │   ├── css/
│   │       │   ├── js/
│   │       │   ├── index.html
│   │       │   ├── menu.html
│   │       │   ├── tables.html
│   │       │   ├── orders.html
│   │       │   └── payments.html
│   │       │
│   │       └── application.properties
│   │
│   └── test/
│       └── java/
│
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

This is a high-level overview. Actual package and file names may differ depending on the current project structure.

以上為專案結構示意，實際套件及檔案名稱請以目前 GitHub 專案內容為準。

---

## 11. Development Notes｜開發注意事項

- The project is intended for portfolio demonstration and learning purposes.
- MySQL is used as the development database.
- H2 is used for isolated automated testing.
- Database credentials must be configured through environment variables or local configuration.
- No external payment gateway is integrated.
- Payment processing represents an internal restaurant management workflow.

- 本專案主要用於作品集展示與技術學習。
- 開發資料庫使用 MySQL。
- 自動化測試使用獨立的 H2 資料庫。
- 資料庫帳密應透過環境變數或本機設定檔管理。
- 本專案未串接外部金流服務。
- 付款功能主要模擬餐廳內部的付款管理流程。

---

## 12. Author｜作者

**Portfolio Project — Junior Java Backend Engineer**

**餐廳管理系統｜Java 後端工程師作品集**

Built with Java, Spring Boot, Spring Security, Spring Data JPA, MySQL, and JavaScript.

使用 Java、Spring Boot、Spring Security、Spring Data JPA、MySQL 與 JavaScript 開發。
