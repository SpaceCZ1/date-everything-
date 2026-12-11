package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

import static datealive.Bunker.Picker.*;

/**
 * The Bunker Kit's design picker: the designs on the left (ones this kit can't build are greyed), a map of the picked one's
 * floors, its size, HP and floors, what it's for, and the buttons to turn it, move it, preview it in the world and build it.
 * The layout is Bunker.Picker's.
 */
public class BunkerScreen extends Screen {
    static final int TEXT = 0xFFE8E4F0, DIM = 0xFF8A8698, PANEL = 0xF0201E2A, EDGE = 0xFF5A5470, PICKED = 0xFF3A3458;
    int left, top, scroll;
    final List<Button> buttons = new ArrayList<>();

    public BunkerScreen() {
        super(Component.literal("Bunker Kit"));
    }

    @Override
    protected void init() {
        left = (this.width - WIDTH) / 2;
        top = (this.height - HEIGHT) / 2;
        buttons.clear();
        for (Btn b : BUTTONS) {
            Button w = Button.builder(Component.literal(b.label()), x -> pressed(b.id())).bounds(left + b.x(), top + b.y(), b.w(), b.h()).build();
            buttons.add(this.addWidget(w));                                       // drawn by hand in render
        }
        refresh();
    }

    void pressed(int id) {
        if (id == PREVIEW) {
            BunkerClient.preview();
            this.onClose();
            return;
        }
        if (id == BUILD) {
            BunkerClient.build();
            this.onClose();
            return;
        }
        BunkerClient.press(id);
        refresh();
    }

    /** Preview and Build only when this kit can build the picked design. */
    void refresh() {
        boolean ok = blocker() == null;
        for (int i = 0; i < BUTTONS.size(); i++) {
            int id = BUTTONS.get(i).id();
            if (id == PREVIEW || id == BUILD) buttons.get(i).active = ok;
        }
    }

    String blocker() {
        Bunker.Design d = BunkerClient.selected();
        if (d == null) return "No bunker designs on this server";
        return Bunker.Picker.blocker(d, BunkerClient.tier, BunkerDesigns.disabled(d.id(), DateALiveConfig.disabledDesigns()),
                this.minecraft == null || this.minecraft.level == null || this.minecraft.level.getGameRules().getBoolean(DateALiveMod.BUNKER_KITS_RULE));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int x = left, y = top;
        g.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, EDGE);
        g.fill(x, y, x + WIDTH, y + HEIGHT, PANEL);
        g.drawString(this.font, Bunker.tierName(BunkerClient.tier) + " Bunker Kit", x + 8, y + 7, TEXT, false);
        List<Bunker.Design> all = BunkerDesigns.all(true);
        // the list
        g.fill(x + LIST_X - 1, y + LIST_Y - 1, x + LIST_X + LIST_W + 1, y + LIST_Y + ROWS * ROW_H + 1, EDGE);
        g.fill(x + LIST_X, y + LIST_Y, x + LIST_X + LIST_W, y + LIST_Y + ROWS * ROW_H, 0xFF14131C);
        for (int i = 0; i < ROWS && i + scroll < all.size(); i++) {
            Bunker.Design d = all.get(i + scroll);
            int ry = y + LIST_Y + i * ROW_H;
            if (d.id().equals(BunkerClient.design)) g.fill(x + LIST_X, ry, x + LIST_X + LIST_W, ry + ROW_H, PICKED);
            boolean can = d.tier() <= BunkerClient.tier;
            String name = this.font.plainSubstrByWidth(d.name(), LIST_W - 14);
            g.drawString(this.font, name, x + LIST_X + 3, ry + 2, can ? TEXT : DIM, false);
            String t = Bunker.tierName(d.tier()).substring(0, 1);
            g.drawString(this.font, t, x + LIST_X + LIST_W - 3 - this.font.width(t), ry + 2, can ? 0xFFB0A8D0 : DIM, false);
        }
        Bunker.Design d = BunkerClient.selected();
        if (d != null) {
            drawMap(g, d, x, y);
            List<String> info = Bunker.Picker.info(d, BunkerClient.turns, BunkerClient.ox, BunkerClient.oy, BunkerClient.oz, DateALiveConfig.coreRules());
            for (int i = 0; i < info.size(); i++) {
                g.drawString(this.font, this.font.plainSubstrByWidth(info.get(i), INFO_W), x + INFO_X, y + MAP_Y + i * 12, i == 0 ? 0xFFFFFFFF : TEXT, false);
            }
            int ly = 0;
            for (var line : this.font.split(Component.literal(d.description()), WIDTH - MAP_X - 8)) {
                if (ly >= DESC_LINES) break;
                g.drawString(this.font, line, x + MAP_X, y + DESC_Y + ly * 9, DIM, false);
                ly++;
            }
        }
        String no = blocker();
        if (no != null) g.drawString(this.font, no, x + MAP_X, y + WARN_Y, 0xFFFF6060, false);
        // not super.render: in 1.21 it draws the blurred background again, over the window
        for (var b : buttons) b.render(g, mouseX, mouseY, partialTick);
    }

    void drawMap(GuiGraphics g, Bunker.Design d, int x, int y) {
        int f = BunkerClient.shownFloor(), c = Bunker.Picker.cell(d);
        int mw = d.width() * c, md = d.depth() * c;
        int mx = x + MAP_X + (MAP_SIZE - mw) / 2, my = y + MAP_Y + (MAP_SIZE - md) / 2;
        g.fill(x + MAP_X - 1, y + MAP_Y - 1, x + MAP_X + MAP_SIZE + 1, y + MAP_Y + MAP_SIZE + 1, EDGE);
        g.fill(x + MAP_X, y + MAP_Y, x + MAP_X + MAP_SIZE, y + MAP_Y + MAP_SIZE, 0xFF14131C);
        for (int z = 0; z < d.depth(); z++) for (int xx = 0; xx < d.width(); xx++) {
            char ch = d.at(xx, f, z);
            int col = ch == Bunker.KEEP ? (f < d.ground() ? 0xFF3A2C20 : 0) : Bunker.mapColour(d.state(ch));
            if (col != 0) g.fill(mx + xx * c, my + z * c, mx + xx * c + c, my + z * c + c, col);
        }
        if (f == d.ground() - 1 || f == d.ground()) {       // where you clicked (that block, and the one above it)
            g.fill(mx + d.anchorX() * c + c / 2 - 1, my + d.anchorZ() * c + c / 2 - 1, mx + d.anchorX() * c + c / 2 + 1, my + d.anchorZ() * c + c / 2 + 1, 0xFFFF5050);
        }
        String label = Bunker.Picker.floorLabel(d, f);
        g.drawString(this.font, label, x + MAP_X + (MAP_SIZE - this.font.width(label)) / 2, y + 120, TEXT, false);
        // the front (it faces you when built) is the map's bottom edge
        g.fill(x + MAP_X + MAP_SIZE / 2 - 6, y + MAP_Y + MAP_SIZE - 2, x + MAP_X + MAP_SIZE / 2 + 6, y + MAP_Y + MAP_SIZE, 0xFFFF5050);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int rx = (int) mx - left - LIST_X, ry = (int) my - top - LIST_Y;
        if (rx >= 0 && rx < LIST_W && ry >= 0 && ry < ROWS * ROW_H) {
            int i = ry / ROW_H + scroll;
            List<Bunker.Design> all = BunkerDesigns.all(true);
            if (i < all.size()) {
                BunkerClient.pick(all.get(i).id());
                refresh();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int max = Math.max(0, BunkerDesigns.all(true).size() - ROWS);
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(dy)));
        return true;
    }
}
