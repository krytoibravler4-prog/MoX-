package moxvisual;

/** Настройки рук: [0] — правая, [1] — левая. Поля: X, Y, Z, размер %, наклон X/Y/Z. */
public final class HandCfg {
    private HandCfg() {}

    public static final String[] LABELS = {"X", "Y", "Z", "Размер", "Накл. X", "Накл. Y", "Накл. Z"};
    public static final int[][] V = new int[2][7];

    static {
        reset(0);
        reset(1);
    }

    public static void reset(int h) {
        for (int i = 0; i < 7; i++) V[h][i] = 0;
        V[h][3] = 100;
    }

    public static int min(int f) {
        return f < 3 ? -150 : (f == 3 ? 10 : -180);
    }

    public static int max(int f) {
        return f < 3 ? 150 : (f == 3 ? 300 : 180);
    }

    public static void adjust(int h, int f, int d) {
        V[h][f] = Math.max(min(f), Math.min(max(f), V[h][f] + d));
    }
}
