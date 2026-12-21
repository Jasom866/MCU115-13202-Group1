package tw.edu.hw7.pomodoro;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.view.Gravity;
import android.widget.*;

public final class MainActivity extends Activity {
    static boolean visible;
    private TextView clock;
    private TextView state;
    private ProgressBar progress;
    private Button start;
    private Button stop;
    private Switch sound;
    private Switch demo;
    private boolean starting;
    private boolean askedForNotifications;

    private final BroadcastReceiver timerUpdates = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (!TimerService.UPDATE.equals(intent.getAction())) return;
            starting = false;
            render(intent.getIntExtra(TimerService.SECONDS, TimerService.remainingSeconds));
            showFinishIfVisible();
        }
    };

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
        if (savedInstanceState != null) demo.setChecked(savedInstanceState.getBoolean("demo"));
        askedForNotifications = getPreferences(MODE_PRIVATE).getBoolean("asked_for_notifications", false);
        sound.setChecked(getPreferences(MODE_PRIVATE).getBoolean("ambient_enabled", false));
        sound.setOnCheckedChangeListener((button, checked) -> getPreferences(MODE_PRIVATE)
                .edit().putBoolean("ambient_enabled", checked).apply());
        IntentFilter filter = new IntentFilter(TimerService.UPDATE);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(timerUpdates, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(timerUpdates, filter);
        }
        render();
    }

    private void buildScreen() {
        LinearLayout root = FocusUi.root(this);
        FocusUi.add(this, root, FocusUi.text(this, "FOCUS STUDIO", 13, FocusUi.ACCENT, true), 0);
        FocusUi.add(this, root, FocusUi.text(this, "智慧番茄鐘", 34, FocusUi.INK, true), 5);
        FocusUi.add(this, root, FocusUi.text(this, "留一段時間，只做眼前這件事。", 16, FocusUi.MUTED, false), 6);

        LinearLayout card = FocusUi.card(this);
        FocusUi.add(this, root, card, 27);
        state = FocusUi.text(this, "準備專注", 16, FocusUi.ACCENT, true);
        state.setGravity(Gravity.CENTER);
        FocusUi.add(this, card, state, 0);
        clock = FocusUi.clock(this, "25:00");
        FocusUi.add(this, card, clock, 6);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setContentDescription("專注進度");
        FocusUi.add(this, card, progress, 8);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        FocusUi.add(this, root, actions, 16);
        start = FocusUi.button(this, "開始專注", true);
        stop = FocusUi.button(this, "停止", false);
        actions.addView(start, new LinearLayout.LayoutParams(0, -2, 2));
        LinearLayout.LayoutParams secondary = new LinearLayout.LayoutParams(0, -2, 1);
        secondary.leftMargin = FocusUi.dp(this, 10);
        actions.addView(stop, secondary);

        sound = new Switch(this);
        sound.setText("播放環境音");
        sound.setTextColor(FocusUi.INK);
        sound.setMinHeight(FocusUi.dp(this, 48));
        FocusUi.add(this, root, sound, 14);
        demo = new Switch(this);
        demo.setText("快速測試（15 秒）");
        demo.setTextColor(FocusUi.INK);
        demo.setMinHeight(FocusUi.dp(this, 48));
        FocusUi.add(this, root, demo, 0);
        FocusUi.add(this, root, FocusUi.text(this,
                "可離開畫面繼續計時。允許通知即可在背景收到完成提醒。",
                13, FocusUi.MUTED, false), 7);
        demo.setOnCheckedChangeListener((button, checked) -> render());
        start.setOnClickListener(v -> startTimer());
        stop.setOnClickListener(v -> {
            boolean stopped = stopService(new Intent(this, TimerService.class));
            starting = false;
            if (stopped) {
                start.setEnabled(false);
                stop.setEnabled(false);
            } else render();
        });
    }

    private int duration() {
        return demo.isChecked() ? FocusClock.DEMO_SECONDS : FocusClock.STANDARD_SECONDS;
    }

    private void startTimer() {
        if (starting || TimerService.active) return;
        starting = true;
        render();
        Intent intent = new Intent(this, TimerService.class)
                .putExtra(TimerService.SECONDS, duration())
                .putExtra(TimerService.SOUND, sound.isChecked());
        try {
            startForegroundService(intent);
            if (Build.VERSION.SDK_INT >= 33 && !askedForNotifications
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                askedForNotifications = true;
                getPreferences(MODE_PRIVATE).edit().putBoolean("asked_for_notifications", true).apply();
                requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 100);
            }
        } catch (IllegalStateException | SecurityException e) {
            starting = false;
            render();
            Toast.makeText(this, "無法啟動計時，請留在主畫面再試一次。", Toast.LENGTH_LONG).show();
        }
    }

    private void render() { render(TimerService.remainingSeconds); }

    private void render(int reportedSeconds) {
        boolean running = TimerService.active;
        boolean completed = TimerService.finished;
        int total = running || completed ? TimerService.totalSeconds : duration();
        int left = running || completed ? Math.max(0, Math.min(total, reportedSeconds)) : total;
        clock.setText(FocusClock.display(left));
        progress.setMax(total);
        progress.setProgress(total - left);
        state.setText(running ? "專注中" : completed ? "專注完成" : starting ? "正在開始…" : "準備專注");
        start.setEnabled(!running && !starting);
        stop.setEnabled(running);
        sound.setEnabled(!running && !starting);
        demo.setEnabled(!running && !starting);
        start.setAlpha(start.isEnabled() ? 1f : .5f);
        stop.setAlpha(stop.isEnabled() ? 1f : .5f);
    }

    private void showFinishIfVisible() {
        if (visible && TimerService.finished) {
            TimerService.finished = false;
            startActivity(new Intent(this, FinishActivity.class));
        }
    }

    @Override protected void onResume() {
        super.onResume();
        visible = true;
        if (TimerService.active) starting = false;
        render();
        showFinishIfVisible();
    }

    @Override protected void onPause() {
        visible = false;
        super.onPause();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("demo", demo.isChecked());
        super.onSaveInstanceState(state);
    }

    @Override protected void onDestroy() {
        unregisterReceiver(timerUpdates);
        super.onDestroy();
    }
}
