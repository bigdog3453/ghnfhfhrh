package bigdog.mixin;

import bigdog.Sky;
import net.minecraft.client.render.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class SkyFogMixin {
    @Inject(method = "method_62185", at = @At("RETURN"), remap = false, require = 0)
    private void bigdog$fog(CallbackInfoReturnable<Vector4f> cir) {
        Sky.fog(cir.getReturnValue());
    }
}
