package com.pocketbot.server.core;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Fully configurable, 3-language (EN / RU / FA) Telegram Store & Delivery Bot Engine.
 * Zero hardcoded tokens or owner IDs.
 */
public class BotEngine {
    public static final String STATE_NONE = "";
    public static final String STATE_USER_DISCOUNT = "u_disc:";
    public static final String STATE_USER_RECEIPT = "u_rcpt:";
    public static final String STATE_USER_MESSAGE = "u_msg";

    public static final String STATE_ADM_PACK_NAME = "a_pk_name";
    public static final String STATE_ADM_PACK_PRICE = "a_pk_price:";
    public static final String STATE_ADM_PACK_DESC = "a_pk_desc:";
    public static final String STATE_ADM_PACK_DELIV = "a_pk_deliv:";
    public static final String STATE_ADM_PACK_EDIT_DELIV = "a_pk_ed:";

    public static final String STATE_ADM_DISC_CODE = "a_dc_code";
    public static final String STATE_ADM_DISC_PCT = "a_dc_pct:";
    public static final String STATE_ADM_DISC_DAYS = "a_dc_days:";

    public static final String STATE_ADM_CH_ID = "a_ch_id";
    public static final String STATE_ADM_CH_LINK = "a_ch_link:";

    public static final String STATE_ADM_SET_PAY = "a_s_pay";
    public static final String STATE_ADM_SET_HOLDER = "a_s_hold";
    public static final String STATE_ADM_SET_WELCOME = "a_s_wel";
    public static final String STATE_ADM_SET_CURR = "a_s_curr";

    public static final String STATE_ADM_ADD_ADMIN = "a_add_adm";
    public static final String STATE_ADM_BROADCAST = "a_bc";
    public static final String STATE_ADM_REPLY_USER = "a_reply:";
    public static final String STATE_ADM_DELIVER_ORDER = "a_deliv:";

    private final BotStorage storage;
    private final TelegramGateway tg;
    private volatile long ownerId;
    private volatile String lang;

    public BotEngine(BotStorage storage, TelegramGateway tg, long ownerId, String lang) {
        this.storage = storage;
        this.tg = tg;
        this.ownerId = ownerId;
        this.lang = I18n.normalize(lang);
    }

    public void setOwnerId(long ownerId) {
        this.ownerId = ownerId;
    }

    public void setLanguage(String lang) {
        this.lang = I18n.normalize(lang);
    }

    private String t(String key) {
        return I18n.t(lang, key);
    }

    private String tf(String key, Object... args) {
        return I18n.tf(lang, key, args);
    }

    public boolean isOwner(long userId) {
        return ownerId > 0 && userId == ownerId;
    }

    public boolean isAdmin(long userId) {
        if (isOwner(userId)) return true;
        Models.User u = storage.getUser(userId);
        return u != null && u.isAdmin;
    }

    public boolean isBotPaused() {
        return "1".equals(storage.getSetting(BotConfig.KEY_BOT_PAUSED, "0"));
    }

    public boolean isAllowUserMessages() {
        return "1".equals(storage.getSetting(BotConfig.KEY_ALLOW_USER_MESSAGES, BotConfig.DEFAULT_ALLOW_USER_MESSAGES));
    }

    public boolean isInBotDelivery() {
        return BotConfig.DELIVERY_IN_BOT.equals(
                storage.getSetting(BotConfig.KEY_DELIVERY_MODE, BotConfig.DEFAULT_DELIVERY_MODE));
    }

    public String getCurrency() {
        String c = storage.getSetting(BotConfig.KEY_CURRENCY, BotConfig.DEFAULT_CURRENCY);
        return c == null || c.trim().isEmpty() ? BotConfig.DEFAULT_CURRENCY : c.trim();
    }

    private List<Long> getAllAdminIds() {
        List<Long> ids = new ArrayList<>();
        if (ownerId > 0) ids.add(ownerId);
        for (Models.User u : storage.getSecondaryAdmins()) {
            if (u.userId > 0 && !ids.contains(u.userId)) ids.add(u.userId);
        }
        return ids;
    }

    public void onServerStarted() {
        tg.setDefaultCommands(t("cmd_start"), t("cmd_admin"));
        int count = parseIntSafe(storage.getSetting(BotConfig.KEY_SERVER_START_COUNT, "0"), 0) + 1;
        storage.setSetting(BotConfig.KEY_SERVER_START_COUNT, String.valueOf(count));

        if (ownerId > 0) {
            String modeLabel = isInBotDelivery() ? t("mode_inbot") : t("mode_dm");
            String msg = tf("bot_server_started", count, storage.countUsers(), modeLabel);
            tg.sendMessage(ownerId, msg, null, null);
        }

        if ("1".equals(storage.getSetting(BotConfig.KEY_NOTIFY_USERS_ON_START, BotConfig.DEFAULT_NOTIFY_USERS_ON_START))) {
            String ready = storage.getSetting(BotConfig.KEY_SERVER_READY_TEXT, t("bot_ready_broadcast"));
            if (!ready.trim().isEmpty()) {
                for (Models.User u : storage.getAllUsers()) {
                    if (!isAdmin(u.userId)) {
                        tg.sendMessage(u.userId, ready, null, null);
                    }
                }
            }
        }
    }

    // ==================== Incoming Updates ====================

    public void handleTextMessage(long userId, String firstName, String username, String text) {
        Models.User user = storage.getOrCreateUser(userId, firstName, username);
        String trimmed = text == null ? "" : text.trim();

        if (!isOwner(userId) && isBotPaused()) return;

        if (trimmed.equals("/start") || trimmed.startsWith("/start ")) {
            storage.updateUserState(userId, STATE_NONE, "");
            if (isAdmin(userId)) {
                sendAdminHome(userId);
            } else {
                handleUserStart(userId);
            }
            return;
        }

        if (trimmed.equals("/admin") && isAdmin(userId)) {
            storage.updateUserState(userId, STATE_NONE, "");
            sendAdminHome(userId);
            return;
        }

        if (trimmed.equals("/cancel")) {
            storage.updateUserState(userId, STATE_NONE, "");
            if (isAdmin(userId)) {
                sendAdminHome(userId);
            } else {
                tg.sendMessage(userId, t("bot_cancelled"), null, userHomeKeyboard());
            }
            return;
        }

        if (isAdmin(userId) && user.state != null && user.state.startsWith("a_")) {
            handleAdminStateInput(user, trimmed, null);
            return;
        }

        if (!isAdmin(userId) && !checkMembershipOrPrompt(userId)) return;

        if (user.state != null && user.state.startsWith(STATE_USER_DISCOUNT)) {
            long packId = parseLongSafe(user.state.substring(STATE_USER_DISCOUNT.length()), -1);
            handleUserDiscountInput(user, packId, trimmed);
            return;
        }

        if (STATE_USER_MESSAGE.equals(user.state)) {
            storage.updateUserState(userId, STATE_NONE, "");
            if (!isAllowUserMessages()) {
                tg.sendMessage(userId, t("bot_msg_disabled"), null, userHomeKeyboard());
                return;
            }
            forwardMessageToAdmins(user, trimmed, null);
            tg.sendMessage(userId, t("user_msg_sent"), null, userHomeKeyboard());
            return;
        }

        if (!isAdmin(userId)) {
            String guide = isAllowUserMessages() ? t("bot_use_msg_btn") : t("bot_use_menu");
            tg.sendMessage(userId, guide, null, userHomeKeyboard());
        } else {
            sendAdminHome(userId);
        }
    }

    public void handlePhotoMessage(long userId, String firstName, String username, String fileId, String caption) {
        Models.User user = storage.getOrCreateUser(userId, firstName, username);
        if (!isOwner(userId) && isBotPaused()) return;

        // Admin sending a photo as reply or in-bot order delivery
        if (isAdmin(userId) && user.state != null &&
                (user.state.startsWith(STATE_ADM_REPLY_USER) || user.state.startsWith(STATE_ADM_DELIVER_ORDER))) {
            handleAdminStateInput(user, caption == null ? "" : caption.trim(), fileId);
            return;
        }

        if (!isAdmin(userId) && !checkMembershipOrPrompt(userId)) return;

        Models.Order order = null;
        if (user.state != null && user.state.startsWith(STATE_USER_RECEIPT)) {
            long oid = parseLongSafe(user.state.substring(STATE_USER_RECEIPT.length()), -1);
            if (oid > 0) order = storage.getOrder(oid);
        }
        if (order == null) order = storage.getLatestPendingPaymentOrder(userId);

        if (order == null || !"pending_payment".equals(order.status)) {
            tg.sendMessage(userId, t("receipt_no_order"), null, userHomeKeyboard());
            return;
        }

        order.receiptFileId = fileId;
        order.receiptCaption = caption == null ? "" : caption;
        order.status = "pending_review";
        storage.updateOrder(order);
        storage.updateUserState(userId, STATE_NONE, "");

        String ackKey = isInBotDelivery() ? "receipt_received_inbot" : "receipt_received_dm";
        tg.sendMessage(userId, tf(ackKey, order.id), null, userHomeKeyboard());

        String uname = user.username.isEmpty() ? "" : " (@" + user.username + ")";
        String cap = "🧾 <b>#" + order.id + "</b>\n"
                + "👤 " + escapeHtml(user.firstName) + uname + " | <code>" + userId + "</code>\n"
                + "📦 " + escapeHtml(order.packName) + "\n"
                + "💰 " + formatPrice(order.finalPrice) + " " + escapeHtml(getCurrency())
                + (order.receiptCaption.isEmpty() ? "" : "\n📝 " + escapeHtml(order.receiptCaption));

        List<List<Models.InlineButton>> kb = Collections.singletonList(Arrays.asList(
                Models.InlineButton.callback(t("btn_adm_approve"), "a_ord_ok:" + order.id),
                Models.InlineButton.callback(t("btn_adm_reject"), "a_ord_no:" + order.id)
        ));
        for (long aid : getAllAdminIds()) {
            tg.sendPhoto(aid, fileId, cap, "HTML", kb);
        }
    }

    public void handleUnsupportedMessage(long userId, String firstName, String username) {
        storage.getOrCreateUser(userId, firstName, username);
        if (!isOwner(userId) && isBotPaused()) return;
        tg.sendMessage(userId, t("bot_unsupported"), null, isAdmin(userId) ? null : userHomeKeyboard());
    }

    public void handleCallbackQuery(String cqId, long userId, String firstName, String username, long msgId, String data) {
        Models.User user = storage.getOrCreateUser(userId, firstName, username);
        if (data == null) data = "";
        if (!isOwner(userId) && isBotPaused()) {
            tg.answerCallbackQuery(cqId, t("bot_paused"), true);
            return;
        }

        if (data.equals("check_join")) {
            if (checkMembershipOrPrompt(userId)) {
                tg.answerCallbackQuery(cqId, t("join_ok"), false);
                showPacksMenu(userId);
            } else {
                tg.answerCallbackQuery(cqId, t("join_missing"), true);
            }
            return;
        }

        if (data.equals("u_packs")) {
            tg.answerCallbackQuery(cqId, null, false);
            if (!isAdmin(userId) && !checkMembershipOrPrompt(userId)) return;
            showPacksMenu(userId);
            return;
        }
        if (data.equals("u_msg")) {
            if (!isAllowUserMessages()) {
                tg.answerCallbackQuery(cqId, t("bot_msg_disabled"), true);
                return;
            }
            tg.answerCallbackQuery(cqId, null, false);
            if (!isAdmin(userId) && !checkMembershipOrPrompt(userId)) return;
            storage.updateUserState(userId, STATE_USER_MESSAGE, "");
            tg.sendMessage(userId, t("ask_user_msg"), null, null);
            return;
        }
        if (data.startsWith("u_pk:")) {
            tg.answerCallbackQuery(cqId, null, false);
            if (!isAdmin(userId) && !checkMembershipOrPrompt(userId)) return;
            showPackDetail(userId, parseLongSafe(data.substring(5), -1), null, 0);
            return;
        }
        if (data.startsWith("u_disc:")) {
            tg.answerCallbackQuery(cqId, null, false);
            if (!isAdmin(userId) && !checkMembershipOrPrompt(userId)) return;
            long packId = parseLongSafe(data.substring(7), -1);
            storage.updateUserState(userId, STATE_USER_DISCOUNT + packId, "");
            tg.sendMessage(userId, t("ask_discount"), null, null);
            return;
        }
        if (data.startsWith("u_buy:")) {
            tg.answerCallbackQuery(cqId, null, false);
            if (!isAdmin(userId) && !checkMembershipOrPrompt(userId)) return;
            String[] parts = data.substring(6).split(":");
            long packId = parseLongSafe(parts[0], -1);
            String code = parts.length > 1 ? parts[1] : "";
            startOrderPayment(user, packId, code);
            return;
        }

        if (!isAdmin(userId)) {
            tg.answerCallbackQuery(cqId, t("adm_no_access"), true);
            return;
        }
        handleAdminCallback(cqId, user, msgId, data);
    }

    // ==================== User Flows ====================

    private void handleUserStart(long userId) {
        if (!checkMembershipOrPrompt(userId)) return;
        String welcome = storage.getSetting(BotConfig.KEY_WELCOME_TEXT, "");
        if (!welcome.trim().isEmpty()) {
            tg.sendMessage(userId, welcome, null, null);
        }
        showPacksMenu(userId);
    }

    private boolean checkMembershipOrPrompt(long userId) {
        List<Models.Channel> channels = storage.getChannels();
        if (channels.isEmpty()) return true;

        List<Models.Channel> missing = new ArrayList<>();
        for (Models.Channel ch : channels) {
            if (!tg.isUserMember(ch.chatId, userId)) {
                missing.add(ch);
            }
        }
        if (missing.isEmpty()) return true;

        List<List<Models.InlineButton>> kb = new ArrayList<>();
        for (int i = 0; i < missing.size(); i++) {
            Models.Channel ch = missing.get(i);
            String label = ch.title.isEmpty() ? ch.chatId : ch.title;
            String link = !ch.inviteLink.isEmpty()
                    ? ch.inviteLink
                    : (ch.chatId.startsWith("@") ? "https://t.me/" + ch.chatId.substring(1) : "");
            if (!link.isEmpty()) {
                kb.add(Collections.singletonList(Models.InlineButton.link(tf("btn_join_ch", label), link)));
            }
        }
        kb.add(Collections.singletonList(Models.InlineButton.callback(t("btn_check_join"), "check_join")));
        tg.sendMessage(userId, t("join_prompt"), null, kb);
        return false;
    }

    private void showPacksMenu(long userId) {
        List<Models.Pack> packs = storage.getPacks(true);
        if (packs.isEmpty()) {
            tg.sendMessage(userId, t("packs_empty"), null, userHomeKeyboard());
            return;
        }
        StringBuilder sb = new StringBuilder(t("packs_header"));
        List<List<Models.InlineButton>> kb = new ArrayList<>();
        List<Models.InlineButton> row = new ArrayList<>();
        String curr = escapeHtml(getCurrency());
        for (int i = 0; i < packs.size(); i++) {
            Models.Pack p = packs.get(i);
            int num = i + 1;
            sb.append(num).append(". <b>").append(escapeHtml(p.name)).append("</b> — ")
              .append(formatPrice(p.price)).append(" ").append(curr).append("\n");
            if (!p.description.trim().isEmpty()) {
                sb.append("   <i>").append(escapeHtml(p.description)).append("</i>\n");
            }
            row.add(Models.InlineButton.callback(num + ". " + truncate(p.name, 14), "u_pk:" + p.id));
            if (row.size() == 2) {
                kb.add(row);
                row = new ArrayList<>();
            }
        }
        if (!row.isEmpty()) kb.add(row);
        if (isAllowUserMessages()) {
            kb.add(Collections.singletonList(Models.InlineButton.callback(t("btn_msg_admin"), "u_msg")));
        }
        sb.append(t("packs_footer"));
        tg.sendMessage(userId, sb.toString(), "HTML", kb);
    }

    private void showPackDetail(long userId, long packId, String appliedCode, int percent) {
        Models.Pack pack = storage.getPack(packId);
        if (pack == null || !pack.isActive) {
            tg.sendMessage(userId, t("pack_not_found"), null, userHomeKeyboard());
            return;
        }
        String curr = escapeHtml(getCurrency());
        String msg = tf("pack_detail", escapeHtml(pack.name),
                escapeHtml(pack.description), formatPrice(pack.price), curr);
        String buyData = "u_buy:" + pack.id;
        if (appliedCode != null && !appliedCode.isEmpty() && percent > 0) {
            long finalPrice = Math.max(0, pack.price - (pack.price * percent / 100L));
            msg += tf("pack_detail_discount", escapeHtml(appliedCode), percent, formatPrice(finalPrice), curr);
            buyData += ":" + appliedCode;
        }
        List<List<Models.InlineButton>> kb = new ArrayList<>();
        kb.add(Collections.singletonList(Models.InlineButton.callback(t("btn_buy"), buyData)));
        kb.add(Collections.singletonList(Models.InlineButton.callback(t("btn_apply_discount"), "u_disc:" + pack.id)));
        kb.add(Collections.singletonList(Models.InlineButton.callback(t("btn_back_packs"), "u_packs")));
        tg.sendMessage(userId, msg, "HTML", kb);
    }

    private void handleUserDiscountInput(Models.User user, long packId, String rawCode) {
        storage.updateUserState(user.userId, STATE_NONE, "");
        Models.DiscountCode dc = storage.getDiscountCode(rawCode);
        if (dc == null || !dc.isActive
                || (dc.expiresAt > 0 && System.currentTimeMillis() > dc.expiresAt)
                || (dc.maxUses > 0 && dc.usedCount >= dc.maxUses)
                || (dc.ownerUserId != null && dc.ownerUserId != user.userId)) {
            tg.sendMessage(user.userId, t("disc_invalid"), null, null);
            showPackDetail(user.userId, packId, null, 0);
            return;
        }
        if (dc.packId != null && dc.packId != packId) {
            tg.sendMessage(user.userId, t("disc_wrong_pack"), null, null);
            showPackDetail(user.userId, packId, null, 0);
            return;
        }
        if (storage.hasUserUsedDiscount(dc.code, user.userId)) {
            tg.sendMessage(user.userId, t("disc_used"), null, null);
            showPackDetail(user.userId, packId, null, 0);
            return;
        }
        tg.sendMessage(user.userId, tf("disc_applied", dc.percent), null, null);
        showPackDetail(user.userId, packId, dc.code, dc.percent);
    }

    private void startOrderPayment(Models.User user, long packId, String code) {
        Models.Pack pack = storage.getPack(packId);
        if (pack == null || !pack.isActive) {
            tg.sendMessage(user.userId, t("pack_not_found"), null, userHomeKeyboard());
            return;
        }
        String payDetails = storage.getSetting(BotConfig.KEY_PAYMENT_DETAILS, "");
        String holder = storage.getSetting(BotConfig.KEY_PAYMENT_HOLDER, "-");
        if (payDetails.trim().isEmpty()) {
            tg.sendMessage(user.userId, t("payment_missing"), null, userHomeKeyboard());
            return;
        }

        int pct = 0;
        String validCode = "";
        if (code != null && !code.isEmpty()) {
            Models.DiscountCode dc = storage.getDiscountCode(code);
            if (dc != null && dc.isActive
                    && (dc.expiresAt == 0 || System.currentTimeMillis() <= dc.expiresAt)
                    && (dc.maxUses == 0 || dc.usedCount < dc.maxUses)
                    && (dc.packId == null || dc.packId == packId)
                    && (dc.ownerUserId == null || dc.ownerUserId == user.userId)
                    && !storage.hasUserUsedDiscount(dc.code, user.userId)) {
                pct = dc.percent;
                validCode = dc.code;
            }
        }

        long finalPrice = Math.max(0, pack.price - (pack.price * pct / 100L));
        Models.Order order = new Models.Order();
        order.userId = user.userId;
        order.packId = pack.id;
        order.packName = pack.name;
        order.originalPrice = pack.price;
        order.discountCode = validCode;
        order.discountPercent = pct;
        order.finalPrice = finalPrice;
        order.status = "pending_payment";
        long orderId = storage.createOrder(order);

        storage.updateUserState(user.userId, STATE_USER_RECEIPT + orderId, "");
        String msg = tf("order_payment_msg", orderId, escapeHtml(pack.name),
                formatPrice(finalPrice), escapeHtml(getCurrency()),
                escapeHtml(payDetails), escapeHtml(holder));
        tg.sendMessage(user.userId, msg, "HTML", null);
    }

    private void forwardMessageToAdmins(Models.User user, String text, String extra) {
        String uname = user.username.isEmpty() ? "" : " (@" + user.username + ")";
        String ctx = (extra == null || extra.isEmpty()) ? "" : "\n📌 " + escapeHtml(extra);
        String msg = tf("msg_from_user", escapeHtml(user.firstName), uname, user.userId, ctx, escapeHtml(text));
        List<List<Models.InlineButton>> kb = Collections.singletonList(
                Collections.singletonList(Models.InlineButton.callback(t("btn_adm_reply"), "a_reply:" + user.userId))
        );
        for (long aid : getAllAdminIds()) {
            tg.sendMessage(aid, msg, "HTML", kb);
        }
    }

    // ==================== Admin Panel ====================

    private void sendAdminHome(long adminId) {
        String modeLabel = isInBotDelivery() ? t("mode_inbot") : t("mode_dm");
        String msgState = isAllowUserMessages() ? t("state_on") : t("state_off");
        String text = tf("adm_home",
                storage.countUsers(),
                storage.getPacks(false).size(),
                storage.getDiscountCodes().size(),
                storage.getChannels().size(),
                storage.countOrdersByStatus("pending_review"),
                storage.countOrdersByStatus("approved"),
                modeLabel,
                msgState);
        List<List<Models.InlineButton>> kb = new ArrayList<>();
        kb.add(Arrays.asList(
                Models.InlineButton.callback(t("btn_adm_packs"), "a_packs"),
                Models.InlineButton.callback(t("btn_adm_discounts"), "a_discs")
        ));
        kb.add(Arrays.asList(
                Models.InlineButton.callback(t("btn_adm_channels"), "a_chs"),
                Models.InlineButton.callback(t("btn_adm_orders"), "a_ords")
        ));
        kb.add(Arrays.asList(
                Models.InlineButton.callback(t("btn_adm_broadcast"), "a_bc"),
                Models.InlineButton.callback(t("btn_adm_settings"), "a_sets")
        ));
        if (isOwner(adminId)) {
            kb.add(Collections.singletonList(Models.InlineButton.callback(t("btn_adm_admins"), "a_admins")));
        }
        tg.sendMessage(adminId, text, "HTML", kb);
    }

    private void handleAdminCallback(String cqId, Models.User admin, long msgId, String data) {
        long adminId = admin.userId;
        if (data.equals("a_home")) {
            tg.answerCallbackQuery(cqId, null, false);
            sendAdminHome(adminId);
            return;
        }
        if (data.equals("a_packs")) {
            tg.answerCallbackQuery(cqId, null, false);
            sendAdminPacksMenu(adminId);
            return;
        }
        if (data.equals("a_pk_add")) {
            tg.answerCallbackQuery(cqId, null, false);
            storage.updateUserState(adminId, STATE_ADM_PACK_NAME, "");
            tg.sendMessage(adminId, "Enter product name (or /cancel):", null, null);
            return;
        }
        if (data.startsWith("a_pk_del:")) {
            storage.deletePack(parseLongSafe(data.substring(9), -1));
            tg.answerCallbackQuery(cqId, "Deleted ✅", false);
            sendAdminPacksMenu(adminId);
            return;
        }
        if (data.startsWith("a_pk_ed:")) {
            long id = parseLongSafe(data.substring(8), -1);
            tg.answerCallbackQuery(cqId, null, false);
            storage.updateUserState(adminId, STATE_ADM_PACK_EDIT_DELIV + id, "");
            tg.sendMessage(adminId, "Send auto-delivery text for this product (or 'clear' to remove):", null, null);
            return;
        }
        if (data.equals("a_discs")) {
            tg.answerCallbackQuery(cqId, null, false);
            sendAdminDiscountsMenu(adminId);
            return;
        }
        if (data.equals("a_dc_add")) {
            tg.answerCallbackQuery(cqId, null, false);
            storage.updateUserState(adminId, STATE_ADM_DISC_CODE, "");
            tg.sendMessage(adminId, "Enter discount code (e.g. SAVE20):", null, null);
            return;
        }
        if (data.startsWith("a_dc_del:")) {
            storage.deleteDiscountCode(data.substring(9));
            tg.answerCallbackQuery(cqId, "Deleted ✅", false);
            sendAdminDiscountsMenu(adminId);
            return;
        }
        if (data.equals("a_chs")) {
            tg.answerCallbackQuery(cqId, null, false);
            sendAdminChannelsMenu(adminId);
            return;
        }
        if (data.equals("a_ch_add")) {
            tg.answerCallbackQuery(cqId, null, false);
            storage.updateUserState(adminId, STATE_ADM_CH_ID, "");
            tg.sendMessage(adminId,
                    "Send channel @username or numeric ID (-100...).\nMake sure the bot is an Admin in that channel.",
                    null, null);
            return;
        }
        if (data.startsWith("a_ch_del:")) {
            storage.removeChannel(parseLongSafe(data.substring(9), -1));
            tg.answerCallbackQuery(cqId, "Removed ✅", false);
            sendAdminChannelsMenu(adminId);
            return;
        }
        if (data.equals("a_ords")) {
            tg.answerCallbackQuery(cqId, null, false);
            sendRecentOrders(adminId);
            return;
        }
        if (data.startsWith("a_ord_ok:")) {
            approveOrder(cqId, adminId, parseLongSafe(data.substring(9), -1));
            return;
        }
        if (data.startsWith("a_ord_no:")) {
            rejectOrder(cqId, adminId, parseLongSafe(data.substring(9), -1));
            return;
        }
        if (data.startsWith("a_deliv:")) {
            long oid = parseLongSafe(data.substring(8), -1);
            tg.answerCallbackQuery(cqId, null, false);
            storage.updateUserState(adminId, STATE_ADM_DELIVER_ORDER + oid, "");
            tg.sendMessage(adminId, "Send the text or photo to deliver to the buyer for order #" + oid + " (or /cancel):", null, null);
            return;
        }
        if (data.startsWith("a_reply:")) {
            long uid = parseLongSafe(data.substring(8), -1);
            tg.answerCallbackQuery(cqId, null, false);
            storage.updateUserState(adminId, STATE_ADM_REPLY_USER + uid, "");
            tg.sendMessage(adminId, "Send text or photo reply to user " + uid + " (or /cancel):", null, null);
            return;
        }
        if (data.equals("a_bc")) {
            tg.answerCallbackQuery(cqId, null, false);
            storage.updateUserState(adminId, STATE_ADM_BROADCAST, "");
            tg.sendMessage(adminId, "Send the broadcast text message (or /cancel):", null, null);
            return;
        }
        if (data.equals("a_sets")) {
            tg.answerCallbackQuery(cqId, null, false);
            sendAdminSettingsMenu(adminId);
            return;
        }
        if (data.equals("a_s_pay")) {
            tg.answerCallbackQuery(cqId, null, false);
            storage.updateUserState(adminId, STATE_ADM_SET_PAY, "");
            tg.sendMessage(adminId, "Send payment details (card/wallet/account):", null, null);
            return;
        }
        if (data.equals("a_s_hold")) {
            tg.answerCallbackQuery(cqId, null, false);
            storage.updateUserState(adminId, STATE_ADM_SET_HOLDER, "");
            tg.sendMessage(adminId, "Send account holder name:", null, null);
            return;
        }
        if (data.equals("a_s_wel")) {
            tg.answerCallbackQuery(cqId, null, false);
            storage.updateUserState(adminId, STATE_ADM_SET_WELCOME, "");
            tg.sendMessage(adminId, "Send welcome text (or 'clear' to remove):", null, null);
            return;
        }
        if (data.equals("a_s_curr")) {
            tg.answerCallbackQuery(cqId, null, false);
            storage.updateUserState(adminId, STATE_ADM_SET_CURR, "");
            tg.sendMessage(adminId, "Send currency label (e.g. USD, RUB, Toman):", null, null);
            return;
        }
        if (data.equals("a_s_msg_tog")) {
            boolean next = !isAllowUserMessages();
            storage.setSetting(BotConfig.KEY_ALLOW_USER_MESSAGES, next ? "1" : "0");
            tg.answerCallbackQuery(cqId, next ? t("state_on") : t("state_off"), false);
            sendAdminSettingsMenu(adminId);
            return;
        }
        if (data.equals("a_s_mode_tog")) {
            String next = isInBotDelivery() ? BotConfig.DELIVERY_MANUAL_DM : BotConfig.DELIVERY_IN_BOT;
            storage.setSetting(BotConfig.KEY_DELIVERY_MODE, next);
            tg.answerCallbackQuery(cqId, isInBotDelivery() ? t("mode_inbot") : t("mode_dm"), false);
            sendAdminSettingsMenu(adminId);
            return;
        }
        if (data.equals("a_s_ltog")) {
            boolean cur = "1".equals(storage.getSetting(BotConfig.KEY_LOYALTY_ENABLED, BotConfig.DEFAULT_LOYALTY_ENABLED));
            storage.setSetting(BotConfig.KEY_LOYALTY_ENABLED, cur ? "0" : "1");
            tg.answerCallbackQuery(cqId, cur ? t("state_off") : t("state_on"), false);
            sendAdminSettingsMenu(adminId);
            return;
        }
        if (data.equals("a_admins") && isOwner(adminId)) {
            tg.answerCallbackQuery(cqId, null, false);
            sendAdminManagementMenu(adminId);
            return;
        }
        if (data.equals("a_adm_add") && isOwner(adminId)) {
            tg.answerCallbackQuery(cqId, null, false);
            storage.updateUserState(adminId, STATE_ADM_ADD_ADMIN, "");
            tg.sendMessage(adminId, "Send the numeric Telegram user ID to grant admin access:", null, null);
            return;
        }
        if (data.startsWith("a_adm_rm:") && isOwner(adminId)) {
            long rmId = parseLongSafe(data.substring(9), -1);
            if (rmId > 0 && rmId != ownerId) {
                storage.setUserAdmin(rmId, false);
            }
            tg.answerCallbackQuery(cqId, "Removed ✅", false);
            sendAdminManagementMenu(adminId);
        }
    }

    private void handleAdminStateInput(Models.User admin, String text, String photoFileId) {
        long adminId = admin.userId;
        String state = admin.state;

        if (state.startsWith(STATE_ADM_REPLY_USER)) {
            long uid = parseLongSafe(state.substring(STATE_ADM_REPLY_USER.length()), -1);
            storage.updateUserState(adminId, STATE_NONE, "");
            boolean ok = photoFileId != null
                    ? tg.sendPhoto(uid, photoFileId, text, null, null)
                    : tg.sendMessage(uid, text, null, null);
            tg.sendMessage(adminId, ok ? "✅ Reply sent." : "❌ Failed to send reply.", null, null);
            return;
        }

        if (state.startsWith(STATE_ADM_DELIVER_ORDER)) {
            long oid = parseLongSafe(state.substring(STATE_ADM_DELIVER_ORDER.length()), -1);
            Models.Order order = storage.getOrder(oid);
            storage.updateUserState(adminId, STATE_NONE, "");
            if (order == null) {
                tg.sendMessage(adminId, "Order not found.", null, null);
                return;
            }
            boolean ok = photoFileId != null
                    ? tg.sendPhoto(order.userId, photoFileId, text, null, null)
                    : tg.sendMessage(order.userId, tf("order_approved_inbot", order.id, escapeHtml(text)), "HTML", null);
            tg.sendMessage(adminId, ok ? "✅ Delivered inside bot!" : "❌ Failed to deliver.", null, null);
            return;
        }

        if (state.equals(STATE_ADM_PACK_NAME)) {
            storage.updateUserState(adminId, STATE_ADM_PACK_PRICE + text, "");
            tg.sendMessage(adminId, "Enter price (numbers only):", null, null);
            return;
        }
        if (state.startsWith(STATE_ADM_PACK_PRICE)) {
            String name = state.substring(STATE_ADM_PACK_PRICE.length());
            long price = parseLongSafe(text.replaceAll("[^0-9]", ""), -1);
            if (price < 0) {
                tg.sendMessage(adminId, "Invalid price. Enter numbers only:", null, null);
                return;
            }
            storage.updateUserState(adminId, STATE_ADM_PACK_DESC + name + "|" + price, "");
            tg.sendMessage(adminId, "Enter short description (or 'skip'):", null, null);
            return;
        }
        if (state.startsWith(STATE_ADM_PACK_DESC)) {
            String payload = state.substring(STATE_ADM_PACK_DESC.length());
            String desc = text.equalsIgnoreCase("skip") ? "" : text;
            storage.updateUserState(adminId, STATE_ADM_PACK_DELIV + payload + "|" + desc, "");
            tg.sendMessage(adminId, "Optional: enter instant in-bot auto-delivery text (or 'skip'):", null, null);
            return;
        }
        if (state.startsWith(STATE_ADM_PACK_DELIV)) {
            String[] parts = state.substring(STATE_ADM_PACK_DELIV.length()).split("\\|", 3);
            String name = parts.length > 0 ? parts[0] : "Product";
            long price = parts.length > 1 ? parseLongSafe(parts[1], 0) : 0;
            String desc = parts.length > 2 ? parts[2] : "";
            String deliv = text.equalsIgnoreCase("skip") ? "" : text;
            storage.addPack(name, price, desc, deliv);
            storage.updateUserState(adminId, STATE_NONE, "");
            tg.sendMessage(adminId, "✅ Product added.", null, null);
            sendAdminPacksMenu(adminId);
            return;
        }
        if (state.startsWith(STATE_ADM_PACK_EDIT_DELIV)) {
            long id = parseLongSafe(state.substring(STATE_ADM_PACK_EDIT_DELIV.length()), -1);
            Models.Pack p = storage.getPack(id);
            storage.updateUserState(adminId, STATE_NONE, "");
            if (p != null) {
                p.deliveryText = text.equalsIgnoreCase("clear") ? "" : text;
                storage.updatePack(p);
                tg.sendMessage(adminId, "✅ Auto-delivery text updated.", null, null);
            }
            sendAdminPacksMenu(adminId);
            return;
        }

        if (state.equals(STATE_ADM_DISC_CODE)) {
            storage.updateUserState(adminId, STATE_ADM_DISC_PCT + text.toUpperCase(Locale.US), "");
            tg.sendMessage(adminId, "Enter discount percent (1-99):", null, null);
            return;
        }
        if (state.startsWith(STATE_ADM_DISC_PCT)) {
            String code = state.substring(STATE_ADM_DISC_PCT.length());
            int pct = parseIntSafe(text.replaceAll("[^0-9]", ""), -1);
            if (pct < 1 || pct > 99) {
                tg.sendMessage(adminId, "Enter a number between 1 and 99:", null, null);
                return;
            }
            storage.updateUserState(adminId, STATE_ADM_DISC_DAYS + code + "|" + pct, "");
            tg.sendMessage(adminId, "Valid for how many days? (0 = never expires):", null, null);
            return;
        }
        if (state.startsWith(STATE_ADM_DISC_DAYS)) {
            String[] parts = state.substring(STATE_ADM_DISC_DAYS.length()).split("\\|");
            String code = parts[0];
            int pct = parseIntSafe(parts[1], 10);
            int days = parseIntSafe(text.replaceAll("[^0-9]", ""), 0);
            Models.DiscountCode dc = new Models.DiscountCode();
            dc.code = code;
            dc.percent = pct;
            dc.expiresAt = days > 0 ? System.currentTimeMillis() + (days * 86400_000L) : 0;
            dc.createdBy = adminId;
            storage.saveDiscountCode(dc);
            storage.updateUserState(adminId, STATE_NONE, "");
            tg.sendMessage(adminId, "✅ Discount code created: " + code, null, null);
            sendAdminDiscountsMenu(adminId);
            return;
        }

        if (state.equals(STATE_ADM_CH_ID)) {
            String raw = text.trim();
            if (raw.contains("t.me/+") || raw.contains("joinchat/")) {
                tg.sendMessage(adminId,
                        "⚠️ Private invite links cannot be used as channel ID.\n"
                        + "Forward a message from that channel to @userinfobot to get its numeric ID (starts with -100), then send that number.",
                        null, null);
                return;
            }
            String norm = normalizeChannelId(raw);
            storage.updateUserState(adminId, STATE_ADM_CH_LINK + norm, "");
            tg.sendMessage(adminId, "Send invite link for this channel (or 'skip' if public @username):", null, null);
            return;
        }
        if (state.startsWith(STATE_ADM_CH_LINK)) {
            String chatId = state.substring(STATE_ADM_CH_LINK.length()).trim();
            String link = text.equalsIgnoreCase("skip") ? "" : text.trim();
            String title = tg.checkChannelTitle(chatId);
            if (title == null) {
                storage.updateUserState(adminId, STATE_NONE, "");
                tg.sendMessage(adminId,
                        "⚠️ Could not verify access to " + chatId
                        + ". Make sure the bot is an Admin in that channel and the ID is correct.",
                        null, null);
                return;
            }
            storage.addChannel(chatId, title, link);
            storage.updateUserState(adminId, STATE_NONE, "");
            tg.sendMessage(adminId, "✅ Channel verified & added: " + title, null, null);
            sendAdminChannelsMenu(adminId);
            return;
        }

        if (state.equals(STATE_ADM_SET_PAY)) {
            storage.setSetting(BotConfig.KEY_PAYMENT_DETAILS, text);
            storage.updateUserState(adminId, STATE_NONE, "");
            tg.sendMessage(adminId, "✅ Payment details saved.", null, null);
            sendAdminSettingsMenu(adminId);
            return;
        }
        if (state.equals(STATE_ADM_SET_HOLDER)) {
            storage.setSetting(BotConfig.KEY_PAYMENT_HOLDER, text);
            storage.updateUserState(adminId, STATE_NONE, "");
            tg.sendMessage(adminId, "✅ Account holder saved.", null, null);
            sendAdminSettingsMenu(adminId);
            return;
        }
        if (state.equals(STATE_ADM_SET_WELCOME)) {
            storage.setSetting(BotConfig.KEY_WELCOME_TEXT, text.equalsIgnoreCase("clear") ? "" : text);
            storage.updateUserState(adminId, STATE_NONE, "");
            tg.sendMessage(adminId, "✅ Welcome text updated.", null, null);
            sendAdminSettingsMenu(adminId);
            return;
        }
        if (state.equals(STATE_ADM_SET_CURR)) {
            storage.setSetting(BotConfig.KEY_CURRENCY, text.trim());
            storage.updateUserState(adminId, STATE_NONE, "");
            tg.sendMessage(adminId, "✅ Currency updated to " + text.trim(), null, null);
            sendAdminSettingsMenu(adminId);
            return;
        }
        if (state.equals(STATE_ADM_ADD_ADMIN)) {
            long newId = parseLongSafe(text.replaceAll("[^0-9]", ""), -1);
            storage.updateUserState(adminId, STATE_NONE, "");
            if (newId > 0) {
                storage.setUserAdmin(newId, true);
                tg.sendMessage(adminId, "✅ Admin added: " + newId, null, null);
            } else {
                tg.sendMessage(adminId, "❌ Invalid numeric Telegram ID.", null, null);
            }
            sendAdminManagementMenu(adminId);
            return;
        }
        if (state.equals(STATE_ADM_BROADCAST)) {
            storage.updateUserState(adminId, STATE_NONE, "");
            int sent = 0;
            for (Models.User u : storage.getAllUsers()) {
                if (tg.sendMessage(u.userId, text, null, null)) sent++;
            }
            tg.sendMessage(adminId, "✅ Broadcast sent to " + sent + " user(s).", null, null);
            sendAdminHome(adminId);
        }
    }

    private void approveOrder(String cqId, long adminId, long orderId) {
        Models.Order order = storage.getOrder(orderId);
        if (order == null || !"pending_review".equals(order.status)) {
            tg.answerCallbackQuery(cqId, "Order already processed.", true);
            return;
        }
        order.status = "approved";
        order.reviewedBy = adminId;
        storage.updateOrder(order);
        if (!order.discountCode.isEmpty()) {
            storage.recordDiscountUsage(order.discountCode, order.userId, order.id);
        }

        String reward = "";
        if ("1".equals(storage.getSetting(BotConfig.KEY_LOYALTY_ENABLED, BotConfig.DEFAULT_LOYALTY_ENABLED))) {
            int pct = parseIntSafe(storage.getSetting(BotConfig.KEY_LOYALTY_PERCENT, BotConfig.DEFAULT_LOYALTY_PERCENT), 10);
            int days = parseIntSafe(storage.getSetting(BotConfig.KEY_LOYALTY_EXPIRE_DAYS, BotConfig.DEFAULT_LOYALTY_EXPIRE_DAYS), 30);
            String code = "VIP" + (100000 + new Random().nextInt(900000));
            Models.DiscountCode dc = new Models.DiscountCode();
            dc.code = code;
            dc.percent = pct;
            dc.ownerUserId = order.userId;
            dc.isLoyalty = true;
            dc.maxUses = 1;
            dc.expiresAt = days > 0 ? System.currentTimeMillis() + (days * 86400_000L) : 0;
            dc.createdBy = adminId;
            storage.saveDiscountCode(dc);
            reward = tf("loyalty_reward", pct, code);
        }

        Models.Pack pack = storage.getPack(order.packId);
        if (isInBotDelivery()) {
            if (pack != null && pack.deliveryText != null && !pack.deliveryText.trim().isEmpty()) {
                tg.sendMessage(order.userId, tf("order_approved_inbot", order.id, escapeHtml(pack.deliveryText)) + reward, "HTML", null);
                tg.answerCallbackQuery(cqId, "Approved & auto-delivered ✅", false);
            } else {
                tg.sendMessage(order.userId, t("order_approved_wait_delivery").replace("%d", String.valueOf(order.id)) + reward, "HTML", null);
                tg.answerCallbackQuery(cqId, "Approved ✅", false);
                List<List<Models.InlineButton>> kb = Collections.singletonList(
                        Collections.singletonList(Models.InlineButton.callback(t("btn_adm_deliver"), "a_deliv:" + order.id))
                );
                tg.sendMessage(adminId, "Order #" + order.id + " approved. Send the product inside the bot:", null, kb);
            }
        } else {
            tg.sendMessage(order.userId, tf("order_approved_dm", order.id) + reward, "HTML", null);
            tg.answerCallbackQuery(cqId, "Approved ✅", false);
        }
    }

    private void rejectOrder(String cqId, long adminId, long orderId) {
        Models.Order order = storage.getOrder(orderId);
        if (order == null || !"pending_review".equals(order.status)) {
            tg.answerCallbackQuery(cqId, "Order already processed.", true);
            return;
        }
        order.status = "rejected";
        order.reviewedBy = adminId;
        storage.updateOrder(order);
        tg.sendMessage(order.userId, tf("order_rejected", order.id), null, userHomeKeyboard());
        tg.answerCallbackQuery(cqId, "Rejected ❌", false);
    }

    private void sendAdminPacksMenu(long adminId) {
        List<Models.Pack> packs = storage.getPacks(false);
        StringBuilder sb = new StringBuilder(t("btn_adm_packs") + "\n\n");
        List<List<Models.InlineButton>> kb = new ArrayList<>();
        if (packs.isEmpty()) {
            sb.append("—");
        } else {
            for (Models.Pack p : packs) {
                sb.append("• <b>").append(escapeHtml(p.name)).append("</b> — ")
                  .append(formatPrice(p.price)).append(" ").append(escapeHtml(getCurrency()))
                  .append(p.deliveryText != null && !p.deliveryText.isEmpty() ? " [Auto]" : "").append("\n");
                kb.add(Arrays.asList(
                        Models.InlineButton.callback("🎁 " + truncate(p.name, 10), "a_pk_ed:" + p.id),
                        Models.InlineButton.callback("🗑 " + truncate(p.name, 10), "a_pk_del:" + p.id)
                ));
            }
        }
        kb.add(Collections.singletonList(Models.InlineButton.callback("➕ Add Product", "a_pk_add")));
        kb.add(Collections.singletonList(Models.InlineButton.callback(t("btn_adm_back"), "a_home")));
        tg.sendMessage(adminId, sb.toString(), "HTML", kb);
    }

    private void sendAdminDiscountsMenu(long adminId) {
        List<Models.DiscountCode> list = storage.getDiscountCodes();
        StringBuilder sb = new StringBuilder(t("btn_adm_discounts") + "\n\n");
        List<List<Models.InlineButton>> kb = new ArrayList<>();
        if (list.isEmpty()) {
            sb.append("—");
        } else {
            for (Models.DiscountCode dc : list) {
                sb.append("• <code>").append(escapeHtml(dc.code)).append("</code> (-").append(dc.percent).append("%)\n");
                kb.add(Collections.singletonList(Models.InlineButton.callback("🗑 " + dc.code, "a_dc_del:" + dc.code)));
            }
        }
        kb.add(Collections.singletonList(Models.InlineButton.callback("➕ Create Code", "a_dc_add")));
        kb.add(Collections.singletonList(Models.InlineButton.callback(t("btn_adm_back"), "a_home")));
        tg.sendMessage(adminId, sb.toString(), "HTML", kb);
    }

    private void sendAdminChannelsMenu(long adminId) {
        List<Models.Channel> channels = storage.getChannels();
        StringBuilder sb = new StringBuilder(t("btn_adm_channels") + "\n\n");
        List<List<Models.InlineButton>> kb = new ArrayList<>();
        if (channels.isEmpty()) {
            sb.append("—");
        } else {
            for (Models.Channel ch : channels) {
                sb.append("• ").append(escapeHtml(ch.title.isEmpty() ? ch.chatId : ch.title))
                  .append(" (<code>").append(escapeHtml(ch.chatId)).append("</code>)\n");
                kb.add(Collections.singletonList(Models.InlineButton.callback("🗑 " + truncate(ch.chatId, 16), "a_ch_del:" + ch.id)));
            }
        }
        kb.add(Collections.singletonList(Models.InlineButton.callback("➕ Add Channel", "a_ch_add")));
        kb.add(Collections.singletonList(Models.InlineButton.callback(t("btn_adm_back"), "a_home")));
        tg.sendMessage(adminId, sb.toString(), "HTML", kb);
    }

    private void sendRecentOrders(long adminId) {
        List<Models.Order> orders = storage.getRecentOrders(10);
        StringBuilder sb = new StringBuilder(t("btn_adm_orders") + "\n\n");
        if (orders.isEmpty()) {
            sb.append("—");
        } else {
            for (Models.Order o : orders) {
                sb.append("#").append(o.id).append(" | ").append(escapeHtml(o.packName))
                  .append(" | ").append(formatPrice(o.finalPrice)).append(" ").append(escapeHtml(getCurrency()))
                  .append(" | <b>").append(o.status).append("</b>\n");
            }
        }
        List<List<Models.InlineButton>> kb = Collections.singletonList(
                Collections.singletonList(Models.InlineButton.callback(t("btn_adm_back"), "a_home")));
        tg.sendMessage(adminId, sb.toString(), "HTML", kb);
    }

    private void sendAdminSettingsMenu(long adminId) {
        String pay = storage.getSetting(BotConfig.KEY_PAYMENT_DETAILS, "");
        String holder = storage.getSetting(BotConfig.KEY_PAYMENT_HOLDER, "");
        String curr = getCurrency();
        boolean msgOn = isAllowUserMessages();
        boolean inBot = isInBotDelivery();
        boolean loyOn = "1".equals(storage.getSetting(BotConfig.KEY_LOYALTY_ENABLED, BotConfig.DEFAULT_LOYALTY_ENABLED));

        String text = "⚙️ <b>" + t("btn_adm_settings") + "</b>\n\n"
                + "💳 Payment: " + (pay.isEmpty() ? "-" : "<code>" + escapeHtml(pay) + "</code>") + "\n"
                + "👤 Holder: " + (holder.isEmpty() ? "-" : escapeHtml(holder)) + "\n"
                + "💱 Currency: <b>" + escapeHtml(curr) + "</b>\n"
                + "💬 User messages: <b>" + (msgOn ? t("state_on") : t("state_off")) + "</b>\n"
                + "🚚 Delivery mode: <b>" + (inBot ? t("mode_inbot") : t("mode_dm")) + "</b>\n"
                + "🎁 Loyalty codes: <b>" + (loyOn ? t("state_on") : t("state_off")) + "</b>";

        List<List<Models.InlineButton>> kb = new ArrayList<>();
        kb.add(Arrays.asList(
                Models.InlineButton.callback("💳 Payment", "a_s_pay"),
                Models.InlineButton.callback("👤 Holder", "a_s_hold")
        ));
        kb.add(Arrays.asList(
                Models.InlineButton.callback("👋 Welcome", "a_s_wel"),
                Models.InlineButton.callback("💱 Currency", "a_s_curr")
        ));
        kb.add(Collections.singletonList(Models.InlineButton.callback(
                "💬 Messages: " + (msgOn ? t("state_on") : t("state_off")), "a_s_msg_tog")));
        kb.add(Collections.singletonList(Models.InlineButton.callback(
                "🚚 Mode: " + (inBot ? t("mode_inbot") : t("mode_dm")), "a_s_mode_tog")));
        kb.add(Collections.singletonList(Models.InlineButton.callback(
                "🎁 Loyalty: " + (loyOn ? t("state_on") : t("state_off")), "a_s_ltog")));
        kb.add(Collections.singletonList(Models.InlineButton.callback(t("btn_adm_back"), "a_home")));
        tg.sendMessage(adminId, text, "HTML", kb);
    }

    private void sendAdminManagementMenu(long ownerId) {
        List<Models.User> sec = storage.getSecondaryAdmins();
        StringBuilder sb = new StringBuilder("👥 <b>" + t("btn_adm_admins") + "</b>\n\n");
        sb.append("👑 Owner: <code>").append(this.ownerId).append("</code>\n\n");
        List<List<Models.InlineButton>> kb = new ArrayList<>();
        for (Models.User u : sec) {
            if (u.userId == this.ownerId) continue;
            sb.append("• ").append(escapeHtml(u.firstName)).append(" | <code>").append(u.userId).append("</code>\n");
            kb.add(Collections.singletonList(Models.InlineButton.callback("🚫 Remove " + u.userId, "a_adm_rm:" + u.userId)));
        }
        kb.add(Collections.singletonList(Models.InlineButton.callback("➕ Add Admin ID", "a_adm_add")));
        kb.add(Collections.singletonList(Models.InlineButton.callback(t("btn_adm_back"), "a_home")));
        tg.sendMessage(ownerId, sb.toString(), "HTML", kb);
    }

    // ==================== Helpers ====================

    private List<List<Models.InlineButton>> userHomeKeyboard() {
        List<List<Models.InlineButton>> kb = new ArrayList<>();
        kb.add(Collections.singletonList(Models.InlineButton.callback(t("btn_view_packs"), "u_packs")));
        if (isAllowUserMessages()) {
            kb.add(Collections.singletonList(Models.InlineButton.callback(t("btn_msg_admin"), "u_msg")));
        }
        return kb;
    }

    private String normalizeChannelId(String raw) {
        String s = raw.trim();
        if (s.startsWith("https://t.me/")) s = s.substring("https://t.me/".length());
        else if (s.startsWith("http://t.me/")) s = s.substring("http://t.me/".length());
        else if (s.startsWith("t.me/")) s = s.substring("t.me/".length());
        int slash = s.indexOf('/');
        if (slash > 0) s = s.substring(0, slash);
        if (!s.startsWith("@") && !s.startsWith("-100") && !s.matches("^-?\\d+$")) {
            s = "@" + s;
        }
        return s;
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private static String formatPrice(long price) {
        return new DecimalFormat("#,###").format(price);
    }

    private static int parseIntSafe(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; }
    }

    private static long parseLongSafe(String s, long def) {
        try { return Long.parseLong(s.trim()); } catch (Exception e) { return def; }
    }
}
