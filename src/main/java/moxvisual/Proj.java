package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BowItem;
import net.minecraft.util.math.Vec3d;

/** Проекция мировых координат на экран (приближённая), общая для частиц, следов, меток и траектории. */
public final class Proj {
    private Proj() {}

    private static double fx, fy, fz, rx, rz, ux, uy, uz, tanHalf, aspect, camX, camY, camZ;
    private static int W, H;
    public static double pxScale = 100;
    public static boolean ready = false;

    public static void begin(MinecraftClient mc, int sw, int sh) {
        ready = false;
        if (mc.player == null || mc.gameRenderer == null || sh <= 0) return;
        Camera cam = mc.gameRenderer.getCamera();
        if (cam == null) return;
        Vec3d cp = cam.getPos();
        camX = cp.x;
        camY = cp.y;
        camZ = cp.z;
        double yaw = Math.toRadians(cam.getYaw()), pitch = Math.toRadians(cam.getPitch());
        fx = -Math.sin(yaw) * Math.cos(pitch);
        fy = -Math.sin(pitch);
        fz = Math.cos(yaw) * Math.cos(pitch);
        rx = -Math.cos(yaw);
        rz = -Math.sin(yaw);
        ux = -rz * fy;
        uy = rz * fx - rx * fz;
        uz = rx * fy;

        PlayerEntity p = mc.player;
        double fov = mc.options.getFov().getValue();
        if (p.isUsingItem() && p.getActiveItem().getItem() instanceof BowItem) {
            float f = Math.min(1f, p.getItemUseTime() / 20f);
            fov *= 1.0 - f * f * 0.15;
        }
        if (p.isSprinting()) fov *= 1.1;
        tanHalf = Math.tan(Math.toRadians(fov) / 2.0);
        aspect = (double) sw / (double) sh;
        W = sw;
        H = sh;
        pxScale = H / (2.0 * tanHalf);
        ready = true;
    }

    /** Возвращает {x, y, глубина} или null, если точка за камерой или далеко за экраном. */
    public static double[] to(double x, double y, double z) {
        if (!ready) return null;
        double dx = x - camX, dy = y - camY, dz = z - camZ;
        double d = dx * fx + dy * fy + dz * fz;
        if (d < 0.05) return null;
        double xn = (dx * rx + dz * rz) / (d * tanHalf * aspect);
        double yn = (dx * ux + dy * uy + dz * uz) / (d * tanHalf);
        double sx = (xn + 1.0) / 2.0 * W;
        double sy = (1.0 - yn) / 2.0 * H;
        if (sx < -60 || sx > W + 60 || sy < -60 || sy > H + 60) return null;
        return new double[]{sx, sy, d};
    }

    public static double[] to(Vec3d p) {
        return to(p.x, p.y, p.z);
    }
}
