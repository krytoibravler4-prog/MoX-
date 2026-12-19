package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class HudExtra {
    private HudExtra() {}

    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final Pattern TIMER = Pattern.compile("\\d{1,2}:\\d{2}(:\\d{2})?");
    static ScoreboardObjective held;

    static float dur(ItemStack s) {
        if (s.isEmpty() || !s.isDamageable() || s.getMaxDamage() <= 0) return 1f;
        return Math.max(0f, 1f - (float) s.getDamage() / s.getMaxDamage());
    }

    static void bar(DrawContext c, int x, int y, int w, int h, float f) {
        Ui.rrect(c, x, y, w, h, Math.max(1, h / 2), 0xFF2A2A3A);
        int fw = (int) (w * Math.max(0f, Math.min(1f, f)));
        if (fw >= 2) Ui.rrect(c, x, y, fw, h, Math.max(1, h / 2), Ui.lerp(0xFFEF4444, 0xFF22C55E, f));
    }

    private static String fmtTime(int s) {
        return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    // ---------------- Броня ----------------
    public static void armor(DrawContext c, MinecraftClient mc, Module m) {
        int w = 84, h = 86;
        Hud.panel(c, m, w, h);
        for (int i = 0; i < 4; i++) {
            ItemStack s = mc.player.getEquippedStack(ARMOR[i]);
            int y = m.y + 6 + i * 20;
            if (s.isEmpty()) {
                c.fill(m.x + 8, y + 7, m.x + 20, y + 9, 0x44FFFFFF);
                continue;
            }
            c.drawItem(s, m.x + 6, y);
            float f = dur(s);
            Ui.text(c, mc.textRenderer, Math.round(f * 100) + "%", m.x + 28, y, 0xFFF2F2F7, true);
            bar(c, m.x + 28, y + 11, 48, 3, f);
        }
    }

    // ---------------- Эффекты ----------------
    public static void effects(DrawContext c, MinecraftClient mc, Module m, boolean pv) {
        List<StatusEffectInstance> list = new ArrayList<>(mc.player.getStatusEffects());
        if (list.isEmpty() && !pv) {
            Hud.hide(m);
            return;
        }
        if (list.size() > 10) list = list.subList(0, 10);
        int w = 150, h = Math.max(1, list.size()) * 16 + 10;
        Hud.panel(c, m, w, h);
        if (list.isEmpty()) {
            Ui.text(c, mc.textRenderer, "Нет эффектов", m.x + 8, m.y + 8, 0xFF9A9AB0, true);
            return;
        }
        int y = m.y + 6;
        for (StatusEffectInstance e : list) {
            int col = 0xFF000000 | e.getEffectType().value().getColor();
            Ui.circle(c, m.x + 11, y + 6, 3, col);
            String n = e.getEffectType().value().getName().getString() + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "");
            Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, n, 84), m.x + 20, y + 2, 0xFFF2F2F7, true);
            boolean inf = e.isInfinite();
            String t = inf ? "∞" : fmtTime(e.getDuration() / 20);
            Ui.text(c, mc.textRenderer, t, m.x + w - 8 - Ui.w(mc.textRenderer, t), y + 2,
                    (!inf && e.getDuration() < 200) ? 0xFFFF6B6B : 0xFF9A9AB0, true);
            y += 16;
        }
    }

    // ---------------- Тотемы ----------------
    public static void totems(DrawContext c, MinecraftClient mc, Module m) {
        int n = 0;
        ClientPlayerEntity p = mc.player;
        for (int i = 0; i < p.getInventory().size(); i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (s.isOf(Items.TOTEM_OF_UNDYING)) n += s.getCount();
        }
        Hud.panel(c, m, 58, 26);
        c.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), m.x + 5, m.y + 5);
        Ui.text(c, mc.textRenderer, "x" + n, m.x + 26, m.y + 9, n == 0 ? 0xFFFF6B6B : 0xFFF2F2F7, true);
    }

    // ---------------- Кулдауны ----------------
    public static void cooldowns(DrawContext c, MinecraftClient mc, Module m, boolean pv) {
        List<ItemStack> items = new ArrayList<>();
        List<Float> prog = new ArrayList<>();
        Set<Item> seen = new HashSet<>();
        ClientPlayerEntity p = mc.player;
        for (int i = 0; i < p.getInventory().size(); i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (s.isEmpty() || !seen.add(s.getItem())) continue;
            float pr = p.getItemCooldownManager().getCooldownProgress(s, 0f);
            if (pr > 0f) {
                items.add(s);
                prog.add(pr);
            }
        }
        if (items.isEmpty()) {
            if (!pv) {
                Hud.hide(m);
                return;
            }
            items.add(new ItemStack(Items.ENDER_PEARL));
            prog.add(0.6f);
        }
        if (items.size() > 8) {
            items = items.subList(0, 8);
        }
        int w = 100, h = items.size() * 20 + 8;
        Hud.panel(c, m, w, h);
        for (int i = 0; i < items.size(); i++) {
            int y = m.y + 6 + i * 20;
            float pr = prog.get(i);
            c.drawItem(items.get(i), m.x + 6, y);
            Ui.text(c, mc.textRenderer, Math.round(pr * 100) + "%", m.x + 28, y, 0xFFF2F2F7, true);
            bar(c, m.x + 28, y + 11, 62, 3, 1f - pr);
        }
    }

    // ---------------- Инвентарь ----------------
    public static void inventory(DrawContext c, MinecraftClient mc, Module m) {
        int w = 9 * 18 + 10, h = 3 * 18 + 10;
        Hud.panel(c, m, w, h);
        ClientPlayerEntity p = mc.player;
        for (int i = 9; i < 36; i++) {
            int col = (i - 9) % 9, row = (i - 9) / 9;
            int x = m.x + 5 + col * 18, y = m.y + 5 + row * 18;
            c.fill(x, y, x + 17, y + 17, 0x22FFFFFF);
            ItemStack s = p.getInventory().getStack(i);
            if (s.isEmpty()) continue;
            c.drawItem(s, x + 1, y + 1);
            c.drawStackOverlay(mc.textRenderer, s, x + 1, y + 1);
        }
    }

    // ---------------- Активные бинды ----------------
    public static void keybinds(DrawContext c, MinecraftClient mc, Module m) {
        List<String> lines = new ArrayList<>();
        for (Binds.Action a : Binds.ACTIONS) {
            if (a.key >= 0) lines.add("[" + Binds.keyName(a.key) + "]  " + a.name);
            if (lines.size() >= 12) break;
        }
        if (lines.isEmpty()) lines.add("Бинды не заданы");
        int w = 80;
        for (String s : lines) w = Math.max(w, Ui.w(mc.textRenderer, s) + 16);
        Hud.panel(c, m, w, lines.size() * 12 + 10);
        for (int i = 0; i < lines.size(); i++) {
            Ui.text(c, mc.textRenderer, lines.get(i), m.x + 8, m.y + 6 + i * 12, 0xFFF2F2F7, true);
        }
    }

    // ---------------- Друзья ----------------
    public static boolean isFriend(String name) {
        Module m = MoXVisual.get("hudfriends");
        if (m == null) return false;
        for (String s : m.getStr("names").split(",")) {
            if (!s.trim().isEmpty() && s.trim().equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    public static void friends(DrawContext c, MinecraftClient mc, Module m, boolean pv) {
        List<String> names = new ArrayList<>();
        for (String s : m.getStr("names").split(",")) if (!s.trim().isEmpty()) names.add(s.trim());
        if (names.isEmpty()) {
            if (!pv) {
                Hud.hide(m);
                return;
            }
            names.add("Друг1 (пример)");
        }
        Set<String> online = new HashSet<>();
        if (mc.getNetworkHandler() != null) {
            for (PlayerListEntry e : mc.getNetworkHandler().getPlayerList()) {
                online.add(e.getProfile().getName().toLowerCase(Locale.ROOT));
            }
        }
        if (names.size() > 12) names = names.subList(0, 12);
        int w = 120;
        Hud.panel(c, m, w, names.size() * 14 + 10);
        for (int i = 0; i < names.size(); i++) {
            int y = m.y + 6 + i * 14;
            boolean on = online.contains(names.get(i).toLowerCase(Locale.ROOT));
            Ui.circle(c, m.x + 10, y + 5, 3, on ? 0xFF4ADE80 : 0xFF6B7280);
            Ui.text(c, mc.textRenderer, Ui.trim(mc.textRenderer, names.get(i), w - 26), m.x + 18, y + 1,
                    on ? 0xFFF2F2F7 : 0xFF9A9AB0, true);
        }
    }

    // ---------------- Скорборд и таймеры ----------------
    public static void sbTick(MinecraftClient mc) {
        ClientWorld w = mc.world;
        if (w == null) {
            held = null;
            return;
        }
        Scoreboard sb = w.getScoreboard();
        ScoreboardObjective cur = sb.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
        if (MoXVisual.on("hudscoreboard")) {
            if (cur != null) {
                held = cur;
                sb.setObjectiveSlot(ScoreboardDisplaySlot.SIDEBAR, null);
            }
        } else if (held != null) {
            if (cur == null) sb.setObjectiveSlot(ScoreboardDisplaySlot.SIDEBAR, held);
            held = null;
        }
    }

    private static ScoreboardObjective objective(MinecraftClient mc) {
        if (held != null) return held;
        if (mc.world == null) return null;
        return mc.world.getScoreboard().getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
    }

    private static List<Text> lines(MinecraftClient mc, ScoreboardObjective o, List<Integer> values) {
        Scoreboard sb = mc.world.getScoreboard();
        List<ScoreboardEntry> es = new ArrayList<>(sb.getScoreboardEntries(o));
        es.removeIf(ScoreboardEntry::hidden);
        es.sort((a, b) -> Integer.compare(b.value(), a.value()));
        if (es.size() > 15) es = es.subList(0, 15);
        List<Text> out = new ArrayList<>();
        for (ScoreboardEntry e : es) {
            Text base = e.display() != null ? e.display() : Text.literal(e.owner());
            out.add(Team.decorateName(sb.getScoreHolderTeam(e.owner()), base));
            values.add(e.value());
        }
        return out;
    }

    public static void scoreboard(DrawContext c, MinecraftClient mc, Module m, boolean pv) {
        ScoreboardObjective o = objective(mc);
        if (o == null) {
            if (!pv) {
                Hud.hide(m);
                return;
            }
            Hud.panel(c, m, 130, 28);
            Ui.text(c, mc.textRenderer, "Скорборд сервера", m.x + 8, m.y + 10, 0xFF9A9AB0, true);
            return;
        }
        List<Integer> vals = new ArrayList<>();
        List<Text> ls = lines(mc, o, vals);
        int w = Ui.w(mc.textRenderer, o.getDisplayName()) + 16;
        for (int i = 0; i < ls.size(); i++) {
            w = Math.max(w, Ui.w(mc.textRenderer, ls.get(i)) + Ui.w(mc.textRenderer, String.valueOf(vals.get(i))) + 26);
        }
        Hud.panel(c, m, w, ls.size() * 10 + 22);
        Ui.text(c, mc.textRenderer, o.getDisplayName(), m.x + (w - Ui.w(mc.textRenderer, o.getDisplayName())) / 2, m.y + 6, 0xFFFFFFFF, true);
        for (int i = 0; i < ls.size(); i++) {
            int y = m.y + 18 + i * 10;
            Ui.text(c, mc.textRenderer, ls.get(i), m.x + 7, y, 0xFFFFFFFF, true);
            String v = String.valueOf(vals.get(i));
            Ui.text(c, mc.textRenderer, v, m.x + w - 7 - Ui.w(mc.textRenderer, v), y, 0xFFFF5555, true);
        }
    }

    /** Ищет в строках скорборда таймеры вида 05:30 и показывает их отдельной панелью. */
    public static void events(DrawContext c, MinecraftClient mc, Module m, boolean pv) {
        List<String> out = new ArrayList<>();
        ScoreboardObjective o = objective(mc);
        if (o != null && mc.world != null) {
            for (Text t : lines(mc, o, new ArrayList<>())) {
                String s = t.getString().trim();
                if (TIMER.matcher(s).find()) out.add(s);
            }
        }
        if (out.isEmpty()) {
            if (!pv) {
                Hud.hide(m);
                return;
            }
            out.add("Ивент: 05:00 (пример)");
        }
        int w = 90;
        for (String s : out) w = Math.max(w, Ui.w(mc.textRenderer, s) + 16);
        Hud.panel(c, m, w, out.size() * 12 + 10);
        for (int i = 0; i < out.size(); i++) {
            Ui.text(c, mc.textRenderer, out.get(i), m.x + 8, m.y + 6 + i * 12, 0xFFFFC83D, true);
        }
    }

    // ---------------- GPS-стрелка ----------------
    public static void gps(DrawContext c, MinecraftClient mc, Module m) {
        double tx = m.getInt("x"), tz = m.getInt("z");
        double dx = tx - mc.player.getX(), dz = tz - mc.player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
        double rel = Math.toRadians(targetYaw - mc.player.getYaw());
        int w = 118, h = 52;
        Hud.panel(c, m, w, h);
        int cx = m.x + 27, cy = m.y + 26;
        int col = m.color();
        double s = Math.sin(rel), co = Math.cos(rel);
        int tipX = (int) (cx + s * 16), tipY = (int) (cy - co * 16);
        int tailX = (int) (cx - s * 11), tailY = (int) (cy + co * 11);
        Ui.line(c, tailX, tailY, tipX, tipY, 2, col);
        for (int sign = -1; sign <= 1; sign += 2) {
            double a = rel + sign * 2.55;
            Ui.line(c, tipX, tipY, (int) (tipX + Math.sin(a) * 9), (int) (tipY - Math.cos(a) * 9), 2, col);
        }
        Ui.text(c, mc.textRenderer, "GPS", m.x + 52, m.y + 8, col, true);
        Ui.text(c, mc.textRenderer, (int) dist + " м", m.x + 52, m.y + 20, 0xFFF2F2F7, true);
        Ui.text(c, mc.textRenderer, (int) tx + ", " + (int) tz, m.x + 52, m.y + 32, 0xFF9A9AB0, true);
    }

    // ---------------- TargetESP ----------------
    private static void corners(DrawContext c, int x1, int y1, int x2, int y2, int len, int col) {
        c.fill(x1, y1, x1 + len, y1 + 2, col);
        c.fill(x1, y1, x1 + 2, y1 + len, col);
        c.fill(x2 - len, y1, x2, y1 + 2, col);
        c.fill(x2 - 2, y1, x2, y1 + len, col);
        c.fill(x1, y2 - 2, x1 + len, y2, col);
        c.fill(x1, y2 - len, x1 + 2, y2, col);
        c.fill(x2 - len, y2 - 2, x2, y2, col);
        c.fill(x2 - 2, y2 - len, x2, y2, col);
    }

    public static void targetEsp(DrawContext c, MinecraftClient mc) {
        if (!Proj.ready) return;
        LivingEntity t = Hud.target(mc, false);
        if (t == null || t == mc.player) return;
        double f = Math.min(1.0, (System.nanoTime() - MoXVisual.lastTickNs) / 50_000_000.0);
        double ox = t.prevX + (t.getX() - t.prevX) * f - t.getX();
        double oy = t.prevY + (t.getY() - t.prevY) * f - t.getY();
        double oz = t.prevZ + (t.getZ() - t.prevZ) * f - t.getZ();
        Box b = t.getBoundingBox();
        double[] xs = {b.minX + ox, b.maxX + ox}, ys = {b.minY + oy, b.maxY + oy}, zs = {b.minZ + oz, b.maxZ + oz};
        double minX = 1e9, minY = 1e9, maxX = -1e9, maxY = -1e9;
        for (double x : xs) {
            for (double y : ys) {
                for (double z : zs) {
                    double[] s = Proj.to(x, y, z);
                    if (s == null) return;
                    minX = Math.min(minX, s[0]);
                    maxX = Math.max(maxX, s[0]);
                    minY = Math.min(minY, s[1]);
                    maxY = Math.max(maxY, s[1]);
                }
            }
        }
        int x1 = (int) minX - 2, y1 = (int) minY - 2, x2 = (int) maxX + 2, y2 = (int) maxY + 2;
        int len = Math.max(4, Math.min(14, (x2 - x1) / 3));
        int col = isFriend(t.getName().getString()) ? 0xFF4ADE80 : MoXVisual.accent();
        corners(c, x1, y1, x2, y2, len, Ui.alpha(col, Hud.targetAlpha()));
    }
}
