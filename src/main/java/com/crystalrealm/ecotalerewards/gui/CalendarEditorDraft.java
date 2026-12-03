package com.crystalrealm.ecotalerewards.gui;

import com.crystalrealm.ecotalerewards.config.RewardsConfig.DayRewardEntry;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Per-page drafts never modify live rewards until Save Day succeeds. */
public final class CalendarEditorDraft {
    private String coins, xp, description, commands;
    private final List<String> items;
    private boolean dirty;

    public CalendarEditorDraft(DayRewardEntry entry) {
        coins = BigDecimal.valueOf(entry.getCoins()).stripTrailingZeros().toPlainString();
        xp = Integer.toString(entry.getXP());
        description = entry.getDescription();
        commands = String.join("; ", entry.getCommands());
        items = new ArrayList<>(entry.getItems());
    }

    public void capture(String coins, String xp, String description, String commands) {
        if (coins != null) { dirty |= !Objects.equals(this.coins, coins); this.coins = coins; }
        if (xp != null) { dirty |= !Objects.equals(this.xp, xp); this.xp = xp; }
        if (description != null) { dirty |= !Objects.equals(this.description, description); this.description = description; }
        if (commands != null) { dirty |= !Objects.equals(this.commands, commands); this.commands = commands; }
    }

    public void add(String id, int quantity) {
        if (id == null || id.isBlank() || quantity < 1) throw new IllegalArgumentException("Invalid item quantity");
        items.add(id + ":" + quantity);
        dirty = true;
    }

    public void remove(int index) {
        if (index >= 0 && index < items.size()) { items.remove(index); dirty = true; }
    }

    public DayRewardEntry toEntry() {
        double amount = Double.parseDouble(coins.trim());
        int experience = Integer.parseInt(xp.trim());
        if (!Double.isFinite(amount) || amount < 0 || experience < 0)
            throw new IllegalArgumentException("Coins and XP must be non-negative finite numbers");
        DayRewardEntry result = new DayRewardEntry();
        result.setCoins(amount);
        result.setXP(experience);
        result.setDescription(description.trim());
        List<String> list = new ArrayList<>();
        for (String command : commands.split(";")) if (!command.isBlank()) list.add(command.trim());
        result.setCommands(list);
        result.setItems(new ArrayList<>(items));
        return result;
    }

    public String coins() { return coins; }
    public String xp() { return xp; }
    public String description() { return description; }
    public String commands() { return commands; }
    public List<String> items() { return Collections.unmodifiableList(items); }
    public boolean isDirty() { return dirty; }
    public void markSaved() { dirty = false; }
}
