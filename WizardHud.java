package datealive;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * A Wizard's HUD, bottom right where a spirit's Reiryoku is: her level, her CR-Unit's heat (red and marked where it unlocks
 * when it's locked out), her Territory, which modules run and the bandwidth they use, Overdrive, and why nothing runs if
 * nothing does. At the top, the Reiryoku Scanner's compass: what it picks up, by direction, coloured by kind. CLIENT only.
 */
public final class WizardHud {
    private WizardHud() {}

    /** The scanner's colours, by Wizards.Signal: spirits, players, AST, hostiles, fissures. */
    static final int[] COLOURS = {0xFFFF66DD, 0xFFFFFFFF, 0xFF55DDFF, 0xFFFF5544, 0xFFB27BFF};
    static final String[] LETTERS = {"F", "T", "O", "S"};
    static final int COMPASS_W = 160, SHOWN_TICKS = 40;

    private static int[] scanner = new int[0];
    private static long scannerAt = -1000;

    /** The heat bars on weapons need the game's clock. */
    public static void install() {
        WizardSuit.clientClock = () -> {
            Minecraft mc = Minecraft.getInstance();
            return mc.level == null ? 0L : mc.level.getGameTime();
        };
    }

    /** What the scanner picked up (ScannerPayload): kind, dx, dy, dz for each. */
    static void scanned(int[] data) {
        scanner = data.clone();
        Minecraft mc = Minecraft.getInstance();
        scannerAt = mc.level == null ? 0 : mc.level.getGameTime();
    }

    /** One line of the HUD: its text, its colour, and a bar under it (fill 0..1, or -1 for none) with its colour. */
    record Row(String text, int colour, double bar, int barColour, double marker) {}

    /** The rows, top to bottom. */
    static List<Row> rows(Player p) {
        List<Row> out = new ArrayList<>();
        Wizards.Rules r = WizardProgress.rules(p);
        if (r.enabled()) {
            WizardTree t = WizardProgress.tree(p);
            int need = Wizards.xpToNext(t.level(), r.leveling());
            out.add(new Row("Wizard Lv " + t.level() + (t.points() > 0 ? "  §e" + t.points() + (t.points() == 1 ? " point" : " points") : ""), 0xFF88DDFF,
                    need > 0 ? Math.min(1.0, t.xp() / (double) need) : 1.0, 0xFF55AAFF, -1));
        }
        strainRows(p, out);
        if (WizardSuit.suit(p).isEmpty()) {
            out.add(new Row("§7No Wiring Suit on", 0xFFAAAAAA, -1, 0, -1));
            return out;
        }
        if (WizardSuit.overdrive(p)) {
            long left = p.getData(DateALiveMod.OVERDRIVE) - p.level().getGameTime();
            out.add(new Row("Overdrive " + (left + 19) / 20 + "s", 0xFFFFAA33, -1, 0, -1));
        }
        int off = WizardSuit.offline(p);
        if (WizardSuit.overloaded(p)) out.add(new Row("§cOverloaded: nothing runs", 0xFFFF5555, -1, 0, -1));
        else if (off > 0) out.add(new Row("§6Modules offline " + (off + 19) / 20 + "s", 0xFFFFAA33, -1, 0, -1));
        Loadout l = WizardSuit.loadout(WizardSuit.suit(p));
        if (l.tier(Wizards.Kind.TERRITORY) > 0) {
            int max = WizardSuit.territoryMax(p), now = WizardSuit.territory(p);
            boolean on = max > 0;
            out.add(new Row(on ? "Territory " + now / 10 + "." + now % 10 + " / " + max / 10 : "§7Territory offline", 0xFF66EEFF,
                    on ? now / (double) Math.max(1, max) : 0, 0xFF33BBEE, -1));
        }
        StringBuilder mods = new StringBuilder();
        for (Wizards.Kind k : Wizards.Kind.values()) {
            int tier = l.tier(k);
            mods.append(tier == 0 ? "§8" : WizardSuit.online(p, k) > 0 ? (l.prototype(k) != null ? "§d" : "§b") : "§7").append(LETTERS[k.ordinal()])
                    .append(tier == 0 ? "" : Wizards.roman(tier)).append(tier > 0 && l.prototype(k) != null ? "*" : "").append(' ');
        }
        mods.append("§7· ").append(l.used(r.bandwidth())).append('/').append(WizardSuit.bandwidth(p));
        out.add(new Row(mods.toString(), 0xFFFFFFFF, -1, 0, -1));
        if (r.heat().enabled()) {
            int max = WizardSuit.maxHeat(p), heat = p.getData(DateALiveMod.SUIT_HEAT), pct = Heat.percent(heat, max);
            boolean locked = WizardSuit.locked(p);
            int colour = locked ? 0xFFFF3030 : pct >= 75 ? 0xFFFF8030 : pct >= 40 ? 0xFFFFC830 : 0xFF8FE07A;
            out.add(new Row(locked ? "§cOVERHEAT " + pct + "% (cooling)" : "Heat " + pct + "%", colour, heat / (double) Math.max(1, max), colour,
                    locked ? r.heat().resumePercent() / 100.0 : -1));
        }
        return out;
    }

    /** Neural Strain (docs/29): its bar, coloured by stage; a blackout; implants rebooting. */
    static void strainRows(Player p, List<Row> out) {
        int strain = NeuralService.strain(p);
        boolean implants = !NeuralService.installed(p).isEmpty(), out1 = NeuralService.blackedOut(p);
        if (strain <= 0 && !implants && !out1) return;
        Implants.Stage st = Implants.stage(strain, DateALiveConfig.implantRules().strain());
        int colour = Implants.colour(st);
        out.add(new Row(out1 ? "§4BLACKOUT" : "Strain " + Implants.percent(strain) + (st.ordinal() >= Implants.Stage.HEADACHE.ordinal() ? " §c!" : ""), colour,
                strain / (double) Implants.MAX_STRAIN, colour, -1));
        long off = p.getData(DateALiveMod.IMPLANTS_OFF) - p.level().getGameTime();
        if (implants && !out1 && off > 0) out.add(new Row("§6Implants reboot " + (off + 19) / 20 + "s", 0xFFFFAA33, -1, 0, -1));
    }

    public static void render(GuiGraphics g, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || !WizardProgress.isWizard(player)) return;
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        List<Row> rows = rows(player);
        int x = w - 118, y = h - 50 - rows.size() * 15;              // the text starts 14 left of the bars: 130 wide at most
        for (Row row : rows) {
            g.drawString(mc.font, row.text(), x - 14, y, row.colour());
            if (row.bar() >= 0) {
                g.fill(x, y + 10, x + 100, y + 13, 0xFF333344);
                g.fill(x, y + 10, x + (int) Math.round(100 * Mth.clamp(row.bar(), 0, 1)), y + 13, row.barColour());
                if (row.marker() >= 0) g.fill(x + (int) Math.round(100 * row.marker()), y + 9, x + (int) Math.round(100 * row.marker()) + 1, y + 14, 0xFFFFFFFF);
            }
            y += 15;
        }
        compass(g, mc, player, w);
    }

    /** The Reiryoku Scanner's compass: what's ahead along the strip, what's behind as arrows at its ends. */
    static void compass(GuiGraphics g, Minecraft mc, Player p, int screenW) {
        if (scanner.length < 4 || mc.level == null || mc.level.getGameTime() - scannerAt > SHOWN_TICKS) return;
        int cx = screenW / 2, y = 22, half = COMPASS_W / 2;
        g.fill(cx - half - 1, y - 1, cx + half + 1, y + 9, 0x80000000);
        g.fill(cx, y - 2, cx + 1, y + 10, 0x80FFFFFF);
        boolean nearestShown = false;
        for (int i = 0; i + 3 < scanner.length; i += 4) {
            int kind = Mth.clamp(scanner[i], 0, COLOURS.length - 1);
            double dx = scanner[i + 1], dz = scanner[i + 3];
            float yaw = (float) (Mth.atan2(-dx, dz) * (180.0 / Math.PI));
            float rel = Mth.wrapDegrees(yaw - p.getYRot());
            if (Math.abs(rel) <= 90) {
                int mx = cx + Math.round(rel / 90.0F * half);
                g.fill(mx - 1, y, mx + 2, y + 8, COLOURS[kind]);
                if (!nearestShown) {
                    int dist = (int) Math.round(Math.sqrt(dx * dx + scanner[i + 2] * (double) scanner[i + 2] + dz * dz));
                    g.drawCenteredString(mc.font, dist + "m", mx, y + 10, COLOURS[kind]);
                    nearestShown = true;
                }
            } else {
                g.drawString(mc.font, rel < 0 ? "◀" : "▶", rel < 0 ? cx - half - 8 : cx + half + 2, y, COLOURS[kind]);
            }
        }
    }
}
