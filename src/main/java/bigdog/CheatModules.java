package bigdog;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.AbstractBoatEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.VehicleMoveC2SPacket;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

/** Movement, Teleport, and Ancient Debris Finder modules for BigDogVisuals. */
public final class CheatModules {
    public static boolean fly = false;
    public static boolean boatFly = false;
    public static boolean clickTp = false;
    public static boolean debrisFinder = false;
    public static boolean debrisTracers = true;

    public static double flySpeed = 1.2;
    public static double boatSpeed = 1.5;
    public static double tpStepDistance = 8.0;

    private static int antiKickTicks = 0;
    private static boolean wasUsePressed = false;

    // Ancient Debris scanner state
    private static final int SCAN_RADIUS = 8;
    private static final int CHUNKS_PER_TICK = 4;
    private static final int MAX_DEBRIS_MARKS = 2500;
    private static final ArrayDeque<ChunkPos> queue = new ArrayDeque<>();
    private static final Set<Long> queued = new HashSet<>();
    private static final List<BlockPos> debrisMarks = new ArrayList<>();
    private static ClientWorld lastWorld;
    private static int lastChunkX = Integer.MIN_VALUE, lastChunkZ = Integer.MIN_VALUE;
    private static long lastRefresh = 0;

    private CheatModules() {}

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) {
            clearDebris();
            lastWorld = mc.world;
            return;
        }

        if (fly) tickFly(mc);
        if (boatFly) tickBoatFly(mc);
        if (clickTp) tickClickTp(mc);

        if (debrisFinder) {
            tickDebrisFinder(mc);
        } else if (!debrisMarks.isEmpty() || !queue.isEmpty()) {
            clearDebris();
        }
    }

    private static void tickFly(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.currentScreen != null) return;

        var opt = mc.options;
        float yaw = player.getYaw();
        Vec3d forward = Vec3d.fromPolar(0.0F, yaw);
        Vec3d right = Vec3d.fromPolar(0.0F, yaw + 90.0F);

        int f = (opt.forwardKey.isPressed() ? 1 : 0) - (opt.backKey.isPressed() ? 1 : 0);
        int s = (opt.rightKey.isPressed() ? 1 : 0) - (opt.leftKey.isPressed() ? 1 : 0);

        double speed = flySpeed * (opt.sprintKey.isPressed() ? 1.6 : 1.0);
        double vx = (forward.x * f + right.x * s) * speed * 0.5;
        double vz = (forward.z * f + right.z * s) * speed * 0.5;
        if (f != 0 && s != 0) {
            vx /= Math.sqrt(2.0);
            vz /= Math.sqrt(2.0);
        }

        double vy = 0.0;
        if (opt.jumpKey.isPressed()) vy += speed * 0.45;
        if (opt.sneakKey.isPressed()) vy -= speed * 0.45;

        // Subtle periodic downward nudge to prevent vanilla "Flying is not enabled" kicks
        if (++antiKickTicks >= 35) {
            antiKickTicks = 0;
            if (vy == 0.0) vy = -0.04;
        }

        player.setVelocity(vx, vy, vz);
        player.fallDistance = 0.0f;
    }

    private static void tickBoatFly(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.currentScreen != null) return;
        Entity vehicle = player.getVehicle();
        if (!(vehicle instanceof AbstractBoatEntity)) return;

        var opt = mc.options;
        float yaw = player.getYaw();
        Vec3d forward = Vec3d.fromPolar(0.0F, yaw);
        Vec3d right = Vec3d.fromPolar(0.0F, yaw + 90.0F);

        int f = (opt.forwardKey.isPressed() ? 1 : 0) - (opt.backKey.isPressed() ? 1 : 0);
        int s = (opt.rightKey.isPressed() ? 1 : 0) - (opt.leftKey.isPressed() ? 1 : 0);

        double speed = boatSpeed * (opt.sprintKey.isPressed() ? 1.5 : 1.0);
        double vx = (forward.x * f + right.x * s) * speed * 0.6;
        double vz = (forward.z * f + right.z * s) * speed * 0.6;
        double vy = opt.jumpKey.isPressed() ? speed * 0.5 : (opt.sneakKey.isPressed() ? -speed * 0.5 : -0.02);

        vehicle.setYaw(yaw);
        vehicle.setVelocity(vx, vy, vz);
        vehicle.fallDistance = 0.0f;
        if (mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().sendPacket(VehicleMoveC2SPacket.fromVehicle(vehicle));
        }
    }

    private static void tickClickTp(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.currentScreen != null) return;
        boolean useDown = mc.options.useKey.isPressed();
        if (useDown && !wasUsePressed && player.isSneaking()) {
            HitResult hit = player.raycast(120.0, 0.0f, false);
            if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK) {
                BlockPos target = bhr.getBlockPos().offset(bhr.getSide());
                teleportTo(mc, target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
            }
        }
        wasUsePressed = useDown;
    }

    /** Instant forward step teleport triggered from the Cheat panel. */
    public static void tpForward(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null) return;
        Vec3d look = player.getRotationVector().normalize();
        Vec3d dest = player.getEntityPos().add(look.multiply(tpStepDistance));
        teleportTo(mc, dest.x, dest.y, dest.z);
    }

    public static void teleportTo(MinecraftClient mc, double x, double y, double z) {
        ClientPlayerEntity player = mc.player;
        if (player == null) return;
        Entity target = player.hasVehicle() && player.getVehicle() != null ? player.getVehicle() : player;
        target.setPosition(x, y, z);
        target.setVelocity(Vec3d.ZERO);
        target.fallDistance = 0.0f;
        if (mc.getNetworkHandler() != null) {
            if (target == player) {
                mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(
                        x, y, z, true, player.horizontalCollision));
            } else {
                mc.getNetworkHandler().sendPacket(VehicleMoveC2SPacket.fromVehicle(target));
            }
        }
    }

    private static void tickDebrisFinder(MinecraftClient mc) {
        ClientWorld world = mc.world;
        ClientPlayerEntity player = mc.player;
        if (world == null || player == null) return;
        if (world != lastWorld) {
            clearDebris();
            lastWorld = world;
        }

        ChunkPos centre = player.getChunkPos();
        long now = System.currentTimeMillis();
        if (Math.abs(centre.x - lastChunkX) > 2 || Math.abs(centre.z - lastChunkZ) > 2
                || (queue.isEmpty() && now - lastRefresh > 4000L)) {
            queue.clear();
            queued.clear();
            debrisMarks.clear();
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    if (dx * dx + dz * dz > SCAN_RADIUS * SCAN_RADIUS) continue;
                    int cx = centre.x + dx, cz = centre.z + dz;
                    if (!world.isChunkLoaded(cx, cz)) continue;
                    ChunkPos cp = new ChunkPos(cx, cz);
                    if (queued.add(cp.toLong())) queue.addLast(cp);
                }
            }
            lastChunkX = centre.x;
            lastChunkZ = centre.z;
            lastRefresh = now;
        }

        for (int i = 0; i < CHUNKS_PER_TICK; i++) {
            ChunkPos cp = queue.pollFirst();
            if (cp == null) break;
            queued.remove(cp.toLong());
            if (!world.isChunkLoaded(cp.x, cp.z)) continue;
            scanChunkForDebris(world.getChunk(cp.x, cp.z));
        }
    }

    private static void scanChunkForDebris(WorldChunk chunk) {
        ChunkSection[] sections = chunk.getSectionArray();
        int bottomY = chunk.getBottomY();
        int startX = chunk.getPos().getStartX();
        int startZ = chunk.getPos().getStartZ();
        for (int si = 0; si < sections.length; si++) {
            ChunkSection section = sections[si];
            if (section == null || section.isEmpty()) continue;
            if (!section.hasAny(state -> state.isOf(Blocks.ANCIENT_DEBRIS))) continue;
            int baseY = bottomY + si * 16;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (debrisMarks.size() >= MAX_DEBRIS_MARKS) return;
                        if (section.getBlockState(x, y, z).isOf(Blocks.ANCIENT_DEBRIS)) {
                            debrisMarks.add(new BlockPos(startX + x, baseY + y, startZ + z));
                        }
                    }
                }
            }
        }
    }

    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camera) {
        if (!debrisFinder || debrisMarks.isEmpty()) return;
        VertexConsumer out = consumers.getBuffer(Glow.layer());
        float pulse = 0.85f + 0.15f * (float) Math.sin(System.currentTimeMillis() / 240.0);
        MinecraftClient mc = MinecraftClient.getInstance();
        Vec3d start = mc.player == null ? camera : mc.player.getEyePos().add(mc.player.getRotationVector().multiply(0.12));
        int colour = 0xE86A33; // Netherite / Ancient Debris amber-rust highlight

        for (BlockPos p : debrisMarks) {
            Glow.box(matrices, out,
                    (float) (p.getX() - camera.x), (float) (p.getY() - camera.y), (float) (p.getZ() - camera.z),
                    (float) (p.getX() + 1 - camera.x), (float) (p.getY() + 1 - camera.y), (float) (p.getZ() + 1 - camera.z),
                    colour, pulse);
            if (debrisTracers) {
                Glow.beam(matrices, out,
                        start.x - camera.x, start.y - camera.y, start.z - camera.z,
                        p.getX() + 0.5 - camera.x, p.getY() + 0.5 - camera.y, p.getZ() + 0.5 - camera.z,
                        EspFeatures.tracerThickness, colour);
            }
        }
    }

    public static int debrisCount() {
        return debrisMarks.size();
    }

    private static void clearDebris() {
        queue.clear();
        queued.clear();
        debrisMarks.clear();
        lastChunkX = Integer.MIN_VALUE;
        lastChunkZ = Integer.MIN_VALUE;
        lastRefresh = 0;
    }
}
