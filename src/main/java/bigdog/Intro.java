package bigdog;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

// The "BigDog Client" circle shown when you join a world
public final class Intro {
    private static final Identifier DISC = Identifier.of("bigdogvisuals", "textures/gui/intro_disc.png");
    private static final Identifier ARC = Identifier.of("bigdogvisuals", "textures/gui/intro_arc.png");
    private static final long LENGTH = 3500;
    private static boolean wasInWorld = false, waiting = false;
    private static long start = -1;

    public static void tick(MinecraftClient mc) {
        boolean inWorld = mc.world != null && mc.player != null;
        if (inWorld && !wasInWorld) waiting = true;
        wasInWorld = inWorld;
        // starts once the loading screen has gone
        if (waiting && inWorld && mc.currentScreen == null) {
            waiting = false;
            start = Util.getMeasuringTimeMs();
        }
    }

    public static void render(DrawContext ctx, MinecraftClient mc) {
        if (start < 0 || mc.currentScreen != null) return;
        long age = Util.getMeasuringTimeMs() - start;
        if (age >= LENGTH) {
            start = -1;
            return;
        }
        float fade = Math.min(1f, Math.min(age / 400f, (LENGTH - age) / 600f));
        int a = (int) (fade * 255f);
        if (a < 8) return;
        float grow = Math.min(1f, age / 500f);
        float scale = 0.7f + 0.3f * (1f - (1f - grow) * (1f - grow) * (1f - grow));
        int size = Math.min(170, ctx.getScaledWindowHeight() * 3 / 4);
        int tint = a << 24 | 0xFFFFFF;

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(ctx.getScaledWindowWidth() / 2f, ctx.getScaledWindowHeight() / 2f);
        ctx.getMatrices().scale(scale, scale);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, DISC, -size / 2, -size / 2, 0f, 0f, size, size, size, size, tint);

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().rotate(age / 220f);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, ARC, -size / 2, -size / 2, 0f, 0f, size, size, size, size, tint);
        ctx.getMatrices().popMatrix();

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(0f, -11f);
        ctx.getMatrices().scale(2.4f, 2.4f);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, "BigDog", 0, -2, a << 24 | 0xFFFFFF);
        ctx.getMatrices().popMatrix();
        ctx.drawCenteredTextWithShadow(mc.textRenderer, "C L I E N T", 0, 9, a << 24 | 0xC99BFF);
        ctx.getMatrices().popMatrix();
    }
}
