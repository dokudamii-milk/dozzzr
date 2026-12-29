package com.rotationcontroller.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;

public class RotationAccessibilityService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable reapply = () -> {
        if (!Settings.System.canWrite(this)) return;
        android.content.SharedPreferences prefs =
                getSharedPreferences(RotationService.PREFS, MODE_PRIVATE);
        if (!prefs.getBoolean(RotationService.KEY_ACTIVE, false)) return;
        int rotation = prefs.getInt(RotationService.KEY_CURRENT_ROTATION, -1);
        if (rotation >= 0) {
            Settings.System.putInt(getContentResolver(),
                    Settings.System.USER_ROTATION, rotation);
        }
    };

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        AccessibilityServiceInfo info = getServiceInfo();
        if (info != null) {
            info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                    | AccessibilityEvent.TYPE_WINDOWS_CHANGED;
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
            info.notificationTimeout = 250;
            info.flags = AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
            setServiceInfo(info);
        }
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        handler.removeCallbacks(reapply);
        handler.postDelayed(reapply, 300);
    }

    @Override public void onInterrupt() {
        handler.removeCallbacks(reapply);
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(reapply);
        super.onDestroy();
    }
}
