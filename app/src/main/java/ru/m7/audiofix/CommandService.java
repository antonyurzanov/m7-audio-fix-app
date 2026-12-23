package ru.m7.audiofix;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Runs the reviewed m7_audio_fix.sh script with the app's own UID.
 * No AccessibilityService and no UI automation is used.
 */
public class CommandService extends Service {
    private static final String TAG = "M7AudioCmd";
    private static final String CHANNEL = "m7_audio_fix";
    private static final int NOTIFICATION_ID = 7;

    private volatile boolean running = false;
    private volatile Process currentProcess;
    private Thread worker;
    private PowerManager.WakeLock wakeLock;

    public static void start(Context context) {
        Intent intent = new Intent(context, CommandService.class);
        context.startForegroundService(intent);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationChannel channel = new NotificationChannel(
                CHANNEL, "M7 Audio Fix", NotificationManager.IMPORTANCE_MIN);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(channel);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notification notification = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle("M7 Audio Fix")
                .setContentText("Применяется настройка эквалайзера…")
                .setOngoing(true)
                .build();
        startForeground(NOTIFICATION_ID, notification);

        if (!running) {
            running = true;
            PowerManager pm = getSystemService(PowerManager.class);
            wakeLock = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK, "M7AudioFix:command");
            wakeLock.acquire(180_000L);
            worker = new Thread(this::runScript, "M7AudioCmd-worker");
            worker.start();
        }
        return START_NOT_STICKY;
    }

    private File copyScript() throws Exception {
        File script = new File(getFilesDir(), "m7_audio_fix.sh");
        try (InputStream in = getAssets().open("m7_audio_fix.sh");
             OutputStream out = new FileOutputStream(script)) {
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
        }
        return script;
    }

    private void runScript() {
        int exitCode = -1;
        try {
            File script = copyScript();
            File runLog = new File(getFilesDir(), "last_run.log");
            ProcessBuilder builder = new ProcessBuilder(
                    "/system/bin/sh", script.getAbsolutePath());
            // BOOT_COMPLETED is delivered after the audio service has restored
            // its properties. Do not add an artificial post-boot delay here.
            builder.environment().put("M7_AUDIO_FIX_DELAY", "0");
            builder.redirectErrorStream(true);
            builder.redirectOutput(ProcessBuilder.Redirect.to(runLog));
            Log.i(TAG, "script_start");
            Process process = builder.start();
            currentProcess = process;
            boolean finished = process.waitFor(150, TimeUnit.SECONDS);
            if (!finished) {
                Log.e(TAG, "script_timeout");
                process.destroyForcibly();
                process.waitFor(5, TimeUnit.SECONDS);
                exitCode = 124;
            } else {
                exitCode = process.exitValue();
            }
            // Logging the redirected output is safe now: the process has ended
            // or has been forcibly terminated.
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(runLog),
                            StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    Log.i(TAG, "out: " + line);
                }
            }
            Log.i(TAG, "script_end exit=" + exitCode);
        } catch (Throwable t) {
            Log.e(TAG, "script_failed", t);
        } finally {
            running = false;
            currentProcess = null;
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
            }
            stopForeground(true);
            stopSelf();
        }
    }

    @Override
    public void onDestroy() {
        if (worker != null) {
            worker.interrupt();
        }
        Process process = currentProcess;
        if (process != null) {
            process.destroyForcibly();
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
