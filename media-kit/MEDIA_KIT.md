# OlDelivery Media Kit

## Brand summary

**Product:** OlDelivery  
**Author:** OlPlugins  
**Category:** Minecraft Paper delivery and quest plugin  
**Compatibility:** Paper 1.21, Java 21  
**Languages:** Turkish and English, selected automatically from the player's client language

### Turkish tagline

Gerçek zamanlı teslimatlar, ortak hedefler ve Town sözleşmeleri tek eklentide.

### English tagline

Real-time deliveries, shared goals, and Town contracts in one plugin.

## Short store description

### Türkçe

OlDelivery; gerçek saate göre başlayan kişisel, ortak ve Town teslimat görevleri sunan, tamamen oyun içi GUI ile yönetilebilen Paper 1.21 eklentisidir. Oyuncunun dilini otomatik algılar, ödülleri güvenli şekilde dağıtır ve Towny, Vault ile PlaceholderAPI desteği sunar.

### English

OlDelivery is a Paper 1.21 plugin for real-time personal, shared, and Town delivery quests, managed through an in-game GUI. It detects each player's language automatically, distributes rewards safely, and supports Towny, Vault, and PlaceholderAPI.

## Full store description

### Türkçe

Sunucunuza belirli saatlerde başlayan canlı teslimat etkinlikleri ekleyin. Oyuncular tek başına çalışabilir, bütün sunucuyla ortak hedefleri tamamlayabilir veya belediye başkanının kabul ettiği Town sözleşmelerine katkı sağlayabilir.

Yöneticiler görev türünü, istenen eşyaları, gerçek başlangıç saatlerini, süreyi, günleri, ikonları, Türkçe ve İngilizce açıklamaları ve bütün ödülleri oyun içindeki düzenli menülerden ayarlayabilir. Vault para ödülleri, eşya ve komut ödülleri, katkıya göre bonus XP, haftalık seriler, acil teslimatlar, sıralamalar ve görev geçmişi ayrı ayrı açılıp kapatılabilir.

OlDelivery oyuncunun Minecraft dilini otomatik algılar. Türk oyuncular yalnızca Türkçe komutları ve metinleri, İngilizce oyuncular ise İngilizce karşılıklarını görür. Aktif görevler giriş sırasında bildirilir; bir belediye başkanı Town sözleşmesini kabul ettiğinde bildirim yalnızca kendi kasabasının çevrimiçi üyelerine gönderilir.

SQLite veri saklama, otomatik yedekleme, eski veri taşıma ve tek kullanımlık ödül kimlikleri sayesinde ilerleme ve ödüller güvenli biçimde korunur.

### English

Bring your server to life with delivery events that start at real-world times. Players can complete personal quests, work together toward server-wide goals, or contribute to Town contracts accepted by their mayor.

Administrators can configure the task type, requested items, real start times, duration, weekdays, icons, localized names and descriptions, and every reward from organized in-game menus. Vault money, item and command rewards, contribution-based bonus XP, weekly streaks, emergency deliveries, leaderboards, and history can all be enabled or disabled separately.

OlDelivery automatically detects the player's Minecraft language. Turkish players see Turkish commands and text, while English players see the English equivalents. Active quests are announced on login, and when a mayor accepts a Town contract, only online members of that Town are notified.

SQLite storage, automatic backups, legacy-data migration, and persistent one-time reward identifiers keep progress and rewards protected.

## Feature highlights

- Personal, shared, and Town delivery types
- Real-world clock scheduling with configurable timezone and weekdays
- Fully in-game administration and task-creation GUI
- Automatic Turkish/English language detection
- Localized commands and TAB completion
- Mayor-approved Town contracts with per-Town progress
- Join and Town-member notifications
- Item, XP, command, random-item, and optional Vault money rewards
- Contribution rewards, weekly streaks, emergency deliveries, and leaderboards
- Optional Towny, Vault, and PlaceholderAPI integrations
- SQLite storage, automatic backups, legacy migration, and reward protection
- Configurable sounds, particles, ActionBar, and BossBar feedback

## Requirements and integrations

- Required: Paper 1.21 and Java 21
- Optional: Towny, Vault with an economy provider, PlaceholderAPI
- Main commands: `/teslimat` for Turkish clients and `/delivery` for English clients
- Administration: `/teslimat yonetim` or `/delivery admin`

## Installation copy

1. Put `OlDelivery-1.1.6.jar` into the server's `plugins` folder.
2. Start or restart the Paper 1.21 server using Java 21.
3. Open the administration menu and configure deliveries in-game.
4. Install Towny, Vault, or PlaceholderAPI only for the integrations you want to use.

## Brand guidelines

- Primary navy: `#07122E`
- Emerald accent: `#10B981`
- Delivery gold: `#F5B942`
- Parchment: `#F2E2B8`
- Wood brown: `#6B3E22`
- Prefer the square icon on dark navy or neutral backgrounds.
- Keep clear space around the emblem equal to at least 10% of its width.
- Do not recolor, stretch, rotate, crop through, or place extra text over the emblem.
- The hero art may be cropped responsively, but keep the OlDelivery title and central crate visible.

## Ready-to-post social copy

### Türkçe

OlDelivery ile sunucuna gerçek saatli teslimat etkinlikleri getir! Kişisel ve ortak görevler, belediye başkanlarının kabul ettiği Town sözleşmeleri, tamamen oyun içi yönetim, otomatik Türkçe/İngilizce dil desteği ve güvenli ödül sistemi tek eklentide. Paper 1.21 ve Java 21 için hazır.

### English

Bring real-time delivery events to your server with OlDelivery! Personal and shared quests, mayor-approved Town contracts, full in-game administration, automatic Turkish/English localization, and secure rewards—all in one plugin for Paper 1.21 and Java 21.

## Asset inventory

- `oldelivery-hero.png`: main marketplace hero artwork
- `oldelivery-icon-master.png`: full-resolution square icon
- `oldelivery-icon-512.png`: standard marketplace icon
- `oldelivery-icon-128.png`: compact listing and avatar icon
- `oldelivery-feature-background.png`: text-free promotional background

The raster artwork was generated with the built-in image generation workflow. Final prompts are recorded in `PROMPTS.md`.
