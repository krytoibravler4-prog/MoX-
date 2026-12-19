package moxvisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Собственная система частиц: летят в мире, рисуются поверх экрана через проекцию. */
public final class Particles {
    private Particles() {}

    private static final class P {
        double x, y, z, vx, vy, vz, size, grav;
        long born;
        int life, color, shape;
        int[] art;
        boolean rainbow;
        float seed;
    }

    private static final List<P> LIST = new ArrayList<>();
    private static long lastNs = System.nanoTime();

    public static void spawn(Vec3d pos, ParticleStyle s) {
        for (int i = 0; i < s.count; i++) {
            P p = new P();
            p.x = pos.x;
            p.y = pos.y;
            p.z = pos.z;
            double a = Math.random() * Math.PI * 2;
            double up = Math.random() * 2 - 1;
            double r = Math.sqrt(1 - up * up);
            double spd = s.speed * 0.5 * (0.5 + Math.random() * 0.5);
            p.vx = Math.cos(a) * r * spd;
            p.vy = (up * 0.8 + 0.3) * spd;
            p.vz = Math.sin(a) * r * spd;
            p.grav = s.gravity * 1.5;
            p.size = s.size * 0.02;
            p.life = Math.max(100, s.life * 50);
            p.born = System.currentTimeMillis();
            p.shape = s.shape;
            p.art = s.art;
            p.rainbow = s.rainbow();
            p.color = s.baseColor();
            p.seed = (float) Math.random();
            LIST.add(p);
        }
        while (LIST.size() > 700) LIST.remove(0);
    }

    public static void shape(DrawContext c, int x, int y, int s, int shape, int col, int[] art) {
        int h = s / 2;
        if (shape == 3 && art != null) {
            int g = ParticleStyle.GRID;
            int cell = Math.max(1, s / g);
            float af = ((col >>> 24) & 0xFF) / 255f;
            int ox = x - g * cell / 2, oy = y - g * cell / 2;
            for (int j = 0; j < g; j++) {
                for (int i = 0; i < g; i++) {
                    int v = art[j * g + i];
                    if (v != 0) c.fill(ox + i * cell, oy + j * cell, ox + (i + 1) * cell, oy + (j + 1) * cell, Ui.alpha(v, af));
                }
            }
        } else if (shape == 1) {
            Ui.circle(c, x, y, Math.max(1, h), col);
        } else if (shape == 2) {
            c.fill(x - h - 1, y, x + h + 2, y + 1, col);
            c.fill(x, y - h - 1, x + 1, y + h + 2, col);
        } else {
            c.fill(x - h, y - h, x - h + s, y - h + s, col);
        }
    }

    public static void render(DrawContext c) {
        long ns = System.nanoTime();
        double dt = Math.min(0.05, (ns - lastNs) / 1e9);
        lastNs = ns;
        if (LIST.isEmpty() || !Proj.ready) return;
        long ms = System.currentTimeMillis();
        Iterator<P> it = LIST.iterator();
        while (it.hasNext()) {
            P p = it.next();
            long age = ms - p.born;
            if (age >= p.life) {
                it.remove();
                continue;
            }
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.z += p.vz * dt;
            p.vy -= p.grav * dt;
            double[] s = Proj.to(p.x, p.y, p.z);
            if (s == null) continue;
            float a = Math.min(1f, (1f - (float) age / p.life) * 1.6f);
            int lim = p.shape == 3 ? 24 : 10;
            double kk = p.shape == 3 ? 2.4 : 1.0;
            int px = (int) Math.max(1, Math.min(lim, p.size * kk * Proj.pxScale / s[2]));
            int col = p.rainbow ? ParticleStyle.hsv((float) (ms / 700.0) + p.seed) : p.color;
            shape(c, (int) s[0], (int) s[1], px, p.shape, Ui.alpha(col, a), p.art);
        }
    }

    // ---------- Предпросмотр в редакторе (2D) ----------
    private static final class Q {
        double x, y, vx, vy, g;
        long born;
        int life, size, color, shape;
        int[] art;
        boolean rainbow;
        float seed;
    }

    private static final List<Q> PRE = new ArrayList<>();
    private static long preLast = 0;
    private static long preNs = System.nanoTime();

    public static void renderPreview(DrawContext c, ParticleStyle s, int bx, int by, int bw, int bh) {
        long ms = System.currentTimeMillis();
        long ns = System.nanoTime();
        double dt = Math.min(0.05, (ns - preNs) / 1e9);
        preNs = ns;

        if (ms - preLast > s.life * 50L + 500L) {
            preLast = ms;
            for (int i = 0; i < s.count; i++) {
                Q q = new Q();
                q.x = bx + bw / 2.0;
                q.y = by + bh / 2.0;
                double a = Math.random() * Math.PI * 2;
                double spd = s.speed * 16 * (0.5 + Math.random() * 0.5);
                q.vx = Math.cos(a) * spd;
                q.vy = Math.sin(a) * spd - s.speed * 4;
                q.g = s.gravity * 45.0;
                q.size = Math.max(1, (int) Math.round(s.size * 0.9));
                q.life = Math.max(100, s.life * 50);
                q.born = ms;
                q.color = s.baseColor();
                q.rainbow = s.rainbow();
                q.shape = s.shape;
                q.art = s.art;
                if (s.shape == 3) q.size *= 3;
                q.seed = (float) Math.random();
                PRE.add(q);
            }
        }
        Iterator<Q> it = PRE.iterator();
        while (it.hasNext()) {
            Q q = it.next();
            long age = ms - q.born;
            if (age >= q.life) {
                it.remove();
                continue;
            }
            q.x += q.vx * dt;
            q.y += q.vy * dt;
            q.vy += q.g * dt;
            if (q.x < bx + 2 || q.x > bx + bw - 2 || q.y < by + 2 || q.y > by + bh - 2) continue;
            float a = Math.min(1f, (1f - (float) age / q.life) * 1.6f);
            int col = q.rainbow ? ParticleStyle.hsv((float) (ms / 700.0) + q.seed) : q.color;
            shape(c, (int) q.x, (int) q.y, q.size, q.shape, Ui.alpha(col, a), q.art);
        }
    }
}
