# 後端架構｜Backend Architecture

本文件依目前專案的 Controller、Service、Repository、Entity 與 Security 設定整理，說明餐廳管理系統的主要後端架構、業務邏輯及資料流程。

## 架構分層｜Layered Architecture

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

- **Controller**：接收 HTTP 請求並呼叫對應的 Service，例如 `OrderController`、`PaymentController`、`DiningSessionController`。
- **Service**：集中處理業務驗證與多步驟操作，例如 `OrderService`、`PaymentService`、`DiningSessionService`、`UnpaidBillService`。
- **Repository**：使用 Spring Data JPA 存取 Entity，透過查詢方法處理資料查詢及相關資料存取。
- **DTO**：用於部分請求與回應資料，例如建立訂單請求及訂單、付款回應。

## 主要業務流程｜Business Workflow

```text
員工登入
  → 開始用餐時段並占用桌位
  → 建立訂單、追加或調整餐點
  → 完成備餐
  → 收取付款，或建立未付款帳單
  → 完成用餐時段並釋放桌位
```

`DiningSessionService` 負責開始與結束用餐時段。結束時會檢查未完成訂單；若仍有應收金額，必須已有完成付款的紀錄，才能完成用餐時段並將桌位設為 `AVAILABLE`。空時段或總額為零的時段可直接結束。

`PaymentService` 依用餐時段計算應付金額，排除已取消訂單，並阻止重複付款及未完成訂單付款。付款方式目前接受 `CASH`、`CARD`、`MOBILE_PAY` 等值；本專案未據此宣稱已串接外部金流服務。

`UnpaidBillService` 可為符合條件的用餐時段建立未付款帳單，並在建立時完成該時段、釋放桌位；之後可將帳單狀態更新為已付款。

## 身分驗證與安全｜Authentication & Security

`SecurityConfig` 使用 Spring Security 表單登入及 Session，並設定 Cookie CSRF Token。

登入頁面及靜態資源可公開存取，其餘需要保護的請求須通過身分驗證。

員工密碼透過專案既有的 `PasswordEncoder` 處理。

## 交易與例外處理｜Transaction & Exception Handling

訂單、付款、用餐時段及未付款帳單等相關多步驟資料操作，依實際服務方法使用 `@Transactional` 管理交易範圍，以維持相關資料操作的一致性。

Controller／Service 負責檢查業務狀態、資源是否存在及輸入資料；`GlobalExceptionHandler` 則統一處理專案中指定的業務例外及資源錯誤。

## 相關程式位置｜Source Code Structure

- Controller：`src/main/java/com/example/demo/controller/`
- Service：`src/main/java/com/example/demo/service/`
- Repository：`src/main/java/com/example/demo/repository/`
- Entity 與狀態列舉：`src/main/java/com/example/demo/entity/`
- DTO：`src/main/java/com/example/demo/dto/`
- Security 與環境設定：`src/main/java/com/example/demo/config/`