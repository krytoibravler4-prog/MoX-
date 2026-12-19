package moxvisual;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class Combat {
    private Combat() {}

    private static final int GOLD = 0xFFFFC83D;
    private static final int RED = 0xFFFF3B3B;
    private static final int GREEN = 0xFF4ADE80;

    private static final class Pop {
        String text;
        int color;
        long t0;
        int ox;
    }

    public static final class Kill {
        public String name;
        public long t0;
    }

    private static final Map<Integer, Float> HP = new HashMap<>();
    private static final Map<Integer, String> NAMES = new HashMap<>();
    private static final Set<Integer> KILLED = new HashSet<>();
    private static final List<Pop> POPS = new ArrayList<>();
    public static final List<Kill> KILLS = new ArrayList<>();

    private static int lastAttackId = -1;
    private static long lastAttackTime = 0;
    private static boolean lastCrit = false;
    private static long critTime = -100000L;
    private static boolean lowNotified = false;

    private static int combo = 0;
    private static long lastHit = 0;

    public static int combo() {
        return combo;
    }

    public static long comboAge() {
        return System.currentTimeMillis() - lastHit;
    }

    public static boolean critNow(ClientPlayerEntity p) {
        return p.fallDistance > 0 && !p.isOnGround() && !p.isClimbing() && !p.isTouchingWater()
                && !p.hasStatusEffect(StatusEffects.BLINDNESS) && !p.hasVehicle() && !p.isSprinting();
    }

    public static void init() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (player == mc.player && entity instanceof LivingEntity le) {
                Vec3d at = hit != null ? hit.getPos() : new Vec3d(le.getX(), le.getBodyY(0.5), le.getZ());
                onAttack(mc, le, at);
            }
            return ActionResult.PASS;
        });
        AttackBlockCallback.EVENT.register((player, world, hand, pos, dir) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (player == mc.player && MoXVisual.on("hitparticles")) {
                Particles.spawn(Vec3d.ofCenter(pos), ParticleStyle.ALL[2]);
            }
            return ActionResult.PASS;
        });
    }

    private static void onAttack(MinecraftClient mc, LivingEntity le, Vec3d at) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) return;
        boolean crit = critNow(p) && p.getAttackCooldownProgress(0.5f) > 0.9f;
        long now = System.currentTimeMillis();
        lastAttackId = le.getId();
        lastAttackTime = now;
        lastCrit = crit;

        combo = (now - lastHit < 2200) ? combo + 1 : 1;
        lastHit = now;

        if (MoXVisual.on("hitparticles")) {
            Particles.spawn(at, ParticleStyle.ALL[crit ? 1 : 0]);
        }
        if (crit && MoXVisual.on("critfx")) {
            critTime = now;
            addPop("КРИТ!", RED, -34);
        }
    }

    private static void addPop(String text, int color, int ox) {
        Pop p = new Pop();
        p.text = text;
        p.color = color;
        p.t0 = System.currentTimeMillis();
        p.ox = ox;
        POPS.add(p);
        if (POPS.size() > 12) POPS.remove(0);
    }

    private static String fmt(float v) {
        String s = String.format(Locale.ROOT, "%.1f", v);
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }

    public static void tick(MinecraftClient mc) {
        ClientWorld w = mc.world;
        ClientPlayerEntity p = mc.player;
        if (w == null || p == null) {
            HP.clear();
            NAMES.clear();
            KILLED.clear();
            POPS.clear();
            return;
        }
        boolean dmgOn = MoXVisual.on("damagenumbers");
        long now = System.currentTimeMillis();
        Set<Integer> seen = new HashSet<>();
        for (Entity e : w.getEntities()) {
            if (!(e instanceof LivingEntity le)) continue;
            if (le.squaredDistanceTo(p) > 1024) continue;
            int id = le.getId();
            seen.add(id);
            if (!NAMES.containsKey(id)) NAMES.put(id, le.getName().getString());
            float hp = le.getHealth();
            Float prev = HP.put(id, hp);
            if (prev == null) continue;
            float diff = prev - hp;
            if (e == p) {
                if (dmgOn && diff < -0.4f) addPop("+" + fmt(-diff), GREEN, 22);
            } else {
                if (dmgOn && diff > 0.05f && id == lastAttackId && now - lastAttackTime < 1200) {
                    addPop("-" + fmt(diff), lastCrit ? RED : GOLD, (int) (Math.random() * 30) - 5);
                }
                if (hp <= 0f && prev > 0f && id == lastAttackId && now - lastAttackTime < 4000 && KILLED.add(id)) {
                    Kill k = new Kill();
                    k.name = NAMES.get(id);
                    k.t0 = now;
                    KILLS.add(k);
                    if (KILLS.size() > 8) KILLS.remove(0);
                    Module ke = MoXVisual.get("killeffect");
                    if (ke != null && ke.enabled && (!ke.getBool("players") || le instanceof net.minecraft.entity.player.PlayerEntity)) {
                        KillFx.start(le.getX(), le.getY(), le.getZ(), ke.getInt("mode"), ke.getInt("power"));
                    }
                }
            }
        }
        HP.keySet().retainAll(seen);
        NAMES.keySet().retainAll(seen);
        KILLED.retainAll(seen);

        if (p.getHealth() <= 6f && !lowNotified) {
            lowNotified = true;
            Island.push("Здоровье", "Мало HP!");
        } else if (p.getHealth() > 8f) {
            lowNotified = false;
        }
    }

    private static void bands(DrawContext ctx, int sw, int sh, int color, float strength, int layers) {
        for (int i = 0; i < layers; i++) {
            int col = Ui.alpha(color, strength * (1f - i / (float) layers));
            ctx.fill(0, i * 3, sw, i * 3 + 3, col);
            ctx.fill(0, sh - i * 3 - 3, sw, sh - i * 3, col);
            ctx.fill(i * 3, 0, i * 3 + 3, sh, col);
            ctx.fill(sw - i * 3 - 3, 0, sw - i * 3, sh, col);
        }
    }

    /** Красная вспышка при крите и пульсация при низком здоровье. */
    public static void renderFx(DrawContext ctx, int sw, int sh) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        if (MoXVisual.on("critfx")) {
            long age = now - critTime;
            if (age >= 0 && age <= 420) bands(ctx, sw, sh, 0xFFE02020, 0.55f * (1f - age / 420f), 10);
        }
        if (MoXVisual.on("lowhp") && mc.player != null) {
            float ratio = mc.player.getHealth() / Math.max(1f, mc.player.getMaxHealth());
            if (ratio <= 0.3f && mc.player.isAlive()) {
                float speed = 0.004f + (0.3f - ratio) * 0.012f;
                float pulse = (float) (Math.sin(now * speed) + 1.0) / 2f;
                bands(ctx, sw, sh, 0xFFD01010, 0.18f + 0.40f * pulse, 14);
            }
        }
    }

    public static void renderPops(DrawContext ctx, MinecraftClient mc, boolean preview) {
        Module m = MoXVisual.get("damagenumbers");
        if (m == null || !m.enabled) return;
        long now = System.currentTimeMillis();
        boolean any = false;
        Iterator<Pop> it = POPS.iterator();
        while (it.hasNext()) {
            Pop p = it.next();
            long age = now - p.t0;
            if (age > 1100) {
                it.remove();
                continue;
            }
            any = true;
            float a = age < 120 ? age / 120f : (age > 800 ? (1100 - age) / 300f : 1f);
            if (a < 0.08f) continue;
            int x = m.x + p.ox;
            int y = m.y - (int) (age / 1100f * 28f);
            Ui.text(ctx, mc.textRenderer, p.text, x, y, Ui.alpha(p.color, a), true);
        }
        if (!any && preview) Ui.text(ctx, mc.textRenderer, "-4.5", m.x, m.y, GOLD, true);
        m.bx = m.x - 36;
        m.by = m.y - 8;
        m.bw = 80;
        m.bh = 20;
    }
}
