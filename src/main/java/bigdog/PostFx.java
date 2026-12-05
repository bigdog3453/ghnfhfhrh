package bigdog;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

// Color Grading, Hand Aura and Custom Glint use drawing classes from Anubis Client
// by 4ldenz (GPL-3.0-only). They are bundled compiled, so they are called by reflection.
public final class PostFx {
    private static final String PKG = "net.anubis.client.module.impl.render.";

    // ---- Color grading: vibrance, contrast, exposure, warmth, vignette ----
    public static final String[] GRADE_NAMES = {"Off", "Vivid", "Warm", "Cold", "Cinematic"};
    private static final float[][] GRADES = {
            {0f, 1f, 1f, 0f, 0f},
            {0.55f, 1.10f, 1.03f, 0.10f, 0.20f},
            {0.35f, 1.08f, 1.03f, 0.60f, 0.30f},
            {0.30f, 1.08f, 1.00f, -0.60f, 0.30f},
            {0.20f, 1.18f, 0.97f, 0.20f, 0.55f}};
    public static int grade = 0;
    private static boolean gradeBroken, gradeUsed;

    public static void afterWorld(boolean worldRendered) {
        if (gradeBroken) return;
        try {
            if (grade > 0) {
                float[] g = GRADES[grade];
                call("ColorGradingPass", "apply", worldRendered, g[0], g[1], g[2], g[3], g[4]);
                gradeUsed = true;
            } else if (gradeUsed) {
                gradeUsed = false;
                call("ColorGradingPass", "release");
            }
        } catch (Throwable t) {
            gradeBroken = true;
            System.err.println("[BigDog] color grading disabled: " + t);
        }
    }

    // ---- Hand aura ----
    public static final String[] AURA_NAMES = {"Off", "Purple", "Blue", "Red", "Gold", "White"};
    private static final int[] AURA_COLOURS = {0, 0xFF9D4EDD, 0xFF34A0FF, 0xFFFF3B4E, 0xFFFFC53A, 0xFFFFFFFF};
    public static int aura = 0;
    private static boolean auraBroken;

    public static boolean beginAura() {
        if (aura == 0 || auraBroken) return false;
        try {
            return (Boolean) call("HandAuraPass", "begin");
        } catch (Throwable t) {
            auraFailed(t);
            return false;
        }
    }

    public static void endAura(boolean drawn) {
        try {
            if (!(Boolean) call("HandAuraPass", "end") || !drawn) return;
            float scale = Math.max(1f, MinecraftClient.getInstance().getFramebuffer().textureHeight / 1080f);
            long now = System.nanoTime();
            float phase = (now % 4400000000L) / 4.4e9f;
            float swell = (float) Math.sin((now % 3200000000L) / 3.2e9 * Math.PI);
            // colour, aura strength, reach, rim, rim width, sheen colour, sheen, sheen position
            call("HandAuraPass", "compose", AURA_COLOURS[aura], 0.8f * (0.6f + 0.4f * swell * swell),
                    10f * scale, 0.5f, 2f * scale, 0xFFFFFFFF, 0.25f, phase);
        } catch (Throwable t) {
            auraFailed(t);
        }
    }

    private static void auraFailed(Throwable t) {
        auraBroken = true;
        System.err.println("[BigDog] hand aura disabled: " + t);
    }

    // ---- Custom glint ----
    public static final String[] GLINT_NAMES = {"Off", "Purple", "Blue", "Red", "Green", "Gold", "Pink"};
    private static final int[] GLINT_COLOURS = {0, 0x9D4EDD, 0x34A0FF, 0xFF3B4E, 0x3BFF7A, 0xFFC53A, 0xFF5FD2};
    public static int glint = 0;
    public static final String[] SPEED_NAMES = {"Normal", "Fast", "Very Fast", "Slow"};
    private static final float[] SPEEDS = {1f, 2f, 4f, 0.35f};
    public static int speed = 0;
    public static final String[] SIZE_NAMES = {"Normal", "Large", "Small"};
    private static final float[] SCALES = {1f, 0.5f, 2f};
    public static int size = 0;

    private static Object items, armour;
    private static boolean glintBroken, tinted;
    private static double clock;
    private static long lastReal = -1;

    public static float glintScale(float scale) { return scale * SCALES[size]; }

    public static long glintTime(long real) {
        if (lastReal < 0) clock = real;
        else clock += Math.max(0L, real - lastReal) * (double) SPEEDS[speed];
        lastReal = real;
        return (long) clock;
    }

    public static void tick(MinecraftClient mc) {
        if (glintBroken || mc.world == null) return;
        if (glint == 0 && !tinted) return;
        try {
            if (items == null) {
                Constructor<?> make = Class.forName(PKG + "CustomGlintModule$GlintTexture")
                        .getDeclaredConstructor(Identifier.class);
                make.setAccessible(true);
                items = make.newInstance(Identifier.ofVanilla("textures/misc/enchanted_glint_item.png"));
                armour = make.newInstance(Identifier.ofVanilla("textures/misc/enchanted_glint_armor.png"));
            }
            for (Object texture : new Object[] {items, armour}) {
                if (glint > 0) invoke(texture.getClass(), texture, "tint", mc, GLINT_COLOURS[glint], 1f);
                else invoke(texture.getClass(), texture, "restore", mc);
            }
            tinted = glint > 0;
        } catch (Throwable t) {
            glintBroken = true;
            System.err.println("[BigDog] custom glint disabled: " + t);
        }
    }

    private static Object call(String type, String name, Object... args) throws Exception {
        return invoke(Class.forName(PKG + type), null, name, args);
    }

    private static Object invoke(Class<?> type, Object target, String name, Object... args) throws Exception {
        for (Method m : type.getDeclaredMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                return m.invoke(target, args);
            }
        }
        throw new NoSuchMethodException(name);
    }
}
