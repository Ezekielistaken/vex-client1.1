package com.vexclient.feature;

import java.util.Locale;

/**
 * One toggleable module shown in a category panel.
 */
public final class Feature {
    public final String name;
    public final String description;
    public final Category category;
    /** Whether this shows up in the on-screen module list. */
    public final boolean listed;

    public boolean enabled;
    /** 0..1 animation value used by the menu toggle switch. */
    public float anim;

    public Feature(String name, String description, Category category, boolean defaultOn, boolean listed) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.listed = listed;
        this.enabled = defaultOn;
        this.anim = defaultOn ? 1f : 0f;
    }

    public String key() {
        return name.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    public void toggle() {
        enabled = !enabled;
    }
}
