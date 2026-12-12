package bigdog;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

public class MenuScreen extends Screen {
    private static final Identifier BACKDROP = Identifier.of("bigdogvisuals", "textures/gui/dusk_backdrop.png");
    private static final String[] TITLES = {"Hand & Visuals", "Cosmetics", "World & ESP", "Combat", "Cheat"};
    private static final String[][] COLUMNS = {
            {"Hit Effects", "Swing Animation", "Old Blockhit", "Sword Skin", "Hand Pose", "3D Hand",
                    "Hand Aura", "Custom Glint", "Glint Speed", "Glint Size", "Fullbright", "Custom FOV"},
            {"Halo", "Devil Horns", "Wings", "Cape", "Cosmetic Glow", "Floating Orbs", "Trails",
                    "Jump Circles", "Custom Crosshair", "Damage Tint", "Sky Colours", "Sky"},
            {"Block ESP", "Storage ESP", "Block Boxes", "Storage Boxes", "Block Tracers", "Storage Tracers", "Block ESP Color",
                    "Storage ESP Color", "Tracer Width", "ESP Distance", "Cluster Highlight",
                    "Freecam (K)", "Free Look", "Zoom (hold C)", "Motion Blur", "Color Grading"},
            {"Auto Crystal", "Auto Anchor", "Safe Anchor", "Auto Totem"},
            {"Fly", "Fly Speed", "Boat Fly", "TP Forward", "Click Teleport", "Ancient Debris", "Debris Tracers", "YART Amethyst Finder", "YART Chunk Finder", "Chunk Scan Radius", "Chunk Threshold"}};

    private static final int W = 144, ROW = 17, GAP = 7, HEAD = 22, TITLE = 30;
    private static final int TOTAL_W = W * 5 + GAP * 4, TOTAL_H = TITLE + HEAD + ROW * 15 + 6;

    // Where each panel is, whether it is folded away, and which is in front
    private static final Panels PANELS = new Panels(W + GAP, TITLE);
    private int dragging = -1;
    private float grabX, grabY;
    private Modules.Module editing;

    // 0..1 per module, for the sliding switches and hover glow
    private final Map<String, Float> lit = new HashMap<>();
    private final Map<String, Float> hovered = new HashMap<>();
    private final long opened = Util.getMeasuringTimeMs();
    private long lastFrame = opened;

    public MenuScreen() { super(Text.literal("BigDog Client")); }

    private static Modules.Module find(String name) {
        for (Modules.Module m : Modules.ALL) if (m.name().equals(name)) return m;
        return null;
    }

    // Shrinks the whole menu on small windows
    private float zoom() { return Math.min(0.72f, Math.min(width / (TOTAL_W + 12f), height / (TOTAL_H + 12f))); }
    private float originX() { return (width - TOTAL_W * zoom()) / 2f; }
    private float originY() { return (height - TOTAL_H * zoom()) / 2f; }

    private static int alpha(int rgb, float a) {
        return (int) (Math.max(0f, Math.min(1f, a)) * 255f) << 24 | (rgb & 0xFFFFFF);
    }

    private static int blend(int from, int to, float t) {
        int r = (int) ((from >> 16 & 255) + ((to >> 16 & 255) - (from >> 16 & 255)) * t);
        int g = (int) ((from >> 8 & 255) + ((to >> 8 & 255) - (from >> 8 & 255)) * t);
        int b = (int) ((from & 255) + ((to & 255) - (from & 255)) * t);
        return r << 16 | g << 8 | b;
    }

    // A rectangle with softened corners
    private static void round(DrawContext ctx, int x0, int y0, int x1, int y1, int colour) {
        ctx.fill(x0 + 2, y0, x1 - 2, y0 + 1, colour);
        ctx.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, colour);
        ctx.fill(x0, y0 + 2, x1, y1 - 2, colour);
        ctx.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, colour);
        ctx.fill(x0 + 2, y1 - 1, x1 - 2, y1, colour);
    }

    private static void glow(DrawContext ctx, int x0, int y0, int x1, int y1, float strength) {
        for (int i = 4; i >= 1; i--) {
            round(ctx, x0 - i, y0 - i, x1 + i, y1 + i, alpha(0x9D4EDD, strength * 0.07f * (5 - i)));
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, BACKDROP, 0, 0, 0f, 0f, width, height, width, height);
        ctx.fillGradient(0, 0, width, height, 0xE0160828, 0xF0050308); // purple to black
        Random r = new Random(7);
        long t = Util.getMeasuringTimeMs();
        for (int i = 0; i < 110; i++) {
            int speed = 1 + r.nextInt(3);
            int x = (int) ((r.nextInt(4000) + t * speed / 100) % Math.max(width, 1));
            int y = r.nextInt(Math.max(height, 1));
            float twinkle = 0.35f + 0.35f * (float) Math.sin(t / 300.0 + i);
            ctx.fill(x, y, x + 1, y + 1, alpha(speed == 3 ? 0xFFFFFF : 0xC79BFF, twinkle + 0.1f));
        }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        long now = Util.getMeasuringTimeMs();
        float step = Math.min(1f, (now - lastFrame) / 90f);
        lastFrame = now;
        float in = Math.min(1f, (now - opened) / 280f);
        float ease = 1f - (1f - in) * (1f - in) * (1f - in);
        float zoom = zoom();
        float lx = (mx - originX()) / zoom, ly = (my - originY()) / zoom;
        float pulse = 0.8f + 0.2f * (float) Math.sin(now / 400.0);

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(originX(), originY());
        ctx.getMatrices().scale(zoom, zoom);

        // Title
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(TOTAL_W / 2f, 2f);
        ctx.getMatrices().scale(2f, 2f);
        ctx.drawCenteredTextWithShadow(textRenderer, "BigDog Client", 0, 0, 0xFFE9D5FF);
        ctx.getMatrices().popMatrix();
        ctx.drawCenteredTextWithShadow(textRenderer, "Look different. Hit different.", TOTAL_W / 2, 20, 0xFF9D7BC8);

        for (int column : PANELS.order) {
            int x = PANELS.x[column];
            int rows = PANELS.folded[column] ? 0 : COLUMNS[column].length;
            ctx.createNewRootLayer(); // so a panel in front covers the one behind
            // each panel slides up a little after the one before
            float own = Math.max(0f, Math.min(1f, ease * 1.4f - column * 0.15f));
            int top = PANELS.y[column] + (int) ((1f - own) * 24f);
            int bottom = top + HEAD + ROW * rows + (rows > 0 ? 4 : -3);
            glow(ctx, x, top, x + W, bottom, 0.8f * pulse * own);
            round(ctx, x, top, x + W, bottom, 0xF0120C1E);
            round(ctx, x, top, x + W, top + HEAD - 3, 0xFF2A1248);
            ctx.fill(x + 8, top + HEAD - 3, x + W - 8, top + HEAD - 2, alpha(0xB86BFF, pulse));
            ctx.drawCenteredTextWithShadow(textRenderer, TITLES[column], x + W / 2, top + 6, 0xFFFFFFFF);
            ctx.drawTextWithShadow(textRenderer, PANELS.folded[column] ? "+" : "-", x + W - 12, top + 6, 0xFFC99BFF);

            for (int i = 0; i < rows; i++) {
                Modules.Module m = find(COLUMNS[column][i]);
                if (m == null) continue;
                int y = top + HEAD + i * ROW;
                boolean over = column == panelAt(lx, ly) && ly >= y && ly < y + ROW;
                float on = approach(lit, m.name(), m.on().getAsBoolean() ? 1f : 0f, step);
                float hover = approach(hovered, m.name(), over ? 1f : 0f, step);

                if (on > 0.02f || hover > 0.02f) {
                    round(ctx, x + 4, y + 1, x + W - 4, y + ROW - 1,
                            alpha(blend(0x3A2A55, 0x6B24B8, on), Math.max(on * 0.75f, hover * 0.6f)));
                }
                ctx.fill(x + 4, y + 4, x + 6, y + ROW - 4, alpha(0xD9A8FF, on));

                int textX = x + 10 + (int) (hover * 2f);
                ctx.drawTextWithShadow(textRenderer, m.name(), textX, y + 5,
                        0xFF000000 | blend(0xA99FBC, 0xFFFFFF, Math.max(on, hover)));

                String label = m.label().get();
                if (label.length() > m.name().length() + 2) { // a choice: show its value on the right
                    String value = label.substring(m.name().length() + 2);
                    ctx.drawTextWithShadow(textRenderer, value, x + W - 8 - textRenderer.getWidth(value), y + 5,
                            0xFF000000 | blend(0x6F6486, 0xE7C6FF, on));
                } else { // a switch
                    int sx = x + W - 24, sy = y + 5;
                    round(ctx, sx, sy, sx + 16, sy + 7, 0xFF000000 | blend(0x332A44, 0xA855F7, on));
                    int knob = sx + 1 + (int) (on * 9f);
                    ctx.fill(knob, sy + 1, knob + 5, sy + 6, 0xFFFFFFFF);
                }
            }
        }
        if (editing != null) {
            int ew = 190, eh = 76, ex = (TOTAL_W - ew) / 2, ey = (TOTAL_H - eh) / 2;
            round(ctx, ex - 3, ey - 3, ex + ew + 3, ey + eh + 3, 0xFF9D4EDD);
            round(ctx, ex, ey, ex + ew, ey + eh, 0xFF171020);
            ctx.drawCenteredTextWithShadow(textRenderer, "EDIT MODULE", ex + ew / 2, ey + 8, 0xFFE9D5FF);
            ctx.drawCenteredTextWithShadow(textRenderer, editing.name(), ex + ew / 2, ey + 25, 0xFFFFFFFF);
            String editValue = editing.label().get();
            if (editValue.equals(editing.name())) editValue = editing.on().getAsBoolean() ? "Enabled" : "Disabled";
            ctx.drawCenteredTextWithShadow(textRenderer, editValue, ex + ew / 2, ey + 39, 0xFFC7B5DA);
            ctx.drawCenteredTextWithShadow(textRenderer, "Left-click here to change  •  Right-click to close",
                    ex + ew / 2, ey + 57, 0xFF9D7BC8);
        }
        ctx.drawCenteredTextWithShadow(textRenderer, "Drag a title to move it. Right-click a module to edit it; right-click a title to fold it.",
                TOTAL_W / 2, TOTAL_H + 4, 0xFF7C6B99);
        ctx.getMatrices().popMatrix();
    }

    // The front-most panel under the mouse, or -1
    private int panelAt(float x, float y) {
        for (int i = PANELS.order.length - 1; i >= 0; i--) {
            int c = PANELS.order[i];
            int rows = PANELS.folded[c] ? 0 : COLUMNS[c].length;
            if (x >= PANELS.x[c] && x < PANELS.x[c] + W && y >= PANELS.y[c] && y < PANELS.y[c] + HEAD + ROW * rows) {
                return c;
            }
        }
        return -1;
    }

    private static float approach(Map<String, Float> map, String key, float target, float step) {
        float value = map.getOrDefault(key, 0f);
        value += (target - value) * step;
        map.put(key, value);
        return value;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        float x = (float) (click.x() - originX()) / zoom();
        float y = (float) (click.y() - originY()) / zoom();
        if (editing != null) {
            if (click.button() == 1) { editing = null; return true; }
            int ew = 190, eh = 76, ex = (TOTAL_W - ew) / 2, ey = (TOTAL_H - eh) / 2;
            if (x >= ex && x <= ex + ew && y >= ey && y <= ey + eh) {
                editing.click().run();
                return true;
            }
            editing = null;
            return true;
        }
        int column = panelAt(x, y);
        if (column >= 0) {
            PANELS.toFront(column);
            if (y < PANELS.y[column] + HEAD) { // the title bar
                if (click.button() == 1) {
                    PANELS.folded[column] = !PANELS.folded[column];
                    PANELS.save();
                } else if (click.button() == 0) {
                    dragging = column;
                    grabX = x - PANELS.x[column];
                    grabY = y - PANELS.y[column];
                }
                return true;
            }
            int row = (int) ((y - PANELS.y[column] - HEAD) / ROW);
            if (!PANELS.folded[column] && row < COLUMNS[column].length) {
                Modules.Module m = find(COLUMNS[column][row]);
                if (m != null) {
                    if (click.button() == 1) editing = m;
                    else if (click.button() == 0) m.click().run();
                }
            }
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging < 0) return super.mouseDragged(click, offsetX, offsetY);
        float zoom = zoom();
        float x = (float) (click.x() - originX()) / zoom - grabX;
        float y = (float) (click.y() - originY()) / zoom - grabY;
        // keep the title bar on screen
        PANELS.x[dragging] = Math.round(Math.max(-originX() / zoom, Math.min((width - originX()) / zoom - W, x)));
        PANELS.y[dragging] = Math.round(Math.max(-originY() / zoom, Math.min((height - originY()) / zoom - HEAD, y)));
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging >= 0) {
            dragging = -1;
            PANELS.save();
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean shouldPause() { return false; }
}
