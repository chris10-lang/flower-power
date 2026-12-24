package com.example.xrayhub;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class XrayState {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("xrayhub.json");

    private static volatile boolean enabled = false;
    // Replaced as a whole on every change, because chunk threads read it.
    private static volatile Set<String> ids = Set.of();
    private static volatile Set<Block> blocks;
    private static final Path NO_TRACERS = FabricLoader.getInstance().getConfigDir().resolve("xrayhub-no-tracers");
    private static boolean tracers = !Files.exists(NO_TRACERS);

    public static boolean tracers() {
        return tracers;
    }

    public static void toggleTracers() {
        tracers = !tracers;
        try {
            if (tracers) Files.deleteIfExists(NO_TRACERS);
            else Files.writeString(NO_TRACERS, "");
        } catch (IOException e) {
            System.err.println("[XRay Hub] Could not save config: " + e);
        }
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static boolean isSelected(BlockState state) {
        return selectedBlocks().contains(state.getBlock());
    }

    public static boolean isSelected(Block block) {
        return ids.contains(idOf(block));
    }

    private static Set<Block> selectedBlocks() {
        Set<Block> result = blocks;
        if (result == null) {
            result = new HashSet<>();
            for (Block block : BuiltInRegistries.BLOCK) {
                if (ids.contains(idOf(block))) result.add(block);
            }
            blocks = result;
        }
        return result;
    }

    private static String idOf(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    public static void toggle() {
        enabled = !enabled;
        EspRenderer.reset();
    }

    public static void flip(Block block) {
        Set<String> next = new HashSet<>(ids);
        String id = idOf(block);
        if (!next.remove(id)) next.add(id);
        set(next);
    }

    public static void clear() {
        set(new HashSet<>());
    }

    public static void selectOres() {
        Set<String> next = new HashSet<>(ids);
        for (Block block : BuiltInRegistries.BLOCK) {
            String id = idOf(block);
            if (id.endsWith("_ore") || id.equals("minecraft:ancient_debris")) next.add(id);
        }
        set(next);
    }

    private static void set(Set<String> next) {
        ids = Set.copyOf(next);
        blocks = null;
        EspRenderer.reset();
        save();
    }

    public static void load() {
        if (!Files.exists(FILE)) {
            selectOres();
            return;
        }
        try {
            List<String> saved = new Gson().fromJson(Files.readString(FILE),
                    new TypeToken<List<String>>() {}.getType());
            if (saved != null) ids = Set.copyOf(saved);
        } catch (IOException | RuntimeException e) {
            System.err.println("[XRay Hub] Could not read config: " + e);
        }
    }

    private static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(ids));
        } catch (IOException e) {
            System.err.println("[XRay Hub] Could not save config: " + e);
        }
    }
}
