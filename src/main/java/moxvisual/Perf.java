package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** FPS Boost: набор настроек графики, которые включаются и возвращаются обратно. Плюс автоочистка памяти. */
public final class Perf {
    private Perf() {}

    private static final Map<String, Object> SAVED = new HashMap<>();
    private static long lastGc = 0;

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void opt(String key, SimpleOption o, boolean want, Object value) {
        if (want && !SAVED.containsKey(key)) {
            SAVED.put(key, o.getValue());
            o.setValue(value);
        } else if (want) {
            if (!Objects.equals(o.getValue(), value)) o.setValue(value);
        } else if (SAVED.containsKey(key)) {
            o.setValue(SAVED.remove(key));
        }
    }

    private static Object enumVal(Object cur, String name) {
        if (cur instanceof Enum<?> e) {
            for (Object v : e.getDeclaringClass().getEnumConstants()) {
                if (((Enum<?>) v).name().equals(name)) return v;
            }
        }
        return cur;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.options == null) return;
        GameOptions o = mc.options;
        Module m = MoXVisual.get("fpsboost");
        boolean on = m != null && m.enabled;

        opt("particles", o.getParticles(), on && m.getBool("particles"), enumVal(o.getParticles().getValue(), "MINIMAL"));
        opt("clouds", o.getCloudRenderMode(), on && m.getBool("clouds"), enumVal(o.getCloudRenderMode().getValue(), "OFF"));
        opt("graphics", o.getGraphicsMode(), on && m.getBool("graphics"), enumVal(o.getGraphicsMode().getValue(), "FAST"));
        opt("shadows", o.getEntityShadows(), on && m.getBool("shadows"), Boolean.FALSE);
        opt("ao", o.getAo(), on && m.getBool("ao"), Boolean.FALSE);
        opt("blend", o.getBiomeBlendRadius(), on && m.getBool("blend"), 0);
        opt("mipmap", o.getMipmapLevels(), on && m.getBool("mipmap"), 0);
        opt("vsync", o.getEnableVsync(), on && m.getBool("vsync"), Boolean.FALSE);
        opt("maxfps", o.getMaxFps(), on && m.getBool("maxfps"), 260);
        opt("entdist", o.getEntityDistanceScaling(), on && m.getBool("entity"), m != null ? m.getInt("entdist") / 100.0 : 1.0);
        opt("viewdist", o.getViewDistance(), on && m.getBool("view"), m != null ? m.getInt("viewdist") : 12);
        opt("simdist", o.getSimulationDistance(), on && m.getBool("sim"), m != null ? m.getInt("simdist") : 12);

        if (MoXVisual.on("memclean")) {
            Runtime rt = Runtime.getRuntime();
            long used = rt.totalMemory() - rt.freeMemory();
            long now = System.currentTimeMillis();
            if (used > rt.maxMemory() * 0.9 && now - lastGc > 30_000) {
                lastGc = now;
                System.gc();
            }
        }
    }
}
