package com.crystalrealm.ecotalerewards.gui;

import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.modules.i18n.I18nModule;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;

import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;
import java.util.function.Function;

/** One item parser and localized presentation for the calendar and its editor. */
public final class RewardItems {
    public record Entry(String itemId, int quantity) {}
    private RewardItems() {}

    public static Entry parse(String value) {
        String id = value == null ? "" : value.trim();
        int quantity = 1;
        int colon = id.lastIndexOf(':');
        if (colon > 0 && colon < id.length() - 1) {
            try {
                quantity = Integer.parseInt(id.substring(colon + 1));
                id = id.substring(0, colon);
            } catch (NumberFormatException ignored) {}
        }
        return new Entry(id, quantity);
    }

    private static Item asset(String id) {
        try {
            Item item = Item.getAssetMap().getAsset(id);
            return item != null ? item : Item.getAssetMap().getAsset(bareId(id));
        } catch (RuntimeException ignored) { return null; }
    }

    public static String bareId(String id) {
        return id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
    }

    public static String name(String id, String language) {
        return resolveName(id, language, key -> {
            Item item = asset(key);
            return item == null ? null : item.getTranslationKey();
        }, (locale, key) -> {
            try { return I18nModule.get().getMessage(locale, key); }
            catch (RuntimeException ignored) { return null; }
        });
    }

    public static String resolveName(String id, String language, Function<String, String> keys,
                                     BiFunction<String, String, String> translations) {
        String key = keys.apply(id);
        if (key != null && !key.isBlank()) {
            String locale = language == null || language.isBlank() ? "en-US" : language;
            String translated = translations.apply(locale, key);
            if (translated == null || translated.isBlank() || translated.equals(key))
                translated = translations.apply("en-US", key);
            if (translated != null && !translated.isBlank() && !translated.equals(key)) return translated;
        }
        String readable = bareId(id).replace('_', ' ').trim();
        return readable.isEmpty() ? "Unknown item" : readable.substring(0, 1).toUpperCase(Locale.ROOT) + readable.substring(1);
    }

    public static String format(String value, String language) {
        Entry entry = parse(value);
        return name(entry.itemId(), language) + " ×" + entry.quantity();
    }

    public static String iconId(String itemEntry) {
        Item item = asset(parse(itemEntry).itemId());
        return item == null ? null : item.getId();
    }

    /** All configured entries, not a two/four-item preview. IDs are generated, never interpolated from user text. */
    public static void render(UICommandBuilder cmd, String container, String idPrefix,
                              List<String> items, String language) {
        cmd.clear(container);
        for (int i = 0; i < items.size(); i++) {
            String row = idPrefix + i;
            cmd.appendInline(container, "Group #" + row + " { Anchor: (Height: 48); LayoutMode: Left; "
                    + "ItemIcon #" + row + "Icon { Anchor: (Width: 32, Height: 32); } "
                    + "Group { Anchor: (Width: 8); } "
                    + "Label #" + row + "Name { FlexWeight: 1; Style: (FontSize: 13, TextColor: #d0e8ff); Text: \"\"; } "
                    + "Label #" + row + "Qty { Anchor: (Width: 75); Style: (FontSize: 13, TextColor: #f0c040); Text: \"\"; } }");
            Entry entry = parse(items.get(i));
            cmd.set("#" + row + "Name.Text", name(entry.itemId(), language));
            cmd.set("#" + row + "Qty.Text", "×" + entry.quantity());
            Item item = asset(entry.itemId());
            if (item != null) cmd.set("#" + row + "Icon.ItemId", item.getId());
            else cmd.set("#" + row + "Icon.Visible", false);
        }
    }
}
