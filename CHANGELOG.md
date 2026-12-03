# EcoTaleRewards — Changelog

## v1.2.13 — 2026-10-21

### Fixed
- Fixed the calendar editor getting stuck on **Loading...** after selecting an item. Item selection events no longer lock the client interface and now update the selected-item preview.
- Adding/removing rewards and switching days or tabs no longer overwrite unsaved coins, XP, descriptions or commands. Each edited day retains its own draft while the admin page remains open.
- Opening the editor and staging items no longer modify live rewards. **Save Day** validates and applies the selected day's entire draft. Failed saves retain the draft and restore the previous live entry.
- Kept fractional coin values intact. Invalid amounts and non-positive item quantities now produce clear validation messages rather than silent substitutions.
- Configuration saves use a temporary file and atomic replacement where supported; failed writes no longer report a successful save or truncate the existing configuration.

### Improved admin editor
- Compact two-column layout with reward items on the left and a searchable item picker on the right, without scrolling the entire calendar editor.
- Search by localized item name or item ID, with up to **32 results per picker page**, plus an icon/name/ID preview and quantity field.
- Remove a specific reward using its own **×** button. Four rewards are shown per page; additional pages keep every configured item accessible, without imposing a four-item reward limit.
- Jump directly to any of the 30 days using the day selector, or use the previous/next arrows. Added an empty-state hint and draft status.
- Updated editor messages in all six bundled languages. Save each edited day before closing the page or reloading the configuration; unsaved drafts are session-local.

Existing reward configs and player data remain compatible. Calendar-only resets still preserve streaks and statistics. Hytale **0.7.2** remains the build target; no new dependencies were added.

---

## v1.2.12 — 2026-10-21

### Added
- **Localized item names:** reward items use the game's item-name translations and the player's client language, with English and readable-name fallbacks when a translation is unavailable. Stored item IDs and existing reward configuration formats are unchanged.
- **Full day details:** every calendar day has a Details button opening a scrollable list of all configured items, with names, icons and quantities. Viewing details does not claim a reward and is available for future, missed and claimed days.
- **Improved calendar editor:** the admin panel now displays the complete item list instead of a four-icon preview, and the item picker uses readable localized names while preserving the underlying asset IDs.
- **Calendar-only reset:** `/rewards resetcalendar <UUID|online-name> [confirm]` restarts one player's calendar at Day 1 without deleting their Rewards record. The existing `ecotalerewards.admin` permission is required.
- **Confirmed admin reset:** General → Actions → Reset Calendar accepts an online player name or an existing player's UUID, then requires a separate confirmation for the selected player.

### Preservation & safety
- Calendar-only resets preserve the current streak, longest streak, lifetime claim count, login/claim history, pending return rewards and session/anti-abuse state. Daily claim restrictions remain enforced; a reset does not grant an extra claim on the same day.
- Offline resets remain at Day 1 on the first subsequent login. Normal absence-based streak/return rules still apply independently. Existing JSON records load without manual migration.
- Calendar claims, login progression and resets use the same per-player synchronization. Concurrent loads retain one cached record per player.
- Player records are saved through temporary files and atomic replacement where supported. Failed reset saves restore the previous calendar state, and unreadable records are not overwritten with empty statistics.

### Changed
- Removed the artificial 14-character item-name shortening and moved quantities into separate columns in calendar cards. Cards remain compact; Details shows the full list rather than hiding additional items behind `+N`.
- Replaced the non-functional Reset All admin action with the targeted, confirmed calendar-only reset. The legacy `/rewards reset <UUID>` remains a separate **full-data deletion** command; do not use it for a calendar-only restart.
- Updated the plugin version to **1.2.12**. Hytale **0.7.2** remains the build target; no additional mandatory plugins were introduced.

---

## v1.2.11 — 2026-10-20

### Changed
- Updated the build target and minimum supported Hytale server version to **0.7.2**.
- Fixed hidden command permission gates by disabling them in constructors, before subcommands are attached.
- Unified LuckPerms, HyperPerms and native permission checks. Explicit denials remain authoritative; provider wildcards and contexts are resolved by the permission provider.
- Corrected optional dependency identifiers and allowed Ecotale or EconomyAPI as alternative economy backends.
- Updated the EndlessLeveling dependency identifier and respected RPGLeveling XP reward results.
- Reward multiplier permissions now respect explicit denials.
- Fixed EconomyAPI void deposits and provider readiness detection.

---


## v1.2.10 — 2026-09-06

### Changed
- **Updated for Hytale server 0.6.2.** Now compiles against the real 0.6.2 server jar.
- Command permission handling migrated to the new 0.6.2 API: the plugin now calls `requireNoPermission()` **before** registration (0.6.2 forbids permission changes after a command is registered, and `requirePermission(null)` became ambiguous with the new `PermissionQuery` overload). Behaviour is unchanged — the documented plugin permission nodes remain authoritative for non-OP players.

---

## v1.2.9 — 2026-07-24

### Fixed
- **Permissions work again for non-OP players.** Server 0.5.7 auto-generates a hidden permission node for every command and sub-command and denies execution outright when the sender lacks it — so players who were granted the documented plugin nodes (via **LuckPerms**, **HyperPerms** or `permissions.json`) were rejected before this plugin's own permission checks ever ran. Only OP (`*`) worked. Those generated nodes are now cleared, so the documented permissions are authoritative again.
- **Permission lookups now consult the server's native `PermissionsModule` first**, so grants from LuckPerms, HyperPerms and any other registered permission provider resolve consistently everywhere — commands, GUIs, station interactions and VIP multipliers.

---

## v1.2.8 — 2026-07-24

### Fixed
- **GUI commands now open** — `/rewards gui`, `/rewards admin` and `/calendar admin` resolve the player from the 0.5.7 `PlayerRef` sender and open on the world thread.
- **Full compatibility with Hytale server 0.5.7.** Daily-reward commands, the calendar GUI, and player-ready event registration were updated to the new server API.
- Migrated to `getUsername()` (from the removed `getDisplayName()`) and `registerGlobal(PlayerReadyEvent…)` for the login handler.

### Changed
- The build now compiles against the real 0.5.7 server jar instead of outdated API stubs.

---

## v1.2.2 — 2026-02-26

### Новое
- **Админ-панель с вкладками** — панель администратора переработана, разбита на 3 вкладки:
  - **General** — основные настройки (Debug, Language, Streak Reset, VIP множители) + кнопки действий (Reload, Save, Reset All).
  - **Calendar** — редактор наград по дням (Day 1–30), milestone-настройки.
  - **Stats** — статистика плагина (версия, активные игроки, средний streak).
- Переключение вкладок с индикаторами.

### Изменения
- Все тексты вкладок берутся из lang-файлов — корректно локализуются при смене языка.
- Полный аудит переводов: все 38 lang-ключей присутствуют во всех 6 языках.

---

## v1.2.1 — 2026-02-24

### Исправления
- Исправлены ошибки парсинга `.ui`: запрет inline-спредов и 3-символьных hex-цветов.

---

## v1.2.0 — 2026-02-21

### Новое
- **Редизайн отображения предметов в календаре** — вместо одной тесной строки с 2 иконками и обрезанным текстом теперь каждый предмет показывается в отдельном ряду (Item1 / Item2) с иконкой 20×20 и названием.
- **Команда `/calendar`** — открывает календарь наград напрямую из чата.
- **Команда `/calendar admin`** — открывает админ-панель наград.
- **Динамические фоны ячеек** — цвет фона каждого дня меняется в зависимости от статуса (получено / доступно / пропущено / заблокировано). Milestone-дни (7, 14, 21, 28, 30) получают усиленный акцент.

### Изменения
- Иконки предметов уменьшены с 24×24 до 20×20 для лучшей компоновки.
- `formatSingleItem()` — новый метод для форматирования одного предмета.
- `formatItemsShort()` переписан поверх `formatSingleItem()`.
- При 3+ предметах во второй строке показывается `+N`.

### Исправления
- **Исправлен UUID→имя** — теперь используется `PlayerRef.getUsername()` с fallback на `Player.getDisplayName()`.
- Исправлен краш «Failed to load CustomUI documents» из-за неподдерживаемого свойства `Margin`.

---

## v1.1.5 — 2026-02-17

### Новое
- **Абстракция провайдера экономики** — интерфейс `EconomyProvider` + `EconomyBridge` с автодетектом.
- Поддержка `ecotale` и `economyapi` провайдеров.
- **Admin-панель** — полный редактор настроек наград, дней, множителей.
- VIP-множители (streak × VIP).
- Milestone-бонусы (день 7, 14, 21, 28, 30).

### Изменения
- LuckPerms — опциональная зависимость для проверки прав.
