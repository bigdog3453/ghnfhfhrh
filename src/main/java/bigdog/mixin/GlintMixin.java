package bigdog.mixin;

import bigdog.PostFx;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.render.TextureTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(TextureTransform.class)
public class GlintMixin {
    @ModifyVariable(method = "method_76031", at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private static float bigdog$size(float scale) {
        return PostFx.glintScale(scale);
    }

    @ModifyExpressionValue(method = "method_76031", remap = false, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/class_156;method_658()J", remap = false))
    private static long bigdog$speed(long millis) {
        return PostFx.glintTime(millis);
    }
}
