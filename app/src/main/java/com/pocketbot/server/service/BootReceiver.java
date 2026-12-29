package com.pocketbot.server.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import com.pocketbot.server.core.BotConfig;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action) || "android.intent.action.QUICKBOOT_POWERON".equals(action)) {
            SharedPreferences prefs = context.getSharedPreferences(BotConfig.PREFS_NAME, Context.MODE_PRIVATE);
            boolean autoStart = prefs.getBoolean(BotConfig.PREF_AUTO_START, false);
            String token = prefs.getString(BotConfig.PREF_BOT_TOKEN, "").trim();
            long ownerId = prefs.getLong(BotConfig.PREF_OWNER_ID, 0L);
            if (autoStart && !token.isEmpty() && ownerId > 0) {
                Intent svc = new Intent(context, BotForegroundService.class);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(svc);
                } else {
                    context.startService(svc);
                }
            }
        }
    }
}
