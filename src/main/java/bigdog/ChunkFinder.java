package bigdog;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.ChunkSection;

// Scans loaded chunks only. It cannot reveal unloaded chunks or players the
// server has not sent to this client.
public final class ChunkFinder {
    public static boolean on = false;

    // Higher throughput: up to 16 loaded chunks are processed per client tick.
    private static final int CHUNKS_PER_TICK = 16;
    private static final int MAX_QUEUE = 4096;
    private static final long RESCAN_DELAY_MS = 5000L;

    private static final Map<Long, ChunkMark> CLUSTERS = new HashMap<>();
    private static final Map<Integer, PlayerMark> PLAYERS = new HashMap<>();
    private static final Set<Long> QUEUED = new HashSet<>();
    private static final ArrayDeque<ChunkPos> QUEUE = new ArrayDeque<>();

    private static ClientWorld lastWorld;
    private static int lastCentreX = Integer.MIN_VALUE;
    private static int lastCentreZ = Integer.MIN_VALUE;
    private static int scannedThisPass;
    private static int totalInPass;
    private static long lastQueueTime;

    private record SurfaceMark(int x, int z, int surfaceY) {}
    private record ChunkMark(int count, int minY, int maxY, List<SurfaceMark> surfaceMarks) {}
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

        // Only players currently tracked by the client are included.
        PLAYERS.clear();
        for (AbstractClientPlayerEntity player : world.getPlayers()) {
            if (player == mc.player || player.isSpectator()) continue;
            PLAYERS.put(player.getId(),
                    new PlayerMark(player.getX(), player.getY(), player.getZ(), player.getHeight()));
        }

        ChunkPos centre = mc.player.getChunkPos();
        boolean moved = Math.abs(centre.x - lastCentreX) > 2
                || Math.abs(centre.z - lastCentreZ) > 2;
        boolean periodicRefresh = QUEUE.isEmpty()
                && System.currentTimeMillis() - lastQueueTime >= RESCAN_DELAY_MS;
        if (moved || (QUEUE.isEmpty() && lastQueueTime == 0) || periodicRefresh) {
            queueLoadedArea(mc, centre);
        }

        for (int i = 0; i < CHUNKS_PER_TICK; i++) {
            ChunkPos pos = QUEUE.pollFirst();
            if (pos == null) break;
            long key = pos.toLong();
            QUEUED.remove(key);
            if (!world.isChunkLoaded(pos.x, pos.z)) {
                CLUSTERS.remove(key);
                continue;
            }
            scanChunk(world, pos, key);
            scannedThisPass++;
        }
    }

    private static void scanChunk(ClientWorld world, ChunkPos pos, long key) {
        WorldChunk chunk = world.getChunk(pos.x, pos.z);
        int count = 0;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        List<SurfaceMark> marks = new ArrayList<>();
        // De-duplicate X/Z columns first. A geode cluster can contain many
        // adjacent cluster blocks, but only needs one surface/sky marker per column.
        Set<Long> markedColumns = new HashSet<>();
        ChunkSection[] sections = chunk.getSectionArray();
        int bottomY = chunk.getBottomY();

        for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
            ChunkSection section = sections[sectionIndex];
            if (section == null || section.isEmpty()) continue;

            // Palette-level precheck avoids visiting block positions in sections
            // that contain no fully grown amethyst clusters.
            if (!section.hasAny(state -> state.isOf(Blocks.AMETHYST_CLUSTER))) continue;

            int sectionY = bottomY + sectionIndex * 16;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (!section.getBlockState(x, y, z).isOf(Blocks.AMETHYST_CLUSTER)) continue;

                        count++;
                        int worldX = pos.getStartX() + x;
                        int worldY = sectionY + y;
                        int worldZ = pos.getStartZ() + z;
                        minY = Math.min(minY, worldY);
                        maxY = Math.max(maxY, worldY);

                        long columnKey = ((long) worldX << 32) ^ (worldZ & 0xffffffffL);
                        markedColumns.add(columnKey);
                    }
                }
            }
        }

        // Heightmap lookup is done once per unique X/Z column, not once per
        // amethyst block. This substantially reduces work in dense clusters.
        for (long columnKey : markedColumns) {
            int worldX = (int) (columnKey >> 32);
            int worldZ = (int) columnKey;
            int surfaceY = world.getTopY(Heightmap.Type.MOTION_BLOCKING, worldX, worldZ);
            marks.add(new SurfaceMark(worldX, worldZ, surfaceY));
        }

        if (count > 0) {
            CLUSTERS.put(key, new ChunkMark(count, minY, maxY, marks));
        } else {
            CLUSTERS.remove(key);
        }
    }

    private static void queueLoadedArea(MinecraftClient mc, ChunkPos centre) {
        int radius = Math.max(2, mc.options.getViewDistance().getValue());
        ClientWorld world = mc.world;

        CLUSTERS.keySet().removeIf(key -> {
            ChunkPos old = new ChunkPos(key);
            return Math.abs(old.x - centre.x) > radius || Math.abs(old.z - centre.z) > radius
                    || !world.isChunkLoaded(old.x, old.z);
        });

        QUEUE.clear();
        QUEUED.clear();
        scannedThisPass = 0;
        totalInPass = 0;
        lastCentreX = centre.x;
        lastCentreZ = centre.z;
        lastQueueTime = System.currentTimeMillis();

        for (int x = centre.x - radius; x <= centre.x + radius; x++) {
            for (int z = centre.z - radius; z <= centre.z + radius; z++) {
                long key = ChunkPos.toLong(x, z);
                if (QUEUED.size() >= MAX_QUEUE) return;
                if (world.isChunkLoaded(x, z) && QUEUED.add(key)) {
                    QUEUE.addLast(new ChunkPos(x, z));
                    totalInPass++;
                }
            }
        }
    }

    public static String hudStatus() {
        if (!on) return "";
        int clusterCount = 0;
        for (ChunkMark mark : CLUSTERS.values()) clusterCount += mark.count();
        if (totalInPass == 0) return "YART Amethyst Finder: waiting for loaded chunks";
        if (!QUEUE.isEmpty()) {
            return "YART Amethyst Finder: scanning " + scannedThisPass + "/" + totalInPass
                    + " chunks | full clusters: " + clusterCount + " | players: " + PLAYERS.size();
        }
        return "YART Amethyst Finder: scanned " + scannedThisPass + " chunks | full clusters: "
                + clusterCount + " | players: " + PLAYERS.size();
    }

    public static void render(MatrixStack matrices, VertexConsumer out,
                              VertexConsumer markerOut, Vec3d camera) {
        if (!on) return;
        float pulse = 0.78f + 0.22f * (float) Math.sin(System.currentTimeMillis() / 260.0);

        for (Map.Entry<Long, ChunkMark> entry : CLUSTERS.entrySet()) {
            ChunkPos pos = new ChunkPos(entry.getKey());
            ChunkMark mark = entry.getValue();

            // Purple chunk outline still shows which loaded chunks contain a find.
            Glow.box(matrices, markerOut,
                    (float) (pos.getStartX() - camera.x), (float) (mark.minY() - 1 - camera.y),
                    (float) (pos.getStartZ() - camera.z),
                    (float) (pos.getStartX() + 16 - camera.x), (float) (mark.maxY() + 2 - camera.y),
                    (float) (pos.getStartZ() + 16 - camera.z), 0xB45CFF, pulse);

            // A large, high-altitude red square is easier to spot from far away.
            // A narrow vertical beam connects it to the surface above the cluster.
            for (SurfaceMark surface : mark.surfaceMarks()) {
                float sx = (float) (surface.x() + 0.5 - camera.x);
                float groundY = (float) (surface.surfaceY() + 0.1 - camera.y);
                float sz = (float) (surface.z() + 0.5 - camera.z);
                float skyY = groundY + 48.0f;
                float halfSize = 12.0f;

                Glow.box(matrices, markerOut,
                        sx - halfSize, skyY, sz - halfSize,
                        sx + halfSize, skyY + 0.25f, sz + halfSize,
                        0xFF1010, pulse);

                Glow.box(matrices, markerOut,
                        sx - 0.18f, groundY, sz - 0.18f,
                        sx + 0.18f, skyY, sz + 0.18f,
                        0xFF2020, pulse);
            }
        }

        for (PlayerMark player : PLAYERS.values()) {
            int chunkX = ((int) Math.floor(player.x())) >> 4;
            int chunkZ = ((int) Math.floor(player.z())) >> 4;
            ChunkPos pos = new ChunkPos(chunkX, chunkZ);
            Glow.box(matrices, out,
                    (float) (pos.getStartX() - camera.x), (float) (player.y() - 1 - camera.y),
                    (float) (pos.getStartZ() - camera.z),
                    (float) (pos.getStartX() + 16 - camera.x),
                    (float) (player.y() + player.height() + 1 - camera.y),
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
        scannedThisPass = 0;
        totalInPass = 0;
        lastCentreX = Integer.MIN_VALUE;
        lastCentreZ = Integer.MIN_VALUE;
        lastQueueTime = 0;
    }
}
