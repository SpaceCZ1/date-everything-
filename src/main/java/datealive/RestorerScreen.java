package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Blueprint Restorer's window, drawn with plain rectangles. The top is the blueprint's circuit: a grid of tiles with their
 * lines; the power comes from the tile in the middle (marked) and lights the lines it reaches (cyan); a loose line is dull red.
 * Damaged tiles have an amber frame: click one to turn it. Under the circuit: the blueprint going in, Restore (Give up while it
 * runs), the clock and the power, and the restored blueprint coming out.
 */
public class RestorerScreen extends AbstractContainerScreen<RestorerMenu> {
    static final int BUTTON_X = 30, BUTTON_W = 52, BAR_X = 88, BAR_RIGHT = 146, STATUS_Y = 150;
    static final int LIT = 0xFF00E8FF, DIM = 0xFF5C6670, LOOSE = 0xFFB04040, TILE_BG = 0xFF1C232B, TILE_LIT = 0xFF20343F, DAMAGED = 0xFFE0A030;

    private Button restore, giveUp;

    public RestorerScreen(RestorerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = RestorerMenu.WIDTH;
        this.imageHeight = RestorerMenu.HEIGHT;
        this.inventoryLabelY = RestorerMenu.PLAYER_Y - 10;
    }

    @Override
    protected void init() {
        super.init();
        restore = this.addRenderableWidget(Button.builder(Component.literal("Restore"), b -> press(RestorerBlockEntity.START))
                .bounds(this.leftPos + BUTTON_X, this.topPos + RestorerMenu.SLOT_Y - 1, BUTTON_W, 18).build());
        giveUp = this.addRenderableWidget(Button.builder(Component.literal("Give up"), b -> press(RestorerBlockEntity.GIVE_UP))
                .bounds(this.leftPos + BUTTON_X, this.topPos + RestorerMenu.SLOT_Y - 1, BUTTON_W, 18).build());
    }

    void press(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        boolean running = this.menu.running();
        restore.visible = !running;
        restore.active = this.menu.status() == Salvage.RestoreStatus.READY;
        giveUp.visible = running;
    }

    /** Where the grid's top-left corner is, centred in the circuit area. */
    static int[] origin(int w, int h) {
        int areaW = RestorePuzzle.MAX_W * RestorerMenu.TILE, areaH = RestorePuzzle.MAX_H * RestorerMenu.TILE;
        return new int[]{RestorerMenu.GRID_X + (areaW - w * RestorerMenu.TILE) / 2, RestorerMenu.GRID_Y + (areaH - h * RestorerMenu.TILE) / 2};
    }

    /** The tile under the mouse (-1: none). */
    static int tileAt(RestorePuzzle p, double mx, double my) {
        int[] o = origin(p.width, p.height);
        int tx = (int) Math.floor((mx - o[0]) / RestorerMenu.TILE), ty = (int) Math.floor((my - o[1]) / RestorerMenu.TILE);
        if (mx < o[0] || my < o[1] || tx < 0 || ty < 0 || tx >= p.width || ty >= p.height) return -1;
        return ty * p.width + tx;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        RestorePuzzle p = this.menu.puzzle();
        if (p != null && button == 0) {
            int t = tileAt(p, mouseX - this.leftPos, mouseY - this.topPos);
            if (t >= 0 && p.damaged(t)) {
                press(RestorerBlockEntity.TILE + t);                             // the server turns it; the window shows its turn
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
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
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, slot.index < RestorerMenu.OWN ? 0xFF2A4A6A : 0xFF373737);
            g.fill(sx, sy, sx + 17, sy + 17, 0xFFFFFFFF);
            g.fill(sx, sy, sx + 16, sy + 16, 0xFF8B8B8B);
        }
        Slot in = this.menu.slots.get(RestorerBlockEntity.IN);
        if (!in.hasItem()) {
            g.renderItem(new ItemStack(DateALiveMod.DAMAGED_BLUEPRINT.get()), x + in.x, y + in.y);
            g.fill(x + in.x, y + in.y, x + in.x + 16, y + in.y + 16, 0xA08B8B8B);
        }
        // the circuit's area
        int ax = x + RestorerMenu.GRID_X, ay = y + RestorerMenu.GRID_Y;
        int aw = RestorePuzzle.MAX_W * RestorerMenu.TILE, ah = RestorePuzzle.MAX_H * RestorerMenu.TILE;
        g.fill(ax - 1, ay - 1, ax + aw + 1, ay + ah + 1, 0xFF373737);
        g.fill(ax, ay, ax + aw, ay + ah, 0xFF0E1216);
        RestorePuzzle p = this.menu.puzzle();
        if (p != null) drawCircuit(g, p, x, y, mouseX, mouseY);
        // the clock and the power
        int bx0 = x + BAR_X, bx1 = x + BAR_RIGHT;
        int ty = y + RestorerMenu.SLOT_Y + 2;
        g.fill(bx0 - 1, ty - 1, bx1 + 1, ty + 5, 0xFF373737);
        g.fill(bx0, ty, bx1, ty + 4, 0xFF2A2410);
        if (this.menu.running()) {
            int tw = (int) ((long) (bx1 - bx0) * Math.max(0, this.menu.ticksLeft()) / this.menu.totalTicks());
            g.fill(bx0, ty, bx0 + tw, ty + 4, 0xFFFFC830);
        }
        int py = y + RestorerMenu.SLOT_Y + 11;
        g.fill(bx0 - 1, py - 1, bx1 + 1, py + 5, 0xFF373737);
        g.fill(bx0, py, bx1, py + 4, 0xFF102030);
        int pw = (int) Math.min(bx1 - bx0, (long) this.menu.energy() * (bx1 - bx0) / this.menu.maxEnergy());
        if (pw > 0) g.fill(bx0, py, bx0 + pw, py + 4, 0xFF00E0FF);
    }

    void drawCircuit(GuiGraphics g, RestorePuzzle p, int x, int y, int mouseX, int mouseY) {
        int[] o = origin(p.width, p.height);
        boolean[] on = p.powered();
        int hover = tileAt(p, mouseX - x, mouseY - y);
        int t = RestorerMenu.TILE, half = t / 2;
        for (int i = 0; i < p.tiles(); i++) {
            int tx = x + o[0] + (i % p.width) * t, ty = y + o[1] + (i / p.width) * t;
            g.fill(tx + 1, ty + 1, tx + t - 1, ty + t - 1, on[i] ? TILE_LIT : TILE_BG);
            if (p.damaged(i)) {
                int c = i == hover ? 0xFFFFE080 : DAMAGED;
                g.fill(tx + 1, ty + 1, tx + t - 1, ty + 2, c);
                g.fill(tx + 1, ty + t - 2, tx + t - 1, ty + t - 1, c);
                g.fill(tx + 1, ty + 1, tx + 2, ty + t - 1, c);
                g.fill(tx + t - 2, ty + 1, tx + t - 1, ty + t - 1, c);
            }
            int lines = p.shown(i), cx = tx + half, cy = ty + half;
            for (int bit : new int[]{RestorePuzzle.N, RestorePuzzle.E, RestorePuzzle.S, RestorePuzzle.W}) {
                if ((lines & bit) == 0) continue;
                int colour = !p.joined(i, bit) ? LOOSE : on[i] ? LIT : DIM;
                if (bit == RestorePuzzle.N) g.fill(cx - 1, ty + 1, cx + 1, cy + 1, colour);
                if (bit == RestorePuzzle.S) g.fill(cx - 1, cy - 1, cx + 1, ty + t - 1, colour);
                if (bit == RestorePuzzle.E) g.fill(cx - 1, cy - 1, tx + t - 1, cy + 1, colour);
                if (bit == RestorePuzzle.W) g.fill(tx + 1, cy - 1, cx + 1, cy + 1, colour);
            }
            if (i == p.source()) {
                g.fill(cx - 3, cy - 3, cx + 3, cy + 3, 0xFFFFFFFF);
                g.fill(cx - 2, cy - 2, cx + 2, cy + 2, LIT);
            } else if (p.terminal(i)) {
                g.fill(cx - 2, cy - 2, cx + 2, cy + 2, on[i] && !p.loose(i) ? 0xFF80FF90 : 0xFF404850);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF404040, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFF404040, false);
        String text = statusText(this.menu.status(), this.menu.missing(), this.menu.running(), this.menu.auto(), this.menu.score(), this.menu.ticksLeft());
        int colour = this.menu.running() ? 0xFF1E5A8A : this.menu.status() == Salvage.RestoreStatus.READY ? 0xFF2E8B3A : 0xFFC03030;
        g.drawString(this.font, this.font.plainSubstrByWidth(text, this.imageWidth - 16), 8, STATUS_Y, colour, false);
        if (this.menu.puzzle() == null) {
            String[] hint = hint(this.menu.running());
            int cx = RestorerMenu.GRID_X + RestorePuzzle.MAX_W * RestorerMenu.TILE / 2;
            int cy = RestorerMenu.GRID_Y + RestorePuzzle.MAX_H * RestorerMenu.TILE / 2 - 5 * hint.length;
            for (int i = 0; i < hint.length; i++) g.drawString(this.font, hint[i], cx - this.font.width(hint[i]) / 2, cy + i * 10, 0xFF7A8A99, false);
        }
    }

    /** What the empty circuit area says. */
    static String[] hint(boolean running) {
        return running ? new String[]{"Restoring...", "(no puzzle in this world)"} : new String[]{"Put in a damaged blueprint,", "then press Restore."};
    }

    /** The line under the slots. */
    static String statusText(Salvage.RestoreStatus st, int missing, boolean running, boolean auto, int score, int ticksLeft) {
        if (st == Salvage.RestoreStatus.NOT_BUILT) return "Incomplete: " + missing + " part" + (missing == 1 ? "" : "s") + " missing";
        if (running) {
            String clock = Salvage.clock(ticksLeft);
            if (st == Salvage.RestoreStatus.PAUSED) return "Out of power: paused at " + clock;
            return auto ? "Restoring... " + clock : "Circuit " + score + "% · " + clock + " left";
        }
        return st.text();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);                          // draws the background (and renderBg) once: 1.21's render does
        this.renderTooltip(g, mouseX, mouseY);
        int x = this.leftPos, y = this.topPos;
        int py = y + RestorerMenu.SLOT_Y + 11;
        if (mouseX >= x + BAR_X && mouseX < x + BAR_RIGHT && mouseY >= py - 1 && mouseY < py + 5) {
            g.renderTooltip(this.font, Component.literal(String.format("%,d / %,d FE", this.menu.energy(), this.menu.maxEnergy())), mouseX, mouseY);
        }
        int ty = y + RestorerMenu.SLOT_Y + 2;
        if (this.menu.running() && mouseX >= x + BAR_X && mouseX < x + BAR_RIGHT && mouseY >= ty - 1 && mouseY < ty + 5) {
            g.renderTooltip(this.font, Component.literal("Time left: " + Salvage.clock(this.menu.ticksLeft())), mouseX, mouseY);
        }
    }
}
