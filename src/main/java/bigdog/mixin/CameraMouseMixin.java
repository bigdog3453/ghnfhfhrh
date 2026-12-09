package bigdog.mixin;

import bigdog.Freecam;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.Mouse.class)
public abstract class CameraMouseMixin {
    @Redirect(method = "updateMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;changeLookDirection(DD)V"))
    private void bigdog$redirectCameraLook(ClientPlayerEntity player, double deltaX, double deltaY) {
        Freecam.changeLookDirection(player, deltaX, deltaY);
    }

    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void bigdog$freecamSpeed(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (Freecam.isOn() && net.minecraft.client.MinecraftClient.getInstance().currentScreen == null) {
            Freecam.scroll(vertical);
            ci.cancel();
        }
    }
}
