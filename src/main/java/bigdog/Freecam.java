package bigdog;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;

/**
 * Client-side free camera. The local player is not moved and no movement is
 * sent to the server; only the detached camera entity is repositioned.
 */
public final class Freecam {
    private static OtherClientPlayerEntity camera;
    private static ClientWorld cameraWorld;

    private Freecam() {}

    public static boolean isOn() {
        return camera != null;
    }

    public static void toggle(MinecraftClient mc) {
        if (isOn()) {
            disable(mc);
        } else {
            enable(mc);
        }
    }

    private static void enable(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;

        cameraWorld = mc.world;
        GameProfile profile = new GameProfile(UUID.randomUUID(), "BigDogFreecam");
        camera = new OtherClientPlayerEntity(cameraWorld, profile);
        camera.copyPositionAndRotation(mc.player);
        camera.setHeadYaw(mc.player.getHeadYaw());
        camera.setBodyYaw(mc.player.getBodyYaw());
        mc.setCameraEntity(camera);
    }

    public static void disable(MinecraftClient mc) {
        if (mc.player != null) {
            mc.setCameraEntity(mc.player);
        } else if (mc.getCameraEntity() == camera) {
            mc.setCameraEntity(null);
        }
        camera = null;
        cameraWorld = null;
    }

    public static void tick(MinecraftClient mc) {
        if (camera == null) return;
        if (mc.player == null || mc.world == null || mc.world != cameraWorld) {
            disable(mc);
            return;
        }
        if (mc.currentScreen != null) return;

        // The detached camera follows its own view rotation. It never changes
        // the real player's position or velocity.
        float forward = (mc.options.forwardKey.isPressed() ? 1f : 0f)
                - (mc.options.backKey.isPressed() ? 1f : 0f);
        float strafe = (mc.options.rightKey.isPressed() ? 1f : 0f)
                - (mc.options.leftKey.isPressed() ? 1f : 0f);

        float length = MathHelper.sqrt(forward * forward + strafe * strafe);
        if (length > 0) {
            forward /= length;
            strafe /= length;
        }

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
