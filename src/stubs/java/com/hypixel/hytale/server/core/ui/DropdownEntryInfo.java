package com.hypixel.hytale.server.core.ui;

/**
 * Represents a single entry in a DropdownBox.
 * Each entry has a display label (LocalizableString) and a string value.
 */
public class DropdownEntryInfo {

    private final LocalizableString label;
    private final String value;

    public DropdownEntryInfo(LocalizableString label, String value) {
        this.label = label;
        this.value = value;
    }

    public LocalizableString getLabel() {
        return label;
    }

    public String getValue() {
        return value;
    }
}
