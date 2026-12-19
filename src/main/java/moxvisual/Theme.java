package moxvisual;

public final class Theme {
    public final String name;
    public final int bg, side, row, hover, text, muted, off, radius, swatch;
    public final float glow;

    private Theme(String name, int bg, int side, int row, int hover, int text, int muted, int off, int radius, float glow, int swatch) {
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
        this.swatch = swatch;
    }

    private static Theme t(String name, int bg, int row, int hover, int off, int text, int muted, int swatch) {
        return new Theme(name, bg, bg | 0xFF000000, 0xFF000000 | row, 0xFF000000 | hover, 0xFF000000 | text, 0xFF000000 | muted, 0xFF000000 | off, 14, 0f, 0xFF000000 | swatch);
    }

    public static final Theme[] ALL = {
            new Theme("Современная", 0xF2151521, 0xFF0F0F18, 0xFF1C1C2A, 0xFF26263A, 0xFFF4F4FA, 0xFF8D8DA6, 0xFF34344A, 9, 0.35f, 0xFF4B3B8F),
            new Theme("Мрачная", 0xF2121212, 0xFF0A0A0A, 0xFF1A1A1A, 0xFF242424, 0xFFD8D4CC, 0xFF77736B, 0xFF303030, 3, 0.0f, 0xFF3A3834),
            t("Чёрный", 0xF00A0A0D, 0x111116, 0x1A1A21, 0x2B2B33, 0xF3F3F8, 0x8A8A98, 0x15151B),
            t("Белый", 0xF2F6F7FB, 0xE7EAF2, 0xD8DDEA, 0xC3C9D8, 0x14161C, 0x5B6173, 0xFFFFFF),
            t("Жёлтый", 0xF2FFE066, 0xFFEB99, 0xFFF2B8, 0xF0C93D, 0x2B2300, 0x6B5A12, 0xFFD83D),
            t("Красный", 0xF22A0709, 0x3D0C11, 0x52121A, 0x6B1A24, 0xFFEAEC, 0xE39AA2, 0xE5303F),
            t("Голубой", 0xF2062B3D, 0x0B3B55, 0x11506F, 0x1A6A91, 0xE8F8FF, 0x8FCBE8, 0x38BDF8),
            t("Фиолетовый", 0xF21A0B33, 0x27104C, 0x351A66, 0x48268A, 0xF3EBFF, 0xBCA2EE, 0x8B5CF6),
            t("Розовый", 0xF2FFE4EE, 0xFFCFDF, 0xFFBDD3, 0xF3A3BE, 0x3A0F20, 0x8C4A63, 0xF472B6),
            t("Зелёный", 0xF2072B1B, 0x0C3D28, 0x125236, 0x1C6B47, 0xE8FFF2, 0x8FD6B0, 0x22C55E),
            t("Оранжевый", 0xF2331503, 0x4A1F07, 0x612A0A, 0x82380F, 0xFFF1E6, 0xE7A97C, 0xFB923C),
            t("Бирюзовый", 0xF2052B2B, 0x0A3F3F, 0x105656, 0x187575, 0xE6FFFD, 0x8DD8D2, 0x14B8A6),
            t("Синий", 0xF2091540, 0x0F2159, 0x163074, 0x20449A, 0xE8EEFF, 0x9DB2F2, 0x3B82F6),
            t("Золотой", 0xF21C1608, 0x2B210B, 0x3B2D10, 0x574216, 0xFFF4CF, 0xDDBC6A, 0xFBBF24)
    };

    public static Theme cur() {
        return ALL[Math.max(0, Math.min(ALL.length - 1, MoXVisual.themeIndex))];
    }
}
