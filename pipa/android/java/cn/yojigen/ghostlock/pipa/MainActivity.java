package cn.yojigen.ghostlock.pipa;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import rikka.shizuku.Shizuku;

/**
 * Minimal UI: one Start button, one Shizuku helper, and a live log.  All work
 * happens in RunnerService so rotating the tablet cannot start a second gl12.
 */
public class MainActivity extends Activity {

    private static final int REQ_SHIZUKU = 1001;
    private static final int REQ_NOTIFICATIONS = 1002;

    private static final String SHIZUKU_PKG = "moe.shizuku.privileged.api";
    private static final String SHIZUKU_ACTIVITY = "moe.shizuku.manager.MainActivity";
    private static final String SHIZUKU_URL = "https://shizuku.rikka.app/download/";

    private TextView status;
    private TextView logView;
    private ScrollView logScroll;
    private Button runButton;

    private RunnerService runner;
    private boolean bound;

    private final RunnerService.Listener runnerListener = this::render;

    private final ServiceConnection runnerConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            if (service instanceof RunnerService.LocalBinder) {
                runner = ((RunnerService.LocalBinder) service).getService();
                runner.addListener(runnerListener);
                render();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            if (runner != null) runner.removeListener(runnerListener);
            runner = null;
            render();
        }
    };

    private final Shizuku.OnBinderReceivedListener binderReceived = this::render;
    private final Shizuku.OnBinderDeadListener binderDead = this::render;
    private final Shizuku.OnRequestPermissionResultListener permissionResult =
            (requestCode, grantResult) -> {
                if (requestCode == REQ_SHIZUKU) {
                    render();
                    if (grantResult == PackageManager.PERMISSION_GRANTED) {
                        toast("Shizuku разрешён");
                    } else {
                        toast("Разрешение Shizuku не выдано");
                    }
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQ_NOTIFICATIONS);
        }

        Shizuku.addBinderReceivedListenerSticky(binderReceived);
        Shizuku.addBinderDeadListener(binderDead);
        Shizuku.addRequestPermissionResultListener(permissionResult);
        render();
    }

    @Override
    protected void onStart() {
        super.onStart();
        bindRunner();
    }

    @Override
    protected void onStop() {
        if (runner != null) runner.removeListener(runnerListener);
        if (bound) {
            try {
                unbindService(runnerConnection);
            } catch (Throwable ignored) {
            }
            bound = false;
        }
        runner = null;
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceived);
        Shizuku.removeBinderDeadListener(binderDead);
        Shizuku.removeRequestPermissionResultListener(permissionResult);
        super.onDestroy();
    }

    private void bindRunner() {
        if (bound) return;
        try {
            bound = bindService(new Intent(this, RunnerService.class),
                    runnerConnection, BIND_AUTO_CREATE);
        } catch (Throwable ignored) {
            bound = false;
        }
    }

    private void buildUi() {
        int pad = dp(22);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, dp(12));
        root.setBackgroundColor(0xFFF7F7F7);

        TextView title = new TextView(this);
        title.setText("GhostLock Pipa");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(0xFF1B1B1B);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Временный root на одну загрузку.\n"
                + "Запуск идёт через Shizuku (shell, uid 2000).");
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        subtitle.setTextColor(0xFF555555);
        subtitle.setPadding(0, dp(4), 0, dp(14));
        root.addView(subtitle);

        status = new TextView(this);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        status.setTextColor(0xFF1B1B1B);
        status.setPadding(0, 0, 0, dp(10));
        root.addView(status);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER_VERTICAL);

        runButton = new Button(this);
        runButton.setText("Запустить");
        runButton.setAllCaps(false);
        runButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        runButton.setOnClickListener(v -> startRun());
        LinearLayout.LayoutParams runLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        buttons.addView(runButton, runLp);

        Button shizukuButton = new Button(this);
        shizukuButton.setText("Открыть Shizuku");
        shizukuButton.setAllCaps(false);
        shizukuButton.setOnClickListener(v -> openShizuku());
        LinearLayout.LayoutParams shizukuLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        shizukuLp.setMargins(dp(8), 0, 0, 0);
        buttons.addView(shizukuButton, shizukuLp);

        root.addView(buttons);

        TextView logLabel = new TextView(this);
        logLabel.setText("Лог");
        logLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        logLabel.setTextColor(0xFF777777);
        logLabel.setPadding(0, dp(14), 0, dp(4));
        root.addView(logLabel);

        logView = new TextView(this);
        logView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setTextColor(0xFF303030);
        logView.setTextIsSelectable(true);
        logView.setPadding(dp(12), dp(10), dp(12), dp(10));
        logView.setBackgroundColor(Color.WHITE);

        logScroll = new ScrollView(this);
        logScroll.setFillViewport(true);
        logScroll.addView(logView, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));
        root.addView(logScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    private void render() {
        runOnUiThread(() -> {
            String statusText = RunnerService.getStatusText();
            String shizukuText = shizukuState();
            status.setText(statusText + "\n" + shizukuText);
            runButton.setEnabled(!RunnerService.isRunning());
            String log = RunnerService.getLogSnapshot();
            if (!TextUtils.equals(logView.getText(), log)) {
                logView.setText(log);
                logScroll.post(() -> logScroll.fullScroll(View.FOCUS_DOWN));
            }
        });
    }

    private String shizukuState() {
        if (!isShizukuInstalled()) return "Shizuku: не установлен";
        try {
            if (!Shizuku.pingBinder()) return "Shizuku: не запущен";
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                return "Shizuku: готов";
            }
            return "Shizuku: нет разрешения";
        } catch (Throwable t) {
            return "Shizuku: недоступен";
        }
    }

    private void startRun() {
        if (!isShizukuInstalled()) {
            toast("Сначала установите Shizuku");
            openShizukuDownload();
            return;
        }

        try {
            if (!Shizuku.pingBinder()) {
                toast("Запускаю Shizuku; после его старта GhostLock продолжит сам");
                openShizuku();
            } else if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                if (Shizuku.shouldShowRequestPermissionRationale()) {
                    toast("Разрешите GhostLock в Shizuku");
                    openShizuku();
                } else {
                    Shizuku.requestPermission(REQ_SHIZUKU);
                }
            }
        } catch (Throwable t) {
            toast("Shizuku: " + t);
        }

        Intent run = new Intent(this, RunnerService.class).setAction(RunnerService.ACTION_RUN);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(run);
        } else {
            startService(run);
        }
        bindRunner();
        render();
    }

    private boolean isShizukuInstalled() {
        try {
            getPackageManager().getPackageInfo(SHIZUKU_PKG, 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private void openShizuku() {
        if (!isShizukuInstalled()) {
            openShizukuDownload();
            return;
        }
        try {
            Intent i = new Intent()
                    .setComponent(new ComponentName(SHIZUKU_PKG, SHIZUKU_ACTIVITY))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            toast("Не удалось открыть Shizuku: " + t);
        }
    }

    private void openShizukuDownload() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    android.net.Uri.parse(SHIZUKU_URL))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Throwable t) {
            toast("Откройте shizuku.rikka.app/download/");
        }
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }
}
