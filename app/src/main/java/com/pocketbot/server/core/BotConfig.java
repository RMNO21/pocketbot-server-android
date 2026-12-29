package com.pocketbot.server.core;

/**
 * Configuration keys and neutral defaults.
 * No bot token, username, or owner ID is hardcoded anywhere in this app.
 * Every operator supplies their own credentials from the in-app Setup screen.
 */
public final class BotConfig {
    private BotConfig() {}

    // SharedPreferences keys (local device config)
    public static final String PREFS_NAME = "pocketbot_prefs";
    public static final String PREF_BOT_TOKEN = "bot_token";
    public static final String PREF_BOT_USERNAME = "bot_username";
    public static final String PREF_OWNER_ID = "owner_id";
    public static final String PREF_LANGUAGE = "app_language"; // "en", "ru", "fa"
    public static final String PREF_AUTO_START = "auto_start";

    // SQLite bot settings keys
    public static final String KEY_WELCOME_TEXT = "welcome_text";
    public static final String KEY_PAYMENT_DETAILS = "payment_details";
    public static final String KEY_PAYMENT_HOLDER = "payment_holder";
    public static final String KEY_CURRENCY = "currency_label";
    public static final String KEY_LOYALTY_ENABLED = "loyalty_enabled";
    public static final String KEY_LOYALTY_PERCENT = "loyalty_percent";
    public static final String KEY_LOYALTY_EXPIRE_DAYS = "loyalty_expire_days";
    public static final String KEY_RECEIPT_RECEIVED_TEXT = "receipt_received_text";
    public static final String KEY_SERVER_READY_TEXT = "server_ready_text";
    public static final String KEY_SERVER_START_COUNT = "server_start_count";
    public static final String KEY_BOT_PAUSED = "bot_paused";

    // Feature toggles
    public static final String KEY_ALLOW_USER_MESSAGES = "allow_user_messages"; // "1" | "0"
    public static final String KEY_DELIVERY_MODE = "delivery_mode"; // "manual_dm" | "in_bot"
    public static final String KEY_NOTIFY_USERS_ON_START = "notify_users_on_start"; // "1" | "0"

    public static final String DELIVERY_MANUAL_DM = "manual_dm";
    public static final String DELIVERY_IN_BOT = "in_bot";

    public static final String DEFAULT_LANGUAGE = "en";
    public static final String DEFAULT_CURRENCY = "USD";
    public static final String DEFAULT_LOYALTY_ENABLED = "1";
    public static final String DEFAULT_LOYALTY_PERCENT = "10";
    public static final String DEFAULT_LOYALTY_EXPIRE_DAYS = "30";
    public static final String DEFAULT_ALLOW_USER_MESSAGES = "1";
    public static final String DEFAULT_DELIVERY_MODE = DELIVERY_IN_BOT;
    public static final String DEFAULT_NOTIFY_USERS_ON_START = "0";
}
