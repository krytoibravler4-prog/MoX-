package moxvisual;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public final class Zoom {
    private Zoom() {}

    private static double factor = 1.0;
    private static boolean toggled = false, wasDown = false;
    private static long lastNs = System.nanoTime();
    private static boolean sensSaved = false;
    private static double baseSens = 0.5;

    /** Вызывается миксином: уменьшает угол обзора с учётом приближения. */
    public static double fov(double base) {
        if (factor <= 1.001) return base;
        double t = Math.tan(Math.toRadians(base) / 2.0) / factor;
        return Math.toDegrees(2.0 * Math.atan(t));
    }

    public static void update(MinecraftClient mc) {
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - lastNs) / 1e9);
        lastNs = now;
        Module z = MoXVisual.get("zoom");
        Binds.Action a = Binds.find("zoom");
        boolean active = false;
        if (z != null && z.enabled && mc.player != null && mc.currentScreen == null && a != null && a.key >= 0 && mc.getWindow() != null) {
            boolean down = GLFW.glfwGetKey(mc.getWindow().getHandle(), a.key) == GLFW.GLFW_PRESS;
            if (z.getInt("mode") == 0) {
                active = down;
            } else {
                if (down && !wasDown) toggled = !toggled;
                active = toggled;
            }
            wasDown = down;
        } else {
            wasDown = false;
            if (z == null || !z.enabled) toggled = false;
        }
        double target = active && z != null ? Math.max(1, z.getInt("level")) : 1.0;
        double speed = 3.0 + (z != null ? z.getInt("smooth") : 5) * 2.0;
        factor += (target - factor) * Math.min(1.0, dt * speed);
        if (Math.abs(factor - target) < 0.005) factor = target;

        if (z != null && z.enabled && z.getBool("sens") && mc.options != null) {
            if (factor > 1.05) {
                if (!sensSaved) {
                    baseSens = mc.options.getMouseSensitivity().getValue();
                    sensSaved = true;
                }
                mc.options.getMouseSensitivity().setValue(baseSens / (1.0 + (factor - 1.0) * 0.6));
            } else if (sensSaved) {
                restore(mc);
            }
        } else if (sensSaved) {
            restore(mc);
        }
    }

    public static void restore(MinecraftClient mc) {
        if (sensSaved && mc.options != null) {
            mc.options.getMouseSensitivity().setValue(baseSens);
            sensSaved = false;
        }
    }
}
