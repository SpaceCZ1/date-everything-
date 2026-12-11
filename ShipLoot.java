package datealive;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.ArrayList;
import java.util.List;

/**
 * What a DEM cargo crate holds, as items: Salvage.roll's draws turned into damaged blueprints, blueprints, logbooks (written
 * books with true clues to a part's research code in this world), Prototype Schematics, Bandersnatch parts and supplies.
 */
public final class ShipLoot {
    private ShipLoot() {}

    /** The items a crate's draws become (in this world: {@code worldSeed} picks the codes the logbooks tell of). */
    public static List<ItemStack> items(List<Salvage.Drop> drops, long worldSeed, Prototypes.CodeRules code, int crateNumber) {
        List<ItemStack> out = new ArrayList<>();
        for (Salvage.Drop d : drops) {
            ItemStack s = switch (d.kind()) {
                case DAMAGED_BLUEPRINT -> {
                    FabricatorRecipes.Family f = FabricatorRecipes.Family.of(d.what());
                    yield f == null ? ItemStack.EMPTY : DamagedBlueprintItem.of(f, d.amount());
                }
                case BLUEPRINT -> {
                    FabricatorRecipes.Family f = FabricatorRecipes.Family.of(d.what());
                    if (f == null) yield ItemStack.EMPTY;
                    ItemStack bp = FabricatorBlueprintItem.of(f);
                    QualityItems.set(bp, Salvage.Quality.of(d.amount()));
                    yield bp;
                }
                case LOGBOOK -> {
                    Prototypes.Part p = Prototypes.Part.of(d.what());
                    yield p == null ? ItemStack.EMPTY : logbook(p, worldSeed, code, d.amount(), crateNumber);
                }
                case SCHEMATIC -> {
                    Prototypes.Part p = Prototypes.Part.of(d.what());
                    yield p == null ? ItemStack.EMPTY : PrototypeSchematicItem.of(p);
                }
                case SALVAGE, ITEM -> item(d.what(), d.amount());
            };
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    /** An item by its id ("minecraft:diamond"), or EMPTY for one that isn't there. */
    static ItemStack item(String id, int count) {
        ResourceLocation rl = ResourceLocation.tryParse(id == null ? "" : id.trim());
        if (rl == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.get(rl);
        if (item == null || item == Items.AIR) return ItemStack.EMPTY;
        return new ItemStack(item, Math.max(1, Math.min(item.getDefaultMaxStackSize(), count)));
    }

    /** The pages of a logbook about a part: who wrote it, what the code looks like, and a few true clues. */
    public static List<String> pages(Prototypes.Part part, long worldSeed, Prototypes.CodeRules r, long seed) {
        int[] secret = Prototypes.secret(worldSeed, part, r);
        List<String> clues = Prototypes.clues(secret, r, seed, Math.max(1, r.clues()));
        List<String> pages = new ArrayList<>();
        StringBuilder elements = new StringBuilder();
        for (int i = 0; i < r.elements(); i++) elements.append(i == 0 ? "" : ", ").append(Prototypes.ELEMENTS[i]);
        pages.add("DEM Industries\nR&D field log\n\nSubject: " + part.title + " (" + part.slot.title.toLowerCase(java.util.Locale.ROOT) + ")\n\n"
                + "The design file burned in the crash. This is what the team remembers of its code.");
        pages.add("Its code has " + r.length() + " elements" + (r.repeats() ? "" : ", all different") + ", from:\n" + elements + ".\n\n"
                + "Work it out in a Prototype Workshop with a Research Analyzer.");
        StringBuilder page = new StringBuilder();
        int on = 0;
        for (String c : clues) {
            if (on == 2) {
                pages.add(page.toString());
                page.setLength(0);
                on = 0;
            }
            page.append(on == 0 ? "" : "\n\n").append("- ").append(c);
            on++;
        }
        if (page.length() > 0) pages.add(page.toString());
        return pages;
    }

    public static ItemStack logbook(Prototypes.Part part, long worldSeed, Prototypes.CodeRules r, long seed, int number) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        List<Filterable<Component>> pages = new ArrayList<>();
        for (String p : pages(part, worldSeed, r, seed)) pages.add(Filterable.passThrough(Component.literal(p)));
        String title = "DEM Log: " + part.title;
        if (title.length() > 32) title = title.substring(0, 32);                 // a book's title is 32 letters at most
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title), "DEM R&D #" + (100 + Math.floorMod(number, 900)),
                0, pages, true));
        return book;
    }
}
