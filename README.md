# Restaurant Management System

### Java Backend Portfolio｜Junior Java Backend Engineer

**技術核心：Java 17 · Spring Boot · Spring Security · Spring Data JPA · MySQL**

---

# 01. 專案介紹｜Project Overview

## 專案目的與開發方向

本專案是一套以實際餐廳營運流程為基礎所開發的管理系統，主要目標是透過 Java 與 Spring Boot，將餐廳日常作業轉化為具備資料管理、業務邏輯及狀態控制的後端系統。

開發過程結合實際餐飲現場經驗，將員工操作、桌位管理、訂單處理、付款及未付款帳單等情境轉化為系統功能。

本專案著重於 **Backend 商業邏輯、資料庫關聯設計、交易一致性及前後端整合**，作為轉職 Junior Java Backend Engineer 的實作作品。

## 核心功能｜Core Features

| 功能模組 | 實作內容 |
|---|---|
| 員工登入 | Session 身分驗證、Spring Security、CSRF 防護 |
| 餐點管理 | 新增、查詢、修改、啟用、停用及刪除 |
| 桌位管理 | 桌位資料查詢及使用狀態管理 |
| 用餐時段 | 開始、結束用餐及桌位狀態轉換 |
| 訂單管理 | 建立訂單、追加餐點、修改數量及狀態管理 |
| 付款管理 | 金額計算、付款紀錄及重複付款防護 |
| 未付款帳單 | 保留未付款紀錄、釋放桌位及後續補登付款 |

## 系統主要營運流程

**員工登入 → 開始用餐 → 建立訂單 → 追加餐點 → 付款或記錄未付款帳單 → 結束用餐 → 釋放桌位**

### 特殊業務邏輯：未付款帳單

針對顧客離席但尚未付款的情境，設計獨立的未付款帳單管理流程：

- 將未付款紀錄移入未付款帳單。
- 保留原有未付款資料。
- 釋放桌位，讓下一組顧客可以使用。
- 營業結束時由員工確認及處理未付款紀錄。
- 避免未付款金額重複計入正常付款紀錄。

此設計結合實際餐廳營運需求，兼顧桌位使用效率與帳務資料管理。

---

# 02. 技術實作｜Technical Implementation

## 技術堆疊｜Technology Stack

| 技術分類 | 使用技術 |
|---|---|
| Programming Language | Java 17 |
| Backend Framework | Spring Boot 4.1.1 |
| Web Framework | Spring MVC |
| Security | Spring Security |
| ORM / Persistence | Spring Data JPA、Hibernate |
| Database | MySQL |
| Frontend | HTML5、CSS3、Vanilla JavaScript |
| Validation | Jakarta Bean Validation |
| Testing | JUnit 5、Mockito、H2 |
| Build Tool | Maven Wrapper |

## Backend 核心實作

**1. Object-Oriented Programming & Layered Architecture**

採用物件導向設計及分層架構，將 Controller、Service、Repository 的職責分離，提高程式碼的可讀性及維護性。

**2. RESTful API & DTO**

使用 RESTful API 處理前後端 HTTP 請求，透過 DTO 管理部分請求及回應資料，依不同 API 的需求設計回應結構。

**3. Spring Data JPA & MySQL**

使用 JPA 管理 Entity 與資料庫關聯，透過 Repository 執行資料查詢及持久化操作。

**4. Spring Security**

實作員工 Session 登入、身分驗證及 CSRF 防護，保護系統操作。

**5. Exception Handling & Validation**

使用 GlobalExceptionHandler 處理指定的業務例外及資源錯誤，並透過 Bean Validation 驗證部分 API 請求資料。

**6. Transaction Management**

使用 `@Transactional` 管理多步驟資料操作，維持訂單、付款及桌位狀態之間的資料一致性。

## 系統架構｜System Architecture

```text
Browser (HTML / CSS / JavaScript)
              |
              v
       Spring Security
              |
              v
Controller → Service → Repository
              |
              v
Spring Data JPA / Hibernate
              |
              v
            MySQL
```

核心 API 的端點、參數、範例與認證／CSRF 說明，請參考 [API 參考文件](docs/api-reference.md)。

## 自動化測試｜Automated Testing

開發環境使用 MySQL，自動化測試使用獨立的 H2 測試資料庫，將測試環境與開發環境分離，避免測試操作影響開發資料。

測試範圍包含：

- Service 與 Controller 測試
- 訂單及訂單明細管理
- 付款驗證與重複付款防護
- 未付款帳單管理
- 用餐時段與桌位狀態轉換
- Spring Security Session 與 CSRF 驗證

**既有 Surefire XML 報告彙總（21 份報告，非單次 Maven 執行）：**

| 測試項目 | 彙總結果 |
|---|---:|
| Tests | 88 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |

此彙總包含 3 個臨時測試；排除後為 85 次測試。詳細測試項目與畫面證據請參考 [測試證據文件](docs/test-evidence.md)。

---

# 03. 專案開發成果｜Project Highlights

透過本專案，實際應用 Java、Spring Boot、Spring Security、JPA、MySQL 等技術，完成從資料庫設計、API 開發、商業邏輯處理到前後端整合的實作流程。

開發過程中特別重視資料關聯、交易管理、例外處理及實際營運情境，將現場工作經驗轉化為系統需求與 Backend 程式實作。

**技術文件｜Technical Documentation**

- [Backend Architecture](docs/backend-architecture.md)
- [Database ERD](docs/database-erd.md)
- [API Reference](docs/api-reference.md)
- [Test Evidence](docs/test-evidence.md)

**GitHub Repository**

https://github.com/yenyu0415-sys/restaurant_management_system

**求職目標：Junior Java Backend Engineer**

Taipei, Taiwan