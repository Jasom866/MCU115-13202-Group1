package tw.edu.hw7.pomodoro;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

// Record a boot event, but never restart an old focus session automatically.
public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        context.getSharedPreferences("focus", Context.MODE_PRIVATE).edit()
                .putLong("last_boot", System.currentTimeMillis()).apply();
        Log.i("SmartPomodoro", "BOOT_COMPLETED recorded");
    }
}
