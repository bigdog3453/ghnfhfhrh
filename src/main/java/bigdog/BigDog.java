package bigdog;

import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.Identifier;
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
    public static final String[] SWING_NAMES = {"Normal", "Slow", "Smooth"};
    public static int swing = 0;
    public static final String[] WEAPON_NAMES = {"Normal", "Katana", "Reaper Scythe", "Greatsword", "Dual Blades"};
    public static final String[] WEAPON_IDS = {"", "katana", "scythe", "greatsword", "blade"};
    public static int weapon = 0;
    public static boolean spin, blockhit, crosshair, tint, halo, horns;
    public static final String[] WING_NAMES = {"Off", "Angel", "Demon"};
    public static int wings = 0;
    public static final int INSPECT_TICKS = 40;
    public static int inspect = 0;
    private static boolean applied = false;

    @Override
    public void onInitializeClient() {
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bigdogvisuals.menu", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.MISC));

        KeyBinding inspectKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bigdogvisuals.inspect", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V, KeyBinding.Category.MISC));

        HudElementRegistry.addLast(Identifier.of("bigdogvisuals", "overlay"), (ctx, counter) -> {
            int w = ctx.getScaledWindowWidth();
            int h = ctx.getScaledWindowHeight();
            MinecraftClient mc = MinecraftClient.getInstance();
            if (tint && mc.player != null && mc.player.hurtTime > 0) ctx.fill(0, 0, w, h, 0x449D4EDD);
            if (crosshair) {
                int x = w / 2;
                int y = h / 2;
                int c = 0xFFB45CFF;
                ctx.fill(x - 6, y, x - 2, y + 1, c);
                ctx.fill(x + 3, y, x + 7, y + 1, c);
                ctx.fill(x, y - 6, x + 1, y - 2, c);
                ctx.fill(x, y + 3, x + 1, y + 7, c);
            }
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && particle > 0 && !player.isSpectator()) burst(entity);
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.wasPressed()) client.setScreen(new MenuScreen());
            while (inspectKey.wasPressed()) inspect = INSPECT_TICKS;
            if (inspect > 0) inspect--;
            if (client.player == null) return;
            if (client.world != null && !client.options.getPerspective().isFirstPerson()
                    && !client.player.isInvisible() && client.player.age % 3 == 0) cosmetics(client);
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

    // Cosmetics are drawn with coloured dust. x = right, y = up, z = behind
    private static void dot(MinecraftClient mc, int color, double x, double y, double z) {
        double yaw = Math.toRadians(mc.player.bodyYaw);
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        mc.world.addParticleClient(new DustParticleEffect(color, 0.5f),
                mc.player.getX() - cos * x + sin * z,
                mc.player.getY() + y - (mc.player.isSneaking() ? 0.25 : 0),
                mc.player.getZ() - sin * x - cos * z,
                0, 0, 0);
    }

    private static void cosmetics(MinecraftClient mc) {
        if (halo) {
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                dot(mc, 0xFFD84D, Math.cos(a) * 0.32, 2.15, Math.sin(a) * 0.32);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            if (horns) {
                for (int i = 0; i < 4; i++) dot(mc, 0xC1121F, side * (0.18 + i * 0.04), 1.85 + i * 0.08, 0);
            }
            if (wings > 0) {
                int color = wings == 1 ? 0xFFFFFF : 0x5A189A;
                for (int i = 1; i <= 8; i++) {
                    double out = i * 0.13;
                    double top = 1.35 + Math.sin(i / 8.0 * Math.PI) * 0.4;
                    double length = wings == 1 ? 0.2 + i * 0.07 : (i % 3 == 0 ? 0.8 : 0.35);
                    for (double d = 0; d <= length; d += 0.15) dot(mc, color, side * out, top - d, 0.3);
                }
            }
        }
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
