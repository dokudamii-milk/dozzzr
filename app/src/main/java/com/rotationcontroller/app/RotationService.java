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

    private static final String CHANNEL_ID = "rotation_service";
    private static final int NOTIFICATION_ID = 1001;

    private OrientationEventListener orientationListener;
    private SharedPreferences prefs;
    private int lastRotation = -1;

    @Override
    public void onCreate() {
        super.onCreate();

        prefs = getSharedPreferences("rotation_controller", MODE_PRIVATE);

        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (!Settings.System.canWrite(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }

        startNotification();

        saveOriginalSettings();

        // Let our sensor listener control rotation.
        Settings.System.putInt(
                getContentResolver(),
                Settings.System.ACCELEROMETER_ROTATION,
                0
        );

        orientationListener = new OrientationEventListener(this) {
            @Override
            public void onOrientationChanged(int orientation) {

                if (orientation == ORIENTATION_UNKNOWN) {
                    return;
                }

                // Convert sensor degrees into one of four rotations.
                int rotation = ((orientation + 45) / 90) % 4;

                if (rotation != lastRotation) {
                    lastRotation = rotation;
                    applyRotation(rotation);
                }
            }
        };

        if (orientationListener.canDetectOrientation()) {
            orientationListener.enable();
            prefs.edit().putBoolean("active", true).apply();
        } else {
            stopSelf();
        }

        return START_NOT_STICKY;
    }

    private void saveOriginalSettings() {

        if (prefs.getBoolean("original_saved", false)) {
            return;
        }

        int originalAuto = Settings.System.getInt(
                getContentResolver(),
                Settings.System.ACCELEROMETER_ROTATION,
                1
        );

        int originalRotation = Settings.System.getInt(
                getContentResolver(),
                Settings.System.USER_ROTATION,
                Surface.ROTATION_0
        );

        prefs.edit()
                .putInt("original_auto", originalAuto)
                .putInt("original_rotation", originalRotation)
                .putBoolean("original_saved", true)
                .apply();
    }

    private void applyRotation(int rotation) {

        Settings.System.putInt(
                getContentResolver(),
                Settings.System.USER_ROTATION,
                rotation
        );
    }

    private void restoreOriginalSettings() {

        if (!prefs.getBoolean("original_saved", false)) {
            return;
        }

        Settings.System.putInt(
                getContentResolver(),
                Settings.System.USER_ROTATION,
                prefs.getInt("original_rotation", Surface.ROTATION_0)
        );

        Settings.System.putInt(
                getContentResolver(),
                Settings.System.ACCELEROMETER_ROTATION,
                prefs.getInt("original_auto", 1)
        );

        prefs.edit()
                .putBoolean("original_saved", false)
                .apply();
    }

    private void createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Rotation Controller",
                    NotificationManager.IMPORTANCE_LOW
            );

            channel.setDescription("Keeps automatic screen rotation active.");

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            manager.createNotificationChannel(channel);
        }
    }

    private void startNotification() {

        Intent openIntent = new Intent(this, MainActivity.class);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                        PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification =
                new Notification.Builder(this, CHANNEL_ID)
                        .setContentTitle("Rotation Controller")
                        .setContentText("Automatically following phone orientation")
                        .setSmallIcon(android.R.drawable.ic_menu_rotate)
                        .setContentIntent(pendingIntent)
                        .setOngoing(true)
                        .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            );
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    @Override
    public void onDestroy() {

        if (orientationListener != null) {
            orientationListener.disable();
        }

        restoreOriginalSettings();

        if (prefs != null) {
            prefs.edit().putBoolean("active", false).apply();
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
