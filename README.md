# Restaurant Management System

Java 17 與 Spring Boot 餐廳管理系統作品集，聚焦餐廳日常營運、後端商業邏輯與前後端整合，適合作為 Junior Java Backend Engineer 作品展示。

## 1. 專案概覽與功能

本系統模擬餐廳日常營運流程，涵蓋六項核心功能：

- **員工登入與安全性**：使用 Spring Security 實作 Session 登入、身分驗證及 CSRF 防護。
- **餐點管理**：支援餐點新增、查詢、修改、啟用、停用及永久刪除。
- **桌位與用餐時段**：管理桌位狀態及用餐時段，付款後由員工確認結束用餐並釋放桌位。
- **訂單管理**：建立訂單、追加餐點、修改數量、取消餐點及管理訂單狀態。
- **付款管理**：計算應付金額、登記付款及防止重複付款。
- **未付款帳單**：記錄顧客離席但尚未付款的情況，並支援後續補登付款。

另提供營運儀表板，方便員工進入主要管理頁面。

**主要營運流程：**

員工登入 → 開始用餐 → 建立及處理訂單 → 完成付款或記錄未付款帳單 → 確認結束用餐 → 釋放桌位。

## 2. 技術堆疊

| 類別 | 技術 |
|---|---|
| 語言與框架 | Java 17、Spring Boot 4.1.1 |
| Web 與安全性 | Spring MVC、Spring Security |
| 資料存取 | Spring Data JPA、Hibernate、MySQL |
| 前端 | HTML5、CSS3、Vanilla JavaScript |
| 資料驗證 | Jakarta Bean Validation |
| 測試 | JUnit 5、Mockito、H2 |
| 建置工具 | Maven Wrapper |

## 3. 技術實作

- **OOP 與 Layered Architecture**：使用物件導向設計及分層架構，分離 API、商業邏輯與資料存取。
- **RESTful API 與 DTO**：透過 RESTful API 處理 HTTP 請求，並依據功能需求使用 DTO 封裝資料。
- **Spring Data JPA**：管理 Entity、資料查詢及 MySQL 資料持久化。
- **Spring Security**：保護登入狀態及異動請求，並實作 CSRF 防護。
- **Exception Handling**：統一處理資源查找錯誤及業務驗證失敗。
- **Transaction Management**：使用 `@Transactional` 維護多步驟資料操作的一致性。
- **Automated Testing**：使用 JUnit 5、Mockito 與 H2 測試服務、控制器及核心業務流程。

**系統架構：**

`Browser (HTML/CSS/JavaScript) → Spring Security → Controller → Service → Repository (Spring Data JPA) → MySQL`

自動化測試使用隔離的 H2 資料庫，與 MySQL 開發環境分離。

## 4. 本機執行

**環境需求：** Java 17、MySQL、Git。以下命令適用於 Windows PowerShell。

**1. 複製專案並進入目錄**

```powershell
git clone https://github.com/yenyu0415-sys/restaurant_management_system.git
Set-Location restaurant_management_system
```

**2. 建立 MySQL 開發資料庫**

```sql
CREATE DATABASE restaurant_management_system;
```

**3. 複製開發設定範本**

```powershell
Copy-Item src/main/resources/application-dev.example.properties src/main/resources/application-dev.properties
```

**4. 設定資料庫環境變數**

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
```

請將 `YOUR_MYSQL_PASSWORD` 替換成自己本機 MySQL 的實際密碼。環境變數僅適用於目前的 PowerShell 工作階段，開啟新視窗後需要重新設定。

請勿將真實資料庫密碼或 `application-dev.properties` 提交至 GitHub。

**5. 啟動應用程式**

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

登入頁面：[http://localhost:8080/login.html](http://localhost:8080/login.html)

## 5. 測試

開發環境使用 MySQL，自動化測試使用隔離的 H2 資料庫，避免測試操作影響開發資料。

測試涵蓋以下範圍：

- Service 與 Controller 測試
- 訂單及訂單明細管理
- 付款驗證與重複付款防護
- 付款失敗情境與資料狀態檢查
- 未付款帳單管理
- 用餐時段與桌位狀態轉換
- Spring Security 登入、Session 與 CSRF 驗證

**Windows PowerShell 執行完整測試：**

```powershell
.\mvnw.cmd test
```

**最近一次完整測試結果：**

- Tests run: 78
- Failures: 0
- Errors: 0
- Skipped: 0
- Build: SUCCESS