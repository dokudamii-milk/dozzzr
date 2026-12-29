package com.rotationcontroller.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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
    }

    private void buildInterface() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(background);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 28, 24, 24);
        root.setBackgroundColor(background);
        scrollView.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        TextView title = new TextView(this);
        title.setText("Rotation Controller");
        title.setTextColor(Color.WHITE);
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 72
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
        statusCard.setPadding(15, 22, 15, 22);
        statusCard.setBackgroundColor(panel);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 142
        );
        cardParams.setMargins(0, 28, 0, 16);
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

        Button permissionButton = createButton("Open system settings access");
        permissionButton.setOnClickListener(v -> openSettingsPermission());
        root.addView(permissionButton);

        Button startButton = createButton("START AUTO SENSOR");
        startButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(blue)
        );
        startButton.setOnClickListener(v -> startRotation());
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 58
        );
        buttonParams.setMargins(0, 24, 0, 10);
        root.addView(startButton, buttonParams);

        Button stopButton = createButton("STOP ROTATION");
        stopButton.setOnClickListener(v -> {
            stopService(new Intent(this, RotationService.class));
            statusText.setText("STOPPING...");
            statusText.postDelayed(this::updateStatus, 350);
        });
        root.addView(stopButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 58
        ));

        TextView info = new TextView(this);
        info.setText(
                "\nSupports portrait, reverse portrait, landscape and reverse landscape.\n\n" +
                "The service follows the phone's physical orientation while it is running.\n\n" +
                "Some apps and system screens enforce their own orientation. Android may not " +
                "allow this app to override those app-specific locks."
        );
        info.setTextColor(Color.GRAY);
        info.setTextSize(13);
        info.setGravity(Gravity.CENTER);
        info.setPadding(4, 28, 4, 12);
        root.addView(info);

        setContentView(scrollView);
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
        statusText.postDelayed(this::updateStatus, 500);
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
                        ? "System settings access: granted"
                        : "System settings access is required to control rotation"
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
