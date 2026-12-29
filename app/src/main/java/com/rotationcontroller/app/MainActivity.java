package com.rotationcontroller.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView statusText;
    private TextView permissionText;
    private SharedPreferences prefs;

    private final int bg = Color.rgb(12, 15, 25);
    private final int surface = Color.rgb(25, 31, 45);
    private final int accent = Color.rgb(55, 126, 224);
    private final int text = Color.rgb(239, 242, 248);
    private final int muted = Color.rgb(163, 173, 190);
    private final int outline = Color.rgb(65, 76, 96);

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
        root.setPadding(dp(22), dp(30), dp(22), dp(26));
        root.setBackgroundColor(bg);
        root.setClipChildren(false);
        root.setClipToPadding(false);
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(this);
        title.setText("Rotation Controller");
        title.setTextColor(text);
        title.setTextSize(25);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("Automatic screen orientation");
        subtitle.setTextColor(muted);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sub = matchWrap();
        sub.topMargin = dp(4);
        root.addView(subtitle, sub);

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setGravity(Gravity.CENTER);
        statusCard.setPadding(dp(16), dp(16), dp(16), dp(16));
        statusCard.setBackground(rounded(surface, 14));
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.topMargin = dp(24);
        statusParams.bottomMargin = dp(18);
        root.addView(statusCard, statusParams);

        statusText = new TextView(this);
        statusText.setTextColor(text);
        statusText.setTextSize(18);
        statusText.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        statusText.setGravity(Gravity.CENTER);
        statusCard.addView(statusText, matchWrap());

        permissionText = detailText();
        LinearLayout.LayoutParams permissionParams = matchWrap();
        permissionParams.topMargin = dp(9);
        statusCard.addView(permissionText, permissionParams);

        TextView permissionButton = button("Grant system settings access",
                surface, outline, text, false);
        permissionButton.setOnClickListener(v -> openWriteSettings());
        root.addView(permissionButton, buttonParams(0));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionsParams = matchWrap();
        actionsParams.topMargin = dp(10);
        root.addView(actions, actionsParams);

        TextView start = button("Start rotation", accent, accent, Color.WHITE, true);
        start.setOnClickListener(v -> startRotation());
        LinearLayout.LayoutParams startParams = new LinearLayout.LayoutParams(0, dp(48), 1f);
        startParams.rightMargin = dp(5);
        actions.addView(start, startParams);

        TextView stop = button("Stop", surface, outline, text, false);
        stop.setOnClickListener(v -> {
            stopService(new Intent(this, RotationService.class));
            statusText.setText("Stopping…");
            statusText.postDelayed(this::refreshStatus, 700);
        });
        LinearLayout.LayoutParams stopParams = new LinearLayout.LayoutParams(0, dp(48), 0.62f);
        stopParams.leftMargin = dp(5);
        actions.addView(stop, stopParams);

        TextView sectionLabel = new TextView(this);
        sectionLabel.setText("ROTATION BEHAVIOUR");
        sectionLabel.setTextColor(muted);
        sectionLabel.setTextSize(11);
        sectionLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams labelParams = matchWrap();
        labelParams.topMargin = dp(26);
        labelParams.bottomMargin = dp(7);
        root.addView(sectionLabel, labelParams);

        TextView explanation = detailText();
        explanation.setGravity(Gravity.START);
        explanation.setText("Follows the phone's physical orientation in portrait, reverse portrait and both landscape directions while the service is running.");
        root.addView(explanation, matchWrap());

        TextView homeLabel = new TextView(this);
        homeLabel.setText("HOME SCREEN");
        homeLabel.setTextColor(muted);
        homeLabel.setTextSize(11);
        homeLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams homeLabelParams = matchWrap();
        homeLabelParams.topMargin = dp(20);
        homeLabelParams.bottomMargin = dp(7);
        root.addView(homeLabel, homeLabelParams);

        TextView homeInfo = detailText();
        homeInfo.setGravity(Gravity.START);
        homeInfo.setText("Some MIUI launcher versions lock the home screen to portrait. Android does not let a normal app override that lock. To rotate the home screen, enable a landscape option in your launcher (if available) or use a launcher that supports automatic rotation. Some protected system screens may still remain portrait.");
        root.addView(homeInfo, matchWrap());

        setContentView(scroll);
        refreshStatus();
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private TextView detailText() {
        TextView view = new TextView(this);
        view.setTextColor(muted);
        view.setTextSize(13);
        view.setLineSpacing(dp(3), 1f);
        view.setIncludeFontPadding(true);
        return view;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams buttonParams(int topMarginDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        p.topMargin = dp(topMarginDp);
        return p;
    }

    private TextView button(String label, int fill, int stroke, int foreground, boolean primary) {
        TextView view = new TextView(this);
        view.setText(label);
        view.setTextColor(foreground);
        view.setTextSize(14);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setGravity(Gravity.CENTER);
        view.setIncludeFontPadding(true);
        view.setPadding(dp(10), dp(8), dp(10), dp(8));
        view.setMinHeight(dp(48));
        view.setClickable(true);
        view.setFocusable(true);
        GradientDrawable shape = rounded(fill, 11);
        if (!primary) shape.setStroke(dp(1), stroke);
        view.setBackground(new RippleDrawable(
                ColorStateList.valueOf(Color.argb(35, 255, 255, 255)), shape, null));
        view.setContentDescription(label);
        return view;
    }

    private void startRotation() {
        if (!Settings.System.canWrite(this)) {
            openWriteSettings();
            return;
        }
        Intent service = new Intent(this, RotationService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(service);
        else startService(service);
        statusText.setText("Starting…");
        statusText.postDelayed(this::refreshStatus, 900);
    }

    private void openWriteSettings() {
        Intent intent = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:" + getPackageName()));
        startActivity(intent);
    }

    private void refreshStatus() {
        boolean active = prefs.getBoolean(RotationService.KEY_ACTIVE, false);
        statusText.setText(active ? "●  Rotation active" : "○  Rotation inactive");
        statusText.setTextColor(active ? Color.rgb(112, 220, 160) : text);
        permissionText.setText("System settings access  ·  " +
                (Settings.System.canWrite(this) ? "Granted" : "Not granted"));
    }

    @Override protected void onResume() {
        super.onResume();
        if (statusText != null) refreshStatus();
    }
}
