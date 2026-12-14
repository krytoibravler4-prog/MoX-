package moxvisual;

public final class Theme {
    public final String name;
    public final int bg, side, row, hover, text, muted, off, radius;
    public final float glow;

    private Theme(String name, int bg, int side, int row, int hover, int text, int muted, int off, int radius, float glow) {
        this.name = name;
        this.bg = bg;
        this.side = side;
        this.row = row;
        this.hover = hover;
        this.text = text;
        this.muted = muted;
        this.off = off;
        this.radius = radius;
        this.glow = glow;
    }

    public static final Theme[] ALL = {
            new Theme("Современная", 0xF2151521, 0xFF0F0F18, 0xFF1C1C2A, 0xFF26263A, 0xFFF4F4FA, 0xFF8D8DA6, 0xFF34344A, 9, 0.35f),
            new Theme("Мрачная", 0xF2121212, 0xFF0A0A0A, 0xFF1A1A1A, 0xFF242424, 0xFFD8D4CC, 0xFF77736B, 0xFF303030, 3, 0.0f)
    };

    public static Theme cur() {
        return ALL[Math.max(0, Math.min(ALL.length - 1, MoXVisual.themeIndex))];
    }
}
