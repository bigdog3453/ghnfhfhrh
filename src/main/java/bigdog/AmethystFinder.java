package bigdog;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

/** Independent amethyst-geode chunk scanner for BigDogVisuals. */
public final class AmethystFinder {
    public static boolean on;
    public static int radius = 8;
    public static int minimumBlocks = 2;
    public static boolean pillars = true;
    public static int pillarHeight = 320;
    public static boolean notifications = true;
    private static final int CHUNKS_PER_TICK = 4;
    private static final int MIN_Y = -64;
    private static final int MAX_Y = 40;
    private static final ArrayDeque<ChunkPos> queue = new ArrayDeque<>();
    private static final Set<Long> queued = new HashSet<>();
    private static final List<ChunkPos> found = new ArrayList<>();
    private static final Set<Long> known = new HashSet<>();
    private static ClientWorld lastWorld;
    private static int lastCentreX = Integer.MIN_VALUE, lastCentreZ = Integer.MIN_VALUE;

    private AmethystFinder() {}

    public static void tick(MinecraftClient mc) {
        if (!on || mc.world == null || mc.player == null) { reset(); lastWorld = mc.world; return; }
        ClientWorld world = mc.world;
        if (world != lastWorld) { reset(); lastWorld = world; }
        ChunkPos centre = mc.player.getChunkPos();
        if (Math.abs(centre.x - lastCentreX) > 2 || Math.abs(centre.z - lastCentreZ) > 2 || queue.isEmpty()) {
            enqueue(world, centre);
            lastCentreX = centre.x; lastCentreZ = centre.z;
        }
        for (int i = 0; i < CHUNKS_PER_TICK; i++) {
            ChunkPos pos = queue.pollFirst();
            if (pos == null) break;
            queued.remove(pos.toLong());
            if (world.isChunkLoaded(pos.x, pos.z)) scan(world.getChunk(pos.x, pos.z));
        }
    }

    private static void enqueue(ClientWorld world, ChunkPos centre) {
        int r = Math.max(1, Math.min(32, radius));
        queue.clear(); queued.clear();
        found.removeIf(p -> Math.abs(p.x - centre.x) > r + 6 || Math.abs(p.z - centre.z) > r + 6 || !world.isChunkLoaded(p.x, p.z));
        known.clear(); for (ChunkPos p : found) known.add(p.toLong());
        List<ChunkPos> next = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (dx * dx + dz * dz <= r * r) next.add(new ChunkPos(centre.x + dx, centre.z + dz));
        }
        next.sort((a,b) -> Integer.compare((a.x-centre.x)*(a.x-centre.x)+(a.z-centre.z)*(a.z-centre.z), (b.x-centre.x)*(b.x-centre.x)+(b.z-centre.z)*(b.z-centre.z)));
        for (ChunkPos p : next) if (world.isChunkLoaded(p.x, p.z) && queued.add(p.toLong())) queue.addLast(p);
    }

    private static boolean isAmethyst(net.minecraft.block.BlockState state) {
        return state.isOf(Blocks.AMETHYST_BLOCK) || state.isOf(Blocks.BUDDING_AMETHYST);
    }

    private static void scan(WorldChunk chunk) {
        int count = 0;
        ChunkSection[] sections = chunk.getSectionArray();
        int bottomY = chunk.getBottomY();
        for (int si = 0; si < sections.length; si++) {
            ChunkSection section = sections[si];
            if (section == null || section.isEmpty() || !section.hasAny(AmethystFinder::isAmethyst)) continue;
            int sectionY = bottomY + si * 16;
            for (int y = 0; y < 16 && sectionY + y <= MAX_Y; y++) {
                if (sectionY + y < MIN_Y) continue;
                for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    if (isAmethyst(section.getBlockState(x, y, z)) && ++count >= minimumBlocks) {
                        ChunkPos pos = chunk.getPos();
                        if (known.add(pos.toLong())) found.add(pos);
                        return;
                    }
                }
            }
        }
        ChunkPos pos = chunk.getPos();
        if (count == 0) { known.remove(pos.toLong()); found.removeIf(p -> p.equals(pos)); }
    }

    public static void render(MatrixStack matrices, VertexConsumer out, Vec3d camera) {
        if (!on) return;
        float pulse = 0.78f + 0.22f * (float)Math.sin(System.currentTimeMillis() / 260.0);
        for (ChunkPos pos : found) {
            double cx = pos.getStartX() + 8.0 - camera.x;
            double cz = pos.getStartZ() + 8.0 - camera.z;
            float minY = (float)(MIN_Y - camera.y);
            float maxY = (float)(MAX_Y - camera.y);
            Glow.box(matrices, out, (float)(pos.getStartX()-camera.x), minY, (float)(pos.getStartZ()-camera.z),
                    (float)(pos.getStartX()+16-camera.x), maxY, (float)(pos.getStartZ()+16-camera.z), 0xB45CFF, pulse);
            if (pillars) {
                float y0 = (float)(MAX_Y-camera.y), y1 = (float)(Math.min(320, MAX_Y + pillarHeight)-camera.y);
                Glow.box(matrices, out, (float)cx-0.12f, y0, (float)cz-0.12f, (float)cx+0.12f, y1, (float)cz+0.12f, 0xB45CFF, pulse);
                Glow.box(matrices, out, (float)cx-2.0f, y1, (float)cz-2.0f, (float)cx+2.0f, y1+0.25f, (float)cz+2.0f, 0xB45CFF, pulse);
            }
        }
    }

    public static String status() { return on ? "Amethyst Finder: " + found.size() + " chunks found | " + queue.size() + " queued" : ""; }
    private static void reset() { queue.clear(); queued.clear(); found.clear(); known.clear(); lastCentreX = lastCentreZ = Integer.MIN_VALUE; }
}
