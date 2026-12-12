package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * The Steel Blast Furnace window, drawn with plain rectangles like the Coal Generator (no texture file needed).
 * render() only calls super.render: in 1.21 that already draws the background once, and drawing it twice breaks the blur.
 */
public class SteelFurnaceScreen extends AbstractContainerScreen<SteelFurnaceMenu> {
    public SteelFurnaceScreen(SteelFurnaceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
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

        // flame over the fuel slot: how much of the current fuel is left
        int fx = x + SteelFurnaceMenu.FUEL_X + 1, fy = y + SteelFurnaceMenu.FUEL_Y - 17;
        g.fill(fx, fy, fx + 14, fy + 14, 0xFF4A4A4A);
        int maxBurn = this.menu.maxBurn();
        int flame = maxBurn > 0 ? Math.round(this.menu.burn() * 14.0F / maxBurn) : 0;
        if (flame > 0) g.fill(fx, fy + 14 - flame, fx + 14, fy + 14, 0xFFFF7A00);

        // arrow: progress of the current ingot
        int ax = x + 88, ay = y + 36;
        g.fill(ax, ay + 5, ax + 22, ay + 11, 0xFF4A4A4A);
        int done = Math.round(this.menu.progress() * 22.0F / this.menu.cookTicks());
        if (done > 0) g.fill(ax, ay + 5, ax + done, ay + 11, 0xFFFFFFFF);
        g.fill(ax + 22, ay + 2, ax + 25, ay + 14, done >= 22 ? 0xFFFFFFFF : 0xFF4A4A4A);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        g.drawString(this.font, "Iron", SteelFurnaceMenu.INPUT_X - 1, SteelFurnaceMenu.INPUT_Y + 18, 0xFF404040, false);
        g.drawString(this.font, "Coal", SteelFurnaceMenu.CARBON_X - 1, SteelFurnaceMenu.CARBON_Y + 18, 0xFF404040, false);
        int wrong = this.menu.wrongSpots();
        if (wrong > 0) {
            g.drawString(this.font, wrong + (wrong == 1 ? " block wrong" : " blocks wrong"), 84, 58, 0xFFC03030, false);
        } else if (this.menu.burn() > 0) {
            g.drawString(this.font, "Smelting...", 90, 58, 0xFFB05000, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
        if (this.menu.wrongSpots() > 0 && mouseX >= this.leftPos + 84 && mouseX < this.leftPos + 170
                && mouseY >= this.topPos + 56 && mouseY < this.topPos + 68) {
            g.renderTooltip(this.font, this.font.split(Component.literal("Build a 3x3x3 cube of bricks behind this block, hollow in the middle "
                    + "and at the top center. Right-click the furnace to mark the wrong spots."), 180), mouseX, mouseY);
        }
    }
}
