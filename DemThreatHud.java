package datealive;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

/**
 * The DEM stars, top right, like a wanted level (below the potion effect icons, if there are any): gold for each star, dim for the
 * rest. They flash red and blue when a star was just gained or a strike team is coming, and a line under them says when it lands
 * or how the raid stands. CLIENT ONLY (the numbers come in DemThreatPayload).
 */
public final class DemThreatHud {
    private DemThreatHud() {}

    /** What the server last sent. */
    public static volatile DemThreatPayload shown;

    /** The star, 9x9: each row's runs as {from, to} pairs. */
    static final int[][] STAR = {
            {4, 4}, {4, 4}, {3, 5}, {0, 8}, {1, 7}, {2, 6}, {2, 3, 5, 6}, {1, 2, 6, 7}, {1, 1, 7, 7}};
    public static final int SIZE = 9, GAP = 3, MARGIN = 4;
    static final int GOLD = 0xFFFFC53D, DIM = 0x66FFFFFF, SHADOW = 0xAA000000, RED = 0xFFFF3B3B, BLUE = 0xFF4A7BFF;

    /** Where the first star goes: {x, y}. {@code effectRows}: rows of effect icons drawn at the top right (0 to 2). */
    public static int[] origin(int screenWidth, int effectRows) {
        int width = DemThreat.STARS * SIZE + (DemThreat.STARS - 1) * GAP;
        return new int[]{screenWidth - MARGIN - width, MARGIN + Math.max(0, Math.min(2, effectRows)) * 26};
    }

    /** The line under the stars (empty for none). */
    public static String line(DemThreatPayload p) {
        if (p == null) return "";
        if (p.raid() == 1) return "Strike team in " + p.seconds() / 60 + ":" + String.format("%02d", p.seconds() % 60);
        if (p.raid() == 2) return "DEM raid: " + p.left() + " left" + (p.core() >= 0 ? " · Core " + p.core() + "%" : "");
        return "";
    }

    /** Whether it draws at all: shown on the HUD, with a star or a raid to show. */
    public static boolean drawn(DemThreatPayload p) {
        return p != null && p.display() == DemThreat.Display.HUD.ordinal() && (p.stars() > 0 || p.raid() > 0);
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        DemThreatPayload p = shown;
        if (player == null || mc.options.hideGui || !drawn(p)) return;
        int rows = 0;
        boolean good = false, bad = false;
        for (MobEffectInstance e : player.getActiveEffects()) {
            if (!e.showIcon()) continue;
            if (e.getEffect().value().isBeneficial()) good = true;
            else bad = true;
        }
        rows = (good ? 1 : 0) + (bad ? 1 : 0);
        int[] at = origin(mc.getWindow().getGuiScaledWidth(), rows);
        boolean blink = (p.flash() || p.raid() == 1) && (player.tickCount / 8) % 2 == 0;
        for (int i = 0; i < DemThreat.STARS; i++) {
            int x = at[0] + i * (SIZE + GAP), y = at[1];
            boolean lit = i < p.stars();
            int colour = !lit ? DIM : blink ? (i % 2 == 0 ? RED : BLUE) : GOLD;
            star(g, x + 1, y + 1, SHADOW);
            star(g, x, y, colour);
        }
        String text = line(p);
        if (!text.isEmpty()) {
            int w = mc.font.width(text);
            int right = at[0] + DemThreat.STARS * SIZE + (DemThreat.STARS - 1) * GAP;
            g.drawString(mc.font, text, right - w, at[1] + SIZE + 3, p.raid() == 2 ? 0xFFFF6060 : 0xFFFFD060, true);
        }
    }

    static void star(GuiGraphics g, int x, int y, int colour) {
        for (int row = 0; row < STAR.length; row++) {
            int[] runs = STAR[row];
            for (int k = 0; k + 1 < runs.length; k += 2) g.fill(x + runs[k], y + row, x + runs[k + 1] + 1, y + row + 1, colour);
        }
    }
}
