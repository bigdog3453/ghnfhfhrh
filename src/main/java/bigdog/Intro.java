package bigdog;

import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

// The custom title screen: space background, BigDog Client name, and a start-up circle
public final class Intro {
    private static final Identifier SPACE = Identifier.of("bigdogvisuals", "textures/gui/space.png");
    private static final Identifier DISC = Identifier.of("bigdogvisuals", "textures/gui/intro_disc.png");
    private static final Identifier ARC = Identifier.of("bigdogvisuals", "textures/gui/intro_arc.png");
    private static final long HOLD = 2500, FADE = 800;
    private static long start = -1;
    private static boolean finished = false;

    private static int argb(int rgb, float alpha) {
        return (int) (Math.max(0f, Math.min(1f, alpha)) * 255f) << 24 | (rgb & 0xFFFFFF);
    }

    private static void stars(DrawContext ctx, int width, int height, float alpha) {
        Random r = new Random(19);
        long t = Util.getMeasuringTimeMs();
        for (int i = 0; i < 170; i++) {
            int speed = 1 + r.nextInt(3);
            int x = (int) ((r.nextInt(4000) + t * speed / 120) % Math.max(width, 1));
            int y = r.nextInt(Math.max(height, 1));
            float twinkle = 0.55f + 0.45f * (float) Math.sin(t / 350.0 + i * 1.7);
            int size = i % 23 == 0 ? 2 : 1;
            ctx.fill(x, y, x + size, y + size, argb(speed == 3 ? 0xFFFFFF : 0xC9A6FF, twinkle * alpha));
        }
    }

    public static void background(DrawContext ctx) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, SPACE, 0, 0, 0f, 0f, w, h, w, h);
        stars(ctx, w, h, 1f);
    }

    // Big glowing name where the Minecraft logo was
    public static void title(DrawContext ctx, int screenWidth, float fade) {
        if (fade < 0.05f) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        float pulse = 0.75f + 0.25f * (float) Math.sin(Util.getMeasuringTimeMs() / 500.0);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(screenWidth / 2f, 32f);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(4f, 4f);
        int[][] offsets = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] o : offsets) {
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(o[0] * 0.5f, o[1] * 0.5f);
            ctx.drawText(mc.textRenderer, BigDogFont.brand("BigDog Client"),
                    -BigDogFont.brandWidth(mc.textRenderer, "BigDog Client") / 2, 0, argb(0x9D4EDD, 0.8f * pulse * fade), false);
            ctx.getMatrices().popMatrix();
        }
        BigDogFont.drawBrandCentered(ctx, mc.textRenderer, "BigDog Client", 0, 0, argb(0xFFFFFF, fade));
        ctx.getMatrices().popMatrix();
        BigDogFont.drawCentered(ctx, mc.textRenderer, "Look different. Hit different.", 0, 40, argb(0xD3B4FF, fade));
        ctx.getMatrices().popMatrix();
    }

    public static boolean playing() { return !finished; }

    // Drawn over the title screen once per launch
    public static void splash(DrawContext ctx) {
        if (finished) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = Util.getMeasuringTimeMs();
        // the clock starts when the game's own loading screen has gone
        if (start < 0 && mc.getOverlay() == null) start = now;
        long age = start < 0 ? 0 : now - start;
        if (age >= HOLD + FADE) {
            finished = true;
            return;
        }
        float out = age <= HOLD ? 1f : 1f - (float) (age - HOLD) / FADE;
        float in = Math.min(1f, age / 600f);
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();

        ctx.createNewRootLayer(); // above the buttons and their text
        ctx.fill(0, 0, w, h, argb(0x000000, out));
        stars(ctx, w, h, out * 0.8f);

        float alpha = in * out;
        if (alpha < 0.05f) return;
        int size = Math.min(180, h * 3 / 4);
        float grow = 0.75f + 0.25f * (1f - (1f - in) * (1f - in) * (1f - in));
        int tint = argb(0xFFFFFF, alpha);

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(w / 2f, h / 2f);
        ctx.getMatrices().scale(grow, grow);
        float ringPulse = 0.94f + 0.06f * (float) Math.sin(now / 260.0);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(ringPulse, ringPulse);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, DISC, -size / 2, -size / 2, 0f, 0f, size, size, size, size, tint);
        ctx.getMatrices().popMatrix();
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().rotate((now % 1000000L) / 220f);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, ARC, -size / 2, -size / 2, 0f, 0f, size, size, size, size, tint);
        ctx.getMatrices().popMatrix();
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().rotate(-(now % 1000000L) / 390f + 1.4f);
        ctx.getMatrices().scale(0.78f, 0.78f);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, ARC, -size / 2, -size / 2, 0f, 0f, size, size, size, size, argb(0xC99BFF, alpha * 0.7f));
        ctx.getMatrices().popMatrix();
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(0f, -11f);
        ctx.getMatrices().scale(2.4f, 2.4f);
        BigDogFont.drawBrandCentered(ctx, mc.textRenderer, "BigDog", 0, -2, argb(0xFFFFFF, alpha));
        ctx.getMatrices().popMatrix();
        BigDogFont.drawCentered(ctx, mc.textRenderer, "C L I E N T", 0, 9, argb(0xC99BFF, alpha));
        BigDogFont.drawCentered(ctx, mc.textRenderer, "INITIALIZING", 0, size / 2 + 13, argb(0xD8C6F2, alpha * 0.9f));
        ctx.getMatrices().popMatrix();
    }
}
