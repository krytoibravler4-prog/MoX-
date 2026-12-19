package moxvisual;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MoXVisual implements ClientModInitializer {
    public static final List<Module> MODULES = new ArrayList<>();
    private static final Map<String, Module> BY_ID = new HashMap<>();

    public static final int[] PALETTE = {
            0xFF8B5CF6, 0xFF3B82F6, 0xFF10B981, 0xFFF59E0B, 0xFFEF4444, 0xFFEC4899, 0xFF7B9CFF
    };
    public static final String[] PALETTE_NAMES = {
            "Фиолетовый", "Синий", "Зелёный", "Янтарный", "Красный", "Розовый", "Небесный"
    };
    public static int accentIndex = 6;
    public static int themeIndex = 2;
    public static long lastTickNs = System.nanoTime();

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

    private static Module add(Module m) {
        MODULES.add(m);
        BY_ID.put(m.id, m);
        return m;
    }

    @Override
    public void onInitializeClient() {
        // ---- HUD ----
        add(new Module("watermark", "Watermark", "Название и FPS", "HUD", true, true));
        add(new Module("coords", "HUDCoordinates", "Ваши координаты и сторона света", "HUD", true, true)
                .bool("facing", "Сторона света", true));
        add(new Module("ping", "Ping", "Задержка до сервера", "HUD", true, true));
        add(new Module("clock", "Clock", "Реальное время", "HUD", true, false)
                .bool("secs", "Показывать секунды", false));
        add(new Module("memory", "Memory", "Использование RAM", "HUD", true, false));
        add(new Module("hudarmor", "HUDArmor", "Прочность вашей брони", "HUD", true, false));
        add(new Module("hudeffects", "HUDEffects", "Активные эффекты и время", "HUD", true, true));
        add(new Module("hudtotems", "HUDTotems", "Количество тотемов", "HUD", true, false));
        add(new Module("hudcooldowns", "HUDCooldowns", "Перезарядки предметов", "HUD", true, false));
        add(new Module("hudinventory", "HUDInventory", "Инвентарь на экране", "HUD", true, false));
        add(new Module("hudkeybinds", "HUDKeyBinds", "Список активных биндов", "HUD", true, false));
        add(new Module("hudfriends", "HUDFriends", "Друзья и их статус онлайн", "HUD", true, false)
                .text("names", "Друзья через запятую", "", false));
        add(new Module("hudscoreboard", "HUDScoreboard", "Скорборд сервера на вашем месте", "HUD", true, false));
        add(new Module("hudrwevents", "HUDRWEvents", "Таймеры событий из скорборда", "HUD", true, false));
        add(new Module("island", "Dynamic Island", "Уведомления сверху", "HUD", true, true));

        // ---- Бой ----
        add(new Module("targethud", "TargetInfo", "HP, броня, предметы цели", "Визуалы", true, true)
                .bool("items", "Показывать предметы и броню", true));
        add(new Module("hudtarget", "HUDTarget", "Компактная панель цели", "Визуалы", true, false));
        add(new Module("targetesp", "TargetESP", "Анимированная обводка цели, 7 режимов", "Визуалы", false, true)
                .choice("mode", "Режим", TargetFx.MODES, 0)
                .integer("speed", "Скорость", 5, 1, 10, 1)
                .integer("size", "Размер, %", 100, 50, 200, 5));
        add(new Module("combo", "Combo Counter", "Серия ударов подряд", "Визуалы", true, true));
        add(new Module("killfeed", "Kill Feed", "История убийств", "Визуалы", true, true));
        add(new Module("hitparticles", "HitParticles", "Частицы при ударе (вкладка Частицы)", "Визуалы", false, true));
        add(new Module("weapontrail", "Weapon Trails", "След от оружия в воздухе", "Визуалы", false, true));
        add(new Module("critfx", "Critical Effect", "Вспышка и надпись при крите", "Визуалы", false, true));
        add(new Module("damagenumbers", "Damage Numbers", "Числа урона и лечения", "Визуалы", true, true));
        add(new Module("lowhp", "Low HP Pulse", "Пульсация экрана при низком HP", "Визуалы", false, true));
        add(new Module("trajectory", "Trajectory", "Пунктир полёта стрел и бросков", "Визуалы", false, false));
        add(new Module("dyncross", "Dynamic Crosshair", "Расширяется при спринте", "Визуалы", false, false));

        add(new Module("worldparticles", "WorldParticles", "Падающие частицы в мире: снег, сакура и др.", "Визуалы", false, false)
                .choice("mode", "Режим", WorldParticles.MODES, 1)
                .integer("density", "Интенсивность", 90, 10, 300, 5)
                .integer("speed", "Скорость", 6, 1, 20, 1)
                .integer("size", "Размер", 4, 1, 12, 1)
                .integer("wind", "Ветер", 2, -10, 10, 1)
                .integer("radius", "Радиус, блоки", 22, 8, 40, 1)
                .integer("opacity", "Прозрачность, %", 85, 20, 100, 5));
        add(new Module("killeffect", "KillEffect", "Эффект на месте убийства, 5 видов", "Визуалы", false, false)
                .choice("mode", "Эффект", KillFx.MODES, 1)
                .bool("players", "Только для игроков", true)
                .integer("power", "Яркость и размер", 5, 1, 10, 1));
        add(new Module("pvphelper", "PvpHelper", "Без огня и тряски, след эндер-жемчуга", "Визуалы", false, false)
                .bool("nofire", "Убрать огонь с экрана", true)
                .bool("noshake", "Убрать тряску экрана", true)
                .bool("noparticles", "Убрать все частицы", false)
                .bool("pearl", "След эндер-жемчуга", true)
                .choice("pearlcolor", "Цвет следа", PvpHelper.COLORS, 5)
                .integer("pearlwidth", "Толщина следа", 3, 1, 6, 1)
                .integer("pearltime", "Длина следа", 40, 10, 120, 5));
        add(new Module("hitcolor", "HitColor", "Цвет существа при ударе", "Визуалы", false, false)
                .choice("color", "Цвет", HitColor.NAMES, 7)
                .integer("strength", "Сила цвета, %", 80, 40, 100, 5));
        add(new Module("fullbright", "Fullbright", "Яркость как днём: пещеры, ночь, Незер", "Визуалы", false, false));
        add(new Module("zoom", "Zoom", "Приближение экрана по клавише", "Визуалы", false, false)
                .choice("mode", "Режим", new String[]{"Удерживать", "Переключать"}, 0)
                .integer("level", "Кратность приближения", 4, 2, 40, 1)
                .integer("smooth", "Плавность", 5, 1, 10, 1)
                .bool("sens", "Снижать чувствительность мыши", true)
                .extra("zoom", "Клавиша приближения"));
        add(new Module("fpsboost", "FPS Boost", "Максимум FPS: настройки графики одним нажатием", "Визуалы", false, false)
                .bool("particles", "Частицы: минимум", true)
                .bool("clouds", "Выключить облака", true)
                .bool("graphics", "Графика: быстрая", true)
                .bool("shadows", "Выключить тени существ", true)
                .bool("ao", "Выключить сглаженное освещение", true)
                .bool("blend", "Без смешивания биомов", true)
                .bool("mipmap", "Mipmap: уровень 0", false)
                .bool("vsync", "Выключить верт. синхронизацию", true)
                .bool("maxfps", "Снять ограничение FPS", true)
                .bool("entity", "Меньше дальность сущностей", true)
                .integer("entdist", "Дальность сущностей, %", 70, 50, 100, 5)
                .bool("view", "Менять дальность прорисовки", false)
                .integer("viewdist", "Дальность прорисовки", 10, 2, 32, 1)
                .bool("sim", "Менять дальность симуляции", false)
                .integer("simdist", "Дальность симуляции", 8, 5, 32, 1));

        // ---- Утилиты ----
        add(new Module("chattime", "ChatTime", "Время у каждого сообщения в чате", "Утилиты", false, false)
                .bool("secs", "Показывать секунды", false));
        add(new Module("gps", "GPSArrow", "Стрелка к заданным координатам", "Утилиты", true, false)
                .text("x", "Координата X", "0", true)
                .text("z", "Координата Z", "0", true)
                .bool("follow", "Метка (клавиша G) задаёт цель", true));
        add(new Module("autocommand", "AutoCommand", "Повторяет команду по таймеру", "Утилиты", false, false)
                .text("command", "Команда или сообщение", "", false)
                .integer("interval", "Интервал, секунд", 60, 5, 3600, 5));
        add(new Module("autosprint", "AutoSprint", "Бег просто на W, без Ctrl", "Утилиты", false, false)
                .bool("hunger", "Не бежать при голоде (6 и меньше)", true));
        add(new Module("marks", "Метки", "Метки в мире (клавиша G)", "Утилиты", false, true)
                .extra("mark", "Поставить метку").extra("clearmarks", "Очистить метки"));
        add(new Module("smoothbuttons", "SmoothButtons", "Плавные кнопки в меню мода", "Утилиты", false, true));

        // ---- Система ----
        add(new Module("memclean", "Очистка памяти", "Авто-очистка при 90% RAM", "Система", false, false));

        // ---- Визуалы (настраиваются во вкладке «Визуалы») ----
        add(new Module("customhands", "Свои руки", "Положение, размер и наклон рук", "Визуалы", false, false));
        add(new Module("customsky", "Своё небо", "Цвет и картинка неба", "Визуалы", false, false));

        Binds.init();
        Config.load();
        Combat.init();
        Utils.init();

        ClientTickEvents.END_CLIENT_TICK.register(MoXVisual::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(Zoom::restore);
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> Hud.render(ctx));
        WorldRenderEvents.BEFORE_ENTITIES.register(Sky::render);
    }

    private static void tick(MinecraftClient mc) {
        lastTickNs = System.nanoTime();
        Binds.tick(mc);
        Combat.tick(mc);
        Perf.tick(mc);
        PvpHelper.tick(mc);
        HitColor.tick(mc);
        Utils.tick(mc);
    }
}
