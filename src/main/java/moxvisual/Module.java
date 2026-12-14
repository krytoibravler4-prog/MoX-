package moxvisual;

public class Module {
    public final String id, name, desc, category;
    public final boolean draggable;
    public boolean enabled;
    public float anim;
    public int x, y;
    public boolean placed;
    public int colorIdx = -1;
    public int bx, by, bw, bh;

    public Module(String id, String name, String desc, String category, boolean draggable, boolean enabled) {
        this.id = id;
        this.name = name;
        this.desc = desc;
        this.category = category;
        this.draggable = draggable;
        this.enabled = enabled;
        this.anim = enabled ? 1f : 0f;
    }

    public int color() {
        if (colorIdx >= 0 && colorIdx < MoXVisual.PALETTE.length) return MoXVisual.PALETTE[colorIdx];
        return MoXVisual.accent();
    }
}
