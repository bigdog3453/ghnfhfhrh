package bigdog;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

// Effects adapted from Anubis Client by 4ldenz (GPL-3.0-only): jump circle timing,
// floating relic movement and colours, zoom easing and hand pose pivot.
// Redrawn here with vanilla particles.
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

    private static void rings(ClientWorld world) {
        long now = System.currentTimeMillis();
        RINGS.removeIf(r -> now - r.born() >= 500);
        for (Ring ring : RINGS) {
            float t = (now - ring.born()) / 500f;
            float open = 1f - (1f - t) * (1f - t) * (1f - t);
            double radius = 1.2 * (0.18 + 0.82 * open);
            ParticleEffect dust = new DustParticleEffect(t < 0.4f ? 0xE9C4FF : 0x9D4EDD, 0.7f * (1f - t) + 0.25f);
            for (int i = 0; i < 40; i++) {
                double a = i * Math.PI * 2 / 40;
                world.addParticleClient(dust, ring.x() + Math.cos(a) * radius, ring.y(),
                        ring.z() + Math.sin(a) * radius, 0, 0, 0);
            }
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
            double ox = x[0], oy = x[1], oz = x[2];
            for (int k = 0; k < 3; k++) {
                v[k] = MathHelper.clamp(v[k] * 0.982, -0.9, 0.9);
                x[k] += v[k];
            }
            for (int s = 0; s < 3; s++) {
                double f = s / 3.0;
                world.addParticleClient(relicParticle(i),
                        MathHelper.lerp(f, ox, x[0]), MathHelper.lerp(f, oy, x[1]), MathHelper.lerp(f, oz, x[2]),
                        0, 0, 0);
            }
        }
        placed = true;
    }

    private static ParticleEffect relicParticle(int i) {
        return switch (relics) {
            case 1 -> new DustParticleEffect(0x8FC6FF, 0.9f);
            case 2 -> ParticleTypes.FLAME;
            case 3 -> new DustParticleEffect(MathHelper.hsvToRgb(((age * 0.02f) + i / (float) COUNT) % 1f, 0.85f, 1f), 0.9f);
            case 4 -> new DustParticleEffect(i % 2 == 0 ? 0xFF42D2 : 0x3FF0FF, 0.9f);
            case 5 -> ParticleTypes.ELECTRIC_SPARK;
            case 6 -> ParticleTypes.CHERRY_LEAVES;
            default -> new DustParticleEffect(i % 2 == 0 ? 0xBE52FF : 0x2A1050, 1.1f);
        };
    }

    // ---- Footstep and projectile trails ----
    private static void trails(ClientWorld world, ClientPlayerEntity p) {
        for (Entity e : world.getEntities()) {
            if (!(e instanceof ProjectileEntity) || e.getVelocity().lengthSquared() < 0.05
                    || e.squaredDistanceTo(p) > 6400) continue;
            for (int i = 0; i < 2; i++) {
                world.addParticleClient(ParticleTypes.END_ROD, e.getX() + jitter(0.06), e.getY() + jitter(0.06),
                        e.getZ() + jitter(0.06), 0, 0, 0);
            }
        }
        Vec3d v = p.getVelocity();
        double speed = Math.sqrt(v.x * v.x + v.z * v.z);
        if (p.isOnGround() && !p.isSpectator() && !p.isTouchingWater() && speed > 0.07) {
            int count = p.isSprinting() ? 3 : 2;
            for (int i = 0; i < count; i++) {
                double back = 0.2 + 0.3 * RANDOM.nextDouble();
                world.addParticleClient(new DustParticleEffect(0xE0B060, 0.6f),
                        p.getX() - v.x / speed * back + jitter(0.22), p.getY() + 0.05,
                        p.getZ() - v.z / speed * back + jitter(0.22), 0, 0, 0);
            }
        }
    }

    private static double jitter(double amount) {
        return (RANDOM.nextDouble() * 2 - 1) * amount;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.world != lastWorld) {
            lastWorld = mc.world;
            RINGS.clear();
            placed = false;
        }
        if (mc.world == null || mc.player == null || mc.isPaused()) return;
        rings(mc.world);
        if (relics > 0) orbs(mc.world, mc.player);
        else placed = false;
        if (trails) trails(mc.world, mc.player);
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
