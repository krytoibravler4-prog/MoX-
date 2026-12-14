package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class Island {
    private Island() {}

    private static final int BOX_W = 200;
    private static final int BOX_H = 22;

    private static String title = "";
    private static String text = "";
    private static long start = -100000L;

    public static void push(String t, String s) {
        title = t;
        text = s;
        start = System.currentTimeMillis();
    }

    public static void render(DrawContext ctx, MinecraftClient mc, boolean preview) {
        Module m = MoXVisual.get("island");
        if (m == null || !m.enabled) return;
        m.bx = m.x;
        m.by = m.y;
        m.bw = BOX_W;
        m.bh = BOX_H;

        long age = System.currentTimeMillis() - start;
        String t = title, s = text;
        if (age >= 3000) {
            if (!preview) return;
            t = "MoX Visual";
            s = "Остров уведомлений";
            age = 800;
        }
        float in = Math.min(1f, age / 300f);
        float out = age > 2700 ? (3000 - age) / 300f : 1f;
        float k = Math.max(0f, Math.min(in, out));
        k = k * k * (3f - 2f * k);

        int tw = mc.textRenderer.getWidth(t);
        int sw2 = mc.textRenderer.getWidth("  " + s);
        int fullW = Math.min(BOX_W + 60, tw + sw2 + 32);
        int w = (int) (fullW * (0.6f + 0.4f * k));
        int h = BOX_H;
        int x = m.x + (BOX_W - w) / 2;
        int y = m.y + (int) ((k - 1f) * 30f);

        Ui.shadow(ctx, x, y, w, h, 11, 5, 0xFF000000, 0.55f * k);
        Ui.rrect(ctx, x, y, w, h, 11, Ui.alpha(0xF0101018, k));
        if (k > 0.7f) {
            Ui.circle(ctx, x + 11, y + 11, 3, m.color());
            ctx.drawText(mc.textRenderer, t, x + 20, y + 7, m.color(), true);
            ctx.drawText(mc.textRenderer, "  " + s, x + 20 + tw, y + 7, 0xFFF2F2F7, true);
        }
    }
}
