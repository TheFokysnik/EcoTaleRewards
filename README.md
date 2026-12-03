<div align="center">
  <h1 align="center">⚔️ EcoTaleRewards</h1>
  <p align="center">
    <strong>Daily Login Calendar · Streak System · Return Rewards</strong><br>
    MMORPG-style player retention mechanics for Hytale servers
  </p>

![Hytale Server Mod](https://img.shields.io/badge/Hytale-Server%20Mod-0ea5e9?style=for-the-badge)
![Version](https://img.shields.io/badge/version-1.2.13-10b981?style=for-the-badge)
![Java](https://img.shields.io/badge/Java-17+-f97316?style=for-the-badge&logo=openjdk&logoColor=white)
![License](https://img.shields.io/badge/license-MIT-a855f7?style=for-the-badge)
![Ecotale](https://img.shields.io/badge/Ecotale-1.0.7-6366f1?style=for-the-badge)

  <br>
  
  </div>

## Admin calendar editor — 1.2.13

Open `/rewards admin` → **Calendar**. Use the day dropdown or arrows to select a day. Edit coins, XP, description and semicolon-separated commands. On the right, enter an item name or ID and click **Search**; browse results with the picker arrows, choose an item, set its quantity and click **+ Add**. The preview shows its icon, display name and stored ID.

The left-hand list shows four rewards per page, with arrows to reach every additional item and **×** to remove any individual reward. Switching days/tabs and adding/removing items preserves independent per-day drafts without changing live rewards. Click **Save Day** for each edited day to apply it. Unsaved drafts are discarded when the page closes or configuration reloads. **Save Data** saves player progress, not calendar drafts.

Item selection no longer leaves the interface stuck on **Loading...**. Existing reward configurations, calendar reset behavior and player statistics remain compatible.

## Calendar improvements — 1.2.12

Reward items now use their in-game translated names, with English/readable-name fallbacks for missing translations. Select **Details** on any calendar day to see all its items in a scrollable list with icons and quantities. This is a preview, not a claim. The admin calendar editor also displays the complete item list; stored item IDs and existing reward configurations remain unchanged.

### Reset only a player's calendar

Open `/rewards admin` → **General → Actions**, enter an **online player name or an existing player's UUID**, click **Reset Calendar**, then confirm the displayed UUID. Alternatively:

```text
/rewards resetcalendar <UUID|online-name>
/rewards resetcalendar <UUID> confirm
```

Requires `ecotalerewards.admin`. This clears the calendar's claimed-day marks and returns it to Day 1. It preserves the current/longest streak, lifetime claim count, login and claim history, pending return rewards, and session/anti-abuse state. **Daily claim limits still apply**: resetting the calendar does not grant a second claim that day. An offline reset starts on Day 1 at the next login; normal absence-based streak/return rules still apply independently.

Existing data needs no manual migration. Back up data before updating. **Do not use the legacy `/rewards reset <UUID>` for this purpose: it deletes the player's entire Rewards record.** No additional mandatory plugins are required.
  
---

## Overview

EcoTaleRewards is a Hytale server plugin that drives player retention through a 30-day login calendar, streak-based multipliers, and return rewards for inactive players. Every aspect — from reward values to anti-abuse rules — is fully configurable via JSON or the in-game Admin GUI.

## Features

<table>
<tr>
<td width="50%">

### 📅 30-Day Login Calendar
- Color-coded GUI (claimed / available / locked / missed)
- Per-day rewards: coins, XP, items, commands
- Weekly milestone days with bonus loot
- Strict or soft mode with configurable grace period
- Auto-opens 3 seconds after first daily login (once per day)

</td>
<td width="50%">

### 🔥 Streak System
- Consecutive login tracking with rising multiplier
- Base 1.0 + 0.02/day (max 3.0×)
- Milestones at 7 / 14 / 30 / 60 / 90 days
- Partial reset (÷2) instead of full wipe on break
- Bonus coins, XP, and multipliers at each milestone

</td>
</tr>
<tr>
<td>

### 🎁 Return Rewards
- 4 tiers: 1 week, 2 weeks, 1 month, 3+ months
- Escalating coin and XP packages
- Custom items and commands per tier
- Special banner in calendar GUI

</td>
<td>

### 🛡️ Anti-Abuse & VIP
- Minimum online time, relog cooldown, daily claim limit
- Full reward audit logging
- Permission-based VIP multipliers (VIP / MVP / MVP+)
- Unlimited custom VIP tiers

</td>
</tr>
</table>

### Additional Features

- 🌐 **Multi-language** — English & Russian built-in, per-player switching
- ⚙️ **Admin GUI** — live config editing, calendar editor, slider controls
- 💾 **JSON storage** — per-player files, auto-save every 5 minutes
- 🔌 **Soft dependencies** — works with or without EcotaleAPI / RPG Leveling / LuckPerms

## Architecture

```
EcoTaleRewards/
├── src/main/java/com/crystalrealm/ecotalerewards/
│   ├── EcoTaleRewardsPlugin.java      # Plugin lifecycle & event registration
│   ├── calendar/
│   │   └── CalendarService.java       # 30-day calendar logic
│   ├── commands/
│   │   └── RewardsCommandCollection.java  # /rewards command tree
│   ├── config/
│   │   ├── ConfigManager.java         # JSON config loading/saving
│   │   └── RewardsConfig.java         # Configuration POJO
│   ├── gui/
│   │   ├── RewardsCalendarGui.java    # Player-facing calendar GUI
│   │   └── AdminGui.java             # Admin configuration GUI
│   ├── lang/
│   │   └── LangManager.java          # i18n with MiniMessage support
│   ├── model/                         # Data models (RewardDay, StreakMilestone, etc.)
│   ├── returns/
│   │   └── ReturnRewardService.java   # Absence-based return rewards
│   ├── rewards/
│   │   └── RewardService.java         # Central reward distribution
│   ├── storage/
│   │   └── JsonRewardStorage.java     # Per-player JSON persistence
│   ├── streaks/
│   │   └── StreakService.java         # Consecutive login tracking
│   └── util/
│       ├── AntiAbuseGuard.java        # Abuse prevention checks
│       ├── PermissionHelper.java      # LuckPerms permission resolution
│       └── PluginLogger.java          # Structured logging
├── src/main/resources/
│   ├── manifest.json                  # Hytale plugin manifest
│   └── lang/
│       ├── en.json                    # English messages
│       └── ru.json                    # Russian messages
└── src/stubs/java/                    # Hytale API compile-time stubs
```

## Commands

| Command | Permission | Description |
|:--------|:-----------|:------------|
| `/rewards` | `ecotalerewards.use` | Open the reward calendar GUI |
| `/rewards calendar` | `ecotalerewards.use` | Open the reward calendar GUI |
| `/rewards claim` | `ecotalerewards.use` | Claim today's reward (CLI) |
| `/rewards info` | `ecotalerewards.use` | View your progress & stats |
| `/rewards admin` | `ecotalerewards.admin` | Open the admin GUI |
| `/rewards reload` | `ecotalerewards.admin` | Reload configuration |
| `/rewards reset <uuid>` | `ecotalerewards.admin` | Reset a player's data |
| `/rewards langen` | `ecotalerewards.use` | Switch to English |
| `/rewards langru` | `ecotalerewards.use` | Switch to Russian |
| `/rewards help` | `ecotalerewards.use` | Command reference |

## Permissions

| Permission | Description | Default |
|:-----------|:------------|:--------|
| `ecotalerewards.use` | Calendar, claim, and info access | All players |
| `ecotalerewards.admin` | Admin GUI, reload, reset | OP |
| `ecotalerewards.vip.vip` | 1.25× reward multiplier | — |
| `ecotalerewards.vip.mvp` | 1.5× reward multiplier | — |
| `ecotalerewards.vip.mvp_plus` | 2.0× reward multiplier | — |

## Dependencies

| Plugin | Type | Purpose |
|:-------|:-----|:--------|
| [Ecotale](https://hytale-server.pro-gamedev.ru) ≥1.0.0 | **Required** | Core server plugin |
| EcotaleAPI | Optional | Economy integration (coin deposits) |
| RPG Leveling | Optional | XP system integration |
| LuckPerms | Optional | Group-based permission resolution |

All optional APIs are accessed via reflection — the plugin runs without them.

## Installation

```bash
# 1. Copy the JAR to your mods folder
cp EcoTaleRewards-1.1.3.jar <server>/Mods/

# 2. Start the server — default config auto-generates
# 3. Edit the generated EcoTaleRewards.json
# 4. /rewards reload — or use the Admin GUI
```

## Configuration

<details>
<summary><strong>📋 Calendar Day Example</strong></summary>

```json
{
  "1": {
    "Coins": 50.0,
    "XP": 25,
    "Items": [
      "Weapon_Sword_Bronze:1",
      "Tool_Pickaxe_Adamantite:1"
    ],
    "Commands": [],
    "Description": "Day 1 — Welcome!"
  }
}
```
</details>

<details>
<summary><strong>🔥 Streak Milestone Example</strong></summary>

```json
{
  "7": {
    "BonusCoins": 200.0,
    "BonusXP": 100,
    "RewardMultiplier": 1.25,
    "Commands": [],
    "Description": "7-day streak!"
  }
}
```
</details>

<details>
<summary><strong>🎁 Return Reward Tier Example</strong></summary>

```json
{
  "MinAbsenceDays": 30,
  "MaxAbsenceDays": 89,
  "Coins": 2000.0,
  "XP": 1000,
  "Items": [],
  "Commands": [],
  "Description": "Grand return! (1 month)"
}
```
</details>

<details>
<summary><strong>👑 VIP Tiers</strong></summary>

```json
[
  { "Permission": "ecotalerewards.vip.mvp_plus", "Multiplier": 2.0, "DisplayName": "MVP+" },
  { "Permission": "ecotalerewards.vip.mvp",      "Multiplier": 1.5, "DisplayName": "MVP" },
  { "Permission": "ecotalerewards.vip.vip",       "Multiplier": 1.25, "DisplayName": "VIP" }
]
```
</details>

### Item Format

Items use Hytale's internal PascalCase IDs:
```
Weapon_Sword_Bronze:1
Tool_Pickaxe_Adamantite:1
Plant_Crop_Wheat_Item:16
Ore_Cobalt:3
```

### Command Placeholders

| Placeholder | Replaced With |
|:------------|:--------------|
| `{player}` | Player's username |

## Building from Source

Use JDK 25 and a Hytale Server 0.7.2 JAR from your installation. Place it at `libs/HytaleServer.jar` in the checkout or supply its path as shown below. On Windows, use `gradlew.bat`.

```bash
./gradlew jar -PhytaleServerJar=/path/to/HytaleServer.jar
```

The build writes `build/libs/EcoTaleRewards-1.2.13.jar`.

Use `build` in place of `jar` to run the calendar checks as well.

## Changelog

### v1.1.3
- **Fix:** Server crash on startup — removed `GameMode` enum dependency (`NoClassDefFoundError`), switched to string-based `setPermissionGroups("Adventure")`
- **Improved:** Calendar GUI now auto-opens only once per day on first login (previously opened every time the player joined or switched instances)

### v1.1.2
- **Fix:** GUI not opening for users with LuckPerms — `openGuiForSender` now resolves Player via reflection fallback (`getPlayer()`, `getHandle()`) when direct `instanceof Player` cast fails due to permission plugin wrappers
- **Fix:** All silent GUI failure points now send error messages to the player instead of failing silently
- **Improved:** Detailed logging at every failure point (sender class name, ref validity, component type) for easier debugging

### v1.1.1
- **Fix:** `/rewards langen`, `/rewards langru`, `/rewards help` now require `ecotalerewards.use` permission (previously accessible without any permission)
- **Fix:** `/rewards reset` and `/rewards reload` now work from server console (previously blocked by `isPlayer()` check)
- **Improved:** VIP permission check in `RewardService` now uses direct `CommandSender` cast instead of reflection, with reflection fallback for non-standard callers
- **Improved:** VIP check failures now logged at WARN level instead of silently swallowed at DEBUG

### v1.1.0
- Initial public release

## Technical Details

- **Hytale ECS integration** — accesses Player entity via `Store.getComponent(Ref, ComponentType)` for direct inventory manipulation
- **Item delivery** — uses native `Inventory.getCombinedHotbarFirst().addItemStack()` (same pattern as BetterBattlePass)
- **Command execution** — runs commands via `CommandManager.handleCommand(ConsoleSender.INSTANCE, cmd)`
- **Thread-safe** — `ConcurrentHashMap` for player data, world-thread execution for ECS operations
- **Stub compilation** — compiles against API stubs, runtime uses real Hytale classes

---

<p align="center">
  <strong>Made by CrystalRealm</strong><br>
  <a href="https://hytale-server.pro-gamedev.ru">hytale-server.pro-gamedev.ru</a>
</p>
