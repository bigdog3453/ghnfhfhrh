package bigdog;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

// Farm helper: marks fully grown amethyst clusters you have actually had in view,
// and puts a red box round their chunk. Drawn with depth testing, never through walls.
public final class ClusterHighlight {
    public static boolean on = false;

    private static final int RANGE = 20, HEIGHT = 12, LIMIT = 400;
    private static final Set<BlockPos> SEEN = new HashSet<>();
    private static ClientWorld lastWorld;
    private static int wait = 0;

    public static void tick(MinecraftClient mc) {
        if (!on || mc.world == null || mc.player == null || mc.world != lastWorld) {
            lastWorld = mc.world;
            SEEN.clear();
            wait = 0;
            return;
        }
        if (--wait > 0) return;
        wait = 20; // once a second

        // Forget clusters that have been harvested
        SEEN.removeIf(p -> mc.world.isChunkLoaded(p.getX() >> 4, p.getZ() >> 4)
                && !mc.world.getBlockState(p).isOf(Blocks.AMETHYST_CLUSTER));

        BlockPos centre = mc.player.getBlockPos();
        Vec3d eye = mc.player.getEyePos();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int x = -RANGE; x <= RANGE; x++) {
            for (int y = -HEIGHT; y <= HEIGHT; y++) {
                for (int z = -RANGE; z <= RANGE; z++) {
                    pos.set(centre.getX() + x, centre.getY() + y, centre.getZ() + z);
                    // Only the final growth stage, not the buds
                    if (SEEN.size() >= LIMIT || SEEN.contains(pos)
                            || !mc.world.getBlockState(pos).isOf(Blocks.AMETHYST_CLUSTER)) continue;
                    // Only count it if nothing is in the way
                    BlockHitResult hit = mc.world.raycast(new RaycastContext(eye, Vec3d.ofCenter(pos),
                            RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, mc.player));
                    if (hit.getBlockPos().equals(pos)) SEEN.add(pos.toImmutable());
                }
            }
        }
    }

    public static void render(MatrixStack matrices, VertexConsumer out, Vec3d camera) {
        if (!on) return;
        float pulse = 0.75f + 0.25f * (float) Math.sin(System.currentTimeMillis() / 250.0);
        // lowest and highest cluster in each chunk
        Map<ChunkPos, int[]> chunks = new HashMap<>();
        for (BlockPos pos : SEEN) {
            int[] heights = chunks.computeIfAbsent(new ChunkPos(pos), c -> new int[] {pos.getY(), pos.getY()});
            heights[0] = Math.min(heights[0], pos.getY());
            heights[1] = Math.max(heights[1], pos.getY());
            Glow.outline(matrices, out, (float) (pos.getX() - camera.x), (float) (pos.getY() - camera.y),
                    (float) (pos.getZ() - camera.z), 0xC77DFF, pulse);
        }
        for (Map.Entry<ChunkPos, int[]> chunk : chunks.entrySet()) {
            float x = (float) (chunk.getKey().getStartX() - camera.x);
            float z = (float) (chunk.getKey().getStartZ() - camera.z);
            float low = (float) (chunk.getValue()[0] - 1 - camera.y);
            float high = (float) (chunk.getValue()[1] + 2 - camera.y);
            Glow.box(matrices, out, x, low, z, x + 16f, high, z + 16f, 0xFF2020, pulse);
        }
    }
}
