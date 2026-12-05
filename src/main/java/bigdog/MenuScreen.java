package bigdog;

import java.util.Random;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

public class MenuScreen extends Screen {
    private static final Identifier BACKDROP = Identifier.of("bigdogvisuals", "textures/gui/dusk_backdrop.png");

    public MenuScreen() { super(Text.literal("BigDog Visuals")); }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, BACKDROP, 0, 0, 0f, 0f, width, height, width, height);
        Random r = new Random(7);
        long t = Util.getMeasuringTimeMs();
        for (int i = 0; i < 150; i++) {
            int speed = 1 + r.nextInt(3);
            int x = (int) ((r.nextInt(4000) + t * speed / 100) % Math.max(width, 1));
            int y = r.nextInt(Math.max(height, 1));
            ctx.fill(x, y, x + 1, y + 1, speed == 3 ? 0xFFFFFFFF : 0x99D8B4FF);
        }
    }

    private static final int W = 134, ROW = 15, GAP = 5, PER_COLUMN = 10, COLUMNS = 3;

    private int left(int column) { return width / 2 - (COLUMNS * W + (COLUMNS - 1) * GAP) / 2 + column * (W + GAP); }

    private int top() { return Math.max(2, (height - ROW * (PER_COLUMN + 1)) / 2); }

    private int rowAt(double mx, double my) {
        if (my < top() + ROW) return -1;
        int row = (int) ((my - top() - ROW) / ROW);
        if (row >= PER_COLUMN) return -1;
        for (int column = 0; column < COLUMNS; column++) {
            if (mx >= left(column) && mx < left(column) + W) {
                int i = column * PER_COLUMN + row;
                return i < Modules.ALL.size() ? i : -1;
            }
        }
        return -1;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int y = top();
        for (int column = 0; column < COLUMNS; column++) {
            int x = left(column);
            ctx.fill(x, y, x + W, y + ROW * (PER_COLUMN + 1) + 2, 0xF0161922);
            ctx.drawTextWithShadow(textRenderer, column == 0 ? "Visuals" : column == 1 ? "More" : "Effects", x + 8, y + 4, 0xFFFFFFFF);
        }
        int hover = rowAt(mx, my);
        for (int i = 0; i < Modules.ALL.size(); i++) {
            Modules.Module m = Modules.ALL.get(i);
            int x = left(i / PER_COLUMN);
            int ry = y + ROW * (i % PER_COLUMN + 1);
            if (m.on().getAsBoolean()) ctx.fill(x + 3, ry + 1, x + W, ry + ROW, 0xFFD9731F);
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
