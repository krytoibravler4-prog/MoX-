package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

public class MenuScreen extends Screen {
    private static final int SIDE = 104;
    private static final int ROW = 26;
    private static final int GAP = 3;
    private static final int PROW = 22;
    private static final int PGAP = 3;

    private static final String[] TABS = {"HUD", "Бой", "Система", "Частицы", "Бинды", "Тема"};
    private static final String[] CATS = {"HUD", "Бой", "Система"};
    private static final String[] SUBS = {
            "Включайте элементы и перетаскивайте их мышью",
            "Визуальные эффекты боя",
            "Метки, производительность и память",
            "Редактор собственных частиц",
            "Горячие клавиши. Клик по клавише, затем нажмите новую",
            "Цвета и стиль оформления"
    };
    private static final String[] PLABELS = {"Цвет", "Размер", "Время", "Количество", "Скорость", "Гравитация", "Форма"};

    private static int menuDx = 0, menuDy = 0;

    private int tab = 0;
    private int pstyle = 0;
    private float open = 0f;
    private float scroll = 0f;
    private long last = System.nanoTime();

    private boolean prevKey = true;
    private boolean prevLmb = false;
    private boolean inited = false;

    private Module drag = null;
    private int dragDx, dragDy;
    private boolean pdrag = false;
    private int pdx, pdy;
    private Binds.Action listening = null;

    private int px, py, pw, ph, cx, cw;

    public MenuScreen() {
        super(Text.literal("MoX Visual"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private void layout() {
        pw = Math.min(400, width - 16);
        ph = Math.min(250, height - 16);
        px = (width - pw) / 2 + menuDx;
        py = (height - ph) / 2 + menuDy + (int) ((1f - open) * 14f);
        cx = px + SIDE + 14;
        cw = pw - SIDE - 28;
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private int tabY(int i) {
        return py + 52 + i * 26;
    }

    private int listTop() {
        return tab == 3 ? py + 74 : py + 44;
    }

    private int listBottom() {
        return py + ph - 10;
    }

    private int rowH() {
        return tab == 3 ? PROW + PGAP : ROW + GAP;
    }

    private int rowCount() {
        if (tab <= 2) return MoXVisual.category(CATS[tab]).size();
        if (tab == 3) return PLABELS.length;
        if (tab == 4) return Binds.ACTIONS.size();
        return 0;
    }

    private float maxScroll() {
        return Math.max(0, rowCount() * rowH() - (listBottom() - listTop()));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll = Math.max(0f, Math.min(maxScroll(), scroll - (float) verticalAmount * 20f));
        return true;
    }

    private void startDrag(int mx, int my) {
        List<Module> all = MoXVisual.MODULES;
        for (int i = all.size() - 1; i >= 0; i--) {
            Module m = all.get(i);
            if (m.draggable && m.enabled && m.bw > 0 && in(mx, my, m.bx, m.by, m.bw, m.bh)) {
                drag = m;
                dragDx = mx - m.x;
                dragDy = my - m.y;
                return;
            }
        }
    }

    private void adjust(ParticleStyle s, int row, int d) {
        switch (row) {
            case 0: s.color = (s.color + d + ParticleStyle.COLORS.length + 1) % (ParticleStyle.COLORS.length + 1); break;
            case 1: s.size = clamp(s.size + d, 1, 10); break;
            case 2: s.life = clamp(s.life + d * 2, 4, 60); break;
            case 3: s.count = clamp(s.count + d * 2, 2, 40); break;
            case 4: s.speed = clamp(s.speed + d, 1, 10); break;
            case 5: s.gravity = clamp(s.gravity + d, -5, 10); break;
            default: s.shape = (s.shape + d + 3) % 3; break;
        }
    }

    private void click(int mx, int my) {
        if (listening != null) return;
        if (!in(mx, my, px, py, pw, ph)) {
            startDrag(mx, my);
            return;
        }
        if (my < py + 44) {
            pdrag = true;
            pdx = mx - px;
            pdy = my - py;
            return;
        }
        for (int i = 0; i < TABS.length; i++) {
            if (in(mx, my, px + 8, tabY(i), SIDE - 16, 22)) {
                tab = i;
                scroll = 0f;
                return;
            }
        }
        int top = listTop(), bottom = listBottom();

        if (tab <= 2) {
            List<Module> list = MoXVisual.category(CATS[tab]);
            if (my < top || my >= bottom) return;
            for (int i = 0; i < list.size(); i++) {
                int ry = top - (int) scroll + i * (ROW + GAP);
                if (!in(mx, my, cx, ry, cw, ROW)) continue;
                Module m = list.get(i);
                int tx = cx + cw - 40;
                int dcx = tx - 16, dcy = ry + ROW / 2;
                if (m.draggable && Math.abs(mx - dcx) <= 7 && Math.abs(my - dcy) <= 7) {
                    m.colorIdx++;
                    if (m.colorIdx >= MoXVisual.PALETTE.length) m.colorIdx = -1;
                } else {
                    m.enabled = !m.enabled;
                    Island.push(m.name, m.enabled ? "включено" : "выключено");
                }
                Config.save();
                return;
            }
        } else if (tab == 3) {
            for (int i = 0; i < ParticleStyle.ALL.length; i++) {
                if (in(mx, my, cx + i * 58, py + 44, 54, 22)) {
                    pstyle = i;
                    return;
                }
            }
            if (my < top || my >= bottom) return;
            ParticleStyle s = ParticleStyle.ALL[pstyle];
            for (int r = 0; r < PLABELS.length; r++) {
                int ry = top - (int) scroll + r * (PROW + PGAP);
                if (in(mx, my, cx + 106, ry + 2, 18, 18)) {
                    adjust(s, r, -1);
                    Config.save();
                    return;
                }
                if (in(mx, my, cx + 128, ry + 2, 18, 18)) {
                    adjust(s, r, 1);
                    Config.save();
                    return;
                }
            }
        } else if (tab == 4) {
            if (my < top || my >= bottom) return;
            for (int i = 0; i < Binds.ACTIONS.size(); i++) {
                int ry = top - (int) scroll + i * (ROW + GAP);
                if (in(mx, my, cx + cw - 94, ry + 4, 86, 18)) {
                    listening = Binds.ACTIONS.get(i);
                    return;
                }
            }
        } else {
            for (int i = 0; i < MoXVisual.PALETTE.length; i++) {
                if (in(mx, my, cx + i * 36, py + 62, 30, 30)) {
                    MoXVisual.accentIndex = i;
                    Config.save();
                    return;
                }
            }
            int bw = (cw - 8) / 2;
            for (int i = 0; i < Theme.ALL.length; i++) {
                if (in(mx, my, cx + i * (bw + 8), py + 124, bw, 26)) {
                    MoXVisual.themeIndex = i;
                    Config.save();
                    return;
                }
            }
            if (in(mx, my, cx, py + 164, 170, 26)) {
                Hud.resetPositions();
                Config.save();
                Island.push("HUD", "позиции сброшены");
            }
        }
    }

    private void pollListening(long win) {
        for (int k = 32; k <= 348; k++) {
            if (k == GLFW.GLFW_KEY_ESCAPE) continue;
            if (GLFW.glfwGetKey(win, k) == GLFW.GLFW_PRESS) {
                if (k == GLFW.GLFW_KEY_BACKSPACE && listening != Binds.menu) listening.key = -1;
                else listening.key = k;
                if (listening == Binds.menu) Binds.menu.down = true;
                listening = null;
                prevKey = true;
                Config.save();
                return;
            }
        }
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Theme th = Theme.cur();
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1_000_000_000f);
        last = now;
        long win = mc.getWindow().getHandle();

        layout();

        if (listening != null) {
            pollListening(win);
        } else {
            int mk = Binds.menu.key;
            boolean down = mk >= 0 && GLFW.glfwGetKey(win, mk) == GLFW.GLFW_PRESS;
            if (down && !prevKey) {
                Binds.menu.down = true;
                Config.save();
                mc.setScreen(null);
                return;
            }
            prevKey = down;
        }

        boolean lmb = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (!inited) {
            prevLmb = lmb;
            inited = true;
        } else {
            if (lmb && !prevLmb) click(mx, my);
            if (drag != null) {
                if (lmb) {
                    drag.x = clamp(mx - dragDx, 0, Math.max(0, width - Math.max(drag.bw, 10)));
                    drag.y = clamp(my - dragDy, 0, Math.max(0, height - Math.max(drag.bh, 10)));
                    drag.placed = true;
                } else {
                    drag = null;
                    Config.save();
                }
            }
            if (pdrag) {
                if (lmb) {
                    int nx = clamp(mx - pdx, 0, Math.max(0, width - pw));
                    int ny = clamp(my - pdy, 0, Math.max(0, height - ph));
                    menuDx = nx - (width - pw) / 2;
                    menuDy = ny - (height - ph) / 2;
                } else {
                    pdrag = false;
                }
            }
            prevLmb = lmb;
        }

        float k = Math.min(1f, dt * 14f);
        open += (1f - open) * k;
        for (Module m : MoXVisual.MODULES) m.anim += ((m.enabled ? 1f : 0f) - m.anim) * k;
        scroll = Math.max(0f, Math.min(maxScroll(), scroll));
        layout();

        int accent = MoXVisual.accent();
        float o = open;

        c.fill(0, 0, width, height, Ui.alpha(0xFF000000, 0.45f * o));
        if (o < 0.08f) return;

        // рамки вокруг перетаскиваемых элементов
        for (Module m : MoXVisual.MODULES) {
            if (!m.draggable || !m.enabled || m.bw <= 0) continue;
            boolean hov = in(mx, my, m.bx, m.by, m.bw, m.bh) || m == drag;
            Ui.outline(c, m.bx - 1, m.by - 1, m.bw + 2, m.bh + 2, Ui.alpha(accent, (hov ? 0.95f : 0.45f) * o));
        }

        // панель
        if (th.glow > 0f) Ui.shadow(c, px, py, pw, ph, th.radius, 8, accent, th.glow * o);
        Ui.shadow(c, px, py, pw, ph, th.radius, 6, 0xFF000000, 0.5f * o);
        Ui.rrect(c, px, py, pw, ph, th.radius, Ui.alpha(th.bg, o));
        Ui.rrect(c, px, py, SIDE, ph, th.radius, Ui.alpha(th.side, o));
        c.fill(px + SIDE - th.radius, py, px + SIDE, py + ph, Ui.alpha(th.side, o));

        // логотип
        Ui.rrect(c, px + 12, py + 12, 4, 26, 2, Ui.alpha(accent, o));
        c.drawText(mc.textRenderer, Text.literal("MoX").formatted(Formatting.BOLD), px + 22, py + 14, Ui.alpha(accent, o), false);
        c.drawText(mc.textRenderer, "Visual", px + 22, py + 27, Ui.alpha(th.muted, o), false);

        // вкладки
        for (int i = 0; i < TABS.length; i++) {
            int ty = tabY(i);
            boolean sel = i == tab;
            boolean hov = in(mx, my, px + 8, ty, SIDE - 16, 22);
            if (sel) {
                Ui.rrect(c, px + 8, ty, SIDE - 16, 22, 6, Ui.alpha(accent, 0.22f * o));
                Ui.rrect(c, px + 8, ty + 5, 3, 12, 1, Ui.alpha(accent, o));
            } else if (hov) {
                Ui.rrect(c, px + 8, ty, SIDE - 16, 22, 6, Ui.alpha(0xFFFFFFFF, 0.06f * o));
            }
            c.drawText(mc.textRenderer, TABS[i], px + 20, ty + 7, Ui.alpha(sel ? th.text : th.muted, o), false);
        }
        c.drawText(mc.textRenderer, Binds.keyName(Binds.menu.key) + " — закрыть",
                px + 8, py + ph - 14, Ui.alpha(th.muted, 0.8f * o), false);

        // заголовок
        c.drawText(mc.textRenderer, Text.literal(TABS[tab]).formatted(Formatting.BOLD), cx, py + 14, Ui.alpha(th.text, o), false);
        c.drawText(mc.textRenderer, mc.textRenderer.trimToWidth(SUBS[tab], cw), cx, py + 27, Ui.alpha(th.muted, o), false);

        if (tab <= 2) renderModules(c, mc, th, mx, my, o, accent);
        else if (tab == 3) renderParticles(c, mc, th, mx, my, o, accent);
        else if (tab == 4) renderBinds(c, mc, th, mx, my, o, accent);
        else renderTheme(c, mc, th, mx, my, o, accent);
    }

    private void renderModules(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent) {
        List<Module> list = MoXVisual.category(CATS[tab]);
        int top = listTop(), bottom = listBottom();
        c.enableScissor(cx - 4, top, cx + cw + 4, bottom);
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int ry = top - (int) scroll + i * (ROW + GAP);
            if (ry + ROW < top || ry > bottom) continue;
            boolean hov = in(mx, my, cx, ry, cw, ROW) && my >= top && my < bottom;
            Ui.rrect(c, cx, ry, cw, ROW, 7, Ui.alpha(hov ? th.hover : th.row, o));

            int tx = cx + cw - 40;
            int textW = cw - 40 - (m.draggable ? 34 : 12);
            c.drawText(mc.textRenderer, m.name, cx + 11, ry + 5, Ui.alpha(th.text, o), false);
            c.drawText(mc.textRenderer, mc.textRenderer.trimToWidth(m.desc, textW), cx + 11, ry + 15, Ui.alpha(th.muted, o), false);

            if (m.draggable) {
                int dcx = tx - 16, dcy = ry + ROW / 2;
                Ui.circle(c, dcx, dcy, 6, Ui.alpha(0xFFFFFFFF, 0.25f * o));
                Ui.circle(c, dcx, dcy, 5, Ui.alpha(m.color(), o));
            }

            int tw = 30, thh = 14;
            int ty = ry + ROW / 2 - thh / 2;
            Ui.rrect(c, tx, ty, tw, thh, 7, Ui.alpha(Ui.lerp(th.off, accent, m.anim), o));
            int kx = tx + 2 + Math.round(m.anim * (tw - 14));
            Ui.rrect(c, kx, ty + 2, 10, 10, 5, Ui.alpha(0xFFFFFFFF, o));
        }
        c.disableScissor();
    }

    private void renderBinds(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent) {
        int top = listTop(), bottom = listBottom();
        c.enableScissor(cx - 4, top, cx + cw + 4, bottom);
        for (int i = 0; i < Binds.ACTIONS.size(); i++) {
            Binds.Action a = Binds.ACTIONS.get(i);
            int ry = top - (int) scroll + i * (ROW + GAP);
            if (ry + ROW < top || ry > bottom) continue;
            Ui.rrect(c, cx, ry, cw, ROW, 7, Ui.alpha(th.row, o));
            c.drawText(mc.textRenderer, mc.textRenderer.trimToWidth(a.name, cw - 110), cx + 11, ry + 9, Ui.alpha(th.text, o), false);
            int bx = cx + cw - 94, by = ry + 4;
            boolean lis = a == listening;
            boolean hov = in(mx, my, bx, by, 86, 18) && my >= top && my < bottom;
            Ui.rrect(c, bx, by, 86, 18, 6, Ui.alpha(lis ? Ui.alpha(accent, 0.35f) : (hov ? th.hover : th.off), o));
            String label = lis ? "Нажмите..." : Binds.keyName(a.key);
            int tw = mc.textRenderer.getWidth(label);
            c.drawText(mc.textRenderer, label, bx + (86 - tw) / 2, by + 5, Ui.alpha(lis ? accent : th.text, o), false);
        }
        c.disableScissor();
    }

    private void renderParticles(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent) {
        for (int i = 0; i < ParticleStyle.ALL.length; i++) {
            int bx = cx + i * 58;
            boolean sel = i == pstyle;
            boolean hov = in(mx, my, bx, py + 44, 54, 22);
            Ui.rrect(c, bx, py + 44, 54, 22, 7, Ui.alpha(sel ? Ui.alpha(accent, 0.30f) : (hov ? th.hover : th.row), o));
            String n = ParticleStyle.ALL[i].name;
            c.drawText(mc.textRenderer, n, bx + (54 - mc.textRenderer.getWidth(n)) / 2, py + 51,
                    Ui.alpha(sel ? th.text : th.muted, o), false);
        }
        ParticleStyle s = ParticleStyle.ALL[pstyle];

        // предпросмотр
        int pvx = cx + 156, pvy = py + 74, pvw = cw - 156, pvh = 110;
        Ui.rrect(c, pvx, pvy, pvw, pvh, 8, Ui.alpha(th.side, o));
        c.drawText(mc.textRenderer, "Предпросмотр", pvx + 6, pvy + 5, Ui.alpha(th.muted, o), false);
        if (o > 0.9f) Particles.renderPreview(c, s, pvx, pvy + 14, pvw, pvh - 14);

        int top = listTop(), bottom = listBottom();
        c.enableScissor(cx - 4, top, cx + 152, bottom);
        for (int r = 0; r < PLABELS.length; r++) {
            int ry = top - (int) scroll + r * (PROW + PGAP);
            if (ry + PROW < top || ry > bottom) continue;
            Ui.rrect(c, cx, ry, 148, PROW, 7, Ui.alpha(th.row, o));
            c.drawText(mc.textRenderer, PLABELS[r], cx + 7, ry + 7, Ui.alpha(th.text, o), false);

            String val;
            switch (r) {
                case 0: val = null; break;
                case 1: val = String.valueOf(s.size); break;
                case 2: val = String.format(Locale.ROOT, "%.1fс", s.life * 0.05); break;
                case 3: val = String.valueOf(s.count); break;
                case 4: val = String.valueOf(s.speed); break;
                case 5: val = String.valueOf(s.gravity); break;
                default: val = ParticleStyle.SHAPES[s.shape]; break;
            }
            if (r == 0) {
                int col = s.rainbow() ? ParticleStyle.hsv(System.currentTimeMillis() / 900f) : s.baseColor();
                Ui.circle(c, cx + 60, ry + PROW / 2, 5, Ui.alpha(col, o));
                c.drawText(mc.textRenderer, mc.textRenderer.trimToWidth(ParticleStyle.COLOR_NAMES[s.color], 34),
                        cx + 68, ry + 7, Ui.alpha(th.muted, o), false);
            } else {
                int vw = mc.textRenderer.getWidth(val);
                c.drawText(mc.textRenderer, val, cx + 102 - vw, ry + 7, Ui.alpha(th.muted, o), false);
            }
            stepBtn(c, mc, th, cx + 106, ry + 2, "-", in(mx, my, cx + 106, ry + 2, 18, 18) && my >= top && my < bottom, o);
            stepBtn(c, mc, th, cx + 128, ry + 2, "+", in(mx, my, cx + 128, ry + 2, 18, 18) && my >= top && my < bottom, o);
        }
        c.disableScissor();
    }

    private void stepBtn(DrawContext c, MinecraftClient mc, Theme th, int x, int y, String label, boolean hov, float o) {
        Ui.rrect(c, x, y, 18, 18, 6, Ui.alpha(hov ? th.hover : th.off, o));
        c.drawText(mc.textRenderer, label, x + (18 - mc.textRenderer.getWidth(label)) / 2, y + 5, Ui.alpha(th.text, o), false);
    }

    private void button(DrawContext c, MinecraftClient mc, Theme th, int x, int y, int w, int h, String label, boolean sel, boolean hov, float o, int accent) {
        int bg = sel ? Ui.alpha(accent, 0.28f) : (hov ? th.hover : th.row);
        Ui.rrect(c, x, y, w, h, 7, Ui.alpha(bg, o));
        int tw = mc.textRenderer.getWidth(label);
        c.drawText(mc.textRenderer, label, x + (w - tw) / 2, y + (h - 8) / 2, Ui.alpha(sel ? th.text : th.muted, o), false);
    }

    private void renderTheme(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent) {
        c.drawText(mc.textRenderer, "Акцентный цвет: " + MoXVisual.PALETTE_NAMES[MoXVisual.accentIndex], cx, py + 46, Ui.alpha(th.text, o), false);
        for (int i = 0; i < MoXVisual.PALETTE.length; i++) {
            int sx = cx + i * 36, sy = py + 62;
            boolean sel = i == MoXVisual.accentIndex;
            boolean hov = in(mx, my, sx, sy, 30, 30);
            if (sel) Ui.rrect(c, sx - 2, sy - 2, 34, 34, 10, Ui.alpha(0xFFFFFFFF, o));
            Ui.rrect(c, sx, sy, 30, 30, 8, Ui.alpha(MoXVisual.PALETTE[i], (hov || sel) ? o : 0.85f * o));
        }
        c.drawText(mc.textRenderer, "Стиль меню", cx, py + 108, Ui.alpha(th.text, o), false);
        int bw = (cw - 8) / 2;
        for (int i = 0; i < Theme.ALL.length; i++) {
            int bx = cx + i * (bw + 8);
            button(c, mc, th, bx, py + 124, bw, 26, Theme.ALL[i].name, i == MoXVisual.themeIndex,
                    in(mx, my, bx, py + 124, bw, 26), o, accent);
        }
        button(c, mc, th, cx, py + 164, 170, 26, "Сбросить позиции HUD", false, in(mx, my, cx, py + 164, 170, 26), o, accent);
    }
}
