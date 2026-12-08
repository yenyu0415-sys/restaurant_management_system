# 資料庫 ERD 與關係說明｜Database ERD

以下為本專案 Demo Database ERD 圖片，用於展示 8 個核心營運資料表及其關聯。

圖中的實線代表資料庫 ERD 所示的關聯；虛線代表由應用程式使用 ID 管理、沒有資料庫 Foreign Key 約束的關係。

![Restaurant Management System Demo Database ERD](images/database-erd.png)

## 核心資料表｜Core Tables

| 資料表 | Entity | 用途與主要欄位 |
|---|---|---|
| `employees` | `Employee` | 員工帳號、姓名、角色及啟用狀態；`username` 唯一。密碼欄位不應公開。 |
| `menus` | `Menu` | 餐點名稱、價格、分類及供應狀態。 |
| `dining_tables` | `DiningTable` | 桌號、容量及桌位狀態；`table_number` 唯一。 |
| `dining_sessions` | `DiningSession` | 用餐時段、`table_id`、人數、開始／結束時間及狀態。 |
| `orders` | `Order` | 訂單時間與狀態，連結用餐時段及建立員工。 |
| `order_items` | `OrderItem` | 訂單餐點、數量、取消數量及建立訂單時保存的單價。 |
| `payments` | `Payment` | 用餐時段的付款金額、方式、狀態及付款時間；每個時段至多一筆付款。 |
| `unpaid_bills` | `UnpaidBill` | 未付款金額、帳單狀態及後續補登付款資訊；每個時段至多一筆帳單。 |

專案另有 `Fruit` Entity 對應 `fruit` 資料表；此資料表不屬於上圖的 8 個核心營運資料表。

## 資料庫 Foreign Key 關係｜Database Foreign Keys

依 ERD 與資料庫約束檢視結果，資料庫 Foreign Key 關係如下：

| 子表欄位 | 參照欄位 | 約束用途 |
|---|---|---|
| `orders.session_id` | `dining_sessions.session_id` | 訂單所屬用餐時段 |
| `orders.employee_id` | `employees.employee_id` | 建立訂單的員工 |
| `order_items.order_id` | `orders.order_id` | 訂單明細所屬訂單 |
| `order_items.menu_id` | `menus.menu_id` | 訂單明細對應餐點 |
| `payments.session_id` | `dining_sessions.session_id` | 付款所屬時段，並具唯一性 |
| `unpaid_bills.session_id` | `dining_sessions.session_id` | 帳單所屬時段，並具唯一性 |

## 應用程式管理的桌位關係｜Application-managed Relationship

`DiningSession` 以 `tableId` 儲存桌位 ID；Entity 中此欄位是一般 `Long`，沒有 `@ManyToOne` 或 `@JoinColumn` 關聯映射。

ERD 檢視也標示 `dining_sessions.table_id` 沒有資料庫 Foreign Key 約束。因此，這是由應用程式以 ID 管理的邏輯關係，不應描述成資料庫 Foreign Key。

`DiningSessionService` 會依 `tableId` 查找及更新桌位狀態。

上述關係說明來自 Entity 映射與提供的 Demo ERD／資料庫約束檢視。本文件為資料庫結構與關係的說明文件，不是資料庫遷移腳本，也不會建立或修改任何資料表或約束。