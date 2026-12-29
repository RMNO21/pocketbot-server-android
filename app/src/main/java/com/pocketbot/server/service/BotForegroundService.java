package com.pocketbot.server.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import androidx.core.app.NotificationCompat;

import com.pocketbot.server.MainActivity;
import com.pocketbot.server.R;
import com.pocketbot.server.core.BotConfig;
import com.pocketbot.server.core.BotEngine;
import com.pocketbot.server.core.ErrorLogger;
import com.pocketbot.server.core.I18n;
import com.pocketbot.server.data.SqliteBotStorage;
import com.pocketbot.server.net.TelegramHttpClient;

import org.json.JSONArray;
import org.json.JSONObject;

public class BotForegroundService extends Service {
    public static final String CHANNEL_ID = "pocketbot_channel";
    public static final int NOTIF_ID = 2001;
    public static volatile boolean isRunning = false;
    public static volatile long startedAtMs = 0L;
    public static volatile String lastStatusKey = "status_stopped";

    private Thread workerThread;
    private volatile boolean keepRunning = false;
    private PowerManager.WakeLock wakeLock;
    private BotEngine engine;
    private TelegramHttpClient client;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        SharedPreferences prefs = getSharedPreferences(BotConfig.PREFS_NAME, MODE_PRIVATE);
        String token = prefs.getString(BotConfig.PREF_BOT_TOKEN, "").trim();
        long ownerId = prefs.getLong(BotConfig.PREF_OWNER_ID, 0L);
        String lang = I18n.normalize(prefs.getString(BotConfig.PREF_LANGUAGE, BotConfig.DEFAULT_LANGUAGE));

        if (token.isEmpty() || ownerId <= 0) {
            lastStatusKey = "status_missing_cfg";
            isRunning = false;
            stopSelf();
            return START_NOT_STICKY;
        }

        if (!keepRunning) {
            SqliteBotStorage storage = SqliteBotStorage.getInstance(this);
            client = new TelegramHttpClient(token);
            engine = new BotEngine(storage, client, ownerId, lang);

            keepRunning = true;
            isRunning = true;
            startedAtMs = System.currentTimeMillis();
            lastStatusKey = "status_connecting";
            startForeground(NOTIF_ID, buildNotification(I18n.t(lang, "status_connecting")));
            acquireWakeLock();
            startPollingLoop();
        } else if (engine != null) {
            engine.setOwnerId(ownerId);
            engine.setLanguage(lang);
        }
        return START_STICKY;
    }

    private void startPollingLoop() {
        workerThread = new Thread(() -> {
            try {
                engine.onServerStarted();
            } catch (Exception e) {
                ErrorLogger.log("SERVER_START", e);
            }

            long offset = 0;
            while (keepRunning) {
                try {
                    SharedPreferences prefs = getSharedPreferences(BotConfig.PREFS_NAME, MODE_PRIVATE);
                    engine.setLanguage(prefs.getString(BotConfig.PREF_LANGUAGE, BotConfig.DEFAULT_LANGUAGE));
                    engine.setOwnerId(prefs.getLong(BotConfig.PREF_OWNER_ID, 0L));

                    JSONObject resp = client.getUpdates(offset, 25);
                    if (resp.optBoolean("ok", false)) {
                        lastStatusKey = "status_connected";
                        JSONArray results = resp.optJSONArray("result");
                        if (results != null) {
                            for (int i = 0; i < results.length(); i++) {
                                JSONObject upd = results.getJSONObject(i);
                                long updId = upd.optLong("update_id", 0);
                                if (updId >= offset) offset = updId + 1;
                                processUpdate(upd);
                            }
                        }
                    } else {
                        lastStatusKey = "status_conn_error";
                        sleepQuiet(3000);
                    }
                } catch (Exception e) {
                    ErrorLogger.log("POLL_LOOP", e);
                    lastStatusKey = "status_conn_error";
                    sleepQuiet(4000);
                }
            }
            isRunning = false;
            lastStatusKey = "status_stopped";
        }, "PocketBotPolling");
        workerThread.start();
    }

    private void processUpdate(JSONObject upd) {
        try {
            if (upd.has("callback_query")) {
                JSONObject cq = upd.getJSONObject("callback_query");
                String cqId = cq.optString("id", "");
                JSONObject from = cq.optJSONObject("from");
                long userId = from != null ? from.optLong("id", 0) : 0;
                String firstName = from != null ? from.optString("first_name", "") : "";
                String username = from != null ? from.optString("username", "") : "";
                JSONObject msg = cq.optJSONObject("message");
                long msgId = msg != null ? msg.optLong("message_id", 0) : 0;
                String data = cq.optString("data", "");
                if (userId > 0) engine.handleCallbackQuery(cqId, userId, firstName, username, msgId, data);
                return;
            }
            if (upd.has("message")) {
                JSONObject msg = upd.getJSONObject("message");
                JSONObject from = msg.optJSONObject("from");
                if (from == null) return;
                long userId = from.optLong("id", 0);
                String firstName = from.optString("first_name", "");
                String username = from.optString("username", "");

                if (msg.has("photo")) {
                    JSONArray photos = msg.getJSONArray("photo");
                    if (photos.length() > 0) {
                        JSONObject largest = photos.getJSONObject(photos.length() - 1);
                        engine.handlePhotoMessage(userId, firstName, username,
                                largest.optString("file_id", ""), msg.optString("caption", ""));
                        return;
                    }
                }
                if (msg.has("text")) {
                    engine.handleTextMessage(userId, firstName, username, msg.optString("text", ""));
                    return;
                }
                engine.handleUnsupportedMessage(userId, firstName, username);
            }
        } catch (Exception e) {
            ErrorLogger.log("PROCESS_UPDATE", e);
        }
    }

    @Override
    public void onDestroy() {
        keepRunning = false;
        isRunning = false;
        lastStatusKey = "status_stopped";
        if (workerThread != null) workerThread.interrupt();
        releaseWakeLock();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void acquireWakeLock() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm != null && wakeLock == null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PocketBot::WakeLock");
                wakeLock.acquire();
            }
        } catch (Exception e) {
            ErrorLogger.log("WAKELOCK", e);
        }
    }

    private void releaseWakeLock() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
            wakeLock = null;
        } catch (Exception e) {
            ErrorLogger.log("WAKELOCK", e);
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID,
                    "PocketBot Server",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification(String text) {
        Intent i = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(
                this, 0, i,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0
        );
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("PocketBot Server")
                .setContentText(text)
                .setSmallIcon(R.drawable.ic_bot_logo)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }

    private void sleepQuiet(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }
}
