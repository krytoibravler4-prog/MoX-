package moxvisual;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MoXVisual implements ClientModInitializer {
    public static final List<Module> MODULES = new ArrayList<>();
    private static final Map<String, Module> BY_ID = new HashMap<>();

    public static final int[] PALETTE = {
            0xFF8B5CF6, 0xFF3B82F6, 0xFF10B981, 0xFFF59E0B, 0xFFEF4444, 0xFFEC4899
    };
    public static final String[] PALETTE_NAMES = {
            "Фиолетовый", "Синий", "Зелёный", "Янтарный", "Красный", "Розовый"
    };
    public static int accentIndex = 0;
    public static int themeIndex = 0;

    public static int accent() {
        return PALETTE[accentIndex];
    }

    public static boolean on(String id) {
        Module m = BY_ID.get(id);
        return m != null && m.enabled;
    }

    public static Module get(String id) {
        return BY_ID.get(id);
    }

    public static List<Module> category(String cat) {
        List<Module> out = new ArrayList<>();
        for (Module m : MODULES) if (m.category.equals(cat)) out.add(m);
        return out;
    }

    private static void add(Module m) {
        MODULES.add(m);
        BY_ID.put(m.id, m);
    }

    @Override
    public void onInitializeClient() {
        add(new Module("watermark", "Ватермарк", "Название и FPS", "HUD", true, true));
        add(new Module("coords", "Координаты", "Текущие XYZ", "HUD", true, true));
        add(new Module("ping", "Пинг", "Задержка до сервера", "HUD", true, true));
        add(new Module("clock", "Время", "Реальное время", "HUD", true, false));
        add(new Module("memory", "Память", "Использование RAM", "HUD", true, false));
        add(new Module("targethud", "Target HUD", "HP, броня, дистанция цели", "HUD", true, true));
        add(new Module("combo", "Combo Counter", "Серия ударов подряд", "HUD", true, true));
        add(new Module("killfeed", "Kill Feed", "История убийств", "HUD", true, true));
        add(new Module("island", "Dynamic Island", "Уведомления сверху", "HUD", true, true));

        add(new Module("hitparticles", "Hit Particles", "Частицы при ударе (вкладка Частицы)", "Бой", false, true));
        add(new Module("weapontrail", "Weapon Trails", "След от оружия в воздухе", "Бой", false, true));
        add(new Module("critfx", "Critical Effect", "Вспышка и надпись при крите", "Бой", false, true));
        add(new Module("damagenumbers", "Damage Numbers", "Числа урона и лечения", "Бой", true, true));
        add(new Module("lowhp", "Low HP Pulse", "Пульсация экрана при низком HP", "Бой", false, true));
        add(new Module("trajectory", "Trajectory", "Пунктир полёта стрел и бросков", "Бой", false, false));
        add(new Module("dyncross", "Dynamic Crosshair", "Расширяется при спринте", "Бой", false, false));

        add(new Module("marks", "Метки", "Метки в мире (клавиша G)", "Система", false, true));
        add(new Module("fpsboost", "FPS Boost", "Меньше частиц, без облаков", "Система", false, false));
        add(new Module("memclean", "Очистка памяти", "Авто-очистка при 90% RAM", "Система", false, false));

        Binds.init();
        Config.load();
        Combat.init();

        ClientTickEvents.END_CLIENT_TICK.register(MoXVisual::tick);
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> Hud.render(ctx));
    }

    private static void tick(MinecraftClient mc) {
        Binds.tick(mc);
        Combat.tick(mc);
        Perf.tick(mc);
    }
}
