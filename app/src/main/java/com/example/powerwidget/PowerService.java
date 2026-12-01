package com.example.powerwidget;

import android.accessibilityservice.AccessibilityService;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

public class PowerService extends AccessibilityService {
    static PowerService instance;
    static final String PREFS = "cfg";
    static final String KEY_FLOAT = "float";
    static final String KEY_NOTIF = "notif";
    private static final String CHANNEL = "keep";
    private static final int NOTIF_ID = 1;
    static final String KEY_NOTIF = "notif";
    private static final String CH = "keepalive";
    private static final int NOTIF_ID = 1;
    private static final long LONG_MS = 400, DOUBLE_MS = 300;

    private SharedPreferences prefs;
    private final Handler h = new Handler(Looper.getMainLooper());
    private KeyHandler volUp, volDown, power;
    FloatMenu floatMenu;

    @Override
    protected void onServiceConnected() {
        instance = this;
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        volUp = new KeyHandler("vu");
        volDown = new KeyHandler("vd");
        power = new KeyHandler("pw");
        floatMenu = new FloatMenu(this);
        if (prefs.getBoolean(KEY_FLOAT, false)) floatMenu.show();
        if (prefs.getBoolean(KEY_NOTIF, false)) startKeepAlive();
        setNotif(prefs.getBoolean(KEY_NOTIF, true));
    }

    /* ---------- Thông báo thường trực để hệ thống không giết app ---------- */
    void setNotif(boolean on) {
        prefs.edit().putBoolean(KEY_NOTIF, on).apply();
        try {
            if (!on) { stopForeground(STOP_FOREGROUND_REMOVE); return; }
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm.getNotificationChannel(CH) == null) {
                NotificationChannel c = new NotificationChannel(CH, getString(R.string.app_name),
                        NotificationManager.IMPORTANCE_MIN);
                c.setShowBadge(false);
                nm.createNotificationChannel(c);
            }
            PendingIntent pi = PendingIntent.getActivity(this, 0,
                    new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
            Notification n = new Notification.Builder(this, CH)
                    .setSmallIcon(android.R.drawable.ic_lock_power_off)
                    .setContentTitle(getString(R.string.notif_title))
                    .setContentText(getString(R.string.notif_text))
                    .setContentIntent(pi)
                    .setOngoing(true)
                    .build();
            startForeground(NOTIF_ID, n);
        } catch (Exception ignored) { /* một số máy không cho, bỏ qua */ }
    }

    @Override
    public boolean onUnbind(Intent intent) {
        if (floatMenu != null) floatMenu.hide();
        instance = null;
        return super.onUnbind(intent);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {}
    @Override public void onInterrupt() {}

    /* ---------- Chặn phím cứng ---------- */
    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        KeyHandler k;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_VOLUME_UP:   k = volUp;   break;
            case KeyEvent.KEYCODE_VOLUME_DOWN: k = volDown; break;
            case KeyEvent.KEYCODE_POWER:       k = power;   break;
            default: return false;
        }
        if (!k.enabled()) return false;      // không cấu hình -> để hệ thống xử lý
        k.handle(e);
        return true;                          // nuốt phím
    }

    /** Phát hiện nhấn 1 lần / 2 lần / giữ cho 1 phím. */
    private class KeyHandler {
        final String p;
        boolean longFired, singlePending;
        final Runnable longR = () -> { longFired = true; act(get("l")); };
        final Runnable singleR = () -> { singlePending = false; act(get("s")); };

        KeyHandler(String prefix) { p = prefix; }
        int get(String g) { return prefs.getInt(p + "_" + g, Actions.NONE); }
        boolean enabled() { return get("s") + get("d") + get("l") != 0; }

        void handle(KeyEvent e) {
            if (e.getAction() == KeyEvent.ACTION_DOWN) {
                if (e.getRepeatCount() > 0) return;
                longFired = false;
                if (get("l") != Actions.NONE) h.postDelayed(longR, LONG_MS);
            } else if (e.getAction() == KeyEvent.ACTION_UP) {
                h.removeCallbacks(longR);
                if (longFired) return;
                if (get("d") == Actions.NONE) { act(get("s")); return; }
                if (singlePending) {               // lần nhấn thứ 2
                    singlePending = false;
                    h.removeCallbacks(singleR);
                    act(get("d"));
                } else {
                    singlePending = true;
                    h.postDelayed(singleR, DOUBLE_MS);
                }
            }
        }
    }

    /* ---------- Thực hiện hành động ---------- */
    @SuppressWarnings("deprecation")
    boolean act(int a) {
        switch (a) {
            case Actions.LOCK:          return performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
            case Actions.POWER:         return performGlobalAction(GLOBAL_ACTION_POWER_DIALOG);
            case Actions.HOME:          return performGlobalAction(GLOBAL_ACTION_HOME);
            case Actions.BACK:          return performGlobalAction(GLOBAL_ACTION_BACK);
            case Actions.RECENTS:       return performGlobalAction(GLOBAL_ACTION_RECENTS);
            case Actions.NOTIFICATIONS: return performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS);
            case Actions.SCREENSHOT:    return performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT);
            case Actions.TOGGLE_FLOAT:  setFloat(!prefs.getBoolean(KEY_FLOAT, false)); return true;
            case Actions.VOL_UP:
            case Actions.VOL_DOWN: {
                AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
                am.adjustVolume(a == Actions.VOL_UP ? AudioManager.ADJUST_RAISE
                        : AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
                return true;
            }
            case Actions.WAKE: {
                PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
                pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK
                        | PowerManager.ACQUIRE_CAUSES_WAKEUP, "pw:wake").acquire(1000);
                return true;
            }
            default: return false;
        }
    }

    /* ---------- Thông báo thường trực ---------- */
    void setNotif(boolean on) {
        prefs.edit().putBoolean(KEY_NOTIF, on).apply();
        if (on) startKeepAlive(); else stopKeepAlive();
    }

    private void startKeepAlive() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        NotificationChannel ch = new NotificationChannel(CHANNEL,
                getString(R.string.notif_channel), NotificationManager.IMPORTANCE_MIN);
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);

        PendingIntent pi = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_lock_power_off)
                .setContentTitle(getString(R.string.notif_text))
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
        try {
            if (Build.VERSION.SDK_INT >= 34)
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else
                startForeground(NOTIF_ID, n);
        } catch (Exception ignored) {}
    }

    private void stopKeepAlive() {
        stopForeground(STOP_FOREGROUND_REMOVE);
    }

    void setFloat(boolean on) {
        prefs.edit().putBoolean(KEY_FLOAT, on).apply();
        if (on) floatMenu.show(); else floatMenu.hide();
    }

    /* Gọi từ widget / activity */
    static boolean run(int action) {
        return instance != null && instance.act(action);
    }
}
