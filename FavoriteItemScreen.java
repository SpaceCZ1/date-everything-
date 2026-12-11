package datealive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A True Spirit picks her favorite item (the gift that wins her heart). Every item in the game, 45 to a page, with a search
 * box: type part of a name ("cake") or an id ("minecraft:", "datealive:crystal"); several words must all match.
 * The text box is drawn by hand (added with addWidget) and super.render is never called, like the other windows.
 */
public class FavoriteItemScreen extends Screen {
    private static final int COLUMNS = 9, ROWS = 5, CELL = 20;
    private final int itemsPerPage = COLUMNS * ROWS;

    private List<ItemStack> allItems = List.of();
    private List<String> searchText = List.of();
    private List<ItemStack> shown = List.of();
    private int currentPage = 0;
    private EditBox search;
    private String query = "";

    public FavoriteItemScreen() {
        super(Component.literal("Select Favorite Item"));
    }

    @Override
    protected void init() {
        super.init();
        if (allItems.isEmpty()) {
            // every item in the game, with what the search looks at (its name and its id), worked out once
            List<ItemStack> items = new ArrayList<>();
            List<String> texts = new ArrayList<>();
            BuiltInRegistries.ITEM.stream().filter(item -> item != Items.AIR).forEach(item -> {
                ItemStack stack = new ItemStack(item);
                items.add(stack);
                texts.add((stack.getHoverName().getString() + " " + BuiltInRegistries.ITEM.getKey(item)).toLowerCase(Locale.ROOT));
            });
            allItems = items;
            searchText = texts;
        }
        search = new EditBox(this.font, this.width / 2 - 90, 34, 180, 16, Component.literal("Search"));
        search.setMaxLength(50);
        search.setHint(Component.literal("Search items..."));
        search.setValue(query);
        search.setResponder(this::setQuery);
        this.addWidget(search);
        this.setInitialFocus(search);
        filter();
    }

    /** The search changed: show what matches, from the first page. */
    void setQuery(String text) {
        query = text == null ? "" : text;
        currentPage = 0;
        filter();
    }

    private void filter() {
        String[] words = query.toLowerCase(Locale.ROOT).trim().split("\\s+");
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < allItems.size(); i++) {
            if (matches(searchText.get(i), words)) out.add(allItems.get(i));
        }
        shown = out;
        currentPage = Math.max(0, Math.min(currentPage, pages() - 1));
    }

    /** Every word appears in the name or the id (an empty search matches everything). */
    static boolean matches(String text, String[] words) {
        for (String w : words) if (!w.isEmpty() && !text.contains(w)) return false;
        return true;
    }

    int pages() {
        return Math.max(1, (shown.size() + itemsPerPage - 1) / itemsPerPage);
    }

    List<ItemStack> shown() {
        return shown;
    }

    int page() {
        return currentPage;
    }

    private int startX() {
        return this.width / 2 - (COLUMNS * CELL) / 2;
    }

    private static final int START_Y = 60;

    private int buttonY() {
        return START_Y + ROWS * CELL + 12;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, "Choose your Favorite Item for Dating", this.width / 2, 16, 0xFFFFFF);
        search.render(graphics, mouseX, mouseY, partialTick);

        int startX = startX();
        int startIndex = currentPage * itemsPerPage;
        int endIndex = Math.min(startIndex + itemsPerPage, shown.size());
        ItemStack hovered = null;
        int hx = 0, hy = 0;
        for (int i = startIndex; i < endIndex; i++) {
            int indexOnPage = i - startIndex;
            int x = startX + (indexOnPage % COLUMNS) * CELL;
            int y = START_Y + (indexOnPage / COLUMNS) * CELL;
            ItemStack stack = shown.get(i);
            graphics.renderItem(stack, x, y);
            if (mouseX >= x && mouseX <= x + 16 && mouseY >= y && mouseY <= y + 16) {
                graphics.fill(x, y, x + 16, y + 16, 0x80FFFFFF);
                hovered = stack;
                hx = mouseX;
                hy = mouseY;
            }
        }
        if (shown.isEmpty()) {
            graphics.drawCenteredString(this.font, "No item matches \"" + query.trim() + "\".", this.width / 2, START_Y + 40, 0xFF8080);
        }

        int btnY = buttonY();
        graphics.drawCenteredString(this.font, "< Prev", this.width / 2 - 60, btnY, currentPage > 0 ? 0x00FF00 : 0x555555);
        graphics.drawCenteredString(this.font, "Page " + (currentPage + 1) + "/" + pages() + " · " + shown.size() + " items", this.width / 2, btnY, 0xAAAAAA);
        graphics.drawCenteredString(this.font, "Next >", this.width / 2 + 60, btnY, currentPage + 1 < pages() ? 0x00FF00 : 0x555555);
        if (hovered != null) graphics.renderTooltip(this.font, hovered, hx, hy);     // last, so it is on top
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int btnY = buttonY();
        if (mouseY >= btnY - 5 && mouseY <= btnY + 10) {
            if (mouseX >= this.width / 2 - 80 && mouseX <= this.width / 2 - 40 && currentPage > 0) {
                currentPage--;
                return true;
            }
            if (mouseX >= this.width / 2 + 40 && mouseX <= this.width / 2 + 80 && currentPage + 1 < pages()) {
                currentPage++;
                return true;
            }
        }

        int startX = startX();
        int startIndex = currentPage * itemsPerPage;
        int endIndex = Math.min(startIndex + itemsPerPage, shown.size());
        for (int i = startIndex; i < endIndex; i++) {
            int indexOnPage = i - startIndex;
            int x = startX + (indexOnPage % COLUMNS) * CELL;
            int y = START_Y + (indexOnPage / COLUMNS) * CELL;
            if (mouseX >= x && mouseX <= x + 16 && mouseY >= y && mouseY <= y + 16) {
                String regName = BuiltInRegistries.ITEM.getKey(shown.get(i).getItem()).toString();
                PacketDistributor.sendToServer(new SetFavoriteItemPayload(regName));
                this.minecraft.setScreen(null);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** The mouse wheel turns the pages. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY < 0 && currentPage + 1 < pages()) currentPage++;
        else if (scrollY > 0 && currentPage > 0) currentPage--;
        return true;
    }
}
