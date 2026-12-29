package com.rotationcontroller.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private TextView statusText;
    private TextView permissionText;

    private SharedPreferences prefs;

    private final int background = Color.rgb(15, 18, 28);
    private final int panel = Color.rgb(29, 35, 50);
    private final int blue = Color.rgb(64, 145, 255);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("rotation_controller", MODE_PRIVATE);

        buildInterface();

        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    100
            );
        }
    }

    private void buildInterface() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 35, 24, 24);
        root.setBackgroundColor(background);

        TextView title = new TextView(this);
        title.setText("Rotation Controller");
        title.setTextColor(Color.WHITE);
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, android.graphics.Typeface.BOLD);

        root.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 75
        ));

        TextView subtitle = new TextView(this);
        subtitle.setText("Automatic screen orientation");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);

        root.addView(subtitle);

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setGravity(Gravity.CENTER);
        statusCard.setPadding(15, 25, 15, 25);
        statusCard.setBackgroundColor(panel);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 150
                );

        cardParams.setMargins(0, 35, 0, 20);
        root.addView(statusCard, cardParams);

        statusText = new TextView(this);
        statusText.setTextColor(Color.WHITE);
        statusText.setTextSize(22);
        statusText.setTypeface(null, android.graphics.Typeface.BOLD);
        statusText.setGravity(Gravity.CENTER);

        statusCard.addView(statusText);

        permissionText = new TextView(this);
        permissionText.setTextColor(Color.LTGRAY);
        permissionText.setTextSize(13);
        permissionText.setGravity(Gravity.CENTER);
        permissionText.setPadding(0, 12, 0, 0);

        root.addView(permissionText);

        Button permissionButton = createButton(
                "Grant system settings permission"
        );

        permissionButton.setOnClickListener(v -> openSettingsPermission());

        root.addView(permissionButton);

        Button startButton = createButton("START AUTO SENSOR");
        startButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(blue)
        );

        startButton.setOnClickListener(v -> startRotation());

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 58
                );

        buttonParams.setMargins(0, 25, 0, 10);
        root.addView(startButton, buttonParams);

        Button stopButton = createButton("STOP ROTATION");
        stopButton.setOnClickListener(v -> stopRotation());

        root.addView(stopButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 58
        ));

        TextView info = new TextView(this);
        info.setText(
                "\nSupports portrait, reverse portrait,\n" +
                "landscape and reverse landscape.\n\n" +
                "Rotation runs through an Android foreground service."
        );
        info.setTextColor(Color.GRAY);
        info.setTextSize(13);
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, 35, 0, 0);

        root.addView(info);

        setContentView(root);

        updateStatus();
    }

    private Button createButton(String label) {

        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(Color.WHITE);
        button.setTextSize(13);
        button.setAllCaps(false);
        button.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(panel)
        );

        return button;
    }

    private void startRotation() {

        if (!Settings.System.canWrite(this)) {
            openSettingsPermission();
            return;
        }

        Intent serviceIntent = new Intent(this, RotationService.class);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        statusText.setText("STARTING...");
    }

    private void stopRotation() {

        stopService(new Intent(this, RotationService.class));

        statusText.setText("STOPPED");
    }

    private void openSettingsPermission() {

        Intent intent = new Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:" + getPackageName())
        );

        startActivity(intent);
    }

    private void updateStatus() {

        boolean active = prefs.getBoolean("active", false);
        boolean permitted = Settings.System.canWrite(this);

        statusText.setText(active ? "● ACTIVE" : "○ INACTIVE");

        permissionText.setText(
                permitted
                        ? "System settings permission granted"
                        : "System settings permission required"
        );
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (statusText != null) {
            updateStatus();
        }
    }
}
