package com.example.xrayhub;

import com.example.xrayhub.gui.OreSimScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.data.worldgen.placement.OrePlacements;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Predicts overworld gold ore positions from the world seed (vanilla world generation only). */
public final class OreSim {
    public static boolean enabled;
    public static boolean tracers;
    public static String seedText = "";
    public static String status = "";

    private static final int CHUNK_RADIUS = 6;
    private static final int CHUNKS_PER_TICK = 4;
    private static final int LIMIT = 300;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("xrayhub-oresim.txt");

    private static final Map<Long, List<BlockPos>> cache = new HashMap<>();
    private static List<BlockPos> found = List.of();
    private static List<Gold> golds;
    private static ClientLevel lastLevel;
    private static int ticks;

    private record Gold(PlacedFeature feature, int index, int kind) {}

    private OreSim() {}

    public static void init() {
        ModRegistry.register("Ore Sim", "Find gold ore using the world seed", OreSimScreen::new);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("xrayhub", "oresim"), OreSim::render);
        ClientTickEvents.END_CLIENT_TICK.register(OreSim::tick);
        try {
            if (Files.exists(FILE)) seedText = Files.readString(FILE).trim();
        } catch (IOException ignored) {
        }
    }

    public static void setSeed(String text) {
        seedText = text.trim();
        cache.clear();
        found = List.of();
        try {
            Files.writeString(FILE, seedText);
        } catch (IOException ignored) {
        }
    }

    /** Finds each gold feature's position in vanilla's feature order, which decides its random seed. */
    private static List<Gold> loadGolds() {
        HolderLookup.Provider lookup = VanillaRegistries.createLookup();
        var preset = lookup.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                .getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD);
        var biomes = List.copyOf(MultiNoiseBiomeSource.createFromPreset(preset).possibleBiomes());
        var steps = FeatureSorter.buildFeaturesPerStep(
                biomes, b -> b.value().getGenerationSettings().features(), true);
        var step = steps.get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal());
        var features = lookup.lookupOrThrow(Registries.PLACED_FEATURE);

        List<ResourceKey<PlacedFeature>> keys = List.of(
                OrePlacements.ORE_GOLD, OrePlacements.ORE_GOLD_LOWER, OrePlacements.ORE_GOLD_EXTRA);
        List<Gold> out = new ArrayList<>();
        for (int kind = 0; kind < keys.size(); kind++) {
            PlacedFeature f = features.getOrThrow(keys.get(kind)).value();
            out.add(new Gold(f, step.indexMapping().applyAsInt(f), kind));
        }
        return out;
    }

    private static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level != lastLevel) {
            lastLevel = level;
            cache.clear();
            found = List.of();
        }
        if (!enabled || level == null || mc.player == null) return;
        if (level.dimension() != Level.OVERWORLD) {
            status = "Overworld only";
            found = List.of();
            return;
        }
        OptionalLong seed = WorldOptions.parseSeed(seedText);
        if (seed.isEmpty()) {
            status = "Enter the world seed";
            return;
        }
        ticks++;
        // Refresh now and then, since more chunks load and blocks change.
        if (ticks % 600 == 0) cache.clear();

        try {
            if (golds == null) golds = loadGolds();
            ChunkPos center = mc.player.chunkPosition();
            int budget = CHUNKS_PER_TICK;
            for (int r = 0; r <= CHUNK_RADIUS && budget > 0; r++) {
                for (int dx = -r; dx <= r && budget > 0; dx++) {
                    for (int dz = -r; dz <= r && budget > 0; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                        int cx = center.x + dx, cz = center.z + dz;
                        long key = ChunkPos.asLong(cx, cz);
                        if (cache.containsKey(key) || !neighboursLoaded(level, cx, cz)) continue;
                        cache.put(key, simulateChunk(level, seed.getAsLong(), cx, cz));
                        budget--;
                    }
                }
            }
            if (ticks % 10 == 0) collect(mc, level, center);
        } catch (RuntimeException e) {
            status = "Error: " + e.getMessage();
            enabled = false;
            e.printStackTrace();
        }
    }

    private static boolean neighboursLoaded(ClientLevel level, int cx, int cz) {
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++)
                if (!level.getChunkSource().hasChunk(cx + x, cz + z)) return false;
        return true;
    }

    private static void collect(Minecraft mc, ClientLevel level, ChunkPos center) {
        Set<BlockPos> all = new HashSet<>();
        cache.forEach((key, list) -> {
            ChunkPos c = new ChunkPos(key);
            if (Math.abs(c.x - center.x) > CHUNK_RADIUS || Math.abs(c.z - center.z) > CHUNK_RADIUS) return;
            for (BlockPos p : list) if (!level.getBlockState(p).isAir()) all.add(p);
        });
        BlockPos me = mc.player.blockPosition();
        List<BlockPos> sorted = new ArrayList<>(all);
        sorted.sort(Comparator.comparingDouble(p -> p.distSqr(me)));
        status = sorted.size() + " gold ore predicted nearby";
        found = sorted.size() > LIMIT ? new ArrayList<>(sorted.subList(0, LIMIT)) : sorted;
    }

    private static List<BlockPos> simulateChunk(ClientLevel level, long seed, int cx, int cz) {
        List<BlockPos> out = new ArrayList<>();
        int minX = cx << 4, minZ = cz << 4;
        WorldgenRandom random = new WorldgenRandom(new XoroshiroRandomSource(0L));
        long decoration = random.setDecorationSeed(seed, minX, minZ);

        for (Gold gold : golds) {
            random.setFeatureSeed(decoration, gold.index(), GenerationStep.Decoration.UNDERGROUND_ORES.ordinal());
            OreConfiguration config = (OreConfiguration) gold.feature().feature().value().config();
            int count = switch (gold.kind()) {
                case 0 -> 4;
                case 1 -> random.nextInt(2);
                default -> 50;
            };
            for (int n = 0; n < count; n++) {
                int x = minX + random.nextInt(16);
                int z = minZ + random.nextInt(16);
                int y = switch (gold.kind()) {
                    case 0 -> -64 + random.nextInt(49) + random.nextInt(49); // trapezoid -64..32
                    case 1 -> -64 + random.nextInt(17);                      // uniform -64..-48
                    default -> 32 + random.nextInt(225);                     // uniform 32..256
                };
                BlockPos origin = new BlockPos(x, y, z);
                Holder<Biome> biome = level.getBiome(origin);
                boolean badlands = biome.is(Biomes.BADLANDS) || biome.is(Biomes.ERODED_BADLANDS)
                        || biome.is(Biomes.WOODED_BADLANDS);
                if (gold.kind() == 2 && !badlands) continue;
                vein(level, random, config, origin, out);
            }
        }
        return out;
    }

    /** Same maths and same order of random calls as vanilla's OreFeature. */
    private static void vein(ClientLevel level, WorldgenRandom random, OreConfiguration config,
                             BlockPos origin, List<BlockPos> out) {
        int size = config.size;
        float angle = random.nextFloat() * (float) Math.PI;
        float spread = size / 8.0F;
        int margin = Mth.ceil((size / 16.0F * 2.0F + 1.0F) / 2.0F);
        double x1 = origin.getX() + Math.sin(angle) * spread;
        double x2 = origin.getX() - Math.sin(angle) * spread;
        double z1 = origin.getZ() + Math.cos(angle) * spread;
        double z2 = origin.getZ() - Math.cos(angle) * spread;
        double y1 = origin.getY() + random.nextInt(3) - 2;
        double y2 = origin.getY() + random.nextInt(3) - 2;
        int minX = origin.getX() - Mth.ceil(spread) - margin;
        int minY = origin.getY() - 2 - margin;
        int minZ = origin.getZ() - Mth.ceil(spread) - margin;
        int width = 2 * (Mth.ceil(spread) + margin);
        int height = 2 * (2 + margin);

        boolean underground = false;
        for (int x = minX; x <= minX + width && !underground; x++)
            for (int z = minZ; z <= minZ + width && !underground; z++)
                underground = minY <= level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (!underground) return;

        double[] s = new double[size * 4];
        for (int i = 0; i < size; i++) {
            float t = (float) i / size;
            double r = random.nextDouble() * size / 16.0;
            s[i * 4] = Mth.lerp((double) t, x1, x2);
            s[i * 4 + 1] = Mth.lerp((double) t, y1, y2);
            s[i * 4 + 2] = Mth.lerp((double) t, z1, z2);
            s[i * 4 + 3] = ((Mth.sin((float) Math.PI * t) + 1.0F) * r + 1.0) / 2.0;
        }
        // Drop spheres that sit completely inside another one.
        for (int a = 0; a < size - 1; a++) {
            if (s[a * 4 + 3] <= 0) continue;
            for (int b = a + 1; b < size; b++) {
                if (s[b * 4 + 3] <= 0) continue;
                double dx = s[a * 4] - s[b * 4], dy = s[a * 4 + 1] - s[b * 4 + 1];
                double dz = s[a * 4 + 2] - s[b * 4 + 2], dr = s[a * 4 + 3] - s[b * 4 + 3];
                if (dr * dr > dx * dx + dy * dy + dz * dz) {
                    if (dr > 0) s[b * 4 + 3] = -1;
                    else s[a * 4 + 3] = -1;
                }
            }
        }

        BitSet seen = new BitSet(width * height * width);
        for (int i = 0; i < size; i++) {
            double r = s[i * 4 + 3];
            if (r < 0) continue;
            double cx = s[i * 4], cy = s[i * 4 + 1], cz = s[i * 4 + 2];
            int ax = Math.max(Mth.floor(cx - r), minX);
            int ay = Math.max(Mth.floor(cy - r), minY);
            int az = Math.max(Mth.floor(cz - r), minZ);
            int bx = Math.max(Mth.floor(cx + r), ax);
            int by = Math.max(Mth.floor(cy + r), ay);
            int bz = Math.max(Mth.floor(cz + r), az);
            for (int x = ax; x <= bx; x++) {
                double nx = (x + 0.5 - cx) / r;
                if (nx * nx >= 1) continue;
                for (int y = ay; y <= by; y++) {
                    double ny = (y + 0.5 - cy) / r;
                    if (nx * nx + ny * ny >= 1) continue;
                    for (int z = az; z <= bz; z++) {
                        double nz = (z + 0.5 - cz) / r;
                        if (nx * nx + ny * ny + nz * nz >= 1 || level.isOutsideBuildHeight(y)) continue;
                        int bit = x - minX + (y - minY) * width + (z - minZ) * width * height;
                        if (seen.get(bit)) continue;
                        seen.set(bit);
                        BlockPos pos = new BlockPos(x, y, z);
                        if (canPlace(level, random, config, pos)) out.add(pos);
                    }
                }
            }
        }
    }

    private static boolean canPlace(ClientLevel level, WorldgenRandom random, OreConfiguration config, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        // The world is already generated, so treat existing gold as the stone it replaced.
        if (state.is(Blocks.GOLD_ORE)) state = Blocks.STONE.defaultBlockState();
        if (state.is(Blocks.DEEPSLATE_GOLD_ORE)) state = Blocks.DEEPSLATE.defaultBlockState();
        for (OreConfiguration.TargetBlockState target : config.targetStates) {
            if (!target.target.test(state, random)) continue;
            float discard = config.discardChanceOnAirExposure;
            if (discard <= 0) return true;
            if (discard < 1 && random.nextFloat() >= discard) return true;
            for (Direction d : Direction.values())
                if (level.getBlockState(pos.relative(d)).isAir()) return false;
            return true;
        }
        return false;
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!enabled || mc.player == null || mc.screen != null) return;
        float partial = delta.getGameTimeDeltaPartialTick(true);
        Vec3 eye = mc.player.getEyePosition(partial);
        double yaw = Math.toRadians(mc.player.getViewYRot(partial));
        double pitch = Math.toRadians(mc.player.getViewXRot(partial));
        Vec3 forward = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 up = right.cross(forward);
        double midX = g.guiWidth() / 2.0, midY = g.guiHeight() / 2.0;
        double scale = midY / Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);

        for (BlockPos p : found) {
            double[] xs = new double[8], ys = new double[8];
            boolean visible = true;
            for (int i = 0; i < 8 && visible; i++) {
                Vec3 v = new Vec3(p.getX() + (i & 1), p.getY() + ((i >> 1) & 1), p.getZ() + ((i >> 2) & 1))
                        .subtract(eye);
                double depth = v.dot(forward);
                if (depth < 0.1) {
                    visible = false;
                    break;
                }
                xs[i] = midX + v.dot(right) / depth * scale;
                ys[i] = midY - v.dot(up) / depth * scale;
            }
            if (!visible) continue;
            for (int a = 0; a < 8; a++)
                for (int bit = 1; bit <= 4; bit <<= 1)
                    if ((a & bit) == 0) line(g, xs[a], ys[a], xs[a | bit], ys[a | bit], 0xFFFFD700);
            if (tracers) line(g, midX, midY, (xs[0] + xs[7]) / 2, (ys[0] + ys[7]) / 2, 0x99FFD700);
        }
    }

    private static void line(GuiGraphics g, double x1, double y1, double x2, double y2, int color) {
        int length = (int) Math.min(Math.hypot(x2 - x1, y2 - y1), 4000);
        g.pose().pushMatrix();
        g.pose().translate((float) x1, (float) y1);
        g.pose().rotate((float) Math.atan2(y2 - y1, x2 - x1));
        g.fill(0, 0, length, 1, color);
        g.pose().popMatrix();
    }
}
