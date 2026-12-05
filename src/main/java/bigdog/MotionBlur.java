package bigdog;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.OptionalInt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.lwjgl.BufferUtils;

// BigDog motion blur: keeps the last shown frame and blends it over the next one
public final class MotionBlur {
    public static final String[] NAMES = {"Off", "Light", "Medium", "Strong"};
    private static final float[] KEEP = {0f, 0.35f, 0.55f, 0.72f};
    public static int level = 0;

    private static RenderPipeline pipeline;
    private static SimpleFramebuffer history;
    private static GpuBuffer config;
    private static ByteBuffer data;
    private static boolean primed, broken;
    private static long lastNanos;

    public static void apply(boolean worldRendered) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (broken || level == 0 || !worldRendered || mc.world == null) {
            primed = false;
            return;
        }
        try {
            draw(mc);
        } catch (Throwable t) {
            broken = true;
            System.err.println("[BigDog] motion blur disabled: " + t);
        }
    }

    private static void draw(MinecraftClient mc) {
        Framebuffer main = mc.getFramebuffer();
        int w = main.textureWidth, h = main.textureHeight;
        if (w <= 0 || h <= 0) return;
        GpuDevice device = RenderSystem.getDevice();
        if (pipeline == null) {
            pipeline = RenderPipeline.builder(new RenderPipeline.Snippet[0])
                    .withLocation(Identifier.of("bigdogvisuals", "pipeline/blur"))
                    .withVertexShader(Identifier.ofVanilla("core/screenquad"))
                    .withFragmentShader(Identifier.of("bigdogvisuals", "core/blur"))
                    .withSampler("InSampler")
                    .withUniform("BlurConfig", UniformType.UNIFORM_BUFFER)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withColorWrite(true, false)
                    .withDepthWrite(false)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
                    .build();
            config = device.createBuffer(() -> "BigDog blur config", 136, 16L);
            data = BufferUtils.createByteBuffer(16);
        }
        if (history == null) {
            history = new SimpleFramebuffer("BigDog blur history", w, h, false);
            primed = false;
        } else if (history.textureWidth != w || history.textureHeight != h) {
            history.resize(w, h);
            primed = false;
        }
        long now = System.nanoTime();
        float seconds = (now - lastNanos) / 1.0e9f;
        lastNanos = now;
        CommandEncoder encoder = device.createCommandEncoder();
        if (primed && seconds > 0f && seconds < 0.5f && device.precompilePipeline(pipeline).isValid()) {
            // Same trail length at any frame rate
            float keep = (float) Math.pow(KEEP[level], seconds * 60f);
            data.putFloat(0, keep);
            encoder.writeToBuffer(config.slice(), data);
            try (RenderPass pass = encoder.createRenderPass(() -> "BigDog blur",
                    main.getColorAttachmentView(), OptionalInt.empty())) {
                pass.setPipeline(pipeline);
                pass.setUniform("BlurConfig", config.slice());
                pass.bindTexture("InSampler", history.getColorAttachmentView(),
                        RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
                pass.draw(0, 3);
            }
        }
        encoder.copyTextureToTexture(main.getColorAttachment(), history.getColorAttachment(), 0, 0, 0, 0, 0, w, h);
        primed = true;
    }
}
