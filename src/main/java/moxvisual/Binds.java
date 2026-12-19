package moxvisual;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class Binds {
    private Binds() {}

    public static final class Action {
        public final String id, name;
        public int key;
        public boolean down;
        final Runnable run;

        Action(String id, String name, int key, Runnable run) {
            this.id = id;
            this.name = name;
            this.key = key;
            this.run = run;
        }
    }

    public static final List<Action> ACTIONS = new ArrayList<>();
    public static Action menu;

    public static void init() {
        menu = new Action("menu", "Открыть меню", GLFW.GLFW_KEY_RIGHT_SHIFT,
                () -> MinecraftClient.getInstance().setScreen(new MenuScreen()));
        ACTIONS.add(menu);
        ACTIONS.add(new Action("mark", "Поставить метку", GLFW.GLFW_KEY_G, Marks::place));
        ACTIONS.add(new Action("clearmarks", "Очистить метки", -1, Marks::clear));
        ACTIONS.add(new Action("zoom", "Приблизить (Zoom)", GLFW.GLFW_KEY_C, () -> {}));
        for (Module m : MoXVisual.MODULES) {
            ACTIONS.add(new Action("toggle." + m.id, "Вкл/выкл: " + m.name, -1, () -> {
                m.enabled = !m.enabled;
                Island.push(m.name, m.enabled ? "включено" : "выключено");
                Config.save();
            }));
        }
    }

    public static Action find(String id) {
        for (Action a : ACTIONS) if (a.id.equals(id)) return a;
        return null;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.getWindow() == null) return;
        long h = mc.getWindow().getHandle();
        for (Action a : ACTIONS) {
            if (a.key < 0) {
                a.down = false;
                continue;
            }
            boolean d = GLFW.glfwGetKey(h, a.key) == GLFW.GLFW_PRESS;
            if (d && !a.down && mc.currentScreen == null && mc.player != null) a.run.run();
            a.down = d;
        }
    }

    public static String keyName(int k) {
        if (k < 0) return "—";
        switch (k) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT: return "Правый Shift";
            case GLFW.GLFW_KEY_LEFT_SHIFT: return "Левый Shift";
            case GLFW.GLFW_KEY_LEFT_CONTROL: return "Левый Ctrl";
            case GLFW.GLFW_KEY_RIGHT_CONTROL: return "Правый Ctrl";
            case GLFW.GLFW_KEY_LEFT_ALT: return "Левый Alt";
            case GLFW.GLFW_KEY_RIGHT_ALT: return "Правый Alt";
            case GLFW.GLFW_KEY_SPACE: return "Пробел";
            case GLFW.GLFW_KEY_TAB: return "Tab";
            case GLFW.GLFW_KEY_ENTER: return "Enter";
            case GLFW.GLFW_KEY_INSERT: return "Insert";
            case GLFW.GLFW_KEY_DELETE: return "Delete";
            case GLFW.GLFW_KEY_HOME: return "Home";
            case GLFW.GLFW_KEY_END: return "End";
            case GLFW.GLFW_KEY_UP: return "Стрелка вверх";
            case GLFW.GLFW_KEY_DOWN: return "Стрелка вниз";
            case GLFW.GLFW_KEY_LEFT: return "Стрелка влево";
            case GLFW.GLFW_KEY_RIGHT: return "Стрелка вправо";
            default: break;
        }
        if (k >= GLFW.GLFW_KEY_A && k <= GLFW.GLFW_KEY_Z) return String.valueOf((char) k);
        if (k >= GLFW.GLFW_KEY_0 && k <= GLFW.GLFW_KEY_9) return String.valueOf((char) k);
        if (k >= GLFW.GLFW_KEY_F1 && k <= GLFW.GLFW_KEY_F12) return "F" + (k - GLFW.GLFW_KEY_F1 + 1);
        return "Key " + k;
    }
}
