package moxvisual;

import net.minecraft.client.font.TextRenderer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public final class Ui {
    private Ui() {}

    public static int alpha(int argb, float f) {
        f = Math.max(0f, Math.min(1f, f));
        int a = (int) (((argb >>> 24) & 0xFF) * f);
        return (a << 24) | (argb & 0xFFFFFF);
    }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (int) (((a >>> 24) & 0xFF) + (((b >>> 24) & 0xFF) - ((a >>> 24) & 0xFF)) * t);
        int ar = (int) (((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
        int ag = (int) (((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
        int ab = (int) ((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return (aa << 24) | (ar << 16) | (ag << 8) | ab;
    }

    private static final float[][] CORNERS = new float[24][];

    /** Покрытие пикселей левого верхнего угла (суперсэмплинг 4x4) — даёт сглаженные края. */
    private static float[] corner(int r) {
        if (CORNERS[r] == null) {
            float[] a = new float[r * r];
            for (int i = 0; i < r; i++) {
                for (int j = 0; j < r; j++) {
                    int in = 0;
                    for (int sy = 0; sy < 4; sy++) {
                        for (int sx = 0; sx < 4; sx++) {
                            double px = j + (sx + 0.5) / 4.0;
                            double py = i + (sy + 0.5) / 4.0;
                            double dx = r - px, dy = r - py;
                            if (dx * dx + dy * dy <= (double) r * r) in++;
                        }
                    }
                    a[i * r + j] = in / 16f;
                }
            }
            CORNERS[r] = a;
        }
        return CORNERS[r];
    }

    /** Скруглённый прямоугольник со сглаженными (антиалиас) углами. */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(Math.min(w, h) / 2, 23)));
        if (r == 0) {
            c.fill(x, y, x + w, y + h, color);
            return;
        }
        float[] cv = corner(r);
        for (int i = 0; i < r; i++) {
            int full = r;
            for (int j = 0; j < r; j++) {
                if (cv[i * r + j] >= 0.999f) {
                    full = j;
                    break;
                }
            }
            for (int j = 0; j < full; j++) {
                float k = cv[i * r + j];
                if (k <= 0.02f) continue;
                int col = alpha(color, k);
                c.fill(x + j, y + i, x + j + 1, y + i + 1, col);
                c.fill(x + w - 1 - j, y + i, x + w - j, y + i + 1, col);
                c.fill(x + j, y + h - 1 - i, x + j + 1, y + h - i, col);
                c.fill(x + w - 1 - j, y + h - 1 - i, x + w - j, y + h - i, col);
            }
            c.fill(x + full, y + i, x + w - full, y + i + 1, color);
            c.fill(x + full, y + h - 1 - i, x + w - full, y + h - i, color);
        }
        c.fill(x, y + r, x + w, y + h - r, color);
    }

    public static void circle(DrawContext c, int cx, int cy, int r, int color) {
        rrect(c, cx - r, cy - r, r * 2, r * 2, r, color);
    }

    /** Мягкая тень из нескольких полупрозрачных слоёв. */
    public static void shadow(DrawContext c, int x, int y, int w, int h, int r, int spread, int color, float strength) {
        for (int i = spread; i >= 1; i--) {
            float a = strength * (1f - (i - 1f) / spread) / spread * 2.2f;
            rrect(c, x - i, y - i, w + 2 * i, h + 2 * i, r + i, alpha(color, a));
        }
    }

    public static void outline(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x, y, x + w, y + 1, color);
        c.fill(x, y + h - 1, x + w, y + h, color);
        c.fill(x, y + 1, x + 1, y + h - 1, color);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public static void line(DrawContext c, int x1, int y1, int x2, int y2, int th, int color) {
        int dx = x2 - x1, dy = y2 - y1;
        int n = Math.max(Math.abs(dx), Math.abs(dy));
        if (n == 0) {
            c.fill(x1, y1, x1 + th, y1 + th, color);
            return;
        }
        n = Math.min(n, 400);
        for (int i = 0; i <= n; i++) {
            int x = x1 + dx * i / n, y = y1 + dy * i / n;
            c.fill(x, y, x + th, y + th, color);
        }
    }

    // ---------- шрифт: гладкий векторный (Carlito) или обычный Minecraft ----------
    public static final String[] FONT_NAMES = {"Montserrat", "Fira Sans", "Carlito", "Minecraft"};
    private static final Identifier[] FONT_IDS = {
            Identifier.of("moxvisual", "ui0"), Identifier.of("moxvisual", "ui1"), Identifier.of("moxvisual", "ui2")
    };
    public static int fontIdx = 0;

    // ---------- плавная подсветка (SmoothButtons) ----------
    private static final Map<String, Float> HOV = new HashMap<>();
    public static float dt = 0.016f;

    public static float hv(String key, boolean h) {
        float t = h ? 1f : 0f;
        float cur = HOV.getOrDefault(key, 0f);
        cur = MoXVisual.on("smoothbuttons") ? cur + (t - cur) * Math.min(1f, dt * 16f) : t;
        HOV.put(key, cur);
        return cur;
    }

    private static boolean custom() {
        return fontIdx >= 0 && fontIdx < FONT_IDS.length;
    }

    public static Text t(String s) {
        MutableText x = Text.literal(s);
        return custom() ? x.styled(st -> st.withFont(FONT_IDS[fontIdx])) : x;
    }

    /** Заголовок: свои шрифты уже жирные, а у обычного шрифта Minecraft включаем жирность. */
    public static Text b(String s) {
        MutableText x = Text.literal(s);
        return custom() ? x.styled(st -> st.withFont(FONT_IDS[fontIdx])) : x.formatted(Formatting.BOLD);
    }

    private static Text f(Text t) {
        return custom() ? t.copy().styled(st -> st.withFont(FONT_IDS[fontIdx])) : t;
    }

    public static void text(DrawContext c, TextRenderer tr, String s, int x, int y, int color, boolean shadow) {
        c.drawText(tr, t(s), x, y, color, shadow);
    }

    public static void text(DrawContext c, TextRenderer tr, Text s, int x, int y, int color, boolean shadow) {
        c.drawText(tr, f(s), x, y, color, shadow);
    }

    public static void text(DrawContext c, TextRenderer tr, OrderedText s, int x, int y, int color, boolean shadow) {
        c.drawText(tr, s, x, y, color, shadow);
    }

    public static int w(TextRenderer tr, String s) {
        return tr.getWidth(t(s));
    }

    public static int w(TextRenderer tr, Text s) {
        return tr.getWidth(f(s));
    }

    public static String trim(TextRenderer tr, String s, int width) {
        while (!s.isEmpty() && w(tr, s) > width) s = s.substring(0, s.length() - 1);
        return s;
    }
}
