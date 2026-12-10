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
import net.minecraft.client.render.RenderLayers;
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
    public static boolean blockTracers = true;
    public static boolean storageTracers = true;
    public static int blockColour = 0x45E6FF;
    public static int storageColour = 0xFFB84D;
    public static int tracerThickness = 3; // tenths of a block
    public static int maxDistance = 128;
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
            // Never request/generate a chunk: only inspect chunks the client already has.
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
        if (blockEsp) drawMarks(matrices, out, blockMarks, camera, pulse, blockColour, blockTracers);
        if (storageEsp) drawMarks(matrices, out, storageMarks, camera, pulse, storageColour, storageTracers);
    }

    private static void drawMarks(MatrixStack matrices, VertexConsumer out, List<Mark> marks, Vec3d camera,
                                  float pulse, int customColour, boolean tracers) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        Vec3d eye = mc.player.getCameraPosVec(1.0f);
        double maxSq = (double) maxDistance * maxDistance;
        float half = Math.max(0.01f, tracerThickness / 100.0f);
        int tracerCount = 0;
        for (Mark mark : marks) {
            BlockPos p = mark.pos();
            Vec3d centre = Vec3d.ofCenter(p);
            if (eye.squaredDistanceTo(centre) > maxSq) continue;
            int colour = customColour == 0 ? mark.colour() : customColour;
            Glow.box(matrices, out, (float)(p.getX() - camera.x), (float)(p.getY() - camera.y), (float)(p.getZ() - camera.z),
                    (float)(p.getX() + 1 - camera.x), (float)(p.getY() + 1 - camera.y), (float)(p.getZ() + 1 - camera.z), colour, pulse);
            if (tracers && tracerCount++ < 64) {
                double x0 = eye.x - camera.x, y0 = eye.y - camera.y, z0 = eye.z - camera.z;
                double x1 = centre.x - camera.x, y1 = centre.y - camera.y, z1 = centre.z - camera.z;
                double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
                int steps = Math.max(1, (int) (Math.sqrt(dx * dx + dy * dy + dz * dz) / 2.0));
                for (int step = 0; step <= steps; step++) {
                    float t = step / (float) steps;
                    float cx = (float) (x0 + dx * t), cy = (float) (y0 + dy * t), cz = (float) (z0 + dz * t);
                    Glow.box(matrices, out, cx - half, cy - half, cz - half,
                            cx + half, cy + half, cz + half, colour, pulse * 0.65f);
                }
            }
        }
    }

    private static void clear() {
        queue.clear(); queued.clear(); blockMarks.clear(); storageMarks.clear();
        lastChunkX = Integer.MIN_VALUE; lastChunkZ = Integer.MIN_VALUE; lastRefresh = 0;
    }
}
