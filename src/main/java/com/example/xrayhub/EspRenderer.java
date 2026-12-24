package com.example.xrayhub;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Finds selected blocks within range and draws them through walls. */
public final class EspRenderer {
    private static final int RANGE = 128, CHUNKS = RANGE / 16, SIDE = CHUNKS * 2 + 1;
    private static final int CHUNKS_PER_TICK = 8, MAX_PER_CHUNK = 256, MAX_DRAWN = 500;

    private record Hit(BlockPos pos, int color) {}

    private static final Map<Long, List<Hit>> found = new HashMap<>();
    private static List<Hit> shown = List.of();
    private static Object world;
    private static int cursor, ticks;

    public static void reset() {
        found.clear();
        shown = List.of();
        cursor = 0;
    }

    public static void tick(Minecraft client) {
        if (client.level != world) {
            world = client.level;
            reset();
        }
        if (!XrayState.isEnabled() || client.level == null || client.player == null) return;

        int px = client.player.getBlockX() >> 4, pz = client.player.getBlockZ() >> 4;
        for (int i = 0; i < CHUNKS_PER_TICK; i++) {
            int cx = px + cursor % SIDE - CHUNKS, cz = pz + cursor / SIDE - CHUNKS;
            cursor = (cursor + 1) % (SIDE * SIDE);
            scan(client, cx, cz);
        }

        if (++ticks % 10 != 0) return;
        Vec3 eye = client.player.getEyePosition();
        List<Hit> near = new ArrayList<>();
        for (List<Hit> hits : found.values()) {
            for (Hit hit : hits) {
                if (hit.pos().getCenter().distanceToSqr(eye) <= RANGE * RANGE) near.add(hit);
            }
        }
        near.sort(Comparator.comparingDouble(hit -> hit.pos().getCenter().distanceToSqr(eye)));
        shown = new ArrayList<>(near.subList(0, Math.min(MAX_DRAWN, near.size())));
    }

    private static void scan(Minecraft client, int cx, int cz) {
        long key = ((long) cx << 32) | (cz & 0xFFFFFFFFL);
        LevelChunk chunk = client.level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null) {
            found.remove(key);
            return;
        }
        List<Hit> hits = new ArrayList<>();
        LevelChunkSection[] sections = chunk.getSections();
        for (int s = 0; s < sections.length && hits.size() < MAX_PER_CHUNK; s++) {
            LevelChunkSection section = sections[s];
            if (section.hasOnlyAir() || !section.maybeHas(XrayState::isSelected)) continue;
            int baseY = chunk.getSectionYFromSectionIndex(s) << 4;
            for (int i = 0; i < 4096 && hits.size() < MAX_PER_CHUNK; i++) {
                int x = i & 15, z = (i >> 4) & 15, y = i >> 8;
                BlockState state = section.getBlockState(x, y, z);
                if (!state.isAir() && XrayState.isSelected(state)) {
                    hits.add(new Hit(new BlockPos((cx << 4) + x, baseY + y, (cz << 4) + z), colorOf(state)));
                }
            }
        }
        found.put(key, hits);
    }

    private static int colorOf(BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (id.contains("diamond")) return 0xFF33EBFF;
        if (id.contains("emerald")) return 0xFF17DD62;
        if (id.contains("gold")) return 0xFFFFD700;
        if (id.contains("redstone")) return 0xFFFF2020;
        if (id.contains("lapis")) return 0xFF3060FF;
        if (id.contains("iron")) return 0xFFE2C0AA;
        if (id.contains("copper")) return 0xFFE0734D;
        if (id.contains("coal")) return 0xFF555555;
        if (id.equals("ancient_debris")) return 0xFFB0603A;
        return 0xFFFFFFFF;
    }

    public static void draw(double camX, double camY, double camZ, float partialTick) {
        Minecraft client = Minecraft.getInstance();
        if (!XrayState.isEnabled() || client.player == null || client.level != world) return;
        Vec3 start = new Vec3(camX, camY, camZ).add(client.player.getViewVector(partialTick));
        for (Hit hit : shown) {
            Gizmos.cuboid(hit.pos(), GizmoStyle.stroke(hit.color())).setAlwaysOnTop();
            if (XrayState.tracers()) {
                Gizmos.line(start, hit.pos().getCenter(), hit.color()).setAlwaysOnTop();
            }
        }
    }
}
