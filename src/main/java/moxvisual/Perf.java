package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.SimpleOption;

public final class Perf {
    private Perf() {}

    private static boolean active = false;
    private static Object prevParticles;
    private static CloudRenderMode prevClouds;
    private static double prevEntityDist;
    private static long lastGc = 0;

    @SuppressWarnings("rawtypes")
    private static Object getParticles(MinecraftClient mc) {
        SimpleOption opt = mc.options.getParticles();
        return opt.getValue();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void setParticles(MinecraftClient mc, Object value) {
        SimpleOption opt = mc.options.getParticles();
        opt.setValue(value);
    }

    /** Ищет значение DECREASED у enum-а частиц, не называя сам тип. */
    private static Object decreased(Object cur) {
        if (cur instanceof Enum<?> e) {
            for (Object v : e.getDeclaringClass().getEnumConstants()) {
                if (((Enum<?>) v).name().equals("DECREASED")) return v;
            }
        }
        return cur;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.options == null) return;
        boolean want = MoXVisual.on("fpsboost");
        if (want && !active) {
            prevParticles = getParticles(mc);
            prevClouds = mc.options.getCloudRenderMode().getValue();
            prevEntityDist = mc.options.getEntityDistanceScaling().getValue();
            setParticles(mc, decreased(prevParticles));
            mc.options.getCloudRenderMode().setValue(CloudRenderMode.OFF);
            mc.options.getEntityDistanceScaling().setValue(0.6);
            active = true;
        } else if (!want && active) {
            if (prevParticles != null) setParticles(mc, prevParticles);
            if (prevClouds != null) mc.options.getCloudRenderMode().setValue(prevClouds);
            mc.options.getEntityDistanceScaling().setValue(prevEntityDist);
            active = false;
        }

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
