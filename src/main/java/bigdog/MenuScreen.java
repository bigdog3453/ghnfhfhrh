package bigdog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.input.CharInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Orchard-inspired BigDog menu. Existing module instances remain the source of truth. */
public class MenuScreen extends Screen {
    private static final int SIDEBAR = 154;
    private static final String[] NAV = {"Combat", "Movement", "Player", "Render", "Hud", "Editor", "Configs", "Themes", "Settings"};
    private static final Map<String, Integer> BINDS = new HashMap<>();
    private static final Set<Integer> HELD_BINDS = new HashSet<>();
    private static final int BG = 0xFF171923, CARD = 0xFF2B2F3C;
    private static final int MUTED = 0xFF9297A8, ACCENT = 0xFFE35BCB, ACCENT2 = 0xFF9B59D0;

    private String page = "Combat";
    private String search = "";
    private boolean searching;
    private String waitingForBind;
    private int scroll;

    public MenuScreen() { super(Text.literal("BigDogVisuals")); }

    /** Poll custom module binds while the game is running. */
    public static void tickBinds(MinecraftClient mc) {
        if (mc.getWindow() == null || mc.currentScreen instanceof MenuScreen) return;
        for (Map.Entry<String, Integer> entry : BINDS.entrySet()) {
            int key = entry.getValue();
            boolean down = InputUtil.isKeyPressed(mc.getWindow(), key);
            if (down && HELD_BINDS.add(key)) {
                for (Modules.Module module : Modules.ALL) {
                    if (module.name().equals(entry.getKey())) { module.click().run(); break; }
                }
            } else if (!down) HELD_BINDS.remove(key);
        }
    }

    private static String category(Modules.Module m) {
        String n = m.name().toLowerCase(Locale.ROOT);
        if (n.contains("chunk") || n.contains("cluster") || n.contains("block esp") || n.contains("storage")) return "Render";
        if (n.contains("freecam") || n.contains("zoom") || n.contains("fov") || n.contains("motion blur")) return "Movement";
        if (n.contains("halo") || n.contains("horn") || n.contains("wing") || n.contains("cape") || n.contains("cosmetic") || n.contains("orb") || n.contains("trail")) return "Player";
        if (n.contains("crosshair") || n.contains("damage tint") || n.contains("fullbright")) return "Hud";
        if (n.contains("hit") || n.contains("swing") || n.contains("sword") || n.contains("glint") || n.contains("hand") || n.contains("particle")) return "Combat";
        return "Render";
    }

    private List<Modules.Module> visibleModules() {
        List<Modules.Module> result = new ArrayList<>();
        for (Modules.Module m : Modules.ALL) {
            if (!category(m).equals(page)) continue;
            if (!search.isBlank() && !m.name().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))) continue;
            result.add(m);
        }
        return result;
    }

    private static void rounded(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 3, y, x + w - 3, y + h, color);
        ctx.fill(x, y + 3, x + w, y + h - 3, color);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, BG);
        ctx.fillGradient(0, 0, width, height, 0xFF1A1C27, 0xFF171923);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int w = Math.min(900, width - 24), h = Math.min(560, height - 24);
        int x = (width - w) / 2, y = (height - h) / 2;
        int contentX = x + SIDEBAR + 20;
        int contentW = w - SIDEBAR - 38;

        rounded(ctx, x, y, w, h, 0xFF10121A);
        ctx.fill(x, y, x + SIDEBAR, y + h, 0xFF1D202B);
        ctx.fill(x + SIDEBAR - 1, y, x + SIDEBAR, y + h, 0xFF303442);

        // Reuse the BigDog title-screen wordmark styling in the GUI header.
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x + 19, y + 14);
        ctx.getMatrices().scale(1.35f, 1.35f);
        String brand = "BigDog Client";
        int brandWidth = textRenderer.getWidth(brand);
        ctx.drawText(textRenderer, brand, 1, 1, 0xFF9D4EDD, false);
        ctx.drawTextWithShadow(textRenderer, brand, 0, 0, 0xFFFFFFFF);
        ctx.getMatrices().popMatrix();
        ctx.drawText(textRenderer, "VISUALS  /  CLIENT", x + 20, y + 37, MUTED, false);
        rounded(ctx, x + 12, y + 60, SIDEBAR - 24, 27, 0xFF303440);
        ctx.drawText(textRenderer, search.isEmpty() ? "Search modules..." : search, x + 22, y + 69, 0xFFB8BBC8, false);

        int navY = y + 104;
        for (String item : NAV) {
            boolean selected = page.equals(item);
            if (selected) rounded(ctx, x + 10, navY - 4, SIDEBAR - 20, 29, 0xFF43244F);
            ctx.drawTextWithShadow(textRenderer, item, x + 25, navY + 5, selected ? 0xFFFFFFFF : MUTED);
            navY += 34;
        }
        ctx.drawText(textRenderer, "UNLOAD", x + 22, y + h - 25, 0xFFE06A7C, false);

        ctx.drawTextWithShadow(textRenderer, page, contentX, y + 18, 0xFFF1F1F5);
        ctx.drawText(textRenderer, "BigDogVisuals  •  " + Modules.ALL.size() + " modules", contentX, y + 39, MUTED, false);
        rounded(ctx, contentX, y + 58, contentW, 27, 0xFF242834);
        ctx.drawText(textRenderer, search.isEmpty() ? "Search this category..." : search, contentX + 10, y + 67, MUTED, false);

        if (page.equals("Configs") || page.equals("Themes") || page.equals("Settings") || page.equals("Editor")) {
            rounded(ctx, contentX, y + 105, contentW, 90, CARD);
            String description = switch (page) {
                case "Configs" -> "Config profiles will keep your module settings together.";
                case "Themes" -> "Theme controls for the BigDogVisuals interface.";
                case "Settings" -> "General client and menu settings.";
                default -> "Module editor.";
            };
            ctx.drawTextWithShadow(textRenderer, page, contentX + 14, y + 120, 0xFFF1F1F5);
            ctx.drawText(textRenderer, description, contentX + 14, y + 142, MUTED, false);
            ctx.drawText(textRenderer, "Existing modules and settings are preserved.", contentX + 14, y + 162, MUTED, false);
            return;
        }

        List<Modules.Module> modules = visibleModules();
        int cardW = (contentW - 12) / 2;
        int cardH = 62, gapY = 10;
        int startY = y + 98;
        int rows = Math.max(1, (h - 115) / (cardH + gapY));
        int maxScroll = Math.max(0, modules.size() - rows * 2);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        for (int i = scroll; i < modules.size() && i < scroll + rows * 2; i++) {
            Modules.Module m = modules.get(i);
            int local = i - scroll;
            int col = local % 2, row = local / 2;
            int cx = contentX + col * (cardW + 12), cy = startY + row * (cardH + gapY);
            boolean enabled = m.on().getAsBoolean();
            rounded(ctx, cx, cy, cardW, cardH, enabled ? 0xFF343044 : CARD);
            if (enabled) ctx.fill(cx + 2, cy + 10, cx + 4, cy + cardH - 10, ACCENT);
            ctx.drawTextWithShadow(textRenderer, m.name(), cx + 13, cy + 11, 0xFFF1F1F5);
            String label = m.label().get();
            if (!label.equals(m.name())) ctx.drawText(textRenderer, label, cx + 13, cy + 31, MUTED, false);
            int bx = cx + cardW - 56, by = cy + 18;
            rounded(ctx, bx, by, 45, 25, waitingForBind != null && waitingForBind.equals(m.name()) ? 0xFF6B3D78 : 0xFF414554);
            String bindText = waitingForBind != null && waitingForBind.equals(m.name()) ? "Press" : "Bind";
            ctx.drawCenteredTextWithShadow(textRenderer, bindText, bx + 22, by + 8, 0xFFE4E4EC);
            int sx = cx + cardW - 20, sy = cy + 49;
            ctx.fill(sx, sy, sx + 10, sy + 4, enabled ? ACCENT2 : 0xFF555968);
        }
        if (modules.isEmpty()) ctx.drawText(textRenderer, "No modules found.", contentX + 8, startY + 12, MUTED, false);
        ctx.drawText(textRenderer, "Right Shift: menu  •  Click a card to toggle  •  Scroll to see more", contentX, y + h - 22, MUTED, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int w = Math.min(900, width - 24), h = Math.min(560, height - 24);
        int x = (width - w) / 2, y = (height - h) / 2;
        int mx = (int) click.x(), my = (int) click.y();
        if (mx >= x + 12 && mx < x + SIDEBAR - 12 && my >= y + 60 && my <= y + 87) {
            searching = true;
            return true;
        }
        if (mx >= x + 10 && mx < x + SIDEBAR - 10 && my >= y + 100 && my < y + h - 35) {
            int index = (my - (y + 100)) / 34;
            if (index >= 0 && index < NAV.length) { page = NAV[index]; scroll = 0; waitingForBind = null; return true; }
        }
        int contentX = x + SIDEBAR + 20, contentW = w - SIDEBAR - 38;
        if (my >= y + 58 && my <= y + 85 && mx >= contentX && mx <= contentX + contentW) { searching = true; return true; }
        if (page.equals("Configs") || page.equals("Themes") || page.equals("Settings") || page.equals("Editor")) return true;
        List<Modules.Module> modules = visibleModules();
        int cardW = (contentW - 12) / 2, cardH = 62, gapY = 10, startY = y + 98;
        int rows = Math.max(1, (h - 115) / (cardH + gapY));
        for (int i = scroll; i < modules.size() && i < scroll + rows * 2; i++) {
            int local = i - scroll, col = local % 2, row = local / 2;
            int cx = contentX + col * (cardW + 12), cy = startY + row * (cardH + gapY);
            if (mx >= cx && mx <= cx + cardW && my >= cy && my <= cy + cardH) {
                Modules.Module m = modules.get(i);
                int bx = cx + cardW - 56, by = cy + 18;
                if (mx >= bx && mx <= bx + 45 && my >= by && my <= by + 25) waitingForBind = m.name();
                else m.click().run();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (searching && input.isValidChar()) { search += input.asString(); scroll = 0; return true; }
        return super.charTyped(input);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int keyCode = input.key();
        if (waitingForBind != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) waitingForBind = null;
            else { BINDS.put(waitingForBind, keyCode); waitingForBind = null; }
            return true;
        }
        if (searching) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
                search = search.substring(0, search.length() - 1);
                scroll = 0;
            } else if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                searching = false;
            }
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll = Math.max(0, scroll - (int) Math.signum(verticalAmount) * 2);
        return true;
    }

    @Override public boolean shouldPause() { return false; }
}
