package moxvisual;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class Utils {
    private Utils() {}

    private static long lastCmd = 0;
    private static boolean wasAuto = false;
    private static boolean sprintForced = false;
    private static boolean fbApplied = false;

    private static Text stamp(Text m) {
        Module cfg = MoXVisual.get("chattime");
        String f = cfg != null && cfg.getBool("secs") ? "HH:mm:ss" : "HH:mm";
        return Text.literal("[" + LocalTime.now().format(DateTimeFormatter.ofPattern(f)) + "] ")
                .formatted(Formatting.GRAY).append(m);
    }

    private static void show(Text t) {
        MinecraftClient.getInstance().inGameHud.getChatHud().addMessage(t);
    }

    public static void init() {
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (overlay || !MoXVisual.on("chattime")) return true;
            show(stamp(message));
            return false;
        });
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, ts) -> {
            if (!MoXVisual.on("chattime")) return true;
            show(stamp(params.applyChatDecoration(message)));
            return false;
        });
    }

    public static void tick(MinecraftClient mc) {
        HudExtra.sbTick(mc);

        Module fb = MoXVisual.get("fullbright");
        if (mc.player != null) {
            if (fb != null && fb.enabled) {
                if (mc.player.getStatusEffect(StatusEffects.NIGHT_VISION) == null) {
                    mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, -1, 0, false, false, false));
                    fbApplied = true;
                }
            } else if (fbApplied) {
                mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
                fbApplied = false;
            }
        }

        Module sp = MoXVisual.get("autosprint");
        if (sp != null && mc.player != null && mc.options != null) {
            boolean want = sp.enabled && mc.currentScreen == null
                    && mc.options.forwardKey.isPressed() && !mc.options.sneakKey.isPressed()
                    && !mc.player.isUsingItem()
                    && (!sp.getBool("hunger") || mc.player.getHungerManager().getFoodLevel() > 6);
            if (want) {
                mc.options.sprintKey.setPressed(true);
                sprintForced = true;
            } else if (sprintForced) {
                mc.options.sprintKey.setPressed(false);
                sprintForced = false;
            }
        }

        Module m = MoXVisual.get("autocommand");
        boolean on = m != null && m.enabled && mc.player != null && mc.currentScreen == null;
        long now = System.currentTimeMillis();
        if (!on) {
            wasAuto = false;
            return;
        }
        if (!wasAuto) {
            wasAuto = true;
            lastCmd = now;
            return;
        }
        int interval = Math.max(5, m.getInt("interval"));
        if (now - lastCmd < interval * 1000L) return;
        lastCmd = now;
        String c = m.getStr("command").trim();
        if (c.isEmpty()) return;
        if (c.startsWith("/")) mc.player.networkHandler.sendChatCommand(c.substring(1));
        else mc.player.networkHandler.sendChatMessage(c);
        Island.push("AutoCommand", c.length() > 24 ? c.substring(0, 24) + "…" : c);
    }
}
