package bigdog;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

// The "BigDog Client" circle on the main menu, in place of the Minecraft logo
public final class Intro {
    private static final Identifier DISC = Identifier.of("bigdogvisuals", "textures/gui/intro_disc.png");
    private static final Identifier ARC = Identifier.of("bigdogvisuals", "textures/gui/intro_arc.png");

    public static void render(DrawContext ctx, int screenWidth, float fade) {
        int a = (int) (Math.max(0f, Math.min(1f, fade)) * 255f);
        if (a < 8) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        // fits between the top of the window and the first button
        int size = Math.max(64, Math.min(120, ctx.getScaledWindowHeight() / 4 + 52));
        int tint = a << 24 | 0xFFFFFF;
        float spin = (Util.getMeasuringTimeMs() % 1000000L) / 350f;
        float text = size / 100f;

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(screenWidth / 2f, size / 2f - 2f);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, DISC, -size / 2, -size / 2, 0f, 0f, size, size, size, size, tint);

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().rotate(spin);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, ARC, -size / 2, -size / 2, 0f, 0f, size, size, size, size, tint);
        ctx.getMatrices().popMatrix();

        ctx.getMatrices().scale(text, text);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(0f, -7f);
        ctx.getMatrices().scale(1.6f, 1.6f);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, "BigDog", 0, -2, a << 24 | 0xFFFFFF);
        ctx.getMatrices().popMatrix();
        ctx.drawCenteredTextWithShadow(mc.textRenderer, "CLIENT", 0, 5, a << 24 | 0xC99BFF);
        ctx.getMatrices().popMatrix();
    }
}
