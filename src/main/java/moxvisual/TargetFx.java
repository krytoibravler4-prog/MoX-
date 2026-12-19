package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;

/** TargetESP: семь режимов анимированной обводки вокруг цели. */
public final class TargetFx {
    private TargetFx() {}

    public static final String[] MODES = {"Квадрат", "Круг", "Призраки", "Сакура", "Спираль", "Орбиты", "Нимб"};
    private static final int[] PINK = {0xFFB7C5, 0xFFD1DC, 0xF9A8C0, 0xFFE4EC};

    public static void render(DrawContext c, MinecraftClient mc) {
        Module m = MoXVisual.get("targetesp");
        if (m == null || !m.enabled || !Proj.ready) return;
        LivingEntity t = Hud.target(mc, false);
        if (t == null || t == mc.player) return;
        float al = Hud.targetAlpha();
        if (al <= 0.02f) return;
        double f = Math.min(1.0, (System.nanoTime() - MoXVisual.lastTickNs) / 50_000_000.0);
        double x = t.prevX + (t.getX() - t.prevX) * f, y = t.prevY + (t.getY() - t.prevY) * f, z = t.prevZ + (t.getZ() - t.prevZ) * f;
        double h = t.getHeight(), w = Math.max(0.5, t.getWidth());
        int mode = m.getInt("mode");
        double tm = System.nanoTime() / 1e9 * (0.4 + m.getInt("speed") * 0.2);
        double sz = m.getInt("size") / 100.0;
        int col = MoXVisual.accent() & 0xFFFFFF;
        if (HudExtra.isFriend(t.getName().getString())) col = 0x4ADE80;

        switch (mode) {
            case 0: square(c, t, x, y, z, al, col); break;
            case 1: circle(c, x, y, z, w, h, tm, sz, al, col); break;
            case 2: ghosts(c, x, y, z, w, h, tm, sz, al); break;
            case 3: sakura(c, x, y, z, w, h, tm, sz, al); break;
            case 4: spiral(c, x, y, z, w, h, tm, sz, al, col); break;
            case 5: orbits(c, x, y, z, w, h, tm, sz, al, col); break;
            default: halo(c, x, y, z, w, h, tm, sz, al); break;
        }
    }

    private static void square(DrawContext c, LivingEntity t, double x, double y, double z, float al, int col) {
        Box b = t.getBoundingBox();
        double ox = x - t.getX(), oy = y - t.getY(), oz = z - t.getZ();
        double[] xs = {b.minX + ox, b.maxX + ox}, ys = {b.minY + oy, b.maxY + oy}, zs = {b.minZ + oz, b.maxZ + oz};
        double minX = 1e9, minY = 1e9, maxX = -1e9, maxY = -1e9;
        for (double px : xs) {
            for (double py : ys) {
                for (double pz : zs) {
                    double[] s = Proj.to(px, py, pz);
                    if (s == null) return;
                    minX = Math.min(minX, s[0]);
                    maxX = Math.max(maxX, s[0]);
                    minY = Math.min(minY, s[1]);
                    maxY = Math.max(maxY, s[1]);
                }
            }
        }
        int x1 = (int) minX - 2, y1 = (int) minY - 2, x2 = (int) maxX + 2, y2 = (int) maxY + 2;
        int len = Math.max(4, Math.min(14, (x2 - x1) / 3));
        int cc = Ui.alpha(Fx3d.argb(col), al);
        c.fill(x1, y1, x1 + len, y1 + 2, cc);
        c.fill(x1, y1, x1 + 2, y1 + len, cc);
        c.fill(x2 - len, y1, x2, y1 + 2, cc);
        c.fill(x2 - 2, y1, x2, y1 + len, cc);
        c.fill(x1, y2 - 2, x1 + len, y2, cc);
        c.fill(x1, y2 - len, x1 + 2, y2, cc);
        c.fill(x2 - len, y2 - 2, x2, y2, cc);
        c.fill(x2 - 2, y2 - len, x2, y2, cc);
    }

    private static void circle(DrawContext c, double x, double y, double z, double w, double h, double tm, double sz, float al, int col) {
        double r = w * 0.9 * sz + 0.2;
        double yy = y + (0.5 + 0.5 * Math.sin(tm * 2)) * h;
        Fx3d.ring(c, x, yy, z, r, 48, col, al, 3);
        Fx3d.ring(c, x, yy, z, r + 0.04, 48, col, al * 0.3f, 5);
        Fx3d.ring(c, x, y + 0.05, z, r, 48, col, al * 0.4f, 2);
    }

    private static void ghosts(DrawContext c, double x, double y, double z, double w, double h, double tm, double sz, float al) {
        for (int i = 0; i < 14; i++) {
            double ang = Fx3d.rnd(i, 1) * 6.283 + tm * (0.8 + Fx3d.rnd(i, 2) * 0.8);
            double rr = (w * 0.9 + 0.15 + 0.35 * Fx3d.rnd(i, 3)) * sz;
            double yy = y + h * (0.1 + 0.9 * Fx3d.fract(Fx3d.rnd(i, 4) + tm * 0.15));
            float pulse = (float) (0.5 + 0.5 * Math.sin(tm * 2 + i));
            for (int k = 0; k < 5; k++) {
                double a2 = ang - k * 0.12;
                float a = al * (1 - k / 5f) * 0.85f * (0.5f + 0.5f * pulse);
                double px = x + Math.cos(a2) * rr, pz = z + Math.sin(a2) * rr, py = yy - k * 0.03;
                if (k == 0) Fx3d.glow(c, px, py, pz, 0.14, i % 2 == 0 ? 0xE8F6FF : 0x9FE9FF, a);
                else Fx3d.dot(c, px, py, pz, 0.11 * (1 - k * 0.15), 0xCFEFFF, a * 0.7f);
            }
        }
    }

    private static double[] helix(double x, double y, double z, double w, double h, double sz, double u, double tm) {
        double ang = u * Math.PI * 2 * 2.4 + tm * 0.3;
        double rr = (w * 0.75 + 0.08 * Math.sin(u * 9)) * sz;
        return new double[]{x + Math.cos(ang) * rr, y + u * h, z + Math.sin(ang) * rr};
    }

    private static void sakura(DrawContext c, double x, double y, double z, double w, double h, double tm, double sz, float al) {
        double[] prev = null;
        for (int s = 0; s <= 60; s++) {
            double[] p = helix(x, y, z, w, h, sz, s / 60.0, tm);
            if (prev != null) Fx3d.line(c, prev[0], prev[1], prev[2], p[0], p[1], p[2], 2, 0x5A3A2E, al);
            prev = p;
        }
        for (int b = 0; b < 9; b++) {
            double u = 0.08 + 0.9 * b / 9.0;
            double[] p = helix(x, y, z, w, h, sz, u, tm);
            double[] s = Proj.to(p[0], p[1], p[2]);
            if (s == null) continue;
            Decor.blossom(c, (int) s[0], (int) s[1], Math.max(3, (int) (0.11 * Proj.pxScale / s[2])), tm * 0.4 + b, al);
        }
        for (int i = 0; i < 18; i++) {
            double u = 0.08 + 0.9 * (i % 9) / 9.0;
            double[] p = helix(x, y, z, w, h, sz, u, tm);
            double ph = Fx3d.fract(tm * 0.35 + Fx3d.rnd(i, 1));
            double px = p[0] + Math.sin(ph * 6 + i) * 0.25, pz = p[2] + Math.cos(ph * 5 + i) * 0.2;
            double py = p[1] - ph * (p[1] - y + 0.1);
            double[] s = Proj.to(px, py, pz);
            if (s == null) continue;
            int r = Math.max(2, Fx3d.px(s, 0.07));
            Ui.rrect(c, (int) s[0], (int) s[1], r + 1, r, Math.max(1, r / 2), Ui.alpha(Fx3d.argb(PINK[i % 4]), al * (float) (1 - ph * 0.7)));
        }
    }

    private static void spiral(DrawContext c, double x, double y, double z, double w, double h, double tm, double sz, float al, int col) {
        for (int strand = 0; strand < 2; strand++) {
            for (int i = 0; i < 26; i++) {
                double u = Fx3d.fract(tm * 0.22 + i / 26.0);
                double ang = u * Math.PI * 2 * 3 + strand * Math.PI;
                double rr = (w * 0.8 + 0.1) * sz;
                float a = al * (float) Math.sin(Math.PI * u);
                Fx3d.glow(c, x + Math.cos(ang) * rr, y + u * h, z + Math.sin(ang) * rr, 0.06, strand == 0 ? col : 0xFF9FD4, a);
            }
        }
    }

    private static void orbits(DrawContext c, double x, double y, double z, double w, double h, double tm, double sz, float al, int col) {
        int[] cols = {col, 0xFFFFFF, 0xFF9FD4};
        for (int o = 0; o < 3; o++) {
            double a1 = o * 1.05, a2 = o * 0.7 + 0.4;
            double R = (w * 0.9 + 0.3) * sz;
            for (int k = 0; k < 12; k++) {
                double th = tm * (1.2 + 0.3 * o) + o * 2.1 - k * 0.09;
                double bx = Math.cos(th) * R, by = 0, bz = Math.sin(th) * R;
                double y1 = by * Math.cos(a1) - bz * Math.sin(a1), z1 = by * Math.sin(a1) + bz * Math.cos(a1);
                double x2 = bx * Math.cos(a2) - y1 * Math.sin(a2), y2 = bx * Math.sin(a2) + y1 * Math.cos(a2);
                float a = al * (1 - k / 12f);
                if (k == 0) Fx3d.glow(c, x + x2, y + h * 0.5 + y2, z + z1, 0.12, cols[o], a);
                else Fx3d.dot(c, x + x2, y + h * 0.5 + y2, z + z1, 0.09 * (1 - k / 14.0), cols[o], a * 0.8f);
            }
        }
    }

    private static void halo(DrawContext c, double x, double y, double z, double w, double h, double tm, double sz, float al) {
        double cy = y + h + 0.3 + 0.04 * Math.sin(tm * 2);
        double rad = (0.32 + w * 0.15) * sz;
        double[] prev = null;
        for (int i = 0; i <= 40; i++) {
            double a = i * Math.PI * 2 / 40;
            double[] s = Proj.to(x + Math.cos(a) * rad, cy + Math.sin(a + tm) * 0.04, z + Math.sin(a) * rad);
            if (prev != null && s != null) {
                Ui.line(c, (int) prev[0], (int) prev[1], (int) s[0], (int) s[1], 5, Ui.alpha(0xFFFFE08A, al * 0.22f));
                Ui.line(c, (int) prev[0], (int) prev[1], (int) s[0], (int) s[1], 3, Ui.alpha(0xFFFFD54A, al));
            }
            prev = s;
        }
        for (int i = 0; i < 8; i++) {
            double u = Fx3d.fract(tm * 0.3 + i / 8.0), a = i * 0.785 + tm;
            Fx3d.glow(c, x + Math.cos(a) * rad, cy + u * 0.5, z + Math.sin(a) * rad, 0.05, 0xFFF2B8, al * (float) (1 - u));
        }
    }
}
