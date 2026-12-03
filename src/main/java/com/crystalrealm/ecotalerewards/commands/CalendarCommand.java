package com.crystalrealm.ecotalerewards.commands;

import com.crystalrealm.ecotalerewards.util.PluginLogger;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.CommandSender;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;

import javax.annotation.Nonnull;
import java.util.concurrent.CompletableFuture;

/**
 * Standalone <code>/calendar</code> command — opens the daily rewards calendar GUI.
 *
 * <p>This is an alias for <code>/rewards calendar</code>, registered as a separate
 * top-level command for better mod compatibility and ease of use.</p>
 *
 * <p>Usage: <code>/calendar</code> — opens calendar GUI<br>
 *          <code>/calendar admin</code> — opens admin settings GUI</p>
 *
 * @version 1.2.0
 */
public class CalendarCommand extends com.crystalrealm.compat.PluginAsyncCommand {

    private static final PluginLogger PLOG = PluginLogger.forEnclosingClass();

    private final RewardsCommandCollection delegate;

    public CalendarCommand(@Nonnull RewardsCommandCollection delegate) {
        super("calendar", "Open daily rewards calendar");
        this.setPermissionGroups("Adventure");
        this.delegate = delegate;

        // Register "admin" as a proper sub-command so the command system dispatches it
        addSubCommand(new AdminSubCommand());
    }

    /**
     * <code>/calendar</code> — opens the regular calendar GUI.
     */
    @Override
    public CompletableFuture<Void> executeAsync(CommandContext context) {
        if (!context.isPlayer()) return CompletableFuture.completedFuture(null);
        try {
            CommandSender sender = context.sender();
            PLOG.info("[calendar] sender={}", sender.getUsername());
            delegate.openCalendarForSender(context, sender);
        } catch (Exception e) {
            PLOG.error("[calendar] failed", e);
        }
        return CompletableFuture.completedFuture(null);
    }

    /**
     * <code>/calendar admin</code> — opens the admin rewards GUI.
     */
    private class AdminSubCommand extends com.crystalrealm.compat.PluginAsyncCommand {
        AdminSubCommand() { super("admin", "Open admin settings GUI"); }

        @Override
        public CompletableFuture<Void> executeAsync(CommandContext context) {
            if (!context.isPlayer()) return CompletableFuture.completedFuture(null);
            try {
                CommandSender sender = context.sender();
                PLOG.info("[calendar admin] sender={}", sender.getUsername());
                delegate.openAdminForSender(context, sender);
            } catch (Exception e) {
                PLOG.error("[calendar admin] failed", e);
            }
            return CompletableFuture.completedFuture(null);
        }
    }
}
