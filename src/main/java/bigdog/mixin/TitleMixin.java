package bigdog.mixin;

import bigdog.Intro;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TitleScreen.class)
public class TitleMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void bigdog$splash(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Intro.splash(context);
    }

    // No clicking buttons hidden behind the start-up circle
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
    private void bigdog$wait(Click click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        if (Intro.playing()) cir.setReturnValue(true);
    }
}
