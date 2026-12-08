# 後端架構

本文件依目前專案的 Controller、Service、Repository、Entity 與 Security 設定整理，描述餐廳管理系統的主要後端邊界與資料流程。

## 架構分層

```text
Browser (HTML / CSS / JavaScript)
        │ HTTP / REST
        ▼
Spring Security (登入、Session、CSRF)
        ▼
Controller → Service → Repository
                         │
                         ▼
                 Spring Data JPA / Hibernate
                         ▼
                       MySQL
```

- **Controller** 接收 HTTP 請求並呼叫對應的 Service，例如 `OrderController`、`PaymentController`、`DiningSessionController`。
- **Service** 集中處理業務驗證與多步驟操作，例如 `OrderService`、`PaymentService`、`DiningSessionService`、`UnpaidBillService`。
- **Repository** 使用 Spring Data JPA 存取 Entity；總額計算及狀態查詢由對應 Repository 查詢方法處理。
- **DTO** 用於部分請求與回應邊界，例如建立訂單請求及訂單、付款回應。

## 主要業務流程

```text
員工登入
  → 開始用餐時段並占用桌位
  → 建立訂單、追加或調整餐點
  → 完成備餐
  → 收取付款，或建立未付款帳單
  → 完成用餐時段並釋放桌位
```

`DiningSessionService` 負責開始與結束用餐時段。結束時會檢查未完成訂單；若有應收金額，必須已有完成付款，之後才會完成時段並將桌位設為 `AVAILABLE`。空時段或總額為零的時段可直接結束。

`PaymentService` 依用餐時段計算應付金額，排除已取消訂單，並阻止重複付款及未完成訂單付款。付款方法目前由系統接受 `CASH`、`CARD`、`MOBILE_PAY` 等值；本專案未據此宣稱已串接外部金流服務。

`UnpaidBillService` 可為符合條件的用餐時段建立未付款帳單，並在建立時完成該時段、釋放桌位；之後可將帳單狀態更新為已付款。

## 身分驗證與安全

`SecurityConfig` 使用 Spring Security 表單登入及 Session，並設定 Cookie CSRF Token。登入頁及靜態資源可公開存取，其餘請求需要通過驗證。員工密碼透過專案既有的 `PasswordEncoder` 處理。

## 交易與例外處理

訂單、付款、用餐時段及未付款帳單的多步驟寫入服務使用 `@Transactional`，使相關資料操作在交易範圍內執行。Controller／Service 對無效狀態、缺少資源及錯誤輸入進行檢查；全域錯誤回應由 `GlobalExceptionHandler` 處理。

## 相關程式位置

- Controller：`src/main/java/com/example/demo/controller/`
- Service：`src/main/java/com/example/demo/service/`
- Repository：`src/main/java/com/example/demo/repository/`
- Entity 與狀態列舉：`src/main/java/com/example/demo/entity/`
- DTO：`src/main/java/com/example/demo/dto/`
- Security 與環境設定：`src/main/java/com/example/demo/config/`
