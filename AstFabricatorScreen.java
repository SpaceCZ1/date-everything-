package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * The CR-Unit Fabricator window: the 9x9 grid with faint pictures of what the chosen recipe needs where, and beside it the
 * recipe (the arrows step through them, the double arrows a family at a time), what it needs (add-ons, a blueprint), its time
 * and power, the blueprint and output slots, Craft / Fill / Clear, what's in the way, the power bar and the add-ons there are.
 */
public class AstFabricatorScreen extends AbstractContainerScreen<AstFabricatorMenu> {
    static final int PANEL_X = 178, PANEL_RIGHT = 302, TITLE_Y = 34, FAMILY_Y = 46, NEEDS_Y = 58, BLUEPRINT_Y = 80, COST_Y = 92,
            BUTTONS_Y = 128, STATUS_Y = 152, POWER_Y = 176, ADDONS_Y = 186;
    static final String[] SHORT = {"Calibrator", "Forge", "Reactor", "Arm"};

    private final List<Button> controls = new ArrayList<>();

    public AstFabricatorScreen(AstFabricatorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 310;
        this.imageHeight = 280;
        this.inventoryLabelY = 182;
        this.inventoryLabelX = 8;
    }

    private void send(int action) {
        PacketDistributor.sendToServer(new FabricatorCraftPayload(this.menu.getBlockEntity().getBlockPos(), action));
    }

    private Button button(String text, int x, int y, int w, int h, int action) {
        Button b = this.addRenderableWidget(Button.builder(Component.literal(text), btn -> send(action)).bounds(this.leftPos + x, this.topPos + y, w, h).build());
        controls.add(b);
        return b;
    }

    @Override
    protected void init() {
        super.init();
        controls.clear();
        button("«", PANEL_X, 16, 16, 14, FabricatorCraftPayload.PREV_FAMILY);
        button("‹", PANEL_X + 18, 16, 16, 14, FabricatorCraftPayload.PREV);
        button("›", PANEL_RIGHT - 34, 16, 16, 14, FabricatorCraftPayload.NEXT);
        button("»", PANEL_RIGHT - 16, 16, 16, 14, FabricatorCraftPayload.NEXT_FAMILY);
        button("Craft", PANEL_X, BUTTONS_Y, 56, 18, FabricatorCraftPayload.CRAFT);
        button("Fill", PANEL_X + 58, BUTTONS_Y, 30, 18, FabricatorCraftPayload.FILL);
        button("Clear", PANEL_X + 90, BUTTONS_Y, 34, 18, FabricatorCraftPayload.CLEAR);      // (a button's text needs its width less 4)
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        boolean crafting = this.menu.isCrafting();
        for (int i = 0; i < controls.size(); i++) controls.get(i).active = !crafting && (i != 4 || this.menu.status().ready());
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
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0xFF373737);
            g.fill(sx, sy, sx + 17, sy + 17, 0xFFFFFFFF);
            g.fill(sx, sy, sx + 16, sy + 16, 0xFF8B8B8B);
        }

        // faint pictures of what the recipe needs in each empty grid slot, and of a blueprint when it needs one
        FabricatorRecipes.Recipe r = this.menu.recipe();
        if (r != null) {
            for (int i = 0; i < AstFabricatorBlockEntity.GRID; i++) {
                String id = r.at(i);
                if (id != null) ghost(g, i, AstFabricatorBlockEntity.item(id), 0xA07F9BAE);      // faint, a little blue: wanted here
            }
            ghost(g, AstFabricatorBlockEntity.OUTPUT, AstFabricatorBlockEntity.item(r.result()), 0xA08B8B8B);
        }
        if (this.menu.needsBlueprint()) ghost(g, AstFabricatorMenu.BLUEPRINT_SLOT, DateALiveMod.FABRICATOR_BLUEPRINT.get(), 0xA08B8B8B);

        // the arrow between the blueprint and the output: how far the craft has come
        int ax = x + AstFabricatorMenu.BLUEPRINT_X + 22, ay = y + AstFabricatorMenu.BLUEPRINT_Y + 5, aw = AstFabricatorMenu.OUTPUT_X - AstFabricatorMenu.BLUEPRINT_X - 28;
        g.fill(ax, ay, ax + aw, ay + 6, 0xFF4A4A4A);
        int done = this.menu.isCrafting() ? aw * this.menu.getCraftingProgress() / 100 : 0;
        if (done > 0) g.fill(ax, ay, ax + done, ay + 6, 0xFF3FA9E0);

        // power
        int px0 = x + PANEL_X, px1 = x + PANEL_RIGHT, py = y + POWER_Y;
        g.fill(px0 - 1, py - 1, px1 + 1, py + 6, 0xFF373737);
        g.fill(px0, py, px1, py + 5, 0xFF102030);
        int filled = (int) Math.min(px1 - px0, (long) this.menu.getEnergy() * (px1 - px0) / this.menu.getMaxEnergy());
        if (filled > 0) g.fill(px0, py, px0 + filled, py + 5, 0xFF00E0FF);
    }

    private void ghost(GuiGraphics g, int index, Item item, int veil) {
        Slot slot = this.menu.slots.get(index);
        if (slot.hasItem() || item == Items.AIR) return;
        int sx = this.leftPos + slot.x, sy = this.topPos + slot.y;
        g.renderItem(new ItemStack(item), sx, sy);
        g.fill(sx, sy, sx + 16, sy + 16, veil);
    }

    /** The lines about what the recipe needs: its add-ons, each green when it's there and red when not. */
    static List<String> addonLines(FabricatorRecipes.Recipe r, FabricatorShape.Addons present) {
        List<String> out = new ArrayList<>();
        if (r.addons().isEmpty()) {
            out.add("§8No add-ons needed");
            return out;
        }
        StringBuilder line = new StringBuilder();
        for (FabricatorRecipes.Addon a : FabricatorRecipes.Addon.values()) {
            if (!r.addons().contains(a)) continue;
            String part = (present.has(a) ? "§2✔ " : "§4✘ ") + SHORT[a.ordinal()];
            if (line.length() > 0 && line.length() + part.length() > 26) {
                out.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) line.append("  ");
            line.append(part);
        }
        out.add(line.toString());
        return out;
    }

    /** The recipe's family, and its tier when the family's name doesn't say it. */
    static String familyLine(FabricatorRecipes.Recipe r) {
        String f = r.family().title;
        return f.startsWith("Tier ") ? f : "Tier " + Wizards.roman(r.tier()) + ": " + f;
    }

    /** The status line, with the platform's count when it isn't built. */
    static String statusText(FabricatorRecipes.Status st, int wrong) {
        if (st == FabricatorRecipes.Status.NOT_BUILT && wrong > 0) return "Platform: " + wrong + " wrong";
        return FabricatorRecipes.text(st);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFF404040, false);
        FabricatorRecipes.Recipe r = this.menu.recipe();
        if (r == null) return;
        int w = PANEL_RIGHT - PANEL_X;
        String count = (Math.floorMod(this.menu.getSelected(), FabricatorRecipes.ALL.size()) + 1) + "/" + FabricatorRecipes.ALL.size();
        g.drawString(this.font, count, (PANEL_X + PANEL_RIGHT) / 2 - this.font.width(count) / 2, 19, 0xFF404040, false);
        g.drawString(this.font, this.font.plainSubstrByWidth(r.title(), w), PANEL_X, TITLE_Y, 0xFF1E4A66, false);
        g.drawString(this.font, this.font.plainSubstrByWidth(familyLine(r), w), PANEL_X, FAMILY_Y, 0xFF606060, false);
        int ly = NEEDS_Y;
        for (String line : addonLines(r, this.menu.addons())) {
            g.drawString(this.font, line, PANEL_X, ly, 0xFF404040, false);
            ly += 10;
        }
        boolean needs = this.menu.needsBlueprint();
        boolean in = this.menu.slots.get(AstFabricatorMenu.BLUEPRINT_SLOT).hasItem()
                && FabricatorBlueprintItem.family(this.menu.slots.get(AstFabricatorMenu.BLUEPRINT_SLOT).getItem()) == r.family();
        g.drawString(this.font, !needs ? "§8Blueprint: not needed" : in ? "§2✔ Blueprint in" : "§4✘ Blueprint needed", PANEL_X, BLUEPRINT_Y, 0xFF404040, false);
        g.drawString(this.font, this.menu.seconds() + "s · " + this.menu.fePerTick() + " FE/t", PANEL_X, COST_Y, 0xFF404040, false);

        FabricatorRecipes.Status st = this.menu.status();
        String text = this.menu.isCrafting() ? "Crafting... " + this.menu.getCraftingProgress() + "%" : statusText(st, this.menu.wrongSpots());
        int colour = st.ready() ? 0xFF2E8B3A : st == FabricatorRecipes.Status.BUSY ? 0xFF1E6A9A : 0xFFC03030;
        int sy = STATUS_Y;
        for (var part : this.font.split(Component.literal(text), w)) {
            g.drawString(this.font, part, PANEL_X, sy, colour, false);
            sy += 10;
        }

        FabricatorShape.Addons a = this.menu.addons();
        g.drawString(this.font, "Add-ons here:", PANEL_X, ADDONS_Y, 0xFF404040, false);
        int ay = ADDONS_Y + 11;
        for (FabricatorRecipes.Addon kind : FabricatorRecipes.Addon.values()) {
            boolean has = a.has(kind);
            String line = (has ? "§2● " : "§8○ ") + kind.title + (kind == FabricatorRecipes.Addon.ARM && a.arms() > 0 ? " ×" + a.arms() : "");
            g.drawString(this.font, line, PANEL_X, ay, 0xFF404040, false);
            ay += 10;
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);                          // draws the background (and renderBg) once: 1.21's render does
        this.renderTooltip(g, mouseX, mouseY);
        int x = this.leftPos, y = this.topPos;
        if (mouseX >= x + PANEL_X && mouseX < x + PANEL_RIGHT && mouseY >= y + POWER_Y - 1 && mouseY < y + POWER_Y + 6) {
            g.renderTooltip(this.font, Component.literal(String.format("%,d / %,d FE", this.menu.getEnergy(), this.menu.getMaxEnergy())), mouseX, mouseY);
        }
        FabricatorRecipes.Recipe r = this.menu.recipe();
        if (r == null) return;
        for (int i = 0; i < AstFabricatorBlockEntity.GRID; i++) {
            Slot slot = this.menu.slots.get(i);
            int sx = x + slot.x, sy = y + slot.y;
            if (r.at(i) != null && !slot.hasItem() && mouseX >= sx && mouseX < sx + 18 && mouseY >= sy && mouseY < sy + 18) {
                Component what = FabricatorRecipes.CONTAINER.equals(r.at(i)) ? Component.literal("a full Reiryoku Container")
                        : new ItemStack(AstFabricatorBlockEntity.item(r.at(i))).getHoverName();
                g.renderTooltip(this.font, Component.literal("§bNeeds: ").append(what), mouseX, mouseY);
            }
        }
        for (FabricatorRecipes.Addon kind : FabricatorRecipes.Addon.values()) {
            int ly = y + ADDONS_Y + 11 + kind.ordinal() * 10;
            if (mouseX >= x + PANEL_X && mouseX < x + PANEL_RIGHT && mouseY >= ly && mouseY < ly + 10) {
                g.renderTooltip(this.font, Component.literal(kind.title + ": " + FabricatorAddonBlock.about(kind)), mouseX, mouseY);
            }
        }
    }
}
