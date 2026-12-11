package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * The CR-Unit Loadout window, drawn with plain rectangles like the furnace (no texture file). Each socket says what's in it
 * and what it costs; empty ones show a faint tier I module of their kind. Below, the bandwidth the modules use against what
 * she can run (her CR-Unit's and her own, the smaller one counts), and what's wrong if anything is. CLIENT only.
 */
public class WizardLoadoutScreen extends AbstractContainerScreen<WizardLoadoutMenu> {
    static final int LABEL_X = 28, COST_RIGHT = 168, RUN_Y = 122, BAR_Y = 132, BAR_H = 5, INFO_Y = 140;
    static final String[] SHORT = {"Flight", "Territory", "Overclock", "Scanner"};

    public WizardLoadoutScreen(WizardLoadoutMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 244;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    private Player player() {
        return this.menu.player();
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos, y = this.topPos;
        g.fill(x - 1, y - 1, x + this.imageWidth + 1, y + this.imageHeight + 1, 0xFF000000);
        g.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFFC6C6C6);
        g.fill(x, y, x + this.imageWidth, y + 1, 0xFFFFFFFF);
        g.fill(x, y, x + 1, y + this.imageHeight, 0xFFFFFFFF);
        g.fill(x + 1, y + this.imageHeight - 1, x + this.imageWidth, y + this.imageHeight, 0xFF555555);
        g.fill(x + this.imageWidth - 1, y + 1, x + this.imageWidth, y + this.imageHeight, 0xFF555555);
        for (Slot slot : this.menu.slots) {
            int sx = x + slot.x, sy = y + slot.y;
            boolean own = slot.index < WizardLoadoutMenu.OWN;
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, own ? 0xFF1E4A66 : 0xFF373737);
            g.fill(sx, sy, sx + 17, sy + 17, 0xFFFFFFFF);
            g.fill(sx, sy, sx + 16, sy + 16, own ? 0xFF7F9BAE : 0xFF8B8B8B);
        }
        // faint tier I modules in the empty sockets, a faint coil in the coil slot
        for (Wizards.Kind k : Wizards.Kind.values()) ghost(g, k.ordinal(), WizardLoadoutMenu.module(k, 1));
        ghost(g, WizardLoadoutMenu.COIL, DateALiveMod.BANDWIDTH_COIL.get());

        // the bandwidth bar: used against what she runs
        Player p = player();
        int run = WizardSuit.bandwidth(p), used = WizardSuit.used(p);
        int bx0 = x + 8, bx1 = x + COST_RIGHT, by = y + BAR_Y;
        g.fill(bx0 - 1, by - 1, bx1 + 1, by + BAR_H + 1, 0xFF373737);
        g.fill(bx0, by, bx1, by + BAR_H, 0xFF20303A);
        int cap = Math.max(1, Math.max(run, used));
        int fill = (bx1 - bx0) * Math.min(used, cap) / cap;
        if (fill > 0) g.fill(bx0, by, bx0 + fill, by + BAR_H, used > run ? 0xFFD03030 : 0xFF3FA9E0);
        if (run < cap) {
            int at = bx0 + (bx1 - bx0) * run / cap;
            g.fill(at, by - 2, at + 1, by + BAR_H + 2, 0xFFFFE060);
        }
    }

    private void ghost(GuiGraphics g, int index, Item item) {
        Slot slot = this.menu.slots.get(index);
        if (slot.hasItem() || item == Items.AIR) return;
        int sx = this.leftPos + slot.x, sy = this.topPos + slot.y;
        g.renderItem(new ItemStack(item), sx, sy);
        g.fill(sx, sy, sx + 16, sy + 16, 0xA07F9BAE);
    }

    /** What a socket's line says: "Flight II" and its cost, or "Flight: empty". */
    static String socketText(Wizards.Kind k, int tier) {
        return tier == 0 ? SHORT[k.ordinal()] + ": empty" : SHORT[k.ordinal()] + " " + Wizards.roman(tier);
    }

    /** The line under the bar: what's wrong, or where the numbers come from. */
    static String info(Player p) {
        if (!WizardProgress.isWizard(p)) return "§cYou aren't a Wizard.";
        if (WizardSuit.overloaded(p)) return "§cOverloaded: nothing runs";
        if (WizardSuit.locked(p)) return "§cOverheated: cooling down";
        int off = WizardSuit.offline(p);
        if (off > 0) return "§6Recalibrating... " + (off + 19) / 20 + "s";
        return "§8Suit " + WizardSuit.suitBandwidth(p) + " · You " + WizardProgress.capacity(p);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        Player p = player();
        Wizards.Rules r = WizardProgress.rules(p);
        Loadout l = WizardSuit.loadout(WizardSuit.suit(p));
        for (Wizards.Kind k : Wizards.Kind.values()) {
            int tier = l.tier(k), sy = WizardLoadoutMenu.SOCKET_Y + k.ordinal() * WizardLoadoutMenu.SOCKET_GAP + 4;
            boolean proto = tier > 0 && l.prototype(k) != null;
            g.drawString(this.font, proto ? "Prototype " + Wizards.roman(tier) : socketText(k, tier), LABEL_X, sy, tier == 0 ? 0xFF707070 : proto ? 0xFF7A2E8B : 0xFF1E4A66, false);
            if (tier > 0) {
                String cost = String.valueOf(l.cost(k, r.bandwidth()));
                g.drawString(this.font, cost, COST_RIGHT - this.font.width(cost), sy, 0xFF404040, false);
            }
        }
        int max = Wizards.maxCoils(WizardSuit.suitModel(p), r.bandwidth());
        g.drawString(this.font, "Coils " + l.coils() + "/" + max + " · +" + r.bandwidth().coil() + " each", LABEL_X, WizardLoadoutMenu.COIL_Y + 4, 0xFF404040, false);
        int run = WizardSuit.bandwidth(p), used = l.used(r.bandwidth());
        g.drawString(this.font, "Bandwidth " + used + " / " + run, 8, RUN_Y, used > run ? 0xFFC03030 : 0xFF2E6B8B, false);
        String info = info(p);
        g.drawString(this.font, info, 8, INFO_Y, 0xFF404040, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
        Player p = player();
        Wizards.Rules r = WizardProgress.rules(p);
        Loadout l = WizardSuit.loadout(WizardSuit.suit(p));
        for (Wizards.Kind k : Wizards.Kind.values()) {
            int sy = this.topPos + WizardLoadoutMenu.SOCKET_Y + k.ordinal() * WizardLoadoutMenu.SOCKET_GAP;
            if (mouseX >= this.leftPos + LABEL_X && mouseX < this.leftPos + COST_RIGHT && mouseY >= sy && mouseY < sy + 16) {
                List<Component> lines = new ArrayList<>();
                lines.add(Component.literal("§b" + k.title));
                if (l.prototype(k) != null && l.tier(k) > 0) {
                    Prototypes.ModuleStats m = Prototypes.module(l.prototype(k), PrototypeWeaponItem.statRules());
                    lines.add(Component.literal("§d▶ Prototype: tier " + Wizards.roman(m.tier()) + " at " + m.effect() + "%, " + m.heat() + "% heat, "
                            + l.cost(k, r.bandwidth()) + " bandwidth"));
                }
                for (int t = 1; t <= 3; t++) {
                    lines.add(Component.literal((l.tier(k) == t ? "§f▶ " : "§7  ") + Wizards.roman(t) + " (" + Wizards.moduleCost(k, t, r.bandwidth()) + "): "
                            + Wizards.describe(k, t, r)));
                }
                g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            }
        }
        int by = this.topPos + BAR_Y;
        if (mouseX >= this.leftPos + 8 && mouseX < this.leftPos + COST_RIGHT && mouseY >= by - 2 && mouseY < by + BAR_H + 2) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("§bRealizer Bandwidth"));
            lines.add(Component.literal("§7Your CR-Unit runs " + WizardSuit.suitBandwidth(p) + " (its pieces and coils)."));
            lines.add(Component.literal("§7You can handle " + WizardProgress.capacity(p) + " (your level and Realizer Capacity)."));
            lines.add(Component.literal("§7The smaller counts: " + WizardSuit.bandwidth(p) + "."));
            g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
    }
}
