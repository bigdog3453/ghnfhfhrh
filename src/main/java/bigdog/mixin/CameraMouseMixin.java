package bigdog.mixin;

import bigdog.Freecam;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Routes mouse-look to the detached camera while Freecam or Free Look is active. */
@Mixin(net.minecraft.client.Mouse.class)
public abstract class CameraMouseMixin {
    @Redirect(
            method = "updateMouse",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/network/ClientPlayerEntity;changeLookDirection(DD)V"
            )
    )
    private void bigdog$redirectCameraLook(ClientPlayerEntity player, double deltaX, double deltaY) {
        Freecam.changeLookDirection(player, deltaX, deltaY);
    }
}
