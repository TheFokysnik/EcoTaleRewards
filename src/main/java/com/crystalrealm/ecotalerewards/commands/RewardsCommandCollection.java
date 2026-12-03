package com.crystalrealm.ecotalerewards.commands;

import com.crystalrealm.ecotalerewards.calendar.CalendarService;
import com.crystalrealm.ecotalerewards.calendar.CalendarResetService;
import com.crystalrealm.ecotalerewards.config.ConfigManager;
import com.crystalrealm.ecotalerewards.config.RewardsConfig;
import com.crystalrealm.ecotalerewards.gui.AdminRewardsGui;
import com.crystalrealm.ecotalerewards.gui.RewardsCalendarGui;
import com.crystalrealm.ecotalerewards.lang.LangManager;
import com.crystalrealm.ecotalerewards.model.*;
import com.crystalrealm.ecotalerewards.protection.AntiAbuseGuard;
import com.crystalrealm.ecotalerewards.returns.ReturnRewardService;
import com.crystalrealm.ecotalerewards.rewards.RewardService;
import com.crystalrealm.ecotalerewards.storage.RewardStorage;
import com.crystalrealm.ecotalerewards.streaks.StreakService;
import com.crystalrealm.ecotalerewards.util.MessageUtil;
import com.crystalrealm.ecotalerewards.util.MiniMessageParser;
import com.crystalrealm.ecotalerewards.util.PermissionHelper;
import com.crystalrealm.ecotalerewards.util.PluginLogger;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.CommandSender;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractCommandCollection;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Top-level command collection for <code>/rewards</code>.
 *
 * <p>Subcommands:</p>
 * <ul>
 *   <li><b>/rewards</b> — open calendar GUI (alias)</li>
 *   <li><b>/rewards calendar</b> — open calendar GUI</li>
 *   <li><b>/rewards claim</b> — claim daily reward (CLI)</li>
 *   <li><b>/rewards info</b> — show player progress</li>
 *   <li><b>/rewards admin</b> — open admin GUI</li>
 *   <li><b>/rewards reset</b> — admin: reset a player (arg: uuid)</li>
 *   <li><b>/rewards reload</b> — admin: reload config</li>
 *   <li><b>/rewards langen</b> — switch language to English</li>
 *   <li><b>/rewards langru</b> — switch language to Russian</li>
 *   <li><b>/rewards langpt_br</b> — switch language to Portuguese (BR)</li>
 *   <li><b>/rewards langfr</b> — switch language to French</li>
 *   <li><b>/rewards langde</b> — switch language to German</li>
 *   <li><b>/rewards langes</b> — switch language to Spanish</li>
 *   <li><b>/rewards help</b> — show help</li>
 * </ul>
 *
 * @version 1.0.0
 */
public class RewardsCommandCollection extends com.crystalrealm.compat.PluginCommandCollection {

    private static final PluginLogger PLOG = PluginLogger.forEnclosingClass();

    private static final Set<String> COMMAND_KEYWORDS = Set.of(
            "rewards", "calendar", "claim", "info", "admin",
            "reset", "reload",
            "langen", "langru", "langpt_br", "langfr", "langde", "langes",
            "help"
    );

    // ── Dependencies ────────────────────────────────────────
    private final ConfigManager      configManager;
    private final LangManager        langManager;
    private final CalendarService    calendarService;
    private final StreakService       streakService;
    private final ReturnRewardService returnService;
    private final RewardService      rewardService;
    private final AntiAbuseGuard     antiAbuse;
    private final RewardStorage      storage;
    private final String             pluginVersion;

    public RewardsCommandCollection(@Nonnull ConfigManager configManager,
                                    @Nonnull LangManager langManager,
                                    @Nonnull CalendarService calendarService,
                                    @Nonnull StreakService streakService,
                                    @Nonnull ReturnRewardService returnService,
                                    @Nonnull RewardService rewardService,
                                    @Nonnull AntiAbuseGuard antiAbuse,
                                    @Nonnull RewardStorage storage,
                                    @Nonnull String pluginVersion) {
        super("rewards", "EcoTaleRewards — daily login calendar & streak system");
        this.setPermissionGroups("Adventure");

        this.configManager  = configManager;
        this.langManager    = langManager;
        this.calendarService = calendarService;
        this.streakService  = streakService;
        this.returnService  = returnService;
        this.rewardService  = rewardService;
        this.antiAbuse      = antiAbuse;
        this.storage        = storage;
        this.pluginVersion  = pluginVersion;

        // Register subcommands
        addSubCommand(new CalendarSubCommand());
        addSubCommand(new ClaimSubCommand());
        addSubCommand(new InfoSubCommand());
        addSubCommand(new AdminSubCommand());
        addSubCommand(new ResetSubCommand());
        addSubCommand(new ResetCalendarSubCommand());
        addSubCommand(new ReloadSubCommand());
        addSubCommand(new LangSwitchSubCommand("langen", "en", "Switch to English"));
        addSubCommand(new LangSwitchSubCommand("langru", "ru", "Переключить на русский"));
        addSubCommand(new LangSwitchSubCommand("langpt_br", "pt_br", "Mudar para Português"));
        addSubCommand(new LangSwitchSubCommand("langfr", "fr", "Passer au Français"));
        addSubCommand(new LangSwitchSubCommand("langde", "de", "Zu Deutsch wechseln"));
        addSubCommand(new LangSwitchSubCommand("langes", "es", "Cambiar a Español"));
        addSubCommand(new HelpSubCommand());
    }

    // ═════════════════════════════════════════════════════════
    //  /rewards calendar — open calendar GUI
    // ═════════════════════════════════════════════════════════

    private class CalendarSubCommand extends com.crystalrealm.compat.PluginAsyncCommand {
        CalendarSubCommand() { super("calendar", "Open daily rewards calendar"); }

        @Override
        public CompletableFuture<Void> executeAsync(CommandContext context) {
            if (!context.isPlayer()) return done();
            CommandSender sender = context.sender();
            if (!checkPerm(sender, context, "ecotalerewards.use")) return done();

            openGuiForSender(context, sender, false);
            return done();
        }
    }

    // ═════════════════════════════════════════════════════════
    //  /rewards claim — claim daily reward (CLI)
    // ═════════════════════════════════════════════════════════

    private class ClaimSubCommand extends com.crystalrealm.compat.PluginAsyncCommand {
        ClaimSubCommand() { super("claim", "Claim today's daily reward"); }

        @Override
        public CompletableFuture<Void> executeAsync(CommandContext context) {
            if (!context.isPlayer()) return done();
            CommandSender sender = context.sender();
            if (!checkPerm(sender, context, "ecotalerewards.use")) return done();

            UUID uuid = sender.getUuid();
            PlayerRewardData prd = storage.loadOrCreate(uuid);
        synchronized (prd) {
                LocalDate today = LocalDate.now();
                RewardsConfig config = configManager.getConfig();

                // Anti-abuse
                String abuseReason = antiAbuse.checkCanClaim(prd, today);
                if (abuseReason != null) {
                    String msg = switch (abuseReason) {
                        case "min_online"  -> L(sender, "error.min_online",
                                "minutes", String.valueOf(config.getAntiAbuse().getMinOnlineMinutes()));
                        case "cooldown"    -> L(sender, "error.cooldown");
                        case "max_claims"  -> L(sender, "error.max_claims");
                        default            -> L(sender, "error.generic");
                    };
                    context.sendMessage(msg(msg));
                    return done();
                }

                // Calendar check
                if (!calendarService.canClaim(prd, today)) {
                    context.sendMessage(msg(L(sender, "error.already_claimed")));
                    return done();
                }

                int day = prd.getCurrentDay();
                RewardDay rewardDay = calendarService.getRewardForDay(day);
                if (rewardDay == null) {
                    context.sendMessage(msg(L(sender, "error.no_reward")));
                    return done();
                }

                // Streak
                streakService.incrementStreak(prd);
                double streakMult = streakService.calculateMultiplier(prd.getStreak());
                double vipMult = rewardService.getVipMultiplier(uuid, sender);

                // Issue reward
                rewardService.issueDayReward(uuid, rewardDay, vipMult, streakMult);
                calendarService.markClaimed(prd, day, today);
                antiAbuse.recordClaim(uuid);

                // Milestone
                StreakMilestone milestone = streakService.checkMilestone(prd.getStreak());
                if (milestone != null) {
                    rewardService.issueMilestoneReward(uuid, milestone, vipMult);
                }

                storage.savePlayer(uuid);

                // Output
                String coinStr = MessageUtil.formatCoins(rewardDay.getCoins());
                String msg = L(sender, "success.claimed",
                        "day", String.valueOf(day),
                        "coins", coinStr,
                        "xp", String.valueOf(rewardDay.getXp()));
                context.sendMessage(msg(msg));

                if (milestone != null) {
                    context.sendMessage(msg(L(sender, "success.milestone",
                            "days", String.valueOf(milestone.getDays()),
                            "bonus", MessageUtil.formatCoins(milestone.getBonusCoins()))));
                }

                PLOG.info("[rewards claim] {} claimed day {} (streak={}, mult={})",
                        uuid, day, prd.getStreak(), String.format("%.2f", streakMult));
                return done();
        }
    }
    }

    // ═════════════════════════════════════════════════════════
    //  /rewards info — show player progress
    // ═════════════════════════════════════════════════════════

    private class InfoSubCommand extends com.crystalrealm.compat.PluginAsyncCommand {
        InfoSubCommand() { super("info", "Show your reward progress"); }

        @Override
        public CompletableFuture<Void> executeAsync(CommandContext context) {
            if (!context.isPlayer()) return done();
            CommandSender sender = context.sender();
            if (!checkPerm(sender, context, "ecotalerewards.use")) return done();

            UUID uuid = sender.getUuid();
            PlayerRewardData prd = storage.loadOrCreate(uuid);
            double streakMult = streakService.calculateMultiplier(prd.getStreak());
            double vipMult = rewardService.getVipMultiplier(uuid, sender);
            double totalMult = streakMult * vipMult;

            context.sendMessage(msg(L(sender, "cmd.info.header")));
            context.sendMessage(msg(L(sender, "cmd.info.day",
                    "current", String.valueOf(prd.getCurrentDay()),
                    "total", String.valueOf(calendarService.getTotalDays()))));
            context.sendMessage(msg(L(sender, "cmd.info.streak",
                    "streak", String.valueOf(prd.getStreak()),
                    "longest", String.valueOf(prd.getLongestStreak()))));
            context.sendMessage(msg(L(sender, "cmd.info.multiplier",
                    "mult", String.format("%.2f", totalMult))));

            // Show VIP tier if player has one
            String vipName = rewardService.getVipTierName(uuid, sender);
            if (vipName != null) {
                context.sendMessage(msg(L(sender, "cmd.info.vip",
                        "tier", vipName, "mult", String.format("%.2f", vipMult))));
            }

            context.sendMessage(msg(L(sender, "cmd.info.claimed",
                    "count", String.valueOf(prd.getTotalClaimed()))));

            StreakMilestone next = streakService.getNextMilestone(prd.getStreak());
            if (next != null) {
                int remaining = next.getDays() - prd.getStreak();
                context.sendMessage(msg(L(sender, "cmd.info.next_milestone",
                        "days", String.valueOf(next.getDays()),
                        "remaining", String.valueOf(remaining))));
            }

            if (prd.isPendingReturnReward()) {
                ReturnRewardTier tier = returnService.getPlayerReturnTier(prd);
                if (tier != null) {
                    context.sendMessage(msg(L(sender, "cmd.info.return_pending",
                            "coins", MessageUtil.formatCoins(tier.getCoins()),
                            "xp", String.valueOf(tier.getXp()))));
                }
            }

            context.sendMessage(msg(L(sender, "cmd.info.footer")));
            return done();
        }
    }

    // ═════════════════════════════════════════════════════════
    //  /rewards admin — open admin GUI
    // ═════════════════════════════════════════════════════════

    private class AdminSubCommand extends com.crystalrealm.compat.PluginAsyncCommand {
        AdminSubCommand() { super("admin", "Open admin settings GUI"); }

        @Override
        public CompletableFuture<Void> executeAsync(CommandContext context) {
            if (!context.isPlayer()) return done();
            CommandSender sender = context.sender();
            if (!checkPerm(sender, context, "ecotalerewards.admin")) return done();

            PLOG.info("[rewards admin] sender={}", sender.getUsername());
            openGuiForSender(context, sender, true);
            return done();
        }
    }

    // ═════════════════════════════════════════════════════════
    //  /rewards reset <uuid> — admin: reset player data
    // ═════════════════════════════════════════════════════════

    private class ResetCalendarSubCommand extends com.crystalrealm.compat.PluginAsyncCommand {
        ResetCalendarSubCommand() {
            super("resetcalendar", "Restart calendar without erasing streaks or statistics");
            setAllowsExtraArguments(true);
        }

        @Override public CompletableFuture<Void> executeAsync(CommandContext context) {
            CommandSender sender = context.sender();
            if (!checkPerm(sender, context, "ecotalerewards.admin")) return done();
            String input = context.getInputString();
            String[] tokens = input == null ? new String[0] : input.trim().split("\\s+");
            int index = -1;
            for (int i = 0; i < tokens.length; i++) {
                if ("resetcalendar".equalsIgnoreCase(tokens[i].replaceFirst("^/", ""))) { index = i; break; }
            }
            int count = tokens.length - index - 1;
            if (index < 0 || count < 1 || count > 2 ||
                    (count == 2 && !"confirm".equalsIgnoreCase(tokens[index + 2]))) {
                context.sendMessage(msg(L(sender, "cmd.reset_calendar.usage")));
                return done();
            }
            UUID target = CalendarResetService.resolveTarget(tokens[index + 1]);
            if (target == null || !storage.hasPlayer(target)) {
                context.sendMessage(msg(L(sender, "cmd.reset_calendar.not_found")));
                return done();
            }
            if (count == 1) {
                context.sendMessage(msg(L(sender, "cmd.reset_calendar.confirm", "uuid", target.toString())));
                return done();
            }
            boolean ok = CalendarResetService.reset(storage, target, LocalDate.now());
            context.sendMessage(msg(L(sender, ok ? "cmd.reset_calendar.success" : "cmd.reset_calendar.failed",
                    "uuid", target.toString())));
            PLOG.info("Calendar-only reset by {} for {}: {}", sender.getUsername(), target, ok);
            return done();
        }
    }

    private class ResetSubCommand extends com.crystalrealm.compat.PluginAsyncCommand {
        ResetSubCommand() { super("reset", "Reset player reward data"); }

        @Override
        public CompletableFuture<Void> executeAsync(CommandContext context) {
            CommandSender sender = context.sender();
            if (!checkPerm(sender, context, "ecotalerewards.admin")) return done();

            String arg = parseTrailingArg(context);
            if (arg == null || arg.isEmpty()) {
                context.sendMessage(msg(L(sender, "cmd.reset.usage")));
                return done();
            }

            try {
                UUID targetUuid = UUID.fromString(arg);
                storage.deletePlayer(targetUuid);
                context.sendMessage(msg(L(sender, "cmd.reset.success",
                        "uuid", targetUuid.toString())));
                PLOG.info("[rewards reset] {} reset player {}", sender.getUsername(), targetUuid);
            } catch (IllegalArgumentException e) {
                context.sendMessage(msg(L(sender, "cmd.reset.invalid_uuid")));
            }

            return done();
        }
    }

    // ═════════════════════════════════════════════════════════
    //  /rewards reload — admin: reload config
    // ═════════════════════════════════════════════════════════

    private class ReloadSubCommand extends com.crystalrealm.compat.PluginAsyncCommand {
        ReloadSubCommand() { super("reload", "Reload configuration"); }

        @Override
        public CompletableFuture<Void> executeAsync(CommandContext context) {
            CommandSender sender = context.sender();
            if (!checkPerm(sender, context, "ecotalerewards.admin")) return done();

            boolean success = configManager.reload();
            if (success) {
                String newLang = configManager.getConfig().getGeneral().getLanguage();
                langManager.reload(newLang);
                calendarService.reload();
                streakService.reload();
                returnService.reload();
                PermissionHelper.getInstance().reload();
                context.sendMessage(msg(L(sender, "cmd.reload.success")));
            } else {
                context.sendMessage(msg(L(sender, "cmd.reload.fail")));
            }
            return done();
        }
    }

    // ═════════════════════════════════════════════════════════
    //  /rewards langen & /rewards langru
    // ═════════════════════════════════════════════════════════

    private class LangSwitchSubCommand extends com.crystalrealm.compat.PluginAsyncCommand {
        private final String langCode;

        LangSwitchSubCommand(String name, String langCode, String description) {
            super(name, description);
            this.langCode = langCode;
        }

        @Override
        public CompletableFuture<Void> executeAsync(CommandContext context) {
            if (!context.isPlayer()) return done();
            CommandSender sender = context.sender();
            if (!checkPerm(sender, context, "ecotalerewards.use")) return done();
            langManager.setPlayerLang(sender.getUuid(), langCode);
            context.sendMessage(msg(L(sender, "cmd.lang.switched")));
            return done();
        }
    }

    // ═════════════════════════════════════════════════════════
    //  /rewards help
    // ═════════════════════════════════════════════════════════

    private class HelpSubCommand extends com.crystalrealm.compat.PluginAsyncCommand {
        HelpSubCommand() { super("help", "Show help"); }

        @Override
        public CompletableFuture<Void> executeAsync(CommandContext context) {
            if (!context.isPlayer()) return done();
            CommandSender sender = context.sender();
            if (!checkPerm(sender, context, "ecotalerewards.use")) return done();

            context.sendMessage(msg(L(sender, "cmd.help.header")));
            context.sendMessage(msg(L(sender, "cmd.help.rewards")));
            context.sendMessage(msg(L(sender, "cmd.help.calendar")));
            context.sendMessage(msg(L(sender, "cmd.help.claim")));
            context.sendMessage(msg(L(sender, "cmd.help.info")));
            context.sendMessage(msg(L(sender, "cmd.help.admin_reset")));
            context.sendMessage(msg(L(sender, "cmd.help.admin_grant")));
            context.sendMessage(msg(L(sender, "cmd.help.lang")));
            context.sendMessage(msg(L(sender, "cmd.help.help")));
            if (hasPermWithWildcard(sender, "ecotalerewards.admin"))
                context.sendMessage(msg(L(sender, "cmd.reset_calendar.usage")));
            context.sendMessage(msg(L(sender, "cmd.help.footer")));
            return done();
        }
    }

    // ═════════════════════════════════════════════════════════
    //  GUI OPENER (reflection, world-thread dispatch)
    // ═════════════════════════════════════════════════════════

    /**
     * Opens custom UI (calendar or admin panel) for the given sender.
     * Resolves {@link PlayerRef} on the world thread via reflection.
     */
    private void openGuiForSender(CommandContext context, CommandSender sender, boolean admin) {
        String label = admin ? "admin" : "gui";

        // Try direct cast first, then reflection fallback (LuckPerms compatibility)
        Player player = null;
        if (sender instanceof Player p) {
            player = p;
        } else {
            // Fallback: resolve Player from CommandSender via reflection
            try {
                java.lang.reflect.Method getPlayer = sender.getClass().getMethod("getPlayer");
                Object result = getPlayer.invoke(sender);
                if (result instanceof Player p) {
                    player = p;
                }
            } catch (Exception ignored) {}

            // 0.5.7: the command sender for a player IS the PlayerRef — derive the Player entity from it.
        if (player == null && sender instanceof com.hypixel.hytale.server.core.universe.PlayerRef pr) {
            com.hypixel.hytale.component.Ref<com.hypixel.hytale.server.core.universe.world.storage.EntityStore> r = pr.getReference();
            if (r != null && r.isValid()) {
                player = r.getStore().getComponentConcurrent(r, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());
            }
        }
        if (player == null) {
                // Second fallback: try casting the underlying sender
                try {
                    java.lang.reflect.Method getHandle = sender.getClass().getMethod("getHandle");
                    Object handle = getHandle.invoke(sender);
                    if (handle instanceof Player p) {
                        player = p;
                    }
                } catch (Exception ignored) {}
            }
        }

        // 0.5.7: the command sender for a player IS the PlayerRef — derive the Player entity from it.
        if (player == null && sender instanceof com.hypixel.hytale.server.core.universe.PlayerRef pr) {
            com.hypixel.hytale.component.Ref<com.hypixel.hytale.server.core.universe.world.storage.EntityStore> r = pr.getReference();
            if (r != null && r.isValid()) {
                player = r.getStore().getComponentConcurrent(r, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());
            }
        }
        if (player == null) {
            PLOG.warn("[rewards {}] Could not resolve Player from sender: {} (class: {})",
                    label, sender.getUsername(), sender.getClass().getName());
            context.sendMessage(msg("<red>Failed to resolve player entity.</red>"));
            return;
        }

        Ref<EntityStore> ref = player.getReference();
        if (ref == null || !ref.isValid()) {
            PLOG.warn("[rewards {}] Player ref is null/invalid for {}",
                    label, sender.getUsername());
            context.sendMessage(msg("<red>Player reference is not available. Try again.</red>"));
            return;
        }

        Store<EntityStore> store = ref.getStore();
        try {
            java.lang.reflect.Method getExt = store.getClass()
                    .getMethod("getExternalData");
            Object extData = getExt.invoke(store);
            java.lang.reflect.Method getWorld = extData.getClass()
                    .getMethod("getWorld");
            Object worldObj = getWorld.invoke(extData);

            if (worldObj instanceof java.util.concurrent.Executor worldExec) {
                CompletableFuture.runAsync(() -> {
                    try {
                        java.lang.reflect.Method getComp = store.getClass()
                                .getMethod("getComponent", Ref.class, ComponentType.class);
                        Object result = getComp.invoke(store, ref,
                                PlayerRef.getComponentType());
                        if (result instanceof PlayerRef playerRef) {
                            UUID uuid = sender.getUuid();
                            RewardsConfig cfg = configManager.getConfig();
                            if (admin) {
                                AdminRewardsGui.open(configManager, langManager,
                                        storage, playerRef, ref, store,
                                        uuid, pluginVersion);
                            } else {
                                RewardsCalendarGui.open(calendarService, streakService,
                                        returnService, rewardService, antiAbuse,
                                        storage, langManager, cfg,
                                        playerRef, ref, store, uuid);
                            }
                        } else {
                            PLOG.error("[rewards {}] getComponent returned non-PlayerRef: {}",
                                    label, result != null ? result.getClass().getName() : "null");
                        }
                    } catch (Exception e) {
                        PLOG.error("[rewards {}] failed on WorldThread",
                                label, e);
                    }
                }, worldExec);
            } else {
                PLOG.warn("[rewards {}] World is not an Executor: {}",
                        label, worldObj != null ? worldObj.getClass().getName() : "null");
                context.sendMessage(msg("<red>Failed to open GUI — world context unavailable.</red>"));
            }
        } catch (ReflectiveOperationException e) {
            PLOG.error("[rewards {}] reflection failed",
                    label, e);
            context.sendMessage(msg("<red>Failed to open GUI.</red>"));
        }
    }

    // ═════════════════════════════════════════════════════════
    //  HELPERS
    // ═════════════════════════════════════════════════════════

    /**
     * Opens the calendar GUI for the given sender.
     * Exposed as public so standalone {@code /calendar} command can delegate here.
     */
    public void openCalendarForSender(CommandContext context, CommandSender sender) {
        if (!checkPerm(sender, context, "ecotalerewards.use")) return;
        openGuiForSender(context, sender, false);
    }

    /**
     * Opens the admin GUI for the given sender.
     * Exposed as public so standalone {@code /calendar admin} command can delegate here.
     */
    public void openAdminForSender(CommandContext context, CommandSender sender) {
        if (!checkPerm(sender, context, "ecotalerewards.admin")) return;
        openGuiForSender(context, sender, true);
    }

    /**
     * Parses trailing argument from {@code getInputString()},
     * filtering out known command keywords.
     */
    private String parseTrailingArg(CommandContext context) {
        try {
            String input = context.getInputString();
            if (input == null || input.isBlank()) return null;

            String[] parts = input.trim().split("\\s+");
            List<String> args = new ArrayList<>();
            for (String part : parts) {
                String lower = part.toLowerCase();
                if (lower.startsWith("/")) lower = lower.substring(1);
                if (!COMMAND_KEYWORDS.contains(lower)) {
                    args.add(part);
                }
            }
            return args.isEmpty() ? null : args.get(args.size() - 1);
        } catch (Exception e) {
            PLOG.warn("Failed to parse trailing arg: {}", e.getMessage());
        }
        return null;
    }

    private String L(CommandSender sender, String key, String... args) {
        return langManager.getForPlayer(sender.getUuid(), key, args);
    }

    private boolean checkPerm(CommandSender sender, CommandContext ctx, String perm) {
        if (hasPermWithWildcard(sender, perm)) return true;
        ctx.sendMessage(msg(L(sender, "cmd.no_permission")));
        return false;
    }

    /**
     * Check permission with wildcard support.
     * Hytale's default permission system does NOT resolve wildcards,
     * so we check: exact → parent.* → grandparent.* → *
     * e.g. "ecotalerewards.admin.reload" checks:
     *   1) ecotalerewards.admin.reload
     *   2) ecotalerewards.admin.*
     *   3) ecotalerewards.*
     *   4) *
     */
    static boolean hasPermWithWildcard(CommandSender sender, String perm) {
        return com.crystalrealm.compat.PermissionResolver.hasPermission(sender, perm);
    }

    private static com.hypixel.hytale.server.core.Message msg(String miniMessage) {
        return com.hypixel.hytale.server.core.Message.parse(MiniMessageParser.toJson(miniMessage));
    }

    private static CompletableFuture<Void> done() {
        return CompletableFuture.completedFuture(null);
    }
}
