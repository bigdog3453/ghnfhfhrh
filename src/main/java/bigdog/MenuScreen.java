package bigdog;

import java.util.Random;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

public class MenuScreen extends Screen {
    public MenuScreen() { super(Text.literal("BigDog Visuals")); }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        ctx.fillGradient(0, 0, width, height, 0xF0090012, 0xF02B0A4A);
        Random r = new Random(7);
        long t = Util.getMeasuringTimeMs();
        for (int i = 0; i < 150; i++) {
            int speed = 1 + r.nextInt(3);
            int x = (int) ((r.nextInt(4000) + t * speed / 100) % Math.max(width, 1));
            int y = r.nextInt(Math.max(height, 1));
            ctx.fill(x, y, x + 1, y + 1, speed == 3 ? 0xFFFFFFFF : 0x99D8B4FF);
        }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int cx = width / 2;
        ctx.drawCenteredTextWithShadow(textRenderer, "BigDog Visuals", cx, 30, 0xFFC77DFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Look different. Hit different.", cx, 44, 0xFFFFFFFF);
        button(ctx, mx, my, 70, "Custom Crosshair", BigDog.crosshair);
        button(ctx, mx, my, 100, "Fullbright", BigDog.fullbright);
    }

    private boolean over(double mx, double my, int y) {
        return mx >= width / 2 - 80 && mx < width / 2 + 80 && my >= y && my < y + 22;
    }

    private void button(DrawContext ctx, int mx, int my, int y, String name, boolean on) {
        int x = width / 2 - 80;
        if (over(mx, my, y)) ctx.fill(x - 2, y - 2, x + 162, y + 24, 0x66B45CFF);
        ctx.fill(x, y, x + 160, y + 22, on ? 0xFF6A1FB5 : 0xFF17101F);
        ctx.drawCenteredTextWithShadow(textRenderer, name + (on ? ": ON" : ": OFF"), width / 2, y + 7, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            if (over(click.x(), click.y(), 70)) { BigDog.crosshair = !BigDog.crosshair; return true; }
            if (over(click.x(), click.y(), 100)) { BigDog.fullbright = !BigDog.fullbright; return true; }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldPause() { return false; }
}
