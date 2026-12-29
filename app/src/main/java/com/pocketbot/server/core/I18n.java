package com.pocketbot.server.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Lightweight 3-language localization helper (English, Russian, Persian).
 * Language is selected at runtime by the server operator.
 */
public final class I18n {
    public static final String EN = "en";
    public static final String RU = "ru";
    public static final String FA = "fa";

    private static final Map<String, String[]> STRINGS = new HashMap<>();

    static {
        // Format: put(key, EN, RU, FA)
        put("app_title", "PocketBot Server", "PocketBot Сервер", "سرور پاکت‌بات");
        put("app_subtitle", "Self-hosted Telegram Store & Delivery Bot", "Локальный Telegram-бот для продаж и выдачи", "سرور شخصی ربات فروش و تحویل تلگرام");
        put("card_language", "Language", "Язык", "زبان برنامه و ربات");
        put("card_setup", "Bot Credentials", "Настройки бота", "تنظیمات اتصال ربات");
        put("card_server", "Server Control", "Управление сервером", "کنترل سرور");
        put("card_features", "Bot Features", "Функции бота", "امکانات و رفتار ربات");

        put("hint_token", "BotFather Token", "Токен от BotFather", "توکن ربات از BotFather");
        put("hint_owner_id", "Owner Numeric Telegram ID", "Числовой Telegram ID владельца", "آیدی عددی مالک ربات");
        put("hint_currency", "Currency Label (e.g. USD, RUB, Toman)", "Валюта (напр. USD, RUB, Toman)", "واحد پول (مثلاً Toman, USD, RUB)");
        put("btn_test_save", "Verify & Save Credentials", "Проверить и сохранить", "بررسی و ذخیره اطلاعات");
        put("btn_start_server", "Start Bot Server", "Запустить сервер", "شروع سرور ربات");
        put("btn_stop_server", "Stop Bot Server", "Остановить сервер", "توقف سرور ربات");
        put("btn_battery_opt", "Disable Battery Optimization", "Отключить оптимизацию батареи", "غیرفعال‌سازی بهینه‌سازی باتری");
        put("btn_copy_errors", "Copy Last Hour Errors", "Копировать ошибки за час", "کپی خطاهای ۱ ساعت اخیر");

        put("sw_allow_messages", "Allow users to message admin", "Разрешить пользователям писать админу", "اجازه ارسال پیام به ادمین");
        put("sw_in_bot_delivery", "In-bot delivery (instead of manual DM)", "Выдача внутри бота (вместо ЛС)", "تحویل داخل ربات (به‌جای مراجعه به پی‌وی)");
        put("sw_notify_start", "Notify all users when server starts", "Уведомлять пользователей о запуске", "اطلاع‌رسانی به کاربران هنگام شروع سرور");

        put("status_running", "Server: Running", "Сервер: Работает", "وضعیت سرور: فعال ✅");
        put("status_stopped", "Server: Stopped", "Сервер: Остановлен", "وضعیت سرور: متوقف ⚪️");
        put("status_connecting", "Connecting to Telegram...", "Подключение к Telegram...", "در حال اتصال به تلگرام...");
        put("status_connected", "Connected to Telegram", "Подключено к Telegram", "فعال و متصل به تلگرام");
        put("status_conn_error", "Connection error, retrying...", "Ошибка связи, повтор...", "خطا در ارتباط با تلگرام، تلاش مجدد...");
        put("status_missing_cfg", "Please enter and save Bot Token & Owner ID first.", "Сначала введите и сохраните токен и ID владельца.", "ابتدا توکن ربات و آیدی عددی مالک را وارد و ذخیره کنید.");
        put("status_bot_saved", "Connected as @%s", "Подключено как @%s", "متصل به ربات @%s");
        put("toast_saved", "Credentials verified & saved!", "Данные проверены и сохранены!", "اطلاعات بررسی و ذخیره شد ✅");
        put("toast_invalid_token", "Invalid token or network error: %s", "Неверный токен или ошибка сети: %s", "توکن نامعتبر یا خطای شبکه: %s");
        put("toast_invalid_owner", "Owner ID must be a valid positive number.", "ID владельца должен быть положительным числом.", "آیدی مالک باید یک عدد مثبت معتبر باشد.");
        put("toast_no_errors", "No errors in the last hour.", "За последний час ошибок нет.", "در ۱ ساعت اخیر خطایی ثبت نشده است ✅");
        put("toast_errors_copied", "Copied %d error(s) to clipboard.", "Скопировано ошибок: %d", "%d خطا کپی شد 📋");
        put("toast_battery_ok", "Battery optimization is already disabled.", "Оптимизация батареи уже отключена.", "بهینه‌سازی باتری قبلاً غیرفعال شده است ✅");

        // Bot commands menu
        put("cmd_start", "Start / Main menu", "Старт / Главное меню", "شروع و بازگشت به منوی اصلی");
        put("cmd_admin", "Admin panel", "Панель администратора", "پنل مدیریت");

        // Common bot messages
        put("bot_paused", "The bot is temporarily paused.", "Бот временно приостановлен.", "ربات موقتاً متوقف است.");
        put("bot_cancelled", "Action cancelled.", "Действие отменено.", "عملیات لغو شد.");
        put("bot_server_started", "🟢 Bot server started.\nStart count: %d\nUsers: %d\nDelivery mode: %s",
                "🟢 Сервер бота запущен.\nЗапуск №: %d\nПользователей: %d\nРежим выдачи: %s",
                "🟢 سرور ربات راه‌اندازی شد.\nدفعه شروع: %d\nتعداد کاربران: %d\nحالت تحویل: %s");
        put("bot_ready_broadcast", "The bot is back online and ready for orders.", "Бот снова онлайн и готов принимать заказы.", "اکنون ربات آماده است و می‌توانید درخواست خود را ثبت کنید.");
        put("bot_use_menu", "Please use the menu buttons below.", "Пожалуйста, используйте кнопки меню ниже.", "لطفاً از دکمه‌های منو استفاده کنید.");
        put("bot_use_msg_btn", "Please use the menu buttons. To message the admin, tap \"Message Admin\" first.",
                "Используйте кнопки меню. Чтобы написать админу, сначала нажмите «Написать админу».",
                "لطفاً از گزینه‌های منو استفاده کنید. برای ارسال پیام به ادمین ابتدا روی دکمه «ارسال پیام به ادمین» بزنید.");
        put("bot_msg_disabled", "Direct messaging to the admin is currently disabled.", "Прямые сообщения админу отключены.", "ارسال پیام مستقیم به ادمین در حال حاضر غیرفعال است.");
        put("bot_unsupported", "Only menu actions, text messages, and payment receipt photos are supported.",
                "Поддерживаются только кнопки меню, текст и фото чека оплаты.",
                "فقط استفاده از دکمه‌های منو، ارسال متن و ارسال عکس رسید قابل قبول است.");

        // Membership
        put("join_prompt", "⚠️ Please join the required channel(s) below, then tap \"Check Membership\":",
                "⚠️ Пожалуйста, подпишитесь на каналы ниже и нажмите «Проверить подписку»:",
                "⚠️ برای استفاده از ربات، ابتدا در کانال‌های زیر عضو شوید و سپس دکمه «بررسی عضویت» را بزنید:");
        put("btn_join_ch", "Join %s", "Подписаться: %s", "عضویت در %s");
        put("btn_check_join", "Check Membership ✅", "Проверить подписку ✅", "بررسی عضویت ✅");
        put("join_ok", "Membership verified ✅", "Подписка подтверждена ✅", "عضویت شما تایید شد ✅");
        put("join_missing", "You haven't joined all required channels yet!", "Вы еще не подписались на все каналы!", "هنوز در همه کانال‌های اجباری عضو نشده‌اید!");

        // User buttons & catalog
        put("btn_view_packs", "📋 Browse Products", "📋 Каталог товаров", "📋 مشاهده لیست پک‌ها");
        put("btn_msg_admin", "💬 Message Admin", "💬 Написать админу", "💬 ارسال پیام به ادمین");
        put("btn_buy", "🛒 Buy / Order", "🛒 Купить", "🛒 خرید و ثبت سفارش");
        put("btn_apply_discount", "🎟 Discount Code", "🎟 Промокод", "🎟 اعمال کد تخفیف");
        put("btn_back_packs", "↩️ Back to List", "↩️ Назад к списку", "↩️ بازگشت به لیست");

        put("packs_empty", "No products are available right now. Please check back later.",
                "Сейчас товаров нет. Пожалуйста, загляните позже.",
                "در حال حاضر محصولی ثبت نشده است. لطفاً کمی بعد دوباره بررسی کنید.");
        put("packs_header", "📋 <b>Available Products</b>\n\n", "📋 <b>Доступные товары</b>\n\n", "📋 <b>لیست محصولات و پک‌ها</b>\n\n");
        put("packs_footer", "\nSelect an item below:", "\nВыберите нужный вариант:", "\nبرای انتخاب، روی گزینه مورد نظر کلیک کنید:");
        put("pack_not_found", "This product was not found or is inactive.", "Товар не найден или недоступен.", "این محصول یافت نشد یا غیرفعال شده است.");
        put("pack_detail", "📦 <b>%s</b>\n\n%s\n💰 Price: <b>%s %s</b>",
                "📦 <b>%s</b>\n\n%s\n💰 Цена: <b>%s %s</b>",
                "📦 <b>%s</b>\n\n%s\n💰 قیمت: <b>%s %s</b>");
        put("pack_detail_discount", "\n🎟 Discount (%s): <b>-%d%%</b>\n✅ Final Price: <b>%s %s</b>",
                "\n🎟 Промокод (%s): <b>-%d%%</b>\n✅ Итого: <b>%s %s</b>",
                "\n🎟 کد تخفیف (%s): <b>-%d%%</b>\n✅ مبلغ نهایی: <b>%s %s</b>");

        // Discounts
        put("ask_discount", "Enter your discount code (or send /cancel):", "Введите промокод (или /cancel):", "کد تخفیف خود را وارد کنید (یا /cancel بزنید):");
        put("disc_invalid", "Invalid or expired discount code.", "Неверный или истекший промокод.", "کد تخفیف نامعتبر یا منقضی شده است.");
        put("disc_wrong_pack", "This code is not valid for the selected product.", "Этот промокод не подходит для выбранного товара.", "این کد تخفیف برای این محصول معتبر نیست.");
        put("disc_used", "You have already used this discount code.", "Вы уже использовали этот промокод.", "شما قبلاً از این کد تخفیف استفاده کرده‌اید.");
        put("disc_applied", "✅ Discount code applied (-%d%%)!", "✅ Промокод применен (-%d%%)!", "✅ کد تخفیف اعمال شد (-%d%%)!");

        // Orders & receipts
        put("payment_missing", "Payment details are not configured yet. Please contact support.",
                "Реквизиты оплаты еще не настроены. Обратитесь к администратору.",
                "اطلاعات پرداخت هنوز توسط مدیر تنظیم نشده است. لطفاً با پشتیبانی تماس بگیرید.");
        put("order_payment_msg", "🧾 <b>Order #%d</b>\n📦 Product: <b>%s</b>\n💰 Amount: <b>%s %s</b>\n\n💳 Payment details:\n<code>%s</code>\n👤 Account holder: %s\n\n📸 Please send a <b>photo</b> of your payment receipt here.",
                "🧾 <b>Заказ №%d</b>\n📦 Товар: <b>%s</b>\n💰 Сумма: <b>%s %s</b>\n\n💳 Реквизиты:\n<code>%s</code>\n👤 Получатель: %s\n\n📸 Отправьте сюда <b>фото</b> чека об оплате.",
                "🧾 <b>سفارش #%d</b>\n📦 محصول: <b>%s</b>\n💰 مبلغ قابل پرداخت: <b>%s %s</b>\n\n💳 اطلاعات پرداخت:\n<code>%s</code>\n👤 صاحب حساب: %s\n\n📸 پس از پرداخت، <b>عکس رسید</b> را همینجا ارسال کنید.");
        put("receipt_received_dm", "✅ Your receipt for order #%d was received. After review, the admin will contact you directly.",
                "✅ Чек по заказу №%d получен. После проверки админ свяжется с вами в ЛС.",
                "✅ رسید سفارش #%d دریافت شد. پس از تایید، مدیر به پی‌وی شما مراجعه می‌کند.");
        put("receipt_received_inbot", "✅ Your receipt for order #%d was received. After approval, your order will be delivered right here in the bot.",
                "✅ Чек по заказу №%d получен. После проверки заказ будет выдан прямо здесь.",
                "✅ رسید سفارش #%d دریافت شد. پس از تایید، سفارش همینجا داخل ربات برایتان ارسال می‌شود.");
        put("receipt_no_order", "You don't have an active order waiting for a receipt. Select a product first.",
                "У вас нет активного заказа для отправки чека. Сначала выберите товар.",
                "در حال حاضر سفارش بازی برای ثبت رسید ندارید. لطفاً ابتدا از لیست محصولات انتخاب کنید.");
        put("order_approved_dm", "✅ Order #%d approved! The admin will reach out to you shortly.",
                "✅ Заказ №%d подтвержден! Админ скоро свяжется с вами.",
                "✅ سفارش #%d تایید شد! مدیر به‌زودی به پی‌وی شما پیام می‌دهد.");
        put("order_approved_inbot", "✅ Order #%d approved!\n\n🎁 Your delivery:\n%s",
                "✅ Заказ №%d подтвержден!\n\n🎁 Ваш заказ:\n%s",
                "✅ سفارش #%d تایید شد!\n\n🎁 تحویل سفارش شما:\n%s");
        put("order_approved_wait_delivery", "✅ Order #%d approved! The admin is sending your item here shortly.",
                "✅ Заказ №%d подтвержден! Админ сейчас отправит ваш товар сюда.",
                "✅ سفارش #%d تایید شد! مدیر هم‌اکنون سفارش شما را همینجا ارسال می‌کند.");
        put("order_rejected", "❌ Order #%d was rejected. If you believe this is a mistake, please contact support.",
                "❌ Заказ №%d отклонен. Если это ошибка, свяжитесь с поддержкой.",
                "❌ سفارش #%d رد شد. در صورت وجود سوال با پشتیبانی تماس بگیرید.");
        put("loyalty_reward", "\n\n🎁 Thank you! Here is your personal <b>%d%%</b> loyalty discount code for your next order: <code>%s</code>",
                "\n\n🎁 Спасибо за покупку! Ваш личный промокод на <b>%d%%</b> для следующего заказа: <code>%s</code>",
                "\n\n🎁 ممنون از خرید شما! کد تخفیف وفاداری <b>%d%%</b> برای خرید بعدی: <code>%s</code>");

        // User messaging admin
        put("ask_user_msg", "Write your message for the admin (or send /cancel):", "Напишите сообщение для админа (или /cancel):", "پیام خود را برای ادمین بنویسید و ارسال کنید (یا /cancel بزنید):");
        put("user_msg_sent", "✅ Your message has been sent to the admin.", "✅ Ваше сообщение отправлено админу.", "✅ پیام شما با موفقیت ارسال شد.");
        put("msg_from_user", "📩 <b>Message from User</b>\n👤 %s%s | <code>%d</code>%s\n\n%s",
                "📩 <b>Сообщение от пользователя</b>\n👤 %s%s | <code>%d</code>%s\n\n%s",
                "📩 <b>پیام جدید از کاربر</b>\n👤 %s%s | <code>%d</code>%s\n\n%s");

        // Admin panel
        put("adm_no_access", "Access denied.", "Доступ запрещен.", "شما دسترسی ادمین ندارید.");
        put("adm_home", "🛠 <b>Admin Panel</b>\n\n👥 Users: <b>%d</b>\n📦 Products: <b>%d</b>\n🎟 Discounts: <b>%d</b>\n📢 Channels: <b>%d</b>\n⏳ Pending orders: <b>%d</b>\n✅ Approved orders: <b>%d</b>\n🚚 Delivery: <b>%s</b>\n💬 User messages: <b>%s</b>",
                "🛠 <b>Панель администратора</b>\n\n👥 Пользователей: <b>%d</b>\n📦 Товаров: <b>%d</b>\n🎟 Промокодов: <b>%d</b>\n📢 Каналов: <b>%d</b>\n⏳ Ожидают проверки: <b>%d</b>\n✅ Подтверждено: <b>%d</b>\n🚚 Выдача: <b>%s</b>\n💬 Сообщения: <b>%s</b>",
                "🛠 <b>پنل مدیریت ربات</b>\n\n👥 کاربران: <b>%d</b>\n📦 محصولات: <b>%d</b>\n🎟 کدهای تخفیف: <b>%d</b>\n📢 کانال‌های اجباری: <b>%d</b>\n⏳ سفارش در انتظار: <b>%d</b>\n✅ سفارش تاییدشده: <b>%d</b>\n🚚 حالت تحویل: <b>%s</b>\n💬 پیام به ادمین: <b>%s</b>");

        put("mode_inbot", "In-bot", "Внутри бота", "داخل ربات");
        put("mode_dm", "Manual DM", "Вручную в ЛС", "پی‌وی دستی");
        put("state_on", "ON", "ВКЛ", "روشن");
        put("state_off", "OFF", "ВЫКЛ", "خاموش");

        put("btn_adm_packs", "📦 Products", "📦 Товары", "📦 محصولات / پک‌ها");
        put("btn_adm_discounts", "🎟 Discounts", "🎟 Промокоды", "🎟 کدهای تخفیف");
        put("btn_adm_channels", "📢 Channels", "📢 Каналы", "📢 کانال‌های اجباری");
        put("btn_adm_orders", "🧾 Recent Orders", "🧾 Заказы", "🧾 سفارش‌های اخیر");
        put("btn_adm_broadcast", "📣 Broadcast", "📣 Рассылка", "📣 پیام همگانی");
        put("btn_adm_settings", "⚙️ Settings", "⚙️ Настройки", "⚙️ تنظیمات");
        put("btn_adm_admins", "👥 Admins", "👥 Админы", "👥 مدیریت ادمین‌ها");
        put("btn_adm_back", "↩️ Back to Admin", "↩️ В панель", "↩️ بازگشت به پنل");
        put("btn_adm_approve", "✅ Approve", "✅ Подтвердить", "✅ تایید");
        put("btn_adm_reject", "❌ Reject", "❌ Отклонить", "❌ رد");
        put("btn_adm_reply", "💬 Reply in Bot", "💬 Ответить", "💬 پاسخ داخل ربات");
        put("btn_adm_deliver", "🎁 Send Item in Bot", "🎁 Выдать в боте", "🎁 ارسال محصول در ربات");

        // Admin panel actions & prompts
        put("adm_deleted", "Deleted ✅", "Удалено ✅", "حذف شد ✅");
        put("adm_removed", "Removed ✅", "Удалено ✅", "حذف شد ✅");
        put("adm_approved", "Approved ✅", "Подтверждено ✅", "تایید شد ✅");
        put("adm_approved_auto", "Approved & auto-delivered ✅", "Подтверждено и выдано ✅", "تایید و خودکار تحویل داده شد ✅");
        put("adm_rejected", "Rejected ❌", "Отклонено ❌", "رد شد ❌");
        put("adm_already_done", "Order already processed.", "Заказ уже обработан.", "این سفارش قبلاً بررسی شده است.");
        put("adm_order_not_found", "Order not found.", "Заказ не найден.", "سفارش یافت نشد.");
        put("adm_reply_sent", "✅ Reply sent.", "✅ Ответ отправлен.", "✅ پاسخ ارسال شد.");
        put("adm_reply_fail", "❌ Failed to send reply.", "❌ Не удалось отправить ответ.", "❌ ارسال پاسخ ناموفق بود.");
        put("adm_delivered_ok", "✅ Delivered inside bot!", "✅ Выдано внутри бота!", "✅ داخل ربات تحویل داده شد!");
        put("adm_delivered_fail", "❌ Failed to deliver.", "❌ Не удалось выдать.", "❌ ارسال محصول ناموفق بود.");
        put("adm_approve_send_prompt", "Order #%d approved. Send the product inside the bot:", "Заказ №%d подтвержден. Отправьте товар внутри бота:", "سفارش #%d تایید شد. محصول را همینجا داخل ربات ارسال کنید:");

        put("ask_pack_name", "Enter product name (or /cancel):", "Введите название товара (или /cancel):", "نام محصول را وارد کنید (یا /cancel بزنید):");
        put("ask_pack_price", "Enter price (numbers only):", "Введите цену (только цифры):", "قیمت را وارد کنید (فقط عدد):");
        put("err_pack_price", "Invalid price. Enter numbers only:", "Неверная цена. Введите только цифры:", "قیمت نامعتبر است. فقط عدد وارد کنید:");
        put("ask_pack_desc", "Enter short description (or 'skip'):", "Введите краткое описание (или 'skip'):", "توضیح کوتاه را وارد کنید (یا skip بنویسید):");
        put("ask_pack_deliv", "Optional: enter instant in-bot auto-delivery text (or 'skip'):", "Необязательно: текст автовыдачи (или 'skip'):", "اختیاری: متن تحویل خودکار داخل ربات را وارد کنید (یا skip بنویسید):");
        put("ask_pack_edit_deliv", "Send auto-delivery text for this product (or 'clear' to remove):", "Отправьте текст автовыдачи (или 'clear' для удаления):", "متن تحویل خودکار این محصول را بفرستید (یا clear برای حذف):");
        put("adm_pack_added", "✅ Product added.", "✅ Товар добавлен.", "✅ محصول اضافه شد.");
        put("adm_pack_deliv_updated", "✅ Auto-delivery text updated.", "✅ Текст автовыдачи обновлен.", "✅ متن تحویل خودکار به‌روز شد.");
        put("btn_add_product", "➕ Add Product", "➕ Добавить товар", "➕ افزودن محصول");
        put("tag_auto", " [Auto]", " [Авто]", " [خودکار]");

        put("ask_disc_code", "Enter discount code (e.g. SAVE20):", "Введите промокод (напр. SAVE20):", "کد تخفیف را وارد کنید (مثلاً SAVE20):");
        put("ask_disc_pct", "Enter discount percent (1-99):", "Введите процент скидки (1-99):", "درصد تخفیف را وارد کنید (۱ تا ۹۹):");
        put("err_disc_pct", "Enter a number between 1 and 99:", "Введите число от 1 до 99:", "عددی بین ۱ تا ۹۹ وارد کنید:");
        put("ask_disc_days", "Valid for how many days? (0 = never expires):", "На сколько дней? (0 = бессрочно):", "چند روز معتبر باشد؟ (0 = بدون انقضا):");
        put("adm_disc_created", "✅ Discount code created: %s", "✅ Промокод создан: %s", "✅ کد تخفیف ساخته شد: %s");
        put("btn_create_code", "➕ Create Code", "➕ Создать промокод", "➕ ساخت کد تخفیف");

        put("ask_ch_id", "Send channel @username or numeric ID (-100...).\nMake sure the bot is an Admin in that channel.",
                "Отправьте @username канала или ID (-100...).\nУбедитесь, что бот является админом канала.",
                "آیدی کانال (@username یا عدد -100...) را بفرستید.\nمطمئن شوید ربات در آن کانال ادمین است.");
        put("err_ch_invite", "⚠️ Private invite links cannot be used as channel ID.\nForward a message from that channel to @userinfobot to get its numeric ID (starts with -100), then send that number.",
                "⚠️ Приватную ссылку-приглашение нельзя использовать как ID.\nПерешлите сообщение из канала боту @userinfobot, чтобы получить ID (-100...), и отправьте его.",
                "⚠️ لینک دعوت خصوصی به‌عنوان آیدی کانال قابل قبول نیست.\nیک پیام از کانال را به @userinfobot فوروارد کنید و آیدی عددی (شروع‌شده با -100) را ارسال کنید.");
        put("ask_ch_link", "Send invite link for this channel (or 'skip' if public @username):",
                "Отправьте ссылку-приглашение (или 'skip' для публичного канала):",
                "لینک دعوت کانال را بفرستید (یا skip برای کانال عمومی با @username):");
        put("err_ch_access", "⚠️ Could not verify access to %s. Make sure the bot is an Admin in that channel and the ID is correct.",
                "⚠️ Не удалось проверить доступ к %s. Убедитесь, что бот — админ канала и ID верный.",
                "⚠️ دسترسی به %s تایید نشد. مطمئن شوید ربات در کانال ادمین است و آیدی درست است.");
        put("adm_ch_added", "✅ Channel verified & added: %s", "✅ Канал проверен и добавлен: %s", "✅ کانال تایید و اضافه شد: %s");
        put("btn_add_channel", "➕ Add Channel", "➕ Добавить канал", "➕ افزودن کانال");

        put("ask_deliver_order", "Send the text or photo to deliver to the buyer for order #%d (or /cancel):",
                "Отправьте текст или фото для выдачи по заказу №%d (или /cancel):",
                "متن یا عکس محصول را برای تحویل سفارش #%d ارسال کنید (یا /cancel بزنید):");
        put("ask_reply_user", "Send text or photo reply to user %d (or /cancel):",
                "Отправьте текст или фото в ответ пользователю %d (или /cancel):",
                "متن یا عکس پاسخ را برای کاربر %d ارسال کنید (یا /cancel بزنید):");
        put("ask_broadcast", "Send the broadcast text message (or /cancel):",
                "Отправьте текст для рассылки (или /cancel):",
                "متن پیام همگانی را ارسال کنید (یا /cancel بزنید):");
        put("adm_bc_sent", "✅ Broadcast sent to %d user(s).", "✅ Рассылка отправлена (%d).", "✅ پیام همگانی به %d کاربر ارسال شد.");

        put("ask_pay", "Send payment details (card/wallet/account):", "Отправьте реквизиты оплаты (карта/кошелек):", "اطلاعات پرداخت (شماره کارت/کیف‌پول) را بفرستید:");
        put("ask_holder", "Send account holder name:", "Отправьте имя получателя:", "نام صاحب حساب را بفرستید:");
        put("ask_welcome", "Send welcome text (or 'clear' to remove):", "Отправьте текст приветствия (или 'clear' для удаления):", "متن خوش‌آمدگویی را بفرستید (یا clear برای حذف):");
        put("ask_curr", "Send currency label (e.g. USD, RUB, Toman):", "Отправьте название валюты (напр. USD, RUB, Toman):", "واحد پول را بفرستید (مثلاً Toman, USD, RUB):");
        put("adm_pay_saved", "✅ Payment details saved.", "✅ Реквизиты сохранены.", "✅ اطلاعات پرداخت ذخیره شد.");
        put("adm_holder_saved", "✅ Account holder saved.", "✅ Получатель сохранен.", "✅ نام صاحب حساب ذخیره شد.");
        put("adm_welcome_saved", "✅ Welcome text updated.", "✅ Приветствие обновлено.", "✅ متن خوش‌آمدگویی به‌روز شد.");
        put("adm_curr_saved", "✅ Currency updated to %s", "✅ Валюта обновлена: %s", "✅ واحد پول تغییر یافت به %s");

        put("ask_add_admin", "Send the numeric Telegram user ID to grant admin access:", "Отправьте числовой Telegram ID для выдачи прав админа:", "آیدی عددی تلگرام را برای افزودن ادمین بفرستید:");
        put("adm_added", "✅ Admin added: %d", "✅ Админ добавлен: %d", "✅ ادمین اضافه شد: %d");
        put("err_invalid_id", "❌ Invalid numeric Telegram ID.", "❌ Неверный числовой Telegram ID.", "❌ آیدی عددی تلگرام نامعتبر است.");
        put("adm_owner_label", "👑 Owner: ", "👑 Владелец: ", "👑 مالک: ");
        put("btn_remove_admin", "🚫 Remove %d", "🚫 Удалить %d", "🚫 حذف %d");
        put("btn_add_admin", "➕ Add Admin ID", "➕ Добавить админа", "➕ افزودن ادمین");

        put("set_pay_lbl", "💳 Payment: ", "💳 Оплата: ", "💳 پرداخت: ");
        put("set_holder_lbl", "👤 Holder: ", "👤 Получатель: ", "👤 صاحب حساب: ");
        put("set_curr_lbl", "💱 Currency: ", "💱 Валюта: ", "💱 واحد پول: ");
        put("set_msgs_lbl", "💬 User messages: ", "💬 Сообщения: ", "💬 پیام به ادمین: ");
        put("set_mode_lbl", "🚚 Delivery mode: ", "🚚 Выдача: ", "🚚 حالت تحویل: ");
        put("set_loy_lbl", "🎁 Loyalty codes: ", "🎁 Лояльность: ", "🎁 کد وفاداری: ");
        put("btn_set_pay", "💳 Payment", "💳 Оплата", "💳 پرداخت");
        put("btn_set_holder", "👤 Holder", "👤 Получатель", "👤 صاحب حساب");
        put("btn_set_welcome", "👋 Welcome", "👋 Приветствие", "👋 خوش‌آمدگویی");
        put("btn_set_curr", "💱 Currency", "💱 Валюта", "💱 واحد پول");
        put("btn_set_msgs", "💬 Messages: %s", "💬 Сообщения: %s", "💬 پیام به ادمین: %s");
        put("btn_set_mode", "🚚 Mode: %s", "🚚 Режим: %s", "🚚 حالت: %s");
        put("btn_set_loy", "🎁 Loyalty: %s", "🎁 Лояльность: %s", "🎁 وفاداری: %s");
    }

    private static void put(String key, String en, String ru, String fa) {
        STRINGS.put(key, new String[]{en, ru, fa});
    }

    public static String normalize(String lang) {
        if (RU.equalsIgnoreCase(lang)) return RU;
        if (FA.equalsIgnoreCase(lang)) return FA;
        return EN;
    }

    public static boolean isRtl(String lang) {
        return FA.equalsIgnoreCase(lang);
    }

    public static String t(String lang, String key) {
        String[] vals = STRINGS.get(key);
        if (vals == null) return key;
        if (RU.equalsIgnoreCase(lang)) return vals[1];
        if (FA.equalsIgnoreCase(lang)) return vals[2];
        return vals[0];
    }

    public static String tf(String lang, String key, Object... args) {
        try {
            return String.format(t(lang, key), args);
        } catch (Exception e) {
            return t(lang, key);
        }
    }
}
