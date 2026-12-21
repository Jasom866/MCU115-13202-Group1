# HW9：台灣城市天氣

1. 解壓縮後，在 Android Studio 點 **Open**，選包含 `settings.gradle` 的 **HW9-MajorCityWeather** 資料夾。
2. 等 Gradle 同步。如需安裝，使用 **Android SDK Platform 35**，Gradle JDK 用 **JDK 17** 或 Android Studio 相容的內建 JDK。
3. 按 ▶ Run。使用有網路的 Android 模擬器或手機（Android 8.0 以上）。
4. App 中點 **設定 API Key**，貼上自己的 OpenWeather Key，再點 **儲存並查詢**。別把 Key 放到 GitHub、程式碼、截圖或聊天。Key 留在此裝置的 App 資料，清除 App 資料或按 **移除 Key** 即可移除。登入 OpenWeather 後可在 [API Keys](https://home.openweathermap.org/api_keys) 查看。新 Key 若出現 401，確認 Key 已啟用且能用 Current Weather Data，再重試。

## 作業內容
- 台北 + 老師指定的 19 個縣市／地點，一頁可捲動查看。指定縣市的代表地點包含斗六、馬公、金城、南竿。
- OpenWeather 當前天氣 API，以經緯度查詢；顯示氣溫、天氣描述、體感、濕度、風速與資料時間（台灣時間）。
- 網路讀取在背景執行，每個地點個別顯示結果。無網路、Key 無效、配額用完都有提示，不會用假天氣填補。

## 怎麼驗收
- 第一次開啟先看 20 張城市卡，應提示未設定 Key；輸入有效 Key 後應取得各地天氣。
- 確認清單包含台北、新北與最底部的南竿；點「更新天氣」測試重新查詢。
- 斷網後更新應顯示清楚錯誤；復網後再更新。若要測試移除 Key，先自己留存該 Key。
- GitHub 上傳解壓後的 Gradle 專案，保留 `app/src` 及 wrapper。不要上傳本機環境或任何 Key。
