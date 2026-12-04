package bigdog;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class BigDog implements ClientModInitializer {
    public static boolean crosshair = true;
    public static boolean fullbright = false;
    private static boolean applied = false;

    @Override
    public void onInitializeClient() {
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bigdogvisuals.menu", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.wasPressed()) client.setScreen(new MenuScreen());
            if (client.player == null) return;
            if (fullbright) {
                client.player.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
                applied = true;
            } else if (applied) {
                client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
                applied = false;
            }
        });

        // Drawn on top of the normal crosshair
        HudElementRegistry.addLast(Identifier.of("bigdogvisuals", "crosshair"), (ctx, tick) -> {
            if (!crosshair) return;
            int x = ctx.getScaledWindowWidth() / 2;
            int y = ctx.getScaledWindowHeight() / 2;
            int c = 0xFFB45CFF;
            ctx.fill(x - 6, y, x - 2, y + 1, c);
            ctx.fill(x + 3, y, x + 7, y + 1, c);
            ctx.fill(x, y - 6, x + 1, y - 2, c);
            ctx.fill(x, y + 3, x + 1, y + 7, c);
        });
    }
}
