package bigdog;

import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.entity.EntityType;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.util.Identifier;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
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
    public static final String[] PARTICLE_NAMES = {"Off", "Stars", "Hearts", "Fire", "Sakura", "Lightning", "Cubes"};
    public static int particle = 1;
    public static boolean fullbright = false;
    public static boolean cosmeticGlow = true;
    public static final String[] ARM_NAMES = {"Off", "Stick Out", "Far Out", "Close"};
    public static int hand3d = 0;
    public static final String[] SWING_NAMES = {"Normal", "Slow", "Smooth", "Slash", "Chop", "Hook", "Double Tap", "Push"};
    public static int swing = 0;
    public static final String[] WEAPON_NAMES = {"Normal", "Katana", "Reaper Scythe", "Greatsword", "Dual Blades"};
    public static final String[] WEAPON_IDS = {"", "katana", "scythe", "greatsword", "blade"};
    public static int weapon = 0;
    public static boolean blockhit, tint, halo, horns, crosshair, jumpCircles;
    private static boolean wasOnGround = true;
    public static final String[] CAPE_NAMES = {"Off", "Galaxy", "Purple"};
    public static int cape = 0;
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

        KeyBinding zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bigdogvisuals.zoom", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_C, KeyBinding.Category.MISC));

        KeyBinding freecamKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bigdogvisuals.freecam", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K, KeyBinding.Category.MISC));

        KeyBinding freeLookKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bigdogvisuals.freelook", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_L, KeyBinding.Category.MISC));

        HudElementRegistry.addLast(Identifier.of("bigdogvisuals", "overlay"), (ctx, counter) -> {
            int w = ctx.getScaledWindowWidth();
            int h = ctx.getScaledWindowHeight();
            MinecraftClient mc = MinecraftClient.getInstance();
            if (tint && mc.player != null && mc.player.hurtTime > 0) ctx.fill(0, 0, w, h, 0x449D4EDD);
            if (crosshair) {
                int x = w / 2, y = h / 2, c = 0xFF4D8DFF;
                ctx.fill(x - 6, y, x - 2, y + 1, c);
                ctx.fill(x + 3, y, x + 7, y + 1, c);
                ctx.fill(x, y - 6, x + 1, y - 2, c);
                ctx.fill(x, y + 3, x + 1, y + 7, c);
            }
            if (mc.currentScreen != null || mc.options.hudHidden) return;
            EspFeatures.renderHud(ctx);
            SuspectChunkFinder.renderHud(ctx);
            if (EspFeatures.hasSpawner()) {
                String warning = "⚠ SPAWNER FOUND ⚠";
                int sw = BigDogFont.width(mc.textRenderer, warning);
                int sx = (w - sw) / 2;
                ctx.fill(sx - 10, 24, sx + sw + 10, 42, 0xDD650000);
                BigDogFont.draw(ctx, mc.textRenderer, warning, sx, 28, 0xFFFF4040);
            }
            // Top bar and a list of enabled modules
            String info = "BigDog Client  |  " + mc.getCurrentFps() + " fps";
            int iw = BigDogFont.width(mc.textRenderer, info);
            ctx.fill(w / 2 - iw / 2 - 6, 4, w / 2 + iw / 2 + 6, 18, 0xCC11131A);
            BigDogFont.drawCentered(ctx, mc.textRenderer, info, w / 2, 7, 0xFFFFFFFF);
            if (Freecam.isOn() || Freecam.isFreeLookOn()) {
                String cameraStatus = Freecam.isOn()
                        ? "FREECAM ON  |  WASD move  |  Space/Shift up/down  |  Sprint faster  |  K exit"
                        : "FREE LOOK ON  |  Mouse to look  |  L exit";
                ctx.fill(4, ChunkFinder.on ? 40 : 22,
                        12 + BigDogFont.width(mc.textRenderer, cameraStatus), ChunkFinder.on ? 54 : 36, 0xCC11131A);
                BigDogFont.draw(ctx, mc.textRenderer, cameraStatus, 8, ChunkFinder.on ? 43 : 25, 0xFF9FE8FF);
            }
            int y = 4;
            for (Modules.Module m : Modules.ALL.stream().filter(m -> m.on().getAsBoolean() && !m.name().equals("YART Amethyst Finder"))
                    .sorted((a, b) -> BigDogFont.width(mc.textRenderer, b.name()) - BigDogFont.width(mc.textRenderer, a.name())).toList()) {
                int tw = BigDogFont.width(mc.textRenderer, m.name());
                ctx.fill(w - tw - 8, y, w, y + 11, 0x99000000);
                BigDogFont.draw(ctx, mc.textRenderer, m.name(), w - tw - 4, y + 2, 0xFFFFFFFF);
                y += 11;
            }
        });

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (type == EntityType.PLAYER) helper.register(CosmeticsFeature.create(renderer));
        });

        WorldRenderEvents.BEFORE_TRANSLUCENT.register(context -> Effects.render(context.matrices(),
                context.consumers(), context.worldState().cameraRenderState.pos));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && particle > 0 && !player.isSpectator()) burst(entity);
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.wasPressed()) client.setScreen(new MenuScreen());
            while (inspectKey.wasPressed()) inspect = INSPECT_TICKS;
            if (inspect > 0) inspect--;
            Effects.zoomHeld = zoomKey.isPressed() && client.currentScreen == null;
            while (freecamKey.wasPressed()) {
                if (client.currentScreen == null) Freecam.toggle(client);
            }
            while (freeLookKey.wasPressed()) {
                if (client.currentScreen == null) Freecam.toggleFreeLook(client);
            }
            Freecam.tick(client);
            Effects.tick(client);
            PostFx.tick(client);
            ClusterHighlight.tick(client);
            ChunkFinder.tick(client);
            SuspectChunkFinder.tick(client);
            EspFeatures.tick(client);
            CombatModules.tick(client);
            CheatModules.tick(client);
            if (client.player == null) return;
            boolean onGround = client.player.isOnGround();
            if (jumpCircles && wasOnGround && !onGround && client.player.getVelocity().y > 0) {
                Effects.jump(client.player.getX(), client.player.getY(), client.player.getZ());
            }
            wasOnGround = onGround;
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

    // Hit burst movement ported from Anubis Client (4ldenz, GPL-3.0-only)
    private static void burst(Entity target) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientWorld world = mc.world;
        if (world == null || mc.player == null || !(target instanceof LivingEntity)) return;

        int shape, colour;
        double speed, gravity;
        float size;
        switch (particle) {
            case 1 -> { shape = Glow.STAR; colour = 0xFFD84A; speed = 4.0; gravity = 7; size = 0.28f; }
            case 2 -> { shape = Glow.HEART; colour = 0xFF3D6E; speed = 1.6; gravity = -1; size = 0.28f; }
            case 3 -> { shape = Glow.FLAME; colour = 0xFF7A1F; speed = 2.0; gravity = -3; size = 0.26f; }
            case 4 -> { shape = Glow.SAKURA; colour = 0xFF8FC8; speed = 2.4; gravity = 3; size = 0.26f; }
            case 5 -> { shape = Glow.BOLT; colour = 0x8FD8FF; speed = 5.0; gravity = 0; size = 0.34f; }
            default -> { shape = Glow.CUBE; colour = 0xB45CFF; speed = 4.5; gravity = 12; size = 0.1f; }
        }

        // Where the hit landed
        Box box = target.getBoundingBox();
        Vec3d from;
        if (mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() == target) {
            from = hit.getPos();
        } else {
            Vec3d eye = mc.player.getEyePos();
            from = new Vec3d(MathHelper.clamp(eye.x, box.minX, box.maxX),
                    MathHelper.clamp(eye.y, box.minY, box.maxY),
                    MathHelper.clamp(eye.z, box.minZ, box.maxZ));
        }
        Vec3d out = from.subtract(box.getCenter());
        if (out.lengthSquared() < 1.0e-6) out = mc.player.getRotationVector().multiply(-1);
        out = out.normalize();

        Random r = new Random();
        for (int n = 0; n < 10; n++) {
            Vec3d random = new Vec3d(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize();
            Vec3d dir = out.multiply(0.8).add(random).add(0, 0.25, 0).normalize();
            double v = speed * (0.6 + 0.4 * r.nextDouble());
            Glow.add(shape, colour,
                    from.x + r.nextGaussian() * 0.1, from.y + r.nextGaussian() * 0.1, from.z + r.nextGaussian() * 0.1,
                    dir.x * v, dir.y * v, dir.z * v, gravity, size, 500 + r.nextInt(300));
        }
    }
}
