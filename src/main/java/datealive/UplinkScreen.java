package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * The Uplink Dish's window (docs/35), drawn with plain rectangles (Uplink.Layout has where everything is):
 * <ul>
 *   <li>Left: the map from its last scan, top-down and coloured like a vanilla map, north up, the dish in the middle (cyan),
 *   what the scan saw marked on it (hover a mark: what and where). Click the map to aim a strike: a crosshair and the ring it
 *   would hit.</li>
 *   <li>Right: decrypting (a DEM Data Core in, the blueprint out, the arrow fills), Scan, the target, Fire (click once to arm,
 *   again to confirm), and the legend.</li>
 * </ul>
 * Under both: what it's doing, and its power.
 */
public class UplinkScreen extends AbstractContainerScreen<UplinkMenu> {
    /** How long Fire stays armed, waiting for Confirm (ms). */
    static final long ARM_MS = 5000;

    private Integer aimX, aimZ;                                                // the target, as an offset from the dish
    private long armedAt;

    public UplinkScreen(UplinkMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = Uplink.Layout.W;
        this.imageHeight = Uplink.Layout.H;
        this.inventoryLabelX = Uplink.Layout.PLAYER_X;
        this.inventoryLabelY = Uplink.Layout.PLAYER_Y - 10;
    }

    static Uplink.Rules rules() {
        return DateALiveConfig.uplinkRules();
    }

    /** This dish's last scan (null: none yet). */
    UplinkScanPayload scan() {
        UplinkScanPayload s = UplinkScanPayload.last;
        return s != null && s.pos().equals(this.menu.be.getBlockPos()) ? s : null;
    }

    int radius() {
        UplinkScanPayload s = scan();
        return s != null ? Math.max(1, s.radius()) : Math.max(1, rules().scanRadius());
    }

    boolean armed() {
        return armedAt != 0 && System.currentTimeMillis() - armedAt < ARM_MS;
    }

    void click() {
        if (this.minecraft != null) this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    boolean working() {
        Uplink.Status s = this.menu.status();
        return s != Uplink.Status.NOT_EARTH && s != Uplink.Status.NO_SKY && s != Uplink.Status.NO_ARRAY;
    }

    boolean canScan() {
        return working() && this.menu.get(UplinkDishBlockEntity.SCAN_LEFT) == 0 && this.menu.pair(0) >= rules().scanFe();
    }

    boolean canFire() {
        return working() && aimX != null && Uplink.inReach(aimX, aimZ, radius()) && this.menu.get(UplinkDishBlockEntity.STRIKE_LEFT) == 0
                && this.menu.pair(0) >= rules().strikeFe();
    }

    // ================================================================================================================ clicks
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mx = mouseX - this.leftPos, my = mouseY - this.topPos;
        if (button == 0) {
            int[] cell = Uplink.Layout.mapCell(mx, my);
            if (cell != null && scan() != null) {
                aimX = Uplink.offsetOf(cell[0], radius());
                aimZ = Uplink.offsetOf(cell[1], radius());
                armedAt = 0;
                click();
                return true;
            }
            int b = Uplink.Layout.button(mx, my);
            if (b == 1) {
                PacketDistributor.sendToServer(new UplinkActionPayload(this.menu.be.getBlockPos(), UplinkActionPayload.SCAN, 0, 0));
                click();
                return true;
            }
            if (b == 2 && aimX != null) {
                if (!armed()) armedAt = System.currentTimeMillis();           // first click: arm it
                else {                                                        // second: away it goes
                    PacketDistributor.sendToServer(new UplinkActionPayload(this.menu.be.getBlockPos(), UplinkActionPayload.STRIKE, aimX, aimZ));
                    armedAt = 0;
                }
                click();
                return true;
            }
        }
        if (button == 1 && Uplink.Layout.mapCell(mx, my) != null) {        // right-click the map: no target
            aimX = aimZ = null;
            armedAt = 0;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    // ================================================================================================================ drawing
    static void button(GuiGraphics g, int x, int y, int w, int h, boolean active, boolean hover, boolean red) {
        g.fill(x, y, x + w, y + h, 0xFF202020);
        int on = red ? (hover ? 0xFFE05050 : 0xFFC03030) : (hover ? 0xFF60B0E0 : 0xFF3A88C0);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, !active ? 0xFF6A6A6A : on);
    }

    /** The map's colour for a cell (0: unknown, drawn dark). */
    static int colour(int packed) {
        int id = Uplink.colourId(packed);
        if (packed == 0 || id <= 0) return 0xFF15151C;
        MapColor c = MapColor.byId(id);
        return Uplink.rgb(c == null ? 0 : c.col, Uplink.shadeOf(packed));
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos, y = this.topPos;
        double mx = mouseX - x, my = mouseY - y;
        g.fill(x - 1, y - 1, x + this.imageWidth + 1, y + this.imageHeight + 1, 0xFF000000);
        g.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFFC6C6C6);
        g.fill(x, y, x + this.imageWidth, y + 1, 0xFFFFFFFF);
        g.fill(x, y, x + 1, y + this.imageHeight, 0xFFFFFFFF);
        g.fill(x + 1, y + this.imageHeight - 1, x + this.imageWidth, y + this.imageHeight, 0xFF555555);
        g.fill(x + this.imageWidth - 1, y + 1, x + this.imageWidth, y + this.imageHeight, 0xFF555555);
        for (Slot slot : this.menu.slots) {
            int sx = x + slot.x, sy = y + slot.y;
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, slot.index <= 1 ? 0xFF1A4A6A : 0xFF373737);
            g.fill(sx, sy, sx + 17, sy + 17, 0xFFFFFFFF);
            g.fill(sx, sy, sx + 16, sy + 16, 0xFF8B8B8B);
        }
        map(g, x, y);
        // decrypting's arrow
        int ax = x + Uplink.Layout.ARROW_X, ay = y + Uplink.Layout.ARROW_Y;
        g.fill(ax, ay, ax + Uplink.Layout.ARROW_W, ay + 6, 0xFF373737);
        g.fill(ax + 1, ay + 1, ax + Uplink.Layout.ARROW_W - 1, ay + 5, 0xFF102030);
        int done = (Uplink.Layout.ARROW_W - 2) * Math.max(0, Math.min(100, this.menu.get(UplinkDishBlockEntity.PERCENT))) / 100;
        if (done > 0) g.fill(ax + 1, ay + 1, ax + 1 + done, ay + 5, 0xFF00E0FF);
        // the buttons
        button(g, x + Uplink.Layout.SIDE_X, y + Uplink.Layout.SCAN_Y, Uplink.Layout.SIDE_W, Uplink.Layout.BUTTON_H, canScan(),
                Uplink.Layout.in(mx, my, Uplink.Layout.SIDE_X, Uplink.Layout.SCAN_Y, Uplink.Layout.SIDE_W, Uplink.Layout.BUTTON_H), false);
        button(g, x + Uplink.Layout.SIDE_X, y + Uplink.Layout.FIRE_Y, Uplink.Layout.SIDE_W, Uplink.Layout.BUTTON_H, canFire(),
                Uplink.Layout.in(mx, my, Uplink.Layout.SIDE_X, Uplink.Layout.FIRE_Y, Uplink.Layout.SIDE_W, Uplink.Layout.BUTTON_H), true);
        // the legend's swatches
        Uplink.Mark[] marks = Uplink.Mark.values();
        for (int i = 0; i < marks.length; i++) {
            int[] at = Uplink.Layout.legend(i);
            g.fill(x + at[0], y + at[1] + 1, x + at[0] + 6, y + at[1] + 7, 0xFF000000);
            g.fill(x + at[0] + 1, y + at[1] + 2, x + at[0] + 5, y + at[1] + 6, marks[i].colour);
        }
        // power
        int b0 = x + Uplink.Layout.BAR_X0, b1 = x + Uplink.Layout.BAR_X1;
        g.fill(b0 - 1, y + Uplink.Layout.POWER_Y - 1, b1 + 1, y + Uplink.Layout.POWER_Y + 3, 0xFF373737);
        g.fill(b0, y + Uplink.Layout.POWER_Y, b1, y + Uplink.Layout.POWER_Y + 2, 0xFF102030);
        long max = Math.max(1, this.menu.pair(2));
        int pw = (int) Math.min(b1 - b0, this.menu.pair(0) * (b1 - b0) / max);
        if (pw > 0) g.fill(b0, y + Uplink.Layout.POWER_Y, b0 + pw, y + Uplink.Layout.POWER_Y + 2, 0xFF00E0FF);
    }

    /** The map: its cells (runs of one colour drawn at once), the dish, the marks, the target. */
    void map(GuiGraphics g, int x, int y) {
        int x0 = x + Uplink.Layout.MAP_X, y0 = y + Uplink.Layout.MAP_Y, n = Uplink.MAP;
        g.fill(x0 - 1, y0 - 1, x0 + n + 1, y0 + n + 1, 0xFF000000);
        UplinkScanPayload s = scan();
        if (s == null) {
            g.fill(x0, y0, x0 + n, y0 + n, 0xFF15151C);
            return;
        }
        for (int row = 0; row < n; row++) {
            int start = 0, c = colour(s.cell(0, row));
            for (int col = 1; col <= n; col++) {
                int next = col < n ? colour(s.cell(col, row)) : 0;
                if (col == n || next != c) {
                    g.fill(x0 + start, y0 + row, x0 + col, y0 + row + 1, c);
                    start = col;
                    c = next;
                }
            }
        }
        int r = radius();
        for (Uplink.Marker m : s.marks()) {
            int cx = Uplink.cellOf(m.dx(), r), cz = Uplink.cellOf(m.dz(), r);
            if (cx < 0 || cz < 0) continue;
            g.fill(x0 + cx - 2, y0 + cz - 2, x0 + cx + 3, y0 + cz + 3, 0xFF000000);
            g.fill(x0 + cx - 1, y0 + cz - 1, x0 + cx + 2, y0 + cz + 2, m.mark().colour);
        }
        int mid = Uplink.cellOf(0, r);                                        // the dish
        g.fill(x0 + mid - 3, y0 + mid, x0 + mid + 4, y0 + mid + 1, 0xFF00E0FF);
        g.fill(x0 + mid, y0 + mid - 3, x0 + mid + 1, y0 + mid + 4, 0xFF00E0FF);
        if (aimX != null) {
            int tx = Uplink.cellOf(aimX, r), tz = Uplink.cellOf(aimZ, r);
            if (tx >= 0 && tz >= 0) {
                int col = armed() ? 0xFFFF2020 : 0xFFFFE040;
                g.fill(x0 + Math.max(0, tx - 6), y0 + tz, x0 + Math.min(n, tx + 7), y0 + tz + 1, col);
                g.fill(x0 + tx, y0 + Math.max(0, tz - 6), x0 + tx + 1, y0 + Math.min(n, tz + 7), col);
                double ring = Math.max(1, rules().strikeRadius() / Uplink.cell(r));
                for (int i = 0; i < 48; i++) {                                // the ring it'd hit
                    double a = Math.PI * 2 * i / 48;
                    int px = tx + (int) Math.round(Math.cos(a) * ring), pz = tz + (int) Math.round(Math.sin(a) * ring);
                    if (px >= 0 && pz >= 0 && px < n && pz < n) g.fill(x0 + px, y0 + pz, x0 + px + 1, y0 + pz + 1, col);
                }
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = this.leftPos, y = this.topPos;
        int[] cell = Uplink.Layout.mapCell(mouseX - x, mouseY - y);
        UplinkScanPayload s = scan();
        if (cell != null && s != null) {
            Uplink.Marker m = under(s, cell[0], cell[1]);
            List<Component> lines = new ArrayList<>();
            if (m != null) {
                lines.add(Component.literal("§f" + m.name()));
                lines.add(Component.literal("§7" + m.mark().title + " at " + (s.pos().getX() + m.dx()) + ", " + (s.pos().getZ() + m.dz())
                        + " (" + Math.round(Math.sqrt((double) m.dx() * m.dx() + (double) m.dz() * m.dz())) + " blocks)"));
            } else {
                int dx = Uplink.offsetOf(cell[0], radius()), dz = Uplink.offsetOf(cell[1], radius());
                lines.add(Component.literal("§7" + (s.pos().getX() + dx) + ", " + (s.pos().getZ() + dz) + (Uplink.inReach(dx, dz, radius()) ? "" : " §c(out of reach)")));
            }
            g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        } else this.renderTooltip(g, mouseX, mouseY);
    }

    /** The mark under the mouse (within 2 cells; the nearest), or null. */
    Uplink.Marker under(UplinkScanPayload s, int cx, int cz) {
        Uplink.Marker best = null;
        int bestD = Integer.MAX_VALUE, r = radius();
        for (Uplink.Marker m : s.marks()) {
            int mx = Uplink.cellOf(m.dx(), r), mz = Uplink.cellOf(m.dz(), r);
            if (mx < 0 || mz < 0 || Math.abs(mx - cx) > 2 || Math.abs(mz - cz) > 2) continue;
            int d = (mx - cx) * (mx - cx) + (mz - cz) * (mz - cz);
            if (d < bestD) {
                bestD = d;
                best = m;
            }
        }
        return best;
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        Uplink.Rules r = rules();
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0x404040, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x404040, false);
        int sx = Uplink.Layout.SIDE_X;
        g.drawString(this.font, "Decrypt a core", sx, Uplink.Layout.IN_Y - 10, 0x404040, false);
        if (scan() == null) {
            g.drawString(this.font, "No scan yet:", Uplink.Layout.MAP_X + 30, Uplink.Layout.MAP_Y + 56, 0xA0A0B0, false);
            g.drawString(this.font, "press Scan", Uplink.Layout.MAP_X + 36, Uplink.Layout.MAP_Y + 66, 0xA0A0B0, false);
        }
        String scanLabel = "Scan (" + Uplink.fe(r.scanFe()) + " FE)";
        g.drawString(this.font, scanLabel, sx + (Uplink.Layout.SIDE_W - this.font.width(scanLabel)) / 2, Uplink.Layout.SCAN_Y + 3, canScan() ? 0xFFFFFF : 0xA0A0A0, false);
        int scanLeft = this.menu.get(UplinkDishBlockEntity.SCAN_LEFT);
        UplinkScanPayload s = scan();
        String scanInfo = scanLeft > 0 ? "Turning: " + scanLeft + "s" : s != null ? s.marks().size() + " marks seen" : Math.max(1, r.scanRadius()) + " blocks each way";
        g.drawString(this.font, scanInfo, sx, Uplink.Layout.SCAN_INFO_Y, 0x505050, false);
        String target = aimX == null ? "Click the map to aim" : "Aim " + (this.menu.be.getBlockPos().getX() + aimX) + ", " + (this.menu.be.getBlockPos().getZ() + aimZ);
        g.drawString(this.font, this.font.plainSubstrByWidth(target, Uplink.Layout.SIDE_W), sx, Uplink.Layout.TARGET_Y, aimX != null && !Uplink.inReach(aimX, aimZ, radius()) ? 0xA02020 : 0x404040, false);
        String fire = armed() ? "CONFIRM STRIKE" : "Fire (" + Uplink.fe(r.strikeFe()) + " FE)";
        g.drawString(this.font, fire, sx + (Uplink.Layout.SIDE_W - this.font.width(fire)) / 2, Uplink.Layout.FIRE_Y + 3, canFire() ? 0xFFFFFF : 0xA0A0A0, false);
        int strikeLeft = this.menu.get(UplinkDishBlockEntity.STRIKE_LEFT);
        String fireInfo = strikeLeft > 0 ? "Lens cooling: " + strikeLeft / 60 + ":" + String.format("%02d", strikeLeft % 60)
                : Math.max(0, r.strikeRadius()) + " blocks, " + Math.max(0, r.strikeDamage()) + " damage";
        g.drawString(this.font, fireInfo, sx, Uplink.Layout.FIRE_INFO_Y, 0x505050, false);
        Uplink.Mark[] marks = Uplink.Mark.values();
        for (int i = 0; i < marks.length; i++) {
            int[] at = Uplink.Layout.legend(i);
            g.drawString(this.font, marks[i].title, at[0] + 8, at[1], 0x404040, false);
        }
        Uplink.Status st = this.menu.status();
        String line = st.text + (st == Uplink.Status.DECRYPTING ? " (" + this.menu.get(UplinkDishBlockEntity.LEFT) + "s)" : "");
        boolean good = st == Uplink.Status.READY || st == Uplink.Status.DECRYPTING || st == Uplink.Status.DONE;
        g.drawString(this.font, this.font.plainSubstrByWidth(line, Uplink.Layout.BAR_X1 - Uplink.Layout.BAR_X0), Uplink.Layout.BAR_X0, Uplink.Layout.STATUS_Y,
                good ? 0x1E6A1E : 0xA02020, false);
    }
}
