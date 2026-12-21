# HW7 智慧番茄鐘

## 在 Android Studio 開啟
1. 先解壓縮 ZIP，不要在壓縮檔裡直接開。開啟 Android Studio，選 **Open**。
2. 選取 **HW7-SmartPomodoro**（看得到 `settings.gradle`），不要只開 `app`。
3. 等 Gradle Sync 完成。若要求 SDK，安裝 **Android SDK Platform 35**。Gradle JDK 使用 **JDK 17** 或相容的 Android Studio 內建 JDK。
4. 選模擬器或手機，按 **Run ▶**。Android 13 以上若出現通知授權，選允許才看得到背景完成提醒。

## 示範順序
- 預設顯示 **25:00**。開啟 **快速測試（15 秒）**，按 **開始專注**，確認數字每秒減少；按 **停止** 可結束，不會顯示完成頁。
- 再開始一次後按手機的 **Home**，回來確認時間沒有重算。留在 App 倒數到 0，會自動顯示完成頁；若在背景，點完成通知也會到同一頁。新版本 Android 限制 App 從背景強行開啟 Activity，因此不強制跳頁。
- 正式模式中鎖屏再亮屏，顯示「保持專注」提醒（每兩分鐘最多一次）。環境音開啟時，可用實機插拔有線耳機測試暫停與恢復，倒數本身不中斷。
- 重開實機或模擬器可用 Logcat 搜尋 **SmartPomodoro**，查看 **BOOT_COMPLETED recorded**。只記錄事件，不會自動重啟計時。

## 對照老師規格
- `MainActivity.java`：螢幕、開始／停止、接收 App 內的 `TIMER_UPDATE`。
- `TimerService.java`：前景服務讓倒數能在背景執行；以背景執行緒和單調時鐘計時，使用 `START_NOT_STICKY`；動態接收亮屏與有線耳機事件。
- `FinishActivity.java`：結束畫面、00:00、返回。
- `BootReceiver.java`：在 Manifest 靜態登記，接收重開機事件。
- `checks/FocusClockCheck.java`：Java 計時邏輯檢查。

上傳 GitHub 時保留 Gradle 設定、wrapper 和 `app/src`，不要提交 `local.properties`、`.gradle` 或 `build`。
