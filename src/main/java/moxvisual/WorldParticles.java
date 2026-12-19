package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Падающие и парящие частицы вокруг игрока: снег, сакура, дождь и другие. Всё считается от времени. */
public final class WorldParticles {
    private WorldParticles() {}

    public static final String[] MODES = {"Снег", "Сакура", "Осень", "Дождь", "Светлячки", "Конфетти", "Искры", "Звёздная пыль"};
    private static final int[] PINK = {0xFFB7C5, 0xFFD1DC, 0xF9A8C0, 0xFFE4EC};
    private static final int[] LEAF = {0xE8590C, 0xF59F00, 0xC92A2A, 0xA1741B};
    private static final int[] CONF = {0xFF4D6D, 0xFFC83D, 0x4DD0FF, 0x7CFF6B, 0xD18CFF, 0xFFFFFF};

    public static void render(DrawContext c, MinecraftClient mc) {
        Module m = MoXVisual.get("worldparticles");
        if (m == null || !m.enabled || !Proj.ready || mc.world == null || mc.player == null) return;
        int mode = m.getInt("mode"), n = m.getInt("density"), sp = m.getInt("speed");
        int size = m.getInt("size"), wind = m.getInt("wind"), R = m.getInt("radius");
        float op = m.getInt("opacity") / 100f;
        double t = System.nanoTime() / 1e9;
        Vec3d pp = mc.player.getPos();
        boolean sky = mode <= 3 || mode == 5;
        double rad = (mode == 4 || mode == 6 || mode == 7) ? Math.min(R, 14) : R;
        double span = rad * 2.0;
        double hh = (mode == 4 || mode == 7) ? 6.0 : Math.max(8.0, R * 0.9);
        double yb = pp.y - 3.0;

        for (int i = 0; i < n; i++) {
            float r1 = Fx3d.rnd(i, 1), r2 = Fx3d.rnd(i, 2), r3 = Fx3d.rnd(i, 3), r4 = Fx3d.rnd(i, 4), r5 = Fx3d.rnd(i, 5);
            double sway = Math.sin(t * (0.6 + r3) + r2 * 6.283);
            double drift = wind * 0.35 * t * (0.6 + r4 * 0.8);
            double ox = Fx3d.wrap(r1 * span + drift + sway * 0.9 - pp.x, span) - rad;
            double oz = Fx3d.wrap(r5 * span + drift * 0.3 + Math.cos(t * 0.8 + r5 * 6.283) * 0.6 - pp.z, span) - rad;
            double dist = Math.sqrt(ox * ox + oz * oz);
            if (dist > rad) continue;

            double oy;
            double vr = 0.7 + 0.6 * r4;
            switch (mode) {
                case 0: oy = Fx3d.wrap(r3 * hh * 7 - t * 0.18 * sp * vr - yb, hh); break;
                case 1: oy = Fx3d.wrap(r3 * hh * 7 - t * 0.14 * sp * vr - yb, hh); break;
                case 2: oy = Fx3d.wrap(r3 * hh * 7 - t * 0.16 * sp * vr - yb, hh); break;
                case 3: oy = Fx3d.wrap(r3 * hh * 7 - t * 1.6 * sp * vr - yb, hh); break;
                case 5: oy = Fx3d.wrap(r3 * hh * 7 - t * 0.2 * sp * vr - yb, hh); break;
                case 6: oy = Fx3d.wrap(r3 * hh * 7 + t * 0.22 * sp * vr - yb, hh); break;
                case 7: oy = Fx3d.wrap(r3 * hh * 7 + Math.sin(t * 0.4 * (0.3 + sp * 0.1) + r2 * 6.0) * 0.8 - yb, hh); break;
                default: oy = Fx3d.wrap(r3 * hh * 7 + Math.sin(t * 0.7 + r1 * 6.0) * 0.5 - yb, hh); break;
            }
            double wx = pp.x + ox, wy = yb + oy, wz = pp.z + oz;
            if (sky && !mc.world.isSkyVisible(BlockPos.ofFloored(wx, wy, wz))) continue;
            double[] s = Proj.to(wx, wy, wz);
            if (s == null) continue;

            float edge = (float) Math.min(1.0, (rad - dist) / (rad * 0.3));
            float near = (float) Math.min(1.0, dist / 1.5);
            float a = op * edge * near;
            if (a <= 0.03f) continue;
            int px = (int) Math.max(1, Math.min(14, size * 0.04 * Proj.pxScale / s[2]));
            int xi = (int) s[0], yi = (int) s[1];
            float tilt = (float) Math.abs(Math.cos(t * 1.8 + r2 * 6.283));

            switch (mode) {
                case 0: {
                    int col = Ui.alpha(0xFFE8F4FF, a);
                    c.fill(xi, yi, xi + px, yi + px, col);
                    if (px >= 3) {
                        c.fill(xi - 1, yi + px / 2, xi + px + 1, yi + px / 2 + 1, Ui.alpha(0xFFFFFFFF, a * 0.7f));
                        c.fill(xi + px / 2, yi - 1, xi + px / 2 + 1, yi + px + 1, Ui.alpha(0xFFFFFFFF, a * 0.7f));
                    }
                    break;
                }
                case 1:
                    Ui.rrect(c, xi, yi, px + 1 + (int) (px * tilt), px + (int) (px * (1 - tilt) * 0.8), Math.max(1, px / 2), Ui.alpha(Fx3d.argb(PINK[i % 4]), a));
                    break;
                case 2:
                    Ui.rrect(c, xi, yi, px + 2 + (int) (px * tilt), px + 1, Math.max(1, px / 2), Ui.alpha(Fx3d.argb(LEAF[i % 4]), a));
                    break;
                case 3:
                    c.fill(xi, yi, xi + 1, yi + Math.max(3, px * 3), Ui.alpha(0xFF9FD3FF, a * 0.75f));
                    break;
                case 4: {
                    float pulse = (float) (0.45 + 0.55 * Math.sin(t * 2 + r1 * 6.283));
                    Decor.disc(c, xi, yi, px * 2, Ui.alpha(0xFFD8FF5A, a * 0.15f * pulse));
                    Decor.disc(c, xi, yi, Math.max(1, px / 2 + 1), Ui.alpha(0xFFEFFF8A, a * pulse));
                    break;
                }
                case 5: {
                    int cw = 1 + (int) (px * Math.abs(Math.sin(t * 3 + r1 * 9)));
                    c.fill(xi, yi, xi + px, yi + Math.max(1, cw), Ui.alpha(Fx3d.argb(CONF[i % 6]), a));
                    break;
                }
                case 6: {
                    int col = Fx3d.mix(0xFF7A1A, 0xFFE066, r1);
                    Decor.disc(c, xi, yi, Math.max(1, px / 2), Ui.alpha(Fx3d.argb(col), a));
                    c.fill(xi, yi + px / 2, xi + 1, yi + px / 2 + 3, Ui.alpha(Fx3d.argb(col), a * 0.5f));
                    break;
                }
                default: {
                    float tw = (float) (0.35 + 0.65 * Math.pow(Math.sin(t * (1 + r3 * 2) + r1 * 6.283), 2));
                    int col = i % 3 == 0 ? 0xFFBFD6FF : (i % 3 == 1 ? 0xFFFFFFFF : 0xFFFFC8F0);
                    c.fill(xi - px, yi, xi + px + 1, yi + 1, Ui.alpha(col, a * tw));
                    c.fill(xi, yi - px, xi + 1, yi + px + 1, Ui.alpha(col, a * tw));
                    break;
                }
            }
        }
    }
}
