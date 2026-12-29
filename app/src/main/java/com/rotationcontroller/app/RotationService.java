package com.rotationcontroller.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.OrientationEventListener;
import android.view.Surface;

public class RotationService extends Service {
    static final String PREFS = "rotation_controller";
    static final String KEY_ACTIVE = "active";
    static final String KEY_CURRENT_ROTATION = "current_rotation";
    private static final String CHANNEL_ID = "rotation_service";
    private static final int NOTIFICATION_ID = 1001;
    private static final int HYSTERESIS_DEGREES = 35;

    private OrientationEventListener listener;
    private SharedPreferences prefs;
    private int lastQuadrant = -1;

    @Override public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        createNotificationChannel();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (!Settings.System.canWrite(this)) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }
        if (listener != null) return START_STICKY;

        startNotification();
        if (!saveOriginalSettings()) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        if (!Settings.System.putInt(getContentResolver(),
                Settings.System.ACCELEROMETER_ROTATION, 0)) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        listener = new OrientationEventListener(this) {
            @Override public void onOrientationChanged(int orientation) {
                if (orientation == ORIENTATION_UNKNOWN) return;
                int quadrant = ((orientation + 45) / 90) % 4;
                if (quadrant != lastQuadrant &&
                        (lastQuadrant == -1 || isNearCenter(orientation, quadrant))) {
                    lastQuadrant = quadrant;
                    // Map the sensor's left/right landscape quadrants to the corresponding
                    // display rotations. The landscape mapping is intentionally
                    // mirrored from the previous build to correct Redmi 10 behaviour.
                    int surfaceRotation = mapSensorQuadrant(quadrant);
                    if (Settings.System.putInt(getContentResolver(),
                            Settings.System.USER_ROTATION, surfaceRotation)) {
                        prefs.edit().putInt(KEY_CURRENT_ROTATION, surfaceRotation).apply();
                    }
                }
            }
        };

        if (listener.canDetectOrientation()) {
            listener.enable();
            prefs.edit().putBoolean(KEY_ACTIVE, true).apply();
        } else {
            listener = null;
            stopSelf(startId);
        }
        return START_STICKY;
    }

    static int mapSensorQuadrant(int quadrant) {
        switch (quadrant & 3) {
            case 0: return Surface.ROTATION_0;
            case 1: return Surface.ROTATION_90;
            case 2: return Surface.ROTATION_180;
            default: return Surface.ROTATION_270;
        }
    }

    private boolean isNearCenter(int orientation, int quadrant) {
        int center = quadrant * 90;
        int difference = Math.abs(orientation - center);
        difference = Math.min(difference, 360 - difference);
        return difference <= HYSTERESIS_DEGREES;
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
        if (!prefs.getBoolean("original_saved", false) ||
                !Settings.System.canWrite(this)) return;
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
                "Rotation Controller", NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("Keeps the rotation controller running.");
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    private void startNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pending = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("Rotation Controller")
                .setContentText("Following physical device orientation")
                .setSmallIcon(android.R.drawable.ic_menu_rotate)
                .setContentIntent(pending).setOngoing(true).build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    @Override public void onDestroy() {
        if (listener != null) {
            listener.disable();
            listener = null;
        }
        restoreOriginalSettings();
        prefs.edit().putBoolean(KEY_ACTIVE, false).apply();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
