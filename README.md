# Restaurant Management System

Java 17 與 Spring Boot 餐廳管理系統作品集，聚焦餐廳日常營運、後端商業邏輯與前後端整合，適合作為 Junior Java Backend Engineer 作品展示。

## 1. 專案概覽與功能

系統涵蓋六類核心功能：

- **員工登入與安全性**：Spring Security、Session 登入與 CSRF 防護。
- **餐點管理**：新增、查看、修改、啟用或停用餐點。
- **桌位與用餐時段**：查看桌位狀態、管理用餐時段，結帳後釋放桌位。
- **訂單管理**：建立訂單、管理餐點數量及狀態、計算金額。
- **付款管理**：登記付款、防止重複付款，完成結帳流程。
- **未付款帳單**：記錄顧客離席未付款情況，並支援後續補登付款。

另提供營運儀表板，方便進入主要管理頁面。主要流程：員工登入 → 開始用餐 → 建立及處理訂單 → 完成付款或記錄未付款帳單 → 結束用餐並釋放桌位。

## 2. 技術堆疊

| 類別 | 技術 |
|---|---|
| 語言與框架 | Java 17、Spring Boot 4.1.1 |
| Web 與安全性 | Spring MVC、Spring Security |
| 資料存取 | Spring Data JPA、Hibernate、MySQL |
| 前端 | HTML5、CSS3、原生 JavaScript |
| 驗證與測試 | Bean Validation、JUnit 5、Mockito、H2 |
| 建置 | Maven Wrapper |

## 3. 技術實作

- 以 **OOP** 與 **Layered Architecture** 分離 API、商業邏輯及資料存取。
- 透過 **RESTful API** 與 DTO 處理 HTTP 請求及回應。
- 使用 **Spring Data JPA** 管理 Entity、查詢與 MySQL 資料持久化。
- 以 **Spring Security** 保護登入狀態及異動請求，並使用 CSRF 防護。
- 透過 **Exception Handling** 回應錯誤，並以 **Transaction Management** 維護多步驟資料操作的一致性。
- 使用 **JUnit 5、Mockito、H2** 測試服務、控制器及核心業務流程。

架構：`Browser (HTML/CSS/JavaScript) → Security → Controller → Service → Repository (JPA) → MySQL`
自動化測試使用隔離的 H2 資料庫。

## 4. 本機執行

需求：Java 17、MySQL、Git。以下命令請在 Windows PowerShell 執行。

1. 複製專案並進入專案目錄：

```powershell
git clone https://github.com/yenyu0415-sys/restaurant_management_system.git
Set-Location restaurant_management_system
```

2. 在 MySQL 建立開發資料庫：

```sql
CREATE DATABASE restaurant_management_system;
```

3. 在專案根目錄複製開發設定範本：

```powershell
Copy-Item src/main/resources/application-dev.example.properties src/main/resources/application-dev.properties
```

4. 在目前的 PowerShell 視窗設定本機 MySQL 帳號與密碼：

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
```

將 `YOUR_MYSQL_PASSWORD` 替換成你本機 MySQL 的實際密碼。這些環境變數只適用於目前的 PowerShell 工作階段；開啟新視窗後需重新設定。請勿將真實密碼或 `application-dev.properties` 提交至 GitHub。

5. 啟動應用程式：

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

登入頁面：[http://localhost:8080/login.html](http://localhost:8080/login.html)

## 5. 測試

開發環境使用 MySQL；自動化測試使用隔離的 H2 資料庫，避免測試操作開發資料。測試涵蓋服務與控制器、訂單及明細、付款與重複付款防護、付款失敗回滾、未付款帳單，以及用餐時段與桌位狀態轉換。

Windows PowerShell 執行完整測試：

```powershell
.\mvnw.cmd test
```
