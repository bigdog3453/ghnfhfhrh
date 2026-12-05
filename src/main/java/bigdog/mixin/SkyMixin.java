package bigdog.mixin;

import bigdog.Sky;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Hook points taken from Anubis Client (4ldenz, GPL-3.0-only). Intermediary method names,
// so remap = false. require = 0: a hook that fails to apply is skipped, not a crash.
@Mixin(SkyRendering.class)
public class SkyMixin {
    @Inject(method = "method_62302", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void bigdog$dome(CallbackInfo ci) {
        if (Sky.dome()) ci.cancel();
    }

    @Inject(method = "method_62310", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void bigdog$stars(CallbackInfo ci, @Local(argsOnly = true) MatrixStack matrices) {
        if (Sky.stars(matrices)) ci.cancel();
    }

    @Inject(method = "method_62307", at = @At("HEAD"), remap = false, require = 0)
    private void bigdog$angles(CallbackInfo ci, @Local(argsOnly = true, ordinal = 0) float sunAngle,
                               @Local(argsOnly = true, ordinal = 1) float moonAngle) {
        Sky.angles(sunAngle, moonAngle);
    }

    @Inject(method = "method_62307", at = @At("TAIL"), remap = false, require = 0)
    private void bigdog$celestials(CallbackInfo ci) {
        Sky.afterCelestials();
    }

    @Inject(method = "method_62312", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void bigdog$endSky(CallbackInfo ci) {
        if (Sky.endSky()) ci.cancel();
    }
}
