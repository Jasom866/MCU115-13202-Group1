package tw.edu.hw7.pomodoro;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.widget.*;

final class FocusUi {
    static final int BG = Color.rgb(248, 245, 240);
    static final int INK = Color.rgb(49, 39, 36);
    static final int MUTED = Color.rgb(109, 86, 79);
    static final int ACCENT = Color.rgb(171, 71, 59);
    static final int PALE = Color.rgb(250, 231, 225);
    static final int BORDER = Color.rgb(229, 217, 208);

    static int dp(Activity a, int n) {
        return Math.round(n * a.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable rounded(Activity a, int color, int radius, int stroke) {
        GradientDrawable b = new GradientDrawable();
        b.setColor(color);
        b.setCornerRadius(dp(a, radius));
        if (stroke != 0) b.setStroke(dp(a, 1), stroke);
        return b;
    }

    static LinearLayout root(Activity a) {
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        LinearLayout col = new LinearLayout(a);
        col.setGravity(Gravity.CENTER_VERTICAL);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(a, 24), dp(a, 22), dp(a, 24), dp(a, 22));
        scroll.addView(col, new ScrollView.LayoutParams(-1, -2));
        a.setContentView(scroll);
        return col;
    }

    static void add(Activity a, LinearLayout parent, android.view.View view, int gap) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(a, gap);
        parent.addView(view, p);
    }

    static TextView text(Activity a, String value, int size, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(value);
        t.setTextColor(color);
        t.setTextSize(size);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    static TextView clock(Activity a, String initial) {
        TextView t = text(a, initial, 62, INK, true);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        return t;
    }

    static Button button(Activity a, String label, boolean primary) {
        Button b = new Button(a);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setMinHeight(dp(a, 50));
        b.setTextColor(primary ? Color.WHITE : ACCENT);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x223A231B),
                rounded(a, primary ? ACCENT : PALE, 15, 0), null));
        return b;
    }

    static LinearLayout card(Activity a) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(a, 20), dp(a, 22), dp(a, 20), dp(a, 22));
        card.setBackground(rounded(a, Color.WHITE, 26, BORDER));
        return card;
    }
}
