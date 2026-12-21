package tw.edu.hw9.weather;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.json.JSONException;

public final class MainActivity extends Activity {
    private static final int BG = 0xffeaf5f7, INK = 0xff143942, MUTED = 0xff4a6b73,
            PRIMARY = 0xff12677e;
    private final TextView[] readings = new TextView[City.ALL.length];
    private final ExecutorService network = Executors.newFixedThreadPool(4);
    private final WeatherClient.Weather[] results = new WeatherClient.Weather[City.ALL.length];
    private final Future<?>[] pending = new Future<?>[City.ALL.length];
    private SharedPreferences prefs;
    private TextView status;
    private Button refresh;
    private int generation, completed, succeeded;
    private boolean invalidKey, rateLimited;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs = getSharedPreferences("openweather", Context.MODE_PRIVATE);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        LinearLayout root = column();
        root.setPadding(dp(22),dp(22),dp(22),dp(22));
        scroll.addView(root);
        setContentView(scroll);
        add(root, label("OPENWEATHER · TAIWAN", 13, PRIMARY, true), 0);
        add(root, label("台灣城市天氣", 34, INK, true), 5);
        add(root, label("一次查看 20 個指定地點的即時天氣", 15, MUTED, false), 4);
        LinearLayout controls = new LinearLayout(this);
        refresh = action("更新天氣", true);
        Button settings = action("設定 API Key", false);
        controls.addView(refresh, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(0,-2,1);
        rp.leftMargin=dp(8);
        controls.addView(settings, rp);
        add(root, controls, 14);
        status = label("", 14, MUTED, false);
        add(root, status, 9);
        for (int i=0; i<City.ALL.length; i++) {
            LinearLayout card = column();
            decorate(card, Color.WHITE, 14);
            card.setPadding(dp(16),dp(12),dp(16),dp(12));
            add(card, label(City.ALL[i].label, 18, INK, true), 0);
            readings[i] = label("尚未載入", 14, MUTED, false);
            add(card, readings[i], 5);
            add(root, card, 8);
        }
        add(root, label("資料來源：OpenWeather · 時間以台灣時間顯示", 12, MUTED, false), 14);
        settings.setOnClickListener(v -> configureKey());
        refresh.setOnClickListener(v -> refresh());
        refresh();
    }

    private String storedKey() { return prefs.getString("api_key", ""); }

    private void configureKey() {
        EditText field = new EditText(this);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        field.setSingleLine(true);
        field.setHint("貼上自己的 OpenWeather API Key");
        LinearLayout box = column();
        box.setPadding(dp(20), dp(8), dp(20), 0);
        add(box, field, 0);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("設定 OpenWeather API Key")
            .setMessage("請使用已啟用的 Key。只存在此裝置，不寫入專案，也不顯示已儲存的 Key。")
            .setView(box).setNegativeButton("取消", null).setPositiveButton("儲存並查詢", null)
            .setNeutralButton("移除 Key", (d, w) -> { prefs.edit().remove("api_key").apply(); refresh(); })
            .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener(v -> {
                String key = field.getText().toString().trim();
                if (!key.matches("[A-Za-z0-9_-]{8,128}")) {
                    field.setError("請貼上完整的 API Key，不含空格。");
                    return;
                }
                prefs.edit().putString("api_key", key).apply();
                dialog.dismiss();
                refresh();
            }));
        dialog.show();
    }

    private void refresh() {
        cancelPending();
        final int request = generation;
        final String key = storedKey();
        completed = 0; succeeded = 0; invalidKey = false; rateLimited = false;
        for (int i=0; i<readings.length; i++) {
            results[i] = null;
            readings[i].setText(key.isEmpty() ? "尚未設定 API Key" : "載入中…");
        }
        if (key.isEmpty()) {
            status.setText("先按「設定 API Key」，填入自己的 Key。");
            refresh.setEnabled(false);
            return;
        }
        refresh.setEnabled(false);
        status.setText("載入中：0 / " + readings.length);
        // Verify the key on one endpoint before starting the remaining city requests.
        enqueue(0, request, key);
    }

    private void enqueue(final int city, final int request, final String key) {
        pending[city] = network.submit(() -> {
            WeatherClient.Weather data = null;
            int code = 0;
            try {
                data = WeatherClient.load(City.ALL[city], key);
            } catch (WeatherClient.HttpFailure e) { code = e.status; }
            catch (IOException e) { code = -1; }
            catch (JSONException e) { code = -2; }
            final WeatherClient.Weather got = data;
            final int error = code;
            runOnUiThread(() -> publish(city, request, key, got, error));
        });
    }

    private void publish(int city, int request, String key, WeatherClient.Weather got, int error) {
        if (request != generation || isDestroyed()) return;
        if (error == 401 || error == 403 || error == 429) {
            invalidKey = error != 429;
            rateLimited = error == 429;
            String message = invalidKey
                ? "API Key 無效、尚未啟用，或沒有權限。請確認後重新設定。"
                : "查詢達到 OpenWeather 限額。請稍後再更新。";
            cancelPending();
            for (int i=0; i<readings.length; i++)
                if (results[i] == null) readings[i].setText("未取得天氣");
            status.setText(message);
            refresh.setEnabled(true);
            return;
        }
        completed++;
        results[city] = got;
        if (got != null) {
            succeeded++;
            SimpleDateFormat time = new SimpleDateFormat("MM/dd HH:mm", Locale.TAIWAN);
            time.setTimeZone(TimeZone.getTimeZone("Asia/Taipei"));
            readings[city].setText(String.format(Locale.TAIWAN,
                "%.1f °C · %s\n體感 %.1f °C｜濕度 %d%%｜風速 %.1f m/s\n資料時間 %s",
                got.temperature, got.description, got.feelsLike, got.humidity, got.wind,
                time.format(new Date(got.updated * 1000))));
        } else {
            readings[city].setText(error == -1 ? "連線失敗，請檢查網路後重試。"
                : error == -2 ? "資料格式異常，請稍後再試。"
                : "服務暫時無法提供天氣（HTTP " + error + "）。");
        }
        if (city == 0) {
            // When the first call cannot connect, avoid queueing 19 more timed-out calls.
            if (error == -1) {
                for (int i=1; i<readings.length; i++) readings[i].setText("網路未連線或服務連線逾時");
                status.setText("連線失敗，請檢查網路再按「更新天氣」。");
                refresh.setEnabled(true);
                return;
            }
            for (int i=1; i<readings.length; i++) enqueue(i, request, key);
        }
        if (completed == readings.length) {
            status.setText("取得 " + succeeded + " / " + readings.length + " 個地點"
                    + (succeeded == readings.length ? "的即時天氣。" : "，可按更新重試。"));
            refresh.setEnabled(true);
        } else {
            status.setText("載入中：" + completed + " / " + readings.length);
        }
    }

    private void cancelPending() {
        generation++;
        for (int i=0; i<pending.length; i++) {
            if (pending[i] != null) pending[i].cancel(true);
            pending[i] = null;
        }
    }
    @Override protected void onDestroy() {
        cancelPending();
        network.shutdownNow();
        super.onDestroy();
    }

    private int dp(int px) { return Math.round(px * getResources().getDisplayMetrics().density); }
    private LinearLayout column() {
        LinearLayout result = new LinearLayout(this);
        result.setOrientation(LinearLayout.VERTICAL);
        return result;
    }
    private void add(LinearLayout parent, android.view.View child, int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(margin);
        parent.addView(child,p);
    }
    private TextView label(String s, int size, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(s);
        text.setTextSize(size);
        text.setTextColor(color);
        if (bold) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return text;
    }
    private void decorate(android.view.View v, int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        v.setBackground(bg);
    }
    private Button action(String s, boolean primary) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextColor(primary ? Color.WHITE : PRIMARY);
        b.setAllCaps(false);
        b.setMinHeight(dp(48));
        b.setBackgroundTintList(ColorStateList.valueOf(primary ? PRIMARY : 0xffd2e9ee));
        return b;
    }
}
