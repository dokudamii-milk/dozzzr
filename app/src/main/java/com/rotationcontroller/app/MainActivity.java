package com.rotationcontroller.app;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(11, 15, 26);
    private static final int CARD = Color.rgb(25, 32, 48);
    private static final int BLUE = Color.rgb(65, 145, 255);
    private static final int GREEN = Color.rgb(46, 204, 135);
    private static final int WHITE = Color.WHITE;
    private static final int MUTED = Color.rgb(155, 166, 185);

    private TextView statusText;
    private TextView permissionText;
    private TextView permissionButton;
    private TextView accessibilityText;
    private TextView accessibilityButton;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView label(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        return t;
    }

    private void space(LinearLayout parent, int height) {
        View v = new View(this);
        parent.addView(v, new LinearLayout.LayoutParams(1, dp(height)));
    }

    private TextView button(String value, int color) {
        TextView b = label(value, 14, WHITE);
        b.setTypeface(null, Typeface.BOLD);
        b.setBackground(rounded(color, 14));
        b.setPadding(dp(12), dp(17), dp(12), dp(17));
        b.setMinHeight(dp(56));
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        buildUi();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(24), dp(22), dp(28));
        scroll.addView(root);

        TextView title = label("Rotation Controller", 26, WHITE);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(48)));
        root.addView(label("Automatic screen orientation", 14, MUTED));
        space(root, 25);

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setGravity(Gravity.CENTER);
        statusCard.setBackground(rounded(CARD, 20));
        statusCard.setPadding(dp(16), dp(22), dp(16), dp(22));
        root.addView(statusCard, new LinearLayout.LayoutParams(-1, dp(132)));

        statusText = label("○ INACTIVE", 24, WHITE);
        statusText.setTypeface(null, Typeface.BOLD);
        statusCard.addView(statusText);
        space(statusCard, 12);
        statusCard.addView(label("Physical sensor monitoring", 12, MUTED));

        space(root, 23);
        TextView section = label("SUPPORTED ORIENTATIONS", 12, MUTED);
        section.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        section.setTypeface(null, Typeface.BOLD);
        root.addView(section);
        space(root, 10);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(row, new LinearLayout.LayoutParams(-1, dp(82)));

        String[] names = {"Portrait", "Reverse\nportrait", "Landscape", "Reverse\nlandscape"};
        String[] symbols = {"↕", "↕", "↔", "↔"};
        for (int i = 0; i < names.length; i++) {
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setBackground(rounded(CARD, 12));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
            p.setMargins(dp(3), 0, dp(3), 0);
            row.addView(item, p);
            item.addView(label(symbols[i], 21, BLUE));
            item.addView(label(names[i], 10, WHITE));
        }

        space(root, 22);
        LinearLayout permissionCard = new LinearLayout(this);
        permissionCard.setOrientation(LinearLayout.VERTICAL);
        permissionCard.setPadding(dp(15), dp(16), dp(15), dp(16));
        permissionCard.setBackground(rounded(CARD, 16));
        root.addView(permissionCard);

        TextView permissionTitle = label("SYSTEM PERMISSION", 13, WHITE);
        permissionTitle.setGravity(Gravity.START);
        permissionTitle.setTypeface(null, Typeface.BOLD);
        permissionCard.addView(permissionTitle);
        space(permissionCard, 10);

        permissionText = label("", 12, MUTED);
        permissionText.setGravity(Gravity.START);
        permissionCard.addView(permissionText);
        space(permissionCard, 12);

        permissionButton = button("OPEN PERMISSION SETTINGS", Color.rgb(48, 59, 80));
        permissionButton.setOnClickListener(v -> openPermissionSettings());
        permissionCard.addView(permissionButton);

        space(root, 15);
        LinearLayout accessibilityCard = new LinearLayout(this);
        accessibilityCard.setOrientation(LinearLayout.VERTICAL);
        accessibilityCard.setPadding(dp(15), dp(16), dp(15), dp(16));
        accessibilityCard.setBackground(rounded(CARD, 16));
        root.addView(accessibilityCard);

        TextView accessibilityTitle = label("APP COMPATIBILITY", 13, WHITE);
        accessibilityTitle.setGravity(Gravity.START);
        accessibilityTitle.setTypeface(null, Typeface.BOLD);
        accessibilityCard.addView(accessibilityTitle);
        space(accessibilityCard, 9);

        accessibilityText = label("", 12, MUTED);
        accessibilityText.setGravity(Gravity.START);
        accessibilityCard.addView(accessibilityText);
        space(accessibilityCard, 12);

        accessibilityButton = button("ENABLE COMPATIBILITY SERVICE", Color.rgb(48, 59, 80));
        accessibilityButton.setOnClickListener(v -> openAccessibilitySettings());
        accessibilityCard.addView(accessibilityButton);

        space(root, 22);
        TextView start = button("START AUTO SENSOR", BLUE);
        start.setOnClickListener(v -> startRotation());
        root.addView(start, new LinearLayout.LayoutParams(-1, dp(58)));

        space(root, 11);
        TextView stop = button("STOP ROTATION", Color.rgb(54, 61, 78));
        stop.setOnClickListener(v -> stopRotation());
        root.addView(stop, new LinearLayout.LayoutParams(-1, dp(58)));

        space(root, 23);
        TextView footer = label(
                "Follows your phone's physical position.\n" +
                "Compatibility mode re-applies global rotation when apps change.\n" +
                "Apps with their own orientation lock may still override it.",
                12, MUTED);
        footer.setLineSpacing(dp(4), 1f);
        root.addView(footer);

        setContentView(scroll);
        refreshStatus();
    }

    private void startRotation() {
        if (!Settings.System.canWrite(this)) {
            openPermissionSettings();
            return;
        }
        Intent i = new Intent(this, RotationService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(i);
        } else {
            startService(i);
        }
        statusText.setText("◉ STARTING...");
    }

    private void stopRotation() {
        getSharedPreferences("rotation_controller", MODE_PRIVATE)
                .edit().putBoolean("compatibility_enabled", false).apply();
        stopService(new Intent(this, RotationService.class));
        refreshStatus();
    }

    private void openPermissionSettings() {
        Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:" + getPackageName()));
        startActivity(i);
    }

    private void openAccessibilitySettings() {
        getSharedPreferences("rotation_controller", MODE_PRIVATE)
                .edit().putBoolean("compatibility_enabled", true).apply();
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (Exception e) {
            accessibilityText.setText("Open Android Settings > Accessibility manually.");
        }
    }

    private boolean isCompatibilityServiceEnabled() {
        AccessibilityManager manager =
                (AccessibilityManager) getSystemService(ACCESSIBILITY_SERVICE);
        if (manager == null) return false;

        for (AccessibilityServiceInfo info :
                manager.getEnabledAccessibilityServiceList(
                        AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (info.getResolveInfo() != null
                    && info.getResolveInfo().serviceInfo != null
                    && getPackageName().equals(
                    info.getResolveInfo().serviceInfo.packageName)
                    && RotationCompatibilityService.class.getName().equals(
                    info.getResolveInfo().serviceInfo.name)) {
                return true;
            }
        }
        return false;
    }

    private void refreshStatus() {
        boolean active = getSharedPreferences("rotation_controller", MODE_PRIVATE)
                .getBoolean("active", false);
        boolean allowed = Settings.System.canWrite(this);
        boolean accessibilityEnabled = isCompatibilityServiceEnabled();

        statusText.setText(active ? "● ACTIVE" : "○ INACTIVE");
        statusText.setTextColor(active ? GREEN : WHITE);

        permissionText.setText(allowed
                ? "✓ System settings permission granted"
                : "System settings permission is required");
        permissionButton.setVisibility(allowed ? View.GONE : View.VISIBLE);

        accessibilityText.setText(accessibilityEnabled
                ? "✓ Foreground-app compatibility service enabled"
                : "Optional: enable foreground-app compatibility monitoring");
        accessibilityButton.setText(accessibilityEnabled
                ? "ACCESSIBILITY SERVICE ENABLED"
                : "ENABLE COMPATIBILITY SERVICE");
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (statusText != null) refreshStatus();
    }
}
