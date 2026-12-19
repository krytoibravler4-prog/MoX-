package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MenuScreen extends Screen {
    private static final String[] TABS = {"Все", "Визуалы", "Утилиты", "HUD", "Тема", "Конфиги"};
    private static final String[][] TAB_CATS = {null, {"Визуалы"}, {"Утилиты", "Система"}, {"HUD"}, null, null};
    private static final String[] EDITOR_NAMES = {"", "Частицы", "Свои руки", "Своё небо"};
    private static final String[] EDITOR_MOD = {"", "hitparticles", "customhands", "customsky"};
    private static final int CARD_H = 48;
    private static final int GAP = 8;
    private static final int WROW = 24;

    private static int menuDx = 0, menuDy = 0;

    private int tab = 0;
    private int editor = 0;            // 0 — нет, 1 — частицы, 2 — руки, 3 — небо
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
    private boolean hudEdit = false;
    private Binds.Action listening = null;

    private float wscroll = 0f;
    private boolean prevRmb = false;
    private Module sel = null;         // окно функции
    private Setting editing = null;    // поле настройки
    private final StringBuilder edit = new StringBuilder();
    private final StringBuilder search = new StringBuilder();
    private int typing = 0;            // 0 — нет, 1 — настройка, 2 — поиск

    private int px, py, pw, ph, gx, gy, gw, gh, navY, sx, sy, sw;
    private int wx, wy, ww, wh;

    public MenuScreen() {
        super(Text.literal("MoXvisual"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    // ---------- вспомогательное ----------
    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private void layout() {
        pw = Math.min(560, (int) (width * 0.84));
        ph = Math.min(340, (int) (height * 0.9));
        px = (width - pw) / 2 + menuDx;
        py = (height - ph) / 2 + menuDy + (int) ((1f - open) * 14f);
        gx = px + 22;
        gw = pw - 44;
        gy = py + 58;
        navY = py + ph - 34;
        gh = navY - 8 - gy;
        sw = Math.min(150, pw / 3);
        sx = px + pw - 22 - sw;
        sy = py + 14;
    }

    private boolean inTab(Module m) {
        if (tab == 0) return true;
        String[] cs = TAB_CATS[tab];
        if (cs == null) return false;
        for (String c : cs) if (c.equals(m.category)) return true;
        return false;
    }

    private List<Module> visible() {
        List<Module> out = new ArrayList<>();
        String q = search.toString().trim().toLowerCase(Locale.ROOT);
        for (Module m : MoXVisual.MODULES) {
            if (!inTab(m)) continue;
            if (!q.isEmpty() && !(m.name.toLowerCase(Locale.ROOT).contains(q) || m.desc.toLowerCase(Locale.ROOT).contains(q))) continue;
            out.add(m);
        }
        return out;
    }

    private boolean isGridTab() {
        return editor == 0 && tab <= 3;
    }

    private int contentHeight() {
        if (editor > 0) return Editors.height(editor);
        if (tab <= 3) {
            int rows = (visible().size() + 2) / 3;
            return Math.max(0, rows * (CARD_H + GAP) - GAP);
        }
        if (tab == 4) return Editors.themeHeight();
        return Editors.configsHeight();
    }

    private float maxScroll() {
        return Math.max(0, contentHeight() - gh);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (sel == null) scroll = Math.max(0f, Math.min(maxScroll(), scroll - (float) verticalAmount * 22f));
        else wscroll = Math.max(0f, Math.min(maxWScroll(), wscroll - (float) verticalAmount * 22f));
        return true;
    }

    // ---------- клавиатура ----------
    private void commitEdit() {
        if (editing != null) {
            editing.s = edit.toString().trim();
            Config.save();
            editing = null;
        }
    }

    private void pasteInto(StringBuilder sb, boolean numeric, int max) {
        String clip = MinecraftClient.getInstance().keyboard.getClipboard();
        for (char ch : clip.toCharArray()) {
            boolean ok = !numeric || (ch >= '0' && ch <= '9') || (ch == '-' && sb.length() == 0);
            if (ok && ch >= ' ' && sb.length() < max) sb.append(ch);
        }
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (typing == 1 && editing != null) {
            boolean ok = !editing.numeric || (c >= '0' && c <= '9') || (c == '-' && edit.length() == 0);
            if (ok && edit.length() < 60) edit.append(c);
            return true;
        }
        if (typing == 2) {
            if (c >= ' ' && search.length() < 30) search.append(c);
            scroll = 0f;
            return true;
        }
        if (Editors.typeChar(c)) return true;
        return super.charTyped(c, modifiers);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (listening != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                listening = null;
                prevKey = true;
            }
            return true;
        }
        if (typing == 1 && editing != null) {
            if (key == GLFW.GLFW_KEY_BACKSPACE) {
                if (edit.length() > 0) edit.setLength(edit.length() - 1);
            } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_ESCAPE) {
                commitEdit();
                typing = 0;
            } else if (key == GLFW.GLFW_KEY_V && Screen.hasControlDown()) {
                pasteInto(edit, editing.numeric, 60);
            }
            return true;
        }
        if (typing == 2) {
            if (key == GLFW.GLFW_KEY_BACKSPACE) {
                if (search.length() > 0) search.setLength(search.length() - 1);
                scroll = 0f;
            } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_ESCAPE) {
                typing = 0;
            } else if (key == GLFW.GLFW_KEY_V && Screen.hasControlDown()) {
                pasteInto(search, false, 30);
                scroll = 0f;
            }
            return true;
        }
        if (Editors.typeKey(key)) return true;
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (hudEdit) {
                hudEdit = false;
                return true;
            }
            if (sel != null) {
                sel = null;
                return true;
            }
            if (editor > 0) {
                editor = 0;
                scroll = 0f;
                return true;
            }
        }
        return super.keyPressed(key, scan, mods);
    }

    // ---------- клики ----------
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

    static void toggleModule(Module m) {
        m.enabled = !m.enabled;
        Island.push(m.name, m.enabled ? "включено" : "выключено");
        Config.save();
    }

    private void toggle(Module m) {
        toggleModule(m);
    }

    private void openModule(Module m) {
        for (int i = 1; i < EDITOR_MOD.length; i++) {
            if (EDITOR_MOD[i].equals(m.id)) {
                editor = i;
                scroll = 0f;
                return;
            }
        }
        sel = m;
    }

    private int tabW() {
        return Math.max(44, (pw - 40 - 92 - 6 - 5 * 6) / 6);
    }

    private int tabX(int i) {
        return px + 20 + 92 + 6 + i * (tabW() + 6);
    }

    private void click(int mx, int my) {
        if (listening != null) return;
        if (typing == 1) commitEdit();
        typing = 0;
        Editors.cfgFocus = false;

        if (hudEdit) {
            if (in(mx, my, width / 2 - 50, 10, 100, 20)) hudEdit = false;
            else startDrag(mx, my);
            return;
        }
        if (sel != null) {
            clickWindow(mx, my);
            return;
        }
        if (!in(mx, my, px, py, pw, ph)) {
            startDrag(mx, my);
            return;
        }
        if (isGridTab() && in(mx, my, sx, sy, sw, 17)) {
            typing = 2;
            return;
        }
        if (my < py + 50 && mx < sx - 8) {
            pdrag = true;
            pdx = mx - px;
            pdy = my - py;
            return;
        }
        // нижняя навигация
        if (my >= navY && my < navY + 26) {
            for (int i = 0; i < TABS.length; i++) {
                if (in(mx, my, tabX(i), navY, tabW(), 26)) {
                    tab = i;
                    editor = 0;
                    scroll = 0f;
                    if (i == 5) Editors.refreshCfgs();
                    return;
                }
            }
            return;
        }
        // подзаголовок: назад из редактора, переключатель, редактор HUD
        if (editor > 0) {
            if (in(mx, my, gx, py + 32, 190, 16)) {
                editor = 0;
                scroll = 0f;
                return;
            }
            if (in(mx, my, gx + gw - 66, py + 32, 66, 18)) {
                Module m = MoXVisual.get(EDITOR_MOD[editor]);
                if (m != null) toggle(m);
                return;
            }
        } else if ((tab == 0 || tab == 3) && in(mx, my, gx + gw - 92, py + 33, 92, 17)) {
            hudEdit = true;
            return;
        }
        if (my < gy || my >= gy + gh) return;

        if (isGridTab()) {
            List<Module> list = visible();
            int cw3 = (gw - 2 * GAP) / 3;
            for (int i = 0; i < list.size(); i++) {
                int x = gx + (i % 3) * (cw3 + GAP), y = gy - (int) scroll + (i / 3) * (CARD_H + GAP);
                if (!in(mx, my, x, y, cw3, CARD_H)) continue;
                toggle(list.get(i));
                return;
            }
            return;
        }
        if (Editors.press(mx, my)) {
            if (!Editors.isDragging()) Config.save();
        }
    }

    private void clickRight(int mx, int my) {
        if (listening != null || sel != null || hudEdit || !isGridTab()) return;
        if (!in(mx, my, px, py, pw, ph) || my < gy || my >= gy + gh) return;
        List<Module> list = visible();
        int cw3 = (gw - 2 * GAP) / 3;
        for (int i = 0; i < list.size(); i++) {
            int x = gx + (i % 3) * (cw3 + GAP), y = gy - (int) scroll + (i / 3) * (CARD_H + GAP);
            if (in(mx, my, x, y, cw3, CARD_H)) {
                wscroll = 0f;
                openModule(list.get(i));
                return;
            }
        }
    }

    // ---------- окно функции ----------
    private int rowsOfWindow() {
        return 1 + sel.extras.size() + 1 + (sel.draggable ? 1 : 0) + sel.settings.size();
    }

    private void layoutWin() {
        if (sel == null) return;
        ww = Math.min(340, pw - 30);
        int total = 44 + rowsOfWindow() * (WROW + 4) + 10;
        wh = Math.min(total, ph - 16);
        wx = px + (pw - ww) / 2;
        wy = py + (ph - wh) / 2;
    }

    private float maxWScroll() {
        if (sel == null) return 0f;
        return Math.max(0, 44 + rowsOfWindow() * (WROW + 4) + 10 - wh);
    }

    private void clickWindow(int mx, int my) {
        layoutWin();
        if (!in(mx, my, wx, wy, ww, wh) || in(mx, my, wx + ww - 26, wy + 6, 20, 20)) {
            sel = null;
            wscroll = 0f;
            return;
        }
        if (Editors.pressModal(mx, my) && !Editors.isDragging()) Config.save();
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

    // ---------- отрисовка ----------
    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Theme th = Theme.cur();
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1_000_000_000f);
        last = now;
        Ui.dt = dt;
        long win = mc.getWindow().getHandle();

        layout();

        if (Editors.wantEdit != null) {
            editing = Editors.wantEdit;
            Editors.wantEdit = null;
            typing = 1;
            edit.setLength(0);
            edit.append(editing.s);
        }
        if (Editors.wantListen != null) {
            listening = Editors.wantListen;
            Editors.wantListen = null;
        }
        if (listening != null) {
            pollListening(win);
        } else if (typing == 0 && !Editors.cfgFocus) {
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
            boolean rmb = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
            if (rmb && !prevRmb) clickRight(mx, my);
            prevRmb = rmb;
            if (lmb) Editors.drag(mx, my);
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
            if (!lmb && Editors.release()) Config.save();
            prevLmb = lmb;
        }

        float k = Math.min(1f, dt * 14f);
        open += (1f - open) * k;
        for (Module m : MoXVisual.MODULES) m.anim += ((m.enabled ? 1f : 0f) - m.anim) * k;
        scroll = Math.max(0f, Math.min(maxScroll(), scroll));
        layout();
        Editors.begin();

        int accent = MoXVisual.accent();
        float o = open;

        // режим перемещения HUD: панель скрыта, элементы тянутся мышью
        if (hudEdit) {
            c.fill(0, 0, width, height, Ui.alpha(0xFF000000, 0.35f * o));
            for (Module m : MoXVisual.MODULES) {
                if (!m.draggable || !m.enabled || m.bw <= 0) continue;
                boolean h = in(mx, my, m.bx, m.by, m.bw, m.bh) || m == drag;
                Ui.outline(c, m.bx - 1, m.by - 1, m.bw + 2, m.bh + 2, Ui.alpha(accent, h ? 1f : 0.6f));
            }
            Ui.rrect(c, width / 2 - 50, 10, 100, 20, 10, Ui.alpha(accent, 0.9f));
            String done = "Готово (Esc)";
            Ui.text(c, mc.textRenderer, done, width / 2 - Ui.w(mc.textRenderer, done) / 2, 16, 0xFFFFFFFF, false);
            return;
        }

        c.fill(0, 0, width, height, Ui.alpha(0xFF000000, 0.5f * o));
        if (o < 0.08f) return;

        for (Module m : MoXVisual.MODULES) {
            if (!m.draggable || !m.enabled || m.bw <= 0) continue;
            boolean h = in(mx, my, m.bx, m.by, m.bw, m.bh) || m == drag;
            Ui.outline(c, m.bx - 1, m.by - 1, m.bw + 2, m.bh + 2, Ui.alpha(accent, (h ? 0.95f : 0.45f) * o));
        }

        double decT = System.nanoTime() / 1e9;
        Decor.back(c, Decor.idx, 0, 0, width, height, px, py, pw, ph, o, decT);
        Ui.shadow(c, px, py, pw, ph, th.radius, 8, 0xFF000000, 0.55f * o);
        Ui.rrect(c, px - 1, py - 1, pw + 2, ph + 2, th.radius + 1, Ui.alpha(0x26FFFFFF, o));
        Ui.rrect(c, px, py, pw, ph, th.radius, Ui.alpha(th.bg | 0xFF000000, o));

        boolean modal = sel != null;
        int mmx = modal ? -1000 : mx, mmy = modal ? -1000 : my;

        // заголовок и подзаголовок
        Ui.text(c, mc.textRenderer, Ui.b(TABS[tab]), gx, py + 16, Ui.alpha(th.text, o), false);
        if (editor > 0) {
            String bk = "< Назад: " + EDITOR_NAMES[editor];
            Ui.text(c, mc.textRenderer, bk, gx, py + 34, Ui.alpha(accent, o), false);
            Module em = MoXVisual.get(EDITOR_MOD[editor]);
            if (em != null) {
                Ui.text(c, mc.textRenderer, "Включено", gx + gw - 40 - Ui.w(mc.textRenderer, "Включено") - 6, py + 35, Ui.alpha(th.muted, o), false);
                switchAt(c, gx + gw - 34, py + 33, em.anim, th, accent, o);
            }
        } else {
            Ui.text(c, mc.textRenderer, isGridTab() ? "ЛКМ - вкл/выкл, ПКМ - настройки" : (tab == 4 ? "Оформление" : "Сохранение настроек"), gx, py + 34, Ui.alpha(th.muted, o), false);
            if (tab == 0 || tab == 3) {
                boolean hb = in(mmx, mmy, gx + gw - 92, py + 33, 92, 17);
                Ui.rrect(c, gx + gw - 92, py + 33, 92, 17, 8, Ui.alpha(Ui.lerp(th.row, th.hover, Ui.hv("hudedit", hb)), o));
                String hl = "Двигать HUD";
                Ui.text(c, mc.textRenderer, hl, gx + gw - 92 + (92 - Ui.w(mc.textRenderer, hl)) / 2, py + 37, Ui.alpha(th.muted, o), false);
            }
        }

        // поиск
        if (isGridTab()) {
            boolean foc = typing == 2;
            Ui.rrect(c, sx, sy, sw, 17, 8, Ui.alpha(foc ? Ui.alpha(accent, 0.28f) : th.row, o));
            String q = search.toString();
            String shown = foc ? q + ((System.currentTimeMillis() / 500) % 2 == 0 ? "|" : "") : (q.isEmpty() ? "Поиск" : q);
            Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, shown, sw - 16), sx + 9, sy + 5, Ui.alpha(q.isEmpty() && !foc ? th.muted : th.text, o), false);
        }

        // содержимое
        c.enableScissor(gx - 4, gy, gx + gw + 4, gy + gh);
        int oy = gy - (int) scroll;
        if (editor > 0) Editors.render(editor, c, mc, th, mmx, mmy, o, accent, gx, oy, gw);
        else if (tab <= 3) renderGrid(c, mc, th, mmx, mmy, o, accent, oy);
        else if (tab == 4) Editors.theme(c, mc, th, mmx, mmy, o, accent, gx, oy, gw);
        else Editors.configs(c, mc, th, mmx, mmy, o, accent, gx, oy, gw);
        c.disableScissor();

        // полоса прокрутки
        int ch = contentHeight();
        if (ch > gh) {
            int tx = px + pw - 12;
            Ui.rrect(c, tx, gy, 3, gh, 1, Ui.alpha(0x22FFFFFF, o));
            int th2 = Math.max(14, gh * gh / ch);
            int ty = gy + (int) ((gh - th2) * (scroll / Math.max(1f, maxScroll())));
            Ui.rrect(c, tx, ty, 3, th2, 1, Ui.alpha(0x88FFFFFF, o));
        }

        renderNav(c, mc, th, mmx, mmy, o, accent);

        Decor.front(c, Decor.idx, 0, 0, width, height, px, py, pw, ph, o, decT);
        if (sel != null) renderWindow(c, mc, th, mx, my, o, accent);
    }

    private void renderGrid(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent, int oy) {
        List<Module> list = visible();
        int cw3 = (gw - 2 * GAP) / 3;
        if (list.isEmpty()) {
            Ui.text(c, mc.textRenderer, "Ничего не найдено", gx, oy + 4, Ui.alpha(th.muted, o), false);
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int x = gx + (i % 3) * (cw3 + GAP), y = oy + (i / 3) * (CARD_H + GAP);
            if (y + CARD_H < gy || y > gy + gh) continue;
            boolean hov = in(mx, my, x, y, cw3, CARD_H) && my >= gy && my < gy + gh;
            float hh = Ui.hv("card" + m.id, hov);
            Ui.rrect(c, x, y, cw3, CARD_H, 12, Ui.alpha(Ui.lerp(th.row, th.hover, hh), o));
            Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, m.name, cw3 - 52), x + 11, y + 9, Ui.alpha(th.text, o), false);
            List<OrderedText> ls = mc.textRenderer.wrapLines(Ui.t(m.desc), cw3 - 22);
            for (int l = 0; l < ls.size() && l < 2; l++) {
                Ui.text(c, mc.textRenderer, ls.get(l), x + 11, y + 23 + l * 10, Ui.alpha(th.muted, o), false);
            }
            switchAt(c, x + cw3 - 40, y + 8, m.anim, th, accent, o);
        }
    }

    private void switchAt(DrawContext c, int x, int y, float anim, Theme th, int accent, float o) {
        Ui.rrect(c, x, y, 30, 14, 7, Ui.alpha(Ui.lerp(th.off, accent, anim), o));
        Ui.rrect(c, x + 2 + Math.round(anim * 16), y + 2, 10, 10, 5, Ui.alpha(0xFFFFFFFF, o));
    }

    // ---------- нижняя панель ----------
    private void icon(DrawContext c, int i, int x, int y, int col, int bg) {
        switch (i) {
            case 0:
                c.fill(x, y, x + 4, y + 4, col);
                c.fill(x + 6, y, x + 10, y + 4, col);
                c.fill(x, y + 6, x + 4, y + 10, col);
                c.fill(x + 6, y + 6, x + 10, y + 10, col);
                break;
            case 1:
                Ui.rrect(c, x - 1, y + 1, 13, 8, 4, col);
                Ui.rrect(c, x, y + 2, 11, 6, 3, bg);
                Ui.circle(c, x + 5, y + 5, 2, col);
                break;
            case 2:
                c.fill(x + 4, y - 1, x + 6, y + 1, col);
                c.fill(x + 4, y + 9, x + 6, y + 11, col);
                c.fill(x - 1, y + 4, x + 1, y + 6, col);
                c.fill(x + 9, y + 4, x + 11, y + 6, col);
                Ui.circle(c, x + 5, y + 5, 4, col);
                Ui.circle(c, x + 5, y + 5, 2, bg);
                break;
            case 3:
                Ui.rrect(c, x - 1, y + 1, 12, 8, 2, col);
                Ui.rrect(c, x, y + 2, 10, 6, 1, bg);
                c.fill(x + 3, y + 9, x + 8, y + 10, col);
                break;
            case 4:
                Ui.circle(c, x + 5, y + 5, 5, col);
                c.fill(x, y, x + 5, y + 10, bg);
                Ui.outline(c, x, y, 5, 10, 0);
                break;
            default:
                Ui.rrect(c, x - 1, y + 2, 12, 8, 2, col);
                Ui.rrect(c, x - 1, y, 5, 3, 1, col);
                break;
        }
    }

    private void renderNav(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent) {
        int bx = px + 20;
        Ui.rrect(c, bx, navY, 92, 26, 10, Ui.alpha(th.row, o));
        Ui.rrect(c, bx + 7, navY + 6, 14, 14, 5, Ui.alpha(accent, o));
        Ui.text(c, mc.textRenderer, "M", bx + 14 - Ui.w(mc.textRenderer, "M") / 2, navY + 9, Ui.alpha(0xFFFFFFFF, o), false);
        Ui.text(c, mc.textRenderer, Ui.b("MoXvisual"), bx + 26, navY + 5, Ui.alpha(th.text, o), false);
        Ui.text(c, mc.textRenderer, "v1.0", bx + 26, navY + 15, Ui.alpha(th.muted, o), false);

        for (int i = 0; i < TABS.length; i++) {
            int x = tabX(i), w = tabW();
            boolean sl = i == tab;
            float hh = Ui.hv("nav" + i, in(mx, my, x, navY, w, 26));
            int bg = Ui.lerp(th.row, th.hover, sl ? 1f : hh);
            Ui.rrect(c, x, navY, w, 26, 10, Ui.alpha(bg, o));
            if (sl) Ui.outline(c, x, navY, w, 26, Ui.alpha(0x99DDE6FF, o));
            int col = Ui.alpha(sl ? th.text : th.muted, o);
            icon(c, i, x + 8, navY + 8, col, Ui.alpha(bg, o));
            Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, TABS[i], w - 26), x + 23, navY + 9, Ui.alpha(sl ? th.text : th.muted, o), false);
        }
    }

    // ---------- окно функции ----------
    private int rowBind(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent, int y, String label, Binds.Action act) {
        int x = wx + 12, w = ww - 24;
        Ui.rrect(c, x, y, w, WROW, 8, Ui.alpha(th.row, o));
        Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, label, w - 130), x + 8, y + 8, Ui.alpha(th.text, o), false);
        int bx = wx + ww - 116;
        boolean lis = act != null && act == listening;
        float hb = Ui.hv("wbind" + label, in(mx, my, bx, y + 2, 104, 20));
        Ui.rrect(c, bx, y + 2, 104, 20, 7, Ui.alpha(lis ? Ui.alpha(accent, 0.35f) : Ui.lerp(th.off, th.hover, hb), o));
        String bl = lis ? "Нажмите..." : (act == null ? "—" : Binds.keyName(act.key));
        Ui.text(c, mc.textRenderer, bl, bx + (104 - Ui.w(mc.textRenderer, bl)) / 2, y + 8, Ui.alpha(lis ? accent : th.text, o), false);
        if (act != null) Editors.reg(bx, y + 2, 104, 20, false, (a, b) -> Editors.wantListen = act);
        return y + WROW + 4;
    }

    private void rowFill(DrawContext c, Theme th, float o, int mx, int my, int x, int y, int w, String key) {
        float hh = Ui.hv(key, in(mx, my, x, y, w, WROW));
        Ui.rrect(c, x, y, w, WROW, 8, Ui.alpha(Ui.lerp(th.row, th.hover, hh), o));
    }

    private void renderWindow(DrawContext c, MinecraftClient mc, Theme th, int mx, int my, float o, int accent) {
        layoutWin();
        wscroll = Math.max(0f, Math.min(maxWScroll(), wscroll));
        final Module m = sel;
        Ui.rrect(c, px, py, pw, ph, th.radius, Ui.alpha(0xFF000000, 0.62f * o));
        Ui.shadow(c, wx, wy, ww, wh, 12, 8, accent, 0.35f * o);
        Ui.rrect(c, wx, wy, ww, wh, 12, Ui.alpha(th.bg | 0xFF000000, o));
        Ui.rrect(c, wx, wy, ww, 3, 1, Ui.alpha(accent, o));

        Ui.text(c, mc.textRenderer, Ui.b(m.name), wx + 14, wy + 12, Ui.alpha(th.text, o), false);
        Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, m.desc, ww - 50), wx + 14, wy + 25, Ui.alpha(th.muted, o), false);
        boolean hx = in(mx, my, wx + ww - 26, wy + 6, 20, 20);
        Ui.circle(c, wx + ww - 16, wy + 16, 8, Ui.alpha(hx ? th.hover : th.row, o));
        Ui.text(c, mc.textRenderer, "x", wx + ww - 18, wy + 12, Ui.alpha(th.text, o), false);

        int top = wy + 40, bottom = wy + wh - 6;
        Editors.clipY0 = top;
        Editors.clipY1 = bottom;
        Editors.layer(1);
        c.enableScissor(wx + 2, top, wx + ww - 2, bottom);
        int x = wx + 12, w = ww - 24;
        int y = top - (int) wscroll;

        y = rowBind(c, mc, th, mx, my, o, accent, y, "Клавиша", Binds.find("toggle." + m.id));
        for (String[] ex : m.extras) y = rowBind(c, mc, th, mx, my, o, accent, y, ex[1], Binds.find(ex[0]));

        rowFill(c, th, o, mx, my, x, y, w, "wen");
        Ui.text(c, mc.textRenderer, "Включено", x + 8, y + 8, Ui.alpha(th.text, o), false);
        switchAt(c, wx + ww - 12 - 38, y + 5, m.anim, th, accent, o);
        Editors.reg(x, y, w, WROW, false, (a, b) -> toggleModule(m));
        y += WROW + 4;

        if (m.draggable) {
            rowFill(c, th, o, mx, my, x, y, w, "wcol");
            Ui.text(c, mc.textRenderer, "Цвет (клик — сменить)", x + 8, y + 8, Ui.alpha(th.text, o), false);
            Ui.circle(c, wx + ww - 28, y + WROW / 2, 7, Ui.alpha(0xFFFFFFFF, 0.3f * o));
            Ui.circle(c, wx + ww - 28, y + WROW / 2, 6, Ui.alpha(m.color(), o));
            Editors.reg(x, y, w, WROW, false, (a, b) -> {
                m.colorIdx++;
                if (m.colorIdx >= MoXVisual.PALETTE.length) m.colorIdx = -1;
            });
            y += WROW + 4;
        }

        for (final Setting s : m.settings) {
            if (s.type == Setting.Type.BOOL) {
                rowFill(c, th, o, mx, my, x, y, w, "ws" + s.id + m.id);
                Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, s.name, w - 60), x + 8, y + 8, Ui.alpha(th.text, o), false);
                switchAt(c, wx + ww - 12 - 38, y + 5, Ui.hv("wb" + s.id + m.id, s.b), th, accent, o);
                Editors.reg(x, y, w, WROW, false, (a, b) -> s.b = !s.b);
            } else if (s.type == Setting.Type.INT) {
                Ui.rrect(c, x, y, w, WROW, 8, Ui.alpha(th.row, o));
                Editors.slider(c, mc, th, mx, my, o, accent, x + 8, y + 5, w - 16, s.name, s.i, s.min, s.max, String.valueOf(s.i), v -> s.i = v);
            } else if (s.type == Setting.Type.CHOICE) {
                final int n = s.options.length;
                Ui.rrect(c, x, y, w, WROW, 8, Ui.alpha(th.row, o));
                Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, s.name, w - 180), x + 8, y + 8, Ui.alpha(th.text, o), false);
                int bx = wx + ww - 12 - 158;
                Editors.btn(c, mc, th, mx, my, o, accent, bx, y + 3, 18, 18, "<", false, (a, b) -> s.i = (s.i + n - 1) % n);
                String nm = Ui.trim(mc.textRenderer, s.options[s.i], 112);
                Ui.text(c, mc.textRenderer, nm, bx + 22 + (114 - Ui.w(mc.textRenderer, nm)) / 2, y + 8, Ui.alpha(accent, o), false);
                Editors.btn(c, mc, th, mx, my, o, accent, bx + 140, y + 3, 18, 18, ">", false, (a, b) -> s.i = (s.i + 1) % n);
                Editors.reg(bx + 22, y + 2, 114, 20, false, (a, b) -> s.i = (s.i + 1) % n);
            } else {
                Ui.rrect(c, x, y, w, WROW, 8, Ui.alpha(th.row, o));
                Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, s.name, 100), x + 8, y + 8, Ui.alpha(th.text, o), false);
                int fw = ww - 24 - 112;
                int fx = wx + ww - 12 - fw;
                boolean ed = s == editing;
                Ui.rrect(c, fx, y + 2, fw, 20, 7, Ui.alpha(ed ? Ui.alpha(accent, 0.3f) : th.off, o));
                String shown = ed ? edit.toString() + ((System.currentTimeMillis() / 500) % 2 == 0 ? "|" : "") : s.s;
                if (shown.isEmpty()) shown = "—";
                String t = Ui.w(mc.textRenderer, shown) > fw - 10 ? "…" + trimTail(mc, shown, fw - 18) : shown;
                Ui.text(c, mc.textRenderer, t, fx + 5, y + 8, Ui.alpha(th.text, o), false);
                Editors.reg(fx, y + 2, fw, 20, false, (a, b) -> Editors.wantEdit = s);
            }
            y += WROW + 4;
        }
        c.disableScissor();
        Editors.layer(0);

        float ms = maxWScroll();
        if (ms > 0) {
            int tx = wx + ww - 7, th2 = Math.max(14, (bottom - top) * (bottom - top) / (bottom - top + (int) ms));
            Ui.rrect(c, tx, top, 3, bottom - top, 1, Ui.alpha(0x22FFFFFF, o));
            Ui.rrect(c, tx, top + (int) ((bottom - top - th2) * (wscroll / ms)), 3, th2, 1, Ui.alpha(0x88FFFFFF, o));
        }
    }

    private String trimTail(MinecraftClient mc, String s, int w) {
        int i = 0;
        while (i < s.length() && Ui.w(mc.textRenderer, s.substring(i)) > w) i++;
        return s.substring(i);
    }
}
