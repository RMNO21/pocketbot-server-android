package com.pocketbot.server.core;

import java.util.List;

public interface TelegramGateway {
    boolean sendMessage(long chatId, String text, String parseMode, List<List<Models.InlineButton>> keyboard);
    void editMessageText(long chatId, long messageId, String text, String parseMode, List<List<Models.InlineButton>> keyboard);
    boolean sendPhoto(long chatId, String fileId, String caption, String parseMode, List<List<Models.InlineButton>> keyboard);
    void answerCallbackQuery(String callbackQueryId, String text, boolean showAlert);
    boolean isUserMember(String channelChatId, long userId);
    Models.BotInfo getMe();
    String checkChannelTitle(String channelChatId);
    boolean setDefaultCommands(String startDescription, String adminDescription);
}
