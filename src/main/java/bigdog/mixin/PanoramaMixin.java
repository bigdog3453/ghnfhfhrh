package bigdog.mixin;

import bigdog.Intro;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class PanoramaMixin {
    @Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true)
    private void bigdog$space(DrawContext context, float delta, CallbackInfo ci) {
        if ((Object) this instanceof TitleScreen) {
            Intro.background(context);
            ci.cancel();
        }
    }
}
