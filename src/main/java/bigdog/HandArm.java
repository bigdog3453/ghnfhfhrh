package bigdog;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Quaternionf;

// 3D Hand: your arm, with the fist placed on the held item and following its movement
public final class HandArm {
    private static final ModelPart[] ARMS = new ModelPart[4];

    // The fist is at the origin and the arm reaches towards -y (the shoulder)
    private static ModelPart arm(boolean right, boolean slim) {
        int index = (right ? 0 : 1) + (slim ? 2 : 0);
        if (ARMS[index] == null) {
            int width = slim ? 3 : 4;
            float x = -width / 2f;
            ModelData data = new ModelData();
            data.getRoot().addChild("arm", ModelPartBuilder.create()
                    .uv(right ? 40 : 32, right ? 16 : 48).cuboid(x, -12, -2, width, 12, 4)
                    .uv(right ? 40 : 48, right ? 32 : 48).cuboid(x, -12, -2, width, 12, 4, new Dilation(0.25f)),
                    ModelTransform.NONE);
            ARMS[index] = TexturedModelData.of(data, 64, 64).createModel();
        }
        return ARMS[index];
    }

    // per style: raise, then shoulder direction (x is outwards), thickness, length
    private static final float[][] STYLES = {
            {0.20f, -0.55f, -0.65f, 0.20f, 1.0f, 1.1f},   // Stick Out
            {0.28f, -0.20f, -0.80f, 0.30f, 1.1f, 1.2f},   // Far Out
            {0.00f, 0.30f, -0.55f, 0.78f, 0.75f, 0.9f}};  // Close

    public static void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                              AbstractClientPlayerEntity player, Hand hand, ItemStack item,
                              float swing, float equip) {
        if (item.isEmpty() || item.contains(DataComponentTypes.MAP_ID) || player.isInvisible()) return;
        // Eating, bows and blocking move the item in their own way, so no arm then
        if (player.isUsingItem() && player.getActiveHand() == hand) return;

        Arm which = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        float side = which == Arm.RIGHT ? 1f : -1f;
        float root = MathHelper.sqrt(swing);
        float pi = (float) Math.PI;

        float[] style = STYLES[BigDog.hand3d - 1];
        // Raise the item and arm together, so the arm is on screen (undone after the item is drawn)
        matrices.translate(0f, style[0], 0f);

        matrices.push();
        // The same movement the game gives the item: swing, equip height, swing rotation
        matrices.translate(side * -0.4f * MathHelper.sin(root * pi),
                0.2f * MathHelper.sin(root * pi * 2f), -0.2f * MathHelper.sin(swing * pi));
        matrices.translate(side * 0.56f, -0.52f - 0.6f * equip, -0.72f);
        float turn = MathHelper.sin(swing * swing * pi);
        float lift = MathHelper.sin(root * pi);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (45f - 20f * turn)));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -20f * lift));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-80f * lift));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -45f));

        // Where the item is gripped, relative to that point
        if (item.getItem() instanceof BlockItem) {
            matrices.translate(0f, -0.2f, 0f);             // under a block
        } else if (item.contains(DataComponentTypes.TOOL) || item.contains(DataComponentTypes.WEAPON)) {
            matrices.translate(side * 0.05f, -0.08f, -0.03f); // on the handle
        } else {
            matrices.translate(side * 0.06f, -0.04f, 0.1f);   // bottom of a flat item
        }

        // Point the arm down, outwards and back towards the camera
        matrices.multiply(new Quaternionf().rotationTo(0f, -1f, 0f, side * style[1], style[2], style[3]));
        matrices.scale(style[4], style[5], style[4]);
        // Let the fist wrap a little past the grip
        matrices.translate(0f, 1.5f / 16f, 0f);

        SkinTextures skin = player.getSkin();
        queue.submitModelPart(arm(which == Arm.RIGHT, skin.model() == PlayerSkinType.SLIM), matrices,
                RenderLayers.entityTranslucent(skin.body().texturePath()),
                light, OverlayTexture.DEFAULT_UV, null);
        matrices.pop();
    }
}
