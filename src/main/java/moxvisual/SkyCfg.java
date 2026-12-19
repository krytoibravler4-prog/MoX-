package moxvisual;

public final class SkyCfg {
    private SkyCfg() {}

    public static final int[] COLORS = {
            0xFF0B0B2B, 0xFF5B21B6, 0xFF1D4ED8, 0xFF38BDF8, 0xFF14B8A6, 0xFF22C55E, 0xFFFACC15,
            0xFFFB923C, 0xFFEF4444, 0xFFEC4899, 0xFFFF7E5F, 0xFF050510, 0xFFF1F5F9
    };
    public static final String[] COLOR_NAMES = {
            "Ночной", "Фиолетовый", "Синий", "Голубой", "Бирюзовый", "Зелёный", "Жёлтый",
            "Оранжевый", "Красный", "Розовый", "Закатный", "Чёрный", "Белый"
    };

    /** 0 — градиент из двух цветов, 1 — картинка. */
    public static int mode = 1;
    public static int top = 1;
    public static int hor = 10;
    public static int pic = 0;
    public static int bright = 100;
    public static int speed = 2;
}
