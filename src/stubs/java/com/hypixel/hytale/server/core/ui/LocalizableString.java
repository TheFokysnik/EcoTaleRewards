package com.hypixel.hytale.server.core.ui;

/**
 * Represents a localizable string for UI elements.
 * Used primarily for DropdownEntryInfo display labels.
 */
public class LocalizableString {

    private final String text;

    private LocalizableString(String text) {
        this.text = text;
    }

    /**
     * Creates a LocalizableString from a plain string.
     */
    public static LocalizableString fromString(String text) {
        return new LocalizableString(text);
    }

    public String getText() {
        return text;
    }
}
