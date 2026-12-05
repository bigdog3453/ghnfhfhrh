package bigdog;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

// Solid glowing shapes drawn in the world: no vanilla particles.
// Drawn with the additive lightning layer, a bright core inside two faint shells.
public final class Glow {
    // Voxel shapes, '#' is a cube
    private static final String[][] SHAPES = {
            {"#"},
            {"..#..", "..#..", "#####", ".###.", ".#.#."},       // star
            {".#.#.", "#####", "#####", ".###.", "..#.."},       // heart
            {"..#..", ".###.", "#####", ".###.", ".#.#."},       // flame
            {".#.#.", "##.##", ".....", "##.##", ".#.#."},       // blossom
            {"..##", ".##.", "####", ".##.", "##.."}};           // bolt
    public static final int CUBE = 0, STAR = 1, HEART = 2, FLAME = 3, SAKURA = 4, BOLT = 5;

    private static final class Bit {
        double x, y, z, vx, vy, vz, gravity;
        long born, life;
        float size, spin;
        int shape, colour;
    }

    private static final List<Bit> BITS = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static long lastNanos;

    public static void clear() { BITS.clear(); }

    // velocity in blocks per second, gravity in blocks per second squared
    public static void add(int shape, int colour, double x, double y, double z,
                           double vx, double vy, double vz, double gravity, float size, long lifeMillis) {
        if (BITS.size() >= 400) BITS.remove(0);
        Bit b = new Bit();
        b.x = x; b.y = y; b.z = z;
        b.vx = vx; b.vy = vy; b.vz = vz;
        b.gravity = gravity;
        b.born = System.currentTimeMillis();
        b.life = lifeMillis;
        b.size = size;
        b.spin = RANDOM.nextFloat() * 360f;
        b.shape = shape;
        b.colour = colour;
        BITS.add(b);
    }

    public static void render(MatrixStack matrices, VertexConsumer out, Vec3d camera) {
        long nanos = System.nanoTime();
        double dt = lastNanos == 0 ? 0 : Math.min(0.1, (nanos - lastNanos) / 1.0e9);
        lastNanos = nanos;
        if (MinecraftClient.getInstance().isPaused()) dt = 0;
        long now = System.currentTimeMillis();
        BITS.removeIf(b -> now - b.born >= b.life);
        for (Bit b : BITS) {
            b.vy -= b.gravity * dt;
            b.x += b.vx * dt;
            b.y += b.vy * dt;
            b.z += b.vz * dt;
            float left = 1f - (float) (now - b.born) / b.life;
            shape(matrices, out, b.x - camera.x, b.y - camera.y, b.z - camera.z,
                    b.shape, b.size * (0.4f + 0.6f * left), b.spin + (now - b.born) * 0.15f, b.colour, left);
        }
    }

    // size is the width of the whole shape in blocks
    public static void shape(MatrixStack matrices, VertexConsumer out, double x, double y, double z,
                             int shape, float size, float degrees, int colour, float fade) {
        String[] rows = SHAPES[shape];
        float cell = size / rows[0].length();
        float cos = MathHelper.cos(degrees * 0.017453292f), sin = MathHelper.sin(degrees * 0.017453292f);
        MatrixStack.Entry entry = matrices.peek();
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < rows[row].length(); col++) {
                if (rows[row].charAt(col) != '#') continue;
                float side = (col - (rows[row].length() - 1) / 2f) * cell;
                float up = ((rows.length - 1) / 2f - row) * cell;
                float cx = (float) x + side * cos, cy = (float) y + up, cz = (float) z + side * sin;
                cube(entry, out, cx, cy, cz, cell * 0.5f, argb(white(colour, 0.45f), 0.95f * fade));
                cube(entry, out, cx, cy, cz, cell * 0.8f, argb(colour, 0.30f * fade));
                if (shape == CUBE) cube(entry, out, cx, cy, cz, cell * 1.25f, argb(colour, 0.12f * fade));
            }
        }
    }

    // A flat glowing ring: soft edges either side of a bright line
    public static void ring(MatrixStack matrices, VertexConsumer out, double x, double y, double z,
                            float radius, float core, float glow, int colour, float fade) {
        MatrixStack.Entry e = matrices.peek();
        int clear = argb(colour, 0f);
        int halo = argb(colour, 0.55f * fade);
        int line = argb(white(colour, 0.45f), 0.95f * fade);
        float fx = (float) x, fy = (float) y, fz = (float) z;
        band(e, out, fx, fy, fz, Math.max(0f, radius - core - glow), clear, radius - core, halo);
        band(e, out, fx, fy, fz, radius - core, halo, radius, line);
        band(e, out, fx, fy, fz, radius, line, radius + core, halo);
        band(e, out, fx, fy, fz, radius + core, halo, radius + core + glow, clear);
    }

    private static void band(MatrixStack.Entry e, VertexConsumer out, float x, float y, float z,
                             float r0, int c0, float r1, int c1) {
        for (int i = 0; i < 64; i++) {
            float a = (float) (i * Math.PI * 2 / 64), b = (float) ((i + 1) * Math.PI * 2 / 64);
            float ca = MathHelper.cos(a), sa = MathHelper.sin(a), cb = MathHelper.cos(b), sb = MathHelper.sin(b);
            // both windings, so it shows from above and below
            quad(e, out, x + ca * r0, y, z + sa * r0, c0, x + cb * r0, y, z + sb * r0, c0,
                    x + cb * r1, y, z + sb * r1, c1, x + ca * r1, y, z + sa * r1, c1);
            quad(e, out, x + ca * r1, y, z + sa * r1, c1, x + cb * r1, y, z + sb * r1, c1,
                    x + cb * r0, y, z + sb * r0, c0, x + ca * r0, y, z + sa * r0, c0);
        }
    }

    private static void cube(MatrixStack.Entry e, VertexConsumer out, float x, float y, float z, float h, int c) {
        float a = x - h, b = x + h, d = y - h, f = y + h, g = z - h, k = z + h;
        quad(e, out, a, d, g, c, b, d, g, c, b, d, k, c, a, d, k, c);
        quad(e, out, a, f, g, c, a, f, k, c, b, f, k, c, b, f, g, c);
        quad(e, out, a, d, g, c, a, f, g, c, b, f, g, c, b, d, g, c);
        quad(e, out, a, d, k, c, b, d, k, c, b, f, k, c, a, f, k, c);
        quad(e, out, a, d, g, c, a, d, k, c, a, f, k, c, a, f, g, c);
        quad(e, out, b, d, g, c, b, f, g, c, b, f, k, c, b, d, k, c);
    }

    private static void quad(MatrixStack.Entry e, VertexConsumer out,
                             float x1, float y1, float z1, int c1, float x2, float y2, float z2, int c2,
                             float x3, float y3, float z3, int c3, float x4, float y4, float z4, int c4) {
        out.vertex(e, x1, y1, z1).color(c1);
        out.vertex(e, x2, y2, z2).color(c2);
        out.vertex(e, x3, y3, z3).color(c3);
        out.vertex(e, x4, y4, z4).color(c4);
    }

    private static int argb(int rgb, float alpha) {
        return (int) (MathHelper.clamp(alpha, 0f, 1f) * 255f) << 24 | (rgb & 0xFFFFFF);
    }

    private static int white(int rgb, float amount) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        r += (int) ((255 - r) * amount);
        g += (int) ((255 - g) * amount);
        b += (int) ((255 - b) * amount);
        return r << 16 | g << 8 | b;
    }

    public static net.minecraft.client.render.RenderLayer layer() {
        return RenderLayers.lightning();
    }
}
