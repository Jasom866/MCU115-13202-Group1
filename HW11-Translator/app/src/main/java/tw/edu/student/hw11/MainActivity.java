package tw.edu.student.hw11;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.common.model.RemoteModelManager;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.TranslateRemoteModel;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int INK = Color.rgb(23, 35, 64);
    private static final int BLUE = Color.rgb(48, 87, 181);
    private static final int SOFT = Color.rgb(231, 237, 254);
    private static final int MUTED = Color.rgb(83, 97, 122);
    private static final Locale UI_LOCALE = Locale.TRADITIONAL_CHINESE;
    private final List<String> codes = new ArrayList<>();
    private Spinner source, target;
    private EditText input;
    private TextView output, status;
    private Button translate, swap, clear, copy, models;
    private ProgressBar progress;
    private Translator active;
    private boolean busy, destroyed;
    private int displaySource = -1, displayTarget = -1;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        codes.addAll(TranslateLanguage.getAllLanguages());
        Collections.sort(codes, Comparator.comparing(this::languageName));
        List<String> names = new ArrayList<>();
        for (String code : codes) names.add(languageName(code));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(244, 246, 252));
        LinearLayout body = column();
        body.setPadding(dp(20), dp(22), dp(20), dp(24));
        scroll.addView(body);
        setContentView(scroll);

        TextView badge = label("APP 程設  /  HW11", 13, BLUE);
        badge.setTypeface(null, Typeface.BOLD);
        add(body, badge, 0);
        TextView title = label("口袋翻譯機", 33, INK);
        title.setTypeface(null, Typeface.BOLD);
        add(body, title, 3);
        add(body, label("使用 ML Kit 在裝置上翻譯。初次使用新語言需要連網下載模型。", 15, MUTED), 6);

        LinearLayout card = column();
        card.setBackground(surface(Color.WHITE, 20));
        card.setPadding(dp(16), dp(14), dp(16), dp(16));
        add(body, card, 18);
        LinearLayout languages = new LinearLayout(this);
        languages.setGravity(Gravity.CENTER_VERTICAL);
        source = spinner(names, "原文語言");
        target = spinner(names, "目標語言");
        languages.addView(languageField("原文語言", source), new LinearLayout.LayoutParams(0, -2, 1));
        swap = button("⇄", false);
        swap.setContentDescription("交換原文與目標語言");
        LinearLayout.LayoutParams swapParams = new LinearLayout.LayoutParams(dp(48), dp(48));
        swapParams.setMargins(dp(6), dp(12), dp(6), 0);
        languages.addView(swap, swapParams);
        languages.addView(languageField("翻譯成", target), new LinearLayout.LayoutParams(0, -2, 1));
        add(card, languages, 0);

        input = new EditText(this);
        input.setTextSize(17);
        input.setTextColor(INK);
        input.setHintTextColor(MUTED);
        input.setHint("輸入要翻譯的文字");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE |
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(2000)});
        input.setMinLines(4);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setPadding(dp(14), dp(12), dp(14), dp(12));
        input.setBackground(surface(Color.rgb(246, 248, 254), 14));
        add(card, input, 12);

        LinearLayout actions = new LinearLayout(this);
        clear = button("清除", false);
        translate = button("翻譯", true);
        actions.addView(clear, new LinearLayout.LayoutParams(dp(80), dp(48)));
        LinearLayout.LayoutParams translateParams = new LinearLayout.LayoutParams(0, dp(48), 1);
        translateParams.setMarginStart(dp(10));
        actions.addView(translate, translateParams);
        add(card, actions, 12);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(true);
        progress.setVisibility(View.GONE);
        add(body, progress, 8);
        status = label("", 14, MUTED);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(body, status, 10);

        LinearLayout result = column();
        result.setPadding(dp(16), dp(12), dp(16), dp(14));
        result.setBackground(surface(Color.WHITE, 20));
        add(body, result, 8);
        add(result, label("翻譯結果", 16, BLUE), 0);
        output = label("", 19, INK);
        output.setTextIsSelectable(true);
        output.setMinHeight(dp(52));
        add(result, output, 8);
        copy = button("複製譯文", false);
        add(result, copy, 8);
        models = button("管理已下載模型", false);
        add(body, models, 14);

        int src = state == null ? codes.indexOf(TranslateLanguage.ENGLISH) : state.getInt("src", 0);
        int dst = state == null ? codes.indexOf(TranslateLanguage.CHINESE) : state.getInt("dst", 1);
        source.setSelection(Math.max(0, src));
        target.setSelection(Math.max(0, dst));
        displaySource = source.getSelectedItemPosition();
        displayTarget = target.getSelectedItemPosition();
        if (state != null) {
            input.setText(state.getString("input", ""));
            output.setText(state.getString("output", ""));
        }
        status.setText("準備翻譯");
        setBusy(false);

        AdapterView.OnItemSelectedListener change = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> view, View item, int pos, long id) {
                int a = source.getSelectedItemPosition(), b = target.getSelectedItemPosition();
                if (a != displaySource || b != displayTarget) {
                    displaySource = a;
                    displayTarget = b;
                    resetResult();
                }
            }
            @Override public void onNothingSelected(AdapterView<?> view) {}
        };
        source.setOnItemSelectedListener(change);
        target.setOnItemSelectedListener(change);
        swap.setOnClickListener(v -> {
            int a = source.getSelectedItemPosition();
            source.setSelection(target.getSelectedItemPosition());
            target.setSelection(a);
            resetResult();
        });
        clear.setOnClickListener(v -> { input.setText(""); resetResult(); status.setText("準備翻譯"); });
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!busy) {
                    resetResult();
                    status.setText("準備翻譯");
                }
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        translate.setOnClickListener(v -> translateText());
        copy.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null && output.length() > 0) {
                clipboard.setPrimaryClip(ClipData.newPlainText("翻譯結果", output.getText()));
                status.setText("已複製譯文");
            }
        });
        models.setOnClickListener(v -> showModels());
    }

    private void translateText() {
        if (busy) return;
        final String text = input.getText().toString().trim();
        resetResult();
        if (text.isEmpty()) { status.setText("請先輸入要翻譯的文字。"); return; }
        String from = codes.get(source.getSelectedItemPosition());
        String to = codes.get(target.getSelectedItemPosition());
        if (from.equals(to)) { status.setText("請選擇不同的原文語言和目標語言。"); return; }
        setBusy(true);
        status.setText("正在準備語言模型，首次下載可能需要一點時間…");
        try {
            final Translator client = Translation.getClient(new TranslatorOptions.Builder()
                    .setSourceLanguage(from).setTargetLanguage(to).build());
            active = client;
            client.downloadModelIfNeeded(new DownloadConditions.Builder().build())
                    .addOnSuccessListener(ignored -> {
                        if (!current(client)) return;
                        status.setText("翻譯中…");
                        client.translate(text)
                                .addOnSuccessListener(result -> {
                                    if (!current(client)) return;
                                    output.setText(result);
                                    finishTranslation(client, "翻譯完成");
                                })
                                .addOnFailureListener(error ->
                                        finishTranslation(client, "翻譯失敗，請再試一次。"));
                    })
                    .addOnFailureListener(error ->
                            finishTranslation(client, "模型下載失敗。請確認網路連線及儲存空間後重試。"));
        } catch (RuntimeException e) {
            if (active != null) { active.close(); active = null; }
            setBusy(false);
            status.setText("無法啟動翻譯。請確認語言選擇後再試一次。");
        }
    }

    private boolean current(Translator client) { return !destroyed && active == client; }

    private void finishTranslation(Translator client, String message) {
        if (!current(client)) return;
        active = null;
        client.close();
        status.setText(message);
        setBusy(false);
    }

    private void showModels() {
        if (busy) return;
        setBusy(true);
        status.setText("正在讀取模型…");
        RemoteModelManager manager = RemoteModelManager.getInstance();
        manager.getDownloadedModels(TranslateRemoteModel.class)
                .addOnSuccessListener(set -> {
                    if (destroyed) return;
                    setBusy(false);
                    List<TranslateRemoteModel> list = new ArrayList<>(set);
                    Collections.sort(list, Comparator.comparing(m -> languageName(m.getLanguage())));
                    if (list.isEmpty()) { status.setText("目前沒有下載模型。"); return; }
                    status.setText("可以刪除不需要的模型來節省空間。");
                    String[] names = new String[list.size()];
                    for (int i = 0; i < list.size(); i++) names[i] = languageName(list.get(i).getLanguage());
                    new AlertDialog.Builder(this).setTitle("已下載模型")
                            .setItems(names, (dialog, i) -> new AlertDialog.Builder(this)
                                    .setMessage("刪除「" + names[i] + "」模型？下次翻譯時可重新下載。")
                                    .setNegativeButton("取消", null)
                                    .setPositiveButton("刪除", (confirm, w) -> {
                                        setBusy(true);
                                        status.setText("正在刪除模型…");
                                        manager.deleteDownloadedModel(list.get(i)).addOnCompleteListener(task -> {
                                            if (destroyed) return;
                                            setBusy(false);
                                            status.setText(task.isSuccessful() ? "模型已刪除。" : "刪除失敗，請重試。");
                                        });
                                    }).show())
                            .setNegativeButton("關閉", null).show();
                })
                .addOnFailureListener(error -> {
                    if (destroyed) return;
                    setBusy(false);
                    status.setText("無法讀取模型，請稍後重試。");
                });
    }

    private void resetResult() { output.setText(""); copy.setEnabled(false); }
    private void setBusy(boolean value) {
        busy = value;
        progress.setVisibility(value ? View.VISIBLE : View.GONE);
        for (View v : new View[] {source, target, swap, input, translate, clear, models}) v.setEnabled(!value);
        copy.setEnabled(!value && output.length() > 0);
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        out.putInt("src", source.getSelectedItemPosition());
        out.putInt("dst", target.getSelectedItemPosition());
        out.putString("input", input.getText().toString());
        out.putString("output", output.getText().toString());
        super.onSaveInstanceState(out);
    }
    @Override protected void onDestroy() {
        destroyed = true;
        if (active != null) { active.close(); active = null; }
        super.onDestroy();
    }
    private String languageName(String code) {
        if (TranslateLanguage.CHINESE.equals(code)) return "中文";
        return Locale.forLanguageTag(code).getDisplayLanguage(UI_LOCALE);
    }
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private LinearLayout column() {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        return list;
    }
    private TextView label(String words, int size, int color) {
        TextView view = new TextView(this);
        view.setText(words);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }
    private GradientDrawable surface(int color, int radius) {
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(color);
        fill.setCornerRadius(dp(radius));
        return fill;
    }
    private Button button(String title, boolean primary) {
        Button b = new Button(this);
        b.setText(title);
        b.setAllCaps(false);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setTextColor(primary ? Color.WHITE : BLUE);
        b.setBackgroundTintList(ColorStateList.valueOf(primary ? BLUE : SOFT));
        b.setPadding(dp(4), 0, dp(4), 0);
        return b;
    }
    private Spinner spinner(List<String> names, String description) {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(adapter);
        s.setContentDescription(description);
        return s;
    }
    private LinearLayout languageField(String caption, Spinner spinner) {
        LinearLayout layout = column();
        add(layout, label(caption, 14, MUTED), 0);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(48));
        layout.addView(spinner, p);
        return layout;
    }
    private void add(LinearLayout parent, View view, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(top);
        parent.addView(view, p);
    }
}
