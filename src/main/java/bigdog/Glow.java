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

    // Glowing edges around one block; x, y, z is its lowest corner
    public static void outline(MatrixStack matrices, VertexConsumer out, float x, float y, float z,
                               int colour, float fade) {
        MatrixStack.Entry e = matrices.peek();
        int line = argb(white(colour, 0.18f), 0.62f * fade);
        int halo = argb(colour, 0.10f * fade);
        for (int a = 0; a <= 1; a++) {
            for (int b = 0; b <= 1; b++) {
                for (int i = 0; i <= 8; i++) {
                    float t = i / 8f;
                    // a row of small cubes along each of the twelve edges
                    float[][] points = {{t, a, b}, {a, t, b}, {a, b, t}};
                    for (float[] p : points) {
                        cube(e, out, x + p[0], y + p[1], z + p[2], 0.010f, line);
                        cube(e, out, x + p[0], y + p[1], z + p[2], 0.022f, halo);
                    }
                }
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
        cuboid(e, out, x - h, y - h, z - h, x + h, y + h, z + h, c);
    }

    private static void cuboid(MatrixStack.Entry e, VertexConsumer out, float a, float d, float g,
                               float b, float f, float k, int c) {
        quad(e, out, a, d, g, c, b, d, g, c, b, d, k, c, a, d, k, c);
        quad(e, out, a, f, g, c, a, f, k, c, b, f, k, c, b, f, g, c);
        quad(e, out, a, d, g, c, a, f, g, c, b, f, g, c, b, d, g, c);
        quad(e, out, a, d, k, c, b, d, k, c, b, f, k, c, a, f, k, c);
        quad(e, out, a, d, g, c, a, d, k, c, a, f, k, c, a, f, g, c);
        quad(e, out, b, d, g, c, b, f, g, c, b, f, k, c, b, d, k, c);
    }

    // Twelve glowing bars along the edges of a box
    public static void box(MatrixStack matrices, VertexConsumer out, float x0, float y0, float z0,
                           float x1, float y1, float z1, int colour, float fade) {
        MatrixStack.Entry e = matrices.peek();
        float[] widths = {0.04f, 0.11f};
        int[] colours = {argb(colour, 0.9f * fade), argb(colour, 0.25f * fade)};
        for (int i = 0; i < 2; i++) {
            float w = widths[i];
            for (float y : new float[] {y0, y1}) {
                for (float z : new float[] {z0, z1}) cuboid(e, out, x0, y - w, z - w, x1, y + w, z + w, colours[i]);
                for (float x : new float[] {x0, x1}) cuboid(e, out, x - w, y - w, z0, x + w, y + w, z1, colours[i]);
            }
            for (float x : new float[] {x0, x1}) {
                for (float z : new float[] {z0, z1}) cuboid(e, out, x - w, y0, z - w, x + w, y1, z + w, colours[i]);
            }
        }
    }

    // Thin camera-relative beam used by ESP tracers. Width is measured in world blocks.
    public static void beam(MatrixStack matrices, VertexConsumer out,
                            double x0, double y0, double z0, double x1, double y1, double z1,
                            float width, int colour) {
        beam(matrices, out, x0, y0, z0, x1, y1, z1, width, colour, 0.92f);
    }

    public static void beam(MatrixStack matrices, VertexConsumer out,
                            double x0, double y0, double z0, double x1, double y1, double z1,
                            float width, int colour, float alpha) {
        double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1.0e-4) return;
        dx /= length; dy /= length; dz /= length;
        double rx = Math.abs(dy) > 0.92 ? 1.0 : 0.0;
        double ry = Math.abs(dy) > 0.92 ? 0.0 : 1.0;
        double rz = 0.0;
        double ux = dy * rz - dz * ry, uy = dz * rx - dx * rz, uz = dx * ry - dy * rx;
        double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux = ux / ul * width; uy = uy / ul * width; uz = uz / ul * width;
        double vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
        MatrixStack.Entry e = matrices.peek();
        int c = argb(colour, Math.max(0.0f, Math.min(1.0f, alpha)));
        float[][] p = new float[8][3];
        for (int end = 0; end < 2; end++) {
            double cx = end == 0 ? x0 : x1, cy = end == 0 ? y0 : y1, cz = end == 0 ? z0 : z1;
            for (int corner = 0; corner < 4; corner++) {
                double su = (corner == 0 || corner == 3) ? -1 : 1;
                double sv = corner < 2 ? -1 : 1;
                int i = end * 4 + corner;
                p[i][0] = (float)(cx + su * ux + sv * vx);
                p[i][1] = (float)(cy + su * uy + sv * vy);
                p[i][2] = (float)(cz + su * uz + sv * vz);
            }
        }
        int[][] faces = {{0,1,2,3},{4,7,6,5},{0,4,5,1},{1,5,6,2},{2,6,7,3},{3,7,4,0}};
        for (int[] f : faces) quad(e, out,
                p[f[0]][0],p[f[0]][1],p[f[0]][2],c,
                p[f[1]][0],p[f[1]][1],p[f[1]][2],c,
                p[f[2]][0],p[f[2]][1],p[f[2]][2],c,
                p[f[3]][0],p[f[3]][1],p[f[3]][2],c);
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
