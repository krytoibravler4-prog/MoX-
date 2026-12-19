package moxvisual;

import net.minecraft.client.gui.DrawContext;

/**
 * Декор меню: анимация вокруг панели. back() рисуется под панелью, front() поверх неё.
 * Всё считается от времени, поэтому состояния нет. Те же функции рисуют и превью-карточки.
 */
public final class Decor {
    private Decor() {}

    public static final String[] NAMES = {"Без декора", "Сакура", "Море", "Космос", "Неон", "Зима"};
    public static int idx = 1;

    private static float rnd(int i, int k) {
        double v = Math.sin(i * 12.9898 + k * 78.233) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    private static double mod(double v, double m) {
        return v - Math.floor(v / m) * m;
    }

    private static int col(int rgb, float a) {
        return Ui.alpha(0xFF000000 | rgb, a);
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /** Круг любого радиуса (заливка строками). */
    static void disc(DrawContext c, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.sqrt((double) r * r - (double) dy * dy);
            c.fill(cx - half, cy + dy, cx + half, cy + dy + 1, color);
        }
    }

    /** Мягкое пятно света из нескольких колец. */
    private static void glowSpot(DrawContext c, int cx, int cy, int r, int rgb, float a) {
        for (int i = 5; i >= 1; i--) disc(c, cx, cy, r * i / 5, col(rgb, a * 0.18f));
    }

    private static void slant(DrawContext c, double x0, double y0, double x1, double y1, int color) {
        int n = (int) Math.abs(y1 - y0);
        if (n <= 0) return;
        for (int i = 0; i <= n; i++) {
            double u = i / (double) n;
            int x = (int) (x0 + (x1 - x0) * u), y = (int) (y0 + (y1 - y0) * u);
            c.fill(x, y, x + 1, y + 1, color);
        }
    }

    public static void back(DrawContext c, int id, int x, int y, int w, int h, int px, int py, int pw, int ph, float a, double t) {
        switch (id) {
            case 1: petals(c, x, y, w, h, 34, t, a, 0); break;
            case 2: seaBack(c, x, y, w, h, a, t); break;
            case 3: spaceBack(c, x, y, w, h, px, py, pw, ph, a, t); break;
            case 4: neonBack(c, x, y, w, h, a, t); break;
            case 5: winterBack(c, x, y, w, h, a, t); break;
            default: break;
        }
    }

    public static void front(DrawContext c, int id, int x, int y, int w, int h, int px, int py, int pw, int ph, float a, double t) {
        switch (id) {
            case 1: sakuraFront(c, x, y, w, h, px, py, pw, ph, a, t); break;
            case 2: seaFront(c, x, y, w, h, a, t); break;
            case 3: spaceFront(c, px, py, pw, ph, a, t); break;
            case 4: neonFront(c, px, py, pw, ph, a, t); break;
            case 5: winterFront(c, x, y, w, h, px, py, pw, ph, a, t); break;
            default: break;
        }
    }

    // =================== 1. САКУРА ===================
    private static final int[] PINK = {0xFFB7C5, 0xFFD1DC, 0xF9A8C0, 0xFFE4EC};

    private static void petals(DrawContext c, int x, int y, int w, int h, int n, double t, float a, int seed) {
        for (int i = 0; i < n; i++) {
            int s = i + seed * 100;
            double speed = 16 + 22 * rnd(s, 3);
            double yy = mod(t * speed + rnd(s, 1) * (h + 24), h + 24) - 12;
            double xx = mod(rnd(s, 2) * w + t * (6 + 9 * rnd(s, 4)) + Math.sin(t * 1.2 + rnd(s, 5) * 6.28) * 12, w + 20) - 10;
            float tilt = (float) Math.abs(Math.cos(t * 1.8 + rnd(s, 6) * 6.28));
            int pw = (int) (3 + 3 * tilt), ph = (int) (3 + 2 * (1 - tilt));
            Ui.rrect(c, x + (int) xx, y + (int) yy, pw, ph, Math.max(1, Math.min(pw, ph) / 2), col(PINK[s % 4], a * 0.9f));
        }
    }

    static void blossom(DrawContext c, int cx, int cy, int r, double rot, float a) {
        for (int k = 0; k < 5; k++) {
            double ang = rot + k * Math.PI * 2 / 5;
            int ox = (int) Math.round(Math.cos(ang) * r * 0.62), oy = (int) Math.round(Math.sin(ang) * r * 0.62);
            Ui.circle(c, cx + ox, cy + oy, Math.max(2, (int) (r * 0.5)), col(k % 2 == 0 ? 0xFFC2D1 : 0xFFB0C4, a));
        }
        Ui.circle(c, cx, cy, Math.max(1, (int) (r * 0.28)), col(0xE0457B, a));
    }

    private static double[] bez(double[] p, double u) {
        double v = 1 - u;
        return new double[]{
                v * v * v * p[0] + 3 * v * v * u * p[2] + 3 * v * u * u * p[4] + u * u * u * p[6],
                v * v * v * p[1] + 3 * v * v * u * p[3] + 3 * v * u * u * p[5] + u * u * u * p[7]};
    }

    private static void branch(DrawContext c, double[] p, int blossoms, double t, float a, int seed) {
        int steps = 36;
        double[] prev = bez(p, 0);
        for (int i = 1; i <= steps; i++) {
            double u = i / (double) steps;
            double[] q = bez(p, u);
            q[1] += Math.sin(t * 1.1 + u * 4) * 1.2 * u;
            Ui.line(c, (int) prev[0], (int) prev[1], (int) q[0], (int) q[1], u < 0.5 ? 3 : 2, col(0x5A3A2E, a));
            prev = q;
        }
        for (int k = 0; k < blossoms; k++) {
            double u = 0.15 + 0.85 * (k + rnd(seed, k) * 0.6) / blossoms;
            double[] q = bez(p, Math.min(1.0, u));
            q[1] += Math.sin(t * 1.1 + u * 4) * 1.2 * u;
            blossom(c, (int) q[0] + (int) ((rnd(seed, k + 9) - 0.5) * 8), (int) q[1] + (int) ((rnd(seed, k + 19) - 0.5) * 8),
                    5 + (int) (rnd(seed, k + 29) * 3), t * 0.15 + k, a);
        }
    }

    private static void sakuraFront(DrawContext c, int x, int y, int w, int h, int px, int py, int pw, int ph, float a, double t) {
        double r = px + pw, b = py + ph;
        branch(c, new double[]{r + 30, py - 26, r - 10, py - 34, r - 90, py - 12, r - 150, py + 14}, 9, t, a, 3);
        branch(c, new double[]{r + 44, py + ph * 0.58, r + 18, py + ph * 0.52, r + 2, py + ph * 0.4, r - 6, py + ph * 0.32}, 5, t, a, 8);
        branch(c, new double[]{px - 30, b + 10, px + 6, b + 14, px + 60, b + 8, px + 110, b + 2}, 6, t, a, 13);
        petals(c, x, y, w, h, 10, t, a * 0.85f, 7);
    }

    // =================== 2. МОРЕ ===================
    private static void seaBack(DrawContext c, int x, int y, int w, int h, float a, double t) {
        for (int i = 0; i < 10; i++) c.fill(x, y + h * i / 10, x + w, y + h * (i + 1) / 10, col(0x0A5C8C, a * 0.035f * (i + 1)));
        for (int k = 0; k < 4; k++) {
            double sx = x + w * (0.15 + 0.22 * k) + Math.sin(t * 0.3 + k) * 14;
            int lim = (int) (h * 0.8);
            for (int yy = 0; yy < lim; yy += 2) {
                int xx = (int) (sx + yy * 0.35);
                c.fill(xx, y + yy, xx + 10 + yy / 16, y + yy + 2, col(0xBFEFFF, a * 0.05f * (1 - yy / (float) lim)));
            }
        }
        for (int k = 0; k < 16; k++) {
            double bx = x + k * (w / 16.0) + rnd(k, 1) * 10;
            int hgt = 18 + (int) (20 * rnd(k, 2));
            for (int s = 0; s < hgt / 4; s++) {
                int xx = (int) (bx + Math.sin(t * 1.5 + k + s * 0.5) * (s * 0.8));
                c.fill(xx, y + h - s * 4 - 4, xx + 3, y + h - s * 4, col(k % 2 == 0 ? 0x1F9D6B : 0x2BB673, a * 0.85f));
            }
        }
        int[] wc = {0x1C7FB0, 0x2699C2, 0x4FC3D9};
        for (int L = 0; L < 3; L++) {
            double base = y + h * (0.72 + 0.08 * L), amp = 4 + 2 * L, k = 0.035 + 0.01 * L, sp = 0.9 + 0.4 * L;
            for (int xx = x; xx < x + w; xx += 2) {
                int yy = (int) (base + Math.sin(xx * k + t * sp + L * 1.7) * amp + Math.sin(xx * k * 2.3 - t * sp * 1.3) * amp * 0.4);
                c.fill(xx, yy, xx + 2, y + h, col(wc[L], a * 0.3f));
            }
        }
        bubbles(c, x, y, w, h, 20, t, a * 0.9f, 0);
        int[] fc = {0xFF963C, 0xFFCD5A, 0xFF7FA8, 0xFFB347};
        for (int i = 0; i < 4; i++) {
            boolean right = i % 2 == 0;
            double sp = 0.03 + 0.025 * rnd(i, 1);
            double fx = mod(t * sp * w * (right ? 1 : -1) + rnd(i, 2) * w, w + 60) - 30;
            int fy = y + (int) (h * (0.2 + 0.45 * rnd(i, 3)) + Math.sin(t * 2 + i) * 4);
            int bx = x + (int) fx;
            int color = col(fc[i], a * 0.95f);
            Ui.rrect(c, bx, fy, 12, 6, 3, color);
            Ui.rrect(c, right ? bx - 5 : bx + 11, fy + 1, 5, 4, 1, color);
            c.fill(right ? bx + 9 : bx + 2, fy + 2, (right ? bx + 9 : bx + 2) + 1, fy + 3, col(0xFFFFFF, a));
        }
    }

    private static void bubbles(DrawContext c, int x, int y, int w, int h, int n, double t, float a, int seed) {
        for (int i = 0; i < n; i++) {
            int s = i + seed * 50;
            double bx = x + rnd(s, 1) * w + Math.sin(t * 0.8 + s) * 5;
            double by = y + h - mod(t * (h * (0.12 + 0.12 * rnd(s, 2))) + rnd(s, 3) * (h + 12), h + 12) + 6;
            int r = 1 + (int) (rnd(s, 4) * 3);
            Ui.circle(c, (int) bx, (int) by, r + 1, col(0xDFF7FF, a * 0.22f));
            Ui.circle(c, (int) bx, (int) by, r, col(0x9FDDF0, a * 0.2f));
            c.fill((int) bx - r + 1, (int) by - r + 1, (int) bx - r + 2, (int) by - r + 2, col(0xFFFFFF, a * 0.8f));
        }
    }

    private static void seaFront(DrawContext c, int x, int y, int w, int h, float a, double t) {
        bubbles(c, x, y, w, h, 7, t, a, 5);
    }

    // =================== 3. КОСМОС ===================
    private static void spaceBack(DrawContext c, int x, int y, int w, int h, int px, int py, int pw, int ph, float a, double t) {
        c.fill(x, y, x + w, y + h, col(0x12063A, a * 0.3f));
        glowSpot(c, x + w / 5, y + h / 4, Math.max(20, Math.min(w, h) / 3), 0x7C3AED, a);
        glowSpot(c, x + w * 4 / 5, y + h * 3 / 4, Math.max(20, Math.min(w, h) / 3), 0xEC4899, a);
        int stars = Math.max(30, w * h / 1800);
        for (int i = 0; i < stars; i++) {
            int sx = x + (int) (rnd(i, 1) * w), sy = y + (int) (rnd(i, 2) * h);
            double tw = Math.sin(t * (0.8 + 2 * rnd(i, 3)) + rnd(i, 4) * 6.28);
            float al = (float) (0.35 + 0.65 * tw * tw);
            int sz = rnd(i, 5) > 0.88 ? 2 : 1;
            c.fill(sx, sy, sx + sz, sy + sz, col(rnd(i, 6) > 0.7 ? 0xBFD6FF : 0xFFFFFF, a * al));
        }
        double cyc = mod(t / 5.0, 1.0);
        if (cyc < 0.22) {
            double p = cyc / 0.22;
            double hx = x + w * (0.92 - p * 0.55), hy = y + h * (0.05 + p * 0.35);
            for (int k = 0; k < 12; k++) {
                double f = k / 12.0;
                Ui.line(c, (int) (hx + k * 2.6), (int) (hy - k * 1.1), (int) (hx + k * 2.6 + 2), (int) (hy - k * 1.1 - 1), 1,
                        col(0xFFFFFF, a * (float) (1 - f) * (float) Math.sin(p * Math.PI)));
            }
        }
        int pr = Math.max(14, Math.min(w, h) / 6);
        int cx = px + pw + pr / 2, cy = py + pr + 6;
        if (pw >= w) {
            cx = x + w * 3 / 4;
            cy = y + h / 4;
        }
        disc(c, cx, cy, pr, col(0x6E50D2, a));
        disc(c, cx - pr / 4, cy - pr / 4, pr * 3 / 4, col(0xAA8CFF, a * 0.5f));
        for (int k = 0; k < 120; k++) {
            double ang = k / 120.0 * Math.PI * 2;
            double xr = Math.cos(ang) * pr * 1.6, yr = Math.sin(ang) * pr * 0.35;
            double rx = xr * Math.cos(-0.35) - yr * Math.sin(-0.35), ry = xr * Math.sin(-0.35) + yr * Math.cos(-0.35);
            c.fill(cx + (int) rx, cy + (int) ry, cx + (int) rx + 2, cy + (int) ry + 1, col(0xE6D2FF, a * 0.85f));
        }
        int mr = Math.max(5, pr / 3);
        int mx = px - mr, my = py + ph - mr * 2;
        if (pw >= w) {
            mx = x + w / 5;
            my = y + h * 3 / 4;
        }
        disc(c, mx, my, mr, col(0xF3E9C8, a));
        disc(c, mx + mr / 3, my - mr / 4, mr / 3, col(0xD9CBA3, a));
    }

    private static void spaceFront(DrawContext c, int px, int py, int pw, int ph, float a, double t) {
        int[][] pts = {{px, py}, {px + pw, py}, {px, py + ph}, {px + pw, py + ph}};
        for (int i = 0; i < 4; i++) {
            double tw = 0.5 + 0.5 * Math.sin(t * 2 + i * 1.7);
            int r = 3 + (int) (4 * tw);
            float al = (float) (0.5 + 0.5 * tw);
            c.fill(pts[i][0] - r, pts[i][1], pts[i][0] + r + 1, pts[i][1] + 1, col(0xFFFFFF, a * al));
            c.fill(pts[i][0], pts[i][1] - r, pts[i][0] + 1, pts[i][1] + r + 1, col(0xFFFFFF, a * al));
        }
    }

    // =================== 4. НЕОН ===================
    private static void neonBack(DrawContext c, int x, int y, int w, int h, float a, double t) {
        int hy = y + (int) (h * 0.62), sx = x + w / 2;
        c.fill(x, y, x + w, y + h, col(0x1A0630, a * 0.3f));
        for (int i = 0; i < 14; i++) c.fill(x, hy - i * 4 - 4, x + w, hy - i * 4, col(0xFF3C9F, a * 0.05f * (1 - i / 14f)));
        int R = (int) (Math.min(w, h) * 0.2);
        for (int yy = hy - R; yy <= hy; yy++) {
            int k = hy - yy;
            int half = (int) Math.sqrt(Math.max(0, (double) R * R - (double) (yy - hy) * (yy - hy)));
            boolean cut = k < R * 0.6 && (k % 7) < (int) (4 * (1 - k / (R * 0.6)));
            if (cut) continue;
            float tt = (float) (yy - (hy - R)) / Math.max(1, R);
            c.fill(sx - half, yy, sx + half, yy + 1, col(mix(0xFFE15A, 0xFF2D95, tt), a * 0.95f));
        }
        int gh = y + h - hy;
        c.fill(x, hy, x + w, y + h, col(0x12031F, a * 0.55f));
        for (int i = 1; i <= 12; i++) {
            double p = Math.pow((i + mod(t * 0.6, 1.0)) / 13.0, 2.0);
            int yy = hy + (int) (gh * p);
            c.fill(x, yy, x + w, yy + 1, col(i % 2 == 0 ? 0xFF2D95 : 0x37E8FF, a * (float) (0.25 + 0.5 * p)));
        }
        for (int j = -10; j <= 10; j++) {
            slant(c, sx + j * w * 0.012, hy, sx + j * w * 0.11, y + h, col(j % 2 == 0 ? 0xB43CFF : 0x37E8FF, a * 0.5f));
        }
        c.fill(x, hy, x + w, hy + 1, col(0x37E8FF, a * 0.9f));
    }

    private static void neonFront(DrawContext c, int px, int py, int pw, int ph, float a, double t) {
        float pu = (float) (0.55 + 0.35 * Math.sin(t * 2.2));
        Ui.outline(c, px - 2, py - 2, pw + 4, ph + 4, col(0x37E8FF, a * pu * 0.8f));
        Ui.outline(c, px - 4, py - 4, pw + 8, ph + 8, col(0xFF2D95, a * pu * 0.5f));
        int L = 16, pk = col(0xFF2D95, a);
        c.fill(px - 4, py - 4, px - 4 + L, py - 2, pk);
        c.fill(px - 4, py - 4, px - 2, py - 4 + L, pk);
        c.fill(px + pw + 4 - L, py - 4, px + pw + 4, py - 2, pk);
        c.fill(px + pw + 2, py - 4, px + pw + 4, py - 4 + L, pk);
        c.fill(px - 4, py + ph + 2, px - 4 + L, py + ph + 4, pk);
        c.fill(px - 4, py + ph + 4 - L, px - 2, py + ph + 4, pk);
        c.fill(px + pw + 4 - L, py + ph + 2, px + pw + 4, py + ph + 4, pk);
        c.fill(px + pw + 2, py + ph + 4 - L, px + pw + 4, py + ph + 4, pk);
    }

    // =================== 5. ЗИМА ===================
    private static void snow(DrawContext c, int x, int y, int w, int h, int n, double t, float a, int seed) {
        for (int i = 0; i < n; i++) {
            int s = i + seed * 100;
            double yy = mod(t * (14 + 20 * rnd(s, 3)) + rnd(s, 1) * (h + 10), h + 10) - 5;
            double xx = mod(rnd(s, 2) * w + Math.sin(t * 0.9 + rnd(s, 5) * 6.28) * 10 + t * 3, w + 10) - 5;
            int sz = rnd(s, 4) > 0.8 ? 2 : 1;
            c.fill(x + (int) xx, y + (int) yy, x + (int) xx + sz, y + (int) yy + sz, col(0xFFFFFF, a * (0.6f + 0.4f * rnd(s, 6))));
        }
    }

    private static void winterBack(DrawContext c, int x, int y, int w, int h, float a, double t) {
        c.fill(x, y, x + w, y + h, col(0x0A2A5A, a * 0.16f));
        glowSpot(c, x + w / 2, y + h / 8, Math.max(24, Math.min(w, h) / 2), 0x9CD3FF, a * 0.5f);
        for (int k = 0; k < 4; k++) {
            int cx = x + (int) (w * (0.12 + 0.25 * k + 0.05 * rnd(k, 1)));
            int cy = y + (int) (h * (0.2 + 0.5 * rnd(k, 2)));
            int r = 5 + (int) (4 * rnd(k, 3));
            double rot = t * 0.3 + k;
            for (int arm = 0; arm < 3; arm++) {
                double ang = rot + arm * Math.PI / 3;
                int dx = (int) (Math.cos(ang) * r), dy = (int) (Math.sin(ang) * r);
                Ui.line(c, cx - dx, cy - dy, cx + dx, cy + dy, 1, col(0xE8F4FF, a * 0.75f));
            }
        }
        snow(c, x, y, w, h, Math.max(30, w * h / 1500), t, a, 0);
    }

    private static void winterFront(DrawContext c, int x, int y, int w, int h, int px, int py, int pw, int ph, float a, double t) {
        for (int k = 0; k < pw / 18; k++) disc(c, px + 10 + k * 18, py - 4, 4 + (int) (3 * rnd(k, 1)), col(0xFFFFFF, a * 0.95f));
        Ui.rrect(c, px - 3, py - 4, pw + 6, 8, 4, col(0xFFFFFF, a * 0.97f));
        for (int k = 0; k < (pw - 20) / 11; k++) {
            int ix = px + 10 + k * 11, len = 4 + (int) (6 * rnd(k, 2));
            for (int r = 0; r < len; r++) {
                int half = Math.max(0, (int) (2.5 * (1 - r / (double) len)));
                c.fill(ix - half, py + 3 + r, ix + half + 1, py + 4 + r, col(0xCFEBFF, a * 0.9f));
            }
        }
        for (int k = 0; k < pw / 26 + 1; k++) disc(c, px + 6 + k * 26, py + ph + 4, 9, col(0xFFFFFF, a * 0.96f));
        snow(c, x, y, w, h, 14, t, a, 3);
    }
}
