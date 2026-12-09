package bigdog;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

/** Client-side ESP for blocks and storage in chunks already loaded by Minecraft. */
public final class EspFeatures {
    public static boolean blockEsp;
    public static boolean storageEsp;
    private static final int MAX_CHUNKS_PER_TICK = 4;
    private static final int MAX_MARKS = 6000;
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
                || (queue.isEmpty() && now - lastRefresh > 1800)) {
            enqueueLoadedChunks(mc, centre);
            lastChunkX = centre.x; lastChunkZ = centre.z; lastRefresh = now;
        }
        for (int i = 0; i < MAX_CHUNKS_PER_TICK; i++) {
            ChunkPos pos = queue.pollFirst(); if (pos == null) break;
            queued.remove(pos.toLong());
            if (world.isChunkLoaded(pos.x, pos.z)) scan(world.getChunk(pos.x, pos.z));
        }
    }

    private static void enqueueLoadedChunks(MinecraftClient mc, ChunkPos centre) {
        int radius = Math.max(2, mc.options.getViewDistance().getValue());
        queue.clear(); queued.clear(); blockMarks.clear(); storageMarks.clear();
        ClientWorld world = mc.world;
        for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            int cx = centre.x + dx, cz = centre.z + dz;
            if (!world.isChunkLoaded(cx, cz)) continue;
            ChunkPos pos = new ChunkPos(cx, cz);
            if (queued.add(pos.toLong())) queue.addLast(pos);
        }
    }

    private static boolean isEspBlock(BlockState s) {
        return s.isOf(Blocks.DIAMOND_ORE) || s.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)
                || s.isOf(Blocks.EMERALD_ORE) || s.isOf(Blocks.DEEPSLATE_EMERALD_ORE)
                || s.isOf(Blocks.ANCIENT_DEBRIS) || s.isOf(Blocks.GOLD_ORE) || s.isOf(Blocks.DEEPSLATE_GOLD_ORE)
                || s.isOf(Blocks.IRON_ORE) || s.isOf(Blocks.DEEPSLATE_IRON_ORE)
                || s.isOf(Blocks.COPPER_ORE) || s.isOf(Blocks.DEEPSLATE_COPPER_ORE)
                || s.isOf(Blocks.LAPIS_ORE) || s.isOf(Blocks.DEEPSLATE_LAPIS_ORE)
                || s.isOf(Blocks.REDSTONE_ORE) || s.isOf(Blocks.DEEPSLATE_REDSTONE_ORE);
    }
    private static int blockColour(BlockState s) {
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
                || s.isOf(Blocks.SHULKER_BOX) || s.isOf(Blocks.WHITE_SHULKER_BOX) || s.isOf(Blocks.ORANGE_SHULKER_BOX)
                || s.isOf(Blocks.MAGENTA_SHULKER_BOX) || s.isOf(Blocks.LIGHT_BLUE_SHULKER_BOX)
                || s.isOf(Blocks.YELLOW_SHULKER_BOX) || s.isOf(Blocks.LIME_SHULKER_BOX) || s.isOf(Blocks.PINK_SHULKER_BOX)
                || s.isOf(Blocks.GRAY_SHULKER_BOX) || s.isOf(Blocks.LIGHT_GRAY_SHULKER_BOX) || s.isOf(Blocks.CYAN_SHULKER_BOX)
                || s.isOf(Blocks.PURPLE_SHULKER_BOX) || s.isOf(Blocks.BLUE_SHULKER_BOX) || s.isOf(Blocks.BROWN_SHULKER_BOX)
                || s.isOf(Blocks.GREEN_SHULKER_BOX) || s.isOf(Blocks.RED_SHULKER_BOX) || s.isOf(Blocks.BLACK_SHULKER_BOX);
    }
    private static void scan(WorldChunk chunk) {
        if (blockEsp) {
            ChunkSection[] sections = chunk.getSectionArray(); int bottomY = chunk.getBottomY();
            for (int si = 0; si < sections.length; si++) {
                ChunkSection section = sections[si];
                if (section == null || section.isEmpty() || !section.hasAny(EspFeatures::isEspBlock)) continue;
                int baseY = bottomY + si * 16;
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    BlockState state = section.getBlockState(x, y, z);
                    if (isEspBlock(state) && blockMarks.size() < MAX_MARKS)
                        blockMarks.add(new Mark(new BlockPos(chunk.getPos().getStartX()+x, baseY+y, chunk.getPos().getStartZ()+z), blockColour(state)));
                }
            }
        }
        if (storageEsp) for (BlockEntity entity : chunk.getBlockEntities().values()) {
            if (entity != null && isStorage(entity.getCachedState()) && storageMarks.size() < MAX_MARKS)
                storageMarks.add(new Mark(entity.getPos().toImmutable(), entity.getCachedState().isOf(Blocks.TRAPPED_CHEST) ? 0xFF5656 : 0xB45CFF));
        }
    }
    public static void render(MatrixStack matrices, VertexConsumer out, Vec3d camera) {
        float pulse = 0.82f + 0.18f * (float)Math.sin(System.currentTimeMillis()/300.0);
        if (blockEsp) for (Mark m : blockMarks) draw(matrices, out, m, camera, pulse);
        if (storageEsp) for (Mark m : storageMarks) draw(matrices, out, m, camera, pulse);
    }
    private static void draw(MatrixStack matrices, VertexConsumer out, Mark mark, Vec3d camera, float pulse) {
        BlockPos p = mark.pos();
        Glow.box(matrices, out, (float)(p.getX()-camera.x), (float)(p.getY()-camera.y), (float)(p.getZ()-camera.z),
                (float)(p.getX()+1-camera.x), (float)(p.getY()+1-camera.y), (float)(p.getZ()+1-camera.z), mark.colour(), pulse);
    }
    private static void clear() {
        queue.clear(); queued.clear(); blockMarks.clear(); storageMarks.clear();
        lastChunkX = Integer.MIN_VALUE; lastChunkZ = Integer.MIN_VALUE; lastRefresh = 0;
    }
}
