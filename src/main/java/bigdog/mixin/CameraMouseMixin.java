package bigdog.mixin;

import bigdog.Freecam;
import net.minecraft.client.Mouse;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Routes mouse-look to the detached camera while Freecam or Free Look is active. */
@Mixin(Mouse.class)
public abstract class CameraMouseMixin {
    @Redirect(
            method = "updateMouse",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;changeLookDirection(DD)V")
    )
    private void bigdog$redirectCameraLook(Entity entity, double deltaX, double deltaY) {
        Freecam.changeLookDirection(entity, deltaX, deltaY);
    }
}
