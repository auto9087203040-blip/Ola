package com.example.olaauto;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    public static final String PREFS_NAME = "OlaAutoPrefs";
    public static final String KEY_MIN_FARE = "min_fare";
    public static final String KEY_ENABLED = "enabled";
    private static final int SHIZUKU_REQ_CODE = 1001;

    private TextView tvShizukuStatus;

    private final Shizuku.OnRequestPermissionResultListener permListener = (requestCode, grantResult) -> {
        if (requestCode == SHIZUKU_REQ_CODE) {
            updateShizukuStatus();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        tvShizukuStatus = findViewById(R.id.tvShizukuStatus);
        Button btnGrantShizuku = findViewById(R.id.btnGrantShizuku);
        Button btnOpenAccessibility = findViewById(R.id.btnOpenAccessibility);
        Button btnOpenNotification = findViewById(R.id.btnOpenNotification);
        EditText etMinFare = findViewById(R.id.etMinFare);
        Button btnSaveFare = findViewById(R.id.btnSaveFare);
        Switch switchEnable = findViewById(R.id.switchEnable);

        Shizuku.addRequestPermissionResultListener(permListener);
        updateShizukuStatus();

        btnGrantShizuku.setOnClickListener(v -> {
            if (!Shizuku.pingBinder()) {
                Toast.makeText(this, "முதலில் Shizuku ஆப்பைத் திறந்து Start செய்யவும்!", Toast.LENGTH_LONG).show();
                return;
            }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(SHIZUKU_REQ_CODE);
            } else {
                Toast.makeText(this, "Shizuku அனுமதி ஏற்கனவே உள்ளது!", Toast.LENGTH_SHORT).show();
            }
        });

        btnOpenAccessibility.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        btnOpenNotification.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));

        etMinFare.setText(String.valueOf(prefs.getInt(KEY_MIN_FARE, 100)));
        switchEnable.setChecked(prefs.getBoolean(KEY_ENABLED, true));

        btnSaveFare.setOnClickListener(v -> {
            String txt = etMinFare.getText().toString().trim();
            if (!txt.isEmpty()) {
                int fare = Integer.parseInt(txt);
                prefs.edit().putInt(KEY_MIN_FARE, fare).apply();
                Toast.makeText(this, "₹" + fare + "-க்கு மேல் Auto Accept சேமிக்கப்பட்டது", Toast.LENGTH_SHORT).show();
            }
        });

        switchEnable.setOnCheckedChangeListener((btn, checked) -> {
            prefs.edit().putBoolean(KEY_ENABLED, checked).apply();
            Toast.makeText(this, checked ? "Auto Accept ON" : "Auto Accept OFF", Toast.LENGTH_SHORT).show();
        });
    }

    private void updateShizukuStatus() {
        if (!Shizuku.pingBinder()) {
            tvShizukuStatus.setText("Shizuku நிலை: இயங்கவில்லை (Start Shizuku)");
        } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            tvShizukuStatus.setText("Shizuku நிலை: தயார் (Real Touch ON)");
        } else {
            tvShizukuStatus.setText("Shizuku நிலை: அனுமதி தேவை");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateShizukuStatus();
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permListener);
        super.onDestroy();
    }
}
