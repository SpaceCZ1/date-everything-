package datealive;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

/**
 * Neural Strain on the screen (docs/29): from blurred vision up, a dark violet vignette that closes in as strain climbs; in a
 * blackout, the screen goes black but for a faint line. The strain bar itself is in WizardHud. CLIENT only.
 */
public final class NeuralHud {
    private NeuralHud() {}

    static final int BANDS = 12;

    public static void render(GuiGraphics g, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null || mc.options.hideGui) return;
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        if (NeuralService.blackedOut(p)) {
            g.fill(0, 0, w, h, 0xF0000000);
            String s = "Neural blackout...";
            g.drawString(mc.font, s, (w - mc.font.width(s)) / 2, h / 2 - 4, 0xFF5A3A6A, false);
            return;
        }
        int dark = Implants.vignette(NeuralService.strain(p), DateALiveConfig.implantRules().strain());
        if (dark <= 0) return;
        float pulse = 0.85F + 0.15F * (float) Math.sin((p.tickCount + deltaTracker.getGameTimeDeltaPartialTick(false)) / 6.0);
        for (int i = 0; i < BANDS; i++) {
            int inset = i * Math.max(1, Math.min(w, h) / 2 / 3 / BANDS);
            int a = (int) (dark * pulse * (BANDS - i) / BANDS / 2);
            if (a <= 0) continue;
            int c = (a << 24) | 0x1A0624;
            int t = Math.max(1, Math.min(w, h) / 2 / 3 / BANDS);
            g.fill(inset, inset, w - inset, inset + t, c);                    // top
            g.fill(inset, h - inset - t, w - inset, h - inset, c);            // bottom
            g.fill(inset, inset + t, inset + t, h - inset - t, c);            // left
            g.fill(w - inset - t, inset + t, w - inset, h - inset - t, c);    // right
        }
    }
}
