package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.TridentItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.List;

public final class Trajectory {
    private Trajectory() {}

    private static double[] params(ClientPlayerEntity p) {
        for (Hand h : Hand.values()) {
            ItemStack s = p.getStackInHand(h);
            Item it = s.getItem();
            if (it instanceof BowItem && p.isUsingItem() && p.getActiveHand() == h) {
                float pull = BowItem.getPullProgress(p.getItemUseTime());
                if (pull > 0.05f) return new double[]{pull * 3.0, 0.05};
            } else if (it instanceof CrossbowItem && CrossbowItem.isCharged(s)) {
                return new double[]{3.15, 0.05};
            } else if (it instanceof TridentItem && p.isUsingItem() && p.getActiveHand() == h) {
                return new double[]{2.5, 0.05};
            } else if (s.isOf(Items.ENDER_PEARL) || s.isOf(Items.SNOWBALL) || s.isOf(Items.EGG)) {
                return new double[]{1.5, 0.03};
            }
        }
        return null;
    }

    public static void render(DrawContext ctx, MinecraftClient mc) {
        if (!MoXVisual.on("trajectory") || !Proj.ready) return;
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) return;
        double[] pr = params(p);
        if (pr == null) return;

        double yawR = Math.toRadians(p.getYaw());
        double pitchR = Math.toRadians(p.getPitch());
        Vec3d dir = new Vec3d(-Math.sin(yawR) * Math.cos(pitchR), -Math.sin(pitchR), Math.cos(yawR) * Math.cos(pitchR));
        Vec3d pos = p.getEyePos().add(0, -0.1, 0);
        Vec3d vel = dir.multiply(pr[0]);

        List<Vec3d> pts = new ArrayList<>();
        pts.add(pos);
        boolean hitEnd = false;
        for (int i = 0; i < 160; i++) {
            Vec3d next = pos.add(vel);
            BlockHitResult r = mc.world.raycast(new RaycastContext(pos, next,
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
            boolean hit = r.getType() != HitResult.Type.MISS;
            if (hit) next = r.getPos();
            pts.add(next);
            if (hit) {
                hitEnd = true;
                break;
            }
            pos = next;
            vel = vel.multiply(0.99).add(0, -pr[1], 0);
        }

        int col = MoXVisual.accent();
        // пунктир: 2 отрезка рисуем, 2 пропускаем
        for (int i = 1; i < pts.size(); i++) {
            if ((i / 2) % 2 == 1) continue;
            double[] s1 = Proj.to(pts.get(i - 1)), s2 = Proj.to(pts.get(i));
            if (s1 == null || s2 == null) continue;
            float a = 1f - (i / (float) Math.max(1, pts.size())) * 0.6f;
            Ui.line(ctx, (int) s1[0], (int) s1[1], (int) s2[0], (int) s2[1], 1, Ui.alpha(col, a));
        }
        if (hitEnd) {
            double[] s = Proj.to(pts.get(pts.size() - 1));
            if (s != null) {
                Ui.circle(ctx, (int) s[0], (int) s[1], 4, Ui.alpha(0xFFFFFFFF, 0.9f));
                Ui.circle(ctx, (int) s[0], (int) s[1], 2, col);
            }
        }
    }
}
