# PocketBot Server (Android)

[![Build Android APK](https://github.com/RMNO21/pocketbot-server-android/actions/workflows/build-apk.yml/badge.svg)](https://github.com/RMNO21/pocketbot-server-android/actions/workflows/build-apk.yml)

**English** | [Русский](#русский) | [فارسی](#فارسی)

A clean, open-source, self-hosted **Telegram Store & Delivery Bot server** that runs directly on any Android device. No VPS required, no hardcoded secrets, and no external backend.

## Features

- **Zero hardcoded credentials** — enter your BotFather token, Owner numeric ID, and currency directly inside the app.
- **3 Built-in languages** — switch live between **English (`en`)**, **Russian (`ru`)**, and **Persian (`fa`)** with automatic RTL/LTR layout support for both the app UI and all bot messages.
- **Flexible order delivery modes**:
  - **In-bot delivery**: send text or photos directly to the buyer inside the bot upon approval, or attach optional **auto-delivery text** per product.
  - **Manual DM**: notify the buyer that the admin will message them directly after approval.
- **Configurable direct messaging** — toggle whether users can message the admin inside the bot. When enabled, users only send a message after tapping *Message Admin*.
- **In-bot admin panel (`/admin`)** — manage products, auto-delivery content, discount codes, loyalty rewards, broadcast messages, forced-membership channels, payment info, and extra admins.
- **Smart channel verification** — normalizes `@username` / `t.me/...` links, rejects raw invite links as `chat_id`, and checks bot access via `getChat` immediately when adding a channel.
- **Auto command registration** — registers `/start` and `/admin` in Telegram's menu automatically on server start.
- **Android reliability** — Foreground Service, partial WakeLock, optional auto-start on boot, battery optimization shortcut, and 1-hour error log export.

## Quick Start

1. Download the APK from **GitHub Actions → Artifacts** (or build locally with Gradle 8.7 / JDK 17).
2. Create a bot with [@BotFather](https://t.me/BotFather) and copy its token.
3. Get your numeric Telegram ID from [@userinfobot](https://t.me/userinfobot).
4. Open **PocketBot Server**, select your language, enter your token, Owner ID, and currency label, then tap **Verify & Save Credentials**.
5. Tap **Start Bot Server**, then open your bot in Telegram and send `/admin`.

---

## Русский

**PocketBot Server** — это бесплатный self-hosted сервер Telegram-бота для продаж и выдачи товаров прямо на Android-смартфоне. Никаких зашитых токенов и сторонних серверов.

### Возможности
- Полная настройка в приложении: токен от `@BotFather`, числовой ID владельца и валюта.
- **3 языка** (`English`, `Русский`, `فارسی`) с переключением в реальном времени.
- Два режима выдачи заказов: **внутри бота** (автовыдача или отправка текста/фото админом) и **вручную в ЛС**.
- Включение/выключение кнопки **«Написать админу»** (случайные сообщения не пересылаются).
- Полноценная админ-панель `/admin`: товары, промокоды, программа лояльности, рассылки, обязательная подписка (с проверкой доступа), доп. админы.
- Автоматическая регистрация команд `/start` и `/admin`.

---

## فارسی

**پاکت‌بات سرور (PocketBot Server)** یک سرور متن‌باز و مستقل برای اجرای ربات فروشگاه و تحویل سفارش تلگرام مستقیم روی گوشی اندروید است. هیچ توکن یا آیدی ادمینی در کد هاردکد نشده است.

### امکانات
- **تنظیم کامل از داخل اپلیکیشن**: توکن `@BotFather`، آیدی عددی مالک و واحد پول.
- **پشتیبانی از ۳ زبان** (**فارسی**، **English**، **Русский**) با تغییر زنده زبان و جهت راست‌به‌چپ/چپ‌به‌راست (RTL/LTR) هم در اپلیکیشن و هم در ربات.
- **دو حالت تحویل سفارش**:
  - **تحویل داخل ربات**: ارسال خودکار متن محصول پس از تایید، یا ارسال دستی متن/عکس برای خریدار داخل همان ربات.
  - **پی‌وی دستی**: اعلام به خریدار که ادمین پس از تایید به پی‌وی مراجعه می‌کند.
- **کنترل ارسال پیام به ادمین**: امکان روشن/خاموش کردن دکمه «ارسال پیام به ادمین» (پیام‌های تصادفی کاربران فوروارد نمی‌شود).
- **بررسی هوشمند کانال اجباری**: تبدیل خودکار لینک `t.me/username` به `@username`، هشدار برای لینک‌های دعوت خصوصی (`t.me/+...`) و بررسی آنی دسترسی ربات با `getChat`.
- **مدیریت کامل در `/admin`**: محصولات، کد تخفیف، کد وفاداری، پیام همگانی، تنظیمات و افزودن/حذف ادمین‌های کمکی.
- **ثبت خودکار دستور `/start` و `/admin`** در منوی دستورات تلگرام.
