package bigdog.mixin;

import bigdog.BigDog;
import bigdog.Effects;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;
import net.minecraft.util.Arm;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemMixin {
    @Shadow
    private void renderArmHoldingItem(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                                      float equipProgress, float swingProgress, Arm arm) {}

    // Changes only what is drawn, never the real item
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), argsOnly = true)
    private ItemStack bigdog$skin(ItemStack stack, @Local(argsOnly = true) AbstractClientPlayerEntity player,
                                  @Local(argsOnly = true) Hand hand) {
        if (BigDog.weapon == 0) return stack;
        ItemStack source = stack;
        // Dual Blades: draw a second blade in an empty off hand
        if (BigDog.weapon == 4 && hand == Hand.OFF_HAND && stack.isEmpty()) source = player.getMainHandStack();
        if (!source.isIn(ItemTags.SWORDS)) return stack;
        ItemStack copy = source.copy();
        copy.set(DataComponentTypes.ITEM_MODEL,
                Identifier.of("bigdogvisuals", BigDog.WEAPON_IDS[BigDog.weapon]));
        return copy;
    }

    // Third float argument is the swing progress. Posing happens in this one handler,
    // so the matrix push always comes before the poses; it is popped at RETURN.
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), ordinal = 2, argsOnly = true)
    private float bigdog$pose(float swing, @Local(argsOnly = true) MatrixStack matrices,
                              @Local(argsOnly = true) Hand hand,
                              @Local(argsOnly = true) ItemStack item,
                              @Local(argsOnly = true) AbstractClientPlayerEntity player,
                              @Local(argsOnly = true) OrderedRenderCommandQueue queue,
                              @Local(argsOnly = true) int light,
                              @Local(argsOnly = true, ordinal = 3) float equip) {
        matrices.push();
        float result = swing;
        if (Effects.hand > 0) bigdog$handPose(matrices, hand);
        // 3D Hand: your own arm behind the held item
        if (BigDog.hand3d && !item.isEmpty() && !item.contains(DataComponentTypes.MAP_ID) && !player.isInvisible()) {
            Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
            matrices.push();
            renderArmHoldingItem(matrices, queue, light, equip, swing, arm);
            matrices.pop();
        }
        if (BigDog.swing == 2) result = swing * swing * (3 - 2 * swing);
        if (BigDog.swing >= 3 && hand == Hand.MAIN_HAND && !item.isEmpty()) {
            if (swing > 0f && swing < 1f) bigdog$style(matrices, swing);
            result = 0f; // replace the normal swing instead of stacking on it
        }
        if (hand == Hand.MAIN_HAND && item.isIn(ItemTags.SWORDS)) {
            if (BigDog.blockhit && MinecraftClient.getInstance().options.useKey.isPressed()) {
                matrices.translate(0.4f, -0.4f, -0.72f);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(55f));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(25f));
                matrices.translate(-0.56f, 0.52f, 0.72f);
            }
        }
        if (BigDog.inspect <= 0 || hand != Hand.MAIN_HAND) return result;
        float done = 1f - (float) BigDog.inspect / BigDog.INSPECT_TICKS;
        float amount = (float) Math.sin(done * Math.PI);
        matrices.translate(0.56f - 0.25f * amount, -0.52f + 0.15f * amount, -0.72f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(70f * amount));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-20f * amount));
        matrices.translate(-0.56f, 0.52f, 0.72f);
        return result;
    }

    @Unique
    private static void bigdog$handPose(MatrixStack m, Hand hand) {
        float side = MinecraftClient.getInstance().player.getMainArm() == Arm.LEFT ? -1f : 1f;
        if (hand == Hand.OFF_HAND) side = -side;
        float y = 0f, z = 0f, roll = 0f, scale = 1f;
        switch (Effects.hand) {
            case 1 -> y = -0.18f;
            case 2 -> scale = 0.7f;
            case 3 -> z = 0.15f;
            default -> roll = 20f;
        }
        m.translate(side * 0.56f, -0.52f + y, -0.72f + z);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * roll));
        m.scale(scale, scale, scale);
        m.translate(side * -0.56f, 0.52f, 0.72f);
    }

    // Swing styles ported from Anubis Client SwingAnimationModule (4ldenz, GPL-3.0-only)
    @Unique
    private static float bigdog$crest(float t, float peak) {
        if (t <= 0f || t >= 1f) return 0f;
        if (t < peak) {
            float u = 1f - t / peak;
            return 1f - u * u * u;
        }
        float u = (t - peak) / (1f - peak);
        return 1f - u * u * (3f - 2f * u);
    }

    @Unique
    private static void bigdog$turn(MatrixStack m, RotationAxis axis, float degrees) {
        m.multiply(axis.rotationDegrees(degrees));
    }

    @Unique
    private static void bigdog$style(MatrixStack m, float t) {
        float side = MinecraftClient.getInstance().player.getMainArm() == Arm.LEFT ? -1f : 1f;
        float pi = (float) Math.PI;
        // rotate around the hand rather than the camera
        m.translate(side * 0.56f, -0.52f, -0.72f);
        switch (BigDog.swing) {
            case 3 -> { // Slash
                float a = bigdog$crest(t, 0.3f);
                m.translate(side * -0.3f * a, 0.05f * (float) Math.sin(pi * t), -0.1f * a);
                bigdog$turn(m, RotationAxis.POSITIVE_Y, side * 64f * a);
                bigdog$turn(m, RotationAxis.POSITIVE_Z, side * 48f * a);
                bigdog$turn(m, RotationAxis.POSITIVE_X, -14f * a);
            }
            case 4 -> { // Chop
                float raise = t < 0.28f ? (float) Math.sin(t / 0.28f * pi) : 0f;
                float strike = t <= 0.18f ? 0f : bigdog$crest((t - 0.18f) / 0.82f, 0.28f);
                m.translate(side * -0.06f * strike, 0.16f * raise - 0.1f * strike, 0.06f * raise - 0.24f * strike);
                bigdog$turn(m, RotationAxis.POSITIVE_X, 30f * raise - 105f * strike);
                bigdog$turn(m, RotationAxis.POSITIVE_Z, side * 10f * strike);
            }
            case 5 -> { // Hook
                float a = bigdog$crest(t, 0.42f);
                float hook = a * a;
                m.translate(side * -0.1f * a, -0.24f * a, -0.06f * a);
                bigdog$turn(m, RotationAxis.POSITIVE_Z, side * -100f * a);
                bigdog$turn(m, RotationAxis.POSITIVE_Y, side * 30f * hook);
                bigdog$turn(m, RotationAxis.POSITIVE_X, -25f * a);
            }
            case 6 -> { // Double Tap
                float beat = (float) Math.sin(2f * pi * t);
                float w = beat * beat * (t < 0.5f ? 1f : 0.65f);
                m.translate(side * -0.08f * w, 0.06f * w, -0.1f * w);
                bigdog$turn(m, RotationAxis.POSITIVE_Y, side * 26f * w);
                bigdog$turn(m, RotationAxis.POSITIVE_X, -50f * w);
                bigdog$turn(m, RotationAxis.POSITIVE_Z, side * -22f * w);
            }
            case 7 -> { // Push
                float a = 0.5f - 0.5f * (float) Math.cos(2f * pi * t);
                m.translate(0f, -0.06f * a, -0.1f * a);
                bigdog$turn(m, RotationAxis.POSITIVE_X, -24f * a);
                bigdog$turn(m, RotationAxis.POSITIVE_Y, side * 10f * a);
            }
            default -> {}
        }
        m.translate(side * -0.56f, 0.52f, 0.72f);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void bigdog$inspectEnd(CallbackInfo ci, @Local(argsOnly = true) MatrixStack matrices) {
        matrices.pop();
    }
}
