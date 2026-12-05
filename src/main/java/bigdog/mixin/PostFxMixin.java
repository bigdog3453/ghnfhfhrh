package bigdog.mixin;

import bigdog.MotionBlur;
import bigdog.PostFx;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Runs after the world is drawn and before the HUD
@Mixin(GameRenderer.class)
public class PostFxMixin {
    @Inject(method = "method_3192", remap = false, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/class_758;method_71108()V", remap = false))
    private void bigdog$post(RenderTickCounter counter, boolean renderLevel, CallbackInfo ci) {
        PostFx.afterWorld(renderLevel);
        MotionBlur.apply(renderLevel);
    }
}
