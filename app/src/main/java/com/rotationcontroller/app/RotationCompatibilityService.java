package com.rotationcontroller.app;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.view.OrientationEventListener;
import android.view.accessibility.AccessibilityEvent;

/**
 * Best-effort compatibility helper.
 *
 * Re-applies the sensor-derived global rotation when foreground windows change.
 * Android apps that explicitly lock their requested orientation can still win;
 * AccessibilityService does not grant the privilege to override another app's
 * requested orientation.
 */
public class RotationCompatibilityService extends AccessibilityService {
    private OrientationEventListener orientationListener;
    private SharedPreferences prefs;
    private volatile int currentRotation = 0;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        prefs = getSharedPreferences("rotation_controller", MODE_PRIVATE);

        orientationListener = new OrientationEventListener(this) {
            @Override
            public void onOrientationChanged(int degrees) {
                if (degrees == ORIENTATION_UNKNOWN) return;

                int quadrant = ((degrees + 45) / 90) % 4;
                switch (quadrant) {
                    case 0: currentRotation = 0; break;
                    case 1: currentRotation = 3; break;
                    case 2: currentRotation = 2; break;
                    case 3: currentRotation = 1; break;
                    default: return;
                }

                if (prefs.getBoolean("compatibility_enabled", false)) {
                    applyBestEffortRotation();
                }
            }
        };

        if (orientationListener.canDetectOrientation()) {
            orientationListener.enable();
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;

        int type = event.getEventType();
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                && type != AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            return;
        }

        if (prefs != null &&
                prefs.getBoolean("compatibility_enabled", false)) {
            applyBestEffortRotation();
        }
    }

    private void applyBestEffortRotation() {
        if (!Settings.System.canWrite(this)) return;

        // Reassert global policy after an app/window switch. This helps apps
        // that reset global rotation, but cannot defeat an explicit app lock.
        Settings.System.putInt(getContentResolver(),
                Settings.System.ACCELEROMETER_ROTATION, 0);
        Settings.System.putInt(getContentResolver(),
                Settings.System.USER_ROTATION, currentRotation);
    }

    @Override
    public void onInterrupt() { }

    @Override
    public void onDestroy() {
        if (orientationListener != null) {
            orientationListener.disable();
            orientationListener = null;
        }
        super.onDestroy();
    }
}
