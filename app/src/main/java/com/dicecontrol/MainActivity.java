package com.dicecontrol;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "dice_control_prefs";
    private static final String KEY_ENABLED = "dice_control_enabled";
    private static final String KEY_RANDOM = "dice_random_mode";
    private static final String KEY_VALUE = "dice_value";

    private SharedPreferences prefs;
    private SwitchMaterial switchEnable;
    private SwitchMaterial switchRandom;
    private MaterialButton[] diceButtons;
    private TextView tvStatus;
    private TextView tvSelectedValue;
    private View cardDiceValue;

    private int selectedValue = 6;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        loadSettings();
        initViews();
        setupListeners();
        updateUI();
        writeSharedPrefsReadable();
        writeConfigFile();
    }

    private void loadSettings() {
        selectedValue = Integer.parseInt(prefs.getString(KEY_VALUE, "6"));
    }

    private void initViews() {
        tvStatus = findViewById(R.id.tvStatus);
        tvSelectedValue = findViewById(R.id.tvSelectedValue);
        switchEnable = findViewById(R.id.switchEnable);
        switchRandom = findViewById(R.id.switchRandom);
        cardDiceValue = findViewById(R.id.cardDiceValue);

        diceButtons = new MaterialButton[]{
            findViewById(R.id.btn1),
            findViewById(R.id.btn2),
            findViewById(R.id.btn3),
            findViewById(R.id.btn4),
            findViewById(R.id.btn5),
            findViewById(R.id.btn6),
        };
    }

    private void setupListeners() {
        switchEnable.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveSetting(KEY_ENABLED, isChecked);
            updateUI();
        });

        switchRandom.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveSetting(KEY_RANDOM, isChecked);
            updateUI();
            if (isChecked) {
                Toast.makeText(this, "随机模式已开启", Toast.LENGTH_SHORT).show();
            }
        });

        for (int i = 0; i < diceButtons.length; i++) {
            final int value = i + 1;
            diceButtons[i].setOnClickListener(v -> {
                selectedValue = value;
                saveSetting(KEY_VALUE, String.valueOf(value));
                updateDiceButtons();
                updateStatus();
                Toast.makeText(this, "骰子点数设为: " + value, Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void updateUI() {
        boolean enabled = switchEnable.isChecked();
        boolean random = switchRandom.isChecked();

        switchRandom.setEnabled(enabled);
        cardDiceValue.setAlpha(enabled && !random ? 1.0f : 0.5f);

        for (MaterialButton btn : diceButtons) {
            btn.setEnabled(enabled && !random);
        }

        updateDiceButtons();
        updateStatus();
    }

    private void updateDiceButtons() {
        for (int i = 0; i < diceButtons.length; i++) {
            int value = i + 1;
            if (value == selectedValue && !switchRandom.isChecked()) {
                diceButtons[i].setBackgroundColor(0xFF1976D2);
                diceButtons[i].setTextColor(0xFFFFFFFF);
            } else {
                diceButtons[i].setBackgroundColor(0x00000000);
                diceButtons[i].setTextColor(0xFF1976D2);
            }
        }

        if (!switchRandom.isChecked()) {
            tvSelectedValue.setText("当前选择: " + selectedValue);
        } else {
            tvSelectedValue.setText("当前选择: 随机");
        }
    }

    private void updateStatus() {
        if (!switchEnable.isChecked()) {
            tvStatus.setText("未激活");
            tvStatus.setTextColor(0xFF999999);
        } else if (switchRandom.isChecked()) {
            tvStatus.setText("随机模式");
            tvStatus.setTextColor(0xFF4CAF50);
        } else {
            tvStatus.setText("已激活 - 点数: " + selectedValue);
            tvStatus.setTextColor(0xFF1976D2);
        }
    }

    private void saveSetting(String key, String value) {
        prefs.edit().putString(key, value).apply();
        writeSharedPrefsReadable();
        writeConfigFile();
    }

    private void saveSetting(String key, boolean value) {
        prefs.edit().putBoolean(key, value).apply();
        writeSharedPrefsReadable();
        writeConfigFile();
    }

    /**
     * 将 SharedPreferences XML 文件权限改为全局可读
     */
    private void writeSharedPrefsReadable() {
        try {
            java.io.File prefsDir = new java.io.File(getApplicationInfo().dataDir, "shared_prefs");
            java.io.File prefsFile = new java.io.File(prefsDir, PREFS_NAME + ".xml");
            if (prefsFile.exists()) {
                prefsFile.setReadable(true, false);
            }
        } catch (Throwable ignored) {}
    }

    /**
     * 写入纯文本配置文件到 /sdcard 根目录
     * hook 端直接用 java.io.File 读取，不依赖 XSharedPreferences
     * 格式: "enabled|diceValue"
     */
    private void writeConfigFile() {
        try {
            boolean enabled = switchEnable.isChecked();
            String value = prefs.getString(KEY_VALUE, "6");
            String config = (enabled ? "1" : "0") + "|" + value;

            java.io.File file = new java.io.File("/sdcard/dice_control_config.txt");
            java.io.FileWriter writer = new java.io.FileWriter(file);
            writer.write(config);
            writer.close();
            file.setReadable(true, false);
        } catch (Throwable t) {
            // 写入失败静默忽略，hook 端会用默认值
        }
    }
}
