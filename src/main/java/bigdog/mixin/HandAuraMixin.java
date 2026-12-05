package bigdog.mixin;

import bigdog.PostFx;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.RenderDispatcher;
import net.minecraft.client.render.item.HeldItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HeldItemRenderer.class)
public class HandAuraMixin {
    // Draws the hand into its own picture so a glow can be added around it
    @WrapOperation(method = "method_22976", remap = false, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/class_11684;method_73002()V", remap = false))
    private void bigdog$aura(RenderDispatcher dispatcher, Operation<Void> original) {
        if (!PostFx.beginAura()) {
            original.call(dispatcher);
            return;
        }
        boolean drawn = false;
        try {
            original.call(dispatcher);
            MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers().draw();
            drawn = true;
        } finally {
            PostFx.endAura(drawn);
        }
    }
}
