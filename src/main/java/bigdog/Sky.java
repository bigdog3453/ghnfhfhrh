package bigdog;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

// Sky control adapted from Anubis Client AtmosphereModule (4ldenz, GPL-3.0-only).
// The drawing is done by Anubis's own compiled sky classes, bundled in this jar.
public class Sky {
    public static final String[] THEME_NAMES = {"Off", "Nebula", "Borealis", "Dusk", "Frost", "Crimson"};
    // zenith, horizon, twilight, aurora low, aurora high, milky way
    private static final int[][] THEMES = {
            {459791, 2233916, 14053304, 16732120, 5991679, 15124735},
            {198414, 729648, 13073302, 3080090, 9063935, 13163263},
            {657157, 2890512, 15239498, 16757306, 16730670, 16769200},
            {264724, 1454154, 11057384, 8382719, 15135999, 14544639},
            {721926, 3018260, 15227490, 16724821, 16751164, 16765640}};
    public static final String[] SHADER_NAMES = {"Off", "Space", "Northern Lights", "Ringed Planet", "Black Hole"};
    public static int theme = 0;
    public static int shader = 0;

    private static Object sky, stars, aurora, shaderSky;
    private static boolean broken = false;
    private static boolean shaderDrawn = false;
    private static float sunAngle = 0f, moonAngle = (float) Math.PI;

    public static boolean active() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return !broken && (theme > 0 || shader > 0) && mc.world != null;
    }

    private static boolean overworld() {
        return active() && MinecraftClient.getInstance().world.getRegistryKey() == World.OVERWORLD;
    }

    private static int[] colours() {
        return THEMES[theme == 0 ? 0 : theme - 1];
    }

    private static Object create(String name) throws Exception {
        Constructor<?> c = Class.forName("net.anubis.client.module.impl.render." + name).getDeclaredConstructors()[0];
        c.setAccessible(true);
        return c.newInstance();
    }

    private static Object call(Object target, String name, Object... args) {
        try {
            if (sky == null) throw new IllegalStateException("sky not loaded");
            for (Method m : target.getClass().getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                    m.setAccessible(true);
                    return m.invoke(target, args);
                }
            }
            throw new NoSuchMethodException(name);
        } catch (Throwable t) {
            // switch the sky off instead of crashing the game
            broken = true;
            System.err.println("[BigDog] custom sky disabled");
            t.printStackTrace();
            return null;
        }
    }

    private static boolean load() {
        if (sky != null) return true;
        try {
            stars = create("AtmosphereStars");
            aurora = create("AtmosphereAurora");
            shaderSky = create("AtmosphereShaderSky");
            sky = create("AtmosphereSky");
            return true;
        } catch (Throwable t) {
            broken = true;
            System.err.println("[BigDog] custom sky classes are missing");
            t.printStackTrace();
            return false;
        }
    }

    private static float rain() {
        return MinecraftClient.getInstance().world.getRainGradient(1f);
    }

    private static float night() {
        float dark = MathHelper.clamp(0.75f - 2f * MathHelper.cos(sunAngle), 0f, 1f);
        return dark * dark;
    }

    public static void angles(float sun, float moon) {
        sunAngle = sun;
        moonAngle = moon;
    }

    // replaces the vanilla sky dome
    public static boolean dome() {
        shaderDrawn = false;
        if (!overworld() || !load()) return false;
        int[] c = colours();
        call(sky, "update", sunAngle, moonAngle, 0f, 0f, 0f, c[0], c[1], c[2]);
        call(sky, "renderDome", new MatrixStack());
        if (shader > 0 && !broken) {
            float visibility = MathHelper.lerp(night(), 1f, 1f);
            Object drawn = call(shaderSky, "render", SHADER_NAMES[shader], visibility, 1f, 1f, 1f, 1f, 1f,
                    c[3], c[4], c[5], c[0], c[1]);
            shaderDrawn = Boolean.TRUE.equals(drawn);
        }
        return !broken;
    }

    public static boolean stars(MatrixStack matrices) {
        if (!overworld() || !load()) return false;
        if (shaderDrawn) return true;
        float clear = night() * (1f - rain());
        call(stars, "renderBand", matrices, clear, colours()[5]);
        call(stars, "renderStars", matrices, clear, 1.3f);
        return !broken;
    }

    // sun and moon glow, shooting stars, aurora
    public static void afterCelestials() {
        if (!overworld() || sky == null) return;
        float clear = 1f - rain();
        call(sky, "renderHalos", new MatrixStack(), clear, night());
        call(sky, "renderMeteors", new MatrixStack(), night(), clear);
        if (!shaderDrawn && theme > 0 && night() > 0.01f) {
            float time = (System.nanoTime() % 3600000000000L) / 1.0e9f;
            call(aurora, "render", new MatrixStack(), night() * (0.35f + 0.65f * clear), time,
                    colours()[3], colours()[4]);
        }
    }

    public static boolean endSky() {
        if (!active() || !load()) return false;
        call(sky, "renderEndDome", new MatrixStack());
        call(stars, "renderNebulae", new MatrixStack(), 1f);
        call(stars, "renderStars", new MatrixStack(), 1f, 1.2f);
        return !broken;
    }

    // blend distant fog into the new horizon
    public static void fog(org.joml.Vector4f colour) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!overworld() || sky == null || mc.player == null
                || mc.player.isSubmergedInWater() || mc.player.isInLava()) return;
        Vec3d look = mc.player.getRotationVec(1f);
        Object result = call(sky, "horizonToward", (float) look.x, (float) look.z);
        if (result instanceof Integer rgb) {
            colour.x = ((rgb >> 16) & 255) / 255f;
            colour.y = ((rgb >> 8) & 255) / 255f;
            colour.z = (rgb & 255) / 255f;
        }
    }
}
