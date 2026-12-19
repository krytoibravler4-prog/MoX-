package moxvisual;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;

public final class Hands {
    private Hands() {}

    /** Вызывается миксином перед отрисовкой руки от первого лица. */
    public static void apply(MatrixStack m, AbstractClientPlayerEntity player, Hand hand) {
        try {
            if (!MoXVisual.on("customhands")) return;
            boolean right = (hand == Hand.MAIN_HAND) == (player.getMainArm() == Arm.RIGHT);
            int[] v = HandCfg.V[right ? 0 : 1];
            m.translate(v[0] * 0.01, v[1] * 0.01, -v[2] * 0.01);
            if (v[4] != 0) m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(v[4]));
            if (v[5] != 0) m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(v[5]));
            if (v[6] != 0) m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(v[6]));
            float s = v[3] / 100f;
            m.scale(s, s, s);
        } catch (Throwable ignored) {
            // рука просто останется на месте
        }
    }
}
