package com.rotationcontroller.app;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView statusText;
    private TextView writeStatus;
    private TextView accessibilityStatus;
    private SharedPreferences prefs;

    private final int bg = Color.rgb(15, 18, 28);
    private final int card = Color.rgb(29, 35, 50);
    private final int blue = Color.rgb(55, 125, 235);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(RotationService.PREFS, MODE_PRIVATE);
        buildUi();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(bg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(22), dp(20), dp(24));
        root.setBackgroundColor(bg);
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(this);
        title.setText("Rotation Controller");
        title.setTextColor(Color.WHITE);
        title.setTextSize(25);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("Physical sensor · four directions");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subParams = matchWrap();
        subParams.topMargin = dp(5);
        root.addView(subtitle, subParams);

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setGravity(Gravity.CENTER);
        statusCard.setPadding(dp(16), dp(20), dp(16), dp(20));
        statusCard.setBackgroundColor(card);
        LinearLayout.LayoutParams cardParams = matchWrap();
        cardParams.topMargin = dp(22);
        cardParams.bottomMargin = dp(16);
        root.addView(statusCard, cardParams);

        statusText = new TextView(this);
        statusText.setTextColor(Color.WHITE);
        statusText.setTextSize(22);
        statusText.setTypeface(null, android.graphics.Typeface.BOLD);
        statusText.setGravity(Gravity.CENTER);
        statusCard.addView(statusText, matchWrap());

        writeStatus = detailText();
        statusCard.addView(writeStatus, matchWrap());
        accessibilityStatus = detailText();
        LinearLayout.LayoutParams accessParams = matchWrap();
        accessParams.topMargin = dp(7);
        statusCard.addView(accessibilityStatus, accessParams);

        Button writeButton = button("Grant system settings access");
        writeButton.setOnClickListener(v -> openWriteSettings());
        root.addView(writeButton, buttonParams(12));

        Button accessibilityButton = button("Enable app compatibility helper");
        accessibilityButton.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(accessibilityButton, buttonParams(8));

        Button start = button("START AUTO SENSOR");
        start.setBackgroundTintList(android.content.res.ColorStateList.valueOf(blue));
        start.setOnClickListener(v -> startRotation());
        root.addView(start, buttonParams(18));

        Button stop = button("STOP ROTATION");
        stop.setOnClickListener(v -> {
            stopService(new Intent(this, RotationService.class));
            statusText.setText("STOPPING…");
            statusText.postDelayed(this::refreshStatus, 500);
        });
        root.addView(stop, buttonParams(8));

        TextView explanation = new TextView(this);
        explanation.setText("Keep the sensor service running for automatic rotation. " +
                "The optional compatibility helper reapplies the chosen rotation when " +
                "apps or windows change. Android still prevents ordinary apps from " +
                "overriding another app that explicitly locks its orientation.");
        explanation.setTextColor(Color.LTGRAY);
        explanation.setTextSize(13);
        explanation.setGravity(Gravity.CENTER);
        explanation.setLineSpacing(dp(3), 1.0f);
        LinearLayout.LayoutParams infoParams = matchWrap();
        infoParams.topMargin = dp(18);
        root.addView(explanation, infoParams);

        setContentView(scroll);
        refreshStatus();
    }

    private TextView detailText() {
        TextView view = new TextView(this);
        view.setTextColor(Color.LTGRAY);
        view.setTextSize(13);
        view.setGravity(Gravity.CENTER);
        return view;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams buttonParams(int topMarginDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(54));
        p.topMargin = dp(topMarginDp);
        return p;
    }

    private Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTextSize(13);
        b.setAllCaps(false);
        b.setMinHeight(dp(54));
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(card));
        return b;
    }

    private void startRotation() {
        if (!Settings.System.canWrite(this)) {
            openWriteSettings();
            return;
        }
        Intent service = new Intent(this, RotationService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(service);
        else startService(service);
        statusText.setText("STARTING…");
        statusText.postDelayed(this::refreshStatus, 700);
    }

    private void openWriteSettings() {
        Intent intent = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:" + getPackageName()));
        startActivity(intent);
    }

    private boolean isAccessibilityEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) return false;
        String expected = new ComponentName(this, RotationAccessibilityService.class)
                .flattenToString();
        for (String item : enabled.split(":")) {
            if (expected.equalsIgnoreCase(item)) return true;
        }
        return false;
    }

    private void refreshStatus() {
        boolean active = prefs.getBoolean(RotationService.KEY_ACTIVE, false);
        statusText.setText(active ? "● ROTATION ACTIVE" : "○ ROTATION STOPPED");
        writeStatus.setText("System settings access: " +
                (Settings.System.canWrite(this) ? "Granted" : "Not granted"));
        accessibilityStatus.setText("Compatibility helper: " +
                (isAccessibilityEnabled() ? "Enabled" : "Optional · not enabled"));
    }

    @Override protected void onResume() {
        super.onResume();
        if (statusText != null) refreshStatus();
    }
}
