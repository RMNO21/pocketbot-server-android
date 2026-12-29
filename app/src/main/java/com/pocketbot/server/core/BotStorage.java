package com.pocketbot.server.core;

import java.util.List;

public interface BotStorage {
    // Settings
    String getSetting(String key, String defaultValue);
    void setSetting(String key, String value);

    // Users
    Models.User getOrCreateUser(long userId, String firstName, String username);
    Models.User getUser(long userId);
    void updateUserState(long userId, String state, String stateData);
    void setUserAdmin(long userId, boolean isAdmin);
    List<Models.User> getAllUsers();
    List<Models.User> getSecondaryAdmins();
    int countUsers();

    // Channels
    long addChannel(String chatId, String title, String inviteLink);
    boolean removeChannel(long id);
    List<Models.Channel> getChannels();

    // Packs / Products
    long addPack(String name, long price, String description, String deliveryText);
    Models.Pack getPack(long id);
    void updatePack(Models.Pack pack);
    boolean deletePack(long id);
    List<Models.Pack> getPacks(boolean onlyActive);

    // Discount codes
    void saveDiscountCode(Models.DiscountCode code);
    Models.DiscountCode getDiscountCode(String code);
    boolean deleteDiscountCode(String code);
    List<Models.DiscountCode> getDiscountCodes();
    boolean hasUserUsedDiscount(String code, long userId);
    void recordDiscountUsage(String code, long userId, long orderId);

    // Orders
    long createOrder(Models.Order order);
    Models.Order getOrder(long id);
    void updateOrder(Models.Order order);
    List<Models.Order> getRecentOrders(int limit);
    int countOrdersByStatus(String status);
    Models.Order getLatestPendingPaymentOrder(long userId);
}
