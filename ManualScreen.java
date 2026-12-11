package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Ratatoskr Manual's screen (docs/39): Ratatoskr's field tablet, two panes. The contents (chapters, and a search box), a
 * chapter's entries (locked ones as ???, with a hint), and an entry read two pages at a time: words with links, settings' values
 * and key bindings in them; recipes from the game's own list; items shown big; multiblocks layer by layer with what they take;
 * pictures. Hover an item to see its name; click it to open the page about it. CLIENT ONLY.
 */
public class ManualScreen extends Screen {
    /** 216 tall (docs/40: 204 before): ten chapters fit on the contents page, and a page holds 16 lines. */
    static final int W = 304, H = 216, PW = 128, LINE = 10, TOP = 30, LINES = 16;
    static final int PANEL = 0xF00E1622, EDGE = 0xFF2FC4D8, PANE = 0xFF121D2B, RULE = 0x5532A8C0;
    static final int TEXT = 0xFFDCE6F0, DIM = 0xFF7D8C9C, HEAD = 0xFFFFFFFF, GOLD = 0xFFF0C060, LINK = 0xFF55E0F0, LOCK = 0xFF56606C;

    final ManualBook.Book book;
    final Set<String> earned;
    final boolean locked;
    ManualBook.Place place;
    final List<ManualBook.Place> history = new ArrayList<>();
    EditBox search;
    int scroll;
    /** The current entry, laid out into screen pages. */
    List<SPage> spread = List.of();
    String laidOut;
    final Map<Integer, Integer> layer = new HashMap<>();
    int left, top;
    /** What's under the mouse this frame: lines with links, items with tooltips. */
    final List<LineAt> lines = new ArrayList<>();
    final List<ItemAt> items = new ArrayList<>();
    final List<RowAt> rows = new ArrayList<>();
    final List<ButtonAt> buttons = new ArrayList<>();

    record LineAt(int x, int y, FormattedCharSequence seq) {}
    record ItemAt(int x, int y, int size, ItemStack stack) {}
    record RowAt(int x, int y, int w, int h, String chapter, String entry, String hint) {}
    record ButtonAt(int x, int y, int w, int h, Runnable action) {}

    /** A screen page: what it shows on top, then its lines. */
    record SPage(ManualBook.Page graphic, List<FormattedCharSequence> lines) {}

    public ManualScreen(ManualBook.Book book, Set<String> earned, boolean locked, ManualBook.Place start) {
        super(Component.literal(book.title()));
        this.book = book;
        this.earned = earned;
        this.locked = locked;
        this.place = valid(start) ? start : ManualBook.Place.HOME;
    }

    /** A place she can be: an entry that's there and readable, or a chapter that's there, or the contents. */
    boolean valid(ManualBook.Place p) {
        if (p == null) return false;
        if (p.entry() != null) return ManualBook.readable(book.entry(p.entry()), earned, locked);
        if (p.chapter() != null) return book.chapters().stream().anyMatch(c -> c.id().equals(p.chapter()));
        return true;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        String was = search == null ? "" : search.getValue();
        search = new EditBox(font, left + 14, top + 46, PW, 12, Component.literal("Search"));
        search.setHint(Component.literal("Search…").withColor(DIM));
        search.setMaxLength(40);
        search.setValue(was);
        search.setResponder(s -> scroll = 0);
        addWidget(search);                                                      // drawn by hand in render (no super.render: see there)
        search.visible = place.entry() == null;
    }

    @Override
    public void removed() {
        ManualClient.last = place;
    }

    // ================================================================================================================ going places
    void go(ManualBook.Place to) {
        if (!valid(to)) return;
        history.add(place);
        if (history.size() > 64) history.remove(0);
        place = to;
        scroll = 0;
        if (search != null) {
            search.visible = to.entry() == null;
            search.setValue("");
        }
    }

    void goEntry(String id) {
        ManualBook.Chapter c = book.chapterOf(id);
        go(new ManualBook.Place(c == null ? null : c.id(), id, 0));
    }

    void back() {
        place = ManualBook.back(history);
        scroll = 0;
        if (search != null) search.visible = place.entry() == null;
    }

    void turn(int by) {
        if (place.entry() == null) return;
        int pages = layout().size();
        int to = Math.max(0, Math.min((pages - 1) / 2 * 2, place.page() + 2 * by));
        if (to != place.page()) place = new ManualBook.Place(place.chapter(), place.entry(), to);
    }

    // ================================================================================================================ drawing
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        lines.clear();
        items.clear();
        rows.clear();
        buttons.clear();
        g.fill(left, top, left + W, top + H, PANEL);
        g.renderOutline(left, top, W, H, EDGE);
        g.fill(left + 8, top + 22, left + 8 + PW + 12, top + H - 22, PANE);
        g.fill(left + W - 8 - PW - 12, top + 22, left + W - 8, top + H - 22, PANE);
        g.fill(left + W / 2, top + 24, left + W / 2 + 1, top + H - 24, RULE);
        header(g, mx, my);
        if (place.entry() != null) entry(g, mx, my);
        else if (search.getValue().trim().length() >= 2) results(g, mx, my);
        else if (place.chapter() != null) chapter(g, mx, my);
        else home(g, mx, my);
        search.render(g, mx, my, pt);           // not super.render: in 1.21 it draws the blurred background again, over the book
        tooltips(g, mx, my);
    }

    void header(GuiGraphics g, int mx, int my) {
        g.drawString(font, Component.literal("RATATOSKR").withStyle(s -> s.withBold(true)), left + 10, top + 8, EDGE, false);
        g.drawString(font, Component.literal("field manual"), left + 10 + font.width("RATATOSKR") + 8, top + 8, DIM, false);
        int x = left + W - 10;
        if (place.entry() != null || place.chapter() != null) {
            x = button(g, mx, my, x, "Contents", () -> go(ManualBook.Place.HOME));
            if (!history.isEmpty()) button(g, mx, my, x - 6, "◀ Back", this::back);
        }
    }

    /** A text button ending at {@code right}; its left edge. */
    int button(GuiGraphics g, int mx, int my, int right, String label, Runnable action) {
        int w = font.width(label) + 8, x = right - w, y = top + 5;
        boolean over = mx >= x && mx < right && my >= y && my < y + 13;
        g.fill(x, y, right, y + 13, over ? 0xFF1F4C5C : 0xFF16303C);
        g.drawString(font, label, x + 4, y + 3, over ? HEAD : TEXT, false);
        buttons.add(new ButtonAt(x, y, w, 13, action));
        return x;
    }

    void home(GuiGraphics g, int mx, int my) {
        int x = left + 14;
        fitted(g, book.title(), true, x, top + TOP - 4, PW, GOLD);
        fitted(g, book.subtitle(), false, x, top + TOP + 5, PW, DIM);
        int y = top + 62, step = rowStep(book.chapters().size(), y), shown = Math.max(1, (top + H - 24 - y) / step);
        List<ManualBook.Chapter> chapters = book.chapters();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, chapters.size() - shown)));
        for (int i = scroll; i < chapters.size() && i < scroll + shown; i++) {
            ManualBook.Chapter c = chapters.get(i);
            int n = ManualBook.readable(book, c, earned, locked), all = c.entries().size();
            row(g, mx, my, x, y, item(c.icon()), c.title(), n + "/" + all, TEXT, c.id(), null, null);
            y += step;
        }
        pane(g, left + W - 8 - PW - 6, top + TOP - 2, text(chapterIntro(null)), 0);
    }

    String chapterIntro(ManualBook.Chapter c) {
        if (c != null) return c.intro();
        ManualBook.Chapter welcome = book.chapters().isEmpty() ? null : book.chapters().get(0);
        return welcome == null ? "" : welcome.intro();
    }

    void chapter(GuiGraphics g, int mx, int my) {
        ManualBook.Chapter c = book.chapters().stream().filter(ch -> ch.id().equals(place.chapter())).findFirst().orElse(null);
        if (c == null) {
            place = ManualBook.Place.HOME;
            return;
        }
        int x = left + 14;
        fitted(g, c.title(), true, x, top + TOP - 2, PW, GOLD);
        list(g, mx, my, c.entries(), c.id());
        pane(g, left + W - 8 - PW - 6, top + TOP - 2, text(c.intro()), 0);
    }

    void results(GuiGraphics g, int mx, int my) {
        List<ManualBook.Entry> found = ManualBook.search(book, search.getValue(), ManualClient::itemName, ManualClient::plain, earned, locked, 64);
        g.drawString(font, Component.literal(found.isEmpty() ? "Nothing found" : found.size() + " found").withStyle(s -> s.withBold(true)), left + 14, top + TOP - 2, GOLD, false);
        List<String> ids = new ArrayList<>();
        for (ManualBook.Entry e : found) ids.add(e.id());
        list(g, mx, my, ids, null);
        pane(g, left + W - 8 - PW - 6, top + TOP - 2, text(SEARCH_HELP), 0);
    }

    /** How far apart {@code n} rows starting at {@code y} go: 16 pixels, or closer (down to 13) when that fits them all; a list that scrolls anyway keeps 16. */
    int rowStep(int n, int y) {
        int room = top + H - 24 - y, close = room / Math.max(1, n);
        return n * 16 <= room || close < 13 ? 16 : close;
    }

    static final String SEARCH_HELP = "**Searching**\n\nPages whose titles match come first, then pages about an item whose name matches, then "
            + "pages whose words do. Every word you type must match.\n\nPages you haven't found yet aren't searched.";

    /** A small padlock (drawn: not every font has one). */
    void padlock(GuiGraphics g, int x, int y) {
        g.fill(x + 1, y, x + 6, y + 1, LOCK);
        g.fill(x + 1, y, x + 2, y + 4, LOCK);
        g.fill(x + 5, y, x + 6, y + 4, LOCK);
        g.fill(x, y + 4, x + 7, y + 10, LOCK);
        g.fill(x + 3, y + 6, x + 4, y + 8, PANE);
    }

    /** A list of entries under the search box, scrolled. */
    void list(GuiGraphics g, int mx, int my, List<String> ids, String chapter) {
        int x = left + 14, y = top + 62, step = rowStep(ids.size(), y), room = top + H - 24 - y;
        int shown = ids.size() * step <= room ? ids.size() : Math.max(1, (room - 10) / step);      // room for the scroll line
        scroll = Math.max(0, Math.min(scroll, Math.max(0, ids.size() - shown)));
        for (int i = scroll; i < ids.size() && i < scroll + shown; i++) {
            ManualBook.Entry e = book.entry(ids.get(i));
            if (e == null) continue;
            boolean can = ManualBook.readable(e, earned, locked);
            row(g, mx, my, x, y, can ? item(e.icon()) : ItemStack.EMPTY, can ? e.title() : "???", "", can ? TEXT : LOCK,
                    chapter, can ? e.id() : null, can ? null : (e.hint().isEmpty() ? "Not found yet." : e.hint()));
            y += step;
        }
        if (ids.size() > shown) g.drawString(font, (scroll + 1) + "–" + Math.min(ids.size(), scroll + shown) + " of " + ids.size() + "  (scroll)", x, top + H - 34, DIM, false);
    }

    void row(GuiGraphics g, int mx, int my, int x, int y, ItemStack icon, String title, String right, int color, String chapter, String entry, String hint) {
        boolean over = mx >= x - 2 && mx < x + PW + 2 && my >= y - 1 && my < y + 15;
        if (over && (entry != null || (chapter != null && hint == null))) g.fill(x - 2, y - 1, x + PW + 2, y + 15, 0x402FC4D8);
        if (!icon.isEmpty()) g.renderItem(icon, x, y - 1);
        else padlock(g, x + 4, y + 2);
        fitted(g, title, false, x + 20, y + 3, PW - 22 - (right.isEmpty() ? 0 : font.width(right) + 4), color);
        if (!right.isEmpty()) g.drawString(font, right, x + PW - font.width(right), y + 3, DIM, false);
        rows.add(new RowAt(x - 2, y - 1, PW + 4, 16, chapter, entry, hint));
    }

    /**
     * A title in at most {@code width} pixels: as it is if it fits, else drawn smaller (down to {@link #MIN_SCALE}), and cut
     * if even that's too wide. Long titles in other languages stay on their page this way.
     */
    void fitted(GuiGraphics g, String text, boolean bold, int x, int y, int width, int color) {
        Component c = bold ? Component.literal(text).withStyle(s -> s.withBold(true)) : Component.literal(text);
        int w = font.width(c);
        if (w <= width) {
            g.drawString(font, c, x, y, color, false);
            return;
        }
        float scale = Math.max(MIN_SCALE, width / (float) w);
        if (w * scale > width) {
            String cut = font.plainSubstrByWidth(text, (int) (width / scale) - font.width("…") - (bold ? text.length() : 0)) + "…";
            c = bold ? Component.literal(cut).withStyle(s -> s.withBold(true)) : Component.literal(cut);
        }
        g.pose().pushPose();
        g.pose().translate(x, y + (1 - scale) * 4, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, c, 0, 0, color, false);
        g.pose().popPose();
    }

    /** The smallest a title is drawn before it's cut. */
    static final float MIN_SCALE = 0.7F;

    /** Words in a pane: the screen page's lines from {@code first}. */
    void pane(GuiGraphics g, int x, int y, List<FormattedCharSequence> text, int first) {
        for (int i = first; i < text.size() && i - first < LINES + 1; i++) {
            g.drawString(font, text.get(i), x, y + (i - first) * LINE, TEXT, false);
            lines.add(new LineAt(x, y + (i - first) * LINE, text.get(i)));
        }
    }

    // ================================================================================================================ an entry
    void entry(GuiGraphics g, int mx, int my) {
        ManualBook.Entry e = book.entry(place.entry());
        if (e == null) {
            place = ManualBook.Place.HOME;
            return;
        }
        List<SPage> pages = layout();
        int at = Math.max(0, Math.min(place.page(), Math.max(0, pages.size() - 1)));
        int lx = left + 14, rx = left + W - 8 - PW - 6;
        if (at == 0) {
            fitted(g, e.title(), true, lx, top + TOP - 4, PW, GOLD);
            ManualBook.Chapter c = book.chapterOf(e.id());
            if (c != null) g.drawString(font, c.title(), lx, top + TOP + 6, DIM, false);
        }
        int yTop = top + TOP + (at == 0 ? 20 : 0);
        if (at < pages.size()) page(g, mx, my, pages.get(at), at, lx, yTop, at == 0 ? LINES - 2 : LINES);
        if (at + 1 < pages.size()) page(g, mx, my, pages.get(at + 1), at + 1, rx, top + TOP, LINES);
        String n = (at + 1) + (at + 1 < pages.size() ? "–" + (at + 2) : "") + " / " + pages.size();
        g.drawString(font, n, left + W / 2 - font.width(n) / 2, top + H - 16, DIM, false);
        if (at > 0) arrow(g, mx, my, left + 14, "◀", () -> turn(-1));
        if (at + 2 < pages.size()) arrow(g, mx, my, left + W - 26, "▶", () -> turn(1));
    }

    void arrow(GuiGraphics g, int mx, int my, int x, String label, Runnable action) {
        int y = top + H - 19;
        boolean over = mx >= x && mx < x + 12 && my >= y && my < y + 12;
        g.drawString(font, label, x + 2, y + 2, over ? HEAD : EDGE, false);
        buttons.add(new ButtonAt(x, y, 12, 12, action));
    }

    /** One screen page: its picture, recipe, items or multiblock on top, then its words. */
    void page(GuiGraphics g, int mx, int my, SPage p, int index, int x, int y, int maxLines) {
        int used = 0;
        if (p.graphic() != null) used = switch (p.graphic()) {
            case ManualBook.Recipe r -> recipe(g, r, x, y);
            case ManualBook.Items it -> items(g, it, x, y);
            case ManualBook.Multiblock m -> multiblock(g, mx, my, m, index, x, y, maxLines);
            case ManualBook.Picture pic -> picture(g, pic, x, y);
            default -> 0;
        };
        int skip = (used + LINE - 1) / LINE;
        for (int i = 0; i < p.lines().size() && i + skip < maxLines + 1; i++) {
            int ly = y + (i + skip) * LINE;
            g.drawString(font, p.lines().get(i), x, ly, TEXT, false);
            lines.add(new LineAt(x, ly, p.lines().get(i)));
        }
    }

    int recipe(GuiGraphics g, ManualBook.Recipe r, int x, int y) {
        ResourceLocation id = ResourceLocation.tryParse(r.id());
        RecipeHolder<?> holder = id == null || minecraft == null || minecraft.level == null ? null
                : minecraft.level.getRecipeManager().byKey(id).orElse(null);
        if (holder == null) {
            g.drawString(font, "(recipe " + r.id() + " isn't loaded)", x, y, DIM, false);
            return LINE * 2;
        }
        if (!(holder.value() instanceof net.minecraft.world.item.crafting.Recipe<?> recipe)) return 0;
        ItemStack out = recipe.getResultItem(minecraft.level.registryAccess());
        g.drawString(font, font.plainSubstrByWidth(out.getHoverName().getString(), PW), x, y, HEAD, false);
        List<Ingredient> ins = recipe.getIngredients();
        int w = recipe instanceof ShapedRecipe s ? s.getWidth() : ins.size() == 1 ? 1 : 3;
        int gx = x + 4, gy = y + 14;
        long tick = System.currentTimeMillis() / 1000;
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 3; col++) {
                int sx = gx + col * 18, sy = gy + row * 18;
                g.fill(sx, sy, sx + 17, sy + 17, 0xFF0A121C);
                g.renderOutline(sx, sy, 17, 17, 0xFF24435A);
                int k = row * w + col;
                if (col >= w || k >= ins.size()) continue;
                ItemStack[] options = ins.get(k).getItems();
                if (options.length == 0) continue;
                ItemStack s = options[(int) (tick % options.length)];
                g.renderItem(s, sx + 1, sy + 1);
                items.add(new ItemAt(sx + 1, sy + 1, 16, s));
            }
        g.drawString(font, "➡", gx + 60, gy + 22, EDGE, false);
        g.fill(gx + 78, gy + 16, gx + 100, gy + 38, 0xFF0A121C);
        g.renderOutline(gx + 78, gy + 16, 22, 22, EDGE);
        g.renderItem(out, gx + 81, gy + 19);
        g.renderItemDecorations(font, out, gx + 81, gy + 19);
        items.add(new ItemAt(gx + 81, gy + 19, 16, out));
        String kind = recipe instanceof ShapedRecipe ? "" : recipe.getIngredients().size() == 1 && !(recipe instanceof net.minecraft.world.item.crafting.CraftingRecipe) ? "smelted" : "any shape";
        if (!kind.isEmpty()) g.drawString(font, kind, gx + 72, gy + 42, DIM, false);
        return 14 + 3 * 18 + 6;
    }

    int items(GuiGraphics g, ManualBook.Items it, int x, int y) {
        int used = 0;
        if (!it.title().isEmpty()) {
            g.drawString(font, Component.literal(it.title()).withStyle(s -> s.withBold(true)), x, y, HEAD, false);
            used = 12;
        }
        int per = Math.min(4, Math.max(1, it.items().size())), size = 28, gap = (PW - per * size) / Math.max(1, per);
        for (int i = 0; i < it.items().size() && i < 8; i++) {
            ItemStack s = item(it.items().get(i));
            int col = i % per, row = i / per;
            int sx = x + col * (size + gap) + gap / 2, sy = y + used + row * (size + 4);
            g.fill(sx - 2, sy - 2, sx + size + 2, sy + size + 2, 0xFF0A121C);
            g.pose().pushPose();
            g.pose().translate(sx, sy, 0);
            g.pose().scale(size / 16f, size / 16f, 1f);
            g.renderItem(s, 0, 0);
            g.pose().popPose();
            items.add(new ItemAt(sx, sy, size, s));
        }
        int rowsN = (Math.min(8, it.items().size()) + per - 1) / per;
        return used + rowsN * (size + 4) + 4;
    }

    int multiblock(GuiGraphics g, int mx, int my, ManualBook.Multiblock m, int index, int x, int y, int maxLines) {
        int layers = m.layers().size();
        int l = Math.max(0, Math.min(layers - 1, layer.getOrDefault(index, 0)));
        g.drawString(font, Component.literal(m.title()).withStyle(s -> s.withBold(true)), x, y, HEAD, false);
        String lab = "Layer " + (l + 1) + " of " + layers + (l == 0 && layers > 1 ? " (bottom)" : l == layers - 1 && layers > 1 ? " (top)" : "");
        fitted(g, lab, false, x + 12, y + 12, PW - 24, DIM);
        if (l > 0) smallArrow(g, mx, my, x, y + 11, "◀", () -> layer.put(index, l - 1));
        if (l < layers - 1) smallArrow(g, mx, my, x + PW - 10, y + 11, "▶", () -> layer.put(index, l + 1));
        int cell = cellFor(m, maxLines);
        int gy = y + 24, gx = x + (PW - cell * m.width()) / 2;
        List<String> rowsL = m.layers().get(l);
        for (int r = 0; r < rowsL.size(); r++)
            for (int c = 0; c < rowsL.get(r).length(); c++) {
                char ch = rowsL.get(r).charAt(c);
                int sx = gx + c * cell, sy = gy + r * cell;
                g.fill(sx, sy, sx + cell - 1, sy + cell - 1, 0xFF0A121C);
                String id = m.key().get(ch);
                if (id == null || ch == ' ' || id.equals("minecraft:air")) continue;
                ItemStack s = item(id);
                g.pose().pushPose();
                g.pose().translate(sx, sy, 0);
                g.pose().scale(cell / 16f, cell / 16f, 1f);
                g.renderItem(s, 0, 0);
                g.pose().popPose();
                items.add(new ItemAt(sx, sy, cell, s));
            }
        int my2 = gy + m.depth() * cell + 4, mxx = x;
        for (Map.Entry<String, Integer> e : m.materials().entrySet()) {
            ItemStack s = item(e.getKey());
            int ew = materialWidth(e.getValue());
            if (mxx > x && mxx + ew > x + PW) {
                mxx = x;
                my2 += 18;
            }
            g.renderItem(s, mxx, my2);
            g.drawString(font, "×" + e.getValue(), mxx + 17, my2 + 5, TEXT, false);
            items.add(new ItemAt(mxx, my2, 16, s));
            mxx += ew;
        }
        return my2 + 20 - y;
    }

    void smallArrow(GuiGraphics g, int mx, int my, int x, int y, String label, Runnable action) {
        boolean over = mx >= x && mx < x + 10 && my >= y && my < y + 10;
        g.drawString(font, label, x + 1, y + 1, over ? HEAD : EDGE, false);
        buttons.add(new ButtonAt(x, y, 10, 10, action));
    }

    int picture(GuiGraphics g, ManualBook.Picture p, int x, int y) {
        ResourceLocation tex = ResourceLocation.tryParse(p.texture());
        if (tex == null) return 0;
        int w = Math.min(PW, p.width()), h = p.height() * w / Math.max(1, p.width());
        g.blit(tex, x + (PW - w) / 2, y, w, h, 0, 0, p.width(), p.height(), p.width(), p.height());
        return h + 4;
    }

    void tooltips(GuiGraphics g, int mx, int my) {
        for (ItemAt it : items)
            if (mx >= it.x() && mx < it.x() + it.size() && my >= it.y() && my < it.y() + it.size() && !it.stack().isEmpty()) {
                List<Component> tip = new ArrayList<>(getTooltipFromItem(minecraft, it.stack()));
                ManualBook.Entry about = book.covering(BuiltInRegistries.ITEM.getKey(it.stack().getItem()).toString());
                if (about != null && !about.id().equals(place.entry()) && ManualBook.readable(about, earned, locked))
                    tip.add(Component.literal("Click: " + about.title()).withColor(LINK));
                g.renderComponentTooltip(font, tip, mx, my);
                return;
            }
        for (RowAt r : rows)
            if (r.hint() != null && mx >= r.x() && mx < r.x() + r.w() && my >= r.y() && my < r.y() + r.h()) {
                g.renderComponentTooltip(font, List.of(Component.literal("Locked").withColor(GOLD), Component.literal(r.hint())), mx, my);
                return;
            }
    }

    // ================================================================================================================ laying an entry out
    /** The current entry as screen pages (worked out once per entry). */
    List<SPage> layout() {
        if (place.entry() == null) return List.of();
        if (place.entry().equals(laidOut)) return spread;
        ManualBook.Entry e = book.entry(place.entry());
        List<SPage> out = new ArrayList<>();
        if (e != null) {
            boolean first = true;
            for (ManualBook.Page p : e.pages()) {
                int room = first ? LINES - 2 : LINES;
                first = false;
                List<FormattedCharSequence> words = text(textOf(p));
                if (p instanceof ManualBook.Text) {
                    for (List<FormattedCharSequence> chunk : chunks(words, room, LINES)) out.add(new SPage(null, chunk));
                } else {
                    int graphic = graphicLines(p, room);
                    if (graphic > room && room < LINES) {           // too tall to go under the title: the title's page stays bare
                        out.add(new SPage(null, List.of()));
                        room = LINES;
                        graphic = graphicLines(p, room);
                    }
                    List<List<FormattedCharSequence>> parts = chunks(words, Math.max(0, room - graphic), LINES);
                    out.add(new SPage(p, parts.isEmpty() ? List.of() : parts.get(0)));
                    for (int i = 1; i < parts.size(); i++) out.add(new SPage(null, parts.get(i)));
                }
            }
        }
        spread = out.isEmpty() ? List.of(new SPage(null, List.of())) : out;
        laidOut = place.entry();
        layer.clear();
        return spread;
    }

    /** Lines into pages: the first holds {@code first}, the rest {@code rest}. */
    static List<List<FormattedCharSequence>> chunks(List<FormattedCharSequence> lines, int first, int rest) {
        List<List<FormattedCharSequence>> out = new ArrayList<>();
        int i = 0;
        while (i < lines.size() && i < first) i++;
        out.add(new ArrayList<>(lines.subList(0, i)));
        if (i < lines.size()) out.addAll(ManualBook.pages(lines.subList(i, lines.size()), rest, l -> l == FormattedCharSequence.EMPTY));
        return out;
    }

    /** A multiblock's block size on a page of {@code lines}: as big as it goes (16), smaller (down to 6) until it fits. */
    int cellFor(ManualBook.Multiblock m, int lines) {
        int cell = Math.max(6, Math.min(16, Math.min(PW / Math.max(1, m.width()), 72 / Math.max(1, m.depth()))));
        while (cell > 6 && multiblockLines(m, cell) > lines) cell--;
        return cell;
    }

    /** The lines a multiblock takes at a block size: what multiblock() draws (its title and layer line, the grid, the materials). */
    int multiblockLines(ManualBook.Multiblock m, int cell) {
        int rowsM = 0, w = 0;
        for (Map.Entry<String, Integer> e : m.materials().entrySet()) {
            int ew = materialWidth(e.getValue());
            if (rowsM == 0 || (w > 0 && w + ew > PW)) {
                if (rowsM > 0) w = 0;
                rowsM++;
            }
            w += ew;
        }
        return (24 + m.depth() * cell + 4 + Math.max(0, rowsM - 1) * 18 + 20 + LINE - 1) / LINE;
    }

    /** A material's width in a multiblock's list: its icon, "×n", and a gap. */
    int materialWidth(int n) {
        return 22 + font.width("×" + n);
    }

    /** How many lines a page's picture, recipe, items or multiblock takes. */
    int graphicLines(ManualBook.Page p, int room) {
        return switch (p) {
            case ManualBook.Recipe r -> 8;
            case ManualBook.Items it -> (it.title().isEmpty() ? 0 : 2) + 3 * ((Math.min(8, it.items().size()) + 3) / 4) + 1;
            case ManualBook.Multiblock m -> multiblockLines(m, cellFor(m, room));
            case ManualBook.Picture pic -> (pic.height() * Math.min(PW, pic.width()) / Math.max(1, pic.width()) + 4 + LINE - 1) / LINE;
            default -> 0;
        };
    }

    /** A page's words (a text page's title in bold first). */
    static String textOf(ManualBook.Page p) {
        return switch (p) {
            case ManualBook.Text t -> (t.title().isEmpty() ? "" : "**" + t.title() + "**\n\n") + t.text();
            case ManualBook.Recipe r -> r.text();
            case ManualBook.Items i -> i.text();
            case ManualBook.Multiblock m -> m.text();
            case ManualBook.Picture pic -> pic.text();
        };
    }

    /** Text with its marks, wrapped to the page. */
    List<FormattedCharSequence> text(String text) {
        List<FormattedCharSequence> out = new ArrayList<>();
        MutableComponent para = Component.empty();
        boolean any = false;
        for (ManualBook.Span s : ManualBook.spans(text)) {
            if (s.kind() == ManualBook.Kind.BREAK) {
                if (any) out.addAll(font.split(para, PW));
                out.add(FormattedCharSequence.EMPTY);
                para = Component.empty();
                any = false;
                continue;
            }
            para.append(span(s));
            any = true;
        }
        if (any) out.addAll(font.split(para, PW));
        return out;
    }

    MutableComponent span(ManualBook.Span s) {
        MutableComponent c = switch (s.kind()) {
            case LINK -> {
                boolean can = ManualBook.readable(book.entry(s.target()), earned, locked);
                yield Component.literal(s.text()).withStyle(st -> can
                        ? st.withColor(LINK).withUnderlined(true).withInsertion("manual:" + s.target())
                        : st.withColor(LOCK));
            }
            case SETTING, KEY, ITEM -> ManualClient.mark(s).withStyle(st -> st.withColor(s.kind() == ManualBook.Kind.ITEM ? TEXT : GOLD));
            default -> Component.literal(s.text());
        };
        if (s.bold()) c = c.withStyle(st -> st.withBold(true).withColor(st.getColor() == null ? net.minecraft.network.chat.TextColor.fromRgb(HEAD & 0xFFFFFF) : st.getColor()));
        if (s.italic()) c = c.withStyle(st -> st.withItalic(true));
        if (s.gold()) c = c.withStyle(st -> st.withColor(GOLD));
        return c;
    }

    static ItemStack item(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        Item item = rl == null ? Items.AIR : BuiltInRegistries.ITEM.get(rl);
        return item == Items.AIR ? new ItemStack(Items.BARRIER) : new ItemStack(item);
    }

    // ================================================================================================================ input
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (ButtonAt b : buttons)
                if (mx >= b.x() && mx < b.x() + b.w() && my >= b.y() && my < b.y() + b.h()) {
                    b.action().run();
                    return true;
                }
            for (RowAt r : rows)
                if (mx >= r.x() && mx < r.x() + r.w() && my >= r.y() && my < r.y() + r.h()) {
                    if (r.entry() != null) goEntry(r.entry());
                    else if (r.chapter() != null && r.hint() == null && place.chapter() == null) go(new ManualBook.Place(r.chapter(), null, 0));
                    return true;
                }
            for (LineAt l : lines)
                if (my >= l.y() && my < l.y() + LINE && mx >= l.x() && mx < l.x() + PW) {
                    Style st = font.getSplitter().componentStyleAtWidth(l.seq(), (int) mx - l.x());
                    if (st != null && st.getInsertion() != null && st.getInsertion().startsWith("manual:")) {
                        goEntry(st.getInsertion().substring(7));
                        return true;
                    }
                }
            for (ItemAt it : items)
                if (mx >= it.x() && mx < it.x() + it.size() && my >= it.y() && my < it.y() + it.size() && !it.stack().isEmpty()) {
                    ManualBook.Entry about = book.covering(BuiltInRegistries.ITEM.getKey(it.stack().getItem()).toString());
                    if (about != null && !about.id().equals(place.entry()) && ManualBook.readable(about, earned, locked)) {
                        goEntry(about.id());
                        return true;
                    }
                }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (place.entry() != null) turn(dy < 0 ? 1 : -1);
        else scroll = Math.max(0, scroll + (dy < 0 ? 1 : -1));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (search != null && search.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) return search.keyPressed(key, scan, mods) || super.keyPressed(key, scan, mods);
        if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_PAGE_DOWN) {
            turn(1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_PAGE_UP) {
            turn(-1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && !history.isEmpty()) {
            back();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
