package com.rotationcontroller.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.service.quicksettings.TileService;
import android.view.OrientationEventListener;
import android.view.Surface;

public class RotationService extends Service {
    static final String PREFS = "rotation_controller";
    static final String KEY_ACTIVE = "active";
    static final String KEY_MODE = "mode";
    static final String KEY_CURRENT_ROTATION = "current_rotation";

    static final String MODE_AUTO = "auto";
    static final String MODE_PORTRAIT = "portrait";
    static final String MODE_REVERSE_PORTRAIT = "reverse_portrait";
    static final String MODE_LANDSCAPE = "landscape";
    static final String MODE_REVERSE_LANDSCAPE = "reverse_landscape";

    static final String ACTION_SET_MODE = "com.rotationcontroller.app.SET_MODE";
    static final String ACTION_STOP = "com.rotationcontroller.app.STOP";
    static final String EXTRA_MODE = "mode";

    private static final String CHANNEL_ID = "rotation_service";
    private static final int NOTIFICATION_ID = 1001;
    private static final int REVERSE_PORTRAIT_CENTER = 180;
    private static final int REVERSE_PORTRAIT_ENTER = 35;
    private static final int REVERSE_PORTRAIT_EXIT = 55;

    private SharedPreferences prefs;
    private String activeMode = MODE_AUTO;
    private OrientationEventListener orientationListener;
    private boolean reversePortraitOverride = false;

    static String labelForMode(String mode) {
        if (MODE_PORTRAIT.equals(mode)) return "Portrait";
        if (MODE_REVERSE_PORTRAIT.equals(mode)) return "Reverse portrait";
        if (MODE_LANDSCAPE.equals(mode)) return "Landscape";
        if (MODE_REVERSE_LANDSCAPE.equals(mode)) return "Reverse landscape";
        return "Auto rotation";
    }

    static void setMode(android.content.Context context, String mode) {
        Intent intent = new Intent(context, RotationService.class);
        intent.setAction(ACTION_SET_MODE);
        intent.putExtra(EXTRA_MODE, mode);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }

    static void stop(android.content.Context context) {
        context.stopService(new Intent(context, RotationService.class));
    }

    static void updateLauncherIcon(Context context, boolean active) {
        PackageManager pm = context.getPackageManager();
        ComponentName inactive = new ComponentName(context,
                context.getPackageName() + ".LauncherInactive");
        ComponentName running = new ComponentName(context,
                context.getPackageName() + ".LauncherActive");
        int enabled = PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
        int disabled = PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        try {
            // Enable the destination first so the launcher always has one visible entry.
            pm.setComponentEnabledSetting(active ? running : inactive, enabled,
                    PackageManager.DONT_KILL_APP);
            pm.setComponentEnabledSetting(active ? inactive : running, disabled,
                    PackageManager.DONT_KILL_APP);
        } catch (IllegalArgumentException ignored) {
            // Keep the app usable if a launcher implementation rejects alias updates.
        }
    }

    @Override public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        createNotificationChannel();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        if (!Settings.System.canWrite(this)) {
            prefs.edit().putBoolean(KEY_ACTIVE, false).apply();
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        if (!saveOriginalSettings()) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        String requested = intent == null ? null : intent.getStringExtra(EXTRA_MODE);
        if (requested == null || !isValidMode(requested)) {
            requested = prefs.getString(KEY_MODE, MODE_AUTO);
        }
        activeMode = requested;

        if (!applyMode(activeMode)) {
            prefs.edit().putBoolean(KEY_ACTIVE, false).apply();
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        prefs.edit()
                .putString(KEY_MODE, activeMode)
                .putBoolean(KEY_ACTIVE, true)
                .apply();

        updateLauncherIcon(this, true);
        startNotification(activeMode);
        refreshQuickSettingsTile();
        return START_STICKY;
    }

    private boolean isValidMode(String mode) {
        return MODE_AUTO.equals(mode) || MODE_PORTRAIT.equals(mode)
                || MODE_REVERSE_PORTRAIT.equals(mode)
                || MODE_LANDSCAPE.equals(mode) || MODE_REVERSE_LANDSCAPE.equals(mode);
    }

    private boolean applyMode(String mode) {
        stopOrientationListener();
        reversePortraitOverride = false;

        if (MODE_AUTO.equals(mode)) {
            boolean enabled = Settings.System.putInt(getContentResolver(),
                    Settings.System.ACCELEROMETER_ROTATION, 1);
            if (enabled) startAutoOrientationListener();
            return enabled;
        }

        int rotation;
        if (MODE_PORTRAIT.equals(mode)) {
            rotation = Surface.ROTATION_0;
        } else if (MODE_REVERSE_PORTRAIT.equals(mode)) {
            rotation = Surface.ROTATION_180;
        } else if (MODE_LANDSCAPE.equals(mode)) {
            rotation = Surface.ROTATION_90;
        } else {
            rotation = Surface.ROTATION_270;
        }

        boolean autoOff = Settings.System.putInt(getContentResolver(),
                Settings.System.ACCELEROMETER_ROTATION, 0);
        boolean rotationSet = Settings.System.putInt(getContentResolver(),
                Settings.System.USER_ROTATION, rotation);
        if (rotationSet) {
            prefs.edit().putInt(KEY_CURRENT_ROTATION, rotation).apply();
        }
        return autoOff && rotationSet;
    }

    private void startAutoOrientationListener() {
        orientationListener = new OrientationEventListener(this) {
            @Override public void onOrientationChanged(int orientation) {
                if (orientation == ORIENTATION_UNKNOWN || !MODE_AUTO.equals(activeMode)) return;

                int difference = Math.abs(orientation - REVERSE_PORTRAIT_CENTER);
                difference = Math.min(difference, 360 - difference);

                if (!reversePortraitOverride && difference <= REVERSE_PORTRAIT_ENTER) {
                    // Android's normal auto-rotate policy commonly excludes 180-degree portrait.
                    // Temporarily force only this quadrant, retaining native auto-rotation elsewhere.
                    boolean rotationSet = Settings.System.putInt(getContentResolver(),
                            Settings.System.USER_ROTATION, Surface.ROTATION_180);
                    boolean autoOff = Settings.System.putInt(getContentResolver(),
                            Settings.System.ACCELEROMETER_ROTATION, 0);
                    if (rotationSet && autoOff) {
                        reversePortraitOverride = true;
                        prefs.edit().putInt(KEY_CURRENT_ROTATION, Surface.ROTATION_180).apply();
                    }
                } else if (reversePortraitOverride && difference > REVERSE_PORTRAIT_EXIT) {
                    // Hand control back to Android's sensor rotation for portrait/landscape.
                    if (Settings.System.putInt(getContentResolver(),
                            Settings.System.ACCELEROMETER_ROTATION, 1)) {
                        reversePortraitOverride = false;
                    }
                }
            }
        };

        if (orientationListener.canDetectOrientation()) {
            orientationListener.enable();
        } else {
            orientationListener = null;
        }
    }

    private void stopOrientationListener() {
        if (orientationListener != null) {
            orientationListener.disable();
            orientationListener = null;
        }
    }

    private boolean saveOriginalSettings() {
        if (prefs.getBoolean("original_saved", false)) return true;
        int auto = Settings.System.getInt(getContentResolver(),
                Settings.System.ACCELEROMETER_ROTATION, 1);
        int rotation = Settings.System.getInt(getContentResolver(),
                Settings.System.USER_ROTATION, Surface.ROTATION_0);
        return prefs.edit().putInt("original_auto", auto)
                .putInt("original_rotation", rotation)
                .putBoolean("original_saved", true).commit();
    }

    private void restoreOriginalSettings() {
        if (!prefs.getBoolean("original_saved", false)
                || !Settings.System.canWrite(this)) return;

        boolean rotationOk = Settings.System.putInt(getContentResolver(),
                Settings.System.USER_ROTATION,
                prefs.getInt("original_rotation", Surface.ROTATION_0));
        boolean autoOk = Settings.System.putInt(getContentResolver(),
                Settings.System.ACCELEROMETER_ROTATION,
                prefs.getInt("original_auto", 1));
        if (rotationOk && autoOk) {
            prefs.edit().putBoolean("original_saved", false)
                    .remove(KEY_CURRENT_ROTATION).commit();
        }
    }

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                "dozzzr", NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("Keeps the selected screen rotation mode active.");
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    private void startNotification(String mode) {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pending = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent stopIntent = new Intent(this, RotationService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPending = PendingIntent.getService(this, 1, stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("dozzzr")
                .setContentText("Mode: " + labelForMode(mode))
                .setSmallIcon(android.R.drawable.ic_menu_rotate)
                .setContentIntent(pending)
                .addAction(android.R.drawable.ic_media_pause, "Stop", stopPending)
                .setOngoing(true)
                .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private void refreshQuickSettingsTile() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                TileService.requestListeningState(this,
                        new ComponentName(this, RotationTileService.class));
            } catch (RuntimeException ignored) {
                // The tile can still refresh the next time Quick Settings is opened.
            }
        }
    }

    @Override public void onDestroy() {
        stopOrientationListener();
        restoreOriginalSettings();
        prefs.edit().putBoolean(KEY_ACTIVE, false).apply();
        updateLauncherIcon(this, false);
        refreshQuickSettingsTile();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
