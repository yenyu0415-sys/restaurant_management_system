# 測試證據｜Test Evidence

本文件整理專案內保存的測試畫面，供作品集檢視及面試展示參考。下列結果來自各圖片所示的既有測試輸出，並非本次重新執行測試。

> 檔名順序依目前保存的圖片：01 為 Security、02 為訂單付款流程；檔名保持不變。

## 01 — Security 整合測試

- **測試名稱：** `SecurityIntegrationTest`
- **驗證目的：** 檢查員工登入、安全性限制與登出流程。
- **主要業務規則：** 正確密碼可登入；錯誤密碼及停用員工不得登入；未登入不能存取受保護資源；CSRF 保護生效；登出後 Session 失效。
- **截圖所示的歷史結果：** 6 個測試通過，失敗、錯誤及略過均為 0。
- **相關圖片：** [01-security-integration-test.png](images/test-evidence/01-security-integration-test.png)

## 02 — 訂單至付款整合流程

- **測試名稱：** `RestaurantOrderPaymentFlowIntegrationTest`
- **驗證目的：** 驗證建立訂單、完成備餐、付款到釋放桌位的端到端後端流程。
- **主要業務規則：** 付款完成後，付款與用餐時段完成，桌位恢復可用。
- **截圖所示的歷史結果：** 1 個測試通過，失敗、錯誤及略過均為 0。
- **相關圖片：** [02-order-payment-flow-test.png](images/test-evidence/02-order-payment-flow-test.png)

## 03 — 付款規則整合測試

- **測試名稱：** `PaymentRulesIntegrationTest`
- **驗證目的：** 驗證付款金額計算、未完成訂單限制及測試資料庫安全防護。
- **主要業務規則：** 已取消訂單不計入應付金額；`PENDING` 與 `PREPARING` 訂單會阻止付款且不建立付款紀錄；非預期資料庫 URL 或 Driver 會被安全檢查拒絕。
- **截圖所示的歷史結果：** 6 個測試通過，失敗、錯誤及略過均為 0。
- **相關圖片：** [03-payment-rules-integration-test.png](images/test-evidence/03-payment-rules-integration-test.png)

## 04 — 重複付款防護

- **測試名稱：** `PaymentDuplicateIntegrationTest`
- **驗證目的：** 確認同一用餐時段不能重複建立付款。
- **主要業務規則：** 已有付款紀錄後，再次付款會被拒絕，避免重複收款。
- **截圖所示的歷史結果：** 1 個測試通過，失敗、錯誤及略過均為 0。
- **相關圖片：** [04-payment-duplicate-test.png](images/test-evidence/04-payment-duplicate-test.png)

## 05 — 付款失敗情境與資料未新增

- **測試名稱：** `PaymentRollbackIntegrationTest`
- **驗證目的：** 檢查付款流程在不符合業務條件時，是否正確拒絕付款。
- **主要業務規則：** 桌位未處於佔用狀態時，付款操作會被拒絕，且不建立付款紀錄。
- **截圖所示的歷史結果：** 1 個測試通過，失敗、錯誤及略過均為 0。
- **相關圖片：** [05-payment-rollback-test.png](images/test-evidence/05-payment-rollback-test.png)

## 06 — 未付款離席與桌位重用

- **測試名稱：** `UnpaidBillFlowIntegrationTest`
- **驗證目的：** 驗證顧客未付款離席後，未付款紀錄保留且桌位可供下一組顧客使用。
- **主要業務規則：** 建立未付款帳單後完成原用餐時段並釋放桌位，同時保留帳單供後續收款處理。
- **截圖所示的歷史結果：** 1 個測試通過，失敗、錯誤及略過均為 0。
- **相關圖片：** [06-unpaid-bill-table-reuse-test.png](images/test-evidence/06-unpaid-bill-table-reuse-test.png)

## 07 — Application Context 測試

- **測試名稱：** 圖片中的 `DemoApplicationTests` 測試輸出。
- **驗證目的：** 確認 Spring Boot Application Context 可正常載入。
- **主要業務規則：** 此測試檢查應用程式上下文啟動，不涵蓋特定訂單或付款規則。
- **截圖所示的歷史結果：** 1 個測試通過，失敗、錯誤及略過均為 0。這是既有報告畫面；目前測試原始碼中沒有對應的 `DemoApplicationTests.java`。
- **相關圖片：** [07-application-context-test.png](images/test-evidence/07-application-context-test.png)

## 08 — Maven 測試報告彙總

- **測試名稱：** 既有 Maven Surefire XML 報告彙總。
- **驗證目的：** 彙總目前保存的 Surefire XML 報告中的測試數、失敗數、錯誤數及略過數。
- **報告範圍：** 21 份保留的 XML 報告。以下數字是歷史檔案彙總，不是單次或本次 Maven 測試執行。

| 歷史報告口徑 | 案例數 | 說明 |
|---|---:|---|
| 21 份保留的 Surefire XML | 88 | Failures 0、Errors 0、Skipped 0；含三份臨時測試報告 |
| 排除三份臨時測試報告 | 85 | 仍包含目前測試原始碼已不存在類別的報告 |
| 報告類別名稱與目前測試原始碼相符 | 78 | 僅名稱相符，仍是歷史報告，不代表目前原始碼已執行 |

- **臨時測試：** `TemporaryGroupedOrderSeedTest`、`TemporaryPortfolioOrderSeedTest`、`TemporaryPortfolioTableCheckTest` 各 1 個案例。
- **85 中已無對應原始碼的 7 個案例：** `DemoApplicationTests`（1）、`DiningServiceTest`（2）、`PaymentControllerTest`（2）、`PaymentIntegrationTest`（1）、`PaymentSuccessIntegrationTest`（1）。
- **99/99：** 目前儲存庫沒有可佐證此結果的證據，因此不宣稱 99/99。
- **相關圖片：** [08-maven-test-summary.png](images/test-evidence/08-maven-test-summary.png)
