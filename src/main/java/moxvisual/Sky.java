package moxvisual;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Своё небо: цветной градиент или картинка, натянутая на полусферу вокруг камеры. */
public final class Sky {
    private Sky() {}

    public static final int BUILTIN = 10;
    private static final String[] NAMES = {
            "Закат", "Синтвейв", "Аврора", "Галактика", "Сакура", "Океан", "Лава", "Лунная ночь", "Конфетное", "Киберпанк"
    };

    private static final List<Identifier> CUSTOM = new ArrayList<>();
    private static final List<String> CUSTOM_NAMES = new ArrayList<>();
    private static final List<int[]> CUSTOM_SIZE = new ArrayList<>();
    private static boolean loaded = false;
    private static boolean warned = false;

    public static int count() {
        return BUILTIN + CUSTOM.size();
    }

    public static String name(int i) {
        if (i < BUILTIN) return NAMES[i];
        int j = i - BUILTIN;
        return j < CUSTOM_NAMES.size() ? CUSTOM_NAMES.get(j) : "?";
    }

    public static Identifier tex(int i) {
        if (i >= 0 && i < BUILTIN) return Identifier.of("moxvisual", "textures/sky/sky_" + (i + 1) + ".png");
        int j = i - BUILTIN;
        return (j >= 0 && j < CUSTOM.size()) ? CUSTOM.get(j) : null;
    }

    public static int texW(int i) {
        return i < BUILTIN ? 1024 : CUSTOM_SIZE.get(i - BUILTIN)[0];
    }

    public static int texH(int i) {
        return i < BUILTIN ? 512 : CUSTOM_SIZE.get(i - BUILTIN)[1];
    }

    public static void ensureLoaded() {
        if (!loaded) reload();
    }

    /** Перечитывает свои картинки из config/moxvisual/sky/*.png */
    public static void reload() {
        MinecraftClient mc = MinecraftClient.getInstance();
        for (Identifier id : CUSTOM) mc.getTextureManager().destroyTexture(id);
        CUSTOM.clear();
        CUSTOM_NAMES.clear();
        CUSTOM_SIZE.clear();
        loaded = true;
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("moxvisual").resolve("sky");
        try {
            Files.createDirectories(dir);
            try (var ds = Files.newDirectoryStream(dir, "*.png")) {
                int n = 0;
                for (Path p : ds) {
                    if (n >= 20) break;
                    try (InputStream in = Files.newInputStream(p)) {
                        NativeImage img = NativeImage.read(in);
                        int w = img.getWidth(), h = img.getHeight();
                        NativeImageBackedTexture t = new NativeImageBackedTexture(img);
                        t.setFilter(true, false);
                        Identifier id = Identifier.of("moxvisual", "custom/" + n);
                        mc.getTextureManager().registerTexture(id, t);
                        CUSTOM.add(id);
                        String fn = p.getFileName().toString();
                        CUSTOM_NAMES.add(fn.substring(0, fn.length() - 4));
                        CUSTOM_SIZE.add(new int[]{w, h});
                        n++;
                    } catch (Exception ignored) {
                        // битый файл пропускаем
                    }
                }
            }
        } catch (IOException ignored) {
            // нет папки или доступа
        }
        if (SkyCfg.pic >= count()) SkyCfg.pic = 0;
    }

    public static void render(WorldRenderContext ctx) {
        if (!MoXVisual.on("customsky")) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.world.getRegistryKey() != World.OVERWORLD) return;
        try {
            ensureLoaded();
            draw(mc);
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                System.err.println("[MoX Visual] sky render failed: " + t);
            }
        }
    }

    private static int ch(int argb, int shift) {
        return (argb >> shift) & 0xFF;
    }

    private static boolean logged = false;

    /**
     * Матрица вида для неба. Если игра уже положила поворот камеры в глобальную model-view матрицу,
     * берём единичную (иначе небо повернулось бы дважды); если нет, считаем поворот камеры сами.
     */
    private static Matrix4f viewMatrix(MinecraftClient mc) {
        Matrix4f mv = RenderSystem.getModelViewMatrix();
        float off = Math.abs(mv.m00() - 1f) + Math.abs(mv.m11() - 1f) + Math.abs(mv.m22() - 1f)
                + Math.abs(mv.m01()) + Math.abs(mv.m02()) + Math.abs(mv.m10())
                + Math.abs(mv.m12()) + Math.abs(mv.m20()) + Math.abs(mv.m21());
        boolean identity = off < 0.001f;
        if (!logged) {
            logged = true;
            System.out.println("[MoX Visual] sky: modelViewIdentity=" + identity + ", mode=" + SkyCfg.mode
                    + ", pic=" + SkyCfg.pic + ", viewDistance=" + mc.options.getClampedViewDistance());
        }
        Matrix4f m = new Matrix4f();
        if (identity) {
            m.rotation(mc.gameRenderer.getCamera().getRotation().conjugate(new Quaternionf()));
        }
        return m;
    }

    private static void draw(MinecraftClient mc) {
        Matrix4f m = viewMatrix(mc);
        boolean image = SkyCfg.mode == 1 && tex(SkyCfg.pic) != null;
        float r = Math.max(96f, mc.options.getClampedViewDistance() * 16f * 2.2f);
        float bright = SkyCfg.bright / 100f;
        int topC = SkyCfg.COLORS[SkyCfg.top % SkyCfg.COLORS.length];
        int horC = SkyCfg.COLORS[SkyCfg.hor % SkyCfg.COLORS.length];
        float uOff = (float) ((System.nanoTime() / 1e9) * SkyCfg.speed * 0.5 / 360.0);

        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,
                image ? VertexFormats.POSITION_TEXTURE_COLOR : VertexFormats.POSITION_COLOR);

        final int seg = 48, rings = 16;
        final double e0 = -14.0, e1 = 90.0;
        for (int i = 0; i < rings; i++) {
            double ea = e0 + (e1 - e0) * i / rings, eb = e0 + (e1 - e0) * (i + 1) / rings;
            for (int j = 0; j < seg; j++) {
                double aa = 360.0 * j / seg, ab = 360.0 * (j + 1) / seg;
                vert(b, m, r, aa, ea, image, topC, horC, bright, uOff);
                vert(b, m, r, ab, ea, image, topC, horC, bright, uOff);
                vert(b, m, r, ab, eb, image, topC, horC, bright, uOff);
                vert(b, m, r, aa, eb, image, topC, horC, bright, uOff);
            }
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(image ? ShaderProgramKeys.POSITION_TEX_COLOR : ShaderProgramKeys.POSITION_COLOR);
        if (image) RenderSystem.setShaderTexture(0, tex(SkyCfg.pic));
        BufferRenderer.drawWithGlobalProgram(b.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void vert(BufferBuilder b, Matrix4f m, float r, double az, double el, boolean image,
                             int topC, int horC, float bright, float uOff) {
        double a = Math.toRadians(az), e = Math.toRadians(el);
        float x = (float) (Math.sin(a) * Math.cos(e)) * r;
        float y = (float) Math.sin(e) * r;
        float z = (float) (Math.cos(a) * Math.cos(e)) * r;
        if (image) {
            float u = (float) (az / 360.0) + uOff;
            float v = (float) ((90.0 - el) / 104.0);
            int c = Math.round(255 * bright);
            b.vertex(m, x, y, z).texture(u, v).color(c, c, c, 255);
        } else {
            float t = (float) Math.pow(Math.max(0.0, el) / 90.0, 0.6);
            int rr = Math.round((ch(horC, 16) + (ch(topC, 16) - ch(horC, 16)) * t) * bright);
            int gg = Math.round((ch(horC, 8) + (ch(topC, 8) - ch(horC, 8)) * t) * bright);
            int bb = Math.round((ch(horC, 0) + (ch(topC, 0) - ch(horC, 0)) * t) * bright);
            b.vertex(m, x, y, z).color(rr, gg, bb, 255);
        }
    }
}
