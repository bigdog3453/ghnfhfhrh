package bigdog;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

/** Detached client-side camera. Free Look rotates in place; Freecam also moves. */
public final class Freecam {
    private static OtherClientPlayerEntity camera;
    private static ClientWorld cameraWorld;
    private static boolean freeLook;

    private Freecam() {}

    public static boolean isOn() { return camera != null && !freeLook; }
    public static boolean isFreeLookOn() { return camera != null && freeLook; }
    public static boolean shouldFreezePlayer() { return isOn(); }

    public static void toggle(MinecraftClient mc) {
        if (camera != null) disable(mc); else enable(mc, false);
    }

    public static void toggleFreeLook(MinecraftClient mc) {
        if (isFreeLookOn()) disable(mc);
        else {
            if (camera != null) disable(mc);
            enable(mc, true);
        }
    }

    private static void enable(MinecraftClient mc, boolean lookOnly) {
        if (mc.player == null || mc.world == null) return;
        cameraWorld = mc.world;
        GameProfile profile = new GameProfile(UUID.randomUUID(), "BigDogCamera");
        camera = new OtherClientPlayerEntity(cameraWorld, profile);
        camera.copyPositionAndRotation(mc.player);
        camera.setHeadYaw(mc.player.getHeadYaw());
        camera.setBodyYaw(mc.player.getBodyYaw());
        freeLook = lookOnly;
        mc.setCameraEntity(camera);
    }

    public static void disable(MinecraftClient mc) {
        if (mc.player != null) mc.setCameraEntity(mc.player);
        else if (mc.getCameraEntity() == camera) mc.setCameraEntity(null);
        camera = null;
        cameraWorld = null;
        freeLook = false;
    }

    /** Called by the mouse mixin so look input affects the detached camera, not the real player. */
    public static void changeLookDirection(Entity original, double deltaX, double deltaY) {
        if (camera != null) camera.changeLookDirection(deltaX * 0.15, deltaY * 0.15);
        else original.changeLookDirection(deltaX, deltaY);
    }

    public static void tick(MinecraftClient mc) {
        if (camera == null) return;
        if (mc.player == null || mc.world == null || mc.world != cameraWorld) {
            disable(mc);
            return;
        }
        if (mc.currentScreen != null || freeLook) return;

        float forward = (mc.options.forwardKey.isPressed() ? 1f : 0f)
                - (mc.options.backKey.isPressed() ? 1f : 0f);
        float strafe = (mc.options.rightKey.isPressed() ? 1f : 0f)
                - (mc.options.leftKey.isPressed() ? 1f : 0f);
        float length = MathHelper.sqrt(forward * forward + strafe * strafe);
        if (length > 0) { forward /= length; strafe /= length; }

        double speed = mc.options.sprintKey.isPressed() ? 0.9 : 0.45;
        float yaw = camera.getYaw() * 0.017453292F;
        double dx = (-MathHelper.sin(yaw) * forward + MathHelper.cos(yaw) * strafe) * speed;
        double dz = ( MathHelper.cos(yaw) * forward + MathHelper.sin(yaw) * strafe) * speed;
        double dy = (mc.options.jumpKey.isPressed() ? speed : 0)
                - (mc.options.sneakKey.isPressed() ? speed : 0);
        camera.setPosition(camera.getX() + dx, camera.getY() + dy, camera.getZ() + dz);
        camera.setVelocity(0, 0, 0);
    }
}
