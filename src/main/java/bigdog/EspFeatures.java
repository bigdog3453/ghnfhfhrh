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
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import org.joml.Vector4f;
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
    public static boolean spawnerEsp;
    // YART-style ESP presentation controls.
    public static boolean blockTracers = true;
    public static boolean storageTracers = true;
    public static boolean blockBoxes = true;
    public static boolean storageBoxes = true;
    public static float tracerThickness = 0.035f;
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
    private static final List<Mark> spawnerMarks = new ArrayList<>();
    private static ClientWorld lastWorld;
    private static int lastChunkX = Integer.MIN_VALUE, lastChunkZ = Integer.MIN_VALUE;
    private static long lastRefresh;
    private record Mark(BlockPos pos, int colour) {}

    private EspFeatures() {}

    public static void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null || (!blockEsp && !storageEsp && !spawnerEsp)) {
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
        // Keep the last completed scan visible while the next batch is scanned.
        // Each chunk is replaced atomically inside scan(), so marks never blink out.
        queue.clear(); queued.clear();
        blockMarks.removeIf(mark -> {
            int dx = (mark.pos().getX() >> 4) - centre.x;
            int dz = (mark.pos().getZ() >> 4) - centre.z;
            return dx * dx + dz * dz > SCAN_RADIUS * SCAN_RADIUS;
        });
        storageMarks.removeIf(mark -> {
            int dx = (mark.pos().getX() >> 4) - centre.x;
            int dz = (mark.pos().getZ() >> 4) - centre.z;
            return dx * dx + dz * dz > SCAN_RADIUS * SCAN_RADIUS;
        });
        spawnerMarks.removeIf(mark -> {
            int dx = (mark.pos().getX() >> 4) - centre.x;
            int dz = (mark.pos().getZ() >> 4) - centre.z;
            return dx * dx + dz * dz > SCAN_RADIUS * SCAN_RADIUS;
        });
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
        // Replace only this chunk's cached marks; do not clear the entire ESP list.
        int chunkX = chunk.getPos().x;
        int chunkZ = chunk.getPos().z;
        blockMarks.removeIf(mark -> (mark.pos().getX() >> 4) == chunkX && (mark.pos().getZ() >> 4) == chunkZ);
        storageMarks.removeIf(mark -> (mark.pos().getX() >> 4) == chunkX && (mark.pos().getZ() >> 4) == chunkZ);
        spawnerMarks.removeIf(mark -> (mark.pos().getX() >> 4) == chunkX && (mark.pos().getZ() >> 4) == chunkZ);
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
                if (spawnerEsp && spawnerMarks.size() < MAX_MARKS_PER_TYPE && state.isOf(Blocks.SPAWNER))
                    spawnerMarks.add(new Mark(pos, 0xFF3030));
            }
        }
    }

    private static final int[][] EDGES = {{0,1},{2,3},{4,5},{6,7},{0,2},{1,3},{4,6},{5,7},{0,4},{1,5},{2,6},{3,7}};
    private static final Vector4f[] CLIP = new Vector4f[8];
    static { for (int i = 0; i < CLIP.length; i++) CLIP[i] = new Vector4f(); }

    /** Screen-space ESP pass: intentionally independent of world depth, so walls cannot hide it. */
    public static void renderHud(DrawContext ctx) {
        if ((!blockEsp || blockMarks.isEmpty()) && (!storageEsp || storageMarks.isEmpty())
                && (!spawnerEsp || spawnerMarks.isEmpty())) return;
        if (!WorldProjection.ready()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        Window window = mc.getWindow();
        int screenW = window.getWidth(), screenH = window.getHeight();
        double guiScale = window.getScaleFactor();
        Vec3d cam = WorldProjection.cameraPos();
        Vec3d forward = WorldProjection.forward();
        Vec3d tracerStart = cam.add(forward.multiply(0.85));
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale((float)(1.0 / guiScale), (float)(1.0 / guiScale));
        try {
            if (blockEsp) drawHudMarks(ctx, blockMarks, screenW, screenH, tracerStart, blockBoxes, blockTracers, COLOR_VALUES[blockColorIndex]);
            if (storageEsp) drawHudMarks(ctx, storageMarks, screenW, screenH, tracerStart, storageBoxes, storageTracers, COLOR_VALUES[storageColorIndex]);
            if (spawnerEsp) drawHudMarks(ctx, spawnerMarks, screenW, screenH, tracerStart, true, true, 0xFF3030);
        } finally {
            ctx.getMatrices().popMatrix();
        }
    }

    private static void drawHudMarks(DrawContext ctx, List<Mark> marks, int screenW, int screenH,
                                     Vec3d tracerStart, boolean boxes, boolean tracers, int tint) {
        double maxSq = maxDistance * maxDistance;
        for (Mark mark : marks) {
            BlockPos p = mark.pos();
            double cx = p.getX() + 0.5, cy = p.getY() + 0.5, cz = p.getZ() + 0.5;
            Vec3d cam = WorldProjection.cameraPos();
            double dx = cx-cam.x, dy = cy-cam.y, dz = cz-cam.z;
            if (dx*dx + dy*dy + dz*dz > maxSq) continue;
            int rgb = tint == 0 ? mark.colour() : tint;
            int colour = 0xF0000000 | (rgb & 0xFFFFFF);
            if (boxes) {
                boolean valid = true;
                for (int i = 0; i < 8; i++) {
                    double x = (i & 1) == 0 ? p.getX() : p.getX()+1.0;
                    double y = (i & 2) == 0 ? p.getY() : p.getY()+1.0;
                    double z = (i & 4) == 0 ? p.getZ() : p.getZ()+1.0;
                    WorldProjection.toClip(x, y, z, CLIP[i]);
                    if (CLIP[i].w < 0.05f) valid = false;
                }
                if (valid) for (int[] edge : EDGES) {
                    drawProjectedLine(ctx, CLIP[edge[0]], CLIP[edge[1]], screenW, screenH, 1.35f, colour);
                }
            }
            if (tracers) {
                Vector4f a = WorldProjection.toClip(tracerStart.x, tracerStart.y, tracerStart.z, new Vector4f());
                Vector4f b = WorldProjection.toClip(cx, cy, cz, new Vector4f());
                drawProjectedLine(ctx, a, b, screenW, screenH, Math.max(1f, tracerThickness * 35f), colour);
            }
        }
    }

    private static void drawProjectedLine(DrawContext ctx, Vector4f aIn, Vector4f bIn,
                                          int screenW, int screenH, float width, int colour) {
        Vector4f a = new Vector4f(aIn), b = new Vector4f(bIn);
        if (a.w < 0.05f && b.w < 0.05f) return;
        if (a.w < 0.05f) a.lerp(b, (0.05f-a.w)/(b.w-a.w));
        else if (b.w < 0.05f) b.lerp(a, (0.05f-b.w)/(a.w-b.w));
        float x0 = (a.x/a.w*0.5f+0.5f)*screenW;
        float y0 = (0.5f-a.y/a.w*0.5f)*screenH;
        float x1 = (b.x/b.w*0.5f+0.5f)*screenW;
        float y1 = (0.5f-b.y/b.w*0.5f)*screenH;
        float dx = x1-x0, dy = y1-y0;
        float len = (float)Math.sqrt(dx*dx+dy*dy);
        if (len < 0.5f || x0 < -screenW || x0 > screenW*2f || y0 < -screenH || y0 > screenH*2f) return;
        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x0, y0);
        matrices.rotate((float)Math.atan2(dy, dx));
        ctx.fill(0, (int)(-width/2f), (int)Math.ceil(len), (int)Math.ceil(width/2f), colour);
        matrices.popMatrix();
    }

    public static boolean hasSpawner() { return spawnerEsp && !spawnerMarks.isEmpty(); }

    private static void clear() {
        queue.clear(); queued.clear(); blockMarks.clear(); storageMarks.clear(); spawnerMarks.clear();
        lastChunkX = Integer.MIN_VALUE; lastChunkZ = Integer.MIN_VALUE; lastRefresh = 0;
    }
}
