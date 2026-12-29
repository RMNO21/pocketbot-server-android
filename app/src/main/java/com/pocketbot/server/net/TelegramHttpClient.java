package com.pocketbot.server.net;

import com.pocketbot.server.core.ErrorLogger;
import com.pocketbot.server.core.Models;
import com.pocketbot.server.core.TelegramGateway;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class TelegramHttpClient implements TelegramGateway {
    private final String baseUrl;

    public TelegramHttpClient(String token) {
        String clean = token == null ? "" : token.trim();
        this.baseUrl = "https://api.telegram.org/bot" + clean + "/";
    }

    public JSONObject call(String method, JSONObject payload, int timeoutMs) throws Exception {
        URL url = new URL(baseUrl + method);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(timeoutMs);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setRequestProperty("Accept", "application/json");

        byte[] body = (payload != null ? payload.toString() : "{}").getBytes(StandardCharsets.UTF_8);
        conn.setFixedLengthStreamingMode(body.length);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(body);
        }

        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (is != null) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
        }
        conn.disconnect();
        JSONObject json = new JSONObject(sb.toString());
        if (!json.optBoolean("ok", false)) {
            ErrorLogger.log("TG_API:" + method, "HTTP " + code + " - " + json.optString("description", sb.toString()));
        }
        return json;
    }

    public JSONObject getUpdates(long offset, int pollTimeoutSec) throws Exception {
        JSONObject p = new JSONObject();
        p.put("offset", offset);
        p.put("timeout", pollTimeoutSec);
        return call("getUpdates", p, (pollTimeoutSec + 10) * 1000);
    }

    @Override
    public Models.BotInfo getMe() {
        Models.BotInfo info = new Models.BotInfo();
        try {
            JSONObject resp = call("getMe", new JSONObject(), 15000);
            if (resp.optBoolean("ok", false)) {
                JSONObject r = resp.optJSONObject("result");
                if (r != null) {
                    info.ok = true;
                    info.id = r.optLong("id", 0);
                    info.firstName = r.optString("first_name", "");
                    info.username = r.optString("username", "");
                    return info;
                }
            }
            info.ok = false;
            info.error = resp.optString("description", "Unknown error");
        } catch (Exception e) {
            info.ok = false;
            info.error = e.getClass().getSimpleName() + ": " + e.getMessage();
            ErrorLogger.log("TG_GET_ME", e);
        }
        return info;
    }

    @Override
    public String checkChannelTitle(String channelChatId) {
        try {
            JSONObject p = new JSONObject();
            p.put("chat_id", channelChatId);
            JSONObject resp = call("getChat", p, 15000);
            if (!resp.optBoolean("ok", false)) return null;
            JSONObject r = resp.optJSONObject("result");
            if (r == null) return null;
            return r.optString("title", channelChatId);
        } catch (Exception e) {
            ErrorLogger.log("TG_GET_CHAT", e);
            return null;
        }
    }

    @Override
    public boolean setDefaultCommands(String startDescription, String adminDescription) {
        try {
            JSONArray commands = new JSONArray();
            JSONObject startCmd = new JSONObject();
            startCmd.put("command", "start");
            startCmd.put("description", startDescription);
            commands.put(startCmd);

            JSONObject adminCmd = new JSONObject();
            adminCmd.put("command", "admin");
            adminCmd.put("description", adminDescription);
            commands.put(adminCmd);

            JSONObject p = new JSONObject();
            p.put("commands", commands);
            JSONObject resp = call("setMyCommands", p, 15000);
            return resp.optBoolean("ok", false);
        } catch (Exception e) {
            ErrorLogger.log("TG_SET_CMDS", e);
            return false;
        }
    }

    @Override
    public boolean sendMessage(long chatId, String text, String parseMode, List<List<Models.InlineButton>> keyboard) {
        try {
            JSONObject p = new JSONObject();
            p.put("chat_id", chatId);
            p.put("text", text);
            if (parseMode != null && !parseMode.isEmpty()) p.put("parse_mode", parseMode);
            if (keyboard != null && !keyboard.isEmpty()) p.put("reply_markup", buildInlineKeyboard(keyboard));
            JSONObject resp = call("sendMessage", p, 20000);
            return resp.optBoolean("ok", false);
        } catch (Exception e) {
            ErrorLogger.log("TG_SEND_MSG", e);
            return false;
        }
    }

    @Override
    public void editMessageText(long chatId, long messageId, String text, String parseMode, List<List<Models.InlineButton>> keyboard) {
        try {
            JSONObject p = new JSONObject();
            p.put("chat_id", chatId);
            p.put("message_id", messageId);
            p.put("text", text);
            if (parseMode != null && !parseMode.isEmpty()) p.put("parse_mode", parseMode);
            if (keyboard != null && !keyboard.isEmpty()) p.put("reply_markup", buildInlineKeyboard(keyboard));
            call("editMessageText", p, 20000);
        } catch (Exception e) {
            ErrorLogger.log("TG_EDIT_MSG", e);
        }
    }

    @Override
    public boolean sendPhoto(long chatId, String fileId, String caption, String parseMode, List<List<Models.InlineButton>> keyboard) {
        try {
            JSONObject p = new JSONObject();
            p.put("chat_id", chatId);
            p.put("photo", fileId);
            if (caption != null && !caption.isEmpty()) p.put("caption", caption);
            if (parseMode != null && !parseMode.isEmpty()) p.put("parse_mode", parseMode);
            if (keyboard != null && !keyboard.isEmpty()) p.put("reply_markup", buildInlineKeyboard(keyboard));
            JSONObject resp = call("sendPhoto", p, 20000);
            return resp.optBoolean("ok", false);
        } catch (Exception e) {
            ErrorLogger.log("TG_SEND_PHOTO", e);
            return false;
        }
    }

    @Override
    public void answerCallbackQuery(String callbackQueryId, String text, boolean showAlert) {
        try {
            JSONObject p = new JSONObject();
            p.put("callback_query_id", callbackQueryId);
            if (text != null && !text.isEmpty()) p.put("text", text);
            p.put("show_alert", showAlert);
            call("answerCallbackQuery", p, 15000);
        } catch (Exception e) {
            ErrorLogger.log("TG_ANSWER_CQ", e);
        }
    }

    @Override
    public boolean isUserMember(String channelChatId, long userId) {
        try {
            JSONObject p = new JSONObject();
            p.put("chat_id", channelChatId);
            p.put("user_id", userId);
            JSONObject resp = call("getChatMember", p, 15000);
            if (!resp.optBoolean("ok", false)) return false;
            JSONObject result = resp.optJSONObject("result");
            if (result == null) return false;
            String status = result.optString("status", "");
            return "creator".equals(status) || "administrator".equals(status)
                    || "member".equals(status) || "restricted".equals(status);
        } catch (Exception e) {
            return false;
        }
    }

    private JSONObject buildInlineKeyboard(List<List<Models.InlineButton>> rows) throws Exception {
        JSONArray inlineKeyboard = new JSONArray();
        for (List<Models.InlineButton> row : rows) {
            JSONArray jRow = new JSONArray();
            for (Models.InlineButton b : row) {
                JSONObject jb = new JSONObject();
                jb.put("text", b.text);
                if (b.url != null && !b.url.isEmpty()) {
                    jb.put("url", b.url);
                } else {
                    jb.put("callback_data", b.callbackData != null ? b.callbackData : "noop");
                }
                jRow.put(jb);
            }
            inlineKeyboard.put(jRow);
        }
        JSONObject markup = new JSONObject();
        markup.put("inline_keyboard", inlineKeyboard);
        return markup;
    }
}
