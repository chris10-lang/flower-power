package com.example.xrayhub;

import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** The list shown in the mod menu. Other code can call register() to add entries. */
public final class ModRegistry {
    /** options receives the parent screen and returns the options screen. */
    public record Entry(String name, String description, Function<Screen, Screen> options) {}

    private static final List<Entry> ENTRIES = new ArrayList<>();

    public static void register(String name, String description, Function<Screen, Screen> options) {
        ENTRIES.add(new Entry(name, description, options));
    }

    public static List<Entry> entries() {
        return ENTRIES;
    }
}
