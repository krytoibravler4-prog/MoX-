package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Эффекты на месте убийства. Рисуются в мире поверх кадра, модель игрока не меняется. */
public final class KillFx {
    private KillFx() {}

    public static final String[] MODES = {"Провал в землю", "Чёрная дыра", "Снежинки", "Души", "Салют"};

    private static final class Fx {
        double x, y, z;
        int mode, power;
        long t0;
    }

    private static final List<Fx> LIST = new ArrayList<>();
    private static final int[] DIRT = {0x6B4A2B, 0x8B6B43, 0x555555, 0x3F3F3F};
    private static final int[] FIRE = {0xFFC83D, 0xFF4D6D, 0x4DD0FF, 0x7CFF6B, 0xD18CFF, 0xFFFFFF};

    public static void start(double x, double y, double z, int mode, int power) {
        Fx f = new Fx();
        f.x = x;
        f.y = y;
        f.z = z;
        f.mode = mode;
        f.power = Math.max(1, power);
        f.t0 = System.currentTimeMillis();
        LIST.add(f);
        if (LIST.size() > 6) LIST.remove(0);
    }

    public static void render(DrawContext c, MinecraftClient mc) {
        if (LIST.isEmpty() || !Proj.ready) return;
        long now = System.currentTimeMillis();
        Iterator<Fx> it = LIST.iterator();
        while (it.hasNext()) {
            Fx f = it.next();
            double age = (now - f.t0) / 1000.0;
            if (age > 3.2) {
                it.remove();
                continue;
            }
            switch (f.mode) {
                case 0: pit(c, f, age); break;
                case 1: blackHole(c, f, age); break;
                case 2: snow(c, f, age); break;
                case 3: souls(c, f, age); break;
                default: fireworks(c, f, age); break;
            }
        }
    }

    // 1. Провал: трещины, тёмная яма, обломки уходят вниз
    private static void pit(DrawContext c, Fx f, double age) {
        double grow = Math.min(1.0, age / 0.5);
        float fa = (float) Math.max(0.0, age > 2.4 ? 1 - (age - 2.4) / 0.8 : 1.0);
        double[] sc = Proj.to(f.x, f.y, f.z);
        if (sc == null) return;
        int th = Math.max(2, Fx3d.px(sc, 0.2));
        for (int k = 5; k >= 1; k--) {
            Fx3d.ring(c, f.x, f.y + 0.03, f.z, 0.95 * grow * k / 5.0, 40, 0x0B0806, (0.45f + 0.1f * (5 - k)) * fa, th);
        }
        for (int i = 0; i < 10; i++) {
            double ang = i * 0.628 + Fx3d.rnd(i, 1);
            double len = (0.6 + 1.3 * Fx3d.rnd(i, 2)) * grow;
            double mx = f.x + Math.cos(ang + 0.25) * len * 0.5, mz = f.z + Math.sin(ang + 0.25) * len * 0.5;
            double ex = f.x + Math.cos(ang) * len, ez = f.z + Math.sin(ang) * len;
            Fx3d.line(c, f.x, f.y + 0.04, f.z, mx, f.y + 0.04, mz, 2, 0x1A120C, fa);
            Fx3d.line(c, mx, f.y + 0.04, mz, ex, f.y + 0.04, ez, 2, 0x1A120C, fa);
        }
        int n = 22 + f.power * 2;
        for (int i = 0; i < n; i++) {
            double u = age / 2.0;
            if (u >= 1) break;
            double r0 = 0.25 + 0.9 * Fx3d.rnd(i, 3);
            double ang = Fx3d.rnd(i, 4) * 6.283 + u * 3.0;
            double y = f.y + 0.3 + 0.8 * (1 - u) * (0.4 + Fx3d.rnd(i, 5)) - u * u * 2.0;
            Fx3d.dot(c, f.x + Math.cos(ang) * r0 * (1 - u), y, f.z + Math.sin(ang) * r0 * (1 - u), 0.07, DIRT[i % 4], fa * (float) (1 - u * 0.6));
        }
        for (int i = 0; i < 8; i++) {
            double ang = i * 0.785 + Fx3d.rnd(i, 6);
            Fx3d.dot(c, f.x + Math.cos(ang) * 0.9, f.y + age * 0.5 * (0.5 + Fx3d.rnd(i, 7)), f.z + Math.sin(ang) * 0.9,
                    0.22, 0x8A7F73, 0.25f * fa * (float) Math.max(0, 1 - age / 3.0));
        }
    }

    // 2. Чёрная дыра: диск из частиц втягивается в тёмное ядро
    private static void blackHole(DrawContext c, Fx f, double age) {
        double u = age / 2.8;
        if (u >= 1) return;
        double grow = u < 0.25 ? u / 0.25 : (u > 0.85 ? Math.max(0, (1 - u) / 0.15) : 1.0);
        double hx = f.x, hy = f.y + 1.1, hz = f.z;
        double[] sc = Proj.to(hx, hy, hz);
        if (sc == null) return;
        for (int k = 4; k >= 1; k--) {
            Decor.disc(c, (int) sc[0], (int) sc[1], (int) (Fx3d.px(sc, 0.55 * grow) * (1 + k * 0.35)), Ui.alpha(0xFF6A2BFF, 0.09f * (float) grow));
        }
        int n = 56 + f.power * 4;
        for (int i = 0; i < n; i++) {
            double rr = Fx3d.fract(Fx3d.rnd(i, 2) - age * 0.35);
            double R = 1.6 * grow * rr + 0.05;
            double ang = Fx3d.rnd(i, 1) * 6.283 + age * (2.5 + 3.0 / (rr + 0.2));
            double x = hx + Math.cos(ang) * R, z = hz + Math.sin(ang) * R, y = hy + Math.sin(ang) * R * 0.22;
            int col = Fx3d.mix(0x8B5CF6, 0xFFFFFF, (float) (1 - rr));
            Fx3d.dot(c, x, y, z, 0.05 + 0.04 * (1 - rr), col, (float) ((0.3 + 0.7 * (1 - rr)) * grow));
        }
        int cr = Math.max(3, Fx3d.px(sc, 0.34 * grow));
        Decor.disc(c, (int) sc[0], (int) sc[1], cr, 0xFF000000);
        Ui.outline(c, (int) sc[0] - cr, (int) sc[1] - cr, cr * 2, cr * 2, 0);
        if (u > 0.9) Decor.disc(c, (int) sc[0], (int) sc[1], Fx3d.px(sc, 1.2), Ui.alpha(0xFFFFFFFF, (float) (u - 0.9) * 8f));
    }

    // 3. Снежинки: разлетаются и уносятся вверх
    private static void snow(DrawContext c, Fx f, double age) {
        int n = 26 + f.power * 3;
        float fade = (float) Math.max(0, 1 - age / 3.0);
        for (int i = 0; i < n; i++) {
            double rad = (0.6 + 1.4 * Fx3d.rnd(i, 2)) * Math.sqrt(age) * 0.9;
            double ang = Fx3d.rnd(i, 1) * 6.283 + age * (1.2 + Fx3d.rnd(i, 3));
            double x = f.x + Math.cos(ang) * rad, z = f.z + Math.sin(ang) * rad;
            double y = f.y + 0.9 + age * age * 0.5 * (0.5 + Fx3d.rnd(i, 4)) + Fx3d.rnd(i, 5) * 0.6;
            double[] s = Proj.to(x, y, z);
            if (s == null) continue;
            int L = Fx3d.px(s, 0.1 * (0.7 + Fx3d.rnd(i, 5))) + 1;
            int col = Ui.alpha(i % 2 == 0 ? 0xFFFFFFFF : 0xFFBFE6FF, fade);
            for (int k = 0; k < 3; k++) {
                double a2 = k * Math.PI / 3 + age * 2;
                int dx = (int) (Math.cos(a2) * L), dy = (int) (Math.sin(a2) * L);
                Ui.line(c, (int) s[0] - dx, (int) s[1] - dy, (int) s[0] + dx, (int) s[1] + dy, 1, col);
            }
        }
        Fx3d.glow(c, f.x, f.y + 1.0, f.z, 0.4, 0xBFE6FF, fade * 0.5f);
    }

    // 4. Души: светящиеся шлейфы поднимаются вверх
    private static void souls(DrawContext c, Fx f, double age) {
        float fade = (float) Math.max(0, 1 - age / 3.0);
        for (int w = 0; w < 5; w++) {
            double ph = w * 1.256;
            for (int k = 0; k < 9; k++) {
                double tt = age - k * 0.06;
                if (tt < 0) continue;
                double rr = 0.35 + 0.15 * Math.sin(tt * 3 + w);
                double x = f.x + Math.cos(ph + tt * 2.2) * rr, z = f.z + Math.sin(ph + tt * 2.2) * rr;
                double y = f.y + 0.6 + tt * 0.9;
                float a = (1 - k / 9f) * fade;
                if (k == 0) Fx3d.glow(c, x, y, z, 0.16, 0x9FF4FF, a);
                else Fx3d.dot(c, x, y, z, 0.12 * (1 - k / 12.0), 0xCFF8FF, a * 0.8f);
            }
        }
        Fx3d.ring(c, f.x, f.y + 0.03, f.z, age * 1.4, 36, 0x9FF4FF, (float) Math.max(0, 1 - age / 1.8), 2);
    }

    // 5. Салют: разноцветные искры с шлейфами
    private static void fireworks(DrawContext c, Fx f, double age) {
        int n = 44 + f.power * 4;
        double cy = f.y + 1.6;
        float fade = (float) Math.max(0, 1 - age / 2.4);
        for (int i = 0; i < n; i++) {
            double th = Fx3d.rnd(i, 1) * 6.283, ph = Math.acos(2 * Fx3d.rnd(i, 2) - 1);
            double sp = 2.2 + Fx3d.rnd(i, 3) * 1.6;
            double dx = Math.sin(ph) * Math.cos(th), dy = Math.cos(ph), dz = Math.sin(ph) * Math.sin(th);
            for (int k = 0; k < 4; k++) {
                double a = Math.max(0, age - k * 0.04);
                double x = f.x + dx * sp * a * 0.55, z = f.z + dz * sp * a * 0.55;
                double y = cy + dy * sp * a * 0.55 - 0.6 * a * a;
                Fx3d.dot(c, x, y, z, k == 0 ? 0.09 : 0.06, FIRE[i % 6], fade * (1 - k / 4f));
            }
        }
        if (age < 0.18) Fx3d.glow(c, f.x, cy, f.z, 0.9, 0xFFFFFF, (float) (1 - age / 0.18));
    }
}
