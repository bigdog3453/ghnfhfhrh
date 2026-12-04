package bigdog.mixin;

import bigdog.Effects;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class FovMixin {
    // require = 0: if this ever fails to apply, zoom does nothing instead of crashing the game
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void bigdog$fov(CallbackInfoReturnable<Float> cir, @Local(argsOnly = true) boolean changingFov) {
        if (changingFov) cir.setReturnValue(Effects.fov(cir.getReturnValueF()));
    }
}
