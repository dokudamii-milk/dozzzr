package com.rotationcontroller.app;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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

    private final int bg = Color.rgb(12, 15, 25);
    private final int panel = Color.rgb(27, 33, 48);
    private final int blue = Color.rgb(48, 128, 245);
    private final int muted = Color.rgb(174, 182, 198);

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
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(bg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(28));
        root.setBackgroundColor(bg);
        root.setClipChildren(false);
        root.setClipToPadding(false);
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(this);
        title.setText("Rotation Controller");
        title.setTextColor(Color.WHITE);
        title.setTextSize(27);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setIncludeFontPadding(true);
        root.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("Automatic screen orientation");
        subtitle.setTextColor(muted);
        subtitle.setTextSize(15);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sub = matchWrap();
        sub.topMargin = dp(5);
        root.addView(subtitle, sub);

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setGravity(Gravity.CENTER);
        statusCard.setPadding(dp(16), dp(22), dp(16), dp(22));
        statusCard.setBackground(rounded(panel, 12));
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.topMargin = dp(24);
        statusParams.bottomMargin = dp(20);
        root.addView(statusCard, statusParams);

        statusText = new TextView(this);
        statusText.setTextColor(Color.WHITE);
        statusText.setTextSize(21);
        statusText.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        statusText.setGravity(Gravity.CENTER);
        statusText.setIncludeFontPadding(true);
        statusCard.addView(statusText, matchWrap());

        writeStatus = detailText();
        LinearLayout.LayoutParams writeInfo = matchWrap();
        writeInfo.topMargin = dp(12);
        statusCard.addView(writeStatus, writeInfo);

        accessibilityStatus = detailText();
        LinearLayout.LayoutParams accessInfo = matchWrap();
        accessInfo.topMargin = dp(5);
        statusCard.addView(accessibilityStatus, accessInfo);

        Button writeButton = button("Open system settings access", panel, 16);
        writeButton.setOnClickListener(v -> openWriteSettings());
        root.addView(writeButton, buttonParams(0));

        Button accessibilityButton = button("Enable compatibility helper", panel, 16);
        accessibilityButton.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(accessibilityButton, buttonParams(10));

        Button start = button("START AUTO ROTATION", blue, 17);
        start.setOnClickListener(v -> startRotation());
        root.addView(start, buttonParams(22));

        Button stop = button("STOP ROTATION", panel, 17);
        stop.setOnClickListener(v -> {
            stopService(new Intent(this, RotationService.class));
            statusText.setText("STOPPING…");
            statusText.postDelayed(this::refreshStatus, 600);
        });
        root.addView(stop, buttonParams(10));

        TextView explanation = new TextView(this);
        explanation.setText("The sensor service follows your phone's physical orientation in all four directions. Keep it running for automatic rotation.\n\nThe optional compatibility helper can reapply rotation when apps change. Android may still block apps that explicitly lock their own orientation.");
        explanation.setTextColor(muted);
        explanation.setTextSize(14);
        explanation.setGravity(Gravity.CENTER);
        explanation.setLineSpacing(dp(4), 1.0f);
        explanation.setIncludeFontPadding(true);
        LinearLayout.LayoutParams info = matchWrap();
        info.topMargin = dp(28);
        info.leftMargin = dp(4);
        info.rightMargin = dp(4);
        root.addView(explanation, info);

        setContentView(scroll);
        refreshStatus();
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private TextView detailText() {
        TextView view = new TextView(this);
        view.setTextColor(muted);
        view.setTextSize(13);
        view.setGravity(Gravity.CENTER);
        view.setIncludeFontPadding(true);
        return view;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams buttonParams(int topMarginDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(topMarginDp);
        return p;
    }

    private Button button(String text, int color, int textSize) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTextSize(textSize);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(true);
        b.setMinHeight(dp(64));
        b.setMinimumHeight(dp(64));
        b.setMinWidth(0);
        b.setPadding(dp(16), dp(12), dp(16), dp(12));
        b.setBackground(rounded(color, 9));
        b.setStateListAnimator(null);
        b.setClipToOutline(true);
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
        statusText.postDelayed(this::refreshStatus, 900);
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
        statusText.setText(active ? "● ROTATION ACTIVE" : "○ ROTATION INACTIVE");
        statusText.setTextColor(active ? Color.rgb(112, 220, 160) : Color.WHITE);
        writeStatus.setText("System settings access: " +
                (Settings.System.canWrite(this) ? "Granted" : "Not granted"));
        accessibilityStatus.setText("Compatibility helper: " +
                (isAccessibilityEnabled() ? "Enabled" : "Not enabled (optional)"));
    }

    @Override protected void onResume() {
        super.onResume();
        if (statusText != null) refreshStatus();
    }
}
