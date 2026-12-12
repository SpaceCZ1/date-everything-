package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** The Formula Lab's messages, on the player's side: the minigame opens, and its result arrives. CLIENT only. */
public final class FormulaLabClient {
    private FormulaLabClient() {}

    static void start(BlockPos pos, long seed, FormulaWave.Rules rules) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.setScreen(new FormulaWaveScreen(pos, seed, rules));
    }

    static void result(BlockPos pos, boolean success, String message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof FormulaWaveScreen wave && wave.pos().equals(pos)) {
            wave.result(success, message);
        } else if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal((success ? "§a" : "§c") + message), false);
        }
    }
}
