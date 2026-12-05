package bigdog.mixin;

import bigdog.Intro;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.LogoDrawer;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LogoDrawer.class)
public class LogoMixin {
    // Main menu only: the screen with Singleplayer, Multiplayer and Realms
    @Inject(method = "draw(Lnet/minecraft/client/gui/DrawContext;IFI)V", at = @At("HEAD"), cancellable = true)
    private void bigdog$logo(DrawContext context, int screenWidth, float alpha, int y, CallbackInfo ci) {
        if (!(MinecraftClient.getInstance().currentScreen instanceof TitleScreen)) return;
        Intro.render(context, screenWidth, alpha);
        ci.cancel();
    }
}
