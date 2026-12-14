package moxvisual;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
    private Config() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("moxvisual.properties");
    }

    private static int num(String s, int min, int max, int def) {
        if (s == null) return def;
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(s.trim())));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static void load() {
        Properties p = new Properties();
        try (var in = Files.newInputStream(file())) {
            p.load(in);
        } catch (IOException e) {
            return;
        }
        MoXVisual.accentIndex = num(p.getProperty("accent"), 0, MoXVisual.PALETTE.length - 1, 0);
        MoXVisual.themeIndex = num(p.getProperty("theme"), 0, Theme.ALL.length - 1, 0);
        for (Module m : MoXVisual.MODULES) {
            m.enabled = Boolean.parseBoolean(p.getProperty("module." + m.id, String.valueOf(m.enabled)));
            m.anim = m.enabled ? 1f : 0f;
            m.colorIdx = num(p.getProperty("color." + m.id), -1, MoXVisual.PALETTE.length - 1, -1);
            String pos = p.getProperty("pos." + m.id);
            if (pos != null) {
                String[] s = pos.split(",");
                if (s.length == 2) {
                    try {
                        m.x = Integer.parseInt(s[0].trim());
                        m.y = Integer.parseInt(s[1].trim());
                        m.placed = true;
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        for (Binds.Action a : Binds.ACTIONS) {
            a.key = num(p.getProperty("bind." + a.id), -1, 400, a.key);
        }
        for (int i = 0; i < ParticleStyle.ALL.length; i++) {
            ParticleStyle s = ParticleStyle.ALL[i];
            String k = "ps." + i + ".";
            s.color = num(p.getProperty(k + "color"), 0, ParticleStyle.COLORS.length, s.color);
            s.size = num(p.getProperty(k + "size"), 1, 10, s.size);
            s.life = num(p.getProperty(k + "life"), 4, 60, s.life);
            s.count = num(p.getProperty(k + "count"), 2, 40, s.count);
            s.speed = num(p.getProperty(k + "speed"), 1, 10, s.speed);
            s.gravity = num(p.getProperty(k + "gravity"), -5, 10, s.gravity);
            s.shape = num(p.getProperty(k + "shape"), 0, 2, s.shape);
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("accent", String.valueOf(MoXVisual.accentIndex));
        p.setProperty("theme", String.valueOf(MoXVisual.themeIndex));
        for (Module m : MoXVisual.MODULES) {
            p.setProperty("module." + m.id, String.valueOf(m.enabled));
            p.setProperty("color." + m.id, String.valueOf(m.colorIdx));
            if (m.placed) p.setProperty("pos." + m.id, m.x + "," + m.y);
        }
        for (Binds.Action a : Binds.ACTIONS) p.setProperty("bind." + a.id, String.valueOf(a.key));
        for (int i = 0; i < ParticleStyle.ALL.length; i++) {
            ParticleStyle s = ParticleStyle.ALL[i];
            String k = "ps." + i + ".";
            p.setProperty(k + "color", String.valueOf(s.color));
            p.setProperty(k + "size", String.valueOf(s.size));
            p.setProperty(k + "life", String.valueOf(s.life));
            p.setProperty(k + "count", String.valueOf(s.count));
            p.setProperty(k + "speed", String.valueOf(s.speed));
            p.setProperty(k + "gravity", String.valueOf(s.gravity));
            p.setProperty(k + "shape", String.valueOf(s.shape));
        }
        try (var out = Files.newOutputStream(file())) {
            p.store(out, "MoX Visual");
        } catch (IOException ignored) {}
    }
}
