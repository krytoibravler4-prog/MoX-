package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Hud {
    private Hud() {}

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private static LivingEntity lastTarget;
    private static long targetSeen = 0;
    private static float shownRatio = 1f;
    private static float crossSpread = 0f;

    public static void resetPositions() {
        for (Module m : MoXVisual.MODULES) m.placed = false;
    }

    private static void place(Module m, int sw, int sh) {
        if (!m.placed) {
            switch (m.id) {
                case "watermark": m.x = 6; m.y = 6; break;
                case "coords": m.x = 6; m.y = 26; break;
                case "ping": m.x = 6; m.y = 46; break;
                case "clock": m.x = 6; m.y = 66; break;
                case "memory": m.x = 6; m.y = 86; break;
                case "combo": m.x = 6; m.y = 108; break;
                case "killfeed": m.x = sw - 170; m.y = 6; break;
                case "targethud": m.x = sw / 2 + 24; m.y = sh / 2 + 12; break;
                case "damagenumbers": m.x = sw / 2 + 16; m.y = sh / 2 - 12; break;
                case "island": m.x = sw / 2 - 100; m.y = 6; break;
                default: m.x = 6; m.y = 6; break;
            }
            m.placed = true;
        }
        m.x = Math.max(0, Math.min(sw - 20, m.x));
        m.y = Math.max(0, Math.min(sh - 14, m.y));
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        boolean preview = mc.currentScreen instanceof MenuScreen;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();

        Proj.begin(mc, sw, sh);
        Combat.renderFx(ctx, sw, sh);
        Trails.render(ctx, mc);
        Particles.render(ctx);
        Marks.render(ctx, mc);
        Trajectory.render(ctx, mc);

        for (Module m : MoXVisual.MODULES) {
            if (!m.draggable || !m.enabled) continue;
            place(m, sw, sh);
            switch (m.id) {
                case "watermark":
                    pill(ctx, mc, m, "MoX Visual", "  |  " + mc.getCurrentFps() + " FPS");
                    break;
                case "coords":
                    pill(ctx, mc, m, "XYZ", "  " + (int) mc.player.getX() + "  " + (int) mc.player.getY() + "  " + (int) mc.player.getZ());
                    break;
                case "ping": {
                    int ping = 0;
                    ClientPlayNetworkHandler h = mc.getNetworkHandler();
                    if (h != null) {
                        PlayerListEntry e = h.getPlayerListEntry(mc.player.getUuid());
                        if (e != null) ping = e.getLatency();
                    }
                    pill(ctx, mc, m, "Ping", "  " + ping + " ms");
                    break;
                }
                case "clock":
                    pill(ctx, mc, m, "Время", "  " + LocalTime.now().format(TIME));
                    break;
                case "memory": {
                    Runtime rt = Runtime.getRuntime();
                    long max = rt.maxMemory() >> 20;
                    long used = (rt.totalMemory() - rt.freeMemory()) >> 20;
                    pill(ctx, mc, m, "RAM", "  " + used + " / " + max + " MB");
                    break;
                }
                case "targethud":
                    targetHud(ctx, mc, m, preview);
                    break;
                case "combo":
                    comboHud(ctx, mc, m, preview);
                    break;
                case "killfeed":
                    killFeed(ctx, mc, m, preview);
                    break;
                default:
                    break;
            }
        }

        if (MoXVisual.on("dyncross")) dynCross(ctx, mc, sw, sh);
        Combat.renderPops(ctx, mc, preview);
        Island.render(ctx, mc, preview);
    }

    private static void dynCross(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
        float target = mc.player.isSprinting() ? 8f : 0f;
        crossSpread += (target - crossSpread) * 0.2f;
        int cx = sw / 2, cy = sh / 2;
        int g = 9 + Math.round(crossSpread), len = 4;
        int col = MoXVisual.accent();
        ctx.fill(cx - g - len, cy, cx - g, cy + 1, col);
        ctx.fill(cx + g + 1, cy, cx + g + len + 1, cy + 1, col);
        ctx.fill(cx, cy - g - len, cx + 1, cy - g, col);
        ctx.fill(cx, cy + g + 1, cx + 1, cy + g + len + 1, col);
    }

    private static void pill(DrawContext ctx, MinecraftClient mc, Module m, String title, String value) {
        int tw = mc.textRenderer.getWidth(title);
        int vw = mc.textRenderer.getWidth(value);
        int w = tw + vw + 18, h = 16;
        int col = m.color();
        Ui.shadow(ctx, m.x, m.y, w, h, 5, 3, 0xFF000000, 0.35f);
        Ui.rrect(ctx, m.x, m.y, w, h, 5, 0xB8101018);
        Ui.rrect(ctx, m.x + 4, m.y + 4, 2, h - 8, 1, col);
        ctx.drawText(mc.textRenderer, title, m.x + 10, m.y + 4, col, true);
        ctx.drawText(mc.textRenderer, value, m.x + 10 + tw, m.y + 4, 0xFFF2F2F7, true);
        m.bx = m.x;
        m.by = m.y;
        m.bw = w;
        m.bh = h;
    }

    private static void comboHud(DrawContext ctx, MinecraftClient mc, Module m, boolean preview) {
        int n = Combat.combo();
        long age = Combat.comboAge();
        boolean has = n > 0 && age < 2200;
        if (!has) {
            if (!preview) {
                m.bw = 0;
                m.bh = 0;
                return;
            }
            n = 7;
            age = 0;
        }
        int col = n >= 10 ? 0xFFFF3B3B : (n >= 5 ? 0xFFFF8A1F : 0xFFFFC83D);
        float a = age > 1700 ? (2200 - age) / 500f : 1f;
        int w = 74, h = 32, x = m.x, y = m.y;
        Ui.shadow(ctx, x, y, w, h, 6, 4, 0xFF000000, 0.5f * a);
        Ui.rrect(ctx, x, y, w, h, 6, Ui.alpha(0xD0101018, a));
        ctx.drawText(mc.textRenderer, "Комбо", x + 9, y + 6, Ui.alpha(0xFF9A9AB0, a), true);
        ctx.drawText(mc.textRenderer, "x" + n, x + 9, y + 17, Ui.alpha(col, a), true);
        int bw = (int) ((w - 18) * Math.max(0f, 1f - age / 2200f));
        if (bw >= 2) Ui.rrect(ctx, x + 9, y + h - 6, bw, 2, 1, Ui.alpha(col, a));
        m.bx = x;
        m.by = y;
        m.bw = w;
        m.bh = h;
    }

    private static void killFeed(DrawContext ctx, MinecraftClient mc, Module m, boolean preview) {
        long now = System.currentTimeMillis();
        List<String> names = new ArrayList<>();
        List<Float> alphas = new ArrayList<>();
        for (Combat.Kill k : Combat.KILLS) {
            long age = now - k.t0;
            if (age > 6000) continue;
            names.add(k.name == null ? "?" : k.name);
            alphas.add(age > 5000 ? (6000 - age) / 1000f : 1f);
        }
        if (names.isEmpty()) {
            if (!preview) {
                m.bw = 0;
                m.bh = 0;
                return;
            }
            names.add("Игрок1");
            alphas.add(1f);
            names.add("Zombie");
            alphas.add(1f);
        }
        int y = m.y, maxW = 100;
        int col = m.color();
        for (int i = 0; i < names.size(); i++) {
            float a = alphas.get(i);
            String you = "Вы", mid = " убили ", nm = names.get(i);
            int w = mc.textRenderer.getWidth(you) + mc.textRenderer.getWidth(mid) + mc.textRenderer.getWidth(nm) + 14;
            Ui.rrect(ctx, m.x, y, w, 16, 5, Ui.alpha(0xB8101018, a));
            int tx = m.x + 7;
            ctx.drawText(mc.textRenderer, you, tx, y + 4, Ui.alpha(col, a), true);
            tx += mc.textRenderer.getWidth(you);
            ctx.drawText(mc.textRenderer, mid, tx, y + 4, Ui.alpha(0xFFF2F2F7, a), true);
            tx += mc.textRenderer.getWidth(mid);
            ctx.drawText(mc.textRenderer, nm, tx, y + 4, Ui.alpha(0xFFFF5555, a), true);
            maxW = Math.max(maxW, w);
            y += 18;
        }
        m.bx = m.x;
        m.by = m.y;
        m.bw = maxW;
        m.bh = Math.max(16, y - m.y);
    }

    private static void targetHud(DrawContext ctx, MinecraftClient mc, Module m, boolean preview) {
        long now = System.currentTimeMillis();
        Entity t = mc.targetedEntity;
        if (t instanceof LivingEntity le && le.isAlive()) {
            lastTarget = le;
            targetSeen = now;
        }
        LivingEntity tg = lastTarget;
        boolean has = tg != null && tg.isAlive() && now - targetSeen < 1800;

        String name;
        float hp, max, dist, a = 1f;
        int armor;
        if (has) {
            name = tg.getName().getString();
            hp = tg.getHealth();
            max = Math.max(1f, tg.getMaxHealth());
            armor = tg.getArmor();
            dist = mc.player.distanceTo(tg);
            long since = now - targetSeen;
            if (since > 1400) a = (1800 - since) / 400f;
        } else if (preview) {
            name = "Игрок";
            hp = 20f;
            max = 20f;
            armor = 10;
            dist = 3.0f;
        } else {
            m.bw = 0;
            m.bh = 0;
            return;
        }

        int w = 140, h = 44, x = m.x, y = m.y;
        int col = m.color();
        Ui.shadow(ctx, x, y, w, h, 6, 4, 0xFF000000, 0.5f * a);
        Ui.rrect(ctx, x, y, w, h, 6, Ui.alpha(0xD0101018, a));
        ctx.drawText(mc.textRenderer, mc.textRenderer.trimToWidth(name, w - 62), x + 9, y + 7, Ui.alpha(col, a), true);
        String d = String.format(Locale.ROOT, "%.1f м", dist);
        ctx.drawText(mc.textRenderer, d, x + w - 9 - mc.textRenderer.getWidth(d), y + 7, Ui.alpha(0xFF9A9AB0, a), true);

        float ratio = Math.max(0f, Math.min(1f, hp / max));
        shownRatio += (ratio - shownRatio) * 0.12f;
        int bx = x + 9, by = y + 21, bw = w - 18;
        Ui.rrect(ctx, bx, by, bw, 6, 3, Ui.alpha(0xFF2A2A3A, a));
        if (shownRatio > 0.03f) {
            int fw = Math.max(6, (int) (bw * shownRatio));
            Ui.rrect(ctx, bx, by, fw, 6, 3, Ui.alpha(Ui.lerp(0xFFEF4444, 0xFF22C55E, ratio), a));
        }
        String info = String.format(Locale.ROOT, "%.1f / %.1f HP   Броня %d", hp, max, armor);
        ctx.drawText(mc.textRenderer, info, x + 9, y + 32, Ui.alpha(0xFFD8D8E4, a), true);

        m.bx = x;
        m.by = y;
        m.bw = w;
        m.bh = h;
    }
}
