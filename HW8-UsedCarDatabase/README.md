# HW8｜中古車資料庫

## 1. 打開 Android Studio
1. 解壓縮後，在 Android Studio 選 **Open**，打開 **HW8-UsedCarDatabase**（含 `settings.gradle`），不是裡面的 `app`。
2. 等待 Gradle Sync。若要求安裝，選 **Android SDK Platform 35**，Gradle JDK 用 **17** 或可執行 Gradle 8.9 的相容 JDK。
3. 選 Android 8.0（API 26）以上的手機或模擬器，按 **Run ▶**。

## 2. 四個功能怎麼展示
1. **新增**：廠牌 Toyota、車型 Corolla、年份 2020、價格 520000，按「新增」。可再新增 Honda／Civic／2019／488000。
2. **查詢**：輸入 `cor` 按「查詢」，會找到 Corolla。也可查年份或價格，按「顯示全部」清除篩選。
3. **修改**：在清單點選 Toyota，將價格改成 500000，按「修改」。
4. **刪除**：點選 Toyota，按「刪除」再確認。重開 App 後，未刪除的資料仍在。按「清空表單／取消選取」可回到新增模式。

## 3. 對照作業規格
- `CarDatabase.java`：使用 Android 內建的 `SQLiteOpenHelper`；`cars` 資料表含 **brand（廠牌，TEXT PRIMARY KEY）**、model（車型）、year（年份）、price（價格，整數新台幣）。
- 按老師規定，廠牌為唯一主鍵，所以同廠牌只能存一筆；英文字母大小寫視為同一廠牌。不使用 `REPLACE` 蓋掉舊資料。
- `MainActivity.java`：中文畫面、新增／修改／刪除／查詢、刪除前確認。
- `Car.java`：防止空白廠牌／車型、不合理年份及非正整數價格。
- 資料存在 App 本機，無網路或帳號權限需求。

上傳時把解壓縮後的專案放進 GitHub 的 `HW8` 目錄，保留 Gradle wrapper 和 `app/src`，不要提交 `local.properties`、`.gradle`、`.idea`、`build`。
