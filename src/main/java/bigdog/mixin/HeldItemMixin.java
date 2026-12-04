package bigdog.mixin;

import bigdog.BigDog;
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
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemMixin {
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

    // Third float argument is the swing progress
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), ordinal = 2, argsOnly = true)
    private float bigdog$smooth(float p) {
        return BigDog.swing == 2 ? p * p * (3 - 2 * p) : p;
    }

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void bigdog$inspectStart(CallbackInfo ci, @Local(argsOnly = true) MatrixStack matrices,
                                     @Local(argsOnly = true) Hand hand,
                                     @Local(argsOnly = true, ordinal = 2) float swingProgress,
                                     @Local(argsOnly = true) ItemStack item) {
        matrices.push();
        if (hand == Hand.MAIN_HAND && item.isIn(ItemTags.SWORDS)) {
            if (BigDog.blockhit && MinecraftClient.getInstance().options.useKey.isPressed()) {
                matrices.translate(0.4f, -0.4f, -0.72f);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(55f));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(25f));
                matrices.translate(-0.56f, 0.52f, 0.72f);
            }
            if (BigDog.spin && swingProgress > 0) {
                matrices.translate(0.56f, -0.52f, -0.72f);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(360f * swingProgress));
                matrices.translate(-0.56f, 0.52f, 0.72f);
            }
        }
        if (BigDog.inspect <= 0 || hand != Hand.MAIN_HAND) return;
        float done = 1f - (float) BigDog.inspect / BigDog.INSPECT_TICKS;
        float amount = (float) Math.sin(done * Math.PI);
        matrices.translate(0.56f - 0.25f * amount, -0.52f + 0.15f * amount, -0.72f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(70f * amount));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-20f * amount));
        matrices.translate(-0.56f, 0.52f, 0.72f);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void bigdog$inspectEnd(CallbackInfo ci, @Local(argsOnly = true) MatrixStack matrices) {
        matrices.pop();
    }
}
