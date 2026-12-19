package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Marks {
    private Marks() {}

    private static final class Mark {
        Vec3d pos;
        String label;
        long t0;
    }

    private static final List<Mark> LIST = new ArrayList<>();
    private static int counter = 0;

    public static void place() {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) return;
        Mark m = new Mark();
        m.t0 = System.currentTimeMillis();
        Entity t = mc.targetedEntity;
        if (t != null) {
            m.pos = new Vec3d(t.getX(), t.getBodyY(1.0), t.getZ());
            m.label = t.getName().getString();
        } else {
            HitResult r = p.raycast(200.0, 1.0f, false);
            if (r == null || r.getType() == HitResult.Type.MISS) {
                Island.push("Метка", "цель не найдена");
                return;
            }
            m.pos = r.getPos();
            counter++;
            m.label = "Метка " + counter;
        }
        LIST.add(m);
        if (LIST.size() > 16) LIST.remove(0);
        Module g = MoXVisual.get("gps");
        if (g != null && g.getBool("follow")) {
            g.setStr("x", String.valueOf((int) m.pos.x));
            g.setStr("z", String.valueOf((int) m.pos.z));
            Config.save();
        }
        Island.push("Метка", "поставлена");
    }

    public static void clear() {
        LIST.clear();
        Island.push("Метки", "очищены");
    }

    public static void render(DrawContext c, MinecraftClient mc) {
        if (!MoXVisual.on("marks")) return;
        if (mc.player == null || !Proj.ready) return;
        long now = System.currentTimeMillis();
        LIST.removeIf(m -> now - m.t0 > 180_000L);
        int col = MoXVisual.accent();
        for (Mark m : LIST) {
            double[] s = Proj.to(m.pos);
            if (s == null) continue;
            int x = (int) s[0], y = (int) s[1];
            double dist = Math.sqrt(m.pos.squaredDistanceTo(mc.player.getEyePos()));
            Ui.circle(c, x, y, 5, Ui.alpha(0xFF000000, 0.6f));
            Ui.circle(c, x, y, 4, col);
            Ui.circle(c, x, y, 2, 0xFFFFFFFF);
            String t = m.label + "  " + String.format(Locale.ROOT, "%.0f м", dist);
            int w = Ui.w(mc.textRenderer, t) + 10;
            Ui.rrect(c, x - w / 2, y - 22, w, 13, 4, 0xB8101018);
            Ui.text(c, mc.textRenderer, t, x - w / 2 + 5, y - 19, 0xFFF2F2F7, true);
        }
    }
}
