package com.rotationcontroller.app;

import android.app.Activity;
import android.app.StatusBarManager;
import android.content.Intent;
import android.content.ComponentName;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView statusText;
    private TextView permissionText;
    private TextView selectedModeText;
    private SharedPreferences prefs;
    private String selectedMode = RotationService.MODE_AUTO;

    private final int bg = Color.rgb(12, 15, 25);
    private final int surface = Color.rgb(25, 31, 45);
    private final int accent = Color.rgb(55, 126, 224);
    private final int text = Color.rgb(239, 242, 248);
    private final int muted = Color.rgb(163, 173, 190);
    private final int outline = Color.rgb(65, 76, 96);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(RotationService.PREFS, MODE_PRIVATE);
        selectedMode = prefs.getString(RotationService.KEY_MODE, RotationService.MODE_AUTO);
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
        root.setPadding(dp(22), dp(28), dp(22), dp(24));
        root.setBackgroundColor(bg);
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(this);
        title.setText("dozzzr");
        title.setTextColor(text);
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("Control orientation across your device");
        subtitle.setTextColor(muted);
        subtitle.setTextSize(13);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sub = matchWrap();
        sub.topMargin = dp(4);
        root.addView(subtitle, sub);

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setGravity(Gravity.CENTER);
        statusCard.setPadding(dp(15), dp(15), dp(15), dp(15));
        statusCard.setBackground(rounded(surface, 14));
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.topMargin = dp(22);
        statusParams.bottomMargin = dp(18);
        root.addView(statusCard, statusParams);

        statusText = new TextView(this);
        statusText.setTextColor(text);
        statusText.setTextSize(17);
        statusText.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        statusText.setGravity(Gravity.CENTER);
        statusCard.addView(statusText, matchWrap());

        permissionText = detailText();
        permissionText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams permissionParams = matchWrap();
        permissionParams.topMargin = dp(8);
        statusCard.addView(permissionText, permissionParams);

        TextView permissionButton = button("Grant system settings access",
                surface, outline, text, false);
        permissionButton.setOnClickListener(v -> openWriteSettings());
        root.addView(permissionButton, buttonParams(0));

        TextView modeHeading = sectionHeading("ORIENTATION MODE");
        LinearLayout.LayoutParams headingParams = matchWrap();
        headingParams.topMargin = dp(24);
        headingParams.bottomMargin = dp(9);
        root.addView(modeHeading, headingParams);

        addModeRow(root, new String[]{"Auto", "Portrait"},
                new String[]{RotationService.MODE_AUTO, RotationService.MODE_PORTRAIT});
        addModeRow(root, new String[]{"Reverse portrait", "Landscape"},
                new String[]{RotationService.MODE_REVERSE_PORTRAIT, RotationService.MODE_LANDSCAPE});
        addModeRow(root, new String[]{"Reverse landscape"},
                new String[]{RotationService.MODE_REVERSE_LANDSCAPE});

        selectedModeText = detailText();
        selectedModeText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams selectedParams = matchWrap();
        selectedParams.topMargin = dp(10);
        root.addView(selectedModeText, selectedParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionsParams = matchWrap();
        actionsParams.topMargin = dp(16);
        root.addView(actions, actionsParams);

        TextView apply = button("Apply mode", accent, accent, Color.WHITE, true);
        apply.setOnClickListener(v -> applySelectedMode());
        LinearLayout.LayoutParams applyParams = new LinearLayout.LayoutParams(0, dp(48), 1f);
        applyParams.rightMargin = dp(5);
        actions.addView(apply, applyParams);

        TextView stop = button("Stop", surface, outline, text, false);
        stop.setOnClickListener(v -> {
            RotationService.stop(this);
            statusText.setText("Stopping…");
            statusText.postDelayed(this::refreshStatus, 700);
        });
        LinearLayout.LayoutParams stopParams = new LinearLayout.LayoutParams(0, dp(48), 0.62f);
        stopParams.leftMargin = dp(5);
        actions.addView(stop, stopParams);

        TextView quickTitle = sectionHeading("QUICK SETTINGS");
        LinearLayout.LayoutParams quickTitleParams = matchWrap();
        quickTitleParams.topMargin = dp(24);
        quickTitleParams.bottomMargin = dp(7);
        root.addView(quickTitle, quickTitleParams);

        TextView quickInfo = detailText();
        quickInfo.setText("Add the dozzzr tile from your phone's Quick Settings edit screen. Tap it to start or stop Auto rotation without opening this app.");
        root.addView(quickInfo, matchWrap());

        TextView addTile = button("Add Quick Settings tile", surface, outline, text, false);
        LinearLayout.LayoutParams addTileParams = buttonParams(10);
        root.addView(addTile, addTileParams);
        addTile.setOnClickListener(v -> requestQuickSettingsTile());

        TextView homeTitle = sectionHeading("WHOLE-DEVICE ROTATION");
        LinearLayout.LayoutParams homeTitleParams = matchWrap();
        homeTitleParams.topMargin = dp(20);
        homeTitleParams.bottomMargin = dp(7);
        root.addView(homeTitle, homeTitleParams);

        TextView homeInfo = detailText();
        homeInfo.setText("Auto mode turns Android's global sensor auto-rotate setting ON and lets Android manage orientation. This is deliberately different from manually forcing USER_ROTATION, which can stop some MIUI launchers from rotating. Fixed modes turn auto-rotate OFF and apply the selected display rotation. Individual apps or MIUI may still impose device-specific restrictions.");
        root.addView(homeInfo, matchWrap());

        setContentView(scroll);
        refreshModeSelection();
        refreshStatus();
    }

    private void addModeRow(LinearLayout root, String[] labels, String[] modes) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowParams = matchWrap();
        rowParams.bottomMargin = dp(8);
        root.addView(row, rowParams);
        for (int i = 0; i < labels.length; i++) {
            final String mode = modes[i];
            TextView item = button(labels[i], surface, outline, text, false);
            item.setTextSize(12);
            item.setOnClickListener(v -> {
                selectedMode = mode;
                refreshModeSelection();
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(46), 1f);
            if (i > 0) p.leftMargin = dp(6);
            row.addView(item, p);
            item.setTag("mode:" + mode);
        }
    }

    private void refreshModeSelection() {
        if (selectedModeText != null) {
            selectedModeText.setText("Selected: " + RotationService.labelForMode(selectedMode));
        }
        updateModeButtons(getWindow().getDecorView());
    }

    private void updateModeButtons(View view) {
        if (view instanceof TextView && view.getTag() instanceof String) {
            String tag = (String) view.getTag();
            if (tag.startsWith("mode:")) {
                boolean selected = tag.substring(5).equals(selectedMode);
                ((TextView) view).setBackground(new RippleDrawable(
                        ColorStateList.valueOf(Color.argb(35, 255, 255, 255)),
                        rounded(selected ? accent : surface, 11), null));
                ((TextView) view).setTextColor(selected ? Color.WHITE : text);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                updateModeButtons(group.getChildAt(i));
            }
        }
    }

    private void requestQuickSettingsTile() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ComponentName component = new ComponentName(this, RotationTileService.class);
            StatusBarManager statusBar = getSystemService(StatusBarManager.class);
            if (statusBar == null) {
                Toast.makeText(this, "Quick Settings tile API is unavailable on this device.", Toast.LENGTH_LONG).show();
                return;
            }
            statusBar.requestAddTileService(
                    component,
                    "dozzzr",
                    Icon.createWithResource(this, android.R.drawable.ic_menu_rotate),
                    getMainExecutor(),
                    result -> {
                        if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED
                                || result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) {
                            Toast.makeText(this, "Quick Settings tile is ready.", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this, "Tile was not added. You can add it from Control Center edit.", Toast.LENGTH_LONG).show();
                        }
                    });
        } else {
            Toast.makeText(this,
                    "Swipe down twice, tap Edit, then drag dozzzr into active tiles.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void applySelectedMode() {
        if (!Settings.System.canWrite(this)) {
            openWriteSettings();
            return;
        }
        RotationService.setMode(this, selectedMode);
        statusText.setText("Applying " + RotationService.labelForMode(selectedMode) + "…");
        statusText.postDelayed(this::refreshStatus, 900);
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
        view.setTextSize(12);
        view.setLineSpacing(dp(3), 1f);
        view.setIncludeFontPadding(true);
        return view;
    }

    private TextView sectionHeading(String label) {
        TextView view = new TextView(this);
        view.setText(label);
        view.setTextColor(muted);
        view.setTextSize(10);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams buttonParams(int topMarginDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        p.topMargin = dp(topMarginDp);
        return p;
    }

    private TextView button(String label, int fill, int stroke, int foreground, boolean primary) {
        TextView view = new TextView(this);
        view.setText(label);
        view.setTextColor(foreground);
        view.setTextSize(13);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setGravity(Gravity.CENTER);
        view.setIncludeFontPadding(true);
        view.setPadding(dp(8), dp(7), dp(8), dp(7));
        view.setMinHeight(dp(46));
        view.setClickable(true);
        view.setFocusable(true);
        GradientDrawable shape = rounded(fill, 11);
        if (!primary) shape.setStroke(dp(1), stroke);
        view.setBackground(new RippleDrawable(
                ColorStateList.valueOf(Color.argb(35, 255, 255, 255)), shape, null));
        view.setContentDescription(label);
        return view;
    }

    private void openWriteSettings() {
        Intent intent = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:" + getPackageName()));
        startActivity(intent);
    }

    private void refreshStatus() {
        boolean active = prefs.getBoolean(RotationService.KEY_ACTIVE, false);
        String mode = prefs.getString(RotationService.KEY_MODE, RotationService.MODE_AUTO);
        RotationService.updateLauncherIcon(this, active);
        statusText.setText(active ? "●  " + RotationService.labelForMode(mode)
                : "○  Rotation inactive");
        statusText.setTextColor(active ? Color.rgb(112, 220, 160) : text);
        permissionText.setText("System settings access  ·  "
                + (Settings.System.canWrite(this) ? "Granted" : "Not granted"));
        selectedMode = mode;
        refreshModeSelection();
    }

    @Override protected void onResume() {
        super.onResume();
        if (statusText != null) refreshStatus();
    }
}
