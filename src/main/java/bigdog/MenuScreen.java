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
        ctx.drawCenteredTextWithShadow(textRenderer, "BigDog Visuals", cx, 22, 0xFFC77DFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Look different. Hit different.", cx, 36, 0xFFFFFFFF);
        String[] names = labels();
        for (int i = 0; i < names.length; i++) button(ctx, mx, my, i, names[i]);
    }

    private int left(int i) { return width / 2 - 154 + (i % 2) * 158; }

    private int top(int i) { return 60 + (i / 2) * 26; }

    private boolean over(double mx, double my, int i) {
        return mx >= left(i) && mx < left(i) + 150 && my >= top(i) && my < top(i) + 20;
    }

    private String[] labels() {
        return new String[] {
            "Particles: " + BigDog.PARTICLE_NAMES[BigDog.particle], "Fullbright: " + onOff(BigDog.fullbright),
            "Swing: " + BigDog.SWING_NAMES[BigDog.swing], "Sword: " + BigDog.WEAPON_NAMES[BigDog.weapon],
            "Spin: " + onOff(BigDog.spin), "Old Blockhit: " + onOff(BigDog.blockhit),
            "Crosshair: " + onOff(BigDog.crosshair), "Damage Tint: " + onOff(BigDog.tint),
            "Halo: " + onOff(BigDog.halo), "Devil Horns: " + onOff(BigDog.horns),
            "Wings: " + BigDog.WING_NAMES[BigDog.wings]
        };
    }

    private static String onOff(boolean b) { return b ? "ON" : "OFF"; }

    private void button(DrawContext ctx, int mx, int my, int i, String name) {
        int x = left(i);
        int y = top(i);
        int pulse = 60 + (int) (40 * Math.sin(Util.getMeasuringTimeMs() / 200.0));
        if (over(mx, my, i)) ctx.fill(x - 2, y - 2, x + 152, y + 22, (pulse << 24) | 0xB45CFF);
        ctx.fill(x, y, x + 150, y + 20, name.endsWith("OFF") || name.endsWith("Off") || name.endsWith("Normal") ? 0xFF17101F : 0xFF6A1FB5);
        ctx.drawCenteredTextWithShadow(textRenderer, name, x + 75, y + 6, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (int i = 0; i < labels().length; i++) {
                if (!over(click.x(), click.y(), i)) continue;
                switch (i) {
                    case 0 -> BigDog.particle = (BigDog.particle + 1) % BigDog.PARTICLE_NAMES.length;
                    case 1 -> BigDog.fullbright = !BigDog.fullbright;
                    case 2 -> BigDog.swing = (BigDog.swing + 1) % BigDog.SWING_NAMES.length;
                    case 3 -> BigDog.weapon = (BigDog.weapon + 1) % BigDog.WEAPON_NAMES.length;
                    case 4 -> BigDog.spin = !BigDog.spin;
                    case 5 -> BigDog.blockhit = !BigDog.blockhit;
                    case 6 -> BigDog.crosshair = !BigDog.crosshair;
                    case 7 -> BigDog.tint = !BigDog.tint;
                    case 8 -> BigDog.halo = !BigDog.halo;
                    case 9 -> BigDog.horns = !BigDog.horns;
                    default -> BigDog.wings = (BigDog.wings + 1) % BigDog.WING_NAMES.length;
                }
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldPause() { return false; }
}
