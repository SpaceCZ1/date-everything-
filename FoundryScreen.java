package datealive;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The Zero-G Foundry's window (docs/33), drawn with plain rectangles, in two pages (FoundryLayout has where everything is):
 * <ul>
 *   <li>Fabricate: pick a part with the arrows, see what it takes from your inventory (green: you have it), and Make it.</li>
 *   <li>Custom Suit: you, wearing the suit as it's designed (drag to turn it round); a tab for each piece; for that piece its
 *   parts, its choices and the three colours, each with arrows; what it needs (its parts, red if you're short); Build it, or
 *   Restyle the custom pieces you're wearing to this look (free). The ⓘ shows what a whole suit of this design does.</li>
 *   <li>Implants (docs/34): the Monocrystal cyberware, picked and made as a part is; hover its name for what it does.</li>
 * </ul>
 * Under both: what it's doing, its power and the job's progress, and its output slot.
 */
public class FoundryScreen extends AbstractContainerScreen<FoundryMenu> {
    private int page;
    private int part, implant;
    private CustomSuit.Piece piece = CustomSuit.Piece.SUIT;
    private CustomSuit.Design design;
    private float yaw = 25F;
    private boolean turning;
    private RemotePlayer model;

    public FoundryScreen(FoundryMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = FoundryMenu.WIDTH;
        this.imageHeight = FoundryMenu.HEIGHT;
        this.inventoryLabelX = FoundryMenu.PLAYER_X;
        this.inventoryLabelY = FoundryMenu.PLAYER_Y - 10;
        Player p = playerInventory.player;
        CustomSuit.Design worn = p == null ? null : CustomCrUnitItem.suit(p);
        this.design = worn != null ? worn : CustomSuit.Design.DEFAULT;
    }

    Player player() {
        return this.minecraft == null ? null : this.minecraft.player;
    }

    void click() {
        if (this.minecraft != null) this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    CustomSuit.Part chosenPart() {
        CustomSuit.Part[] all = CustomSuit.Part.values();
        return all[Math.floorMod(part, all.length)];
    }

    Implants.Implant chosenImplant() {
        List<Implants.Implant> all = Implants.Implant.foundry();
        return all.get(Math.floorMod(implant, all.size()));
    }

    // ================================================================================================================ clicks
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mx = mouseX - this.leftPos, my = mouseY - this.topPos;
        if (button == 0) {
            int tab = FoundryLayout.tabClick(mx, my);
            if (tab >= 0) {
                page = tab;
                click();
                return true;
            }
            if (page != 1) {                                                   // Fabricate, Implants: the same buttons
                int f = FoundryLayout.fabClick(mx, my);
                if (f == -1 || f == 1) {
                    if (page == 0) part += f;
                    else implant += f;
                    click();
                    return true;
                }
                if (f == 2) {
                    PacketDistributor.sendToServer(page == 0 ? new FoundryActionPayload(this.menu.be.getBlockPos(), FoundryActionPayload.MAKE, chosenPart().ordinal(), "")
                            : new FoundryActionPayload(this.menu.be.getBlockPos(), FoundryActionPayload.IMPLANT, Implants.Implant.foundry().indexOf(chosenImplant()), ""));
                    click();
                    return true;
                }
            } else {
                FoundryLayout.Click c = FoundryLayout.suitClick(piece, mx, my);
                if (c != null) {
                    switch (c) {
                        case FoundryLayout.PieceTab t -> piece = t.piece();
                        case FoundryLayout.Step s -> design = FoundryLayout.step(s.row(), design, s.by());
                        case FoundryLayout.Build b -> PacketDistributor.sendToServer(new FoundryActionPayload(this.menu.be.getBlockPos(), FoundryActionPayload.BUILD,
                                piece.ordinal(), design.format()));
                        case FoundryLayout.Restyle r -> PacketDistributor.sendToServer(new FoundryActionPayload(this.menu.be.getBlockPos(), FoundryActionPayload.RESTYLE,
                                0, design.look().format()));
                    }
                    click();
                    return true;
                }
                if (FoundryLayout.in(mx, my, FoundryLayout.VIEW_X0, FoundryLayout.VIEW_Y0, FoundryLayout.VIEW_X1 - FoundryLayout.VIEW_X0,
                        FoundryLayout.VIEW_Y1 - FoundryLayout.VIEW_Y0)) {
                    turning = true;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (turning && page == 1) {
            yaw += (float) dragX * 2.0F;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        turning = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    // ================================================================================================================ drawing
    static void button(GuiGraphics g, int x, int y, int w, int h, boolean active, boolean hover) {
        g.fill(x, y, x + w, y + h, 0xFF202020);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, !active ? 0xFF6A6A6A : hover ? 0xFFC8A060 : 0xFFA88040);
    }

    static void tab(GuiGraphics g, int x, int y, int w, int h, boolean on) {
        g.fill(x, y, x + w, y + h, on ? 0xFF50381A : 0xFF8B8B8B);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, on ? 0xFFA07030 : 0xFFA0A0A0);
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
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, slot.index == 0 ? 0xFF7A5A20 : 0xFF373737);
            g.fill(sx, sy, sx + 17, sy + 17, 0xFFFFFFFF);
            g.fill(sx, sy, sx + 16, sy + 16, 0xFF8B8B8B);
        }
        tab(g, x + FoundryLayout.FAB_X, y + FoundryLayout.TAB_Y, FoundryLayout.FAB_W, FoundryLayout.TAB_H, page == 0);
        tab(g, x + FoundryLayout.SUIT_X, y + FoundryLayout.TAB_Y, FoundryLayout.SUIT_W, FoundryLayout.TAB_H, page == 1);
        tab(g, x + FoundryLayout.IMPL_X, y + FoundryLayout.TAB_Y, FoundryLayout.IMPL_W, FoundryLayout.TAB_H, page == 2);
        // power and progress
        int b0 = x + FoundryLayout.BAR_X0, b1 = x + FoundryLayout.BAR_X1;
        g.fill(b0 - 1, y + FoundryLayout.POWER_Y - 1, b1 + 1, y + FoundryLayout.POWER_Y + 3, 0xFF373737);
        g.fill(b0, y + FoundryLayout.POWER_Y, b1, y + FoundryLayout.POWER_Y + 2, 0xFF102030);
        long max = Math.max(1, this.menu.pair(2));
        int pw = (int) Math.min(b1 - b0, this.menu.pair(0) * (b1 - b0) / max);
        if (pw > 0) g.fill(b0, y + FoundryLayout.POWER_Y, b0 + pw, y + FoundryLayout.POWER_Y + 2, 0xFF00E0FF);
        if (this.menu.get(FoundryBlockEntity.JOB) != 0) {
            g.fill(b0 - 1, y + FoundryLayout.PROGRESS_Y - 1, b1 + 1, y + FoundryLayout.PROGRESS_Y + 3, 0xFF373737);
            g.fill(b0, y + FoundryLayout.PROGRESS_Y, b1, y + FoundryLayout.PROGRESS_Y + 2, 0xFF30200A);
            g.fill(b0, y + FoundryLayout.PROGRESS_Y, b0 + (b1 - b0) * this.menu.get(FoundryBlockEntity.PERCENT) / 100, y + FoundryLayout.PROGRESS_Y + 2, 0xFFFFB347);
        }
        if (page != 1) {
            button(g, x + FoundryLayout.LEFT_X, y + FoundryLayout.PICK_Y, FoundryLayout.ARROW, FoundryLayout.ARROW, true,
                    FoundryLayout.in(mx, my, FoundryLayout.LEFT_X, FoundryLayout.PICK_Y, FoundryLayout.ARROW, FoundryLayout.ARROW));
            button(g, x + FoundryLayout.RIGHT_X, y + FoundryLayout.PICK_Y, FoundryLayout.ARROW, FoundryLayout.ARROW, true,
                    FoundryLayout.in(mx, my, FoundryLayout.RIGHT_X, FoundryLayout.PICK_Y, FoundryLayout.ARROW, FoundryLayout.ARROW));
            button(g, x + FoundryLayout.MAKE_X, y + FoundryLayout.MAKE_Y, FoundryLayout.MAKE_W, FoundryLayout.MAKE_H, canMake(),
                    FoundryLayout.in(mx, my, FoundryLayout.MAKE_X, FoundryLayout.MAKE_Y, FoundryLayout.MAKE_W, FoundryLayout.MAKE_H));
        } else {
            g.fill(x + FoundryLayout.VIEW_X0, y + FoundryLayout.VIEW_Y0, x + FoundryLayout.VIEW_X1, y + FoundryLayout.VIEW_Y1, 0xFF101018);
            g.fill(x + FoundryLayout.VIEW_X0 + 1, y + FoundryLayout.VIEW_Y0 + 1, x + FoundryLayout.VIEW_X1 - 1, y + FoundryLayout.VIEW_Y1 - 1, 0xFF22222E);
            for (CustomSuit.Piece p : CustomSuit.Piece.values()) {
                tab(g, x + FoundryLayout.PIECE_X + p.ordinal() * (FoundryLayout.PIECE_W + FoundryLayout.PIECE_GAP), y + FoundryLayout.PIECE_Y,
                        FoundryLayout.PIECE_W, FoundryLayout.PIECE_H, p == piece);
            }
            for (FoundryLayout.Row r : FoundryLayout.rows(piece)) {
                button(g, x + FoundryLayout.PREV_X, y + r.y(), FoundryLayout.ARROW_S, FoundryLayout.ARROW_S, true,
                        FoundryLayout.in(mx, my, FoundryLayout.PREV_X, r.y(), FoundryLayout.ARROW_S, FoundryLayout.ARROW_S));
                button(g, x + FoundryLayout.NEXT_X, y + r.y(), FoundryLayout.ARROW_S, FoundryLayout.ARROW_S, true,
                        FoundryLayout.in(mx, my, FoundryLayout.NEXT_X, r.y(), FoundryLayout.ARROW_S, FoundryLayout.ARROW_S));
                if (r.kind() == FoundryLayout.Kind.COLOUR) {
                    int sx = x + FoundryLayout.PREV_X + 12;
                    g.fill(sx, y + r.y() + 1, sx + 8, y + r.y() + 8, 0xFF000000);
                    g.fill(sx + 1, y + r.y() + 2, sx + 7, y + r.y() + 7, 0xFF000000 | design.look().rgb(r.colour()));
                }
            }
            List<Need> needs = needs();
            for (int i = 0; i < needs.size(); i++) {
                int nx = x + FoundryLayout.NEEDS_X + i * FoundryLayout.NEED_W;
                g.fill(nx, y + FoundryLayout.NEEDS_Y, nx + 17, y + FoundryLayout.NEEDS_Y + 17, needs.get(i).enough() ? 0xFF3A6A3A : 0xFF7A2A2A);
            }
            button(g, x + FoundryLayout.BUILD_X, y + FoundryLayout.BUILD_Y, FoundryLayout.BUILD_W, FoundryLayout.BUILD_H, canBuild(),
                    FoundryLayout.in(mx, my, FoundryLayout.BUILD_X, FoundryLayout.BUILD_Y, FoundryLayout.BUILD_W, FoundryLayout.BUILD_H));
            button(g, x + FoundryLayout.RESTYLE_X, y + FoundryLayout.BUILD_Y, FoundryLayout.RESTYLE_W, FoundryLayout.BUILD_H, true,
                    FoundryLayout.in(mx, my, FoundryLayout.RESTYLE_X, FoundryLayout.BUILD_Y, FoundryLayout.RESTYLE_W, FoundryLayout.BUILD_H));
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = this.leftPos, y = this.topPos;
        if (page == 2 && FoundryLayout.in(mouseX - x, mouseY - y, FoundryLayout.LEFT_X + FoundryLayout.ARROW, FoundryLayout.PICK_Y,
                FoundryLayout.RIGHT_X - FoundryLayout.LEFT_X - FoundryLayout.ARROW, FoundryLayout.ARROW)) {   // the implant's name: what it does
            List<Component> lines = new ArrayList<>();
            for (String l : Implants.describe(chosenImplant(), DateALiveConfig.implantRules())) lines.add(Component.literal(l));
            g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
        if (page == 1) {
            preview(g, x, y);
            List<Need> needs = needs();
            for (int i = 0; i < needs.size(); i++) {
                Need n = needs.get(i);
                int nx = x + FoundryLayout.NEEDS_X + i * FoundryLayout.NEED_W + 1, ny = y + FoundryLayout.NEEDS_Y + 1;
                ItemStack icon = new ItemStack(FoundryBlockEntity.item(n.part()), Math.max(1, n.count()));
                g.renderItem(icon, nx, ny);
                g.renderItemDecorations(this.font, icon, nx, ny);
                if (FoundryLayout.in(mouseX - x, mouseY - y, FoundryLayout.NEEDS_X + i * FoundryLayout.NEED_W, FoundryLayout.NEEDS_Y, 17, 17)) {
                    g.renderComponentTooltip(this.font, List.of(Component.literal(n.count() + " " + n.part().title), Component.literal((n.enough() ? "§a" : "§c")
                            + "You have " + n.have() + (n.enough() ? "" : " (make them on the Fabricate page)"))), mouseX, mouseY);
                }
            }
            if (FoundryLayout.in(mouseX - x, mouseY - y, FoundryLayout.INFO_X, FoundryLayout.INFO_Y, FoundryLayout.INFO, FoundryLayout.INFO)) {
                List<Component> lines = new ArrayList<>();
                lines.add(Component.literal("§6A whole suit of this design:"));
                for (String s : CustomSuit.summary(design, DateALiveConfig.suitRules(), DateALiveConfig.powerRules())) lines.add(Component.literal("§7" + s));
                g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            }
        }
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, "Fabricate", FoundryLayout.FAB_X + 6, FoundryLayout.TAB_Y + 2, page == 0 ? 0xFFFFFF : 0x404040, false);
        g.drawString(this.font, "Custom Suit", FoundryLayout.SUIT_X + 6, FoundryLayout.TAB_Y + 2, page == 1 ? 0xFFFFFF : 0x404040, false);
        g.drawString(this.font, "Implants", FoundryLayout.IMPL_X + 6, FoundryLayout.TAB_Y + 2, page == 2 ? 0xFFFFFF : 0x404040, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x404040, false);
        if (page == 0) fabLabels(g);
        else if (page == 2) implantLabels(g);
        else suitLabels(g);
        CustomSuit.Status s = this.menu.status();
        String line = s.text;
        int job = this.menu.get(FoundryBlockEntity.JOB);
        if (s == CustomSuit.Status.WORKING || s == CustomSuit.Status.NO_POWER) {
            int w = this.menu.get(FoundryBlockEntity.WHAT);
            List<Implants.Implant> made = Implants.Implant.foundry();
            String what = job == 1 ? (CustomSuit.Part.of(w) == null ? "?" : CustomSuit.Part.of(w).title)
                    : job == 3 ? (w >= 0 && w < made.size() ? made.get(w).title : "?")
                    : CustomSuit.Piece.of(w) == null ? "?" : "your " + CustomSuit.Piece.of(w).title;
            line = s.text + ": " + what + (s == CustomSuit.Status.WORKING ? " (" + this.menu.get(FoundryBlockEntity.LEFT) + "s)" : "");
        }
        boolean good = s == CustomSuit.Status.IDLE || s == CustomSuit.Status.WORKING || s == CustomSuit.Status.DONE;
        g.drawString(this.font, this.font.plainSubstrByWidth(line, FoundryLayout.BAR_X1 - FoundryLayout.BAR_X0), FoundryLayout.BAR_X0, FoundryLayout.STATUS_Y,
                good ? 0x1E6A1E : 0xA02020, false);
    }

    void fabLabels(GuiGraphics g) {
        CustomSuit.Part p = chosenPart();
        g.drawString(this.font, "‹", FoundryLayout.LEFT_X + 4, FoundryLayout.PICK_Y + 2, 0xFFFFFF, false);
        g.drawString(this.font, "›", FoundryLayout.RIGHT_X + 4, FoundryLayout.PICK_Y + 2, 0xFFFFFF, false);
        String title = p.title + (p.makes > 1 ? " (makes " + p.makes + ")" : "");
        g.drawString(this.font, title, (FoundryLayout.W - this.font.width(title)) / 2, FoundryLayout.PICK_Y + 2, 0x202020, false);
        g.drawString(this.font, (Math.floorMod(part, CustomSuit.Part.values().length) + 1) + " of " + CustomSuit.Part.values().length + ": " + what(p),
                FoundryLayout.LEFT_X, FoundryLayout.PICK_Y + 16, 0x505050, false);
        materialLines(g, FoundryBlockEntity.materials(p));
        g.drawString(this.font, "Make", FoundryLayout.MAKE_X + 16, FoundryLayout.MAKE_Y + 4, canMake() ? 0xFFFFFF : 0xA0A0A0, false);
    }

    /** "It takes:" and its lines, green where you have enough. */
    void materialLines(GuiGraphics g, List<String> lines) {
        g.drawString(this.font, "It takes:", FoundryLayout.LEFT_X, FoundryLayout.MATS_Y - 10, 0x404040, false);
        Player pl = player();
        int i = 0;
        for (String line : lines) {
            String[] w = line.trim().split("\\s+", 2);
            if (w.length != 2) continue;
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(w[1]));
            int need = parse(w[0]), have = pl == null || item == null ? 0 : pl.getInventory().countItem(item);
            boolean ok = (pl != null && pl.isCreative()) || have >= need;
            g.drawString(this.font, need + " " + (item == null || item == Items.AIR ? w[1] : item.getDescription().getString()) + "  (" + have + ")",
                    FoundryLayout.LEFT_X + 4, FoundryLayout.MATS_Y + i * FoundryLayout.MAT_ROW, ok ? 0x1E6A1E : 0xA02020, false);
            i++;
        }
    }

    void implantLabels(GuiGraphics g) {
        Implants.Implant i = chosenImplant();
        List<Implants.Implant> all = Implants.Implant.foundry();
        g.drawString(this.font, "‹", FoundryLayout.LEFT_X + 4, FoundryLayout.PICK_Y + 2, 0xFFFFFF, false);
        g.drawString(this.font, "›", FoundryLayout.RIGHT_X + 4, FoundryLayout.PICK_Y + 2, 0xFFFFFF, false);
        g.drawString(this.font, i.title, (FoundryLayout.W - this.font.width(i.title)) / 2, FoundryLayout.PICK_Y + 2, i.tier == Implants.Tier.SPECIAL ? 0x6A2A9A : 0x202020, false);
        g.drawString(this.font, (all.indexOf(i) + 1) + " of " + all.size() + ": " + Implants.foundryLine(i), FoundryLayout.LEFT_X, FoundryLayout.PICK_Y + 16, 0x505050, false);
        materialLines(g, FoundryBlockEntity.implantMaterials(i));
        g.drawString(this.font, "Make", FoundryLayout.MAKE_X + 16, FoundryLayout.MAKE_Y + 4, canMake() ? 0xFFFFFF : 0xA0A0A0, false);
    }

    static int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    static String what(CustomSuit.Part p) {
        return switch (p) {
            case LIGHT_FRAME, BALANCED_FRAME, HEAVY_FRAME -> "plating for any piece";
            case STANDARD_REACTOR, OVERCHARGED_REACTOR, MONOCRYSTAL_REACTOR -> "for a Wiring Suit";
            case VECTOR_THRUSTERS, BURST_THRUSTERS, CRUISE_THRUSTERS -> "for Thruster Boots";
            default -> "for a Wiring Suit: " + CustomSuit.Core.values()[p.ordinal() - CustomSuit.Part.LANCE_CORE.ordinal()].power;
        };
    }

    void suitLabels(GuiGraphics g) {
        g.drawString(this.font, "ⓘ", FoundryLayout.INFO_X, FoundryLayout.INFO_Y, 0xFFB347, false);
        String[] names = {"Head", "Suit", "Legs", "Boots"};
        for (CustomSuit.Piece p : CustomSuit.Piece.values()) {
            int tx = FoundryLayout.PIECE_X + p.ordinal() * (FoundryLayout.PIECE_W + FoundryLayout.PIECE_GAP);
            g.drawString(this.font, names[p.ordinal()], tx + (FoundryLayout.PIECE_W - this.font.width(names[p.ordinal()])) / 2, FoundryLayout.PIECE_Y + 2,
                    p == piece ? 0xFFFFFF : 0x404040, false);
        }
        for (FoundryLayout.Row r : FoundryLayout.rows(piece)) {
            g.drawString(this.font, r.label(), FoundryLayout.LABEL_X, r.y() + 1, 0x303030, false);
            g.drawString(this.font, "‹", FoundryLayout.PREV_X + 2, r.y() + 1, 0xFFFFFF, false);
            g.drawString(this.font, "›", FoundryLayout.NEXT_X + 2, r.y() + 1, 0xFFFFFF, false);
            String v = FoundryLayout.value(r, design);
            int vx = r.kind() == FoundryLayout.Kind.COLOUR ? FoundryLayout.PREV_X + 23 : FoundryLayout.VALUE_X - this.font.width(v) / 2;
            g.drawString(this.font, v, vx, r.y() + 1, r.kind().ordinal() <= FoundryLayout.Kind.THRUSTERS.ordinal() ? 0x6A3A00 : 0x202060, false);
        }
        g.drawString(this.font, "Build", FoundryLayout.BUILD_X + 8, FoundryLayout.BUILD_Y + 3, canBuild() ? 0xFFFFFF : 0xA0A0A0, false);
        g.drawString(this.font, "Restyle", FoundryLayout.RESTYLE_X + 4, FoundryLayout.BUILD_Y + 3, 0xFFFFFF, false);
    }

    // ================================================================================================================ the numbers
    record Need(CustomSuit.Part part, int count, int have) {
        boolean enough() {
            return have >= count;
        }
    }

    List<Need> needs() {
        int[] counts = new int[CustomSuit.Part.values().length];
        for (CustomSuit.Part p : CustomSuit.parts(piece, design, DateALiveConfig.foundryRules())) counts[p.ordinal()]++;
        Player pl = player();
        List<Need> out = new ArrayList<>();
        for (CustomSuit.Part p : CustomSuit.Part.values()) {
            if (counts[p.ordinal()] == 0) continue;
            int have = pl == null ? 0 : pl.isCreative() ? 999 : pl.getInventory().countItem(FoundryBlockEntity.item(p));
            out.add(new Need(p, counts[p.ordinal()], have));
        }
        return out;
    }

    boolean idle() {
        return this.menu.get(FoundryBlockEntity.JOB) == 0 && this.menu.slots.get(0).getItem().isEmpty() && this.menu.status() != CustomSuit.Status.NOT_IN_ORBIT;
    }

    boolean canMake() {
        Player p = player();
        return idle() && p != null && WorkshopControllerBlockEntity.has(p, page == 2 ? FoundryBlockEntity.implantMaterials(chosenImplant()) : FoundryBlockEntity.materials(chosenPart()));
    }

    boolean canBuild() {
        Player p = player();
        if (!idle() || p == null || !WizardProgress.isWizard(p)) return false;
        for (Need n : needs()) if (!n.enough()) return false;
        return true;
    }

    // ================================================================================================================ the preview
    /** You, in the suit as designed: a copy of you (your skin) wearing a piece of each kind built to the design. */
    void preview(GuiGraphics g, int x, int y) {
        Minecraft mc = this.minecraft;
        if (mc == null || mc.level == null || mc.player == null) return;
        if (model == null || model.level() != mc.level) {
            GameProfile profile = mc.player.getGameProfile();
            model = new RemotePlayer(mc.level, profile);
        }
        model.setItemSlot(EquipmentSlot.HEAD, CustomCrUnitItem.make(CustomSuit.Piece.HELMET, design));
        model.setItemSlot(EquipmentSlot.CHEST, CustomCrUnitItem.make(CustomSuit.Piece.SUIT, design));
        model.setItemSlot(EquipmentSlot.LEGS, CustomCrUnitItem.make(CustomSuit.Piece.LEGS, design));
        model.setItemSlot(EquipmentSlot.FEET, CustomCrUnitItem.make(CustomSuit.Piece.BOOTS, design));
        model.setYBodyRot(180F);
        model.setYHeadRot(180F);
        model.yBodyRotO = 180F;
        model.yHeadRotO = 180F;
        model.setXRot(0);
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI).rotateY((float) Math.toRadians(yaw));
        float cx = x + (FoundryLayout.VIEW_X0 + FoundryLayout.VIEW_X1) / 2.0F, cy = y + (FoundryLayout.VIEW_Y0 + FoundryLayout.VIEW_Y1) / 2.0F + 4;
        g.enableScissor(x + FoundryLayout.VIEW_X0 + 1, y + FoundryLayout.VIEW_Y0 + 1, x + FoundryLayout.VIEW_X1 - 1, y + FoundryLayout.VIEW_Y1 - 1);
        InventoryScreen.renderEntityInInventory(g, cx, cy, 52.0F, new Vector3f(0.0F, 0.9F, 0.0F), pose, null, model);   // centred: half her height down
        g.disableScissor();
    }
}
