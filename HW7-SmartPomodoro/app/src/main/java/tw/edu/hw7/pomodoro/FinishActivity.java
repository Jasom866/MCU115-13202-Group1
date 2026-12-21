package tw.edu.hw7.pomodoro;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;

public final class FinishActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        TimerService.finished = false;
        getSystemService(NotificationManager.class).cancel(TimerService.DONE_ID);
        LinearLayout root = FocusUi.root(this);
        LinearLayout card = FocusUi.card(this);
        FocusUi.add(this, root, card, 0);
        TextView badge = FocusUi.text(this, "SESSION COMPLETE", 13, FocusUi.ACCENT, true);
        badge.setGravity(Gravity.CENTER);
        FocusUi.add(this, card, badge, 0);
        FocusUi.add(this, card, FocusUi.clock(this, "00:00"), 12);
        TextView title = FocusUi.text(this, "專注完成！", 29, FocusUi.INK, true);
        title.setGravity(Gravity.CENTER);
        FocusUi.add(this, card, title, 7);
        TextView sub = FocusUi.text(this, "休息一下，再開始下一輪。", 15, FocusUi.MUTED, false);
        sub.setGravity(Gravity.CENTER);
        FocusUi.add(this, card, sub, 8);
        Button back = FocusUi.button(this, "回主頁", true);
        FocusUi.add(this, root, back, 16);
        back.setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            finish();
        });
    }
}
