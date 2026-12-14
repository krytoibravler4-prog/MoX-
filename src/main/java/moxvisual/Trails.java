package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

public final class Trails {
    private Trails() {}

    private static final class Pt {
        Vec3d pos;
        long t;
        int color;
    }

    private static final List<Pt> PTS = new ArrayList<>();
    private static long lastAdd = 0;

    private static Vec3d dir(double yawDeg, double pitchDeg) {
        double y = Math.toRadians(yawDeg), p = Math.toRadians(pitchDeg);
        return new Vec3d(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
    }

    public static void render(DrawContext c, MinecraftClient mc) {
        if (!MoXVisual.on("weapontrail")) {
            PTS.clear();
            return;
        }
        ClientPlayerEntity p = mc.player;
        long now = System.currentTimeMillis();
        if (p != null && Proj.ready && p.handSwinging && !p.getMainHandStack().isEmpty() && now - lastAdd >= 8) {
            lastAdd = now;
            float prog = p.getHandSwingProgress(1.0f);
            double yaw = p.getYaw() + (55.0 - 110.0 * prog);
            double pitch = p.getPitch() + (20.0 - 45.0 * prog);
            Pt q = new Pt();
            q.pos = p.getEyePos().add(dir(yaw, pitch).multiply(2.3)).add(0, -0.35, 0);
            q.t = now;
            q.color = Combat.critNow(p) ? 0xFFFF3B3B : 0xFFFFC83D;
            PTS.add(q);
        }
        PTS.removeIf(q -> now - q.t > 500);
        if (!Proj.ready) return;
        for (int i = 1; i < PTS.size(); i++) {
            Pt a = PTS.get(i - 1), b = PTS.get(i);
            if (b.t - a.t > 120) continue;
            double[] s1 = Proj.to(a.pos), s2 = Proj.to(b.pos);
            if (s1 == null || s2 == null) continue;
            float al = 1f - (now - b.t) / 500f;
            Ui.line(c, (int) s1[0], (int) s1[1], (int) s2[0], (int) s2[1], 2, Ui.alpha(b.color, al));
        }
    }
}
