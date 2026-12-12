package bigdog;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.state.property.Properties;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import org.joml.Vector4f;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

/** Local-only suspicious underground chunk scanner. It inspects loaded client chunks only. */
public final class SuspectChunkFinder {
    public static boolean on = false;
    public static int belowY = 4; // exclusive upper bound: scans Y=3 down to the world's bottom/bedrock
    public static int threshold = 8;
    /** Extra scan radius; YART also scans at least render distance + 2. */
    public static int radius = 10;
    public static boolean tracers = true;

    // Match YART throughput so a full initial scan completes promptly without stalling frames.
    private static final int CHUNKS_PER_TICK = 6;
    private static final int MAX_MARKS = 512;
    private static final ArrayDeque<ChunkPos> queue = new ArrayDeque<>();
    private static final Set<Long> queued = new HashSet<>();
    private static final Map<Long, Mark> found = new HashMap<>();
    private static ClientWorld lastWorld;
    private static int lastX = Integer.MIN_VALUE, lastZ = Integer.MIN_VALUE;
    private static long lastScan;
    private static int lastBelowY = Integer.MIN_VALUE, lastThreshold = Integer.MIN_VALUE;

    private record Mark(int score, int rotated, int placed) {}
    private SuspectChunkFinder() {}

    public static void tick(MinecraftClient mc) {
        if (!on || mc.world == null || mc.player == null) { clear(); lastWorld = mc.world; return; }
        ClientWorld world = mc.world;
        if (world != lastWorld) { clear(); lastWorld = world; }
        ChunkPos centre = mc.player.getChunkPos();
        long now = System.currentTimeMillis();
        if (belowY != lastBelowY || threshold != lastThreshold) {
            found.clear();
            queue.clear();
            queued.clear();
            lastX = Integer.MIN_VALUE;
            lastBelowY = belowY;
            lastThreshold = threshold;
        }
        int viewRadius = Math.max(radius, mc.options.getViewDistance().getValue() + 2);
        if (Math.abs(centre.x - lastX) > 2 || Math.abs(centre.z - lastZ) > 2
                || (queue.isEmpty() && now - lastScan > 5000L)) enqueueArea(world, centre, now, viewRadius);
        for (int i = 0; i < CHUNKS_PER_TICK && !queue.isEmpty(); i++) {
            ChunkPos pos = queue.removeFirst(); queued.remove(pos.toLong());
            if (world.isChunkLoaded(pos.x, pos.z)) scan(world.getChunk(pos.x, pos.z));
        }
    }

    private static void enqueueArea(ClientWorld world, ChunkPos centre, long now, int scanRadius) {
        queue.clear(); queued.clear();
        found.keySet().removeIf(k -> { ChunkPos p = new ChunkPos(k); return Math.abs(p.x-centre.x)>scanRadius+2 || Math.abs(p.z-centre.z)>scanRadius+2 || !world.isChunkLoaded(p.x,p.z); });
        lastX = centre.x; lastZ = centre.z; lastScan = now;
        // YART scans a square radius, not a circular radius.
        for (int dx=-scanRadius; dx<=scanRadius; dx++) for (int dz=-scanRadius; dz<=scanRadius; dz++) {
            int x=centre.x+dx, z=centre.z+dz;
            if (world.isChunkLoaded(x,z)) { ChunkPos p=new ChunkPos(x,z); if (queued.add(p.toLong())) queue.addLast(p); }
        }
    }

    /**
     * YART's scoring gives block-entity blocks the strongest weight, furnace-family
     * blocks a smaller weight, and then adds its hand-picked utility/build blocks.
     */
    private static int weight(BlockState s) {
        Block b = s.getBlock();
        if (b instanceof ShulkerBoxBlock) return 6;
        if (b instanceof AbstractFurnaceBlock) return 2;

        if (b == Blocks.CHEST || b == Blocks.TRAPPED_CHEST || b == Blocks.ENDER_CHEST
                || b == Blocks.OBSIDIAN || b == Blocks.CRYING_OBSIDIAN || b == Blocks.RESPAWN_ANCHOR
                || b == Blocks.BEACON) return 5;
        if (b == Blocks.DIAMOND_BLOCK || b == Blocks.EMERALD_BLOCK) return 4;
        if (b == Blocks.CRAFTING_TABLE || b == Blocks.ANVIL || b == Blocks.CHIPPED_ANVIL
                || b == Blocks.DAMAGED_ANVIL || b == Blocks.ENCHANTING_TABLE) return 3;
        if (b == Blocks.PISTON || b == Blocks.STICKY_PISTON || b == Blocks.DISPENSER
                || b == Blocks.DROPPER || b == Blocks.HOPPER || b == Blocks.REDSTONE_BLOCK
                || b == Blocks.REPEATER || b == Blocks.COMPARATOR || b == Blocks.LEVER
                || b == Blocks.IRON_DOOR || b == Blocks.IRON_TRAPDOOR || b == Blocks.IRON_BARS
                || b == Blocks.IRON_CHAIN || b == Blocks.LANTERN || b == Blocks.SOUL_LANTERN
                || b == Blocks.LOOM || b == Blocks.BARREL || b == Blocks.SMOKER
                || b == Blocks.BLAST_FURNACE || b == Blocks.CARTOGRAPHY_TABLE
                || b == Blocks.FLETCHING_TABLE || b == Blocks.GRINDSTONE
                || b == Blocks.LECTERN || b == Blocks.SMITHING_TABLE || b == Blocks.STONECUTTER) return 2;
        if (b == Blocks.TORCH || b == Blocks.WALL_TORCH || b == Blocks.REDSTONE_TORCH
                || b == Blocks.REDSTONE_WALL_TORCH || b == Blocks.SOUL_TORCH
                || b == Blocks.SOUL_WALL_TORCH || b == Blocks.CAMPFIRE || b == Blocks.SOUL_CAMPFIRE
                || b == Blocks.LADDER || b == Blocks.SCAFFOLDING || b == Blocks.TRIPWIRE_HOOK
                || b == Blocks.TRIPWIRE || b == Blocks.OAK_SIGN || b == Blocks.SPRUCE_SIGN
                || b == Blocks.BIRCH_SIGN || b == Blocks.JUNGLE_SIGN || b == Blocks.ACACIA_SIGN
                || b == Blocks.DARK_OAK_SIGN || b == Blocks.MANGROVE_SIGN || b == Blocks.CHERRY_SIGN
                || b == Blocks.BAMBOO_SIGN || b == Blocks.CRIMSON_SIGN || b == Blocks.WARPED_SIGN) return 1;
        return 0;
    }

    // YART's distinctive signal is DEEPSLATE placed on a horizontal axis,
    // not merely a rotated polished/deepslate-brick stair.
    private static boolean rotatedDeepslate(BlockState s) {
        return s.getBlock() == Blocks.DEEPSLATE
                && s.contains(Properties.AXIS)
                && s.get(Properties.AXIS) != Axis.Y;
    }

    private static boolean counts(BlockState s) {
        return rotatedDeepslate(s) || weight(s) > 0;
    }

    private static void scan(WorldChunk chunk) {
        int rotated=0, placed=0, bottom=chunk.getBottomY();
        ChunkSection[] sections=chunk.getSectionArray();
        for (int si=0; si<sections.length; si++) {
            int sectionY=bottom+si*16;
            if (sectionY >= belowY) continue;
            ChunkSection section=sections[si];
            if (section==null || section.isEmpty()) continue;
            for (int y=0; y<16 && sectionY+y<belowY; y++) for (int z=0; z<16; z++) for (int x=0; x<16; x++) {
                BlockState s=section.getBlockState(x,y,z);
                if (rotatedDeepslate(s)) rotated++;
                else placed += weight(s);
            }
        }
        int score=Math.min(rotated,40)+placed;
        long key=chunk.getPos().toLong();
        if (score >= threshold) {
            Mark old=found.put(key,new Mark(score,rotated,placed));
            if (old==null) {
                MinecraftClient mc=MinecraftClient.getInstance();
                if (mc.player!=null) mc.player.sendMessage(Text.literal("[BigDog] Suspected underground chunk at "
                        +(chunk.getPos().getStartX()+8)+", "+(chunk.getPos().getStartZ()+8)+" (score "+score+")"), false);
            }
            while(found.size()>MAX_MARKS) found.remove(found.keySet().iterator().next());
        } else found.remove(key);
    }

    public static String status() {
        if (!on) return "";
        return "YART Chunk Finder: "+(queue.isEmpty()?"scanned":"scanning")+" | marked: "+found.size()+" | queued: "+queue.size();
    }

    public static void render(MatrixStack matrices, VertexConsumer markerOut, Vec3d camera) {
        if (!on) return;
        for (Map.Entry<Long,Mark> e:found.entrySet()) {
            ChunkPos p=new ChunkPos(e.getKey());
            double x=p.getStartX(), z=p.getStartZ();
            // Use the same marker render layer as the other chunk markers.
            // This pass is intended to remain visible when terrain is in front.
            float markerY = (float) (3.15 - camera.y);
            Glow.box(matrices, markerOut,
                    (float) (x-camera.x), markerY, (float) (z-camera.z),
                    (float) (x+16-camera.x), markerY+0.18f, (float) (z+16-camera.z),
                    0xFFB45C, 0.95f);
            if (tracers) {
                float cx=(float)(x+8-camera.x), cz=(float)(z+8-camera.z);
                float top=1.5f;
                Glow.box(matrices, markerOut, cx-0.045f, markerY, cz-0.045f,
                        cx+0.045f, top, cz+0.045f, 0xFFB45C, 0.85f);
            }
        }
    }
    /** Draws chunk boundaries in HUD space, independent of terrain depth. */
    public static void renderHud(DrawContext ctx) {
        if (!on || found.isEmpty() || !WorldProjection.ready()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        Window window = mc.getWindow();
        int screenW = window.getWidth(), screenH = window.getHeight();
        float guiScale = (float) window.getScaleFactor();
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1.0f / guiScale, 1.0f / guiScale);
        try {
            for (Map.Entry<Long, Mark> entry : found.entrySet()) {
                ChunkPos chunk = new ChunkPos(entry.getKey());
                double x = chunk.getStartX(), z = chunk.getStartZ(), y = 3.15;
                Vector4f[] p = new Vector4f[] {
                    WorldProjection.toClip(x, y, z, new Vector4f()),
                    WorldProjection.toClip(x + 16, y, z, new Vector4f()),
                    WorldProjection.toClip(x + 16, y, z + 16, new Vector4f()),
                    WorldProjection.toClip(x, y, z + 16, new Vector4f())
                };
                for (int i = 0; i < 4; i++) {
                    Vector4f a = p[i], b = p[(i + 1) & 3];
                    drawOutlineLine(ctx, a, b, screenW, screenH, 2.0f, 0xFFFFB45C);
                }
            }
        } finally {
            ctx.getMatrices().popMatrix();
        }
    }

    private static void drawOutlineLine(DrawContext ctx, Vector4f aIn, Vector4f bIn,
                                        int screenW, int screenH, float width, int colour) {
        Vector4f a = new Vector4f(aIn), b = new Vector4f(bIn);
        if (a.w < 0.05f && b.w < 0.05f) return;
        if (a.w < 0.05f) a.lerp(b, (0.05f - a.w) / (b.w - a.w));
        else if (b.w < 0.05f) b.lerp(a, (0.05f - b.w) / (a.w - b.w));
        float x0 = (a.x / a.w * 0.5f + 0.5f) * screenW;
        float y0 = (0.5f - a.y / a.w * 0.5f) * screenH;
        float x1 = (b.x / b.w * 0.5f + 0.5f) * screenW;
        float y1 = (0.5f - b.y / b.w * 0.5f) * screenH;
        float dx = x1 - x0, dy = y1 - y0;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.5f || x0 < -screenW || x0 > screenW * 2f
                || y0 < -screenH || y0 > screenH * 2f) return;
        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x0, y0);
        matrices.rotate((float) Math.atan2(dy, dx));
        ctx.fill(0, (int) (-width / 2f), (int) Math.ceil(length),
                (int) Math.ceil(width / 2f), colour);
        matrices.popMatrix();
    }

    private static void clear() { queue.clear(); queued.clear(); found.clear(); lastX=Integer.MIN_VALUE; lastZ=Integer.MIN_VALUE; lastScan=0; }
}
