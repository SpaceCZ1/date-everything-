package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * The Wizard Tree (the quick wheel's Wizard Tree button, for a Wizard): her level and experience, her unspent points, what
 * bandwidth she can handle against what her CR-Unit runs, the upgrades (buy a rank with +) and the techniques in the order they
 * open up (Learn, once her level allows it). Resign gives the License up (it asks first). Everything is checked again by the
 * server. CLIENT only.
 */
public class WizardTreeScreen extends Screen {
    static final int PANEL = 0xC0101420, WHITE = 0xFFFFFFFF, GREY = 0xFFAAAAAA, DIM = 0xFF666677, CYAN = 0xFF88DDFF, GOLD = 0xFFFFD866,
            GREEN = 0xFF88EE99, RED = 0xFFFF6666, BUTTON = 0xFF003355, BUTTON_OVER = 0xFF0077AA, BAR = 0xFF333344, XP = 0xFF55AAFF;
    static final int ROW = 16;

    private int left, top, colW;
    private boolean resignArmed;

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!WizardProgress.isWizard(mc.player)) {
            mc.player.displayClientMessage(Component.literal("§7Only a licensed Wizard has a Wizard Tree (a Realizer License makes you one)."), true);
            return;
        }
        mc.setScreen(new WizardTreeScreen());
    }

    WizardTreeScreen() {
        super(Component.literal("Wizard Tree"));
    }

    @Override
    protected void init() {
        this.colW = Math.min(210, (this.width - 30) / 2);
        this.left = (this.width - 2 * colW - 10) / 2;
        this.top = 26;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private Player player() {
        return Minecraft.getInstance().player;
    }

    // ================================================================================================================ layout
    int columnsY() { return top + 46; }
    int upgradeY(int i) { return columnsY() + 14 + i * 20; }
    int techniqueY(int i) { return columnsY() + 14 + i * ROW; }
    int plusX() { return left + colW - 22; }
    int learnX() { return left + colW + 10 + colW - 64; }
    int doneY() { return this.height - 24; }
    int resignX() { return left; }

    /** The line about bandwidth: what she can handle, what her CR-Unit runs, what she's running. */
    static String bandwidthLine(Player p) {
        int you = WizardProgress.capacity(p), suit = WizardSuit.suitBandwidth(p);
        if (suit == 0) return "You can handle " + you + " bandwidth · no Wiring Suit on";
        return "Bandwidth: you " + you + " · suit " + suit + " · running " + WizardSuit.used(p) + "/" + Math.min(you, suit);
    }

    // ================================================================================================================ drawing
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        Player p = player();
        g.drawCenteredString(this.font, "Wizard Tree", this.width / 2, 10, CYAN);
        if (p == null || !WizardProgress.isWizard(p)) {
            g.drawCenteredString(this.font, "You aren't a Wizard.", this.width / 2, 40, GREY);
            drawButtons(g, mouseX, mouseY, false);
            return;
        }
        Wizards.Rules r = WizardProgress.rules(p);
        WizardTree t = WizardProgress.tree(p);

        int hy = top;
        g.fill(left, hy, left + 2 * colW + 10, hy + 42, PANEL);
        if (!r.enabled()) {
            g.drawString(this.font, "Wizard  ·  everything unlocked", left + 6, hy + 5, WHITE);
            g.drawString(this.font, "Wizard progression is off in this world: every technique is yours.", left + 6, hy + 17, GREY);
        } else {
            int need = Wizards.xpToNext(t.level(), r.leveling());
            g.drawString(this.font, "Wizard  ·  Level " + t.level() + (need == 0 ? " (top)" : ""), left + 6, hy + 5, WHITE);
            String pts = t.points() + (t.points() == 1 ? " point" : " points");
            g.drawString(this.font, pts, left + 2 * colW + 4 - this.font.width(pts), hy + 5, t.points() > 0 ? GOLD : GREY);
            int bw = 2 * colW - 2;
            g.fill(left + 6, hy + 16, left + 6 + bw, hy + 20, BAR);
            g.fill(left + 6, hy + 16, left + 6 + (need > 0 ? (int) (bw * Math.min(1.0, t.xp() / (double) need)) : bw), hy + 20, XP);
            g.drawString(this.font, need > 0 ? t.xp() + " / " + need + " XP (fight with Realizer weapons, use techniques)" : "Top level", left + 6, hy + 22, GREY);
        }
        g.drawString(this.font, bandwidthLine(p), left + 6, hy + 32, CYAN);

        drawUpgrades(g, p, t, r, mouseX, mouseY);
        drawTechniques(g, p, t, r, mouseX, mouseY);
        drawButtons(g, mouseX, mouseY, true);
    }

    private void drawUpgrades(GuiGraphics g, Player p, WizardTree t, Wizards.Rules r, int mouseX, int mouseY) {
        int y0 = columnsY();
        g.fill(left, y0, left + colW, y0 + 14 + 6 * 20 + 4, PANEL);
        g.drawString(this.font, "Upgrades" + (r.enabled() ? "  (" + r.tree().rankCost() + (r.tree().rankCost() == 1 ? " point" : " points") + " a rank)" : ""),
                left + 6, y0 + 3, GOLD);
        Wizards.Branch hovered = null;
        for (Wizards.Branch b : Wizards.Branch.values()) {
            int y = upgradeY(b.ordinal()), rank = WizardProgress.rank(p, b), max = r.tree().maxRank();
            g.drawString(this.font, b.title, left + 6, y, WHITE);
            for (int k = 0; k < max && k < 20; k++) g.fill(left + 6 + k * 7, y + 10, left + 11 + k * 7, y + 14, k < rank ? XP : BAR);
            int amount = rank * r.tree().perRank(b);
            g.drawString(this.font, amount == 0 ? b.effect(0) : b.effect(amount), left + 8 + Math.min(max, 20) * 7, y + 8, amount > 0 ? GREEN : DIM);
            if (r.enabled() && rank < max) {
                boolean can = t.canUpgrade(b, r) == WizardTree.Result.OK, over = inside(mouseX, mouseY, plusX(), y, 16, 14);
                g.fill(plusX(), y, plusX() + 16, y + 14, can ? (over ? BUTTON_OVER : BUTTON) : BAR);
                g.drawCenteredString(this.font, "+", plusX() + 8, y + 3, can ? WHITE : DIM);
                if (over) hovered = b;
            }
        }
        if (hovered != null) g.renderTooltip(this.font, Component.literal(hovered.effect(r.tree().perRank(hovered)) + " a rank"), mouseX, mouseY);
    }

    private void drawTechniques(GuiGraphics g, Player p, WizardTree t, Wizards.Rules r, int mouseX, int mouseY) {
        int x0 = left + colW + 10, y0 = columnsY();
        g.fill(x0, y0, x0 + colW, y0 + 14 + 6 * ROW + 4, PANEL);
        g.drawString(this.font, "Techniques  (paid in heat)", x0 + 6, y0 + 3, GOLD);
        Wizards.Technique hovered = null;
        for (Wizards.Technique tech : Wizards.Technique.values()) {
            int y = techniqueY(tech.ordinal());
            boolean known = WizardProgress.knows(p, tech);
            int need = Wizards.requiredLevel(tech, r.tree()), cost = Wizards.cost(tech, r.tree());
            g.drawString(this.font, this.font.plainSubstrByWidth(tech.title, colW - 76), x0 + 6, y + 3, known ? GREEN : t.level() >= need ? WHITE : DIM);
            if (known) {
                g.drawString(this.font, "Known", learnX() + 14, y + 3, GREEN);
            } else if (t.level() < need) {
                g.drawString(this.font, "Level " + need, learnX() + 8, y + 3, DIM);
            } else {
                boolean can = t.canLearn(tech, r) == WizardTree.Result.OK, over = inside(mouseX, mouseY, learnX(), y, 58, 12);
                g.fill(learnX(), y, learnX() + 58, y + 12, can ? (over ? BUTTON_OVER : BUTTON) : BAR);
                g.drawCenteredString(this.font, "Learn " + cost + "pt", learnX() + 29, y + 2, can ? WHITE : DIM);
            }
            if (inside(mouseX, mouseY, x0 + 6, y, colW - 76, ROW)) hovered = tech;
        }
        if (hovered != null) g.renderComponentTooltip(this.font, about(hovered, r), mouseX, mouseY);
    }

    /** What a technique does, for its tooltip. */
    static List<Component> about(Wizards.Technique t, Wizards.Rules r) {
        Wizards.Techniques tr = r.techniques();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("§b" + t.title));
        lines.add(Component.literal("§7" + switch (t) {
            case VENT -> "Dumps " + tr.ventPercent() + "% of your suit's top heat (and your weapons'); modules off for " + tr.ventSeconds() + "s.";
            case BURST -> "A thruster dash where you look.";
            case PULSE -> "Everything within " + tr.pulseRadius() + " blocks glows for " + tr.pulseSeconds() + "s.";
            case BIND -> "Holds everything within " + tr.bindRadius() + " blocks for " + tr.bindSeconds() + "s.";
            case OVERDRIVE -> tr.overdriveSeconds() + "s of weapons that don't heat, +" + tr.overdriveDamage() + "% damage; then +" + tr.overdriveAfterHeat() + " suit heat.";
            case CRUSH -> tr.crushDamage() + " damage to everything within " + tr.crushRadius() + " blocks, thrown back.";
        }));
        lines.add(Component.literal("§6" + (tr.heat(t) > 0 ? "+" + tr.heat(t) + " heat · " : "") + tr.cooldown(t) + "s recharge"
                + (t.needs == null ? " · works while overheated" : " · needs " + t.needs.title)));
        return lines;
    }

    private void drawButtons(GuiGraphics g, int mouseX, int mouseY, boolean resign) {
        boolean over = inside(mouseX, mouseY, this.width / 2 - 40, doneY(), 80, 18);
        g.fill(this.width / 2 - 40, doneY(), this.width / 2 + 40, doneY() + 18, over ? BUTTON_OVER : BUTTON);
        g.drawCenteredString(this.font, "Done", this.width / 2, doneY() + 5, WHITE);
        if (!resign) return;
        boolean overR = inside(mouseX, mouseY, resignX(), doneY(), 70, 18);
        g.fill(resignX(), doneY(), resignX() + 70, doneY() + 18, resignArmed ? 0xFF882222 : overR ? 0xFF553333 : BAR);
        g.drawCenteredString(this.font, resignArmed ? "Sure? Click" : "Resign", resignX() + 35, doneY() + 5, resignArmed ? WHITE : RED);
        if (overR) g.renderTooltip(this.font, Component.literal(resignArmed ? "Click again to give up your Realizer License."
                : "Give up your Realizer License (asks first)."), mouseX, mouseY);
    }

    // ================================================================================================================ clicks
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int mx = (int) mouseX, my = (int) mouseY;
        if (inside(mx, my, this.width / 2 - 40, doneY(), 80, 18)) {
            this.onClose();
            return true;
        }
        Player p = player();
        if (p == null || !WizardProgress.isWizard(p)) return super.mouseClicked(mouseX, mouseY, button);
        if (inside(mx, my, resignX(), doneY(), 70, 18)) {
            if (resignArmed) {
                PacketDistributor.sendToServer(new WizardActionPayload(WizardProgress.RESIGN, ""));
                this.onClose();
            } else {
                resignArmed = true;
            }
            return true;
        }
        resignArmed = false;
        Wizards.Rules r = WizardProgress.rules(p);
        WizardTree t = WizardProgress.tree(p);
        for (Wizards.Branch b : Wizards.Branch.values()) {
            if (inside(mx, my, plusX(), upgradeY(b.ordinal()), 16, 14) && t.canUpgrade(b, r) == WizardTree.Result.OK) {
                PacketDistributor.sendToServer(new WizardActionPayload(WizardProgress.UPGRADE, b.name()));
                return true;
            }
        }
        for (Wizards.Technique tech : Wizards.Technique.values()) {
            if (inside(mx, my, learnX(), techniqueY(tech.ordinal()), 58, 12) && t.canLearn(tech, r) == WizardTree.Result.OK) {
                PacketDistributor.sendToServer(new WizardActionPayload(WizardProgress.LEARN, tech.name()));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
