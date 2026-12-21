package tw.edu.hw8.usedcar;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteException;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int INK = 0xFF132F48;
    private static final int MUTED = 0xFF486175;
    private static final int BLUE = 0xFF1E5988;
    private static final int PALE = 0xFFEAF2F9;
    private static final int BORDER = 0xFFD5E2EB;
    private static final int RED = 0xFF9F3039;
    private static final int GREEN = 0xFF22614F;
    private static final int BG = 0xFFEDF3F8;

    private CarDatabase db;
    private ScrollView scroll;
    private LinearLayout results;
    private TextView mode, feedback, resultCount;
    private EditText brand, model, year, price, search;
    private Button add, edit, remove;
    private String selectedBrand;
    private String query = "";
    private final NumberFormat money = NumberFormat.getIntegerInstance(Locale.TAIWAN);

    @Override protected void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        db = new CarDatabase(this);
        buildPage();
        if (savedState != null) {
            selectedBrand = savedState.getString("selected");
            query = savedState.getString("query", "");
            search.setText(savedState.getString("searchInput", ""));
            brand.setText(savedState.getString("brand", ""));
            model.setText(savedState.getString("model", ""));
            year.setText(savedState.getString("year", ""));
            price.setText(savedState.getString("price", ""));
        }
        updateMode();
        refresh();
    }

    private void buildPage() {
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        LinearLayout root = vertical();
        root.setPadding(dp(18), dp(16), dp(18), dp(30));
        root.setFocusableInTouchMode(true);
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));
        setContentView(scroll);

        LinearLayout header = vertical();
        header.setPadding(dp(20), dp(18), dp(20), dp(19));
        header.setBackground(shape(INK, 20, 0));
        section(root, header, 0);
        section(header, text("HW8  ·  DEALER INVENTORY", 12, 0xFFCAE3F8, true), 0);
        section(header, text("中古車資料庫", 30, Color.WHITE, true), 3);
        section(header, text("管理車商庫存，依廠牌或車型找車。", 15, 0xFFE7F2FF, false), 4);

        LinearLayout card = card();
        section(root, card, 14);
        mode = text("", 20, INK, true);
        section(card, mode, 0);
        section(card, text("依作業規格，每個廠牌只能存一筆。", 13, MUTED, false), 4);

        brand = input(card, "廠牌（主鍵）", "例如 Toyota", InputType.TYPE_CLASS_TEXT, 12);
        model = input(card, "車型", "例如 Corolla", InputType.TYPE_CLASS_TEXT, 9);
        LinearLayout numbers = horizontal();
        section(card, numbers, 8);
        LinearLayout left = vertical(), right = vertical();
        weight(numbers, left, 0);
        weight(numbers, right, 10);
        year = input(left, "年份", "2020", InputType.TYPE_CLASS_NUMBER, 0);
        price = input(right, "價格（新台幣）", "520000", InputType.TYPE_CLASS_NUMBER, 0);

        LinearLayout actions = horizontal();
        section(card, actions, 14);
        add = button("新增", true, 0);
        edit = button("修改", false, 0);
        remove = button("刪除", false, RED);
        weight(actions, add, 0);
        weight(actions, edit, 7);
        weight(actions, remove, 7);

        Button clear = button("清空表單／取消選取", false, 0);
        section(card, clear, 5);
        feedback = text("", 13, MUTED, false);
        feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        feedback.setVisibility(View.GONE);
        section(card, feedback, 8);
        add.setOnClickListener(view -> save(false));
        edit.setOnClickListener(view -> save(true));
        remove.setOnClickListener(view -> deleteWithConfirmation());
        clear.setOnClickListener(view -> clearForm());

        LinearLayout inventory = card();
        section(root, inventory, 15);
        section(inventory, text("查詢庫存", 20, INK, true), 0);
        search = input(inventory, "關鍵字", "查廠牌、車型、年份或價格", InputType.TYPE_CLASS_TEXT, 9);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            search();
            return true;
        });
        LinearLayout filters = horizontal();
        section(inventory, filters, 7);
        Button go = button("查詢", true, 0), showAll = button("顯示全部", false, 0);
        weight(filters, go, 0);
        weight(filters, showAll, 8);
        go.setOnClickListener(v -> search());
        showAll.setOnClickListener(v -> {
            search.setText("");
            query = "";
            hideKeyboard();
            refresh();
        });
        resultCount = text("", 13, MUTED, false);
        resultCount.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        section(inventory, resultCount, 13);
        results = vertical();
        section(inventory, results, 5);
        root.requestFocus();
    }

    private void search() {
        query = value(search);
        hideKeyboard();
        refresh();
    }

    private void refresh() {
        results.removeAllViews();
        try {
            List<Car> rows = db.find(query);
            resultCount.setText(rows.size() + " 筆" + (query.isEmpty() ? "" : "・關鍵字「" + query + "」"));
            if (rows.isEmpty()) {
                section(results, text(query.isEmpty() ? "還沒有資料，請先新增第一筆車輛。"
                        : "找不到符合的資料，試試其他關鍵字。", 15, MUTED, false), 8);
                return;
            }
            for (Car car : rows) {
                LinearLayout row = vertical();
                boolean selected = car.brand.equalsIgnoreCase(selectedBrand);
                row.setPadding(dp(13), dp(10), dp(13), dp(11));
                row.setBackground(new RippleDrawable(ColorStateList.valueOf(0x161E5988),
                        shape(selected ? 0xFFDDEDFB : PALE, 13, BORDER), null));
                row.setFocusable(true);
                row.setOnClickListener(v -> select(car));
                section(row, text(car.brand + "　" + car.model, 17, INK, true), 0);
                section(row, text(car.year + " 年・NT$ " + money.format(car.price)
                        + (selected ? "　已選取" : ""), 14, MUTED, false), 4);
                row.setContentDescription(car.brand + " " + car.model + "，" + car.year
                        + " 年，新台幣 " + car.price + " 元，點選編輯");
                section(results, row, 7);
            }
        } catch (SQLiteException ex) {
            resultCount.setText("無法讀取資料庫，請重新開啟 App 後再試。");
        }
    }

    private void select(Car car) {
        selectedBrand = car.brand;
        brand.setText(car.brand);
        model.setText(car.model);
        year.setText(String.valueOf(car.year));
        price.setText(String.valueOf(car.price));
        clearErrors();
        updateMode();
        feedback.setVisibility(View.GONE);
        hideKeyboard();
        refresh();
        scroll.post(() -> scroll.smoothScrollTo(0, 0));
    }

    private void updateMode() {
        boolean selecting = selectedBrand != null;
        mode.setText(selecting ? "編輯｜" + selectedBrand : "新增車輛");
        enable(add, !selecting);
        enable(edit, selecting);
        enable(remove, selecting);
    }

    private void save(boolean editing) {
        clearErrors();
        try {
            Car car = Car.parse(value(brand), value(model), value(year), value(price));
            if (editing && selectedBrand != null) {
                if (!db.edit(selectedBrand, car)) {
                    showFeedback("找不到原資料，請從清單重新選取。", RED);
                    return;
                }
                selectedBrand = car.brand;
            } else if (!editing && selectedBrand == null) {
                db.add(car);
                resetForm();
            } else {
                return;
            }
            hideKeyboard();
            updateMode();
            refresh();
            showFeedback(editing ? "已儲存修改。" : "已新增 " + car.brand + " " + car.model + "。", GREEN);
        } catch (Car.InputError ex) {
            EditText field = "brand".equals(ex.field) ? brand : "model".equals(ex.field) ? model
                    : "year".equals(ex.field) ? year : price;
            field.setError(ex.getMessage());
            field.requestFocus();
            showFeedback(ex.getMessage(), RED);
        } catch (SQLiteConstraintException ex) {
            String message = "這個廠牌已存在。請改用其他廠牌，或選取原資料修改。";
            brand.setError(message);
            brand.requestFocus();
            showFeedback(message, RED);
        } catch (SQLiteException ex) {
            showFeedback("無法儲存，請稍後再試。", RED);
        }
    }

    private void deleteWithConfirmation() {
        final String original = selectedBrand;
        if (original == null) return;
        new AlertDialog.Builder(this)
                .setTitle("刪除 " + original + "？").setMessage("確認後會移除這筆庫存，無法復原。")
                .setNegativeButton("取消", null)
                .setPositiveButton("刪除", (dialog, which) -> {
                    try {
                        boolean deleted = db.remove(original);
                        resetForm();
                        hideKeyboard();
                        refresh();
                        showFeedback(deleted ? "已刪除 " + original + "。" : "找不到這筆資料。", deleted ? GREEN : RED);
                    } catch (SQLiteException ex) {
                        showFeedback("無法刪除，請稍後再試。", RED);
                    }
                }).show();
    }

    private void clearForm() {
        resetForm();
        feedback.setVisibility(View.GONE);
        hideKeyboard();
        refresh();
    }

    private void resetForm() {
        selectedBrand = null;
        for (EditText field : new EditText[] {brand, model, year, price}) field.setText("");
        clearErrors();
        updateMode();
    }

    private void clearErrors() {
        for (EditText field : new EditText[] {brand, model, year, price}) field.setError(null);
    }

    private void showFeedback(String message, int color) {
        feedback.setTextColor(color);
        feedback.setText(message);
        feedback.setVisibility(View.VISIBLE);
    }

    private void hideKeyboard() {
        InputMethodManager manager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        manager.hideSoftInputFromWindow(scroll.getWindowToken(), 0);
        View focused = getCurrentFocus();
        if (focused instanceof EditText) focused.clearFocus();
    }

    private String value(EditText field) { return field.getText().toString().trim(); }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private LinearLayout vertical() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }
    private LinearLayout horizontal() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.HORIZONTAL);
        return view;
    }
    private void section(LinearLayout parent, View child, int margin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(margin);
        parent.addView(child, params);
    }
    private void weight(LinearLayout parent, View child, int margin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1f);
        params.setMarginStart(dp(margin));
        parent.addView(child, params);
    }
    private GradientDrawable shape(int fill, int corner, int border) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(corner));
        if (border != 0) drawable.setStroke(dp(1), border);
        return drawable;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView label = new TextView(this);
        label.setText(value);
        label.setTextSize(size);
        label.setTextColor(color);
        if (bold) label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return label;
    }
    private LinearLayout card() {
        LinearLayout view = vertical();
        view.setBackground(shape(Color.WHITE, 19, BORDER));
        view.setPadding(dp(16), dp(14), dp(16), dp(17));
        return view;
    }
    private EditText input(LinearLayout parent, String label, String example, int type, int gap) {
        TextView title = text(label, 13, MUTED, true);
        EditText field = new EditText(this);
        field.setId(View.generateViewId());
        title.setLabelFor(field.getId());
        section(parent, title, gap);
        field.setHint(example);
        field.setHintTextColor(0xFF577084);
        field.setInputType(type);
        field.setSingleLine(true);
        field.setTextSize(16);
        field.setTextColor(INK);
        field.setMinHeight(dp(48));
        field.setPadding(dp(11), dp(5), dp(11), dp(5));
        field.setBackground(shape(0xFFF6FAFC, 10, BORDER));
        section(parent, field, 4);
        return field;
    }
    private Button button(String label, boolean primary, int accent) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setMinHeight(dp(46));
        button.setMinimumWidth(0);
        button.setPadding(dp(5), dp(3), dp(5), dp(3));
        button.setTextColor(accent != 0 ? accent : primary ? Color.WHITE : BLUE);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x24152C41),
                shape(primary ? BLUE : PALE, 11, 0), null));
        return button;
    }
    private void enable(Button button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : .42f);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putString("selected", selectedBrand);
        out.putString("query", query);
        out.putString("searchInput", value(search));
        out.putString("brand", value(brand));
        out.putString("model", value(model));
        out.putString("year", value(year));
        out.putString("price", value(price));
        super.onSaveInstanceState(out);
    }

    @Override protected void onDestroy() {
        db.close();
        super.onDestroy();
    }
}
