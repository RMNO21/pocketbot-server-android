package com.pocketbot.server.core;

public class Models {
    public static class User {
        public long userId;
        public String firstName = "";
        public String username = "";
        public long startedAt;
        public long lastSeen;
        public String state = "";
        public String stateData = "";
        public boolean isAdmin;
    }

    public static class Channel {
        public long id;
        public String chatId = "";
        public String title = "";
        public String inviteLink = "";
        public long createdAt;
    }

    public static class Pack {
        public long id;
        public String name = "";
        public long price;
        public String description = "";
        public String deliveryText = ""; // Optional instant in-bot delivery content
        public boolean isActive = true;
        public int sortOrder;
        public long createdAt;
    }

    public static class DiscountCode {
        public String code = "";
        public int percent;
        public Long packId; // null => all packs
        public long expiresAt; // 0 => no expiry
        public int maxUses; // 0 => unlimited
        public int usedCount;
        public Long ownerUserId; // non-null => personal loyalty code
        public boolean isLoyalty;
        public long createdBy;
        public long createdAt;
        public boolean isActive = true;
    }

    public static class Order {
        public long id;
        public long userId;
        public long packId;
        public String packName = "";
        public long originalPrice;
        public String discountCode = "";
        public int discountPercent;
        public long finalPrice;
        public String status = "pending_payment"; // pending_payment, pending_review, approved, rejected, cancelled
        public String receiptFileId = "";
        public String receiptCaption = "";
        public long createdAt;
        public long updatedAt;
        public long reviewedBy;
    }

    public static class InlineButton {
        public String text;
        public String callbackData;
        public String url;

        public static InlineButton callback(String text, String data) {
            InlineButton b = new InlineButton();
            b.text = text;
            b.callbackData = data;
            return b;
        }

        public static InlineButton link(String text, String url) {
            InlineButton b = new InlineButton();
            b.text = text;
            b.url = url;
            return b;
        }
    }

    public static class BotInfo {
        public boolean ok;
        public long id;
        public String firstName = "";
        public String username = "";
        public String error = "";
    }
}
