package bigdog;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.util.Identifier;

/** Shared Poppins typography for BigDog's own interface and HUD. */
public final class BigDogFont {
    private static final Identifier BODY = Identifier.of("bigdogvisuals", "body");
    private static final Identifier BRAND = Identifier.of("bigdogvisuals", "brand");

    private BigDogFont() {}

    public static Text text(String value) {
        return Text.literal(value).styled(style -> style.withFont(new StyleSpriteSource.Font(BODY)));
    }

    public static Text brand(String value) {
        return Text.literal(value).styled(style -> style.withFont(new StyleSpriteSource.Font(BRAND)));
    }

    public static int width(TextRenderer renderer, String value) {
        return renderer.getWidth(text(value));
    }

    public static int brandWidth(TextRenderer renderer, String value) {
        return renderer.getWidth(brand(value));
    }

    public static void draw(DrawContext ctx, TextRenderer renderer, String value, int x, int y, int color) {
        ctx.drawTextWithShadow(renderer, text(value), x, y, color);
    }

    public static void drawCentered(DrawContext ctx, TextRenderer renderer, String value, int x, int y, int color) {
        ctx.drawCenteredTextWithShadow(renderer, text(value), x, y, color);
    }

    public static void drawBrandCentered(DrawContext ctx, TextRenderer renderer, String value, int x, int y, int color) {
        ctx.drawCenteredTextWithShadow(renderer, brand(value), x, y, color);
    }
}
