package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * The Spirit Tree (the quick wheel's Spirit Tree button): one tab for each of your spirit powers. Each shows its level and experience, its unspent points,
 * the upgrades (buy a rank with +) and its skills in the order they open up (Learn, once your level allows it), and, for your
 * own spirit, your astral dress's tier and condition. Everything you do here is checked again by the server. CLIENT only.
 */
public class SpiritTreeScreen extends Screen {
    private static final int PANEL = 0xC0101018, BORDER = 0xFF6A4C8C, WHITE = 0xFFFFFFFF, GREY = 0xFFAAAAAA, DIM = 0xFF666677, PINK = 0xFFFF88DD,
            GOLD = 0xFFFFD866, GREEN = 0xFF88EE99, BUTTON = 0xFF550055, BUTTON_OVER = 0xFFAA00AA, BAR = 0xFF333344, XP = 0xFFAA66FF;
    private static final int ROW = 14;

    private int tab;
    private int scroll;
    private int left, top, colW, skillsTop, skillsBottom;

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (SpiritProgress.powers(mc.player).isEmpty()) {
            mc.player.displayClientMessage(Component.literal("§7Only a spirit, or someone who sealed one, has a Spirit Tree."), true);
            return;
        }
        mc.setScreen(new SpiritTreeScreen());
    }

    SpiritTreeScreen() {
        super(Component.literal("Spirit Tree"));
    }

    @Override
    protected void init() {
        this.colW = Math.min(210, (this.width - 30) / 2);
        this.left = (this.width - 2 * colW - 10) / 2;
        this.top = 30;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private Player player() {
        return Minecraft.getInstance().player;
    }

    private List<Progression.Power> powers() {
        Player p = player();
        return p == null ? List.of() : SpiritProgress.powers(p);
    }

    private String spirit() {
        List<Progression.Power> pw = powers();
        if (pw.isEmpty()) return null;
        if (tab >= pw.size()) tab = 0;
        return pw.get(tab).spirit();
    }

    // ================================================================================================================ layout
    private int tabX(int i, int n) {
        int w = Math.min(90, (2 * colW + 10) / Math.max(1, n));
        return left + i * w;
    }

    private int tabW(int n) {
        return Math.min(90, (2 * colW + 10) / Math.max(1, n)) - 4;
    }

    private int headerY() {
        return powers().size() > 1 ? top + 18 : top;
    }

    private int columnsY() {
        return headerY() + 44;
    }

    private int upgradeY(int i) {
        return columnsY() + 14 + i * 20;
    }

    private int plusX() {
        return left + colW - 22;
    }

    private int learnX() {
        return left + colW + 10 + colW - 64;
    }

    private int doneY() {
        return this.height - 24;
    }

    // ================================================================================================================ drawing
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        Player p = player();
        String spirit = spirit();
        g.drawCenteredString(this.font, "Spirit Tree", this.width / 2, 10, PINK);
        if (p == null || spirit == null) {
            g.drawCenteredString(this.font, "You have no spirit powers.", this.width / 2, 40, GREY);
            drawDone(g, mouseX, mouseY);
            return;
        }
        Progression.Rules r = SpiritProgress.rules(p);
        SpiritTree t = SpiritProgress.tree(p, spirit);

        List<Progression.Power> pw = powers();
        if (pw.size() > 1) {
            for (int i = 0; i < pw.size(); i++) {
                int x = tabX(i, pw.size()), w = tabW(pw.size());
                boolean on = i == tab, over = inside(mouseX, mouseY, x, top, w, 14);
                g.fill(x, top, x + w, top + 14, on ? BUTTON_OVER : over ? 0xFF770077 : BAR);
                g.drawCenteredString(this.font, SpiritProgress.name(pw.get(i).spirit()), x + w / 2, top + 3, on ? WHITE : GREY);
            }
        }

        // the header: level, experience, points; her dress
        int hy = headerY();
        g.fill(left, hy, left + 2 * colW + 10, hy + 40, PANEL);
        String head = SpiritProgress.name(spirit) + (pw.get(tab).weight() < 1 ? (pw.get(tab).weight() == 0.5 ? "  (Resonance partner)" : "  (sealed)") : "");
        if (!r.enabled()) {
            g.drawString(this.font, head + "  ·  everything unlocked", left + 6, hy + 5, WHITE);
            g.drawString(this.font, "Progression is off in this world: every skill and upgrade is yours.", left + 6, hy + 17, GREY);
        } else {
            int need = Progression.xpToNext(t.level(), r.leveling());
            g.drawString(this.font, head + "  ·  Level " + t.level() + (need == 0 ? " (top)" : ""), left + 6, hy + 5, WHITE);
            String pts = t.points() + (t.points() == 1 ? " point" : " points");
            g.drawString(this.font, pts, left + 2 * colW + 4 - this.font.width(pts), hy + 5, t.points() > 0 ? GOLD : GREY);
            int bw = 2 * colW - 2;
            g.fill(left + 6, hy + 16, left + 6 + bw, hy + 20, BAR);
            if (need > 0) g.fill(left + 6, hy + 16, left + 6 + (int) (bw * Math.min(1.0, t.xp() / (double) need)), hy + 20, XP);
            else g.fill(left + 6, hy + 16, left + 6 + bw, hy + 20, XP);
            g.drawString(this.font, need > 0 ? t.xp() + " / " + need + " XP (use her skills to gain more)" : "Top level", left + 6, hy + 22, GREY);
        }
        if (spirit.equals(p.getData(DateALiveMod.SPIRIT_TYPE)) && p.getData(DateALiveMod.SEALED_SPIRITS).isEmpty() && AstralDressItem.pieces(spirit) != null) {
            Progression.Tier tier = SpiritProgress.tier(p);
            String next = !r.enabled() || tier == Progression.Tier.HIGH ? "" : "  (" + (tier == Progression.Tier.BASIC ? "Middle at level " + r.dress().middleLevel()
                    : "High at level " + r.dress().highLevel()) + ")";
            String cond = SpiritProgress.torn(p) ? "§ctorn, mending " + (p.getData(DateALiveMod.DRESS_REPAIR) + 19) / 20 + "s"
                    : SpiritProgress.integrity(p) + "/" + SpiritProgress.maxIntegrity(p);
            g.drawString(this.font, AstralDresses.kind(spirit) + ": " + tier.title + " tier" + next + "  ·  " + cond, left + 6, hy + 31, PINK);
        }

        drawUpgrades(g, p, spirit, t, r, mouseX, mouseY);
        drawSkills(g, p, spirit, t, r, mouseX, mouseY);
        drawDone(g, mouseX, mouseY);
    }

    private void drawUpgrades(GuiGraphics g, Player p, String spirit, SpiritTree t, Progression.Rules r, int mouseX, int mouseY) {
        int y0 = columnsY();
        g.fill(left, y0, left + colW, y0 + 14 + 6 * 20 + 4, PANEL);
        g.drawString(this.font, "Upgrades" + (r.enabled() ? "  (" + r.tree().rankCost() + (r.tree().rankCost() == 1 ? " point" : " points") + " a rank)" : ""), left + 6, y0 + 3, GOLD);
        Progression.Branch hovered = null;
        for (Progression.Branch b : Progression.Branch.values()) {
            int y = upgradeY(b.ordinal());
            int rank = SpiritProgress.rank(p, spirit, b), max = r.tree().maxRank();
            g.drawString(this.font, b.title, left + 6, y, WHITE);
            for (int k = 0; k < max; k++) g.fill(left + 6 + k * 7, y + 10, left + 11 + k * 7, y + 14, k < rank ? XP : BAR);
            int pct = rank * r.tree().perRank(b);
            String eff = (pct == 0 ? "" : b.lowers() ? "-" : "+") + pct + "% " + b.what;
            g.drawString(this.font, eff, left + 8 + max * 7, y + 8, pct > 0 ? GREEN : DIM);
            if (r.enabled() && rank < max) {
                boolean can = t.canUpgrade(b, r) == SpiritTree.Result.OK, over = inside(mouseX, mouseY, plusX(), y, 16, 14);
                g.fill(plusX(), y, plusX() + 16, y + 14, can ? (over ? BUTTON_OVER : BUTTON) : BAR);
                g.drawCenteredString(this.font, "+", plusX() + 8, y + 3, can ? WHITE : DIM);
                if (over) hovered = b;
            }
        }
        if (hovered != null) {
            int each = r.tree().perRank(hovered);
            g.renderTooltip(this.font, Component.literal((hovered.lowers() ? "-" : "+") + each + "% " + hovered.what + " a rank"), mouseX, mouseY);
        }
    }

    private void drawSkills(GuiGraphics g, Player p, String spirit, SpiritTree t, Progression.Rules r, int mouseX, int mouseY) {
        int x0 = left + colW + 10, y0 = columnsY();
        this.skillsTop = y0 + 14;
        this.skillsBottom = doneY() - 6;
        g.fill(x0, y0, x0 + colW, skillsBottom + 2, PANEL);
        g.drawString(this.font, "Skills", x0 + 6, y0 + 3, GOLD);
        List<String> order = Progression.order(spirit);
        int visible = Math.max(1, (skillsBottom - skillsTop) / ROW);
        scroll = Math.max(0, Math.min(scroll, order.size() - visible));
        for (int i = scroll; i < order.size() && i < scroll + visible; i++) {
            String skill = order.get(i);
            int y = skillsTop + (i - scroll) * ROW;
            boolean known = SpiritProgress.knows(p, spirit, skill);
            int need = Progression.requiredLevel(spirit, skill, r.tree()), cost = Progression.cost(spirit, skill, r.tree());
            String shown = this.font.plainSubstrByWidth(skill, colW - 76);
            g.drawString(this.font, shown, x0 + 6, y + 3, known ? GREEN : t.level() >= need ? WHITE : DIM);
            if (known) {
                g.drawString(this.font, "Known", learnX() + 14, y + 3, GREEN);
            } else if (t.level() < need) {
                g.drawString(this.font, "Level " + need, learnX() + 8, y + 3, DIM);
            } else {
                boolean can = t.canLearn(spirit, skill, r) == SpiritTree.Result.OK, over = inside(mouseX, mouseY, learnX(), y, 58, 12);
                g.fill(learnX(), y, learnX() + 58, y + 12, can ? (over ? BUTTON_OVER : BUTTON) : BAR);
                g.drawCenteredString(this.font, "Learn " + cost + "pt", learnX() + 29, y + 2, can ? WHITE : DIM);
            }
        }
        if (order.size() > visible) {
            g.drawString(this.font, (scroll > 0 ? "▲ " : "  ") + (scroll + visible < order.size() ? "▼" : ""), x0 + colW - 22, y0 + 3, GREY);
        }
    }

    private void drawDone(GuiGraphics g, int mouseX, int mouseY) {
        boolean over = inside(mouseX, mouseY, this.width / 2 - 40, doneY(), 80, 18);
        g.fill(this.width / 2 - 40, doneY(), this.width / 2 + 40, doneY() + 18, over ? BUTTON_OVER : BUTTON);
        g.drawCenteredString(this.font, "Done", this.width / 2, doneY() + 5, WHITE);
    }

    // ================================================================================================================ clicks
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int mx = (int) mouseX, my = (int) mouseY;
        Player p = player();
        String spirit = spirit();
        if (inside(mx, my, this.width / 2 - 40, doneY(), 80, 18)) {
            this.onClose();
            return true;
        }
        if (p == null || spirit == null) return super.mouseClicked(mouseX, mouseY, button);
        List<Progression.Power> pw = powers();
        if (pw.size() > 1) {
            for (int i = 0; i < pw.size(); i++) {
                if (inside(mx, my, tabX(i, pw.size()), top, tabW(pw.size()), 14)) {
                    tab = i;
                    scroll = 0;
                    return true;
                }
            }
        }
        Progression.Rules r = SpiritProgress.rules(p);
        SpiritTree t = SpiritProgress.tree(p, spirit);
        for (Progression.Branch b : Progression.Branch.values()) {
            if (inside(mx, my, plusX(), upgradeY(b.ordinal()), 16, 14) && t.canUpgrade(b, r) == SpiritTree.Result.OK) {
                PacketDistributor.sendToServer(new SpiritTreeActionPayload(spirit, false, b.name()));
                return true;
            }
        }
        List<String> order = Progression.order(spirit);
        for (int i = scroll; i < order.size(); i++) {
            int y = skillsTop + (i - scroll) * ROW;
            if (y + ROW > skillsBottom) break;
            if (inside(mx, my, learnX(), y, 58, 12) && t.canLearn(spirit, order.get(i), r) == SpiritTree.Result.OK) {
                PacketDistributor.sendToServer(new SpiritTreeActionPayload(spirit, true, order.get(i)));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            scroll = Math.max(0, scroll - (int) Math.signum(scrollY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
