package moxvisual;

import java.util.ArrayList;
import java.util.List;

public class Module {
    public final String id, name, desc, category;
    public final boolean draggable;
    public boolean enabled;
    public float anim;
    public int x, y;
    public boolean placed;
    public int colorIdx = -1;
    public int bx, by, bw, bh;
    public final List<Setting> settings = new ArrayList<>();
    public final List<String[]> extras = new ArrayList<>();

    public Module(String id, String name, String desc, String category, boolean draggable, boolean enabled) {
        this.id = id;
        this.name = name;
        this.desc = desc;
        this.category = category;
        this.draggable = draggable;
        this.enabled = enabled;
        this.anim = enabled ? 1f : 0f;
    }

    /** Дополнительный бинд (например, "поставить метку"), показывается в окне функции. */
    public Module extra(String actionId, String name) {
        extras.add(new String[]{actionId, name});
        return this;
    }

    public Module bool(String sid, String sname, boolean def) {
        settings.add(Setting.bool(sid, sname, def));
        return this;
    }

    public Module choice(String sid, String sname, String[] options, int def) {
        settings.add(Setting.choice(sid, sname, options, def));
        return this;
    }

    public Module integer(String sid, String sname, int def, int min, int max, int step) {
        settings.add(Setting.integer(sid, sname, def, min, max, step));
        return this;
    }

    public Module text(String sid, String sname, String def, boolean numeric) {
        settings.add(Setting.text(sid, sname, def, numeric));
        return this;
    }

    private Setting find(String sid) {
        for (Setting s : settings) if (s.id.equals(sid)) return s;
        return null;
    }

    public boolean getBool(String sid) {
        Setting s = find(sid);
        return s != null && s.b;
    }

    public int getInt(String sid) {
        Setting s = find(sid);
        if (s == null) return 0;
        if (s.type == Setting.Type.TEXT) {
            try {
                return Integer.parseInt(s.s.trim());
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return s.i;
    }

    public String getStr(String sid) {
        Setting s = find(sid);
        return s == null ? "" : s.s;
    }

    public void setStr(String sid, String v) {
        Setting s = find(sid);
        if (s != null) s.s = v;
    }

    public int color() {
        if (colorIdx >= 0 && colorIdx < MoXVisual.PALETTE.length) return MoXVisual.PALETTE[colorIdx];
        return MoXVisual.accent();
    }
}
