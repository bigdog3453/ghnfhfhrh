package bigdog;

import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** Captures the active world camera matrices for YART-style HUD ESP projection. */
public final class WorldProjection {
    private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
    private static Vec3d cameraPos = Vec3d.ZERO;
    private static Vec3d forward = new Vec3d(0, 0, -1);
    private static boolean ready;

    private WorldProjection() {}

    public static void capture(Camera camera, Matrix4f view, Matrix4f projection) {
        VIEW_PROJECTION.set(projection).mul(view);
        cameraPos = camera.getCameraPos();
        org.joml.Vector3f f = new org.joml.Vector3f(0, 0, -1).rotate(camera.getRotation());
        forward = new Vec3d(f.x, f.y, f.z);
        ready = true;
    }

    public static boolean ready() { return ready; }
    public static Vec3d cameraPos() { return cameraPos; }
    public static Vec3d forward() { return forward; }

    public static Vector4f toClip(double x, double y, double z, Vector4f dest) {
        dest.set((float)(x-cameraPos.x), (float)(y-cameraPos.y), (float)(z-cameraPos.z), 1f);
        return VIEW_PROJECTION.transform(dest);
    }
}
