package com.pocketbot.server;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.pocketbot.server.core.BotConfig;
import com.pocketbot.server.core.ErrorLogger;
import com.pocketbot.server.core.I18n;
import com.pocketbot.server.core.Models;
import com.pocketbot.server.data.SqliteBotStorage;
import com.pocketbot.server.net.TelegramHttpClient;
import com.pocketbot.server.service.BotForegroundService;

public class MainActivity extends AppCompatActivity {
    private static final int COLOR_PRIMARY = 0xFF0F766E;
    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_GREEN = 0xFF0F766E;
    private static final int COLOR_RED = 0xFFBE123C;

    private SharedPreferences prefs;
    private SqliteBotStorage storage;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private String currentLang = I18n.EN;

    private ScrollView rootScroll;
    private TextView tvAppTitle, tvAppSubtitle, tvCardLang, tvCardSetup, tvCardServer, tvCardFeatures;
    private TextView tvBotIdentity, tvServerStatus, tvServerMeta;
    private Button btnLangEn, btnLangRu, btnLangFa;
    private Button btnVerifySave, btnToggleServer, btnBatteryOpt, btnCopyErrors;
    private EditText etBotToken, etOwnerId, etCurrency;
    private Switch swAllowMessages, swInBotDelivery, swNotifyStart;

    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            updateServerUi();
            uiHandler.postDelayed(this, 1500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(BotConfig.PREFS_NAME, MODE_PRIVATE);
        storage = SqliteBotStorage.getInstance(this);
        currentLang = I18n.normalize(prefs.getString(BotConfig.PREF_LANGUAGE, BotConfig.DEFAULT_LANGUAGE));

        bindViews();
        loadSavedValues();
        applyLanguage(currentLang);
        wireActions();
        requestNotifPermissionIfNeeded();
        updateServerUi();
    }

    private void bindViews() {
        rootScroll = findViewById(R.id.rootScroll);
        tvAppTitle = findViewById(R.id.tvAppTitle);
        tvAppSubtitle = findViewById(R.id.tvAppSubtitle);
        tvCardLang = findViewById(R.id.tvCardLang);
        tvCardSetup = findViewById(R.id.tvCardSetup);
        tvCardServer = findViewById(R.id.tvCardServer);
        tvCardFeatures = findViewById(R.id.tvCardFeatures);
        tvBotIdentity = findViewById(R.id.tvBotIdentity);
        tvServerStatus = findViewById(R.id.tvServerStatus);
        tvServerMeta = findViewById(R.id.tvServerMeta);

        btnLangEn = findViewById(R.id.btnLangEn);
        btnLangRu = findViewById(R.id.btnLangRu);
        btnLangFa = findViewById(R.id.btnLangFa);
        btnVerifySave = findViewById(R.id.btnVerifySave);
        btnToggleServer = findViewById(R.id.btnToggleServer);
        btnBatteryOpt = findViewById(R.id.btnBatteryOpt);
        btnCopyErrors = findViewById(R.id.btnCopyErrors);

        etBotToken = findViewById(R.id.etBotToken);
        etOwnerId = findViewById(R.id.etOwnerId);
        etCurrency = findViewById(R.id.etCurrency);

        swAllowMessages = findViewById(R.id.swAllowMessages);
        swInBotDelivery = findViewById(R.id.swInBotDelivery);
        swNotifyStart = findViewById(R.id.swNotifyStart);
    }

    private void loadSavedValues() {
        etBotToken.setText(prefs.getString(BotConfig.PREF_BOT_TOKEN, ""));
        long ownerId = prefs.getLong(BotConfig.PREF_OWNER_ID, 0L);
        if (ownerId > 0) etOwnerId.setText(String.valueOf(ownerId));
        etCurrency.setText(storage.getSetting(BotConfig.KEY_CURRENCY, BotConfig.DEFAULT_CURRENCY));

        String savedBot = prefs.getString(BotConfig.PREF_BOT_USERNAME, "");
        if (!savedBot.isEmpty()) {
            tvBotIdentity.setVisibility(View.VISIBLE);
            tvBotIdentity.setText(I18n.tf(currentLang, "status_bot_saved", savedBot));
        }

        swAllowMessages.setChecked("1".equals(storage.getSetting(
                BotConfig.KEY_ALLOW_USER_MESSAGES, BotConfig.DEFAULT_ALLOW_USER_MESSAGES)));
        swInBotDelivery.setChecked(BotConfig.DELIVERY_IN_BOT.equals(storage.getSetting(
                BotConfig.KEY_DELIVERY_MODE, BotConfig.DEFAULT_DELIVERY_MODE)));
        swNotifyStart.setChecked("1".equals(storage.getSetting(
                BotConfig.KEY_NOTIFY_USERS_ON_START, BotConfig.DEFAULT_NOTIFY_USERS_ON_START)));
    }

    private void applyLanguage(String lang) {
        currentLang = I18n.normalize(lang);
        prefs.edit().putString(BotConfig.PREF_LANGUAGE, currentLang).apply();

        int dir = I18n.isRtl(currentLang) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR;
        rootScroll.setLayoutDirection(dir);

        tvAppTitle.setText(I18n.t(currentLang, "app_title"));
        tvAppSubtitle.setText(I18n.t(currentLang, "app_subtitle"));
        tvCardLang.setText(I18n.t(currentLang, "card_language"));
        tvCardSetup.setText(I18n.t(currentLang, "card_setup"));
        tvCardServer.setText(I18n.t(currentLang, "card_server"));
        tvCardFeatures.setText(I18n.t(currentLang, "card_features"));

        etBotToken.setHint(I18n.t(currentLang, "hint_token"));
        etOwnerId.setHint(I18n.t(currentLang, "hint_owner_id"));
        etCurrency.setHint(I18n.t(currentLang, "hint_currency"));
        btnVerifySave.setText(I18n.t(currentLang, "btn_test_save"));
        btnBatteryOpt.setText(I18n.t(currentLang, "btn_battery_opt"));

        swAllowMessages.setText(I18n.t(currentLang, "sw_allow_messages"));
        swInBotDelivery.setText(I18n.t(currentLang, "sw_in_bot_delivery"));
        swNotifyStart.setText(I18n.t(currentLang, "sw_notify_start"));

        String savedBot = prefs.getString(BotConfig.PREF_BOT_USERNAME, "");
        if (!savedBot.isEmpty()) {
            tvBotIdentity.setVisibility(View.VISIBLE);
            tvBotIdentity.setText(I18n.tf(currentLang, "status_bot_saved", savedBot));
        }

        styleLangButton(btnLangEn, I18n.EN.equals(currentLang));
        styleLangButton(btnLangRu, I18n.RU.equals(currentLang));
        styleLangButton(btnLangFa, I18n.FA.equals(currentLang));
        updateServerUi();
    }

    private void styleLangButton(Button b, boolean active) {
        if (active) {
            b.setBackgroundTintList(ColorStateList.valueOf(COLOR_PRIMARY));
            b.setTextColor(COLOR_WHITE);
        } else {
            b.setBackgroundTintList(ColorStateList.valueOf(0xFFE6FFFA));
            b.setTextColor(COLOR_PRIMARY);
        }
    }

    private void wireActions() {
        btnLangEn.setOnClickListener(v -> applyLanguage(I18n.EN));
        btnLangRu.setOnClickListener(v -> applyLanguage(I18n.RU));
        btnLangFa.setOnClickListener(v -> applyLanguage(I18n.FA));

        btnVerifySave.setOnClickListener(v -> {
            String token = etBotToken.getText().toString().trim();
            String ownerRaw = etOwnerId.getText().toString().trim();
            String curr = etCurrency.getText().toString().trim();
            if (curr.isEmpty()) curr = BotConfig.DEFAULT_CURRENCY;

            long ownerId;
            try {
                ownerId = Long.parseLong(ownerRaw);
            } catch (NumberFormatException e) {
                Toast.makeText(this, I18n.t(currentLang, "toast_invalid_owner"), Toast.LENGTH_LONG).show();
                return;
            }
            if (ownerId <= 0) {
                Toast.makeText(this, I18n.t(currentLang, "toast_invalid_owner"), Toast.LENGTH_LONG).show();
                return;
            }
            if (token.isEmpty()) {
                Toast.makeText(this, I18n.t(currentLang, "status_missing_cfg"), Toast.LENGTH_LONG).show();
                return;
            }

            final String finalCurr = curr;
            btnVerifySave.setEnabled(false);
            new Thread(() -> {
                Models.BotInfo info = new TelegramHttpClient(token).getMe();
                runOnUiThread(() -> {
                    btnVerifySave.setEnabled(true);
                    if (info.ok) {
                        prefs.edit()
                                .putString(BotConfig.PREF_BOT_TOKEN, token)
                                .putString(BotConfig.PREF_BOT_USERNAME, info.username)
                                .putLong(BotConfig.PREF_OWNER_ID, ownerId)
                                .apply();
                        storage.setSetting(BotConfig.KEY_CURRENCY, finalCurr);
                        tvBotIdentity.setVisibility(View.VISIBLE);
                        tvBotIdentity.setText(I18n.tf(currentLang, "status_bot_saved", info.username));
                        Toast.makeText(this, I18n.t(currentLang, "toast_saved"), Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, I18n.tf(currentLang, "toast_invalid_token", info.error), Toast.LENGTH_LONG).show();
                    }
                });
            }).start();
        });

        btnToggleServer.setOnClickListener(v -> {
            if (BotForegroundService.isRunning) {
                stopService(new Intent(this, BotForegroundService.class));
                prefs.edit().putBoolean(BotConfig.PREF_AUTO_START, false).apply();
            } else {
                String token = prefs.getString(BotConfig.PREF_BOT_TOKEN, "").trim();
                long ownerId = prefs.getLong(BotConfig.PREF_OWNER_ID, 0L);
                if (token.isEmpty() || ownerId <= 0) {
                    Toast.makeText(this, I18n.t(currentLang, "status_missing_cfg"), Toast.LENGTH_LONG).show();
                    return;
                }
                prefs.edit().putBoolean(BotConfig.PREF_AUTO_START, true).apply();
                Intent svc = new Intent(this, BotForegroundService.class);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(svc);
                } else {
                    startService(svc);
                }
            }
            uiHandler.postDelayed(this::updateServerUi, 400);
        });

        btnBatteryOpt.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
                if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
                    Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    i.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } else {
                    Toast.makeText(this, I18n.t(currentLang, "toast_battery_ok"), Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnCopyErrors.setOnClickListener(v -> {
            String report = ErrorLogger.getLastHourReport();
            if (report.isEmpty()) {
                Toast.makeText(this, I18n.t(currentLang, "toast_no_errors"), Toast.LENGTH_SHORT).show();
                return;
            }
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("PocketBot Errors", report));
                Toast.makeText(this, I18n.tf(currentLang, "toast_errors_copied", ErrorLogger.countLastHour()), Toast.LENGTH_SHORT).show();
            }
        });

        swAllowMessages.setOnCheckedChangeListener((btn, checked) ->
                storage.setSetting(BotConfig.KEY_ALLOW_USER_MESSAGES, checked ? "1" : "0"));

        swInBotDelivery.setOnCheckedChangeListener((btn, checked) ->
                storage.setSetting(BotConfig.KEY_DELIVERY_MODE, checked ? BotConfig.DELIVERY_IN_BOT : BotConfig.DELIVERY_MANUAL_DM));

        swNotifyStart.setOnCheckedChangeListener((btn, checked) ->
                storage.setSetting(BotConfig.KEY_NOTIFY_USERS_ON_START, checked ? "1" : "0"));
    }

    private void updateServerUi() {
        int errCount = ErrorLogger.countLastHour();
        btnCopyErrors.setText(I18n.t(currentLang, "btn_copy_errors") + " (" + errCount + ")");
        if (BotForegroundService.isRunning) {
            tvServerStatus.setText(I18n.t(currentLang, "status_running"));
            tvServerStatus.setTextColor(COLOR_GREEN);
            btnToggleServer.setText(I18n.t(currentLang, "btn_stop_server"));
            long mins = (System.currentTimeMillis() - BotForegroundService.startedAtMs) / 60000L;
            tvServerMeta.setText(I18n.t(currentLang, BotForegroundService.lastStatusKey) + " • " + mins + "m");
        } else {
            tvServerStatus.setText(I18n.t(currentLang, "status_stopped"));
            tvServerStatus.setTextColor(COLOR_RED);
            btnToggleServer.setText(I18n.t(currentLang, "btn_start_server"));
            tvServerMeta.setText(I18n.t(currentLang, BotForegroundService.lastStatusKey));
        }
    }

    private void requestNotifPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        uiHandler.post(refreshRunnable);
    }

    @Override
    protected void onPause() {
        uiHandler.removeCallbacks(refreshRunnable);
        super.onPause();
    }
}
