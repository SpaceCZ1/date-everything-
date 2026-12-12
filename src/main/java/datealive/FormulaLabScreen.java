package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * The Formula Lab window, drawn with plain rectangles like the furnace (no texture file needed). The arrows at the top pick what
 * to research: the Spirit Formula, or a Fabricator Blueprint. Empty slots show a faint picture of what goes there; the
 * materials list says what's still missing; the power bar has a line at what one research needs.
 */
public class FormulaLabScreen extends AbstractContainerScreen<FormulaLabMenu> {
    static final int BAR_X = 152, BAR_Y = 18, BAR_W = 14, BAR_H = 44, BUTTON_X = 92, BUTTON_Y = 50, BUTTON_W = 54, BUTTON_H = 16,
            STATUS_Y = 70, NEEDS_Y = 82, TEXT_RIGHT = 168, ARROW_W = 12, ARROW_Y = 3, NEXT_X = 156;
    private Button research, previous, next;

    public FormulaLabScreen(FormulaLabMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 206;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        research = this.addRenderableWidget(Button.builder(Component.literal("Research"), b -> {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, FormulaLabMenu.START_BUTTON);
            }
        }).bounds(this.leftPos + BUTTON_X, this.topPos + BUTTON_Y, BUTTON_W, BUTTON_H).build());
        previous = this.addRenderableWidget(Button.builder(Component.literal("‹"), b -> click(FormulaLabMenu.PREVIOUS_PROJECT))
                .bounds(this.leftPos + 8, this.topPos + ARROW_Y, ARROW_W, ARROW_W).build());
        next = this.addRenderableWidget(Button.builder(Component.literal("›"), b -> click(FormulaLabMenu.NEXT_PROJECT))
                .bounds(this.leftPos + NEXT_X, this.topPos + ARROW_Y, ARROW_W, ARROW_W).build());
    }

    private void click(int button) {
        if (this.minecraft != null && this.minecraft.gameMode != null) this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (research != null) research.active = this.menu.status().ready();
        boolean pick = this.menu.projects().size() > 1 && this.menu.mode() == FormulaLabConsoleBlockEntity.Mode.IDLE;
        if (previous != null) previous.visible = previous.active = pick;
        if (next != null) next.visible = next.active = pick;
    }

    /** The project's name as the title row shows it: shortened to fit between the arrows. */
    String shownTitle(ResearchProjects.Project p) {
        if (p == null) return "Formula Lab";
        String t = p.title();
        if (this.font.width(t) > NEXT_X - 22 && t.endsWith(" Blueprint")) t = t.substring(0, t.length() - " Blueprint".length()) + " BP";
        return this.font.plainSubstrByWidth(t, NEXT_X - 22);
    }

    /** An item by its id, for the faint pictures and the materials list (air if unknown). */
    static Item item(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl == null ? Items.AIR : BuiltInRegistries.ITEM.get(rl);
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

        // faint pictures of what goes in each empty slot (for the project picked)
        ResearchProjects.Project p = this.menu.project();
        boolean formula = p == null || p.formula();
        ghost(g, FormulaLabConsoleBlockEntity.BLANK, new ItemStack(formula ? DateALiveMod.BLANK_FORMULA.get() : DateALiveMod.BLANK_SCHEMATIC.get()));
        if (formula) ghost(g, FormulaLabConsoleBlockEntity.BLUEPRINT, new ItemStack(DateALiveMod.FORMULA_BLUEPRINT.get()));
        else if (p.prerequisite() != null && FabricatorRecipes.Family.of(p.prerequisite()) != null) {
            ghost(g, FormulaLabConsoleBlockEntity.BLUEPRINT, FabricatorBlueprintItem.of(FabricatorRecipes.Family.of(p.prerequisite())));
        }
        List<ResearchMaterials.Need> needs = ResearchMaterials.parse(this.menu.needs()).needs();
        for (int i = 0; i < needs.size() && i < FormulaLabConsoleBlockEntity.MATERIALS; i++) {
            if (!needs.get(i).tag()) ghost(g, FormulaLabConsoleBlockEntity.MATERIAL + i, new ItemStack(item(needs.get(i).id()), needs.get(i).count()));
        }
        ghost(g, FormulaLabConsoleBlockEntity.OUTPUT, formula ? new ItemStack(DateALiveMod.SPIRIT_FORMULA.get()) : FabricatorBlueprintItem.of(p.family()));

        // the arrow: how far the research has come
        int ax = x + 88, ay = y + 33;
        g.fill(ax, ay + 5, ax + 24, ay + 11, 0xFF4A4A4A);
        int done = this.menu.mode() == FormulaLabConsoleBlockEntity.Mode.IDLE ? 0 : Math.round(this.menu.progress() * 24.0F / 100);
        if (done > 0) g.fill(ax, ay + 5, ax + done, ay + 11, 0xFFD070FF);
        g.fill(ax + 24, ay + 2, ax + 27, ay + 14, done >= 24 ? 0xFFD070FF : 0xFF4A4A4A);

        // power, with a line at what a research needs
        int bx = x + BAR_X, by = y + BAR_Y;
        g.fill(bx - 1, by - 1, bx + BAR_W + 1, by + BAR_H + 1, 0xFF373737);
        g.fill(bx, by, bx + BAR_W, by + BAR_H, 0xFF2A1A2E);
        int filled = (int) Math.min(BAR_H, (long) this.menu.energy() * BAR_H / this.menu.capacity());
        if (filled > 0) g.fill(bx, by + BAR_H - filled, bx + BAR_W, by + BAR_H, 0xFF7A3CFF);
        int line = (int) Math.min(BAR_H, (long) this.menu.cost() * BAR_H / this.menu.capacity());
        g.fill(bx - 2, by + BAR_H - line, bx + BAR_W + 2, by + BAR_H - line + 1, 0xFFFFE060);
    }

    private void ghost(GuiGraphics g, int index, ItemStack stack) {
        Slot slot = this.menu.slots.get(index);
        if (slot.hasItem() || stack.isEmpty()) return;
        int sx = this.leftPos + slot.x, sy = this.topPos + slot.y;
        g.renderItem(stack, sx, sy);
        g.fill(sx, sy, sx + 16, sy + 16, 0xA08B8B8B);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // the title row names the project (the arrows beside it pick another)
        ResearchProjects.Project p = this.menu.project();
        String title = this.menu.projects().size() > 1 ? shownTitle(p) : "Formula Lab";
        g.drawString(this.font, title, (8 + NEXT_X + ARROW_W) / 2 - this.font.width(title) / 2, 5, 0xFF404040, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFF404040, false);
        FormulaResearch.Status st = this.menu.status();
        String text = FormulaResearch.text(st, p);
        if (st == FormulaResearch.Status.NOT_BUILT && this.menu.wrongSpots() > 0) text = "Lab not built: " + this.menu.wrongSpots() + " wrong";
        if (st == FormulaResearch.Status.BUSY && this.menu.mode() == FormulaLabConsoleBlockEntity.Mode.AUTO) text = "Researching... " + this.menu.progress() + "%";
        int color = st.ready() ? 0xFF2E8B3A : st == FormulaResearch.Status.BUSY ? 0xFF8030B0 : 0xFFC03030;
        g.drawString(this.font, text, 8, STATUS_Y, color, false);

        // the materials, green when they're there, red when not
        List<ResearchMaterials.Need> needs = ResearchMaterials.parse(this.menu.needs()).needs();
        List<ResearchMaterials.Need> missing = ResearchMaterials.missing(needs, this.menu.materialStacks());
        int lx = 8, ly = NEEDS_Y;
        g.drawString(this.font, "Needs:", lx, ly, 0xFF404040, false);
        lx += this.font.width("Needs: ");
        for (ResearchMaterials.Need n : needs) {
            String part = n.count() + " " + name(n);
            boolean short_ = missing.stream().anyMatch(m -> m.id().equals(n.id()) && m.tag() == n.tag());
            if (lx + this.font.width(part) > TEXT_RIGHT) { lx = 8; ly += 10; }
            if (ly + 9 > this.inventoryLabelY) {                     // a very long list: the faint pictures show the rest
                g.drawString(this.font, "…", TEXT_RIGHT - 4, ly - 10, 0xFF404040, false);
                break;
            }
            g.drawString(this.font, part, lx, ly, short_ ? 0xFFC03030 : 0xFF2E8B3A, false);
            lx += this.font.width(part + "  ");
        }
    }

    /** "Diamond", or the tag's name for a tag. */
    String name(ResearchMaterials.Need n) {
        if (n.tag()) return "#" + n.id();
        Item it = item(n.id());
        return it == Items.AIR ? n.id() : new ItemStack(it).getHoverName().getString();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
        int bx = this.leftPos + BAR_X, by = this.topPos + BAR_Y;
        if (mouseX >= bx && mouseX < bx + BAR_W && mouseY >= by && mouseY < by + BAR_H) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal(String.format("%,d / %,d FE", this.menu.energy(), this.menu.capacity())));
            lines.add(Component.literal(String.format("§eA research needs %,d FE", this.menu.cost())));
            lines.add(Component.literal("§7Feed power into the console or any casing."));
            g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
        ResearchProjects.Project p = this.menu.project();
        Slot bp = this.menu.slots.get(FormulaLabConsoleBlockEntity.BLUEPRINT);
        int bx0 = this.leftPos + bp.x, by0 = this.topPos + bp.y;
        if (p != null && !bp.hasItem() && mouseX >= bx0 && mouseX < bx0 + 16 && mouseY >= by0 && mouseY < by0 + 16) {
            String what = p.blueprintText();
            g.renderTooltip(this.font, Component.literal(what.isEmpty() ? "§7This research needs no blueprint" : "§7Put in " + what), mouseX, mouseY);
        }
        if (this.menu.status() == FormulaResearch.Status.NOT_BUILT && mouseX >= this.leftPos + 8 && mouseX < this.leftPos + TEXT_RIGHT
                && mouseY >= this.topPos + STATUS_Y - 2 && mouseY < this.topPos + STATUS_Y + 10) {
            g.renderTooltip(this.font, this.font.split(Component.literal("Build a 3x3x3 cube of Lab Casing behind the console: a glass "
                    + "window in the middle of each other side of the middle layer, and the very middle empty. Right-click the console "
                    + "to mark the wrong spots."), 200), mouseX, mouseY);
        }
    }
}
