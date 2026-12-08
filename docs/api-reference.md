# API 參考文件

本文件依目前 Spring MVC Controller、DTO、Entity、Security 設定及全域例外處理器整理。Base URL 使用 `http://localhost:8080`。未特別標示時，成功回應為 Controller 未指定狀態碼時的預設 **200 OK**；本文不代表已對執行中的伺服器逐項呼叫驗證。

## 共通驗證、Session 與 CSRF

- 使用 Spring Security 表單登入及 Session Cookie。登入表單以 `POST /login` 傳送 `employeeId` 與 `password`；成功導向 `/index.html`，失敗導向 `/login.html?error=true`。登出使用 `POST /logout`，成功導向 `/login.html?logout=true`，並使 Session 失效及刪除 `JSESSIONID`、`XSRF-TOKEN` Cookie。
- `/login.html`、`/csrf`、`/css/**`、`/js/**`、`/favicon.ico`、`/error`、`/login`、`/logout` 設為公開；其餘路徑需要已驗證的使用者。專案未設定角色層級的 endpoint 規則。
- CSRF 未停用。所有 `POST`、`PUT`、`PATCH`、`DELETE` 請求（包含登入與登出）需送出 CSRF Token；`GET` 不需 Token。先呼叫 `GET /csrf`，取得 JSON 的 `token` 欄位，並將同一 token 以 `X-XSRF-TOKEN` header 傳回。Cookie Repository 使用可由前端讀取的 `XSRF-TOKEN` Cookie。
- 未登入請求由表單登入機制導向登入頁；程式未設定專用 REST `401` JSON entry point。實際瀏覽器/XHR 的重導呈現會受請求情境影響，不能當成固定 JSON 錯誤格式。
- `GlobalExceptionHandler` 將 `IllegalArgumentException` 映射為 **400**、`ResourceNotFoundException` 映射為 **404**、`InvalidMenuStateException` 映射為 **409**；本文列出的錯誤碼只表示這些例外實際發生時的映射，不推定每個 endpoint 都會丟出每一種例外。這些 handler 回傳純文字訊息。Bean Validation 與 Spring Security 錯誤沒有由此 handler 定義統一 JSON 格式；CSRF 拒絕通常為 **403**，但錯誤本文及格式未由專案自訂。

## 欄位與回應範例

以下例子使用虛構識別值，欄位依 DTO/Entity getter 確認。Entity 型別 endpoint 直接回傳 Entity，而不是專用 DTO；關聯欄位會序列化為巢狀物件。Lazy relation 的執行期序列化細節未在本次靜態檢查中執行確認。`Employee.password` 標註 `@JsonIgnore`，不應出現在 JSON。

### Request DTO

`POST /orders` 的 `CreateOrderRequest`（Controller 會以登入者名稱覆寫 `employeeId`）：

```json
{
  "sessionId": 21,
  "employeeId": 7,
  "items": [
    { "menuId": 3, "quantity": 2 }
  ]
}
```

`sessionId`、`employeeId`、每個 item 的 `menuId`、`quantity` 必須非空且為正數；`items` 不可為空。新增訂單明細同樣使用 `{ "menuId": 3, "quantity": 2 }`；修改數量使用 `{ "quantity": 3 }`。DTO 驗證失敗時的 framework error body 未由專案統一格式化。

`PATCH /employees/me/password` 的 `ChangePasswordRequest`：

```json
{ "currentPassword": "目前密碼", "newPassword": "新密碼" }
```

該 DTO 未宣告 Bean Validation 限制；密碼規則由 Service 處理。

### Response DTO

`OrderResponse`（訂單查詢）：

```json
{
  "orderId": 41,
  "sessionId": 21,
  "employeeId": 7,
  "orderTime": "2026-12-08T12:30:00",
  "status": "PENDING",
  "items": [
    {
      "orderItemId": 52,
      "menuName": "Beef Noodle",
      "quantity": 2,
      "cancelledQuantity": 0,
      "remainingQuantity": 2,
      "unitPrice": 400.00,
      "subtotal": 800.00
    }
  ],
  "totalAmount": 800.00
}
```

`PaymentResponse`（付款列表）：

```json
{
  "paymentId": 12,
  "sessionId": 21,
  "amount": 800.00,
  "paymentMethod": "CASH",
  "paymentStatus": "COMPLETED",
  "paidAt": "2026-12-08T12:35:00"
}
```

### Entity response 範例

以下欄位名稱依 Entity 的 JavaBean getter；列表 endpoint 回傳對應範例的 JSON 陣列。範例只使用 Entity 可確認的欄位。關聯 Entity 的 JSON 遞迴/Lazy proxy 執行期細節未經實際 HTTP 呼叫確認。

**Menu Entity**（Menu API）：

```json
{ "id": 3, "menuName": "Beef Noodle", "price": 400, "category": "Noodle", "active": true }
```

**DiningTable Entity**：

```json
{ "tableId": 2, "tableNumber": "T01", "capacity": 2, "status": "OCCUPIED" }
```

**DiningSession Entity**：

```json
{ "sessionId": 21, "tableId": 2, "guestCount": 2, "startedAt": "2026-12-08T12:00:00", "endedAt": null, "status": "ACTIVE" }
```

**Order Entity**（建立、狀態更新、取消）：

```json
{
  "orderId": 41,
  "orderTime": "2026-12-08T12:30:00",
  "status": "PENDING",
  "diningSession": { "sessionId": 21, "tableId": 2, "guestCount": 2, "startedAt": "2026-12-08T12:00:00", "endedAt": null, "status": "ACTIVE" },
  "employee": { "employeeId": 7, "employeeName": "Demo Staff", "username": "demo.staff", "role": "STAFF", "active": true, "createdAt": "2026-12-01T10:00:00" }
}
```

`Employee.password` 由 `@JsonIgnore` 排除。以下是其餘 Entity 回應範例；關聯物件照 Entity 屬性展開，範例不代表已用執行中的 Jackson/Hibernate proxy 驗證完整輸出：

**OrderItem Entity**：

```json
{
  "orderItemId": 52,
  "order": {
    "orderId": 41,
    "orderTime": "2026-12-08T12:30:00",
    "status": "PENDING",
    "diningSession": { "sessionId": 21, "tableId": 2, "guestCount": 2, "startedAt": "2026-12-08T12:00:00", "endedAt": null, "status": "ACTIVE" },
    "employee": { "employeeId": 7, "employeeName": "Demo Staff", "username": "demo.staff", "role": "STAFF", "active": true, "createdAt": "2026-12-01T10:00:00" }
  },
  "menu": { "id": 3, "menuName": "Beef Noodle", "price": 400, "category": "Noodle", "active": true },
  "quantity": 2,
  "cancelledQuantity": 0,
  "remainingQuantity": 2,
  "unitPrice": 400.00
}
```

**Payment Entity**：

```json
{
  "paymentId": 12,
  "diningSession": { "sessionId": 21, "tableId": 2, "guestCount": 2, "startedAt": "2026-12-08T12:00:00", "endedAt": null, "status": "ACTIVE" },
  "amount": 800.00,
  "paymentMethod": "CASH",
  "paymentStatus": "COMPLETED",
  "paidAt": "2026-12-08T12:35:00"
}
```

**UnpaidBill Entity**：

```json
{
  "billId": 8,
  "diningSession": { "sessionId": 21, "tableId": 2, "guestCount": 2, "startedAt": "2026-12-08T12:00:00", "endedAt": "2026-12-08T12:35:00", "status": "COMPLETED" },
  "amount": 800.00,
  "status": "UNPAID",
  "paymentMethod": null,
  "createdAt": "2026-12-08T12:35:00",
  "paidAt": null
}
```

**Fruit Entity**：`{"id": 1, "name": "Apple", "price": 20, "color": "red"}`。Stock API 的回應包含 `Stock`（`id`、`name`、`price`）或 repository 建立的 `Map`；Map 的 key/value 只能由 Controller/DTO 無法確認，因此不捏造範例欄位。

## 核心業務 API

### 1. Employee

| Method | Endpoint | 功能與參數 | Request | Response / 成功狀態 | Authentication / CSRF |
|---|---|---|---|---|---|
| GET | `/employees/me` | 查詢登入員工 ID | 無 | `{"employeeId":7}`；200 | 需要 / 不需要 |
| PATCH | `/employees/me/password` | 變更目前登入員工密碼 | 上方 `ChangePasswordRequest` | 純文字 `Password changed successfully`；200 | 需要 / 需要 |

此 Controller 沒有建立、列出或管理員工的 API。密碼錯誤及密碼規則錯誤透過 `IllegalArgumentException` 回傳 400 純文字。

### 2. Menu

Menu Entity 欄位：`id`、`menuName`、`price`、`category`、`active`。新增與更新使用 JSON Entity；更新 Controller 只取用 `menuName`、`price`、`category`。

| Method | Endpoint | 功能與參數 | Request | Response / 成功狀態 |
|---|---|---|---|---|
| POST | `/menus` | 新增餐點 | Menu JSON，例如 `{"menuName":"Beef Noodle","price":400,"category":"Noodle","active":true}` | Menu Entity 範例；200 |
| GET | `/menus` | 查詢所有餐點 | 無 | Menu Entity 範例陣列；200 |
| GET | `/menus/{id}` | 單筆查詢；Path `id: Long` | 無 | Menu Entity 範例；200 |
| GET | `/menus/active` | 查詢供應中的餐點 | 無 | Menu Entity 範例陣列；200 |
| PUT | `/menus/{id}` | 更新餐點名稱、價格、分類；Path `id: Long` | Menu JSON | Menu Entity 範例；200 |
| DELETE | `/menus/{id}` | 停售（依 Controller 註解，不是永久刪除） | 無 | 無回應內容；預設 200 |
| PATCH | `/menus/{id}/activate` | 恢復供應；Path `id: Long` | 無 | Menu Entity；200 |
| DELETE | `/menus/{id}/permanent` | 永久刪除（Controller 註解指出須無訂單紀錄） | 無 | 無回應內容；預設 200 |

以上全部需要登入；`POST`、`PUT`、`DELETE`、`PATCH` 需要 CSRF。`InvalidMenuStateException` 為 409；資源不存在及其他業務例外依共通例外映射。Menu JSON 欄位沒有 Controller 層 `@Valid` 驗證。

### 3. Dining Table

回應為 DiningTable Entity：`tableId`、`tableNumber`、`capacity`、`status`。

| Method | Endpoint | 功能與參數 | Request | Response / 成功狀態 |
|---|---|---|---|---|
| GET | `/dining-tables` | 查詢全部桌位 | 無 | DiningTable Entity 範例陣列；200 |
| GET | `/dining-tables/{id}` | 查詢單一桌位；Path `id: Long` | 無 | DiningTable Entity 範例；200 |

全部需要登入，不需要 CSRF。此 Controller 沒有建立、更新或刪除桌位 endpoint。找不到資源時是否回 404，取決於 Service 實際丟出的例外；共通處理器只對 `ResourceNotFoundException` 保證 404。

### 4. Dining Session

回應為 DiningSession Entity：`sessionId`、`tableId`、`guestCount`、`startedAt`、`endedAt`、`status`。

| Method | Endpoint | 功能與參數 | Request | Response / 成功狀態 |
|---|---|---|---|---|
| GET | `/dining-sessions` | 查詢全部用餐時段 | 無 | DiningSession Entity 範例陣列；200 |
| GET | `/dining-sessions/{id}` | 單筆查詢；Path `id: Long` | 無 | DiningSession Entity 範例；200 |
| GET | `/dining-sessions/active/table/{tableId}` | 查桌位目前的 ACTIVE 時段；Path `tableId: Long` | 無 | DiningSession Entity 範例；200 |
| POST | `/dining-sessions/start/{tableId}?guestCount=2` | 開始用餐；Path `tableId: Long`；`guestCount` 預設 1 | 無 JSON | DiningSession Entity 範例；200 |
| PATCH | `/dining-sessions/{id}/end` | 結束用餐時段；Path `id: Long` | 無 | DiningSession Entity 範例；200 |

全部需要登入；只有 GET 不需 CSRF，POST/PATCH 需要 CSRF。Service 的 `IllegalArgumentException` 會回 400 純文字。Controller 未宣告 `guestCount` 的 Bean Validation 規則。

### 5. Order

訂單查詢回傳 `OrderResponse`（見上方 DTO 範例）；建立、狀態更新、取消及刪除則使用 Order Entity 或空回應。

| Method | Endpoint | 功能與參數 | Request | Response / 成功狀態 |
|---|---|---|---|---|
| GET | `/orders` | 查詢全部訂單 | 無 | `OrderResponse[]` 範例；200 |
| GET | `/orders/{id}` | 單筆查詢；Path `id: Long` | 無 | `OrderResponse` 範例；200 |
| POST | `/orders` | 建立訂單 | `CreateOrderRequest`；登入者 ID 覆寫 body 的 `employeeId` | Order Entity 範例；200 |
| PATCH | `/orders/{id}/status?status=PREPARING` | 更新狀態；Path `id: Long`，Query `status: OrderStatus`（`PENDING`、`PREPARING`、`COMPLETED`、`CANCELLED`） | 無 JSON | Order Entity 範例；200 |
| PATCH | `/orders/{id}/cancel` | 取消訂單；Path `id: Long` | 無 | Order Entity 範例；200 |
| GET | `/orders/session/{sessionId}` | 查詢時段訂單；Path `sessionId: Long` | 無 | `OrderResponse[]` 範例；200 |
| DELETE | `/orders/{id}` | 刪除訂單；Path `id: Long` | 無 | 無回應內容；預設 200 |

全部需要登入；POST/PATCH/DELETE 需要 CSRF。請求驗證與業務錯誤依共通說明。建立回應是 Order Entity，查詢回應則是 OrderResponse DTO，兩者 JSON 結構不同。

### 6. Order Item

| Method | Endpoint | 功能與參數 | Request | Response / 成功狀態 |
|---|---|---|---|---|
| POST | `/orders/{id}/items` | 對訂單追加餐點；Path `id: Long` | `{ "menuId": 3, "quantity": 2 }` | OrderItem Entity schema 範例；200 |
| PATCH | `/orders/{id}/items/{orderItemId}` | 設定明細數量；兩個 Path 皆為 `Long` | `{ "quantity": 3 }` | OrderItem Entity schema 範例；200 |
| PATCH | `/orders/items/{orderItemId}/cancel?quantity=1` | 取消明細數量；Path `orderItemId: Long`，Query `quantity: Integer` | 無 JSON | OrderItem Entity schema 範例；200 |
| GET | `/order-items` | 查詢全部明細 | 無 | OrderItem Entity schema 範例陣列；200 |
| GET | `/order-items/{id}` | 單筆查詢；Path `id: Long` | 無 | OrderItem Entity schema 範例；200 |
| DELETE | `/order-items/{id}` | 刪除明細；Path `id: Long` | 無 | 無回應內容；預設 200 |

Entity 的已確認屬性為 `orderItemId`、`order`、`menu`、`quantity`、`cancelledQuantity`、`remainingQuantity`、`unitPrice`。其中關聯欄位為巢狀 Entity；實際 Lazy proxy JSON 表示未經執行確認。`POST/PATCH/DELETE` 需要登入及 CSRF；追加及數量更新 DTO 對必填欄位執行正數驗證。`/order-items` 沒有 POST endpoint。

### 7. Payment

| Method | Endpoint | 功能與參數 | Request | Response / 成功狀態 |
|---|---|---|---|---|
| GET | `/payments` | 查詢付款紀錄 | 無 | `PaymentResponse[]` 範例；200 |
| POST | `/payments?sessionId=21&paymentMethod=CASH` | 建立付款；Query `sessionId: Long`、`paymentMethod: String` | 無 JSON | Payment Entity schema 範例；200 |

全部需要登入；POST 需要 CSRF。GET 的 DTO 欄位為 `paymentId`、`sessionId`、`amount`、`paymentMethod`、`paymentStatus`、`paidAt`。POST 回傳 Payment Entity，其關聯欄位是 `diningSession`，因此與列表 DTO 不同。付款業務錯誤依共通 `IllegalArgumentException` 映射回 400；其他錯誤只有在符合已註冊例外型別時才可確認狀態。

### 8. Unpaid Bill

| Method | Endpoint | 功能與參數 | Request | Response / 成功狀態 |
|---|---|---|---|---|
| GET | `/unpaid-bills` | 查詢未付款帳單 | 無 | UnpaidBill Entity schema 範例陣列；200 |
| POST | `/unpaid-bills?sessionId=21` | 由用餐時段建立未付款帳單；Query `sessionId: Long` | 無 JSON | UnpaidBill Entity schema 範例；200 |
| PATCH | `/unpaid-bills/{billId}/pay?paymentMethod=CASH` | 登記帳單收款；Path `billId: Long`、Query `paymentMethod: String` | 無 JSON | UnpaidBill Entity schema 範例；200 |

Entity 屬性為 `billId`、`diningSession`、`amount`、`status`、`paymentMethod`、`createdAt`、`paidAt`。全部需要登入；POST/PATCH 需要 CSRF。Service 拋出的 `IllegalArgumentException` 依共通映射回 400。

## 輔助 API（非核心八項）

`DashboardResponse` 範例：`{"totalTables":4,"activeOrders":2,"todayPayments":800.00}`。

| Method | Endpoint | Request / Response | Authentication / CSRF |
|---|---|---|---|
| GET | `/csrf` | 無 request；回 `{ "token": "..." }` | 公開 / 不需要 |
| GET | `/dashboard/summary` | 回 `DashboardResponse`: `totalTables`、`activeOrders`、`todayPayments` | 需要 / 不需要 |
| POST/GET | `/fruits` | POST 接受 Fruit Entity `{ "name": "Apple", "price": 20, "color": "red" }`；GET 回 Entity 陣列 | 需要 / POST 需要 |
| GET/PUT/DELETE | `/fruits/{id}` | Path `id: Long`；GET/PUT 回 Fruit Entity（PUT body 為 Fruit），DELETE 無回應內容 | 需要 / PUT、DELETE 需要 |
| GET | `/stock`, `/stock/{id}` | 回 Map 或 Stock（`id`、`name`、`price`）；Path `id: String` | 需要 / 不需要 |
| POST/DELETE | `/stock` | 接受 Stock JSON `{ "id": "A1", "name": "Snack", "price": 10.0 }`；分別回 Map 或純文字 | 需要 / 需要 |

Fruit/Stock 為專案中實際存在的 Controller 路由；其是否屬於目前作品集主要操作流程，不由此 API 文件推定。Stock 路由位於 `com.example.demo.test` package，但依目前註解型別仍是 Spring Controller。

## 未能僅由程式碼確認的項目

- 實際執行環境對 Entity 關聯 Lazy proxy 的 JSON 呈現，以及每個 endpoint 的完整 HTTP response body；範例只列出原始 DTO/Entity 可確認的欄位。
- 專案未為每個 endpoint 指定獨立 `@ResponseStatus`；資料庫約束例外、JSON 解析錯誤及其他未列入 `GlobalExceptionHandler` 的例外，其實際 HTTP body/status 需以執行時設定確認。
- 各業務錯誤對應到哪些個別 endpoint，需依 Service 分支及輸入資料而定；本文件不把共通 handler 映射誤寫成每個 endpoint 必然會回傳的狀態。
