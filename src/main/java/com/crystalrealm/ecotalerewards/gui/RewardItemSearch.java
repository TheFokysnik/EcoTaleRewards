package com.crystalrealm.ecotalerewards.gui;

import java.util.List;
import java.util.Locale;

/** Bounded catalog pages; matches both localized display names and asset IDs. */
public final class RewardItemSearch {
    public static final int PAGE_SIZE = 32;
    public record Item(String id, String name) {}
    public record Page(List<Item> items, int index, int pages, int total) {}
    private RewardItemSearch() {}

    public static Page find(List<Item> catalog, String search, int page) {
        String query = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        String[] words = query.split("\\s+");
        List<Item> matches = catalog.stream().filter(item -> {
            String text = (item.id() + " " + item.name()).toLowerCase(Locale.ROOT);
            for (String word : words) if (!text.contains(word)) return false;
            return true;
        }).toList();
        int pages = Math.max(1, (matches.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int index = Math.max(0, Math.min(page, pages - 1));
        int start = index * PAGE_SIZE;
        return new Page(matches.subList(start, Math.min(start + PAGE_SIZE, matches.size())), index, pages, matches.size());
    }
}
