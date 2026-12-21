package tw.edu.hw7.pomodoro;

import android.app.*;
import android.content.*;
import android.media.MediaPlayer;
import android.os.*;
import android.widget.Toast;

public final class TimerService extends Service {
    static final String UPDATE = "tw.edu.hw7.pomodoro.TIMER_UPDATE";
    static final String STOP = "tw.edu.hw7.pomodoro.STOP_TIMER";
    static final String SECONDS = "seconds";
    static final String SOUND = "ambient_sound";
    static final int RUNNING_ID = 10;
    static final int DONE_ID = 11;
    private static final String RUNNING_CHANNEL = "focus_running";
    private static final String DONE_CHANNEL = "focus_done";

    // These fields are read and changed on the app's main thread only.
    static boolean active;
    static boolean finished;
    static int totalSeconds = FocusClock.STANDARD_SECONDS;
    static int remainingSeconds = FocusClock.STANDARD_SECONDS;

    private final Handler main = new Handler(Looper.getMainLooper());
    private HandlerThread workerThread;
    private Handler worker;
    private Runnable tick;
    private int generation;
    private long lastScreenReminder = -1;
    private int lastPublished;
    private boolean registered;
    private boolean ambientEnabled;
    private MediaPlayer ambient;

    private final BroadcastReceiver systemReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (!active) return;
            String action = intent.getAction();
            if (Intent.ACTION_SCREEN_ON.equals(action)) {
                long now = SystemClock.elapsedRealtime();
                if (lastScreenReminder < 0 || now - lastScreenReminder >= 120_000L) {
                    lastScreenReminder = now;
                    Toast.makeText(context, "保持專注！剩 " + FocusClock.hint(remainingSeconds),
                            Toast.LENGTH_SHORT).show();
                }
            } else if (Intent.ACTION_HEADSET_PLUG.equals(action) && ambient != null) {
                if (intent.getIntExtra("state", 0) == 1) ambient.start();
                else if (ambient.isPlaying()) ambient.pause();
            }
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        workerThread = new HandlerThread("PomodoroTimer");
        workerThread.start();
        worker = new Handler(workerThread.getLooper());
        createChannels(this);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;
        if (STOP.equals(intent.getAction())) {
            endEarly();
            return START_NOT_STICKY;
        }
        if (active) return START_NOT_STICKY;
        totalSeconds = intent.getIntExtra(SECONDS, FocusClock.STANDARD_SECONDS)
                == FocusClock.DEMO_SECONDS ? FocusClock.DEMO_SECONDS : FocusClock.STANDARD_SECONDS;
        ambientEnabled = intent.getBooleanExtra(SOUND, false);
        remainingSeconds = lastPublished = totalSeconds;
        active = true;
        finished = false;
        lastScreenReminder = -1;
        getSystemService(NotificationManager.class).cancel(DONE_ID);
        startForeground(RUNNING_ID, runningNotification());
        startAmbient();
        registerSystemReceiver();
        broadcastTick();
        long deadline = SystemClock.elapsedRealtime() + totalSeconds * 1000L;
        int token = ++generation;
        tick = new Runnable() {
            @Override public void run() {
                long now = SystemClock.elapsedRealtime();
                int seconds = FocusClock.remaining(deadline, now);
                main.post(() -> publish(token, seconds));
                if (seconds > 0) {
                    long next = (deadline - now) - (seconds - 1L) * 1000L;
                    worker.postDelayed(this, Math.max(1L, next));
                }
            }
        };
        worker.post(tick);
        return START_NOT_STICKY;
    }

    private void publish(int token, int seconds) {
        if (!active || token != generation || seconds == lastPublished) return;
        lastPublished = remainingSeconds = seconds;
        if (seconds == 0) {
            active = false;
            finished = true;
            broadcastTick();
            // Normal background launches are restricted. Use a notification when app is away.
            if (!MainActivity.visible) {
                getSystemService(NotificationManager.class).notify(DONE_ID, doneNotification());
            }
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
        } else {
            broadcastTick();
            getSystemService(NotificationManager.class).notify(RUNNING_ID, runningNotification());
        }
    }

    private void endEarly() {
        active = false;
        finished = false;
        remainingSeconds = totalSeconds;
        broadcastTick();
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void broadcastTick() {
        sendBroadcast(new Intent(UPDATE).setPackage(getPackageName())
                .putExtra(SECONDS, remainingSeconds));
    }

    private void registerSystemReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_HEADSET_PLUG);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(systemReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(systemReceiver, filter);
        }
        registered = true;
    }

    private void startAmbient() {
        if (!ambientEnabled) return;
        ambient = MediaPlayer.create(this, R.raw.ambient);
        if (ambient != null) {
            ambient.setLooping(true);
            ambient.setVolume(.5f, .5f);
            ambient.start();
        }
    }

    static void createChannels(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        NotificationChannel running = new NotificationChannel(RUNNING_CHANNEL,
                "專注計時", NotificationManager.IMPORTANCE_LOW);
        running.setSound(null, null);
        manager.createNotificationChannel(running);
        manager.createNotificationChannel(new NotificationChannel(DONE_CHANNEL,
                "專注完成提醒", NotificationManager.IMPORTANCE_HIGH));
    }

    private PendingIntent openMain() {
        return PendingIntent.getActivity(this, 1, new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private Notification runningNotification() {
        PendingIntent stop = PendingIntent.getService(this, 2,
                new Intent(this, TimerService.class).setAction(STOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, RUNNING_CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("智慧番茄鐘 · 專注中")
                .setContentText("剩餘 " + FocusClock.display(remainingSeconds))
                .setOnlyAlertOnce(true).setOngoing(true).setShowWhen(false)
                .setContentIntent(openMain())
                .addAction(new Notification.Action.Builder(
                        android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_notification),
                        "停止", stop).build())
                .build();
    }

    private Notification doneNotification() {
        PendingIntent done = PendingIntent.getActivity(this, 3,
                new Intent(this, FinishActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, DONE_CHANNEL)
                .setSmallIcon(R.drawable.ic_notification).setContentTitle("專注完成！")
                .setContentText("00:00 · 點這裡開啟完成頁")
                .setAutoCancel(true).setContentIntent(done)
                .setCategory(Notification.CATEGORY_REMINDER).build();
    }

    @Override public void onDestroy() {
        generation++;
        if (tick != null) worker.removeCallbacks(tick);
        workerThread.quitSafely();
        main.removeCallbacksAndMessages(null);
        if (registered) unregisterReceiver(systemReceiver);
        if (ambient != null) {
            ambient.release();
            ambient = null;
        }
        if (active) {
            active = false;
            remainingSeconds = totalSeconds;
            broadcastTick();
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
