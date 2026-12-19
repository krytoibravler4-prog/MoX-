package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Hud {
    private Hud() {}

    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private static LivingEntity lastTarget;
    private static long targetSeen = 0;
    private static float shownRatio = 1f;
    private static float crossSpread = 0f;

    public static void resetPositions() {
        for (Module m : MoXVisual.MODULES) m.placed = false;
    }

    static void hide(Module m) {
        m.bw = 0;
        m.bh = 0;
    }

    static void panel(DrawContext ctx, Module m, int w, int h) {
        Ui.shadow(ctx, m.x, m.y, w, h, 6, 4, 0xFF000000, 0.45f);
        Ui.rrect(ctx, m.x, m.y, w, h, 6, 0xC8101018);
        m.bx = m.x;
        m.by = m.y;
        m.bw = w;
        m.bh = h;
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
                case "hudfriends": m.x = 6; m.y = 150; break;
                case "hudarmor": m.x = 6; m.y = sh / 2 - 20; break;
                case "hudtotems": m.x = 6; m.y = sh / 2 + 76; break;
                case "hudcooldowns": m.x = 6; m.y = sh - 120; break;
                case "killfeed": m.x = sw - 170; m.y = 6; break;
                case "hudeffects": m.x = sw - 156; m.y = 90; break;
                case "hudscoreboard": m.x = sw - 150; m.y = sh / 2 - 40; break;
                case "hudrwevents": m.x = sw - 130; m.y = sh - 70; break;
                case "hudkeybinds": m.x = sw - 150; m.y = 150; break;
                case "hudinventory": m.x = sw - 180; m.y = sh - 80; break;
                case "targethud": m.x = sw / 2 + 24; m.y = sh / 2 + 12; break;
                case "hudtarget": m.x = sw / 2 - 154; m.y = sh / 2 + 12; break;
                case "damagenumbers": m.x = sw / 2 + 16; m.y = sh / 2 - 12; break;
                case "gps": m.x = sw / 2 - 59; m.y = 40; break;
                case "island": m.x = sw / 2 - 100; m.y = 6; break;
                default: m.x = 6; m.y = 6; break;
            }
            m.placed = true;
        }
        m.x = Math.max(0, Math.min(sw - 20, m.x));
        m.y = Math.max(0, Math.min(sh - 14, m.y));
    }

    // ---------- цель ----------
    private static void updateTarget(MinecraftClient mc) {
        Entity t = mc.targetedEntity;
        if (t instanceof LivingEntity le && le.isAlive()) {
            lastTarget = le;
            targetSeen = System.currentTimeMillis();
        }
    }

    public static LivingEntity target(MinecraftClient mc, boolean preview) {
        long now = System.currentTimeMillis();
        if (lastTarget != null && lastTarget.isAlive() && now - targetSeen < 1800) return lastTarget;
        return preview ? mc.player : null;
    }

    public static float targetAlpha() {
        long since = System.currentTimeMillis() - targetSeen;
        return since > 1400 ? Math.max(0f, (1800 - since) / 400f) : 1f;
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        boolean preview = mc.currentScreen instanceof MenuScreen;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();

        Proj.begin(mc, sw, sh);
        Zoom.update(mc);
        updateTarget(mc);
        Combat.renderFx(ctx, sw, sh);
        Trails.render(ctx, mc);
        Particles.render(ctx);
        Marks.render(ctx, mc);
        Trajectory.render(ctx, mc);
        WorldParticles.render(ctx, mc);
        PvpHelper.render(ctx, mc);
        KillFx.render(ctx, mc);
        TargetFx.render(ctx, mc);

        for (Module m : MoXVisual.MODULES) {
            if (!m.draggable || !m.enabled) continue;
            place(m, sw, sh);
            switch (m.id) {
                case "watermark":
                    pill(ctx, mc, m, "MoX Visual", "  |  " + mc.getCurrentFps() + " FPS");
                    break;
                case "coords": {
                    String face = "";
                    if (m.getBool("facing")) {
                        switch (mc.player.getHorizontalFacing()) {
                            case NORTH: face = "  С"; break;
                            case SOUTH: face = "  Ю"; break;
                            case WEST: face = "  З"; break;
                            default: face = "  В"; break;
                        }
                    }
                    pill(ctx, mc, m, "XYZ", "  " + (int) mc.player.getX() + "  " + (int) mc.player.getY() + "  " + (int) mc.player.getZ() + face);
                    break;
                }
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
                    pill(ctx, mc, m, "Время", "  " + LocalTime.now().format(
                            DateTimeFormatter.ofPattern(m.getBool("secs") ? "HH:mm:ss" : "HH:mm")));
                    break;
                case "memory": {
                    Runtime rt = Runtime.getRuntime();
                    long max = rt.maxMemory() >> 20;
                    long used = (rt.totalMemory() - rt.freeMemory()) >> 20;
                    pill(ctx, mc, m, "RAM", "  " + used + " / " + max + " MB");
                    break;
                }
                case "hudarmor": HudExtra.armor(ctx, mc, m); break;
                case "hudeffects": HudExtra.effects(ctx, mc, m, preview); break;
                case "hudtotems": HudExtra.totems(ctx, mc, m); break;
                case "hudcooldowns": HudExtra.cooldowns(ctx, mc, m, preview); break;
                case "hudinventory": HudExtra.inventory(ctx, mc, m); break;
                case "hudkeybinds": HudExtra.keybinds(ctx, mc, m); break;
                case "hudfriends": HudExtra.friends(ctx, mc, m, preview); break;
                case "hudscoreboard": HudExtra.scoreboard(ctx, mc, m, preview); break;
                case "hudrwevents": HudExtra.events(ctx, mc, m, preview); break;
                case "gps": HudExtra.gps(ctx, mc, m); break;
                case "targethud": targetInfo(ctx, mc, m, preview); break;
                case "hudtarget": targetCompact(ctx, mc, m, preview); break;
                case "combo": comboHud(ctx, mc, m, preview); break;
                case "killfeed": killFeed(ctx, mc, m, preview); break;
                default: break;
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
        int tw = Ui.w(mc.textRenderer, title);
        int vw = Ui.w(mc.textRenderer, value);
        int w = tw + vw + 18, h = 16;
        int col = m.color();
        panel(ctx, m, w, h);
        Ui.rrect(ctx, m.x + 4, m.y + 4, 2, h - 8, 1, col);
        Ui.text(ctx, mc.textRenderer, title, m.x + 10, m.y + 4, col, true);
        Ui.text(ctx, mc.textRenderer, value, m.x + 10 + tw, m.y + 4, 0xFFF2F2F7, true);
    }

    private static void comboHud(DrawContext ctx, MinecraftClient mc, Module m, boolean preview) {
        int n = Combat.combo();
        long age = Combat.comboAge();
        boolean has = n > 0 && age < 2200;
        if (!has) {
            if (!preview) {
                hide(m);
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
        Ui.text(ctx, mc.textRenderer, "Комбо", x + 9, y + 6, Ui.alpha(0xFF9A9AB0, a), true);
        Ui.text(ctx, mc.textRenderer, "x" + n, x + 9, y + 17, Ui.alpha(col, a), true);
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
                hide(m);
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
            int w = Ui.w(mc.textRenderer, you) + Ui.w(mc.textRenderer, mid) + Ui.w(mc.textRenderer, nm) + 14;
            Ui.rrect(ctx, m.x, y, w, 16, 5, Ui.alpha(0xB8101018, a));
            int tx = m.x + 7;
            Ui.text(ctx, mc.textRenderer, you, tx, y + 4, Ui.alpha(col, a), true);
            tx += Ui.w(mc.textRenderer, you);
            Ui.text(ctx, mc.textRenderer, mid, tx, y + 4, Ui.alpha(0xFFF2F2F7, a), true);
            tx += Ui.w(mc.textRenderer, mid);
            Ui.text(ctx, mc.textRenderer, nm, tx, y + 4, Ui.alpha(0xFFFF5555, a), true);
            maxW = Math.max(maxW, w);
            y += 18;
        }
        m.bx = m.x;
        m.by = m.y;
        m.bw = maxW;
        m.bh = Math.max(16, y - m.y);
    }

    private static void itemWithBar(DrawContext ctx, ItemStack s, int x, int y) {
        if (s.isEmpty()) {
            ctx.fill(x + 2, y + 7, x + 14, y + 9, 0x33FFFFFF);
            return;
        }
        ctx.drawItem(s, x, y);
        if (s.isDamageable()) HudExtra.bar(ctx, x, y + 17, 16, 2, HudExtra.dur(s));
    }

    private static void targetInfo(DrawContext ctx, MinecraftClient mc, Module m, boolean preview) {
        LivingEntity tg = target(mc, preview);
        if (tg == null) {
            hide(m);
            return;
        }
        float a = tg == lastTarget ? targetAlpha() : 1f;
        boolean items = m.getBool("items");
        int w = 176, h = items ? 68 : 40, x = m.x, y = m.y;
        int col = m.color();
        float hp = tg.getHealth(), max = Math.max(1f, tg.getMaxHealth());
        float dist = tg == mc.player ? 3.0f : mc.player.distanceTo(tg);

        Ui.shadow(ctx, x, y, w, h, 6, 4, 0xFF000000, 0.5f * a);
        Ui.rrect(ctx, x, y, w, h, 6, Ui.alpha(0xD0101018, a));
        Ui.text(ctx, mc.textRenderer, Ui.trim(mc.textRenderer, tg.getName().getString(), w - 70), x + 9, y + 7, Ui.alpha(col, a), true);
        String d = String.format(Locale.ROOT, "%.1f м", dist);
        Ui.text(ctx, mc.textRenderer, d, x + w - 9 - Ui.w(mc.textRenderer, d), y + 7, Ui.alpha(0xFF9A9AB0, a), true);

        float ratio = Math.max(0f, Math.min(1f, hp / max));
        shownRatio += (ratio - shownRatio) * 0.12f;
        int bx = x + 9, by = y + 21, bw = w - 18;
        Ui.rrect(ctx, bx, by, bw, 6, 3, Ui.alpha(0xFF2A2A3A, a));
        if (shownRatio > 0.03f) {
            Ui.rrect(ctx, bx, by, Math.max(6, (int) (bw * shownRatio)), 6, 3, Ui.alpha(Ui.lerp(0xFFEF4444, 0xFF22C55E, ratio), a));
        }
        String info = String.format(Locale.ROOT, "%.1f / %.1f HP", hp, max);
        if (!items) info += String.format(Locale.ROOT, "   Броня %d", tg.getArmor());
        Ui.text(ctx, mc.textRenderer, info, x + 9, y + 30, Ui.alpha(0xFFD8D8E4, a), true);

        if (items) {
            for (int i = 0; i < 4; i++) itemWithBar(ctx, tg.getEquippedStack(ARMOR[i]), x + 9 + i * 20, y + 42);
            itemWithBar(ctx, tg.getMainHandStack(), x + w - 9 - 16 - 22, y + 42);
            itemWithBar(ctx, tg.getOffHandStack(), x + w - 9 - 16, y + 42);
        }
        m.bx = x;
        m.by = y;
        m.bw = w;
        m.bh = h;
    }

    private static void targetCompact(DrawContext ctx, MinecraftClient mc, Module m, boolean preview) {
        LivingEntity tg = target(mc, preview);
        if (tg == null) {
            hide(m);
            return;
        }
        float a = tg == lastTarget ? targetAlpha() : 1f;
        int w = 132, h = 34, x = m.x, y = m.y;
        float hp = tg.getHealth(), max = Math.max(1f, tg.getMaxHealth());
        float ratio = Math.max(0f, Math.min(1f, hp / max));
        Ui.shadow(ctx, x, y, w, h, 6, 3, 0xFF000000, 0.45f * a);
        Ui.rrect(ctx, x, y, w, h, 6, Ui.alpha(0xD0101018, a));
        Ui.text(ctx, mc.textRenderer, Ui.trim(mc.textRenderer, tg.getName().getString(), w - 18), x + 8, y + 6, Ui.alpha(m.color(), a), true);
        Ui.rrect(ctx, x + 8, y + 19, w - 16, 4, 2, Ui.alpha(0xFF2A2A3A, a));
        if (ratio > 0.03f) Ui.rrect(ctx, x + 8, y + 19, Math.max(4, (int) ((w - 16) * ratio)), 4, 2, Ui.alpha(Ui.lerp(0xFFEF4444, 0xFF22C55E, ratio), a));
        String s = String.format(Locale.ROOT, "%.0f HP   Броня %d", hp, tg.getArmor());
        Ui.text(ctx, mc.textRenderer, s, x + 8, y + 25, Ui.alpha(0xFFD8D8E4, a), false);
        m.bx = x;
        m.by = y;
        m.bw = w;
        m.bh = h;
    }
}
