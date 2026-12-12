package bigdog;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** YART-style detached camera and independent Free Look camera state. */
public final class Freecam {
    private static boolean freecam;
    private static boolean freeLook;
    private static Vec3d position = Vec3d.ZERO, previousPosition = Vec3d.ZERO;
    private static float yaw, pitch, previousYaw, previousPitch;
    private static float lookYaw, lookPitch;
    private static double speed = 1.0;
    private static final double MIN_SPEED = 0.1, MAX_SPEED = 10.0;

    private Freecam() {}

    public static boolean isOn() { return freecam; }
    public static boolean isFreeLookOn() { return freeLook; }
    public static boolean shouldFreezePlayer() { return freecam; }

    public static void toggle(MinecraftClient mc) {
        if (freecam) disable(mc); else enableFreecam(mc);
    }

    public static void toggleFreeLook(MinecraftClient mc) {
        if (freeLook) {
            freeLook = false;
            return;
        }
        if (mc.player == null || mc.world == null) return;
        if (freecam) freecam = false;
        freeLook = true;
        lookYaw = mc.player.getYaw();
        lookPitch = mc.player.getPitch();
    }

    private static void enableFreecam(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        freeLook = false;
        freecam = true;
        ClientPlayerEntity player = mc.player;
        yaw = previousYaw = player.getYaw();
        pitch = previousPitch = player.getPitch();
        position = previousPosition = mc.gameRenderer.getCamera().getCameraPos();
        speed = 1.0;
    }

    public static void disable(MinecraftClient mc) {
        freecam = false;
        freeLook = false;
    }

    public static void changeLookDirection(ClientPlayerEntity player, double dx, double dy) {
        if (freecam) turnFreecam(dx * 0.15, dy * 0.15);
        else if (freeLook) turnFreeLook(dx * 0.15, dy * 0.15);
        else player.changeLookDirection(dx, dy);
    }

    private static void turnFreecam(double dx, double dy) {
        yaw += (float) dx;
        pitch = MathHelper.clamp(pitch + (float) dy, -90.0F, 90.0F);
        previousYaw = yaw; previousPitch = pitch;
    }

    private static void turnFreeLook(double dx, double dy) {
        lookYaw += (float) dx;
        lookPitch = MathHelper.clamp(lookPitch + (float) dy, -90.0F, 90.0F);
    }

    public static void scroll(double amount) {
        if (freecam) speed = MathHelper.clamp(speed + amount * 0.25 * speed, MIN_SPEED, MAX_SPEED);
    }

    public static void tick(MinecraftClient mc) {
        if (!freecam) return;
        if (mc.player == null || mc.world == null) { disable(mc); return; }
        if (mc.currentScreen != null || mc.isPaused()) return;
        var options = mc.options;
        double step = (options.sprintKey.isPressed() ? 1.0 : 0.5) * speed;
        Vec3d forward = Vec3d.fromPolar(0.0F, yaw);
        Vec3d side = Vec3d.fromPolar(0.0F, yaw + 90.0F);
        int f = (options.forwardKey.isPressed() ? 1 : 0) - (options.backKey.isPressed() ? 1 : 0);
        int s = (options.rightKey.isPressed() ? 1 : 0) - (options.leftKey.isPressed() ? 1 : 0);
        double dx = (forward.x * f + side.x * s) * step;
        double dz = (forward.z * f + side.z * s) * step;
        if (f != 0 && s != 0) { dx /= Math.sqrt(2); dz /= Math.sqrt(2); }
        double dy = (options.jumpKey.isPressed() ? step : 0) - (options.sneakKey.isPressed() ? step : 0);
        previousPosition = position;
        position = position.add(dx, dy, dz);
        previousYaw = yaw; previousPitch = pitch;
    }

    public static boolean isFreecamActive() { return freecam; }
    public static boolean isFreeLookActive() { return freeLook; }
    public static Vec3d cameraPosition(float tickDelta) { return previousPosition.lerp(position, tickDelta); }
    public static float cameraYaw(float tickDelta) { return MathHelper.lerp(tickDelta, previousYaw, yaw); }
    public static float cameraPitch(float tickDelta) { return MathHelper.lerp(tickDelta, previousPitch, pitch); }
    public static float freeLookYaw() { return lookYaw; }
    public static float freeLookPitch() { return lookPitch; }
}
