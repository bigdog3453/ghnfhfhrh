package bigdog.mixin;

import bigdog.Freecam;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraFreecamMixin {
    @Shadow protected abstract void setPos(Vec3d pos);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getYaw(F)F"))
    private float bigdog$freeLookYaw(Entity entity, float tickDelta) {
        return Freecam.isFreeLookActive() ? Freecam.freeLookYaw() : entity.getYaw(tickDelta);
    }

    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getPitch(F)F"))
    private float bigdog$freeLookPitch(Entity entity, float tickDelta) {
        return Freecam.isFreeLookActive() ? Freecam.freeLookPitch() : entity.getPitch(tickDelta);
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void bigdog$applyFreecam(World area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
        if (Freecam.isFreecamActive()) {
            setPos(Freecam.cameraPosition(tickDelta));
            setRotation(Freecam.cameraYaw(tickDelta), Freecam.cameraPitch(tickDelta));
        }
    }
}
