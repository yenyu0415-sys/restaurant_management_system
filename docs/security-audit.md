# 安全性檢查紀錄｜Security Audit Record

本文件記錄 2026-12-10 對 GitHub 遠端儲存庫可存取參照所做的一次唯讀 Gitleaks 掃描。這是該日期的範圍限定結果，不代表未來提交或所有不可存取的 Git 歷史均已檢查。

## 掃描範圍

- **遠端儲存庫：** [restaurant_management_system](https://github.com/yenyu0415-sys/restaurant_management_system)
- **遠端分支：** `main`，掃描時指向 `b70c3c00f7dd68d4abeab0050d28e7cc68bec879`
- **遠端標籤：** `backend-freeze-2026-12-08`，指向 `30e3c878ab748fa13478efde2fec428351695955`
- **歷史範圍：** 兩個參照可到達的 71 個提交，從 `84c538f642be8886db0f770bc6e624385b79754d` 到 `b70c3c00f7dd68d4abeab0050d28e7cc68bec879`
- **方法：** 直接從遠端建立專案目錄外的 mirror clone，確認其參照與遠端公告的參照一致，再對 mirror 的全部參照執行掃描。

## 工具與結果

- **工具：** Gitleaks 8.30.1；執行前驗證版本，官方 Windows 發行檔通過 SHA-256 checksum 驗證。
- **命令：**

  ```text
  gitleaks git --redact=100 --log-opts="--all" --report-format json --report-path <temporary-report.json> <temporary-mirror-path>
  ```

- **結束碼：** `0`
- **偵測結果：** `0` findings
- **錯誤數：** `0`

報告及執行輸出保存在專案目錄外的臨時位置；掃描使用完全遮蔽設定，未將任何密鑰值寫入本文件。

## 覆蓋限制

掃描涵蓋當時 GitHub 對目前存取憑證公告、且可由 mirror clone 取得的參照及其可達提交。已刪除或未公告的分支、不可存取的私人參照，以及無法由任何可存取參照到達的歷史提交無法由本次檢查列舉或掃描。此結果不應解讀為整個儲存庫在所有時間與所有參照中均不存在秘密資訊。
