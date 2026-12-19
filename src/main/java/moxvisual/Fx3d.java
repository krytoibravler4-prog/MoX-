package moxvisual;

import net.minecraft.client.gui.DrawContext;

/** Общие помощники для эффектов в мире: проекция точек на экран и рисование. */
final class Fx3d {
    private Fx3d() {}

    static float rnd(int i, int k) {
        double v = Math.sin(i * 12.9898 + k * 78.233) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    static double wrap(double v, double m) {
        return v - Math.floor(v / m) * m;
    }

    static double fract(double v) {
        return v - Math.floor(v);
    }

    static int argb(int rgb) {
        return 0xFF000000 | rgb;
    }

    /** Размер в пикселях для объекта size (в блоках) на глубине s[2]. */
    static int px(double[] s, double size) {
        return (int) Math.max(1, Math.min(24, size * Proj.pxScale / s[2]));
    }

    static void dot(DrawContext c, double x, double y, double z, double size, int rgb, float a) {
        double[] s = Proj.to(x, y, z);
        if (s == null || a <= 0.02f) return;
        int r = px(s, size);
        if (r <= 1) c.fill((int) s[0], (int) s[1], (int) s[0] + 1, (int) s[1] + 1, Ui.alpha(argb(rgb), a));
        else Decor.disc(c, (int) s[0], (int) s[1], r, Ui.alpha(argb(rgb), a));
    }

    /** Светящаяся точка: ореол и яркое ядро. */
    static void glow(DrawContext c, double x, double y, double z, double size, int rgb, float a) {
        double[] s = Proj.to(x, y, z);
        if (s == null || a <= 0.02f) return;
        int r = px(s, size);
        Decor.disc(c, (int) s[0], (int) s[1], r * 2 + 1, Ui.alpha(argb(rgb), a * 0.14f));
        Decor.disc(c, (int) s[0], (int) s[1], r + 1, Ui.alpha(argb(rgb), a * 0.35f));
        Decor.disc(c, (int) s[0], (int) s[1], Math.max(1, r * 2 / 3), Ui.alpha(argb(rgb), a));
    }

    static void line(DrawContext c, double x1, double y1, double z1, double x2, double y2, double z2, int th, int rgb, float a) {
        double[] p = Proj.to(x1, y1, z1), q = Proj.to(x2, y2, z2);
        if (p == null || q == null || a <= 0.02f) return;
        Ui.line(c, (int) p[0], (int) p[1], (int) q[0], (int) q[1], th, Ui.alpha(argb(rgb), a));
    }

    static void ring(DrawContext c, double cx, double cy, double cz, double r, int seg, int rgb, float a, int th) {
        double[] prev = null;
        for (int i = 0; i <= seg; i++) {
            double ang = i * Math.PI * 2 / seg;
            double[] s = Proj.to(cx + Math.cos(ang) * r, cy, cz + Math.sin(ang) * r);
            if (prev != null && s != null) Ui.line(c, (int) prev[0], (int) prev[1], (int) s[0], (int) s[1], th, Ui.alpha(argb(rgb), a));
            prev = s;
        }
    }

    static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }
}
