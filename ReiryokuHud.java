package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.entity.player.Player;

public class ReiryokuHud {

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui) return;

        if (!player.getData(DateALiveMod.IS_TRANSFORMED) && player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty()) return;

        int currentReiryoku = player.getData(DateALiveMod.REIRYOKU);
        String spiritType = player.getData(DateALiveMod.SPIRIT_TYPE);
        int maxReiryoku = SpiritStats.getForPlayer(player).maxReiryoku();
        if (maxReiryoku <= 0) maxReiryoku = 1;

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        int x = screenWidth - 115;
        int y = screenHeight - 60;

        // === progression, above the Reiryoku bar: her level, Spiritual Instability, her dress ===
        java.util.List<Progression.Power> powers = SpiritProgress.powers(player);
        Progression.Rules rules = SpiritProgress.rules(player);
        int instability = player.getData(DateALiveMod.INSTABILITY);
        boolean showLevel = !powers.isEmpty() && rules.enabled(), dressed = SpiritProgress.dressed(player), inverted = QliphaService.inverted(player);
        int ly = y - 12 - (inverted ? 16 : 0) - (showLevel ? 16 : 0) - (instability > 0 ? 16 : 0) - (dressed ? 11 : 0);
        if (inverted) {
            // inverting (docs/42): the time left, the bar burning down; red once she's failing
            Qlipha.Rules q = DateALiveConfig.qliphaRules();
            int left = player.getData(DateALiveMod.QLIPHA_LEFT), total = player.getData(DateALiveMod.QLIPHA_TOTAL);
            double m = Qlipha.meter(left, total);
            int colour = Qlipha.failing(m, q) ? 0xFFFF2244 : 0xFFB04CFF;
            graphics.drawString(mc.font, Qlipha.hud(left, total, q), x - 10, ly, colour);
            graphics.fill(x, ly + 10, x + 100, ly + 13, 0xFF221122);
            graphics.fill(x, ly + 10, x + (int) Math.round(100 * m), ly + 13, colour);
            ly += 16;
        }
        if (showLevel) {
            SpiritTree tree = SpiritProgress.tree(player, powers.get(0).spirit());
            int need = Progression.xpToNext(tree.level(), rules.leveling());
            graphics.drawString(mc.font, "Lv " + tree.level() + (tree.points() > 0 ? "  §e" + tree.points() + (tree.points() == 1 ? " point" : " points") : ""), x - 10, ly, 0xCC88FF);
            graphics.fill(x, ly + 10, x + 100, ly + 12, 0xFF333344);
            graphics.fill(x, ly + 10, x + (need > 0 ? (int) (100 * Math.min(1.0, tree.xp() / (double) need)) : 100), ly + 12, 0xFFAA66FF);
            ly += 16;
        }
        if (instability > 0) {
            int colour = instability >= rules.overdraw().threshold() * 10 ? 0xFFFF3355 : 0xFFDD66FF;
            graphics.drawString(mc.font, "Instability: " + instability / 10 + "%", x - 10, ly, colour);
            graphics.fill(x, ly + 10, x + 100, ly + 13, 0xFF333344);
            graphics.fill(x, ly + 10, x + Math.min(100, instability / 10), ly + 13, colour);
            ly += 16;
        }
        if (dressed) {
            String dress = SpiritProgress.torn(player) ? "§cDress torn: mending " + (player.getData(DateALiveMod.DRESS_REPAIR) + 19) / 20 + "s"
                    : "Dress (" + SpiritProgress.tier(player).title + "): " + SpiritProgress.integrity(player) + "/" + SpiritProgress.maxIntegrity(player);
            graphics.drawString(mc.font, dress, x - 10, ly, 0xFF88DD);
        }

        // Draw Reiryoku Bar (not with Tensura's magicules as Reiryoku: Tensura shows its own, called Reiryoku there; docs/41)
        if (!ReiryokuPool.magicules(player)) {
            graphics.drawString(mc.font, "Reiryoku: " + currentReiryoku + " / " + maxReiryoku, x - 10, y - 10, 0xAA00AA);
            graphics.fill(x, y, x + 100, y + 5, 0xFF555555);
            int barWidth = (int) ((currentReiryoku / (float) maxReiryoku) * 100);
            graphics.fill(x, y, x + barWidth, y + 5, 0xFFAA00AA);
        }

        // === NEW: DRAW KURUMI'S TIME BAR ===
        String sealedList = player.getData(DateALiveMod.SEALED_SPIRITS);
        if (spiritType.equals("zafkiel") || sealedList.contains("zafkiel")) {
            int zafkielTicks = player.getData(DateALiveMod.ZAFKIEL_TIME);
            int minutes = zafkielTicks / 1200;
            int seconds = (zafkielTicks % 1200) / 20;
            String timeString = String.format("%02d:%02d", minutes, seconds);

            // Render it 15 pixels lower
            graphics.drawString(mc.font, "Time: " + timeString, x - 10, y + 10, 0xFFDD00);
            graphics.fill(x, y + 20, x + 100, y + 25, 0xFF555500);

            int timeBarWidth = (int) ((Math.min(zafkielTicks, 12000) / 12000.0f) * 100);
            graphics.fill(x, y + 20, x + timeBarWidth, y + 25, 0xFFFFDD00);

            // Push the output throttle text down lower so it doesn't overlap!
            y += 20;
        }

        int powerLevel = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        graphics.drawString(mc.font, "Output: " + (powerLevel * 25) + "%", x - 10, y + 15, 0x00FFFF);
    }
}