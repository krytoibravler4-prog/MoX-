package moxvisual;

public final class ParticleStyle {
    public static final int[] COLORS = {
            0xFFFFC83D, 0xFFFF3B3B, 0xFFFF8A1F, 0xFFFFFFFF, 0xFF3B82F6,
            0xFF22D3EE, 0xFF4ADE80, 0xFFA855F7, 0xFFEC4899
    };
    public static final String[] COLOR_NAMES = {
            "Золотой", "Красный", "Оранж.", "Белый", "Синий", "Голубой", "Зелёный", "Фиолет.", "Розовый", "Радуга"
    };
    public static final String[] SHAPES = {"Квадрат", "Круг", "Крест"};

    public final String name;
    public int color, size, life, count, speed, gravity, shape;

    private ParticleStyle(String name, int color, int size, int life, int count, int speed, int gravity, int shape) {
        this.name = name;
        this.color = color;
        this.size = size;
        this.life = life;
        this.count = count;
        this.speed = speed;
        this.gravity = gravity;
        this.shape = shape;
    }

    /** 0 — удар, 1 — крит, 2 — удар по блоку. */
    public static final ParticleStyle[] ALL = {
            new ParticleStyle("Удар", 0, 3, 14, 10, 4, 3, 0),
            new ParticleStyle("Крит", 1, 4, 18, 16, 5, 3, 1),
            new ParticleStyle("Блок", 3, 2, 12, 6, 3, 4, 0)
    };

    public boolean rainbow() {
        return color >= COLORS.length;
    }

    public int baseColor() {
        return rainbow() ? 0xFFFFFFFF : COLORS[color];
    }

    public static int hsv(float h) {
        h = h - (float) Math.floor(h);
        float f = h * 6f;
        int i = (int) f;
        f = f - i;
        float q = 1f - f;
        float r, g, b;
        switch (i % 6) {
            case 0: r = 1; g = f; b = 0; break;
            case 1: r = q; g = 1; b = 0; break;
            case 2: r = 0; g = 1; b = f; break;
            case 3: r = 0; g = q; b = 1; break;
            case 4: r = f; g = 0; b = 1; break;
            default: r = 1; g = 0; b = q; break;
        }
        return 0xFF000000 | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }
}
