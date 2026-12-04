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

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int cx = width / 2;
        ctx.drawCenteredTextWithShadow(textRenderer, "BigDog Visuals", cx, 30, 0xFFC77DFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Look different. Hit different.", cx, 44, 0xFFFFFFFF);
        button(ctx, mx, my, 70, "Hit Particles: " + BigDog.PARTICLE_NAMES[BigDog.particle], BigDog.particle > 0);
        button(ctx, mx, my, 130, "Swing: " + BigDog.SWING_NAMES[BigDog.swing], BigDog.swing > 0);
        button(ctx, mx, my, 160, "Sword: " + BigDog.WEAPON_NAMES[BigDog.weapon], BigDog.weapon > 0);
        button(ctx, mx, my, 100, "Fullbright: " + (BigDog.fullbright ? "ON" : "OFF"), BigDog.fullbright);
    }

    private boolean over(double mx, double my, int y) {
        return mx >= width / 2 - 80 && mx < width / 2 + 80 && my >= y && my < y + 22;
    }

    private void button(DrawContext ctx, int mx, int my, int y, String name, boolean on) {
        int x = width / 2 - 80;
        int pulse = 60 + (int) (40 * Math.sin(Util.getMeasuringTimeMs() / 200.0));
        if (over(mx, my, y)) {
            ctx.fill(x - 4, y - 4, x + 164, y + 26, (pulse / 2 << 24) | 0xB45CFF);
            ctx.fill(x - 2, y - 2, x + 162, y + 24, (pulse << 24) | 0xB45CFF);
        }
        ctx.fill(x, y, x + 160, y + 22, on ? 0xFF6A1FB5 : 0xFF17101F);
        ctx.drawCenteredTextWithShadow(textRenderer, name, width / 2, y + 7, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            if (over(click.x(), click.y(), 70)) { BigDog.particle = (BigDog.particle + 1) % BigDog.PARTICLE_NAMES.length; return true; }
            if (over(click.x(), click.y(), 130)) { BigDog.swing = (BigDog.swing + 1) % BigDog.SWING_NAMES.length; return true; }
            if (over(click.x(), click.y(), 160)) { BigDog.weapon = (BigDog.weapon + 1) % BigDog.WEAPON_NAMES.length; return true; }
            if (over(click.x(), click.y(), 100)) { BigDog.fullbright = !BigDog.fullbright; return true; }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldPause() { return false; }
}
