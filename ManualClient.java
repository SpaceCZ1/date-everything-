package datealive;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.slf4j.Logger;

import java.io.Reader;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * The Ratatoskr Manual on your game (docs/39): the book read from the resources in your language (English where a language has
 * none), kept until the resources reload; opening it where you left off, or at the block you're looking at; what its marks show
 * (the server's settings as they are now, your key bindings, items' names). CLIENT ONLY.
 */
public final class ManualClient {
    private ManualClient() {}

    static final String DEFAULT_LANGUAGE = "en_us";
    /** The book in each language read so far. */
    static final Map<String, ManualBook.Book> BOOKS = new HashMap<>();
    /** What was wrong reading it, by language (also written to the log once, for whoever writes its pages). */
    static final Map<String, ManualBook.Problems> PROBLEMS = new HashMap<>();
    static final Logger LOGGER = LogUtils.getLogger();
    /** Where you left off. */
    static ManualBook.Place last = ManualBook.Place.HOME;

    public static void open(OpenManualPayload p) {
        Minecraft mc = Minecraft.getInstance();
        ManualBook.Book book = book(mc.getResourceManager(), mc.getLanguageManager().getSelected());
        Set<String> earned = Set.copyOf(p.earned());
        ManualBook.Place start = last;
        if (p.atBlock()) {
            ManualBook.Place there = atBlock(book, mc, earned, p.locked());
            if (there != null) start = there;
        }
        mc.setScreen(new ManualScreen(book, earned, p.locked(), start));
    }

    /** The page about the block she's looking at (null: none, or not one she can read yet). */
    static ManualBook.Place atBlock(ManualBook.Book book, Minecraft mc, Set<String> earned, boolean locked) {
        if (mc.level == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = hit.getBlockPos();
        Item item = mc.level.getBlockState(pos).getBlock().asItem();
        if (item == Items.AIR) return null;
        ManualBook.Entry e = book.covering(BuiltInRegistries.ITEM.getKey(item).toString());
        if (!ManualBook.readable(e, earned, locked)) return null;
        ManualBook.Chapter c = book.chapterOf(e.id());
        return new ManualBook.Place(c == null ? null : c.id(), e.id(), 0);
    }

    // ================================================================================================================ the book
    static ManualBook.Book book(ResourceManager rm, String language) {
        String lang = language == null ? DEFAULT_LANGUAGE : language;
        ManualBook.Book b = BOOKS.get(lang);
        if (b != null) return b;
        ManualBook.Problems problems = new ManualBook.Problems();
        b = read(rm, lang, problems);
        if (b == null && !lang.equals(DEFAULT_LANGUAGE)) b = read(rm, DEFAULT_LANGUAGE, problems);
        if (b == null) b = new ManualBook.Book("Ratatoskr Manual", "(its pages are missing)", List.of(), Map.of());
        BOOKS.put(lang, b);
        PROBLEMS.put(lang, problems);
        for (String problem : problems) LOGGER.warn("Ratatoskr Manual ({}): {}", lang, problem);
        return b;
    }

    /** The book in one language (null: it has none). */
    static ManualBook.Book read(ResourceManager rm, String lang, ManualBook.Problems problems) {
        ResourceLocation bookFile = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "manual/" + lang + "/book.json");
        Optional<Resource> book = rm.getResource(bookFile);
        if (book.isEmpty()) return null;
        JsonObject bookJson = json(book.get(), bookFile, problems);
        if (bookJson == null) return null;
        Map<String, JsonObject> entries = new TreeMap<>();
        String dir = "manual/" + lang + "/entries";
        for (Map.Entry<ResourceLocation, Resource> f : rm.listResources(dir, l -> l.getPath().endsWith(".json")).entrySet()) {
            if (!f.getKey().getNamespace().equals(DateALiveMod.MODID)) continue;
            String path = f.getKey().getPath();
            String id = path.substring(dir.length() + 1, path.length() - 5);
            JsonObject o = json(f.getValue(), f.getKey(), problems);
            if (o != null) entries.put(id, o);
        }
        return ManualBook.read(bookJson, new LinkedHashMap<>(entries), problems);
    }

    static JsonObject json(Resource r, ResourceLocation where, ManualBook.Problems problems) {
        try (Reader in = r.openAsReader()) {
            return JsonParser.parseReader(in).getAsJsonObject();
        } catch (Exception broken) {
            problems.add(where + ": " + broken.getMessage());
            return null;
        }
    }

    /** The resources reloaded (a language or a resource pack changed): read the book again next time. */
    public static void onRegisterReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) rm -> forget());
    }

    static void forget() {
        BOOKS.clear();
        PROBLEMS.clear();
    }

    // ================================================================================================================ what marks show
    /** A server setting's value (the server's settings are sent to every game), or its default before they arrive. */
    static Object setting(String path) {
        try {
            Object v = DateALiveConfig.SERVER_SPEC.getValues().get(path);
            if (v instanceof ModConfigSpec.ConfigValue<?> cv) {
                try {
                    return cv.get();
                } catch (IllegalStateException notYet) {
                    return cv.getDefault();
                }
            }
        } catch (RuntimeException broken) {
            // no such setting: shown as "?"
        }
        return null;
    }

    /** What a mark shows. */
    static MutableComponent mark(ManualBook.Span s) {
        return switch (s.kind()) {
            case SETTING -> {
                ManualBook.Setting st = ManualBook.setting(s.target());
                yield Component.literal(ManualBook.show(setting(st.path()), st.divide()));
            }
            case KEY -> Component.keybind("key." + s.target());
            case ITEM -> {
                ResourceLocation id = ResourceLocation.tryParse(s.target());
                Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
                yield item == Items.AIR ? Component.literal(s.target()) : Component.translatable(item.getDescriptionId());
            }
            default -> Component.literal(s.text());
        };
    }

    /** A mark as plain words (for searching). */
    static String plain(ManualBook.Span s) {
        return mark(s).getString();
    }

    /** An item's name in your language (for searching). */
    static String itemName(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        Item item = rl == null ? Items.AIR : BuiltInRegistries.ITEM.get(rl);
        return item == Items.AIR ? id : Component.translatable(item.getDescriptionId()).getString();
    }
}
