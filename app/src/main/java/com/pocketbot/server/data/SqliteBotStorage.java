package com.pocketbot.server.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.pocketbot.server.core.BotStorage;
import com.pocketbot.server.core.Models;

import java.util.ArrayList;
import java.util.List;

public class SqliteBotStorage extends SQLiteOpenHelper implements BotStorage {
    private static final String DB_NAME = "pocketbot.db";
    private static final int DB_VERSION = 1;
    private static SqliteBotStorage instance;

    public static synchronized SqliteBotStorage getInstance(Context ctx) {
        if (instance == null) {
            instance = new SqliteBotStorage(ctx.getApplicationContext());
        }
        return instance;
    }

    private SqliteBotStorage(Context ctx) {
        super(ctx, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE settings (key TEXT PRIMARY KEY, value TEXT)");
        db.execSQL("CREATE TABLE users (" +
                "user_id INTEGER PRIMARY KEY, first_name TEXT, username TEXT, " +
                "started_at INTEGER, last_seen INTEGER, state TEXT, state_data TEXT, is_admin INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE channels (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, chat_id TEXT UNIQUE, title TEXT, invite_link TEXT, created_at INTEGER)");
        db.execSQL("CREATE TABLE packs (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, price INTEGER, description TEXT, delivery_text TEXT, " +
                "is_active INTEGER DEFAULT 1, sort_order INTEGER DEFAULT 0, created_at INTEGER)");
        db.execSQL("CREATE TABLE discount_codes (" +
                "code TEXT PRIMARY KEY, percent INTEGER, pack_id INTEGER, expires_at INTEGER, max_uses INTEGER, " +
                "used_count INTEGER DEFAULT 0, owner_user_id INTEGER, is_loyalty INTEGER DEFAULT 0, " +
                "created_by INTEGER, created_at INTEGER, is_active INTEGER DEFAULT 1)");
        db.execSQL("CREATE TABLE discount_usage (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, code TEXT, user_id INTEGER, order_id INTEGER, used_at INTEGER)");
        db.execSQL("CREATE TABLE orders (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER, pack_id INTEGER, pack_name TEXT, " +
                "original_price INTEGER, discount_code TEXT, discount_percent INTEGER, final_price INTEGER, " +
                "status TEXT, receipt_file_id TEXT, receipt_caption TEXT, created_at INTEGER, updated_at INTEGER, reviewed_by INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    }

    @Override
    public synchronized String getSetting(String key, String defaultValue) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT value FROM settings WHERE key=?", new String[]{key})) {
            if (c.moveToFirst()) return c.getString(0);
        }
        return defaultValue;
    }

    @Override
    public synchronized void setSetting(String key, String value) {
        ContentValues cv = new ContentValues();
        cv.put("key", key);
        cv.put("value", value == null ? "" : value);
        getWritableDatabase().insertWithOnConflict("settings", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    @Override
    public synchronized Models.User getOrCreateUser(long userId, String firstName, String username) {
        long now = System.currentTimeMillis();
        Models.User existing = getUser(userId);
        if (existing != null) {
            ContentValues cv = new ContentValues();
            cv.put("first_name", firstName == null ? existing.firstName : firstName);
            cv.put("username", username == null ? existing.username : username);
            cv.put("last_seen", now);
            getWritableDatabase().update("users", cv, "user_id=?", new String[]{String.valueOf(userId)});
            existing.firstName = cv.getAsString("first_name");
            existing.username = cv.getAsString("username");
            existing.lastSeen = now;
            return existing;
        }
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put("first_name", firstName == null ? "" : firstName);
        cv.put("username", username == null ? "" : username);
        cv.put("started_at", now);
        cv.put("last_seen", now);
        cv.put("state", "");
        cv.put("state_data", "");
        cv.put("is_admin", 0);
        getWritableDatabase().insert("users", null, cv);
        return getUser(userId);
    }

    @Override
    public synchronized Models.User getUser(long userId) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM users WHERE user_id=?", new String[]{String.valueOf(userId)})) {
            if (c.moveToFirst()) return mapUser(c);
        }
        return null;
    }

    @Override
    public synchronized void updateUserState(long userId, String state, String stateData) {
        ContentValues cv = new ContentValues();
        cv.put("state", state == null ? "" : state);
        cv.put("state_data", stateData == null ? "" : stateData);
        getWritableDatabase().update("users", cv, "user_id=?", new String[]{String.valueOf(userId)});
    }

    @Override
    public synchronized void setUserAdmin(long userId, boolean isAdmin) {
        Models.User u = getUser(userId);
        if (u == null) {
            getOrCreateUser(userId, "Admin", "");
        }
        ContentValues cv = new ContentValues();
        cv.put("is_admin", isAdmin ? 1 : 0);
        getWritableDatabase().update("users", cv, "user_id=?", new String[]{String.valueOf(userId)});
    }

    @Override
    public synchronized List<Models.User> getAllUsers() {
        List<Models.User> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM users ORDER BY last_seen DESC", null)) {
            while (c.moveToNext()) list.add(mapUser(c));
        }
        return list;
    }

    @Override
    public synchronized List<Models.User> getSecondaryAdmins() {
        List<Models.User> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM users WHERE is_admin=1", null)) {
            while (c.moveToNext()) list.add(mapUser(c));
        }
        return list;
    }

    @Override
    public synchronized int countUsers() {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM users", null)) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        return 0;
    }

    private Models.User mapUser(Cursor c) {
        Models.User u = new Models.User();
        u.userId = c.getLong(c.getColumnIndexOrThrow("user_id"));
        u.firstName = c.getString(c.getColumnIndexOrThrow("first_name"));
        u.username = c.getString(c.getColumnIndexOrThrow("username"));
        u.startedAt = c.getLong(c.getColumnIndexOrThrow("started_at"));
        u.lastSeen = c.getLong(c.getColumnIndexOrThrow("last_seen"));
        u.state = c.getString(c.getColumnIndexOrThrow("state"));
        u.stateData = c.getString(c.getColumnIndexOrThrow("state_data"));
        u.isAdmin = c.getInt(c.getColumnIndexOrThrow("is_admin")) == 1;
        return u;
    }

    @Override
    public synchronized long addChannel(String chatId, String title, String inviteLink) {
        ContentValues cv = new ContentValues();
        cv.put("chat_id", chatId.trim());
        cv.put("title", title == null ? "" : title.trim());
        cv.put("invite_link", inviteLink == null ? "" : inviteLink.trim());
        cv.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insertWithOnConflict("channels", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    @Override
    public synchronized boolean removeChannel(long id) {
        return getWritableDatabase().delete("channels", "id=?", new String[]{String.valueOf(id)}) > 0;
    }

    @Override
    public synchronized List<Models.Channel> getChannels() {
        List<Models.Channel> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM channels ORDER BY id ASC", null)) {
            while (c.moveToNext()) {
                Models.Channel ch = new Models.Channel();
                ch.id = c.getLong(c.getColumnIndexOrThrow("id"));
                ch.chatId = c.getString(c.getColumnIndexOrThrow("chat_id"));
                ch.title = c.getString(c.getColumnIndexOrThrow("title"));
                ch.inviteLink = c.getString(c.getColumnIndexOrThrow("invite_link"));
                ch.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
                list.add(ch);
            }
        }
        return list;
    }

    @Override
    public synchronized long addPack(String name, long price, String description, String deliveryText) {
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        cv.put("price", price);
        cv.put("description", description == null ? "" : description.trim());
        cv.put("delivery_text", deliveryText == null ? "" : deliveryText.trim());
        cv.put("is_active", 1);
        cv.put("sort_order", 0);
        cv.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insert("packs", null, cv);
    }

    @Override
    public synchronized Models.Pack getPack(long id) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM packs WHERE id=?", new String[]{String.valueOf(id)})) {
            if (c.moveToFirst()) return mapPack(c);
        }
        return null;
    }

    @Override
    public synchronized void updatePack(Models.Pack pack) {
        ContentValues cv = new ContentValues();
        cv.put("name", pack.name);
        cv.put("price", pack.price);
        cv.put("description", pack.description);
        cv.put("delivery_text", pack.deliveryText == null ? "" : pack.deliveryText);
        cv.put("is_active", pack.isActive ? 1 : 0);
        cv.put("sort_order", pack.sortOrder);
        getWritableDatabase().update("packs", cv, "id=?", new String[]{String.valueOf(pack.id)});
    }

    @Override
    public synchronized boolean deletePack(long id) {
        return getWritableDatabase().delete("packs", "id=?", new String[]{String.valueOf(id)}) > 0;
    }

    @Override
    public synchronized List<Models.Pack> getPacks(boolean onlyActive) {
        List<Models.Pack> list = new ArrayList<>();
        String q = onlyActive
                ? "SELECT * FROM packs WHERE is_active=1 ORDER BY sort_order ASC, id ASC"
                : "SELECT * FROM packs ORDER BY sort_order ASC, id ASC";
        try (Cursor c = getReadableDatabase().rawQuery(q, null)) {
            while (c.moveToNext()) list.add(mapPack(c));
        }
        return list;
    }

    private Models.Pack mapPack(Cursor c) {
        Models.Pack p = new Models.Pack();
        p.id = c.getLong(c.getColumnIndexOrThrow("id"));
        p.name = c.getString(c.getColumnIndexOrThrow("name"));
        p.price = c.getLong(c.getColumnIndexOrThrow("price"));
        p.description = c.getString(c.getColumnIndexOrThrow("description"));
        p.deliveryText = c.getString(c.getColumnIndexOrThrow("delivery_text"));
        p.isActive = c.getInt(c.getColumnIndexOrThrow("is_active")) == 1;
        p.sortOrder = c.getInt(c.getColumnIndexOrThrow("sort_order"));
        p.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        return p;
    }

    @Override
    public synchronized void saveDiscountCode(Models.DiscountCode code) {
        ContentValues cv = new ContentValues();
        cv.put("code", code.code.trim().toUpperCase());
        cv.put("percent", code.percent);
        if (code.packId != null) cv.put("pack_id", code.packId);
        else cv.putNull("pack_id");
        cv.put("expires_at", code.expiresAt);
        cv.put("max_uses", code.maxUses);
        cv.put("used_count", code.usedCount);
        if (code.ownerUserId != null) cv.put("owner_user_id", code.ownerUserId);
        else cv.putNull("owner_user_id");
        cv.put("is_loyalty", code.isLoyalty ? 1 : 0);
        cv.put("created_by", code.createdBy);
        cv.put("created_at", code.createdAt > 0 ? code.createdAt : System.currentTimeMillis());
        cv.put("is_active", code.isActive ? 1 : 0);
        getWritableDatabase().insertWithOnConflict("discount_codes", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    @Override
    public synchronized Models.DiscountCode getDiscountCode(String code) {
        if (code == null) return null;
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM discount_codes WHERE code=?",
                new String[]{code.trim().toUpperCase()})) {
            if (c.moveToFirst()) return mapDiscount(c);
        }
        return null;
    }

    @Override
    public synchronized boolean deleteDiscountCode(String code) {
        if (code == null) return false;
        return getWritableDatabase().delete("discount_codes", "code=?",
                new String[]{code.trim().toUpperCase()}) > 0;
    }

    @Override
    public synchronized List<Models.DiscountCode> getDiscountCodes() {
        List<Models.DiscountCode> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM discount_codes ORDER BY created_at DESC", null)) {
            while (c.moveToNext()) list.add(mapDiscount(c));
        }
        return list;
    }

    private Models.DiscountCode mapDiscount(Cursor c) {
        Models.DiscountCode dc = new Models.DiscountCode();
        dc.code = c.getString(c.getColumnIndexOrThrow("code"));
        dc.percent = c.getInt(c.getColumnIndexOrThrow("percent"));
        int pIdx = c.getColumnIndexOrThrow("pack_id");
        dc.packId = c.isNull(pIdx) ? null : c.getLong(pIdx);
        dc.expiresAt = c.getLong(c.getColumnIndexOrThrow("expires_at"));
        dc.maxUses = c.getInt(c.getColumnIndexOrThrow("max_uses"));
        dc.usedCount = c.getInt(c.getColumnIndexOrThrow("used_count"));
        int oIdx = c.getColumnIndexOrThrow("owner_user_id");
        dc.ownerUserId = c.isNull(oIdx) ? null : c.getLong(oIdx);
        dc.isLoyalty = c.getInt(c.getColumnIndexOrThrow("is_loyalty")) == 1;
        dc.createdBy = c.getLong(c.getColumnIndexOrThrow("created_by"));
        dc.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        dc.isActive = c.getInt(c.getColumnIndexOrThrow("is_active")) == 1;
        return dc;
    }

    @Override
    public synchronized boolean hasUserUsedDiscount(String code, long userId) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM discount_usage WHERE code=? AND user_id=?",
                new String[]{code.trim().toUpperCase(), String.valueOf(userId)})) {
            if (c.moveToFirst()) return c.getInt(0) > 0;
        }
        return false;
    }

    @Override
    public synchronized void recordDiscountUsage(String code, long userId, long orderId) {
        String norm = code.trim().toUpperCase();
        ContentValues cv = new ContentValues();
        cv.put("code", norm);
        cv.put("user_id", userId);
        cv.put("order_id", orderId);
        cv.put("used_at", System.currentTimeMillis());
        getWritableDatabase().insert("discount_usage", null, cv);
        getWritableDatabase().execSQL("UPDATE discount_codes SET used_count = used_count + 1 WHERE code=?",
                new Object[]{norm});
    }

    @Override
    public synchronized long createOrder(Models.Order o) {
        long now = System.currentTimeMillis();
        ContentValues cv = new ContentValues();
        cv.put("user_id", o.userId);
        cv.put("pack_id", o.packId);
        cv.put("pack_name", o.packName);
        cv.put("original_price", o.originalPrice);
        cv.put("discount_code", o.discountCode == null ? "" : o.discountCode);
        cv.put("discount_percent", o.discountPercent);
        cv.put("final_price", o.finalPrice);
        cv.put("status", o.status);
        cv.put("receipt_file_id", o.receiptFileId == null ? "" : o.receiptFileId);
        cv.put("receipt_caption", o.receiptCaption == null ? "" : o.receiptCaption);
        cv.put("created_at", now);
        cv.put("updated_at", now);
        cv.put("reviewed_by", o.reviewedBy);
        return getWritableDatabase().insert("orders", null, cv);
    }

    @Override
    public synchronized Models.Order getOrder(long id) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM orders WHERE id=?", new String[]{String.valueOf(id)})) {
            if (c.moveToFirst()) return mapOrder(c);
        }
        return null;
    }

    @Override
    public synchronized void updateOrder(Models.Order o) {
        ContentValues cv = new ContentValues();
        cv.put("status", o.status);
        cv.put("receipt_file_id", o.receiptFileId == null ? "" : o.receiptFileId);
        cv.put("receipt_caption", o.receiptCaption == null ? "" : o.receiptCaption);
        cv.put("updated_at", System.currentTimeMillis());
        cv.put("reviewed_by", o.reviewedBy);
        getWritableDatabase().update("orders", cv, "id=?", new String[]{String.valueOf(o.id)});
    }

    @Override
    public synchronized List<Models.Order> getRecentOrders(int limit) {
        List<Models.Order> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM orders ORDER BY id DESC LIMIT ?",
                new String[]{String.valueOf(limit)})) {
            while (c.moveToNext()) list.add(mapOrder(c));
        }
        return list;
    }

    @Override
    public synchronized int countOrdersByStatus(String status) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM orders WHERE status=?",
                new String[]{status})) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        return 0;
    }

    @Override
    public synchronized Models.Order getLatestPendingPaymentOrder(long userId) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM orders WHERE user_id=? AND status='pending_payment' ORDER BY id DESC LIMIT 1",
                new String[]{String.valueOf(userId)})) {
            if (c.moveToFirst()) return mapOrder(c);
        }
        return null;
    }

    private Models.Order mapOrder(Cursor c) {
        Models.Order o = new Models.Order();
        o.id = c.getLong(c.getColumnIndexOrThrow("id"));
        o.userId = c.getLong(c.getColumnIndexOrThrow("user_id"));
        o.packId = c.getLong(c.getColumnIndexOrThrow("pack_id"));
        o.packName = c.getString(c.getColumnIndexOrThrow("pack_name"));
        o.originalPrice = c.getLong(c.getColumnIndexOrThrow("original_price"));
        o.discountCode = c.getString(c.getColumnIndexOrThrow("discount_code"));
        o.discountPercent = c.getInt(c.getColumnIndexOrThrow("discount_percent"));
        o.finalPrice = c.getLong(c.getColumnIndexOrThrow("final_price"));
        o.status = c.getString(c.getColumnIndexOrThrow("status"));
        o.receiptFileId = c.getString(c.getColumnIndexOrThrow("receipt_file_id"));
        o.receiptCaption = c.getString(c.getColumnIndexOrThrow("receipt_caption"));
        o.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        o.updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"));
        o.reviewedBy = c.getLong(c.getColumnIndexOrThrow("reviewed_by"));
        return o;
    }
}
