package bigdog.mixin;

import bigdog.BigDog;
import com.llamalad7.mixinextras.sugar.Local;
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
    // Third float argument is the swing progress
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), ordinal = 2, argsOnly = true)
    private float bigdog$smooth(float p) {
        return BigDog.swing == 2 ? p * p * (3 - 2 * p) : p;
    }

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void bigdog$inspectStart(CallbackInfo ci, @Local(argsOnly = true) MatrixStack matrices,
                                     @Local(argsOnly = true) Hand hand) {
        matrices.push();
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
