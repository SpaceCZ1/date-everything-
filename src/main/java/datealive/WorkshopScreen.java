package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The Prototype Workshop's window, drawn with plain rectangles, in two tabs.
 * <ul>
 *   <li>Research: pick a part (the arrows), build a guess from the elements (click one to add it, click a place to clear it),
 *   and Test it: each test says how many elements are right and in the right place (green) and right but in the wrong place
 *   (yellow: "close"). The clues in the DEM logbooks narrow it down.</li>
 *   <li>Design: pick what to build (a weapon, or a module of a kind) and a part for each of its slots (only the parts you know
 *   can be built), see its numbers and materials, and Build it.</li>
 * </ul>
 * Under both: what's wrong or ready, the power, the build's progress, and the output slot.
 */
public class WorkshopScreen extends AbstractContainerScreen<WorkshopMenu> {
    static final int TAB_Y = 3, TAB_H = 12, RESEARCH_X = 118, DESIGN_X = 172, TAB_W = 52;
    static final int HISTORY_ROWS = 3, PEGS_X = 74, ROW1 = 20, PALETTE_Y = 34, BOX = 24, BOX_GAP = 2, GUESS_Y = 52, HISTORY_Y = 72, STATUS_Y = 122, POWER_Y = 133, PROGRESS_Y = 138;
    static final int[] COLOURS = {0xFFE05050, 0xFFE0A030, 0xFFE0E040, 0xFF60D060, 0xFF40C0E0, 0xFF5070F0, 0xFFB060E0, 0xFFE070B0};

    private boolean design;
    private int tech;
    private int[] guess = new int[0];
    private Prototypes.Gear gear = Prototypes.Gear.WEAPON;
    private final int[] picks = new int[4];

    public WorkshopScreen(WorkshopMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = WorkshopMenu.WIDTH;
        this.imageHeight = WorkshopMenu.HEIGHT;
    }

    Player player() {
        return this.minecraft == null ? null : this.minecraft.player;
    }

    Prototypes.Part part() {
        List<Prototypes.Part> t = Prototypes.techs();
        return t.get(Math.floorMod(tech, t.size()));
    }

    Prototypes.Design current() {
        Prototypes.Part[] parts = new Prototypes.Part[gear.slots.length];
        for (int i = 0; i < parts.length; i++) {
            List<Prototypes.Part> options = Prototypes.parts(gear.slots[i]);
            parts[i] = options.get(Math.floorMod(picks[i], options.size()));
        }
        return new Prototypes.Design(gear, parts);
    }

    boolean known(Prototypes.Part p) {
        Player pl = player();
        return p.basic || !this.menu.researchOn() || (pl != null && PrototypeResearch.of(pl).solved(p));
    }

    // ================================================================================================================ clicks
    static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    void click() {
        if (this.minecraft != null) this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mx = mouseX - this.leftPos, my = mouseY - this.topPos;
        if (button == 0) {
            if (in(mx, my, RESEARCH_X, TAB_Y, TAB_W, TAB_H)) { design = false; click(); return true; }
            if (in(mx, my, DESIGN_X, TAB_Y, TAB_W, TAB_H)) { design = true; click(); return true; }
            if (design ? designClick(mx, my) : researchClick(mx, my)) {
                click();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    boolean researchClick(double mx, double my) {
        Prototypes.CodeRules r = this.menu.codeRules();
        if (guess.length != r.length()) {
            guess = new int[r.length()];
            Arrays.fill(guess, -1);
        }
        if (in(mx, my, 8, ROW1 - 2, 12, 12)) { tech--; return true; }
        if (in(mx, my, 150, ROW1 - 2, 12, 12)) { tech++; return true; }
        for (int e = 0; e < r.elements(); e++) {
            if (in(mx, my, 8 + e * (BOX + BOX_GAP), PALETTE_Y, BOX, 14)) {
                for (int i = 0; i < guess.length; i++) if (guess[i] < 0) { guess[i] = e; return true; }
                return true;
            }
        }
        for (int i = 0; i < guess.length; i++) {
            if (in(mx, my, 8 + i * 20, GUESS_Y, 16, 16)) { guess[i] = -1; return true; }
        }
        if (in(mx, my, 132, GUESS_Y, 40, 16)) { Arrays.fill(guess, -1); return true; }
        if (in(mx, my, 176, GUESS_Y, 48, 16)) {
            if (Prototypes.valid(guess, r)) {
                PacketDistributor.sendToServer(new WorkshopActionPayload(this.menu.pos(), WorkshopActionPayload.TEST, part().ordinal(), WorkshopActionPayload.text(guess)));
            }
            return true;
        }
        return false;
    }

    boolean designClick(double mx, double my) {
        Prototypes.Gear[] all = Prototypes.Gear.values();
        if (in(mx, my, 8, ROW1 - 2, 12, 12)) { gear = all[Math.floorMod(gear.ordinal() - 1, all.length)]; return true; }
        if (in(mx, my, 150, ROW1 - 2, 12, 12)) { gear = all[(gear.ordinal() + 1) % all.length]; return true; }
        for (int i = 0; i < gear.slots.length; i++) {
            int y = slotRow(i);
            if (in(mx, my, 62, y - 2, 12, 12)) { picks[i]--; return true; }
            if (in(mx, my, 190, y - 2, 12, 12)) { picks[i]++; return true; }
        }
        if (in(mx, my, 176, 104, 48, 16)) {
            PacketDistributor.sendToServer(new WorkshopActionPayload(this.menu.pos(), WorkshopActionPayload.BUILD, 0, current().format()));
            return true;
        }
        return false;
    }

    static int slotRow(int i) {
        return 36 + i * 12;
    }

    // ================================================================================================================ drawing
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
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, slot.index < WorkshopMenu.OWN ? 0xFF6A2A6A : 0xFF373737);
            g.fill(sx, sy, sx + 17, sy + 17, 0xFFFFFFFF);
            g.fill(sx, sy, sx + 16, sy + 16, 0xFF8B8B8B);
        }
        tab(g, x + RESEARCH_X, y + TAB_Y, !design);
        tab(g, x + DESIGN_X, y + TAB_Y, design);
        g.fill(x + 6, y + 16, x + this.imageWidth - 6, y + 120, 0xFFB0B0B0);
        // power and progress
        int bx0 = x + 8, bx1 = x + 198;
        g.fill(bx0 - 1, y + POWER_Y - 1, bx1 + 1, y + POWER_Y + 4, 0xFF373737);
        g.fill(bx0, y + POWER_Y, bx1, y + POWER_Y + 3, 0xFF102030);
        int pw = (int) Math.min(bx1 - bx0, (long) this.menu.energy() * (bx1 - bx0) / this.menu.maxEnergy());
        if (pw > 0) g.fill(bx0, y + POWER_Y, bx0 + pw, y + POWER_Y + 3, 0xFF00E0FF);
        if (this.menu.building()) {
            g.fill(bx0 - 1, y + PROGRESS_Y - 1, bx1 + 1, y + PROGRESS_Y + 4, 0xFF373737);
            int done = (int) ((long) (bx1 - bx0) * (this.menu.totalTicks() - this.menu.ticksLeft()) / this.menu.totalTicks());
            g.fill(bx0, y + PROGRESS_Y, bx1, y + PROGRESS_Y + 3, 0xFF2A1A30);
            g.fill(bx0, y + PROGRESS_Y, bx0 + Math.max(0, done), y + PROGRESS_Y + 3, 0xFFD070FF);
        }
        if (design) drawDesignBg(g, x, y, mouseX, mouseY);
        else drawResearchBg(g, x, y, mouseX, mouseY);
    }

    void tab(GuiGraphics g, int x, int y, boolean on) {
        g.fill(x, y, x + TAB_W, y + TAB_H, on ? 0xFF3A2A50 : 0xFF8B8B8B);
        g.fill(x + 1, y + 1, x + TAB_W - 1, y + TAB_H - 1, on ? 0xFF6A4A90 : 0xFFA0A0A0);
    }

    void button(GuiGraphics g, int x, int y, int w, int h, boolean active, boolean hover) {
        g.fill(x, y, x + w, y + h, 0xFF202020);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, !active ? 0xFF6A6A6A : hover ? 0xFF7A9AC8 : 0xFF5A7AA8);
    }

    void drawResearchBg(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        Prototypes.CodeRules r = this.menu.codeRules();
        if (guess.length != r.length()) {
            guess = new int[r.length()];
            Arrays.fill(guess, -1);
        }
        double mx = mouseX - x, my = mouseY - y;
        button(g, x + 8, y + ROW1 - 2, 12, 12, true, in(mx, my, 8, ROW1 - 2, 12, 12));
        button(g, x + 150, y + ROW1 - 2, 12, 12, true, in(mx, my, 150, ROW1 - 2, 12, 12));
        for (int e = 0; e < r.elements(); e++) {
            int bx = x + 8 + e * (BOX + BOX_GAP);
            g.fill(bx, y + PALETTE_Y, bx + BOX, y + PALETTE_Y + 14, 0xFF202020);
            g.fill(bx + 1, y + PALETTE_Y + 1, bx + BOX - 1, y + PALETTE_Y + 13, in(mx, my, 8 + e * (BOX + BOX_GAP), PALETTE_Y, BOX, 14) ? 0xFF505A64 : 0xFF343C44);
            g.fill(bx + 2, y + PALETTE_Y + 2, bx + 5, y + PALETTE_Y + 12, COLOURS[e]);
        }
        for (int i = 0; i < guess.length; i++) {
            int bx = x + 8 + i * 20;
            g.fill(bx, y + GUESS_Y, bx + 16, y + GUESS_Y + 16, 0xFF202020);
            g.fill(bx + 1, y + GUESS_Y + 1, bx + 15, y + GUESS_Y + 15, guess[i] < 0 ? 0xFF505050 : COLOURS[guess[i]]);
        }
        button(g, x + 132, y + GUESS_Y, 40, 16, true, in(mx, my, 132, GUESS_Y, 40, 16));
        button(g, x + 176, y + GUESS_Y, 48, 16, Prototypes.valid(guess, r), in(mx, my, 176, GUESS_Y, 48, 16));
        // the tests so far: green for each in the right place, yellow for each in the wrong one
        Player p = player();
        if (p == null) return;
        List<Prototypes.Test> tests = PrototypeResearch.of(p).tests(part());
        int from = Math.max(0, tests.size() - HISTORY_ROWS);
        for (int k = from; k < tests.size(); k++) {
            Prototypes.Test t = tests.get(k);
            int ty = y + HISTORY_Y + 12 + (k - from) * 11;
            for (int i = 0; i < t.guess().length; i++) {
                int e = t.guess()[i];
                g.fill(x + 8 + i * 10, ty, x + 16 + i * 10, ty + 8, e >= 0 && e < COLOURS.length ? COLOURS[e] : 0xFF505050);
            }
            int px = x + PEGS_X;
            for (int i = 0; i < t.exact(); i++) g.fill(px + i * 7, ty + 1, px + i * 7 + 5, ty + 6, 0xFF20B040);
            px += t.exact() * 7;
            for (int i = 0; i < t.partial(); i++) g.fill(px + i * 7, ty + 1, px + i * 7 + 5, ty + 6, 0xFFE0C020);
        }
    }

    void drawDesignBg(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        double mx = mouseX - x, my = mouseY - y;
        button(g, x + 8, y + ROW1 - 2, 12, 12, true, in(mx, my, 8, ROW1 - 2, 12, 12));
        button(g, x + 150, y + ROW1 - 2, 12, 12, true, in(mx, my, 150, ROW1 - 2, 12, 12));
        for (int i = 0; i < gear.slots.length; i++) {
            int ry = slotRow(i);
            button(g, x + 62, y + ry - 2, 12, 12, true, in(mx, my, 62, ry - 2, 12, 12));
            button(g, x + 190, y + ry - 2, 12, 12, true, in(mx, my, 190, ry - 2, 12, 12));
        }
        Player p = player();
        boolean ready = p != null && this.menu.getBlockEntity() != null && designStatus(p) == WorkshopShape.BuildStatus.READY;
        button(g, x + 176, y + 104, 48, 16, ready, in(mx, my, 176, 104, 48, 16));
    }

    WorkshopShape.Result shown() {
        int[] mods = new int[WorkshopShape.Module.values().length];
        for (WorkshopShape.Module m : WorkshopShape.Module.values()) mods[m.ordinal()] = this.menu.count(m);
        return new WorkshopShape.Result(this.menu.floorWidth(), this.menu.floorDepth(), mods, this.menu.problem());
    }

    WorkshopShape.BuildStatus designStatus(Player p) {
        Prototypes.Design d = current();
        boolean known = true;
        for (Prototypes.Part part : d.parts()) known &= known(part);
        return WorkshopShape.buildStatus(shown(), this.menu.building(), known, d.needsForge(), this.menu.slots.get(0).getItem().isEmpty(),
                WorkshopControllerBlockEntity.has(p, WorkshopControllerBlockEntity.materials(d)), this.menu.energy(), this.menu.buildFePerTick());
    }

    Prototypes.ResearchStatus researchStatus(Player p) {
        Prototypes.Part part = part();
        Prototypes.CodeRules r = this.menu.codeRules();
        Prototypes.Research research = PrototypeResearch.of(p);
        WorkshopShape.Result s = shown();
        return Prototypes.researchStatus(s.built(), s.has(WorkshopShape.Module.ANALYZER), known(part), research.open(part), Prototypes.valid(guess, r),
                WorkshopControllerBlockEntity.has(p, r.testMaterials()), this.menu.energy(), this.menu.testCost());
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 8, 5, 0xFF404040, false);
        g.drawString(this.font, "Research", RESEARCH_X + (TAB_W - this.font.width("Research")) / 2, TAB_Y + 2, 0xFFFFFFFF, false);
        g.drawString(this.font, "Design", DESIGN_X + (TAB_W - this.font.width("Design")) / 2, TAB_Y + 2, 0xFFFFFFFF, false);
        Player p = player();
        if (p == null) return;
        if (design) designLabels(g, p);
        else researchLabels(g, p);
        String status;
        int colour;
        if (!this.menu.built()) {
            status = this.menu.problem().text;
            colour = 0xFFC03030;
        } else if (this.menu.building()) {
            status = "Building... " + Salvage.clock(this.menu.ticksLeft());
            colour = 0xFF7A2E8B;
        } else if (design) {
            WorkshopShape.BuildStatus st = designStatus(p);
            status = st.text();
            colour = st == WorkshopShape.BuildStatus.READY ? 0xFF2E8B3A : 0xFFC03030;
        } else {
            Prototypes.ResearchStatus st = this.menu.researchOn() ? researchStatus(p) : Prototypes.ResearchStatus.KNOWN;
            status = this.menu.researchOn() ? st.text() : "Research is off: all parts known";
            colour = st == Prototypes.ResearchStatus.READY ? 0xFF2E8B3A : st == Prototypes.ResearchStatus.KNOWN ? 0xFF2E6B8B : 0xFFC03030;
        }
        g.drawString(this.font, this.font.plainSubstrByWidth(status, 194), 8, STATUS_Y, colour, false);
    }

    void researchLabels(GuiGraphics g, Player p) {
        Prototypes.Part part = part();
        Prototypes.Research research = PrototypeResearch.of(p);
        g.drawString(this.font, "<", 12, ROW1, 0xFFFFFFFF, false);
        g.drawString(this.font, ">", 154, ROW1, 0xFFFFFFFF, false);
        String name = part.title;
        g.drawString(this.font, name, 85 - this.font.width(name) / 2, ROW1, known(part) ? 0xFF2E6B8B : 0xFF303030, false);
        String side = known(part) ? "Known" : !research.open(part) ? "Locked" : research.tries(part) + " tests";
        g.drawString(this.font, side, 224 - this.font.width(side), ROW1, known(part) ? 0xFF2E8B3A : research.open(part) ? 0xFF404040 : 0xFFC03030, false);
        Prototypes.CodeRules r = this.menu.codeRules();
        for (int e = 0; e < r.elements(); e++) {
            String l = String.valueOf(Prototypes.LETTERS[e]);
            g.drawString(this.font, l, 8 + e * (BOX + BOX_GAP) + 9, PALETTE_Y + 3, 0xFFFFFFFF, false);
        }
        for (int i = 0; i < guess.length; i++) {
            if (guess[i] < 0) continue;
            String l = String.valueOf(Prototypes.LETTERS[guess[i]]);
            g.drawString(this.font, l, 8 + i * 20 + 8 - this.font.width(l) / 2, GUESS_Y + 4, 0xFF000000, false);
        }
        g.drawString(this.font, "Clear", 152 - this.font.width("Clear") / 2, GUESS_Y + 4, 0xFFFFFFFF, false);
        g.drawString(this.font, "Test", 200 - this.font.width("Test") / 2, GUESS_Y + 4, 0xFFFFFFFF, false);
        List<Prototypes.Test> tests = research.tests(part);
        g.drawString(this.font, tests.isEmpty() ? "No tests yet (logbooks hold clues)." : "Your last tests:", 8, HISTORY_Y, 0xFF404040, false);
        int from = Math.max(0, tests.size() - HISTORY_ROWS);
        for (int k = from; k < tests.size(); k++) {
            Prototypes.Test t = tests.get(k);
            String s = t.exact() + " right, " + t.partial() + " close";
            g.drawString(this.font, s, 224 - this.font.width(s), HISTORY_Y + 12 + (k - from) * 11, 0xFF404040, false);
        }
    }

    void designLabels(GuiGraphics g, Player p) {
        g.drawString(this.font, "<", 12, ROW1, 0xFFFFFFFF, false);
        g.drawString(this.font, ">", 154, ROW1, 0xFFFFFFFF, false);
        String title = gear.title.replace("Prototype ", "");
        g.drawString(this.font, title, 85 - this.font.width(title) / 2, ROW1, 0xFF7A2E8B, false);
        Prototypes.Design d = current();
        for (int i = 0; i < gear.slots.length; i++) {
            int ry = slotRow(i);
            Prototypes.Part part = d.parts()[i];
            g.drawString(this.font, gear.slots[i].title, 8, ry, 0xFF404040, false);
            g.drawString(this.font, "<", 66, ry, 0xFFFFFFFF, false);
            g.drawString(this.font, ">", 194, ry, 0xFFFFFFFF, false);
            String name = (known(part) ? "" : "? ") + part.title + (part.forge ? " (Forge)" : "");
            g.drawString(this.font, this.font.plainSubstrByWidth(name, 110), 132 - Math.min(110, this.font.width(name)) / 2, ry, known(part) ? 0xFF1E4A66 : 0xFFC03030, false);
        }
        List<String> lines = stats(d);
        for (int i = 0; i < lines.size(); i++) g.drawString(this.font, lines.get(i), 8, 86 + i * 10, 0xFF404040, false);
        List<String> mats = WorkshopControllerBlockEntity.materials(d);
        StringBuilder sb = new StringBuilder("Needs ");
        for (int i = 0; i < mats.size(); i++) {
            String[] m = mats.get(i).split("\\s+", 2);
            sb.append(i == 0 ? "" : ", ").append(m[0]).append(' ').append(m.length > 1 ? m[1].substring(m[1].indexOf(':') + 1).replace('_', ' ') : "");
        }
        boolean have = WorkshopControllerBlockEntity.has(p, mats);
        g.drawString(this.font, this.font.plainSubstrByWidth(sb.toString(), 164), 8, 108, have ? 0xFF2E6B3A : 0xFF903030, false);
        g.drawString(this.font, "Build", 200 - this.font.width("Build") / 2, 108, 0xFFFFFFFF, false);
    }

    static List<String> stats(Prototypes.Design d) {
        List<String> out = new ArrayList<>();
        if (d.gear() == Prototypes.Gear.WEAPON) {
            Prototypes.WeaponStats st = Prototypes.weapon(d, PrototypeWeaponItem.statRules());
            out.add("Damage " + st.damage() / 10.0 + (st.pellets() > 1 ? " x" + st.pellets() : "") + ", every " + st.cooldown() / 20.0 + "s");
            out.add(st.heat() + " heat a shot, cools " + st.cooling() + "/s" + (st.pierce() > 0 ? ", pierces " + st.pierce() : ""));
        } else {
            Prototypes.ModuleStats m = Prototypes.module(d, PrototypeWeaponItem.statRules());
            out.add("Tier " + Wizards.roman(m.tier()) + " at " + m.effect() + "%, " + m.heat() + "% heat");
            out.add("Bandwidth " + (m.costDelta() >= 0 ? "+" : "") + m.costDelta() + " on its tier's");
        }
        return out;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);                          // draws the background (and renderBg) once: 1.21's render does
        this.renderTooltip(g, mouseX, mouseY);
        int x = this.leftPos, y = this.topPos;
        double mx = mouseX - x, my = mouseY - y;
        Player p = player();
        if (in(mx, my, 8, POWER_Y - 1, 190, 5)) {
            g.renderTooltip(this.font, Component.literal(String.format("%,d / %,d FE", this.menu.energy(), this.menu.maxEnergy())), mouseX, mouseY);
        }
        if (p == null) return;
        List<Component> tip = new ArrayList<>();
        if (!design) {
            Prototypes.CodeRules r = this.menu.codeRules();
            for (int e = 0; e < r.elements(); e++) {
                if (in(mx, my, 8 + e * (BOX + BOX_GAP), PALETTE_Y, BOX, 14)) tip.add(Component.literal(Prototypes.ELEMENTS[e]));
            }
            if (in(mx, my, 176, GUESS_Y, 48, 16)) {
                tip.add(Component.literal("§bTest this code"));
                tip.add(Component.literal(String.format("§7%,d FE", this.menu.testCost())));
                for (String line : r.testMaterials()) tip.add(Component.literal("§7" + line));
            }
            Prototypes.Part part = part();
            if (in(mx, my, 20, ROW1 - 2, 128, 12)) {
                tip.add(Component.literal("§b" + part.title + " §8(" + part.slot.title + ")"));
                Prototypes.Part req = Prototypes.Part.of(part.requires);
                if (req != null) tip.add(Component.literal("§7Needs the " + req.title + " worked out first"));
                if (part.forge) tip.add(Component.literal("§7Building with it needs a Fusion Forge"));
            }
        } else {
            Prototypes.Design d = current();
            if (in(mx, my, 176, 104, 48, 16) || in(mx, my, 8, 104, 160, 14)) {
                tip.add(Component.literal("§bMaterials"));
                for (String line : WorkshopControllerBlockEntity.materials(d)) {
                    boolean have = WorkshopControllerBlockEntity.has(p, List.of(line));
                    tip.add(Component.literal((have ? "§a" : "§c") + line));
                }
                tip.add(Component.literal(String.format("§7%,d FE a tick", this.menu.buildFePerTick())));
            }
            for (int i = 0; i < gear.slots.length; i++) {
                if (in(mx, my, 76, slotRow(i) - 2, 112, 12)) {
                    Prototypes.Part part = d.parts()[i];
                    tip.add(Component.literal("§b" + part.title));
                    if (!known(part)) tip.add(Component.literal("§cNot worked out yet (Research tab)"));
                    if (part.forge) tip.add(Component.literal("§7Needs a Fusion Forge in the Workshop"));
                }
            }
        }
        if (!tip.isEmpty()) g.renderComponentTooltip(this.font, tip, mouseX, mouseY);
    }
}
