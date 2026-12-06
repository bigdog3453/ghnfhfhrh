package bigdog;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.ChunkSection;

// Marks loaded chunks containing amethyst clusters and chunks containing
// player entities the client currently knows about. It does not reveal
// unloaded chunks or players hidden by server-side entity tracking.
public final class ChunkFinder {
    public static boolean on = false;

    private static final int SCAN_INTERVAL = 8;
    private static final int MAX_QUEUE = 4096;
    private static final Map<Long, ClusterMark> CLUSTERS = new HashMap<>();
    private static final Map<Long, PlayerMark> PLAYERS = new HashMap<>();
    private static final Set<Long> QUEUED = new HashSet<>();
    private static final ArrayDeque<ChunkPos> QUEUE = new ArrayDeque<>();
    private static ClientWorld lastWorld;
    private static int wait;

    private record ClusterMark(int count, int minY, int maxY) {}
    private record PlayerMark(double x, double y, double z, double height) {}

    private ChunkFinder() {}

    public static void tick(MinecraftClient mc) {
        if (!on || mc.world == null || mc.player == null) {
            clear();
            lastWorld = mc.world;
            return;
        }
        ClientWorld world = mc.world;
        if (world != lastWorld) {
            clear();
            lastWorld = world;
        }

        // Detect only player entities already tracked by the client.
        PLAYERS.clear();
        for (AbstractClientPlayerEntity player : world.getPlayers()) {
            if (player == mc.player || player.isSpectator()) continue;
            long key = ChunkPos.toLong(player.getBlockX() >> 4, player.getBlockZ() >> 4);
            PLAYERS.put(key, new PlayerMark(player.getX(), player.getY(), player.getZ(), player.getHeight()));
        }

        if (--wait > 0) return;
        wait = SCAN_INTERVAL;

        if (QUEUE.isEmpty()) queueLoadedArea(mc);
        ChunkPos pos = QUEUE.pollFirst();
        if (pos == null) return;
        long key = pos.toLong();
        QUEUED.remove(key);
        if (!world.isChunkLoaded(pos.x, pos.z)) {
            CLUSTERS.remove(key);
            return;
        }

        WorldChunk chunk = world.getChunk(pos.x, pos.z);
        int count = 0, minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        ChunkSection[] sections = chunk.getSectionArray();
        int bottomY = chunk.getBottomY();
        for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
            ChunkSection section = sections[sectionIndex];
            if (section == null || section.isEmpty()) continue;
            int sectionY = bottomY + sectionIndex * 16;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (section.getBlockState(x, y, z).isOf(Blocks.AMETHYST_CLUSTER)) {
                            count++;
                            int worldY = sectionY + y;
                            minY = Math.min(minY, worldY);
                            maxY = Math.max(maxY, worldY);
                        }
                    }
                }
            }
        }
        if (count > 0) CLUSTERS.put(key, new ClusterMark(count, minY, maxY));
        else CLUSTERS.remove(key);
    }

    private static void queueLoadedArea(MinecraftClient mc) {
        int radius = Math.max(2, mc.options.getViewDistance().getValue());
        ChunkPos centre = mc.player.getChunkPos();
        CLUSTERS.keySet().removeIf(key -> {
            ChunkPos old = new ChunkPos(key);
            return Math.abs(old.x - centre.x) > radius || Math.abs(old.z - centre.z) > radius
                    || !mc.world.isChunkLoaded(old.x, old.z);
        });
        QUEUE.clear();
        QUEUED.clear();
        for (int x = centre.x - radius; x <= centre.x + radius; x++) {
            for (int z = centre.z - radius; z <= centre.z + radius; z++) {
                long key = ChunkPos.toLong(x, z);
                if (QUEUED.size() >= MAX_QUEUE) return;
                if (mc.world.isChunkLoaded(x, z) && QUEUED.add(key)) QUEUE.addLast(new ChunkPos(x, z));
            }
        }
    }

    public static void render(MatrixStack matrices, VertexConsumer out, Vec3d camera) {
        if (!on) return;
        float pulse = 0.78f + 0.22f * (float) Math.sin(System.currentTimeMillis() / 260.0);

        for (Map.Entry<Long, ClusterMark> entry : CLUSTERS.entrySet()) {
            ChunkPos pos = new ChunkPos(entry.getKey());
            ClusterMark mark = entry.getValue();
            Glow.box(matrices, out,
                    (float) (pos.getStartX() - camera.x), (float) (mark.minY() - 1 - camera.y),
                    (float) (pos.getStartZ() - camera.z),
                    (float) (pos.getStartX() + 16 - camera.x), (float) (mark.maxY() + 2 - camera.y),
                    (float) (pos.getStartZ() + 16 - camera.z), 0xB45CFF, pulse);
        }

        for (Map.Entry<Long, PlayerMark> entry : PLAYERS.entrySet()) {
            ChunkPos pos = new ChunkPos(entry.getKey());
            PlayerMark player = entry.getValue();
            Glow.box(matrices, out,
                    (float) (pos.getStartX() - camera.x), (float) (player.y() - 1 - camera.y),
                    (float) (pos.getStartZ() - camera.z),
                    (float) (pos.getStartX() + 16 - camera.x), (float) (player.y() + player.height() + 1 - camera.y),
                    (float) (pos.getStartZ() + 16 - camera.z), 0xFF4D4D, pulse);
            Glow.outline(matrices, out,
                    (float) (player.x() - camera.x), (float) (player.y() - camera.y),
                    (float) (player.z() - camera.z), 0xFF4D4D, pulse);
        }
    }

    private static void clear() {
        CLUSTERS.clear();
        PLAYERS.clear();
        QUEUED.clear();
        QUEUE.clear();
        wait = 0;
    }
}
