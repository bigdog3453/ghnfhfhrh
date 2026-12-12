package bigdog;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.state.property.Properties;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

/** Local-only suspicious underground chunk scanner. It inspects loaded client chunks only. */
public final class SuspectChunkFinder {
    public static boolean on = false;
    public static int belowY = 16;
    public static int threshold = 6;
    public static int radius = 10;
    public static boolean tracers = false;

    private static final int CHUNKS_PER_TICK = 4;
    private static final int MAX_MARKS = 160;
    private static final ArrayDeque<ChunkPos> queue = new ArrayDeque<>();
    private static final Set<Long> queued = new HashSet<>();
    private static final Map<Long, Mark> found = new HashMap<>();
    private static ClientWorld lastWorld;
    private static int lastX = Integer.MIN_VALUE, lastZ = Integer.MIN_VALUE;
    private static long lastScan;

    private record Mark(int score, int rotated, int placed) {}
    private SuspectChunkFinder() {}

    public static void tick(MinecraftClient mc) {
        if (!on || mc.world == null || mc.player == null) { clear(); lastWorld = mc.world; return; }
        ClientWorld world = mc.world;
        if (world != lastWorld) { clear(); lastWorld = world; }
        ChunkPos centre = mc.player.getChunkPos();
        long now = System.currentTimeMillis();
        if (Math.abs(centre.x - lastX) > 2 || Math.abs(centre.z - lastZ) > 2
                || (queue.isEmpty() && now - lastScan > 5000L)) enqueueArea(world, centre, now);
        for (int i = 0; i < CHUNKS_PER_TICK && !queue.isEmpty(); i++) {
            ChunkPos pos = queue.removeFirst(); queued.remove(pos.toLong());
            if (world.isChunkLoaded(pos.x, pos.z)) scan(world.getChunk(pos.x, pos.z));
        }
    }

    private static void enqueueArea(ClientWorld world, ChunkPos centre, long now) {
        queue.clear(); queued.clear();
        found.keySet().removeIf(k -> { ChunkPos p = new ChunkPos(k); return Math.abs(p.x-centre.x)>radius+2 || Math.abs(p.z-centre.z)>radius+2 || !world.isChunkLoaded(p.x,p.z); });
        lastX = centre.x; lastZ = centre.z; lastScan = now;
        for (int dx=-radius; dx<=radius; dx++) for (int dz=-radius; dz<=radius; dz++) {
            if (dx*dx + dz*dz > radius*radius) continue;
            int x=centre.x+dx, z=centre.z+dz;
            if (world.isChunkLoaded(x,z)) { ChunkPos p=new ChunkPos(x,z); if (queued.add(p.toLong())) queue.addLast(p); }
        }
    }

    private static int weight(BlockState s) {
        Block b=s.getBlock();
        if (b == Blocks.SPAWNER || b == Blocks.CHEST || b == Blocks.TRAPPED_CHEST || b == Blocks.BARREL || b == Blocks.ENDER_CHEST) return 6;
        if (b == Blocks.CRAFTING_TABLE || b == Blocks.FURNACE || b == Blocks.BLAST_FURNACE || b == Blocks.SMOKER
                || b == Blocks.ANVIL || b == Blocks.CHIPPED_ANVIL || b == Blocks.DAMAGED_ANVIL
                || b == Blocks.ENCHANTING_TABLE || b == Blocks.BREWING_STAND || b == Blocks.ENDER_CHEST) return 2;
        if (b == Blocks.OBSIDIAN || b == Blocks.CRYING_OBSIDIAN || b == Blocks.RESPAWN_ANCHOR || b == Blocks.BEACON
                || b == Blocks.NETHERITE_BLOCK || b == Blocks.DIAMOND_BLOCK || b == Blocks.GOLD_BLOCK) return 1;
        return 0;
    }

    private static boolean rotatedDeepslate(BlockState s) {
        if (s.getBlock() != Blocks.POLISHED_DEEPSLATE_STAIRS && s.getBlock() != Blocks.DEEPSLATE_BRICK_STAIRS
                && s.getBlock() != Blocks.DEEPSLATE_TILE_STAIRS) return false;
        return s.contains(Properties.HORIZONTAL_FACING) && s.get(Properties.HORIZONTAL_FACING) != Direction.NORTH;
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

    public static void render(MatrixStack matrices, VertexConsumer out, Vec3d camera) {
        if (!on) return;
        for (Map.Entry<Long,Mark> e:found.entrySet()) {
            ChunkPos p=new ChunkPos(e.getKey());
            double x=p.getStartX(), z=p.getStartZ();
            // Restrained wireframe marker: never fills the entire view with a solid polygon.
            // Put the marker at the viewer's height so it is visible from the
            // surface. The old Y=belowY-24 placement put most markers underground.
            float markerY = (float)(camera.y - 1.55);
            Glow.box(matrices,out,(float)(x-camera.x),markerY,(float)(z-camera.z),
                    (float)(x+16-camera.x),markerY+0.06f,(float)(z+16-camera.z),0xFFB45C,0.38f);
            if (tracers) {
                float cx=(float)(x+8-camera.x), cz=(float)(z+8-camera.z);
                Glow.beam(matrices,out,0.0,0.0,0.0,cx,markerY+0.03f-(float)camera.y,cz,
                        0.006f,0xFFB45C,0.20f);
            }
        }
    }
    private static void clear() { queue.clear(); queued.clear(); found.clear(); lastX=Integer.MIN_VALUE; lastZ=Integer.MIN_VALUE; lastScan=0; }
}
