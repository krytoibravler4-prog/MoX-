package moxvisual;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

public final class Config {
    private Config() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("moxvisual.properties");
    }

    private static Path profDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("moxvisual").resolve("configs");
    }

    private static int num(String s, int min, int max, int def) {
        if (s == null) return def;
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(s.trim())));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    // ---------- сбор и применение ----------
    public static Properties collect() {
        Properties p = new Properties();
        p.setProperty("accent", String.valueOf(MoXVisual.accentIndex));
        p.setProperty("theme", String.valueOf(MoXVisual.themeIndex));
        p.setProperty("ui.font", String.valueOf(Ui.fontIdx));
        p.setProperty("ui.decor", String.valueOf(Decor.idx));
        for (Module m : MoXVisual.MODULES) {
            p.setProperty("module." + m.id, String.valueOf(m.enabled));
            p.setProperty("color." + m.id, String.valueOf(m.colorIdx));
            if (m.placed) p.setProperty("pos." + m.id, m.x + "," + m.y);
            for (Setting st : m.settings) {
                String v = st.type == Setting.Type.BOOL ? String.valueOf(st.b)
                        : (st.type == Setting.Type.INT || st.type == Setting.Type.CHOICE ? String.valueOf(st.i) : st.s);
                p.setProperty("set." + m.id + "." + st.id, v);
            }
        }
        for (int h = 0; h < 2; h++) {
            for (int i = 0; i < 7; i++) p.setProperty("hand." + h + "." + i, String.valueOf(HandCfg.V[h][i]));
        }
        p.setProperty("sky.mode", String.valueOf(SkyCfg.mode));
        p.setProperty("sky.top", String.valueOf(SkyCfg.top));
        p.setProperty("sky.hor", String.valueOf(SkyCfg.hor));
        p.setProperty("sky.pic", String.valueOf(SkyCfg.pic));
        p.setProperty("sky.bright", String.valueOf(SkyCfg.bright));
        p.setProperty("sky.speed", String.valueOf(SkyCfg.speed));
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
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < s.art.length; j++) {
                if (j > 0) sb.append(',');
                sb.append(Integer.toHexString(s.art[j]));
            }
            p.setProperty(k + "art", sb.toString());
        }
        return p;
    }

    public static void apply(Properties p) {
        MoXVisual.accentIndex = num(p.getProperty("accent"), 0, MoXVisual.PALETTE.length - 1, MoXVisual.accentIndex);
        MoXVisual.themeIndex = num(p.getProperty("theme"), 0, Theme.ALL.length - 1, MoXVisual.themeIndex);
        Ui.fontIdx = num(p.getProperty("ui.font"), 0, 3, Ui.fontIdx);
        Decor.idx = num(p.getProperty("ui.decor"), 0, Decor.NAMES.length - 1, Decor.idx);
        for (Module m : MoXVisual.MODULES) {
            m.enabled = Boolean.parseBoolean(p.getProperty("module." + m.id, String.valueOf(m.enabled)));
            m.anim = m.enabled ? 1f : 0f;
            m.colorIdx = num(p.getProperty("color." + m.id), -1, MoXVisual.PALETTE.length - 1, m.colorIdx);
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
            for (Setting st : m.settings) {
                String v = p.getProperty("set." + m.id + "." + st.id);
                if (v == null) continue;
                if (st.type == Setting.Type.BOOL) st.b = Boolean.parseBoolean(v);
                else if (st.type == Setting.Type.INT || st.type == Setting.Type.CHOICE) st.i = num(v, st.min, st.max, st.i);
                else st.s = v;
            }
        }
        for (int h = 0; h < 2; h++) {
            for (int i = 0; i < 7; i++) {
                HandCfg.V[h][i] = num(p.getProperty("hand." + h + "." + i), HandCfg.min(i), HandCfg.max(i), HandCfg.V[h][i]);
            }
        }
        SkyCfg.mode = num(p.getProperty("sky.mode"), 0, 1, SkyCfg.mode);
        SkyCfg.top = num(p.getProperty("sky.top"), 0, SkyCfg.COLORS.length - 1, SkyCfg.top);
        SkyCfg.hor = num(p.getProperty("sky.hor"), 0, SkyCfg.COLORS.length - 1, SkyCfg.hor);
        SkyCfg.pic = num(p.getProperty("sky.pic"), 0, 99, SkyCfg.pic);
        SkyCfg.bright = num(p.getProperty("sky.bright"), 20, 100, SkyCfg.bright);
        SkyCfg.speed = num(p.getProperty("sky.speed"), 0, 20, SkyCfg.speed);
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
            s.shape = num(p.getProperty(k + "shape"), 0, ParticleStyle.SHAPES.length - 1, s.shape);
            String art = p.getProperty(k + "art");
            if (art != null) {
                String[] parts = art.split(",");
                if (parts.length == s.art.length) {
                    for (int j = 0; j < parts.length; j++) {
                        try {
                            s.art[j] = (int) Long.parseLong(parts[j].trim(), 16);
                        } catch (NumberFormatException e) {
                            s.art[j] = 0;
                        }
                    }
                }
            }
        }
    }

    // ---------- основной файл ----------
    public static void load() {
        Properties p = new Properties();
        try (var in = Files.newInputStream(file())) {
            p.load(in);
        } catch (IOException e) {
            return;
        }
        apply(p);
    }

    public static void save() {
        try (var out = Files.newOutputStream(file())) {
            collect().store(out, "MoX Visual");
        } catch (IOException ignored) {}
    }

    // ---------- сохранённые конфиги ----------
    public static String clean(String name) {
        StringBuilder sb = new StringBuilder();
        for (char ch : name.trim().toCharArray()) {
            if (Character.isLetterOrDigit(ch) || ch == ' ' || ch == '-' || ch == '_') sb.append(ch);
        }
        String s = sb.toString().trim();
        return s.length() > 24 ? s.substring(0, 24).trim() : s;
    }

    public static List<String> profiles() {
        List<String> out = new ArrayList<>();
        try {
            Files.createDirectories(profDir());
            try (var ds = Files.newDirectoryStream(profDir(), "*.properties")) {
                for (Path p : ds) {
                    String n = p.getFileName().toString();
                    out.add(n.substring(0, n.length() - ".properties".length()));
                }
            }
        } catch (IOException ignored) {}
        Collections.sort(out, String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    public static boolean saveProfile(String name) {
        String n = clean(name);
        if (n.isEmpty()) return false;
        try {
            Files.createDirectories(profDir());
            try (var out = Files.newOutputStream(profDir().resolve(n + ".properties"))) {
                collect().store(out, "MoX Visual config: " + n);
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static boolean loadProfile(String name) {
        Properties p = new Properties();
        try (var in = Files.newInputStream(profDir().resolve(clean(name) + ".properties"))) {
            p.load(in);
        } catch (IOException e) {
            return false;
        }
        apply(p);
        save();
        return true;
    }

    public static boolean deleteProfile(String name) {
        try {
            return Files.deleteIfExists(profDir().resolve(clean(name) + ".properties"));
        } catch (IOException e) {
            return false;
        }
    }

    // ---------- обмен через буфер ----------
    public static String export() {
        try {
            StringWriter w = new StringWriter();
            collect().store(w, null);
            StringBuilder sb = new StringBuilder("#MoXVisual\n");
            for (String line : w.toString().split("\\R")) if (!line.startsWith("#") && !line.isEmpty()) sb.append(line).append('\n');
            return sb.toString();
        } catch (IOException e) {
            return "";
        }
    }

    public static boolean importText(String text) {
        if (text == null || !text.contains("accent=")) return false;
        try {
            Properties p = new Properties();
            p.load(new StringReader(text));
            apply(p);
            save();
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
