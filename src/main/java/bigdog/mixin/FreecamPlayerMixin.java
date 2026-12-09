package bigdog.mixin;

import bigdog.Freecam;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents the real player from walking while the detached Freecam is moving. */
@Mixin(ClientPlayerEntity.class)
public abstract class FreecamPlayerMixin {
    @Inject(method = "tickMovement", at = @At("HEAD"), cancellable = true)
    private void bigdog$freezePlayerWhileFreecam(CallbackInfo ci) {
        if (Freecam.shouldFreezePlayer()) ci.cancel();
    }
}
