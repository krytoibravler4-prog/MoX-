package moxvisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;

import java.lang.reflect.Field;

/** HitColor: подменяет цвет вспышки на существе при ударе (в игре это красная заливка). */
public final class HitColor {
    private HitColor() {}

    public static final String[] NAMES = {"Красный", "Жёлтый", "Синий", "Розовый", "Зелёный", "Чёрный", "Белый", "Фиолетовый"};
    private static final int[] RGB = {0xFF1A1A, 0xFFD400, 0x2F6BFF, 0xFF4FA3, 0x22DD55, 0x000000, 0xFFFFFF, 0x9B30FF};
    private static final int VANILLA = 0xB2FF0000;

    private static int appliedKey = -1;
    private static int ticks = 0;

    public static void tick(MinecraftClient mc) {
        if (mc.gameRenderer == null) return;
        Module m = MoXVisual.get("hitcolor");
        boolean on = m != null && m.enabled;
        int key = on ? m.getInt("color") * 1000 + m.getInt("strength") : -1;
        boolean refresh = on && ++ticks > 200;
        if (key != appliedKey || refresh) {
            ticks = 0;
            int argb = VANILLA;
            if (on) {
                int a = Math.round(m.getInt("strength") * 2.55f);
                argb = (a << 24) | RGB[Math.max(0, Math.min(RGB.length - 1, m.getInt("color")))];
            }
            try {
                apply(mc, argb);
            } catch (Throwable ignored) {
                // текстура недоступна — ничего не меняем
            }
            appliedKey = key;
        }
    }

    private static void apply(MinecraftClient mc, int argb) throws Exception {
        OverlayTexture ot = mc.gameRenderer.getOverlayTexture();
        NativeImageBackedTexture tex = null;
        for (Field f : OverlayTexture.class.getDeclaredFields()) {
            if (f.getType() == NativeImageBackedTexture.class) {
                f.setAccessible(true);
                tex = (NativeImageBackedTexture) f.get(ot);
                break;
            }
        }
        if (tex == null) return;
        NativeImage img = tex.getImage();
        if (img == null) return;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 16; x++) img.setColorArgb(x, y, argb);
        }
        tex.upload();
    }
}
