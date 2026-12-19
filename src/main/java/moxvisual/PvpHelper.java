package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import moxvisual.mixin.ParticleManagerAccessor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** PvpHelper: без огня на экране, без тряски, без частиц, красивый след эндер-жемчуга. */
public final class PvpHelper {
    private PvpHelper() {}

    public static final String[] COLORS = {"Жёлтый", "Синий", "Красный", "Чёрный", "Белый", "Радужный", "Розовый", "Голубой"};
    private static final int[] RGB = {0xFFD400, 0x2F6BFF, 0xFF2D2D, 0x101010, 0xFFFFFF, -1, 0xFF5CC8, 0x38D0FF};

    private static final Map<Integer, List<double[]>> TRAILS = new HashMap<>();

    public static void tick(MinecraftClient mc) {
        Module m = MoXVisual.get("pvphelper");
        if (mc.player == null || mc.world == null || m == null || !m.enabled) {
            TRAILS.clear();
            return;
        }
        if (m.getBool("nofire") && mc.player.isOnFire()) mc.player.setOnFire(false);
        if (m.getBool("noshake")) mc.player.hurtTime = 0;
        if (m.getBool("noparticles")) ((ParticleManagerAccessor) mc.particleManager).moxvisual$clearParticles();

        long now = System.currentTimeMillis();
        long life = m.getInt("pearltime") * 50L;
        if (m.getBool("pearl")) {
            for (Entity e : mc.world.getEntities()) {
                if (e instanceof EnderPearlEntity) {
                    List<double[]> tr = TRAILS.computeIfAbsent(e.getId(), k -> new ArrayList<>());
                    tr.add(new double[]{e.getX(), e.getY() + e.getHeight() / 2.0, e.getZ(), now});
                }
            }
        }
        Iterator<Map.Entry<Integer, List<double[]>>> it = TRAILS.entrySet().iterator();
        while (it.hasNext()) {
            List<double[]> tr = it.next().getValue();
            tr.removeIf(p -> now - (long) p[3] > life);
            if (tr.isEmpty()) it.remove();
        }
    }

    public static void render(DrawContext c, MinecraftClient mc) {
        Module m = MoXVisual.get("pvphelper");
        if (m == null || !m.enabled || !m.getBool("pearl") || TRAILS.isEmpty() || !Proj.ready) return;
        long now = System.currentTimeMillis();
        double life = Math.max(1, m.getInt("pearltime") * 50.0);
        int w = m.getInt("pearlwidth");
        int rgb = RGB[Math.max(0, Math.min(RGB.length - 1, m.getInt("pearlcolor")))];
        for (List<double[]> tr : TRAILS.values()) {
            for (int i = 1; i < tr.size(); i++) {
                double[] a = tr.get(i - 1), b = tr.get(i);
                double age = (now - b[3]) / life;
                float al = (float) Math.max(0, 1 - age);
                if (al <= 0.02f) continue;
                int col = rgb < 0 ? ParticleStyle.hsv((float) (i * 0.035 + now / 800.0)) & 0xFFFFFF : rgb;
                int th = Math.max(1, (int) Math.round(w * (1 - age * 0.55)));
                Fx3d.line(c, a[0], a[1], a[2], b[0], b[1], b[2], th + 3, col == 0x101010 ? 0x808080 : col, al * 0.22f);
                Fx3d.line(c, a[0], a[1], a[2], b[0], b[1], b[2], th, col, al * 0.95f);
            }
        }
    }
}
