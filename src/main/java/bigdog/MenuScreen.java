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
        for (int i = 0; i < 6; i++) {
            int nx = r.nextInt(Math.max(width, 1));
            int ny = r.nextInt(Math.max(height, 1));
            for (int s = 60; s > 10; s -= 10) disc(ctx, nx, ny, s, 0x0A8A2BE2);
        }
        planet(ctx, t / 4000.0, 0.40, 14, 0xFF9D4EDD);
        planet(ctx, -t / 6000.0 + 2, 0.46, 9, 0xFF4CC9F0);
        planet(ctx, t / 9000.0 + 4, 0.34, 6, 0xFFFF70A6);
        for (int i = 0; i < 150; i++) {
            int speed = 1 + r.nextInt(3);
            int x = (int) ((r.nextInt(4000) + t * speed / 100) % Math.max(width, 1));
            int y = r.nextInt(Math.max(height, 1));
            ctx.fill(x, y, x + 1, y + 1, speed == 3 ? 0xFFFFFFFF : 0x99D8B4FF);
        }
    }

    private void planet(DrawContext ctx, double angle, double orbit, int size, int color) {
        int x = width / 2 + (int) (Math.cos(angle) * width * orbit);
        int y = height / 2 + (int) (Math.sin(angle) * height * orbit);
        disc(ctx, x, y, size + 4, (color & 0x00FFFFFF) | 0x33000000);
        disc(ctx, x, y, size, color);
        disc(ctx, x - size / 3, y - size / 3, size / 3, 0x55FFFFFF);
    }

    private void disc(DrawContext ctx, int cx, int cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int dx = (int) Math.sqrt(radius * radius - dy * dy);
            ctx.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }

    private static final int W = 140, ROW = 15;

    private int left() { return width / 2 - W / 2; }

    private int top() { return Math.max(2, (height - ROW * (Modules.ALL.size() + 1)) / 2); }

    private int rowAt(double mx, double my) {
        if (mx < left() || mx >= left() + W || my < top() + ROW) return -1;
        int i = (int) ((my - top() - ROW) / ROW);
        return i < Modules.ALL.size() ? i : -1;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int x = left(), y = top();
        ctx.fill(x, y, x + W, y + ROW * (Modules.ALL.size() + 1) + 2, 0xF0161922);
        ctx.drawTextWithShadow(textRenderer, "Visuals", x + 8, y + 4, 0xFFFFFFFF);
        int hover = rowAt(mx, my);
        for (int i = 0; i < Modules.ALL.size(); i++) {
            Modules.Module m = Modules.ALL.get(i);
            int ry = y + ROW * (i + 1);
            if (m.on().getAsBoolean()) ctx.fill(x + 3, ry + 1, x + W, ry + ROW, 0xFF2F6FED);
            if (i == hover) ctx.fill(x + 3, ry + 1, x + W, ry + ROW, 0x33FFFFFF);
            ctx.drawTextWithShadow(textRenderer, m.label().get(), x + 9, ry + 4, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int i = rowAt(click.x(), click.y());
        if (click.button() == 0 && i >= 0) {
            Modules.ALL.get(i).click().run();
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldPause() { return false; }
}
