package bigdog;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

// Solid cosmetics. Units are pixels (1/16 block), y points down, +z is behind the player
public class CosmeticsFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private final ModelPart halo, horns, angel, demon, cape;

    public CosmeticsFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
        halo = build(ModelPartBuilder.create().uv(0, 0)
                .cuboid(-5, -13, -5, 10, 1, 1).cuboid(-5, -13, 4, 10, 1, 1)
                .cuboid(-5, -13, -4, 1, 1, 8).cuboid(4, -13, -4, 1, 1, 8));
        horns = build(ModelPartBuilder.create().uv(0, 0)
                .cuboid(-4, -10, -3, 2, 2, 2).cuboid(-5, -12, -3, 2, 2, 2).cuboid(-5, -13, -3, 1, 1, 1)
                .cuboid(2, -10, -3, 2, 2, 2).cuboid(3, -12, -3, 2, 2, 2).cuboid(4, -13, -3, 1, 1, 1));
        // One right-hand wing; it is mirrored for the left
        ModelPartBuilder feathers = ModelPartBuilder.create().uv(0, 0);
        ModelPartBuilder bones = ModelPartBuilder.create().uv(0, 0);
        for (int i = 0; i < 7; i++) {
            int x = i * 2;
            int top = -(i < 4 ? i : 6 - i);
            feathers.cuboid(x, top, 0, 2, 5 + i, 1);
            bones.cuboid(x, top, 0, 2, 2, 1);
            if (i % 2 == 0) bones.cuboid(x, top + 2, 0, 1, 6 + i, 1);
            else bones.cuboid(x, top + 2, 0.25f, 2, 4, 0);
        }
        angel = build(feathers);
        demon = build(bones);
        cape = build(ModelPartBuilder.create().uv(0, 0).cuboid(-5, 0, 0, 10, 16, 1));
    }

    @SuppressWarnings("unchecked")
    public static CosmeticsFeature create(Object renderer) {
        return new CosmeticsFeature((FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel>) renderer);
    }

    private static ModelPart build(ModelPartBuilder builder) {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        root.addChild("part", builder, ModelTransform.NONE);
        return TexturedModelData.of(data, 64, 64).createModel();
    }

    private static void draw(ModelPart part, MatrixStack matrices, OrderedRenderCommandQueue queue, int light, String colour) {
        Identifier texture = Identifier.of("bigdogvisuals", "textures/entity/" + colour + ".png");
        queue.submitModelPart(part, matrices, RenderLayers.entityCutoutNoCull(texture),
                BigDog.cosmeticGlow ? 0xF000F0 : light, OverlayTexture.DEFAULT_UV, null);
        if (BigDog.cosmeticGlow) {
            queue.submitModelPart(part, matrices, RenderLayers.eyes(texture), 0xF000F0, OverlayTexture.DEFAULT_UV, null);
        }
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || state.id != mc.player.getId() || state.invisible) return;

        // Halo and horns follow the head
        ModelPart head = getContextModel().head;
        for (ModelPart part : new ModelPart[] {halo, horns}) {
            part.pitch = head.pitch;
            part.yaw = head.yaw;
            part.roll = head.roll;
            part.originX = head.originX;
            part.originY = head.originY;
            part.originZ = head.originZ;
        }
        if (BigDog.halo) draw(halo, matrices, queue, light, "gold");
        if (BigDog.horns) draw(horns, matrices, queue, light, "red");

        if (BigDog.wings > 0) {
            float flap = (float) Math.sin(state.age * 0.12f) * 15f;
            for (int side = -1; side <= 1; side += 2) {
                matrices.push();
                matrices.translate(side * 1.5f / 16f, 3f / 16f, 3f / 16f);
                matrices.scale(side, 1, 1);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-30f - flap));
                draw(BigDog.wings == 1 ? angel : demon, matrices, queue, light, BigDog.wings == 1 ? "white" : "demon");
                matrices.pop();
            }
        }

        if (BigDog.cape > 0) {
            matrices.push();
            matrices.translate(0f, 0f, 2.2f / 16f);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(6f + Math.min(limbDistance, 1f) * 50f));
            draw(cape, matrices, queue, light, BigDog.cape == 1 ? "galaxy" : "purple");
            matrices.pop();
        }
    }
}
