package bigdog;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

// Effects adapted from Anubis Client by 4ldenz (GPL-3.0-only): jump circle timing,
// floating relic movement and colours, zoom easing and hand pose pivot.
// Redrawn here as solid glowing shapes.
public class Effects {
    public static final String[] RELIC_NAMES = {"Off", "Comet", "Fireball", "Rainbow", "Neon", "Electric", "Sakura", "Void"};
    public static int relics = 0;
    public static boolean trails = false;
    public static final String[] HAND_NAMES = {"Normal", "Low", "Small", "Close", "Tilted"};
    public static int hand = 0;
    public static final String[] FOV_NAMES = {"Off", "100", "120", "140"};
    public static int fov = 0;
    public static boolean zoom = true;
    public static boolean zoomHeld = false;

    private static final Random RANDOM = new Random();

    // ---- Jump circles ----
    private record Ring(double x, double y, double z, long born) {}
    private static final List<Ring> RINGS = new ArrayList<>();
    private static ClientWorld lastWorld;

    public static void jump(double x, double y, double z) {
        if (RINGS.size() >= 6) RINGS.remove(0);
        RINGS.add(new Ring(x, y + 0.05, z, System.currentTimeMillis()));
    }

    private static void rings(MatrixStack matrices, VertexConsumer out, Vec3d camera) {
        long now = System.currentTimeMillis();
        RINGS.removeIf(r -> now - r.born() >= 900);
        for (Ring ring : RINGS) {
            float t = (now - ring.born()) / 900f;
            float open = 1f - (1f - t) * (1f - t) * (1f - t);
            float radius = 1.2f * (0.18f + 0.82f * open);
            Glow.ring(matrices, out, ring.x() - camera.x, ring.y() - camera.y, ring.z() - camera.z,
                    radius, 0.05f, 0.18f * (1f - 0.35f * t), 0xB45CFF, (1f - t) * (1f - t));
        }
    }

    // ---- Floating relics ----
    private static final int COUNT = 6;
    private static final double SPREAD = 2.6;
    private static final double[][] POS = new double[COUNT][3];
    private static final double[][] VEL = new double[COUNT][3];
    private static final double[] ORBIT = new double[COUNT];
    private static final double[] LIFT = new double[COUNT];
    private static boolean placed = false;
    private static int age = 0;
    private static final double[][] PREV = new double[COUNT][3];
    private static long lastTickNanos = 0;

    private static void place(int i, ClientPlayerEntity p) {
        double a = RANDOM.nextDouble() * Math.PI * 2;
        ORBIT[i] = 0.55 + 0.45 * RANDOM.nextDouble();
        LIFT[i] = RANDOM.nextDouble();
        POS[i][0] = p.getX() + Math.cos(a) * SPREAD * ORBIT[i];
        POS[i][1] = p.getY() + 0.15;
        POS[i][2] = p.getZ() + Math.sin(a) * SPREAD * ORBIT[i];
        VEL[i][0] = -Math.sin(a) * 0.03;
        VEL[i][1] = 0.14 + 0.08 * RANDOM.nextDouble();
        VEL[i][2] = Math.cos(a) * 0.03;
        System.arraycopy(POS[i], 0, PREV[i], 0, 3);
    }

    private static void orbs(ClientWorld world, ClientPlayerEntity p) {
        age++;
        for (int i = 0; i < COUNT; i++) {
            double[] x = POS[i], v = VEL[i];
            double dx = x[0] - p.getX(), dz = x[2] - p.getZ();
            if (!placed || dx * dx + dz * dz > 250 || Math.abs(x[1] - p.getY()) > 16) {
                place(i, p);
                dx = x[0] - p.getX();
                dz = x[2] - p.getZ();
            }
            double flat = Math.max(1.0e-4, Math.sqrt(dx * dx + dz * dz));
            double nx = dx / flat, nz = dz / flat;
            double pull = (SPREAD * ORBIT[i] - flat) * 0.012;
            double swirl = 0.5 * 0.0025 + 0.004;
            double hover = p.getY() + 0.35 + LIFT[i] * (p.getHeight() + 0.2) + 0.16 * Math.sin((age + i * 16) * 0.045);
            v[0] += nx * pull - nz * swirl + p.getVelocity().x * 0.035;
            v[2] += nz * pull + nx * swirl + p.getVelocity().z * 0.035;
            v[1] -= 0.016;
            double sink = hover - x[1];
            if (sink > 0) v[1] += Math.min(sink, 1.5) * 0.045;
            for (int k = 0; k < 3; k++) {
                PREV[i][k] = x[k];
                v[k] = MathHelper.clamp(v[k] * 0.982, -0.9, 0.9);
                x[k] += v[k];
            }
        }
        placed = true;
    }

    // shape and colour of each orb style
    private static void drawOrbs(MatrixStack matrices, VertexConsumer out, Vec3d camera) {
        float part = Math.min(1f, (System.nanoTime() - lastTickNanos) / 5.0e7f);
        float spin = (System.currentTimeMillis() % 3600L) / 10f;
        for (int i = 0; i < COUNT; i++) {
            int shape = switch (relics) {
                case 2 -> Glow.FLAME;
                case 5 -> Glow.BOLT;
                case 6 -> Glow.SAKURA;
                default -> Glow.CUBE;
            };
            Glow.shape(matrices, out,
                    MathHelper.lerp(part, PREV[i][0], POS[i][0]) - camera.x,
                    MathHelper.lerp(part, PREV[i][1], POS[i][1]) - camera.y,
                    MathHelper.lerp(part, PREV[i][2], POS[i][2]) - camera.z,
                    shape, shape == Glow.CUBE ? 0.14f : 0.3f, spin + i * 60f, relicColour(i), 1f);
        }
    }

    private static int relicColour(int i) {
        return switch (relics) {
            case 1 -> 0x6FB4FF;
            case 2 -> 0xFF7A1F;
            case 3 -> MathHelper.hsvToRgb(((age * 0.02f) + i / (float) COUNT) % 1f, 0.85f, 1f);
            case 4 -> i % 2 == 0 ? 0xFF42D2 : 0x3FF0FF;
            case 5 -> 0xFFE94A;
            case 6 -> 0xFF8FC8;
            default -> i % 2 == 0 ? 0xBE52FF : 0x6A2FD0;
        };
    }

    // ---- Footstep and projectile trails ----
    private static void trails(ClientWorld world, ClientPlayerEntity p) {
        for (Entity e : world.getEntities()) {
            if (!(e instanceof ProjectileEntity) || e.getVelocity().lengthSquared() < 0.05
                    || e.squaredDistanceTo(p) > 6400) continue;
            Vec3d to = e.getLerpedPos(1f), from = e.getLerpedPos(0f);
            for (int i = 0; i < 3; i++) {
                double f = i / 3.0;
                Glow.add(Glow.CUBE, 0x8FD0FF, MathHelper.lerp(f, from.x, to.x),
                        MathHelper.lerp(f, from.y, to.y) + 0.1, MathHelper.lerp(f, from.z, to.z),
                        0, 0, 0, 0, 0.1f, 450);
            }
        }
        Vec3d v = p.getVelocity();
        double speed = Math.sqrt(v.x * v.x + v.z * v.z);
        if (p.isOnGround() && !p.isSpectator() && !p.isTouchingWater() && speed > 0.07) {
            double back = 0.2 + 0.3 * RANDOM.nextDouble();
            Glow.add(Glow.CUBE, 0xE0A040, p.getX() - v.x / speed * back + jitter(0.22), p.getY() + 0.06,
                    p.getZ() - v.z / speed * back + jitter(0.22), 0, 0.35, 0, 0, 0.07f, 600);
        }
    }

    private static double jitter(double amount) {
        return (RANDOM.nextDouble() * 2 - 1) * amount;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.world != lastWorld) {
            lastWorld = mc.world;
            RINGS.clear();
            Glow.clear();
            placed = false;
        }
        if (mc.world == null || mc.player == null || mc.isPaused()) return;
        lastTickNanos = System.nanoTime();
        if (relics > 0) orbs(mc.world, mc.player);
        else placed = false;
        if (trails) trails(mc.world, mc.player);
    }

    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camera) {
        VertexConsumer out = consumers.getBuffer(Glow.layer());
        rings(matrices, out, camera);
        if (relics > 0 && placed) drawOrbs(matrices, out, camera);
        Glow.render(matrices, out, camera);
        ClusterHighlight.render(matrices, out, camera);
        // Debug-filled-box rendering keeps the chunk markers legible against
        // terrain. Player outlines remain on the ordinary depth-tested layer.
        ChunkFinder.render(matrices, out, consumers.getBuffer(RenderLayers.debugFilledBox()), camera);
        AmethystFinder.render(matrices, consumers.getBuffer(RenderLayers.debugFilledBox()), camera);
        EspFeatures.render(matrices, consumers, camera);
        CheatModules.render(matrices, consumers, camera);
    }

    // ---- Zoom and custom FOV ----
    private static float current = 1f;
    private static long lastNanos = 0;

    public static float fov(float vanilla) {
        float result = vanilla;
        if (fov > 0) {
            int base = MinecraftClient.getInstance().options.getFov().getValue();
            result *= Float.parseFloat(FOV_NAMES[fov]) / base;
        }
        long now = System.nanoTime();
        float seconds = lastNanos == 0 ? 0f : Math.min(0.1f, (now - lastNanos) / 1.0e9f);
        lastNanos = now;
        float target = zoom && zoomHeld ? 4f : 1f;
        float blend = 1f - (float) Math.exp(-seconds * 15f);
        current = (float) Math.exp(Math.log(current) + (Math.log(target) - Math.log(current)) * blend);
        return result / current;
    }
}
