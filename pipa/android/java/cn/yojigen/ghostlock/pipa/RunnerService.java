package cn.yojigen.ghostlock.pipa;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import rikka.shizuku.Shizuku;

/**
 * The one-shot exploit runner.  It owns all long-running work so that an
 * Activity recreation cannot start a second gl12.  It is started either by the
 * Start button (ACTION_RUN) or by BootReceiver (ACTION_BOOT).
 *
 * Safety model:
 *   - gl12 may run at most once per boot.  The boot_id and gl12.log are checked
 *     before every attempt; a log containing "leak-start" means the kernel was
 *     already touched and a retry is refused.
 *   - a cross-process mkdir lock prevents two simultaneous runs;
 *   - the app waits for loadavg <= 3.0 (pipa idles around 2.2-2.6 because of
 *     three permanent D-state threads), so the perf sampling window is stable;
 *   - after a completed attempt the service never retries on its own.
 */
public class RunnerService extends Service {

    public static final String ACTION_RUN = "cn.yojigen.ghostlock.pipa.RUN";
    public static final String ACTION_BOOT = "cn.yojigen.ghostlock.pipa.BOOT";
    public static final String ACTION_STOP = "cn.yojigen.ghostlock.pipa.STOP";

    public interface Listener {
        void onUpdate();
    }

    private static final String CHANNEL_ID = "ghostlock";
    private static final int NOTIFICATION_ID = 43499;

    private static final String SHIZUKU_PKG = "moe.shizuku.privileged.api";
    private static final String SHIZUKU_ACTIVITY = "moe.shizuku.manager.MainActivity";
    private static final String MANAGER_PKG = "com.sukisu.nova";

    private static final String STAGE_DIR = "/data/local/tmp/ghostlock";
    private static final String BOOT_STAMP = STAGE_DIR + "/last-boot";
    private static final String GL12_LOG = "/data/local/tmp/gl12.log";
    private static final String LOCK_DIR = STAGE_DIR + "/.running";

    private static final String ASSET_GL12 = "gl12";
    private static final String ASSET_KO = "kernelsu-pipa.ko";
    private static final String ASSET_SETUP = "ksu-setup-app.sh";
    private static final String ASSET_SUKISU = "SukiSU.apk";

    /**
     * pipa is never truly at load 0: longpress, hdcp_2x and dp_hcp2p2 sit in
     * D state and keep the 1-minute average around 2.2-2.6.  A successful run
     * was observed at 2.75, so 3.0 is the practical idle threshold here.
     */
    private static final double MAX_LOADAVG = 3.0;
    private static final long IDLE_MAX_WAIT_MS = 20L * 60L * 1000L;
    private static final long IDLE_POLL_MS = 5000L;
    private static final long SHIZUKU_MAX_WAIT_MS = 60L * 60L * 1000L;

    private static final Object STATE_LOCK = new Object();
    private static final StringBuilder LOG = new StringBuilder();
    private static final CopyOnWriteArrayList<Listener> LISTENERS =
            new CopyOnWriteArrayList<>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static boolean sRunning;
    private static boolean sFinished;
    private static boolean sOk;
    private static String sResult = "Готов к запуску";
    private static String sPhase = "";

    private final IBinder binder = new LocalBinder();
    private final Object serviceLock = new Object();
    private volatile GhostLockService.Proxy shellService;
    private volatile boolean stopRequested;
    private int boundClients;

    private final ServiceConnection shellConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            shellService = new GhostLockService.Proxy(service);
            synchronized (serviceLock) {
                serviceLock.notifyAll();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            shellService = null;
            synchronized (serviceLock) {
                serviceLock.notifyAll();
            }
        }
    };

    public class LocalBinder extends Binder {
        public RunnerService getService() {
            return RunnerService.this;
        }
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
    }

    @Override
    public IBinder onBind(Intent intent) {
        boundClients++;
        return binder;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        if (boundClients > 0) boundClients--;
        return false;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_BOOT : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            stopRequested = true;
            finish(false, "Остановлено пользователем");
            return START_NOT_STICKY;
        }

        boolean boot = ACTION_BOOT.equals(action);
        boolean already;
        synchronized (STATE_LOCK) {
            already = sRunning;
            if (!already) {
                sRunning = true;
                sFinished = false;
                sOk = false;
                sResult = boot ? "Автозапуск после загрузки" : "Запуск";
                sPhase = boot ? "ожидание Shizuku" : "подготовка";
            }
        }

        startForeground(NOTIFICATION_ID, buildNotification(
                boot ? "Автозапуск: ожидание Shizuku" : "Запуск...", true));

        if (already) {
            append("Уже выполняется другой запуск");
            return START_NOT_STICKY;
        }

        append("=== GhostLock Pipa: " + (boot ? "автозапуск" : "ручной запуск") + " ===");
        new Thread(() -> runChain(boot), "ghostlock-chain").start();
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        stopRequested = true;
        unbindShell();
        super.onDestroy();
    }

    // ------------------------------------------------------------------ public API for the Activity

    public static String getLogSnapshot() {
        synchronized (STATE_LOCK) {
            return LOG.toString();
        }
    }

    public static String getStatusText() {
        synchronized (STATE_LOCK) {
            if (sRunning) {
                return "Выполняется: " + (sPhase.isEmpty() ? "работа" : sPhase);
            }
            if (sFinished) {
                return (sOk ? "Готово: " : "Ошибка: ") + sResult;
            }
            return "Готов к запуску";
        }
    }

    public static boolean isRunning() {
        synchronized (STATE_LOCK) {
            return sRunning;
        }
    }

    public static boolean isFinished() {
        synchronized (STATE_LOCK) {
            return sFinished;
        }
    }

    public static boolean isOk() {
        synchronized (STATE_LOCK) {
            return sOk;
        }
    }

    public void addListener(Listener listener) {
        if (listener != null && !LISTENERS.contains(listener)) {
            LISTENERS.add(listener);
        }
    }

    public void removeListener(Listener listener) {
        if (listener != null) LISTENERS.remove(listener);
    }

    // ------------------------------------------------------------------ chain

    private void runChain(boolean boot) {
        try {
            phase("ожидание Shizuku");
            append("Ожидание Shizuku...");
            if (!waitForShizuku()) {
                finish(false, "Shizuku не запущен. Откройте Shizuku и повторите.");
                return;
            }
            append("Shizuku готов");

            phase("подключение shell-сервиса");
            if (!bindShell()) {
                finish(false, "Не удалось подключиться к shell-сервису Shizuku");
                return;
            }
            append("Shell-сервис Shizuku подключён (uid 2000)");

            if (moduleLoaded()) {
                finish(true, "Root уже загружен в этой загрузке");
                return;
            }

            String bootId = shell("cat /proc/sys/kernel/random/boot_id").trim();
            if (bootId.isEmpty()) bootId = "unknown";

            shell("mkdir -p " + STAGE_DIR);
            if (!acquireLock(bootId)) {
                finish(false, "Уже выполняется другой запуск");
                return;
            }

            String stamp = shell("cat " + BOOT_STAMP + " 2>/dev/null").trim();
            String glog = shell("cat " + GL12_LOG + " 2>/dev/null");
            if (bootId.equals(stamp) && glog.contains("leak-start")) {
                finish(false, "В этой загрузке эксплойт уже запускался. Нужна перезагрузка.");
                return;
            }

            phase("подготовка файлов");
            append("Подготовка файлов в " + STAGE_DIR);
            stageAssets();

            String apkArg = "";
            String managerPath = shell("pm path " + MANAGER_PKG + " 2>/dev/null").trim();
            if (managerPath.isEmpty()) {
                append("SukiSU Manager не установлен; APK будет установлен root-процессом");
                stageAsset(ASSET_SUKISU);
                apkArg = " " + STAGE_DIR + "/" + ASSET_SUKISU;
            } else {
                append("SukiSU Manager уже установлен");
            }

            phase("ожидание низкой нагрузки");
            if (!waitForIdle()) {
                finish(false, "Нагрузка не снизилась до безопасного уровня. Повторите позже.");
                return;
            }

            phase("запуск gl12");
            append("Запуск gl12 (один раз за загрузку)...");
            updateNotification("Запуск эксплойта...", true);
            String command = STAGE_DIR + "/" + ASSET_GL12 + " sukisu "
                    + STAGE_DIR + "/" + ASSET_KO + " "
                    + STAGE_DIR + "/" + ASSET_SETUP + apkArg;
            String out = shell(command);
            for (String line : out.split("\n")) {
                if (!line.trim().isEmpty()) append(line.trim());
            }

            // Record the boot id only after gl12 actually ran.  If it died
            // before leak-start, the next attempt is still safe and the
            // gl12.log check below decides whether the kernel was touched.
            shell("echo " + bootId + " > " + BOOT_STAMP + " 2>/dev/null");

            phase("проверка");
            boolean ok = moduleLoaded();
            if (ok) {
                String id = shell("su -c id 2>&1");
                if (!id.trim().isEmpty()) append(id.trim());
                finish(true, "root активен, su доступен");
            } else {
                finish(false, "Модуль не загрузился. Перезагрузите планшет перед повтором.");
            }
        } catch (Throwable t) {
            finish(false, "Ошибка: " + t);
        } finally {
            releaseLock();
            unbindShell();
        }
    }

    // ------------------------------------------------------------------ Shizuku

    private boolean waitForShizuku() {
        long started = System.currentTimeMillis();
        int lastState = -1;
        while (!stopRequested) {
            try {
                if (Shizuku.pingBinder()) {
                    if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                        return true;
                    }
                    if (lastState != 2) {
                        append("Shizuku найден; нужно разрешение. Откройте GhostLock Pipa и разрешите Shizuku.");
                        updateNotification("Разрешите Shizuku в GhostLock Pipa", true);
                        lastState = 2;
                    }
                } else {
                    if (lastState != 1) {
                        append("Shizuku ещё не запущен. Откройте Shizuku.");
                        updateNotification("Ожидание Shizuku. Откройте Shizuku.", true);
                        lastState = 1;
                    }
                }
            } catch (Throwable t) {
                if (lastState != 3) {
                    append("Shizuku пока недоступен: " + t);
                    lastState = 3;
                }
            }
            if (System.currentTimeMillis() - started > SHIZUKU_MAX_WAIT_MS) {
                return false;
            }
            sleepQuietly(2000L);
        }
        return false;
    }

    private Shizuku.UserServiceArgs userServiceArgs() {
        return new Shizuku.UserServiceArgs(
                new ComponentName(getPackageName(), GhostLockService.class.getName()))
                .daemon(false)
                .processNameSuffix("shell")
                .version(1);
    }

    private boolean bindShell() {
        for (int attempt = 1; attempt <= 3; attempt++) {
            if (shellService != null) return true;
            append("Подключение shell-сервиса" + (attempt > 1 ? " (попытка " + attempt + ")" : ""));
            try {
                Shizuku.bindUserService(userServiceArgs(), shellConnection);
            } catch (Throwable t) {
                append("bindUserService: " + t);
            }
            long deadline = System.currentTimeMillis() + 20_000L;
            while (shellService == null && System.currentTimeMillis() < deadline
                    && !stopRequested) {
                synchronized (serviceLock) {
                    if (shellService == null) {
                        try {
                            serviceLock.wait(1000L);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return false;
                        }
                    }
                }
            }
            if (shellService != null) return true;
        }
        return false;
    }

    private void unbindShell() {
        GhostLockService.Proxy p = shellService;
        shellService = null;
        if (p != null) {
            try {
                Shizuku.unbindUserService(userServiceArgs(), shellConnection, true);
            } catch (Throwable ignored) {
            }
        }
    }

    private String shell(String command) throws RemoteException {
        GhostLockService.Proxy p = shellService;
        if (p == null) throw new RemoteException("shell-сервис Shizuku не подключён");
        return p.run(command);
    }

    // ------------------------------------------------------------------ payload

    private void stageAssets() throws IOException, RemoteException {
        shell("mkdir -p " + STAGE_DIR);
        stageAsset(ASSET_GL12);
        stageAsset(ASSET_KO);
        stageAsset(ASSET_SETUP);
        shell("chmod 755 " + STAGE_DIR + "/" + ASSET_GL12
                + " " + STAGE_DIR + "/" + ASSET_SETUP);
        shell("chmod 644 " + STAGE_DIR + "/" + ASSET_KO);
    }

    private void stageAsset(String name) throws IOException, RemoteException {
        byte[] data;
        try (InputStream in = getAssets().open(name)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            data = bos.toByteArray();
        }
        append("  " + name + " (" + data.length + " байт)");
        GhostLockService.Proxy p = shellService;
        if (p == null) throw new RemoteException("shell-сервис отключён");
        p.writeFile(STAGE_DIR + "/" + name, data);
    }

    private boolean moduleLoaded() throws RemoteException {
        String n = shell("grep -c '^kernelsu ' /proc/modules 2>/dev/null").trim();
        return !n.isEmpty() && !"0".equals(n);
    }

    private boolean acquireLock(String bootId) throws RemoteException {
        String lockBoot = shell("cat " + LOCK_DIR + "/boot 2>/dev/null").trim();
        if (!lockBoot.isEmpty() && !lockBoot.equals(bootId)) {
            shell("rm -rf " + LOCK_DIR);
        }
        String r = shell("mkdir " + LOCK_DIR + " 2>/dev/null && echo LOCKED").trim();
        if (!r.contains("LOCKED")) return false;
        shell("echo " + bootId + " > " + LOCK_DIR + "/boot");
        append("Получен lock на эту загрузку");
        return true;
    }

    private void releaseLock() {
        try {
            GhostLockService.Proxy p = shellService;
            if (p != null) p.run("rm -rf " + LOCK_DIR + " 2>/dev/null");
        } catch (Throwable ignored) {
        }
    }

    private boolean waitForIdle() throws RemoteException {
        long started = System.currentTimeMillis();
        long lastReport = 0;
        while (!stopRequested) {
            double load = parseLoad(shell("cat /proc/loadavg"));
            if (!Double.isNaN(load) && load <= MAX_LOADAVG) {
                append(String.format("Нагрузка %.2f — можно запускать", load));
                return true;
            }
            long now = System.currentTimeMillis();
            if (now - lastReport >= IDLE_POLL_MS) {
                append(String.format("Ожидание нагрузки: %.2f", load));
                updateNotification(String.format("Ожидание нагрузки %.2f", load), true);
                lastReport = now;
            }
            if (now - started > IDLE_MAX_WAIT_MS) return false;
            sleepQuietly(1000L);
        }
        return false;
    }

    private static double parseLoad(String loadavg) {
        try {
            return Double.parseDouble(loadavg.trim().split("\\s+")[0]);
        } catch (Throwable t) {
            return Double.NaN;
        }
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ------------------------------------------------------------------ logging / notification

    private static void append(String line) {
        synchronized (STATE_LOCK) {
            LOG.append(line).append('\n');
            if (LOG.length() > 200_000) {
                LOG.delete(0, LOG.length() - 120_000);
            }
        }
        notifyListeners();
    }

    private static void phase(String p) {
        synchronized (STATE_LOCK) {
            sPhase = p;
        }
        notifyListeners();
    }

    private static void notifyListeners() {
        for (Listener l : LISTENERS) {
            MAIN.post(l::onUpdate);
        }
    }

    private void finish(boolean ok, String message) {
        boolean wasRunning;
        synchronized (STATE_LOCK) {
            wasRunning = sRunning;
            if (wasRunning) {
                sRunning = false;
                sFinished = true;
                sOk = ok;
                sResult = message;
                sPhase = "";
            }
        }
        if (!wasRunning) {
            stopSelf();
            return;
        }
        append((ok ? "[OK] " : "[FAIL] ") + message);
        updateNotification(message, false);
        notifyListeners();
        stopForeground(false);
        MAIN.postDelayed(this::stopSelf, 5000L);
    }

    private void createChannel() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, "GhostLock", NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("Одноразовый запуск root-эксплойта");
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }

    private Notification buildNotification(String text, boolean ongoing) {
        Intent open = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(
                this, 1, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent shizuku = new Intent()
                .setComponent(new ComponentName(SHIZUKU_PKG, SHIZUKU_ACTIVITY))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent shizukuPi = PendingIntent.getActivity(
                this, 2, shizuku, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent stop = new Intent(this, RunnerService.class).setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(
                this, 3, stop, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle("GhostLock Pipa")
                .setContentText(text)
                .setContentIntent(openPi)
                .setOngoing(ongoing)
                .setAutoCancel(!ongoing)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setPriority(Notification.PRIORITY_LOW);
        if (ongoing) {
            b.addAction(new Notification.Action.Builder(
                    null, "Открыть Shizuku", shizukuPi).build());
            b.addAction(new Notification.Action.Builder(
                    null, "Стоп", stopPi).build());
        }
        return b.build();
    }

    private void updateNotification(String text, boolean ongoing) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) return;
        try {
            nm.notify(NOTIFICATION_ID, buildNotification(text, ongoing));
        } catch (Throwable ignored) {
        }
    }
}
