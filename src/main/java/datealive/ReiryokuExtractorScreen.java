package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Fissure Extractor's window, drawn with plain rectangles: the fissure's Reiryoku (a purple bar, and when it's full again), the
 * container going in, an arrow filling as the container fills, the full ones out, the power, and what it's doing.
 */
public class ReiryokuExtractorScreen extends AbstractContainerScreen<ReiryokuExtractorMenu> {
    static final int TEXT_RIGHT = 168, FISSURE_Y = 18, FISSURE_BAR_Y = 28, AMOUNT_Y = 36, ARROW_Y = 53, FILL_Y = 68, POWER_Y = 80, STATUS_Y = 88;

    public ReiryokuExtractorScreen(ReiryokuExtractorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 196;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    /** "full in 13 min", "full", "doesn't refill". */
    static String whenFull(int seconds) {
        return seconds == 0 ? "full" : seconds < 0 ? "doesn't refill" : "full in " + Reiryoku.duration(seconds * 20L);
    }

    /** What's under the arrow: the container being filled, or nothing. */
    static String fillText(int filling, int capacity) {
        return filling < 0 ? "" : Reiryoku.containerText(filling, capacity);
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
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, slot.index < ReiryokuExtractorMenu.OWN ? 0xFF4A2A6A : 0xFF373737);
            g.fill(sx, sy, sx + 17, sy + 17, 0xFFFFFFFF);
            g.fill(sx, sy, sx + 16, sy + 16, 0xFF8B8B8B);
        }
        // a faint container in the empty input slot
        Slot in = this.menu.slots.get(ReiryokuExtractorBlockEntity.IN);
        if (!in.hasItem()) {
            g.renderItem(new ItemStack(DateALiveMod.REIRYOKU_CONTAINER_ITEM.get()), x + in.x, y + in.y);
            g.fill(x + in.x, y + in.y, x + in.x + 16, y + in.y + 16, 0xA08B8B8B);
        }
        // the fissure
        int bx0 = x + 8, bx1 = x + TEXT_RIGHT, by = y + FISSURE_BAR_Y;
        g.fill(bx0 - 1, by - 1, bx1 + 1, by + 6, 0xFF373737);
        g.fill(bx0, by, bx1, by + 5, 0xFF1A1026);
        int cap = this.menu.fissureCapacity();
        if (cap > 0) {
            int w = (int) Math.min(bx1 - bx0, (long) this.menu.fissureCharge() * (bx1 - bx0) / cap);
            if (w > 0) g.fill(bx0, by, bx0 + w, by + 5, 0xFFB070FF);
        }
        // the arrow: how full the container being filled is
        int ax0 = x + ReiryokuExtractorMenu.IN_X + 22, ax1 = x + ReiryokuExtractorMenu.OUT_X - 6, ay = y + ARROW_Y;
        g.fill(ax0, ay, ax1, ay + 6, 0xFF4A4A4A);
        int filling = this.menu.filling();
        if (filling > 0) g.fill(ax0, ay, ax0 + (int) ((long) (ax1 - ax0) * Math.min(filling, this.menu.containerCapacity()) / this.menu.containerCapacity()), ay + 6, 0xFFB070FF);
        // power
        int py = y + POWER_Y;
        g.fill(bx0 - 1, py - 1, bx1 + 1, py + 5, 0xFF373737);
        g.fill(bx0, py, bx1, py + 4, 0xFF102030);
        int pw = (int) Math.min(bx1 - bx0, (long) this.menu.energy() * (bx1 - bx0) / this.menu.maxEnergy());
        if (pw > 0) g.fill(bx0, py, bx0 + pw, py + 4, 0xFF00E0FF);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFF404040, false);
        int cap = this.menu.fissureCapacity();
        g.drawString(this.font, "Fissure", 8, FISSURE_Y, 0xFF5A2A8A, false);
        if (cap > 0) {
            String when = whenFull(this.menu.secondsToFull());
            g.drawString(this.font, when, TEXT_RIGHT - this.font.width(when), FISSURE_Y, 0xFF404040, false);
            g.drawString(this.font, Reiryoku.containerText(this.menu.fissureCharge(), cap), 8, AMOUNT_Y, 0xFF404040, false);
        }
        String fill = fillText(this.menu.filling(), this.menu.containerCapacity());
        if (!fill.isEmpty()) g.drawString(this.font, fill, 88 - this.font.width(fill) / 2, FILL_Y, 0xFF5A2A8A, false);
        Reiryoku.ExtractorStatus st = this.menu.status();
        String text = st == Reiryoku.ExtractorStatus.NOT_BUILT ? Reiryoku.casingShort(this.menu.missingCasings()) : Reiryoku.text(st);
        g.drawString(this.font, this.font.plainSubstrByWidth(text, TEXT_RIGHT - 8), 8, STATUS_Y, st.working() ? 0xFF2E8B3A : 0xFFC03030, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);                          // draws the background (and renderBg) once: 1.21's render does
        this.renderTooltip(g, mouseX, mouseY);
        int x = this.leftPos, y = this.topPos;
        if (mouseX >= x + 8 && mouseX < x + TEXT_RIGHT && mouseY >= y + POWER_Y - 1 && mouseY < y + POWER_Y + 5) {
            g.renderTooltip(this.font, Component.literal(String.format("%,d / %,d FE", this.menu.energy(), this.menu.maxEnergy())), mouseX, mouseY);
        }
    }
}
