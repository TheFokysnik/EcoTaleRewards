package com.crystalrealm.ecotalerewards.calendar;

import com.crystalrealm.ecotalerewards.model.PlayerRewardData;
import com.crystalrealm.ecotalerewards.storage.RewardStorage;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.UUID;

/** Calendar-only reset, shared by commands and the confirmed admin action. */
public final class CalendarResetService {
    private CalendarResetService() {}

    public static UUID resolveTarget(String target) {
        if (target == null || target.isBlank()) return null;
        String value = target.trim();
        try {
            UUID uuid = UUID.fromString(value);
            if (uuid.toString().equalsIgnoreCase(value)) return uuid;
        } catch (IllegalArgumentException ignored) {}
        Universe universe = Universe.get();
        if (universe != null) {
            for (PlayerRef player : universe.getPlayers()) {
                if (value.equalsIgnoreCase(player.getUsername())) return player.getUuid();
            }
        }
        return null;
    }

    public static boolean reset(RewardStorage storage, UUID target, LocalDate today) {
        if (target == null || !storage.hasPlayer(target)) return false;
        PlayerRewardData data;
        try { data = storage.loadOrCreate(target); }
        catch (IllegalStateException unreadable) { return false; }
        synchronized (data) {
            int previousDay = data.getCurrentDay();
            var previousClaims = new LinkedHashSet<>(data.getClaimedDays());
            LocalDate previousReset = data.getCalendarResetDate();
            data.restartCalendar(today);
            boolean saved;
            try { saved = storage.savePlayerChecked(target); }
            catch (RuntimeException failure) { saved = false; }
            if (saved) return true;
            data.restoreCalendar(previousDay, previousClaims, previousReset);
            return false;
        }
    }
}
