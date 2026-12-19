package cn.yojigen.ghostlock.pipa;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Starts the one-shot runner after boot.  BOOT_COMPLETED is delivered after
 * the user has been unlocked, so the Shizuku user service and the manager can
 * be started without Direct Boot problems.
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;

        Intent run = new Intent(context, RunnerService.class);
        run.setAction(RunnerService.ACTION_BOOT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(run);
        } else {
            context.startService(run);
        }
    }
}
