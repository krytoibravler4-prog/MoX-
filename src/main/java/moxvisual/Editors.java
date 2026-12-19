package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

/** Страницы-редакторы меню: частицы (с рисованием), руки (ползунки), небо, тема и конфиги. */
final class Editors {
    private Editors() {}

    // ---------- зоны клика, которые регистрируются при отрисовке ----------
    interface Act { void run(int mx, int my); }

    private static final class Hit {
        int x, y, w, h;
        boolean drag;
        Act act;
    }

    private static final List<Hit> HITS = new ArrayList<>();
    private static final List<Hit> WHITS = new ArrayList<>();
    private static List<Hit> cur = HITS;
    private static Hit active;
    static int clipY0 = 0, clipY1 = 0;

    static void begin() {
        HITS.clear();
        WHITS.clear();
        cur = HITS;
    }

    /** 0 — обычное содержимое, 1 — модальное окно функции. */
    static void layer(int l) {
        cur = l == 0 ? HITS : WHITS;
    }

    static void reg(int x, int y, int w, int h, boolean drag, Act a) {
        Hit t = new Hit();
        t.x = x;
        t.y = y;
        t.w = w;
        t.h = h;
        t.drag = drag;
        t.act = a;
        cur.add(t);
    }

    static boolean press(int mx, int my) {
        return pressIn(HITS, mx, my);
    }

    static boolean pressModal(int mx, int my) {
        if (my < clipY0 || my >= clipY1) return false;
        return pressIn(WHITS, mx, my);
    }

    private static boolean pressIn(List<Hit> list, int mx, int my) {
        for (int i = list.size() - 1; i >= 0; i--) {
            Hit t = list.get(i);
            if (mx >= t.x && mx < t.x + t.w && my >= t.y && my < t.y + t.h) {
                active = t.drag ? t : null;
                t.act.run(mx, my);
                return true;
            }
        }
        return false;
    }

    static boolean isDragging() {
        return active != null;
    }

    static void drag(int mx, int my) {
        if (active != null) active.act.run(mx, my);
    }

    static boolean release() {
        boolean was = active != null;
        active = null;
        return was;
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------- общие элементы ----------
    static void btn(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int ac,
                    int x, int y, int w, int h, String label, boolean sel, Act a) {
        float k = Ui.hv("eb" + x + "_" + y, in(mx, my, x, y, w, h));
        int bg = sel ? Ui.alpha(ac, 0.32f) : Ui.lerp(th.row, th.hover, k);
        Ui.rrect(c, x, y, w, h, Math.min(9, h / 2), Ui.alpha(bg, o));
        Ui.text(c, mc.textRenderer, label, x + (w - Ui.w(mc.textRenderer, label)) / 2, y + (h - 8) / 2,
                Ui.alpha(sel ? th.text : th.muted, o), false);
        reg(x, y, w, h, false, a);
    }

    static void slider(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int ac,
                       int x, int y, int w, String label, int val, int min, int max, String vt, IntConsumer set) {
        Ui.text(c, mc.textRenderer, label, x, y + 3, Ui.alpha(th.text, o), false);
        int lw = Math.max(74, w * 2 / 5);
        int tx = x + lw, tw = Math.max(24, w - lw - 40);
        boolean hov = in(mx, my, tx - 6, y, tw + 12, 14);
        Ui.rrect(c, tx, y + 5, tw, 4, 2, Ui.alpha(th.off, o));
        int fw = Math.round(tw * (val - min) / (float) (max - min));
        if (fw >= 2) Ui.rrect(c, tx, y + 5, fw, 4, 2, Ui.alpha(ac, o));
        Ui.circle(c, tx + fw, y + 7, hov ? 5 : 4, Ui.alpha(0xFFFFFFFF, o));
        Ui.text(c, mc.textRenderer, vt, x + w - Ui.w(mc.textRenderer, vt), y + 3, Ui.alpha(th.muted, o), false);
        reg(tx - 6, y, tw + 12, 14, true, (m2, y2) -> {
            float u = Math.max(0f, Math.min(1f, (m2 - tx) / (float) tw));
            set.accept(min + Math.round(u * (max - min)));
        });
    }

    static int height(int editor) {
        switch (editor) {
            case 1: return drawView ? 176 : 192;
            case 2: return 196;
            default: return 200;
        }
    }

    static void render(int editor, DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int ac, int x, int y, int w) {
        if (editor == 1) particles(c, mc, th, mx, my, o, ac, x, y, w);
        else if (editor == 2) hands(c, mc, th, mx, my, o, ac, x, y, w);
        else sky(c, mc, th, mx, my, o, ac, x, y, w);
    }

    // =========================== ЧАСТИЦЫ ===========================
    static int pstyle = 0;
    static boolean drawView = false;
    private static int tool = 0;
    private static int pen = 6;

    private static final int[] ART = {
            0xFFFFFFFF, 0xFFCBD5E1, 0xFF94A3B8, 0xFF475569, 0xFF111111, 0xFF8B5A2B, 0xFFEF4444, 0xFFF97316,
            0xFFFACC15, 0xFFA3E635, 0xFF22C55E, 0xFF14B8A6, 0xFF22D3EE, 0xFF38BDF8, 0xFF3B82F6, 0xFF8B5CF6,
            0xFFD946EF, 0xFFEC4899, 0xFFFFB3C7, 0xFFFFD6A5, 0xFFFFC83D, 0xFF86EFAC, 0xFFC4B5FD, 0xFF991B1B
    };

    private static void paint(ParticleStyle s, int dx, int dy, int cs) {
        if (dx < 0 || dy < 0) return;
        int g = ParticleStyle.GRID, i = dx / cs, j = dy / cs;
        if (i >= g || j >= g) return;
        s.shape = 3;
        int idx = j * g + i;
        if (tool == 0) s.art[idx] = ART[pen];
        else if (tool == 1) s.art[idx] = 0;
        else flood(s, i, j, ART[pen]);
    }

    private static void flood(ParticleStyle s, int sx, int sy, int color) {
        int g = ParticleStyle.GRID, target = s.art[sy * g + sx];
        if (target == color) return;
        int[] stack = new int[g * g * 4];
        int sp = 0;
        stack[sp++] = sy * g + sx;
        while (sp > 0) {
            int p = stack[--sp];
            int x = p % g, y = p / g;
            if (s.art[p] != target) continue;
            s.art[p] = color;
            if (x > 0 && sp < stack.length - 4) stack[sp++] = p - 1;
            if (x < g - 1 && sp < stack.length - 4) stack[sp++] = p + 1;
            if (y > 0 && sp < stack.length - 4) stack[sp++] = p - g;
            if (y < g - 1 && sp < stack.length - 4) stack[sp++] = p + g;
        }
    }

    private static void particles(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int ac, int x, int y, int w) {
        ParticleStyle s = ParticleStyle.ALL[pstyle];
        int lw = w - 122;
        for (int i = 0; i < 3; i++) {
            final int ii = i;
            btn(c, mc, th, mx, my, o, ac, x + i * 58, y, 54, 18, ParticleStyle.ALL[i].name, i == pstyle, (a, b) -> pstyle = ii);
        }
        btn(c, mc, th, mx, my, o, ac, x, y + 24, 88, 18, "Параметры", !drawView, (a, b) -> drawView = false);
        btn(c, mc, th, mx, my, o, ac, x + 94, y + 24, 88, 18, "Рисунок", drawView, (a, b) -> drawView = true);

        int pvx = x + lw + 8, pvw = 114;
        Ui.rrect(c, pvx, y, pvw, 88, 10, Ui.alpha(th.row, o));
        Ui.text(c, mc.textRenderer, "Предпросмотр", pvx + 8, y + 4, Ui.alpha(th.muted, o), false);
        Particles.renderPreview(c, s, pvx, y + 14, pvw, 74);

        if (!drawView) {
            int yy = y + 50;
            for (int i = 0; i <= ParticleStyle.COLORS.length; i++) {
                int sx = x + i * 16;
                int col = i < ParticleStyle.COLORS.length ? ParticleStyle.COLORS[i] : ParticleStyle.hsv(System.currentTimeMillis() / 900f);
                if (s.color == i) Ui.rrect(c, sx - 2, yy - 2, 16, 16, 5, Ui.alpha(0xFFFFFFFF, o));
                Ui.rrect(c, sx, yy, 12, 12, 4, Ui.alpha(col, o));
                final int ci = i;
                reg(sx - 1, yy - 1, 14, 14, false, (a, b) -> s.color = ci);
            }
            int ry = y + 72;
            slider(c, mc, th, mx, my, o, ac, x, ry, lw, "Размер", s.size, 1, 10, String.valueOf(s.size), v -> s.size = v);
            slider(c, mc, th, mx, my, o, ac, x, ry + 18, lw, "Время", s.life, 4, 60, String.format(Locale.ROOT, "%.1fс", s.life * 0.05), v -> s.life = v);
            slider(c, mc, th, mx, my, o, ac, x, ry + 36, lw, "Количество", s.count, 2, 40, String.valueOf(s.count), v -> s.count = v);
            slider(c, mc, th, mx, my, o, ac, x, ry + 54, lw, "Скорость", s.speed, 1, 10, String.valueOf(s.speed), v -> s.speed = v);
            slider(c, mc, th, mx, my, o, ac, x, ry + 72, lw, "Гравитация", s.gravity, -5, 10, String.valueOf(s.gravity), v -> s.gravity = v);
            for (int k = 0; k < ParticleStyle.SHAPES.length; k++) {
                final int kk = k;
                btn(c, mc, th, mx, my, o, ac, x + k * 56, y + 168, 52, 18, ParticleStyle.SHAPES[k], s.shape == k, (a, b) -> {
                    s.shape = kk;
                    if (kk == 3 && s.artEmpty()) s.fillHeart();
                });
            }
        } else {
            int cs = 9, cx0 = x, cy0 = y + 50, g = ParticleStyle.GRID;
            for (int j = 0; j < g; j++) {
                for (int i = 0; i < g; i++) {
                    int px0 = cx0 + i * cs, py0 = cy0 + j * cs;
                    c.fill(px0, py0, px0 + cs, py0 + cs, Ui.alpha(((i + j) & 1) == 0 ? 0xFF22222B : 0xFF1A1A22, o));
                    int v = s.art[j * g + i];
                    if (v != 0) c.fill(px0, py0, px0 + cs, py0 + cs, Ui.alpha(v, o));
                }
            }
            Ui.outline(c, cx0 - 1, cy0 - 1, g * cs + 2, g * cs + 2, Ui.alpha(0x55FFFFFF, o));
            reg(cx0, cy0, g * cs, g * cs, true, (m2, y2) -> paint(s, m2 - cx0, y2 - cy0, cs));

            for (int k = 0; k < ART.length; k++) {
                int sx = x + 100 + (k % 8) * 15, sy = cy0 + (k / 8) * 15;
                if (k == pen) Ui.rrect(c, sx - 1, sy - 1, 15, 15, 4, Ui.alpha(0xFFFFFFFF, o));
                Ui.rrect(c, sx, sy, 13, 13, 3, Ui.alpha(ART[k], o));
                final int kk = k;
                reg(sx, sy, 13, 13, false, (a, b) -> {
                    pen = kk;
                    if (tool == 1) tool = 0;
                });
            }
            Ui.text(c, mc.textRenderer, "Выберите цвет и рисуйте мышью", x + 100, cy0 + 50, Ui.alpha(th.muted, o), false);
            String[] tn = {"Кисть", "Ластик", "Заливка", "Очистить"};
            for (int k = 0; k < 4; k++) {
                final int kk = k;
                btn(c, mc, th, mx, my, o, ac, x + k * 56, y + 50 + g * cs + 8, 52, 18, tn[k], k < 3 && tool == k, (a, b) -> {
                    if (kk < 3) tool = kk;
                    else {
                        Arrays.fill(s.art, 0);
                        s.shape = 3;
                    }
                });
            }
        }
    }

    // =========================== РУКИ ===========================
    static int hand = 0;

    private static void hands(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int ac, int x, int y, int w) {
        btn(c, mc, th, mx, my, o, ac, x, y, 100, 18, "Правая рука", hand == 0, (a, b) -> hand = 0);
        btn(c, mc, th, mx, my, o, ac, x + 106, y, 100, 18, "Левая рука", hand == 1, (a, b) -> hand = 1);
        btn(c, mc, th, mx, my, o, ac, x + w - 70, y, 70, 18, "Сброс", false, (a, b) -> HandCfg.reset(hand));
        btn(c, mc, th, mx, my, o, ac, x, y + 24, 190, 18, "Скопировать на другую руку", false, (a, b) -> {
            for (int i = 0; i < 7; i++) HandCfg.V[1 - hand][i] = HandCfg.V[hand][i];
        });
        final int h = hand;
        for (int f = 0; f < 7; f++) {
            final int ff = f;
            slider(c, mc, th, mx, my, o, ac, x, y + 54 + f * 20, w, HandCfg.LABELS[f], HandCfg.V[h][f], HandCfg.min(f), HandCfg.max(f),
                    HandCfg.V[h][f] + (f == 3 ? "%" : ""), v -> HandCfg.V[h][ff] = v);
        }
    }

    // =========================== НЕБО ===========================
    private static void sky(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int ac, int x, int y, int w) {
        Sky.ensureLoaded();
        btn(c, mc, th, mx, my, o, ac, x, y, 88, 18, "Картинка", SkyCfg.mode == 1, (a, b) -> SkyCfg.mode = 1);
        btn(c, mc, th, mx, my, o, ac, x + 94, y, 88, 18, "Цвет", SkyCfg.mode == 0, (a, b) -> SkyCfg.mode = 0);

        int pw = 126, ph = 76, px = x + w - pw;
        Ui.rrect(c, px, y, pw, ph, 10, Ui.alpha(th.row, o));
        Identifier id = SkyCfg.mode == 1 ? Sky.tex(SkyCfg.pic) : null;
        if (id != null) {
            c.drawTexture(RenderLayer::getGuiTextured, id, px + 4, y + 4, 0f, 0f, pw - 8, ph - 8,
                    Sky.texW(SkyCfg.pic), Sky.texH(SkyCfg.pic), Sky.texW(SkyCfg.pic), Sky.texH(SkyCfg.pic));
        } else {
            int top = SkyCfg.COLORS[SkyCfg.top], hor = SkyCfg.COLORS[SkyCfg.hor];
            int bands = 14, bh = (ph - 8) / bands + 1;
            for (int i = 0; i < bands; i++) {
                int yy = y + 4 + i * (ph - 8) / bands;
                c.fill(px + 4, yy, px + pw - 4, yy + bh, Ui.alpha(Ui.lerp(top, hor, i / (float) (bands - 1)), o));
            }
        }

        if (SkyCfg.mode == 1) {
            int n = Sky.count();
            btn(c, mc, th, mx, my, o, ac, x, y + 26, 24, 18, "<", false, (a, b) -> SkyCfg.pic = (SkyCfg.pic + Sky.count() - 1) % Sky.count());
            btn(c, mc, th, mx, my, o, ac, x + 120, y + 26, 24, 18, ">", false, (a, b) -> SkyCfg.pic = (SkyCfg.pic + 1) % Sky.count());
            String nm = Ui.trim(mc.textRenderer, Sky.name(SkyCfg.pic), 84);
            Ui.text(c, mc.textRenderer, nm, x + 30 + (84 - Ui.w(mc.textRenderer, nm)) / 2, y + 31, Ui.alpha(th.text, o), false);
            Ui.text(c, mc.textRenderer, (SkyCfg.pic + 1) + " из " + n, x, y + 52, Ui.alpha(th.muted, o), false);
        } else {
            for (int row = 0; row < 2; row++) {
                final int rr = row;
                Ui.text(c, mc.textRenderer, row == 0 ? "Верх" : "Горизонт", x, y + 26 + row * 30, Ui.alpha(th.muted, o), false);
                int cur = row == 0 ? SkyCfg.top : SkyCfg.hor;
                for (int i = 0; i < SkyCfg.COLORS.length; i++) {
                    int sx = x + i * 15, sy = y + 38 + row * 30;
                    if (i == cur) Ui.rrect(c, sx - 1, sy - 1, 15, 15, 4, Ui.alpha(0xFFFFFFFF, o));
                    Ui.rrect(c, sx, sy, 13, 13, 3, Ui.alpha(SkyCfg.COLORS[i], o));
                    final int ci = i;
                    reg(sx, sy, 13, 13, false, (a, b) -> {
                        if (rr == 0) SkyCfg.top = ci;
                        else SkyCfg.hor = ci;
                    });
                }
            }
        }
        slider(c, mc, th, mx, my, o, ac, x, y + 112, w, "Яркость", SkyCfg.bright, 20, 100, SkyCfg.bright + "%", v -> SkyCfg.bright = v);
        slider(c, mc, th, mx, my, o, ac, x, y + 132, w, "Вращение", SkyCfg.speed, 0, 20, String.valueOf(SkyCfg.speed), v -> SkyCfg.speed = v);
        btn(c, mc, th, mx, my, o, ac, x, y + 158, 180, 18, "Обновить свои картинки", false, (a, b) -> {
            Sky.reload();
            Island.push("Небо", "картинок: " + Sky.count());
        });
        Ui.text(c, mc.textRenderer, "Свои PNG: папка config/moxvisual/sky", x, y + 182, Ui.alpha(th.muted, 0.85f * o), false);
    }

    // =========================== ТЕМА ===========================
    static Binds.Action wantListen = null;
    static Setting wantEdit = null;

    static int themeHeight() {
        return 392;
    }

    static void theme(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int ac, int x, int y, int w) {
        Ui.text(c, mc.textRenderer, "Цвет акцента: " + MoXVisual.PALETTE_NAMES[MoXVisual.accentIndex], x, y, Ui.alpha(th.text, o), false);
        for (int i = 0; i < MoXVisual.PALETTE.length; i++) {
            int sx = x + i * 30, sy = y + 14;
            if (i == MoXVisual.accentIndex) Ui.rrect(c, sx - 2, sy - 2, 28, 28, 9, Ui.alpha(th.text, o));
            Ui.rrect(c, sx, sy, 24, 24, 7, Ui.alpha(MoXVisual.PALETTE[i], o));
            final int ii = i;
            reg(sx, sy, 24, 24, false, (a, b) -> MoXVisual.accentIndex = ii);
        }

        Ui.text(c, mc.textRenderer, "Цвет меню: " + Theme.ALL[MoXVisual.themeIndex].name, x, y + 50, Ui.alpha(th.text, o), false);
        for (int i = 0; i < Theme.ALL.length; i++) {
            int sx = x + (i % 7) * 30, sy = y + 64 + (i / 7) * 30;
            if (i == MoXVisual.themeIndex) Ui.rrect(c, sx - 2, sy - 2, 28, 28, 9, Ui.alpha(th.text, o));
            Ui.rrect(c, sx, sy, 24, 24, 7, Ui.alpha(Theme.ALL[i].swatch, o));
            Ui.outline(c, sx, sy, 24, 24, Ui.alpha(0x33808080, o));
            final int ii = i;
            reg(sx, sy, 24, 24, false, (a, b) -> MoXVisual.themeIndex = ii);
        }

        Ui.text(c, mc.textRenderer, "Шрифт", x, y + 128, Ui.alpha(th.text, o), false);
        int fw = (w - 18) / 4;
        for (int i = 0; i < Ui.FONT_NAMES.length; i++) {
            final int ii = i;
            btn(c, mc, th, mx, my, o, ac, x + i * (fw + 6), y + 142, fw, 20, Ui.FONT_NAMES[i], i == Ui.fontIdx, (a, b) -> Ui.fontIdx = ii);
        }

        Ui.text(c, mc.textRenderer, "Декор меню", x, y + 174, Ui.alpha(th.text, o), false);
        int cw3 = (w - 16) / 3, ch = 58;
        double t = System.nanoTime() / 1e9;
        for (int i = 0; i < Decor.NAMES.length; i++) {
            int dx = x + (i % 3) * (cw3 + 8), dy = y + 188 + (i / 3) * (ch + 8);
            c.enableScissor(dx, dy, dx + cw3, dy + ch);
            Ui.rrect(c, dx, dy, cw3, ch, 8, Ui.alpha(0xFF0C0A1C, o));
            if (i > 0) {
                int ppx = dx + cw3 / 4, ppy = dy + ch / 4, ppw = cw3 / 2, pph = ch / 2;
                Decor.back(c, i, dx, dy, cw3, ch, ppx, ppy, ppw, pph, o, t);
                Ui.rrect(c, ppx, ppy, ppw, pph, 4, Ui.alpha(0xF0151521, o));
                Decor.front(c, i, dx, dy, cw3, ch, ppx, ppy, ppw, pph, o, t);
            }
            c.fill(dx, dy + ch - 15, dx + cw3, dy + ch, Ui.alpha(0xAA000000, o));
            Ui.text(c, mc.textRenderer, Decor.NAMES[i], dx + 6, dy + ch - 12, Ui.alpha(0xFFFFFFFF, o), false);
            c.disableScissor();
            if (i == Decor.idx) {
                Ui.outline(c, dx - 1, dy - 1, cw3 + 2, ch + 2, Ui.alpha(ac, o));
                Ui.outline(c, dx, dy, cw3, ch, Ui.alpha(ac, o));
            }
            final int ii = i;
            reg(dx, dy, cw3, ch, false, (a, b) -> Decor.idx = ii);
        }

        int y2 = y + 188 + 2 * (ch + 8) + 4;
        btn(c, mc, th, mx, my, o, ac, x, y2, 170, 20, "Сбросить позиции HUD", false, (a, b) -> {
            Hud.resetPositions();
            Island.push("HUD", "позиции сброшены");
        });
        Ui.text(c, mc.textRenderer, "Клавиша меню", x, y2 + 30, Ui.alpha(th.text, o), false);
        btn(c, mc, th, mx, my, o, ac, x + 100, y2 + 26, 110, 20, Binds.keyName(Binds.menu.key), false, (a, b) -> wantListen = Binds.menu);
    }

    // =========================== КОНФИГИ ===========================
    static boolean cfgFocus = false;
    static final StringBuilder cfgName = new StringBuilder();
    private static List<String> cfgs = null;
    private static String status = "";

    static void refreshCfgs() {
        cfgs = null;
    }

    static int configsHeight() {
        return 70 + (cfgs == null ? 0 : cfgs.size()) * 30;
    }

    private static void doSave() {
        String n = Config.clean(cfgName.toString());
        if (n.isEmpty()) {
            status = "Введите название конфига";
        } else if (Config.saveProfile(n)) {
            status = "Сохранён: " + n;
            cfgs = null;
            Island.push("Конфиг", "сохранён");
        } else {
            status = "Не удалось сохранить";
        }
    }

    static boolean typeChar(char ch) {
        if (!cfgFocus) return false;
        if ((Character.isLetterOrDigit(ch) || ch == ' ' || ch == '-' || ch == '_') && cfgName.length() < 24) cfgName.append(ch);
        return true;
    }

    static boolean typeKey(int key) {
        if (!cfgFocus) return false;
        if (key == 259) {
            if (cfgName.length() > 0) cfgName.setLength(cfgName.length() - 1);
        } else if (key == 257 || key == 335) {
            cfgFocus = false;
            doSave();
        } else if (key == 256) {
            cfgFocus = false;
        } else if (key == 86 && Screen.hasControlDown()) {
            for (char ch : MinecraftClient.getInstance().keyboard.getClipboard().toCharArray()) typeChar(ch);
        }
        return true;
    }

    static void configs(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int ac, int x, int y, int w) {
        if (cfgs == null) cfgs = Config.profiles();
        int fw = w - 112;
        Ui.rrect(c, x, y, fw, 22, 9, Ui.alpha(cfgFocus ? Ui.alpha(ac, 0.3f) : th.row, o));
        String shown = cfgFocus ? cfgName + ((System.currentTimeMillis() / 500) % 2 == 0 ? "|" : "") : (cfgName.length() == 0 ? "Название конфига" : cfgName.toString());
        Ui.text(c, mc.textRenderer, shown, x + 10, y + 7, Ui.alpha(cfgName.length() == 0 && !cfgFocus ? th.muted : th.text, o), false);
        reg(x, y, fw, 22, false, (a, b) -> cfgFocus = true);
        btn(c, mc, th, mx, my, o, ac, x + fw + 6, y, 106, 22, "Сохранить", false, (a, b) -> doSave());

        int hw = (w - 6) / 2;
        btn(c, mc, th, mx, my, o, ac, x, y + 28, hw, 20, "Копировать в буфер", false, (a, b) -> {
            MinecraftClient.getInstance().keyboard.setClipboard(Config.export());
            status = "Конфиг скопирован в буфер обмена";
        });
        btn(c, mc, th, mx, my, o, ac, x + hw + 6, y + 28, hw, 20, "Вставить из буфера", false, (a, b) -> {
            boolean ok = Config.importText(MinecraftClient.getInstance().keyboard.getClipboard());
            status = ok ? "Конфиг загружен из буфера" : "В буфере нет конфига MoX Visual";
        });
        Ui.text(c, mc.textRenderer, status.isEmpty() ? "Конфиги лежат в config/moxvisual/configs" : status, x, y + 54, Ui.alpha(th.muted, o), false);

        if (cfgs.isEmpty()) {
            Ui.text(c, mc.textRenderer, "Пока нет сохранённых конфигов.", x, y + 76, Ui.alpha(th.muted, o), false);
            return;
        }
        for (int i = 0; i < cfgs.size(); i++) {
            final String name = cfgs.get(i);
            int ry = y + 70 + i * 30;
            Ui.rrect(c, x, ry, w, 26, 10, Ui.alpha(th.row, o));
            Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, name, w - 190), x + 12, ry + 9, Ui.alpha(th.text, o), false);
            btn(c, mc, th, mx, my, o, ac, x + w - 160, ry + 3, 80, 20, "Загрузить", false, (a, b) -> {
                boolean ok = Config.loadProfile(name);
                status = ok ? "Загружен: " + name : "Не удалось загрузить";
                if (ok) Island.push("Конфиг", name);
            });
            btn(c, mc, th, mx, my, o, ac, x + w - 76, ry + 3, 68, 20, "Удалить", false, (a, b) -> {
                Config.deleteProfile(name);
                status = "Удалён: " + name;
                cfgs = null;
            });
        }
    }
}
