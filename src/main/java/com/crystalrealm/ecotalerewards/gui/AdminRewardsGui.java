package com.crystalrealm.ecotalerewards.gui;

import com.crystalrealm.ecotalerewards.config.ConfigManager;
import com.crystalrealm.ecotalerewards.calendar.CalendarResetService;
import com.crystalrealm.ecotalerewards.util.PermissionHelper;
import java.time.LocalDate;
import com.crystalrealm.ecotalerewards.config.RewardsConfig;
import com.crystalrealm.ecotalerewards.lang.LangManager;
import com.crystalrealm.ecotalerewards.storage.RewardStorage;
import com.crystalrealm.ecotalerewards.util.PluginLogger;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.DropdownEntryInfo;
import com.hypixel.hytale.server.core.ui.LocalizableString;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Admin settings GUI for EcoTaleRewards.
 *
 * <p>Settings (S1–S8), Actions (AB1–AB3), Stats, and Calendar Editor.</p>
 *
 * <p>Calendar Editor allows navigating through days 1-30 and adjusting
 * Coins, XP, commands and searchable item rewards in per-day drafts.</p>
 *
 * @version 1.1.2
 */
public final class AdminRewardsGui extends InteractiveCustomUIPage<AdminRewardsGui.AdminEventData> {

    private static final PluginLogger LOGGER = PluginLogger.forEnclosingClass();

    private static final String PAGE_PATH = "Pages/CrystalRealm_EcoTaleRewards_AdminPanel.ui";
    private static final int MAX_DAYS = 30;

    private static final int REWARD_PAGE_SIZE = 4;

    // ── Event data keys ─────────────────────────────────────
    private static final String KEY_ACTION      = "Action";
    private static final String KEY_SLOT        = "Slot";
    private static final String KEY_ED_COINS    = "@EdCoins";
    private static final String KEY_ED_XP       = "@EdXP";
    private static final String KEY_ED_DESC     = "@EdDesc";
    private static final String KEY_ED_COMMANDS = "@EdCommands";
    private static final String KEY_ITEM_DD     = "@ItemDD";
    private static final String KEY_ITEM_QTY    = "@ItemQty";
    private static final String KEY_RESET_TARGET = "@ResetTarget";
    private static final String KEY_SEARCH = "@ItemSearch";
    private static final String KEY_DAY = "@Day";

    static final BuilderCodec<AdminEventData> CODEC = ReflectiveCodecBuilder
            .<AdminEventData>create(AdminEventData.class, AdminEventData::new)
            .addStringField(KEY_ACTION,      (d, v) -> d.action = v,      d -> d.action)
            .addStringField(KEY_SLOT,        (d, v) -> d.slot = v,        d -> d.slot)
            .addStringField(KEY_ED_COINS,    (d, v) -> d.edCoins = v,     d -> d.edCoins)
            .addStringField(KEY_ED_XP,       (d, v) -> d.edXp = v,        d -> d.edXp)
            .addStringField(KEY_ED_DESC,     (d, v) -> d.edDesc = v,      d -> d.edDesc)
            .addStringField(KEY_ED_COMMANDS, (d, v) -> d.edCommands = v,  d -> d.edCommands)
            .addStringField(KEY_ITEM_DD,     (d, v) -> d.itemDd = v,      d -> d.itemDd)
            .addStringField(KEY_ITEM_QTY,    (d, v) -> d.itemQty = v,     d -> d.itemQty)
            .addStringField(KEY_RESET_TARGET, (d, v) -> d.resetTarget = v, d -> d.resetTarget)
            .addStringField(KEY_SEARCH, (d, v) -> d.search = v, d -> d.search)
            .addStringField(KEY_DAY, (d, v) -> d.day = v, d -> d.day)
            .build();

    // ── Dependencies ────────────────────────────────────────
    private final ConfigManager  configManager;
    private final LangManager    langManager;
    private final RewardStorage  storage;
    private final UUID           playerUuid;
    private final String         pluginVersion;

    @Nullable private final String errorMessage;
    @Nullable private final String successMessage;

    private Ref<EntityStore>   savedRef;
    private Store<EntityStore> savedStore;

    // ── Calendar editor state ───────────────────────────────
    private int editingDay = 1;
    private UUID pendingReset;
    private String pendingResetInput = "";
    private String selectedItemDd = "";
    private String activeTab = "general";
    private final Map<Integer, CalendarEditorDraft> drafts = new HashMap<>();
    private List<RewardItemSearch.Item> catalog;
    private int rewardPage, itemPage;
    private String itemSearch = "", itemQuantity = "1";
    private boolean pickerDirty = true;

    // ════════════════════════════════════════════════════════
    //  CONSTRUCTORS
    // ════════════════════════════════════════════════════════

    public AdminRewardsGui(@Nonnull ConfigManager configManager,
                           @Nonnull LangManager langManager,
                           @Nonnull RewardStorage storage,
                           @Nonnull PlayerRef playerRef,
                           @Nonnull UUID playerUuid,
                           @Nonnull String pluginVersion) {
        this(configManager, langManager, storage, playerRef, playerUuid, pluginVersion, null, null);
    }

    public AdminRewardsGui(@Nonnull ConfigManager configManager,
                           @Nonnull LangManager langManager,
                           @Nonnull RewardStorage storage,
                           @Nonnull PlayerRef playerRef,
                           @Nonnull UUID playerUuid,
                           @Nonnull String pluginVersion,
                           @Nullable String errorMessage,
                           @Nullable String successMessage) {
        super(playerRef, CustomPageLifetime.CanDismiss, CODEC);
        this.configManager  = configManager;
        this.langManager    = langManager;
        this.storage        = storage;
        this.playerUuid     = playerUuid;
        this.pluginVersion  = pluginVersion;
        this.errorMessage   = errorMessage;
        this.successMessage = successMessage;
    }

    // ════════════════════════════════════════════════════════
    //  BUILD
    // ════════════════════════════════════════════════════════

    @Override
    public void build(@Nonnull Ref<EntityStore> ref,
                      @Nonnull UICommandBuilder cmd,
                      @Nonnull UIEventBuilder events,
                      @Nonnull Store<EntityStore> store) {
        this.savedRef   = ref;
        this.savedStore = store;

        cmd.append(PAGE_PATH);

        // Title
        cmd.set("#TitleLabel.Text", L("gui.admin.title"));

        // Section labels
        cmd.set("#SecGeneral.Text", L("gui.admin.sec_general"));
        cmd.set("#SecAntiAbuse.Text", L("gui.admin.sec_antiabuse"));
        cmd.set("#SecStreak.Text", L("gui.admin.sec_streak"));
        cmd.set("#SecActions.Text", L("gui.admin.sec_actions"));
        cmd.set("#SecStats.Text", L("gui.admin.sec_stats"));
        cmd.set("#SecCalEditor.Text", L("gui.admin.sec_calendar_editor"));

        // ── Bind events ─────────────────────────────────────

        // Toggle buttons (S1, S2, S3, S9)
        for (int s : new int[]{1, 2, 3, 9}) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#S" + s + "Toggle",
                    new EventData().append(KEY_ACTION, "toggle").append(KEY_SLOT, String.valueOf(s)));
        }

        // Increment buttons (S4–S8)
        for (int s = 4; s <= 8; s++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#S" + s + "Down",
                    new EventData().append(KEY_ACTION, "dec").append(KEY_SLOT, String.valueOf(s)));
            events.addEventBinding(CustomUIEventBindingType.Activating, "#S" + s + "Up",
                    new EventData().append(KEY_ACTION, "inc").append(KEY_SLOT, String.valueOf(s)));
        }

        // Action buttons
        events.addEventBinding(CustomUIEventBindingType.Activating, "#AB1",
                new EventData().append(KEY_ACTION, "reload"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#AB2",
                new EventData().append(KEY_ACTION, "save"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#AB3",
                new EventData().append(KEY_ACTION, "reset_calendar").append(KEY_RESET_TARGET, "#ResetTargetInput.Value"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#ResetConfirm",
                new EventData().append(KEY_ACTION, "confirm_reset_calendar").append(KEY_RESET_TARGET, "#ResetTargetInput.Value"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#ResetCancel",
                new EventData().append(KEY_ACTION, "cancel_reset_calendar"));

        // ── Tab buttons ─────────────────────────────────────
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabGeneral",
                editorEvent("tab_general"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabCalendar",
                editorEvent("tab_calendar"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabStats",
                editorEvent("tab_stats"));

        // ── Calendar editor event bindings ───────────────────
        bindCalendarEditorEvents(events);
        List<DropdownEntryInfo> dayEntries = new ArrayList<>();
        for (int day = 1; day <= MAX_DAYS; day++)
            dayEntries.add(new DropdownEntryInfo(LocalizableString.fromString(
                    L("gui.admin.day_num", "day", Integer.toString(day))), Integer.toString(day)));
        cmd.set("#DayDD.Entries", dayEntries);

        // ── Banners ─────────────────────────────────────────
        if (errorMessage != null && !errorMessage.isEmpty()) {
            cmd.set("#ErrorBanner.Visible", true);
            cmd.set("#ErrorText.Text", stripForUI(errorMessage));
        }
        if (successMessage != null && !successMessage.isEmpty()) {
            cmd.set("#SuccessBanner.Visible", true);
            cmd.set("#SuccessText.Text", stripForUI(successMessage));
        }

        // ── Fill settings data ──────────────────────────────
        updateSettingsData(cmd);
        updateCalendarEditor(cmd);
        updateTabVisibility(cmd);

        LOGGER.info("Admin rewards GUI built for {}", playerUuid);
    }

    private static EventData editorEvent(String action) {
        return new EventData().append(KEY_ACTION, action)
                .append(KEY_ED_COINS, "#EdCoinsInput.Value").append(KEY_ED_XP, "#EdXPInput.Value")
                .append(KEY_ED_DESC, "#EdDescInput.Value").append(KEY_ED_COMMANDS, "#EdCommandsInput.Value")
                .append(KEY_ITEM_QTY, "#ItemQtyInput.Value").append(KEY_SEARCH, "#ItemSearchInput.Value");
    }

    /** Selection notifications must never lock the interface waiting for an acknowledgement. */
    public static void bindCalendarEditorEvents(UIEventBuilder events) {
        events.addEventBinding(CustomUIEventBindingType.ValueChanged, "#ItemDD",
                EventData.of(KEY_ITEM_DD, "#ItemDD.Value").append(KEY_ACTION, "item_dd_changed"), false);
        events.addEventBinding(CustomUIEventBindingType.ValueChanged, "#DayDD",
                editorEvent("day_select").append(KEY_DAY, "#DayDD.Value"), false);
        String[][] bindings = {{"DayPrev", "day_prev"}, {"DayNext", "day_next"},
                {"ItemSearchBtn", "item_search"}, {"ItemPagePrev", "item_page_prev"},
                {"ItemPageNext", "item_page_next"}, {"RewardPagePrev", "reward_page_prev"},
                {"RewardPageNext", "reward_page_next"}, {"SaveDay", "save_day"}};
        for (String[] binding : bindings)
            events.addEventBinding(CustomUIEventBindingType.Activating, "#" + binding[0], editorEvent(binding[1]));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#ItemAddBtn",
                editorEvent("item_add").append(KEY_ITEM_DD, "#ItemDD.Value"));
        for (int row = 1; row <= REWARD_PAGE_SIZE; row++)
            events.addEventBinding(CustomUIEventBindingType.Activating, "#EdItem" + row + "Remove",
                    editorEvent("item_remove").append(KEY_SLOT, Integer.toString(row - 1)));
    }

    // ════════════════════════════════════════════════════════
    //  HANDLE EVENTS
    // ════════════════════════════════════════════════════════

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref,
                                @Nonnull Store<EntityStore> store,
                                @Nonnull AdminEventData data) {
        RewardsConfig config = configManager.getConfig();
        draft().capture(data.edCoins, data.edXp, data.edDesc, data.edCommands);
        if (data.itemQty != null) itemQuantity = data.itemQty;

        if ("reset_calendar".equals(data.action) || "confirm_reset_calendar".equals(data.action)
                || "cancel_reset_calendar".equals(data.action)) {
            if (!PermissionHelper.getInstance().hasPermission(playerUuid, "ecotalerewards.admin")) {
                pendingReset = null;
                refreshPage(L("cmd.no_permission"), null);
                return;
            }
            if ("cancel_reset_calendar".equals(data.action)) {
                pendingReset = null;
                refreshPage(null, null);
                return;
            }
            String input = data.resetTarget == null ? "" : data.resetTarget.trim();
            if ("reset_calendar".equals(data.action)) {
                UUID target = CalendarResetService.resolveTarget(input);
                if (target == null || !storage.hasPlayer(target)) {
                    pendingReset = null;
                    refreshPage(L("cmd.reset_calendar.not_found"), null);
                    return;
                }
                pendingReset = target;
                pendingResetInput = input;
                refreshPage(null, null);
                return;
            }
            if (pendingReset == null || !pendingResetInput.equalsIgnoreCase(input)) {
                pendingReset = null;
                refreshPage(L("cmd.reset_calendar.confirm_again"), null);
                return;
            }
            UUID target = pendingReset;
            pendingReset = null;
            boolean ok = CalendarResetService.reset(storage, target, LocalDate.now());
            LOGGER.info("Calendar-only reset by {} for {}: {}", playerUuid, target, ok);
            refreshPage(ok ? null : L("cmd.reset_calendar.failed"),
                    ok ? L("cmd.reset_calendar.success", "uuid", target.toString()) : null);
            return;
        }

        switch (data.action) {
            case "toggle" -> {
                int slot = parseSlot(data.slot);
                handleToggle(slot, config);
                saveConfig();
                refreshPage(null, null);
            }

            case "inc" -> {
                int slot = parseSlot(data.slot);
                handleIncrement(slot, config, 1);
                saveConfig();
                refreshPage(null, null);
            }

            case "dec" -> {
                int slot = parseSlot(data.slot);
                handleIncrement(slot, config, -1);
                saveConfig();
                refreshPage(null, null);
            }

            case "reload" -> {
                boolean success = configManager.reload();
                if (success) {
                    drafts.clear();
                    catalog = null;
                    pickerDirty = true;
                    String newLang = configManager.getConfig().getGeneral().getLanguage();
                    langManager.reload(newLang);
                    refreshPage(null, L("cmd.reload.success"));
                } else {
                    refreshPage(L("cmd.reload.fail"), null);
                }
            }

            case "save" -> {
                try {
                    storage.saveAll();
                    refreshPage(null, L("gui.admin.data_saved"));
                } catch (Exception e) {
                    refreshPage(L("gui.admin.data_save_fail"), null);
                }
            }

            // ── Tab switching ───────────────────────────────
            case "tab_general" -> { activeTab = "general"; refreshPage(null, null); }
            case "tab_calendar" -> { activeTab = "calendar"; refreshPage(null, null); }
            case "tab_stats" -> { activeTab = "stats"; refreshPage(null, null); }

            // ── Calendar editor actions ─────────────────────
            case "day_prev" -> {
                editingDay = Math.max(1, editingDay - 1);
                rewardPage = 0;
                refreshPage(null, null);
            }

            case "day_next" -> {
                editingDay = Math.min(MAX_DAYS, editingDay + 1);
                rewardPage = 0;
                refreshPage(null, null);
            }

            case "day_select" -> {
                int day = parseSlot(data.day);
                if (day >= 1 && day <= MAX_DAYS && day != editingDay) {
                    editingDay = day;
                    rewardPage = 0;
                    refreshPage(null, null);
                } else sendUpdate(new UICommandBuilder());
            }

            case "coins_adj", "xp_adj" -> {
                // Legacy: these were handled by +/- buttons, now using TextFields.
                // Keep as no-op for backward compat.
                refreshPage(null, null);
            }

            case "item_dd_changed" -> {
                // Track the selected item from dropdown
                if (data.itemDd != null && !data.itemDd.isEmpty()) {
                    selectedItemDd = data.itemDd;
                }
                UICommandBuilder update = new UICommandBuilder();
                updateSelectedItem(update);
                sendUpdate(update);
            }

            case "item_search", "item_page_prev", "item_page_next" -> {
                if ("item_search".equals(data.action)) {
                    itemSearch = data.search == null ? "" : data.search;
                    itemPage = 0;
                } else itemPage += "item_page_next".equals(data.action) ? 1 : -1;
                pickerDirty = true;
                refreshPage(null, null);
            }

            case "reward_page_prev", "reward_page_next" -> {
                rewardPage += "reward_page_next".equals(data.action) ? 1 : -1;
                refreshPage(null, null);
            }

            case "item_add" -> {
                String itemName = data.itemDd;
                if (itemName == null || itemName.isEmpty()) {
                    itemName = selectedItemDd;
                }
                if (RewardItems.iconId(itemName) == null) {
                    refreshPage(L("gui.admin.choose_item"), null);
                    return;
                }
                try {
                    int qty = Integer.parseInt(itemQuantity.trim());
                    draft().add(itemName, qty);
                    rewardPage = (draft().items().size() - 1) / REWARD_PAGE_SIZE;
                } catch (IllegalArgumentException invalid) {
                    refreshPage(L("gui.admin.invalid_quantity"), null);
                    return;
                }
                refreshPage(null, null);
            }

            case "item_remove" -> {
                if (data.slot != null && !data.slot.isEmpty())
                    draft().remove(rewardPage * REWARD_PAGE_SIZE + parseSlot(data.slot));
                refreshPage(null, null);
            }

            case "save_day" -> {
                RewardsConfig.DayRewardEntry entry;
                try { entry = draft().toEntry(); }
                catch (IllegalArgumentException invalid) {
                    refreshPage(L("gui.admin.invalid_day"), null);
                    return;
                }
                String key = Integer.toString(editingDay);
                RewardsConfig.DayRewardEntry previous = config.getCalendar().getDays().put(key, entry);
                if (!configManager.saveConfigChecked()) {
                    if (previous == null) config.getCalendar().getDays().remove(key);
                    else config.getCalendar().getDays().put(key, previous);
                    refreshPage(L("gui.admin.config_save_fail"), null);
                    return;
                }
                draft().markSaved();
                refreshPage(null, L("gui.admin.day_saved", "day", String.valueOf(editingDay)));
            }
            default -> sendUpdate(new UICommandBuilder());
        }
    }

    // ════════════════════════════════════════════════════════
    //  CALENDAR EDITOR LOGIC
    // ════════════════════════════════════════════════════════

    private CalendarEditorDraft draft() {
        return drafts.computeIfAbsent(editingDay, day -> new CalendarEditorDraft(
                configManager.getConfig().getCalendar().getDays().getOrDefault(
                        Integer.toString(day), new RewardsConfig.DayRewardEntry())));
    }

    // ════════════════════════════════════════════════════════
    //  TOGGLE / INCREMENT HANDLERS
    // ════════════════════════════════════════════════════════

    private void handleToggle(int slot, RewardsConfig config) {
        switch (slot) {
            case 1 -> config.getGeneral().setDebugMode(!config.getGeneral().isDebugMode());
            case 2 -> {
                java.util.List<String> langs = LangManager.SUPPORTED_LANGS;
                int idx = langs.indexOf(config.getGeneral().getLanguage());
                config.getGeneral().setLanguage(langs.get((idx + 1) % langs.size()));
            }
            case 3 -> config.getCalendar().setStrictMode(!config.getCalendar().isStrictMode());
            case 9 -> config.getGeneral().setAutoOpenGuiOnJoin(!config.getGeneral().isAutoOpenGuiOnJoin());
        }
    }

    private void handleIncrement(int slot, RewardsConfig config, int delta) {
        switch (slot) {
            case 4 -> config.getGeneral().setAutoSaveIntervalMinutes(
                    Math.max(1, config.getGeneral().getAutoSaveIntervalMinutes() + delta));
            case 5 -> config.getAntiAbuse().setMinOnlineMinutes(
                    Math.max(0, config.getAntiAbuse().getMinOnlineMinutes() + delta));
            case 6 -> {
                // RelogCooldownMinutes doesn't have a setter; add one if needed
            }
            case 7 -> {
                // MaxClaimsPerDay doesn't have a setter; skip
            }
            case 8 -> config.getCalendar().setGraceDays(
                    Math.max(0, config.getCalendar().getGraceDays() + delta));
        }
    }

    // ════════════════════════════════════════════════════════
    //  REFRESH PAGE
    // ════════════════════════════════════════════════════════

    private void refreshPage(@Nullable String error, @Nullable String success) {
        try {
            UICommandBuilder cmd = new UICommandBuilder();

            cmd.set("#ErrorBanner.Visible", error != null && !error.isEmpty());
            if (error != null && !error.isEmpty()) cmd.set("#ErrorText.Text", stripForUI(error));
            cmd.set("#SuccessBanner.Visible", success != null && !success.isEmpty());
            if (success != null && !success.isEmpty()) cmd.set("#SuccessText.Text", stripForUI(success));

            updateSettingsData(cmd);
            updateCalendarEditor(cmd);
            updateTabVisibility(cmd);
            sendUpdate(cmd);
        } catch (Exception e) {
            LOGGER.warn("[refreshPage] sendUpdate failed: {}", e.getMessage());
            reopen(error, success);
        }
    }

    // ════════════════════════════════════════════════════════
    //  TAB VISIBILITY
    // ════════════════════════════════════════════════════════

    private void updateTabVisibility(@Nonnull UICommandBuilder cmd) {
        cmd.set("#PanelGeneral.Visible", "general".equals(activeTab));
        cmd.set("#PanelCalendar.Visible", "calendar".equals(activeTab));
        cmd.set("#PanelStats.Visible", "stats".equals(activeTab));
        cmd.set("#TabGenInd.Background.Color", "general".equals(activeTab) ? "#f0c040" : "#1a2535");
        cmd.set("#TabCalInd.Background.Color", "calendar".equals(activeTab) ? "#f0c040" : "#1a2535");
        cmd.set("#TabStaInd.Background.Color", "stats".equals(activeTab) ? "#f0c040" : "#1a2535");
    }

    // ════════════════════════════════════════════════════════
    //  SETTINGS DATA
    // ════════════════════════════════════════════════════════

    private void updateSettingsData(@Nonnull UICommandBuilder cmd) {
        RewardsConfig config = configManager.getConfig();
        RewardsConfig.GeneralSection    gen   = config.getGeneral();
        RewardsConfig.CalendarSection   cal   = config.getCalendar();
        RewardsConfig.AntiAbuseSection  abuse = config.getAntiAbuse();

        String toggleText = L("gui.admin.toggle");

        // Section labels (re-set on every update so language changes take effect)
        cmd.set("#SecGeneral.Text", L("gui.admin.sec_general"));
        cmd.set("#SecAntiAbuse.Text", L("gui.admin.sec_antiabuse"));
        cmd.set("#SecStreak.Text", L("gui.admin.sec_streak"));
        cmd.set("#SecActions.Text", L("gui.admin.sec_actions"));
        cmd.set("#SecStats.Text", L("gui.admin.sec_stats"));
        cmd.set("#SecCalEditor.Text", L("gui.admin.sec_calendar_editor"));
        cmd.set("#TitleLabel.Text", L("gui.admin.title"));

        // S1: Debug Mode
        cmd.set("#S1Label.Text", L("gui.admin.debug_mode"));
        cmd.set("#S1Value.Text", boolText(gen.isDebugMode()));
        cmd.set("#S1Toggle.Text", toggleText);

        // S2: Language
        cmd.set("#S2Label.Text", L("gui.admin.language"));
        cmd.set("#S2Value.Text", gen.getLanguage().toUpperCase());
        cmd.set("#S2Toggle.Text", toggleText);

        // S3: Calendar Mode
        cmd.set("#S3Label.Text", L("gui.admin.calendar_mode"));
        cmd.set("#S3Value.Text", cal.isStrictMode() ? "STRICT" : "SOFT");
        cmd.set("#S3Toggle.Text", toggleText);

        // S9: Auto Open GUI on Join
        cmd.set("#S9Label.Text", L("gui.admin.auto_open_gui"));
        cmd.set("#S9Value.Text", boolText(gen.isAutoOpenGuiOnJoin()));
        cmd.set("#S9Toggle.Text", toggleText);

        // S4: Auto-Save Interval
        cmd.set("#S4Label.Text", L("gui.admin.autosave_interval"));
        cmd.set("#S4Value.Text", gen.getAutoSaveIntervalMinutes() + " min");

        // S5: Min Online Minutes
        cmd.set("#S5Label.Text", L("gui.admin.min_online"));
        cmd.set("#S5Value.Text", abuse.getMinOnlineMinutes() + " min");

        // S6: Relog Cooldown Minutes
        cmd.set("#S6Label.Text", L("gui.admin.relog_cooldown"));
        cmd.set("#S6Value.Text", abuse.getRelogCooldownMinutes() + " min");

        // S7: Max Claims Per Day
        cmd.set("#S7Label.Text", L("gui.admin.max_claims"));
        cmd.set("#S7Value.Text", String.valueOf(abuse.getMaxClaimsPerDay()));

        // S8: Grace Days
        cmd.set("#S8Label.Text", L("gui.admin.grace_days"));
        cmd.set("#S8Value.Text", String.valueOf(cal.getGraceDays()));

        // Action button labels
        cmd.set("#AB1.Text", L("gui.admin.btn_reload"));
        cmd.set("#AB2.Text", L("gui.admin.btn_save"));
        cmd.set("#AB3.Text", L("gui.admin.reset_calendar"));
        cmd.set("#ResetTargetLabel.Text", L("gui.admin.reset_target"));
        cmd.set("#ResetHint.Text", L("gui.admin.reset_hint"));
        cmd.set("#ResetConfirmRow.Visible", pendingReset != null);
        cmd.set("#ResetConfirmLabel.Text", pendingReset == null ? "" : pendingReset.toString());
        cmd.set("#ResetConfirm.Text", L("gui.admin.reset_confirm"));
        cmd.set("#ResetCancel.Text", L("gui.admin.reset_cancel"));

        // Stats
        cmd.set("#StatPlayersLabel.Text", L("gui.admin.stat_players"));
        cmd.set("#StatPlayersValue.Text", "—");
        cmd.set("#StatTotalClaimsLabel.Text", L("gui.admin.stat_total_claims"));
        cmd.set("#StatTotalClaimsValue.Text", "—");
        cmd.set("#StatVersionLabel.Text", L("gui.admin.stat_version"));
        cmd.set("#StatVersionValue.Text", "v" + pluginVersion);
    }

    // ════════════════════════════════════════════════════════
    //  CALENDAR EDITOR DATA
    // ════════════════════════════════════════════════════════

    private void updateCalendarEditor(@Nonnull UICommandBuilder cmd) {
        CalendarEditorDraft entry = draft();
        cmd.set("#DayNumLabel.Text", L("gui.admin.day_num", "day", String.valueOf(editingDay)));
        cmd.set("#DayDD.Value", Integer.toString(editingDay));
        cmd.set("#DayPrev.Disabled", editingDay == 1);
        cmd.set("#DayNext.Disabled", editingDay == MAX_DAYS);
        cmd.set("#EdCoinsLabel.Text", L("gui.admin.ed_coins"));
        cmd.set("#EdCoinsInput.Value", entry.coins());
        cmd.set("#EdXPLabel.Text", L("gui.admin.ed_xp"));
        cmd.set("#EdXPInput.Value", entry.xp());
        cmd.set("#EdDescLabel.Text", L("gui.admin.ed_description"));
        cmd.set("#EdDescInput.Value", entry.description());
        cmd.set("#EdCommandsLabel.Text", L("gui.admin.ed_commands"));
        cmd.set("#EdCommandsInput.Value", entry.commands());
        cmd.set("#EdItemsLabel.Text", L("gui.admin.item_count", "count", Integer.toString(entry.items().size())));
        cmd.set("#EditorHint.Text", L("gui.admin.editor_hint"));
        cmd.set("#DraftStatus.Text", L(entry.isDirty() ? "gui.admin.draft_unsaved" : "gui.admin.draft_saved"));
        cmd.set("#EdItemsEmpty.Visible", entry.items().isEmpty());
        cmd.set("#EdItemsEmpty.Text", L("gui.admin.items_empty"));
        int pages = Math.max(1, (entry.items().size() + REWARD_PAGE_SIZE - 1) / REWARD_PAGE_SIZE);
        rewardPage = Math.max(0, Math.min(rewardPage, pages - 1));
        cmd.set("#RewardPageLabel.Text", (rewardPage + 1) + " / " + pages);
        cmd.set("#RewardPagePrev.Disabled", rewardPage == 0);
        cmd.set("#RewardPageNext.Disabled", rewardPage == pages - 1);
        for (int row = 1; row <= REWARD_PAGE_SIZE; row++) {
            int index = rewardPage * REWARD_PAGE_SIZE + row - 1;
            String selector = "#EdItem" + row;
            boolean visible = index < entry.items().size();
            cmd.set(selector + ".Visible", visible);
            if (!visible) continue;
            String value = entry.items().get(index);
            RewardItems.Entry item = RewardItems.parse(value);
            cmd.set(selector + "Name.Text", RewardItems.name(item.itemId(), playerRef.getLanguage()));
            cmd.set(selector + "Qty.Text", "×" + item.quantity());
            cmd.set(selector + "Remove.Text", "×");
            String icon = RewardItems.iconId(value);
            cmd.set(selector + "Icon.Visible", icon != null);
            if (icon != null) cmd.set(selector + "Icon.ItemId", icon);
        }
        cmd.set("#EdPickerLabel.Text", L("gui.admin.pick_item_label"));
        cmd.set("#ItemSearchInput.PlaceholderText", L("gui.admin.search_hint"));
        cmd.set("#ItemSearchBtn.Text", L("gui.admin.search"));
        cmd.set("#ItemAddBtn.Text", L("gui.admin.btn_add_item"));
        cmd.set("#SaveDay.Text", L("gui.admin.btn_save_day"));
        cmd.set("#ItemQtyInput.Value", itemQuantity);
        if (pickerDirty) updateItemPicker(cmd);
        updateSelectedItem(cmd);
    }

    private void updateItemPicker(UICommandBuilder cmd) {
        if (catalog == null) {
            catalog = Item.getAssetMap().getAssetMap().keySet().stream()
                    .map(id -> new RewardItemSearch.Item(id, RewardItems.name(id, playerRef.getLanguage())))
                    .sorted(java.util.Comparator.comparing(RewardItemSearch.Item::name)
                            .thenComparing(RewardItemSearch.Item::id)).toList();
        }
        RewardItemSearch.Page page = RewardItemSearch.find(catalog, itemSearch, itemPage);
        itemPage = page.index();
        List<DropdownEntryInfo> entries = new ArrayList<>();
        for (RewardItemSearch.Item item : page.items())
            entries.add(new DropdownEntryInfo(LocalizableString.fromString(item.name()), item.id()));
        if (page.items().stream().noneMatch(item -> item.id().equals(selectedItemDd)))
            selectedItemDd = page.items().isEmpty() ? "" : page.items().get(0).id();
        cmd.set("#ItemDD.Entries", entries);
        cmd.set("#ItemDD.Value", selectedItemDd);
        cmd.set("#ItemSearchInput.Value", itemSearch);
        cmd.set("#ItemPageLabel.Text", L("gui.admin.search_page", "page", Integer.toString(itemPage + 1),
                "pages", Integer.toString(page.pages()), "count", Integer.toString(page.total())));
        cmd.set("#ItemPagePrev.Disabled", itemPage == 0);
        cmd.set("#ItemPageNext.Disabled", itemPage == page.pages() - 1);
        cmd.set("#ItemAddBtn.Disabled", page.items().isEmpty());
        pickerDirty = false;
    }

    private void updateSelectedItem(UICommandBuilder cmd) {
        String icon = RewardItems.iconId(selectedItemDd);
        cmd.set("#SelectedItemIcon.Visible", icon != null);
        if (icon != null) cmd.set("#SelectedItemIcon.ItemId", icon);
        cmd.set("#SelectedItemName.Text", selectedItemDd.isEmpty() ? L("gui.admin.no_matches")
                : RewardItems.name(selectedItemDd, playerRef.getLanguage()));
        cmd.set("#SelectedItemId.Text", selectedItemDd);
    }

    // ════════════════════════════════════════════════════════
    //  RE-OPEN + STATIC OPEN
    // ════════════════════════════════════════════════════════

    private void reopen(@Nullable String error, @Nullable String success) {
        close();
        AdminRewardsGui newPage = new AdminRewardsGui(
                configManager, langManager, storage, playerRef,
                playerUuid, pluginVersion, error, success);
        newPage.drafts.putAll(drafts);
        newPage.editingDay = editingDay;
        newPage.activeTab = activeTab;
        newPage.rewardPage = rewardPage;
        newPage.itemPage = itemPage;
        newPage.itemSearch = itemSearch;
        newPage.itemQuantity = itemQuantity;
        newPage.selectedItemDd = selectedItemDd;
        newPage.pendingReset = pendingReset;
        newPage.pendingResetInput = pendingResetInput;
        PageOpenHelper.openPage(savedRef, savedStore, newPage);
    }

    public static void open(@Nonnull ConfigManager configManager,
                            @Nonnull LangManager langManager,
                            @Nonnull RewardStorage storage,
                            @Nonnull PlayerRef playerRef,
                            @Nonnull Ref<EntityStore> ref,
                            @Nonnull Store<EntityStore> store,
                            @Nonnull UUID playerUuid,
                            @Nonnull String pluginVersion) {
        AdminRewardsGui page = new AdminRewardsGui(
                configManager, langManager, storage, playerRef,
                playerUuid, pluginVersion);
        PageOpenHelper.openPage(ref, store, page);
    }

    // ════════════════════════════════════════════════════════
    //  HELPERS
    // ════════════════════════════════════════════════════════

    private String L(String key, String... args) {
        return langManager.getForPlayer(playerUuid, key, args);
    }

    private static String stripForUI(String text) {
        if (text == null) return "";
        return text.replace("\u2714 ", "").replace("\u2714", "")
                   .replaceAll("<[^>]+>", "").trim();
    }

    private static String boolText(boolean val) {
        return val ? "ON" : "OFF";
    }

    private static int parseSlot(String s) {
        try { return Integer.parseInt(s); } catch (Exception e) { return 0; }
    }

    private void saveConfig() {
        try {
            configManager.saveConfig();
        } catch (Exception e) {
            LOGGER.warn("Failed to save config: {}", e.getMessage());
        }
    }

    // ════════════════════════════════════════════════════════
    //  EVENT DATA CLASS
    // ════════════════════════════════════════════════════════

    public static class AdminEventData {
        public String action = "";
        public String slot = "";
        public String edCoins;
        public String edXp;
        public String edDesc;
        public String edCommands;
        public String itemDd = "";
        public String itemQty;
        public String resetTarget = "";
        public String search;
        public String day;
    }
}
