package bigdog;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

/** Incremental, client-loaded-chunk ESP scanner based on YART's EspModule approach. */
public final class EspFeatures {
    public static boolean blockEsp;
    public static boolean storageEsp;
    // YART-style ESP presentation controls.
    public static boolean blockTracers = false;
    public static boolean storageTracers = false;
    public static boolean blockBoxes = true;
    public static boolean storageBoxes = true;
    public static float tracerThickness = 0.008f;
    public static double maxDistance = 128.0;

    public static final String[] COLOR_NAMES = {"Ore/Type", "Cyan", "Purple", "Green", "Gold", "Red", "White"};
    public static final int[] COLOR_VALUES = {0, 0x45E6FF, 0xB45CFF, 0x39E879, 0xFFD34E, 0xFF4D4D, 0xFFFFFF};
    public static int blockColorIndex = 0;
    public static int storageColorIndex = 0;

    private static final int MAX_CHUNKS_PER_TICK = 3;
    private static final int MAX_MARKS_PER_TYPE = 5000;
    private static final int SCAN_RADIUS = 8;
    private static final ArrayDeque<ChunkPos> queue = new ArrayDeque<>();
    private static final Set<Long> queued = new HashSet<>();
    private static final List<Mark> blockMarks = new ArrayList<>();
    private static final List<Mark> storageMarks = new ArrayList<>();
    private static ClientWorld lastWorld;
    private static int lastChunkX = Integer.MIN_VALUE, lastChunkZ = Integer.MIN_VALUE;
    private static long lastRefresh;
    private record Mark(BlockPos pos, int colour) {}

    private EspFeatures() {}

    public static void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null || (!blockEsp && !storageEsp)) {
            clear(); lastWorld = mc.world; return;
        }
        ClientWorld world = mc.world;
        if (world != lastWorld) { clear(); lastWorld = world; }
        ChunkPos centre = mc.player.getChunkPos();
        long now = System.currentTimeMillis();
        if (Math.abs(centre.x - lastChunkX) > 2 || Math.abs(centre.z - lastChunkZ) > 2
                || (queue.isEmpty() && now - lastRefresh > 4000)) {
            enqueueLoadedChunks(world, centre);
            lastChunkX = centre.x; lastChunkZ = centre.z; lastRefresh = now;
        }
        for (int i = 0; i < MAX_CHUNKS_PER_TICK; i++) {
            ChunkPos pos = queue.pollFirst();
            if (pos == null) break;
            queued.remove(pos.toLong());
            if (world.isChunkLoaded(pos.x, pos.z)) scan(world.getChunk(pos.x, pos.z));
        }
    }

    private static void enqueueLoadedChunks(ClientWorld world, ChunkPos centre) {
        queue.clear(); queued.clear(); blockMarks.clear(); storageMarks.clear();
        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                if (dx * dx + dz * dz > SCAN_RADIUS * SCAN_RADIUS) continue;
                int cx = centre.x + dx, cz = centre.z + dz;
                if (!world.isChunkLoaded(cx, cz)) continue;
                ChunkPos pos = new ChunkPos(cx, cz);
                if (queued.add(pos.toLong())) queue.addLast(pos);
            }
        }
    }

    private static boolean isOre(BlockState s) {
        return s.isOf(Blocks.DIAMOND_ORE) || s.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)
                || s.isOf(Blocks.EMERALD_ORE) || s.isOf(Blocks.DEEPSLATE_EMERALD_ORE)
                || s.isOf(Blocks.ANCIENT_DEBRIS) || s.isOf(Blocks.GOLD_ORE) || s.isOf(Blocks.DEEPSLATE_GOLD_ORE)
                || s.isOf(Blocks.IRON_ORE) || s.isOf(Blocks.DEEPSLATE_IRON_ORE)
                || s.isOf(Blocks.COPPER_ORE) || s.isOf(Blocks.DEEPSLATE_COPPER_ORE)
                || s.isOf(Blocks.LAPIS_ORE) || s.isOf(Blocks.DEEPSLATE_LAPIS_ORE)
                || s.isOf(Blocks.REDSTONE_ORE) || s.isOf(Blocks.DEEPSLATE_REDSTONE_ORE);
    }

    private static int oreColour(BlockState s) {
        if (s.isOf(Blocks.DIAMOND_ORE) || s.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)) return 0x45E6FF;
        if (s.isOf(Blocks.EMERALD_ORE) || s.isOf(Blocks.DEEPSLATE_EMERALD_ORE)) return 0x39E879;
        if (s.isOf(Blocks.ANCIENT_DEBRIS)) return 0xD87545;
        if (s.isOf(Blocks.GOLD_ORE) || s.isOf(Blocks.DEEPSLATE_GOLD_ORE)) return 0xFFD34E;
        if (s.isOf(Blocks.IRON_ORE) || s.isOf(Blocks.DEEPSLATE_IRON_ORE)) return 0xD7B5A0;
        if (s.isOf(Blocks.COPPER_ORE) || s.isOf(Blocks.DEEPSLATE_COPPER_ORE)) return 0xE58B55;
        if (s.isOf(Blocks.LAPIS_ORE) || s.isOf(Blocks.DEEPSLATE_LAPIS_ORE)) return 0x477CFF;
        return 0xFF5555;
    }

    private static boolean isStorage(BlockState s) {
        return s.isOf(Blocks.CHEST) || s.isOf(Blocks.TRAPPED_CHEST) || s.isOf(Blocks.BARREL)
                || s.isOf(Blocks.ENDER_CHEST) || s.isOf(Blocks.HOPPER)
                || s.getBlock() instanceof ShulkerBoxBlock;
    }

    private static int storageColour(BlockState s) {
        if (s.isOf(Blocks.TRAPPED_CHEST)) return 0xFF5656;
        if (s.isOf(Blocks.ENDER_CHEST)) return 0xB45CFF;
        if (s.isOf(Blocks.HOPPER)) return 0xA7A7A7;
        return 0xFFB84D;
    }

    private static void scan(WorldChunk chunk) {
        ChunkSection[] sections = chunk.getSectionArray();
        int bottomY = chunk.getBottomY();
        int startX = chunk.getPos().getStartX(), startZ = chunk.getPos().getStartZ();
        for (int si = 0; si < sections.length; si++) {
            ChunkSection section = sections[si];
            if (section == null || section.isEmpty()) continue;
            int baseY = bottomY + si * 16;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                BlockState state = section.getBlockState(x, y, z);
                BlockPos pos = new BlockPos(startX + x, baseY + y, startZ + z);
                if (blockEsp && blockMarks.size() < MAX_MARKS_PER_TYPE && isOre(state))
                    blockMarks.add(new Mark(pos, oreColour(state)));
                if (storageEsp && storageMarks.size() < MAX_MARKS_PER_TYPE && isStorage(state))
                    storageMarks.add(new Mark(pos, storageColour(state)));
            }
        }
    }

    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camera) {
        if ((!blockEsp || blockMarks.isEmpty()) && (!storageEsp || storageMarks.isEmpty())) return;
        VertexConsumer out = consumers.getBuffer(Glow.layer());
        float pulse = 0.82f + 0.18f * (float)Math.sin(System.currentTimeMillis() / 300.0);
        MinecraftClient mc = MinecraftClient.getInstance();
        Vec3d start = mc.player == null ? camera : mc.player.getEyePos().add(mc.player.getRotationVector().multiply(0.12));
        if (blockEsp) drawMarks(matrices, out, blockMarks, camera, start, pulse, blockBoxes, blockTracers, COLOR_VALUES[blockColorIndex]);
        if (storageEsp) drawMarks(matrices, out, storageMarks, camera, start, pulse, storageBoxes, storageTracers, COLOR_VALUES[storageColorIndex]);
    }

    private static void drawMarks(MatrixStack matrices, VertexConsumer out, List<Mark> marks, Vec3d camera,
                                  Vec3d tracerStart, float pulse, boolean boxes, boolean tracers, int tint) {
        double maxSq = maxDistance * maxDistance;
        for (Mark mark : marks) {
            BlockPos p = mark.pos();
            double cx = p.getX() + 0.5, cy = p.getY() + 0.5, cz = p.getZ() + 0.5;
            double dx = cx - tracerStart.x, dy = cy - tracerStart.y, dz = cz - tracerStart.z;
            if (dx * dx + dy * dy + dz * dz > maxSq) continue;
            int colour = tint == 0 ? mark.colour() : tint;
            if (boxes) {
                // Draw only a thin wireframe. The old solid cuboid bars were
                // additive-blended on the lightning layer and could overlap into
                // huge, nearly-white polygons when the camera was close to a block.
                Glow.outline(matrices, out, (float)(p.getX() - camera.x),
                        (float)(p.getY() - camera.y), (float)(p.getZ() - camera.z), colour, pulse);
            }
            // Tracers converge at the crosshair and obscure nearby blocks when
            // thousands are drawn. Keep them opt-in, skip close targets, and use
            // a very thin low-alpha beam when enabled.
            if (tracers && dx * dx + dy * dy + dz * dz >= 36.0) {
                Glow.beam(matrices, out, tracerStart.x - camera.x, tracerStart.y - camera.y, tracerStart.z - camera.z,
                        cx - camera.x, cy - camera.y, cz - camera.z, Math.min(tracerThickness, 0.008f), colour, 0.24f);
            }
        }
    }

    private static void clear() {
        queue.clear(); queued.clear(); blockMarks.clear(); storageMarks.clear();
        lastChunkX = Integer.MIN_VALUE; lastChunkZ = Integer.MIN_VALUE; lastRefresh = 0;
    }
}
