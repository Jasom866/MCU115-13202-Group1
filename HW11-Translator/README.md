# HW11 口袋翻譯機

APP 應用系統程式設計 Homework #11：翻譯機。使用 Java 與 Google ML Kit 裝置端翻譯；不用另外申請 API Key。

## 用 Android Studio 開啟
1. 解壓縮 ZIP，選 **File → Open**，打開有 `settings.gradle` 的 `HW11-Translator` 資料夾（不是 `app` 資料夾）。
2. 等 Gradle Sync 完成。需要 Android SDK 34，Gradle JDK 建議選 Android Studio 的 JDK 17。第一次同步需要網路。
3. 選 Android 6.0 以上的真機或模擬器，按 **Run ▶**。建議用可以連網的 Google APIs 系統映像或真機做第一次測試。

## 試跑
- 原文選 English、目標選中文，輸入 `Good morning!`，按「翻譯」。第一次需連網下載所選語言模型。
- 翻譯成功後，切斷網路，維持同一組語言，換一句再翻；已成功下載的模型可離線使用。
- 試一下交換語言、清除、複製譯文；「管理已下載模型」可檢視、刪除已下載模型。
- 換其他語言時，如模型還沒下載，先重新連網。中文模型的字體用字由 ML Kit 決定，沒有額外的繁簡轉換步驟。

參考：老師 Moodle 的 ML Kit 快速入門範例、[Google ML Kit Android 翻譯文件](https://developers.google.com/ml-kit/language/translation/android)。本專案是獨立 Java 實作，不依賴範例中未附的 `internal/chooserx` 模組。
