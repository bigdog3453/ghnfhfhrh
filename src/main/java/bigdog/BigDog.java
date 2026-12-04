package bigdog;

import java.util.Random;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.util.ActionResult;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import org.lwjgl.glfw.GLFW;

public class BigDog implements ClientModInitializer {
    public static final String[] PARTICLE_NAMES = {"Off", "Stars", "Fire", "Sakura", "Lightning", "Hearts"};
    public static int particle = 1;
    public static boolean fullbright = false;
    private static boolean applied = false;

    @Override
    public void onInitializeClient() {
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bigdogvisuals.menu", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && particle > 0 && !player.isSpectator()) burst(entity);
            return ActionResult.PASS;
        });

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

    }

    private static void burst(Entity target) {
        ClientWorld world = MinecraftClient.getInstance().world;
        if (world == null) return;
        SimpleParticleType type = switch (particle) {
            case 1 -> ParticleTypes.END_ROD;
            case 2 -> ParticleTypes.FLAME;
            case 3 -> ParticleTypes.CHERRY_LEAVES;
            case 4 -> ParticleTypes.ELECTRIC_SPARK;
            default -> ParticleTypes.HEART;
        };
        Random r = new Random();
        for (int n = 0; n < 15; n++) {
            world.addParticleClient(type,
                    target.getX() + r.nextDouble() - 0.5,
                    target.getY() + r.nextDouble() * target.getHeight(),
                    target.getZ() + r.nextDouble() - 0.5,
                    (r.nextDouble() - 0.5) * 0.15, r.nextDouble() * 0.1, (r.nextDouble() - 0.5) * 0.15);
        }
    }
}
