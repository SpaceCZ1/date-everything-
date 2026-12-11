package datealive;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * The Ratatoskr Manual's contents (docs/39), plain Java so it can be tested on its own: the book read from its data files
 * (assets/datealive/manual/<language>/book.json and entries/<id>.json), the little markup its text uses, which entries a
 * player can read yet, searching, and paging.
 *
 * <p>The markup in a page's text:
 * <ul>
 *   <li>{@code **bold**}, {@code //italic//}, {@code ##gold##} (a highlight), a blank line for a new paragraph;</li>
 *   <li>{@code [[entry]]} or {@code [[entry|words]]}: a link to another entry;</li>
 *   <li>{@code {cfg:path}}: a server setting's value as it is now ({@code {cfg:path/20}} divides it: ticks to seconds);</li>
 *   <li>{@code {key:name}}: the key bound to one of the mod's controls (key.datealive.name) or the game's (key.name);</li>
 *   <li>{@code {item:id}}: an item's or block's name, in the player's language.</li>
 * </ul>
 */
public final class ManualBook {
    private ManualBook() {}

    /** The [manual] settings: a copy for everyone on their first join; late-game entries locked until found. */
    public record Rules(boolean giveOnFirstJoin, boolean lockEntries) {
        public static final Rules DEFAULT = new Rules(true, true);
    }

    // ================================================================================================================ the book
    public record Book(String title, String subtitle, List<Chapter> chapters, Map<String, Entry> entries) {
        public Entry entry(String id) {
            return entries.get(id);
        }

        /** The chapter an entry is in (null: none). */
        public Chapter chapterOf(String entry) {
            for (Chapter c : chapters) if (c.entries().contains(entry)) return c;
            return null;
        }

        /** The entry that covers an item (the first; null: none). */
        public Entry covering(String item) {
            for (Chapter c : chapters)
                for (String id : c.entries()) {
                    Entry e = entries.get(id);
                    if (e != null && e.covers().contains(item)) return e;
                }
            return null;
        }
    }

    public record Chapter(String id, String title, String icon, String intro, List<String> entries) {}

    /** An entry: its pages; {@code unlock}: the advancement that reveals it (null: always readable); {@code covers}: the items it's about. */
    public record Entry(String id, String title, String icon, String unlock, String hint, List<String> covers, List<Page> pages) {}

    public sealed interface Page permits Text, Recipe, Items, Multiblock, Picture {}

    /** Words. A long one runs over onto as many screen pages as it needs. */
    public record Text(String title, String text) implements Page {}

    /** A recipe from the game's own recipe list (so it's always right), with words under it. */
    public record Recipe(String id, String text) implements Page {}

    /** A few items shown big, with words under them. */
    public record Items(String title, List<String> items, String text) implements Page {}

    /** A multiblock, layer by layer (bottom first; in each layer, rows from the back to the front, nearest you; each row left to right), its key, and what it takes. */
    public record Multiblock(String title, String check, List<List<String>> layers, Map<Character, String> key, String text) implements Page {
        /** How many of each block it takes (air and the like left out), in the key's order. */
        public Map<String, Integer> materials() {
            Map<String, Integer> out = new LinkedHashMap<>();
            for (Map.Entry<Character, String> k : key.entrySet()) {
                if (k.getValue().equals("minecraft:air")) continue;
                int n = 0;
                for (List<String> layer : layers) for (String row : layer) for (char c : row.toCharArray()) if (c == k.getKey()) n++;
                if (n > 0) out.put(k.getValue(), n);
            }
            return out;
        }

        public int width() {
            int w = 0;
            for (List<String> l : layers) for (String r : l) w = Math.max(w, r.length());
            return w;
        }

        public int depth() {
            int d = 0;
            for (List<String> l : layers) d = Math.max(d, l.size());
            return d;
        }
    }

    /** A picture (a texture in the mod's resources) with words under it. */
    public record Picture(String texture, int width, int height, String text) implements Page {}

    // ================================================================================================================ reading it
    /** What went wrong reading a book: each problem, named. */
    public static final class Problems extends ArrayList<String> {}

    /** The book from its two kinds of file; anything amiss is skipped and named in {@code problems}. */
    public static Book read(JsonObject book, Map<String, JsonObject> entryFiles, Problems problems) {
        Map<String, Entry> entries = new LinkedHashMap<>();
        for (Map.Entry<String, JsonObject> f : entryFiles.entrySet()) {
            try {
                entries.put(f.getKey(), entry(f.getKey(), f.getValue(), problems));
            } catch (RuntimeException broken) {
                problems.add(f.getKey() + ": " + broken.getMessage());
            }
        }
        List<Chapter> chapters = new ArrayList<>();
        Set<String> placed = new LinkedHashSet<>();
        for (JsonElement e : array(book, "chapters")) {
            JsonObject c = e.getAsJsonObject();
            List<String> ids = new ArrayList<>();
            for (JsonElement id : array(c, "entries")) {
                String s = id.getAsString();
                if (!entries.containsKey(s)) problems.add(str(c, "id", "?") + ": no entry " + s);
                else if (!placed.add(s)) problems.add(s + ": in two chapters");
                else ids.add(s);
            }
            chapters.add(new Chapter(str(c, "id", "chapter"), str(c, "title", "?"), str(c, "icon", "minecraft:book"), str(c, "intro", ""), List.copyOf(ids)));
        }
        for (String id : entries.keySet()) if (!placed.contains(id)) problems.add(id + ": in no chapter");
        return new Book(str(book, "title", "Ratatoskr Manual"), str(book, "subtitle", ""), List.copyOf(chapters), Collections.unmodifiableMap(entries));
    }

    static Entry entry(String id, JsonObject o, Problems problems) {
        List<Page> pages = new ArrayList<>();
        for (JsonElement e : array(o, "pages")) {
            JsonObject p = e.getAsJsonObject();
            String type = str(p, "type", "text");
            switch (type) {
                case "text" -> pages.add(new Text(str(p, "title", ""), str(p, "text", "")));
                case "recipe" -> pages.add(new Recipe(str(p, "id", ""), str(p, "text", "")));
                case "items" -> pages.add(new Items(str(p, "title", ""), strings(p, "items"), str(p, "text", "")));
                case "picture" -> pages.add(new Picture(str(p, "texture", ""), num(p, "width", 128), num(p, "height", 96), str(p, "text", "")));
                case "multiblock" -> {
                    List<List<String>> layers = new ArrayList<>();
                    for (JsonElement l : array(p, "layers")) {
                        List<String> rows = new ArrayList<>();
                        for (JsonElement r : l.getAsJsonArray()) rows.add(r.getAsString());
                        layers.add(List.copyOf(rows));
                    }
                    Map<Character, String> key = new LinkedHashMap<>();
                    if (p.has("key"))
                        for (Map.Entry<String, JsonElement> k : p.getAsJsonObject("key").entrySet())
                            if (k.getKey().length() == 1) key.put(k.getKey().charAt(0), k.getValue().getAsString());
                            else problems.add(id + ": a key that isn't one character: " + k.getKey());
                    for (List<String> l : layers)
                        for (String r : l)
                            for (char c : r.toCharArray())
                                if (c != ' ' && !key.containsKey(c)) problems.add(id + ": '" + c + "' isn't in the key");
                    pages.add(new Multiblock(str(p, "title", ""), str(p, "check", ""), List.copyOf(layers), Collections.unmodifiableMap(key), str(p, "text", "")));
                }
                default -> problems.add(id + ": a page of an unknown kind: " + type);
            }
        }
        if (pages.isEmpty()) problems.add(id + ": no pages");
        String unlock = str(o, "unlock", "");
        return new Entry(id, str(o, "title", id), str(o, "icon", "minecraft:book"), unlock.isEmpty() ? null : unlock, str(o, "hint", ""), strings(o, "covers"), List.copyOf(pages));
    }

    static JsonArray array(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonArray() ? o.getAsJsonArray(k) : new JsonArray();
    }

    static String str(JsonObject o, String k, String def) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : def;
    }

    static int num(JsonObject o, String k, int def) {
        try {
            return o.has(k) ? o.get(k).getAsInt() : def;
        } catch (RuntimeException e) {
            return def;
        }
    }

    static List<String> strings(JsonObject o, String k) {
        List<String> out = new ArrayList<>();
        for (JsonElement e : array(o, k)) out.add(e.getAsString());
        return List.copyOf(out);
    }

    // ================================================================================================================ the markup
    public enum Kind { TEXT, LINK, SETTING, KEY, ITEM, BREAK }

    /** A run of text with one look: a link's {@code target}, a setting's, key's or item's {@code target}; BREAK: a new paragraph. */
    public record Span(Kind kind, String text, String target, boolean bold, boolean italic, boolean gold) {}

    /** A page's text as runs. A broken mark (no closing) is kept as plain text. */
    public static List<Span> spans(String text) {
        List<Span> out = new ArrayList<>();
        boolean bold = false, italic = false, gold = false;
        StringBuilder run = new StringBuilder();
        int i = 0, n = text.length();
        while (i < n) {
            if (text.startsWith("\n\n", i)) {
                flush(out, run, bold, italic, gold);
                out.add(new Span(Kind.BREAK, "", "", false, false, false));
                i += 2;
                while (i < n && text.charAt(i) == '\n') i++;
            } else if (text.startsWith("**", i)) {
                flush(out, run, bold, italic, gold);
                bold = !bold;
                i += 2;
            } else if (text.startsWith("//", i) && !(i > 0 && text.charAt(i - 1) == ':')) {     // not a link's "https://"
                flush(out, run, bold, italic, gold);
                italic = !italic;
                i += 2;
            } else if (text.startsWith("##", i)) {
                flush(out, run, bold, italic, gold);
                gold = !gold;
                i += 2;
            } else if (text.startsWith("[[", i) && text.indexOf("]]", i) > 0) {
                int end = text.indexOf("]]", i);
                String inside = text.substring(i + 2, end);
                int bar = inside.indexOf('|');
                String target = (bar < 0 ? inside : inside.substring(0, bar)).trim();
                String words = bar < 0 ? target : inside.substring(bar + 1);
                flush(out, run, bold, italic, gold);
                out.add(new Span(Kind.LINK, words, target, bold, italic, gold));
                i = end + 2;
            } else if (text.charAt(i) == '{' && text.indexOf('}', i) > 0 && mark(text.substring(i + 1, text.indexOf('}', i))) != null) {
                int end = text.indexOf('}', i);
                String inside = text.substring(i + 1, end);
                Kind k = mark(inside);
                flush(out, run, bold, italic, gold);
                out.add(new Span(k, "", inside.substring(inside.indexOf(':') + 1).trim(), bold, italic, gold));
                i = end + 1;
            } else {
                char c = text.charAt(i);
                run.append(c == '\n' ? ' ' : c);
                i++;
            }
        }
        flush(out, run, bold, italic, gold);
        return out;
    }

    static Kind mark(String inside) {
        if (inside.startsWith("cfg:")) return Kind.SETTING;
        if (inside.startsWith("key:")) return Kind.KEY;
        if (inside.startsWith("item:")) return Kind.ITEM;
        return null;
    }

    static void flush(List<Span> out, StringBuilder run, boolean bold, boolean italic, boolean gold) {
        if (run.length() == 0) return;
        out.add(new Span(Kind.TEXT, run.toString(), "", bold, italic, gold));
        run.setLength(0);
    }

    /** The entries a page links to. */
    public static List<String> links(String text) {
        List<String> out = new ArrayList<>();
        for (Span s : spans(text)) if (s.kind() == Kind.LINK) out.add(s.target());
        return out;
    }

    /** Every {cfg:...}, {key:...} or {item:...} a text names, of one kind. */
    public static List<String> marks(String text, Kind kind) {
        List<String> out = new ArrayList<>();
        for (Span s : spans(text)) if (s.kind() == kind) out.add(s.target());
        return out;
    }

    /** A setting mark's path, and what to divide its value by: "westcott.health" -> (westcott.health, 1); "x.ticks/20" -> (x.ticks, 20). */
    public record Setting(String path, double divide) {}

    public static Setting setting(String target) {
        int slash = target.lastIndexOf('/');
        if (slash < 0) return new Setting(target, 1);
        try {
            double d = Double.parseDouble(target.substring(slash + 1));
            return new Setting(target.substring(0, slash), d == 0 ? 1 : d);
        } catch (NumberFormatException e) {
            return new Setting(target, 1);
        }
    }

    /** A setting's value as the page shows it: numbers divided and trimmed (2.50 -> 2.5, 4.0 -> 4, 64000 -> 64,000), true/false as on/off, a choice in words. */
    public static String show(Object value, double divide) {
        if (value == null) return "?";
        if (value instanceof Boolean b) return b ? "on" : "off";
        if (value instanceof Number num) {
            double v = num.doubleValue() / divide;
            if (Math.abs(v - Math.rint(v)) < 1e-9 && Math.abs(v) < 1e15) return String.format(Locale.ROOT, "%,d", (long) Math.rint(v));
            String s = String.format(Locale.ROOT, "%,.2f", v);
            while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
            return s.endsWith(".") ? s.substring(0, s.length() - 1) : s;
        }
        if (value instanceof Enum<?> e) {                                  // a choice: "NORMAL" as "Normal" (docs/40)
            String n = e.name().toLowerCase(Locale.ROOT).replace('_', ' ');
            return n.isEmpty() ? n : Character.toUpperCase(n.charAt(0)) + n.substring(1);
        }
        return String.valueOf(value);
    }

    /** A page's text with its marks worked out (for searching, and for the game's own lookups). */
    public static String plain(String text, Function<Span, String> resolve) {
        StringBuilder b = new StringBuilder();
        for (Span s : spans(text)) {
            switch (s.kind()) {
                case BREAK -> b.append('\n');
                case TEXT, LINK -> b.append(s.text());
                default -> b.append(resolve.apply(s));
            }
        }
        return b.toString();
    }

    // ================================================================================================================ who can read what
    /** Whether she can read an entry yet: always if it needs nothing, or locks are off, or she's earned its advancement. */
    public static boolean readable(Entry e, Set<String> earned, boolean locked) {
        return e != null && (!locked || e.unlock() == null || earned.contains(e.unlock()));
    }

    /** How many of a chapter's entries she can read. */
    public static int readable(Book b, Chapter c, Set<String> earned, boolean locked) {
        int n = 0;
        for (String id : c.entries()) if (readable(b.entry(id), earned, locked)) n++;
        return n;
    }

    // ================================================================================================================ searching
    /** The entries matching every word of a search (titles first, then the covered items' names, then the text), at most {@code max}. */
    public static List<Entry> search(Book b, String query, Function<String, String> itemName, Function<Span, String> resolve, Set<String> earned, boolean locked, int max) {
        String[] words = query.toLowerCase(Locale.ROOT).trim().split("\\s+");
        if (words.length == 0 || words[0].isEmpty()) return List.of();
        List<Entry> title = new ArrayList<>(), items = new ArrayList<>(), text = new ArrayList<>();
        for (Chapter c : b.chapters())
            for (String id : c.entries()) {
                Entry e = b.entry(id);
                if (!readable(e, earned, locked)) continue;
                String t = e.title().toLowerCase(Locale.ROOT);
                StringBuilder names = new StringBuilder();
                for (String it : e.covers()) names.append(' ').append(itemName.apply(it).toLowerCase(Locale.ROOT));
                StringBuilder body = new StringBuilder();
                for (Page p : e.pages()) body.append(' ').append(plain(words(p), resolve).toLowerCase(Locale.ROOT));
                String all = t + " " + names + " " + body;
                if (!allIn(words, all)) continue;
                if (allIn(words, t)) title.add(e);
                else if (allIn(words, t + " " + names)) items.add(e);
                else text.add(e);
            }
        List<Entry> out = new ArrayList<>(title);
        out.addAll(items);
        out.addAll(text);
        return out.size() > max ? List.copyOf(out.subList(0, max)) : List.copyOf(out);
    }

    static boolean allIn(String[] words, String s) {
        for (String w : words) if (!s.contains(w)) return false;
        return true;
    }

    /** A page's words (its title and text). */
    public static String words(Page p) {
        return switch (p) {
            case Text t -> t.title() + "\n\n" + t.text();
            case Recipe r -> r.text();
            case Items i -> i.title() + "\n\n" + i.text();
            case Multiblock m -> m.title() + "\n\n" + m.text();
            case Picture pic -> pic.text();
        };
    }

    // ================================================================================================================ paging
    /** Lines (already wrapped to the page's width) split into screen pages of at most {@code perPage}, never starting a page on a blank line. */
    public static <L> List<List<L>> pages(List<L> lines, int perPage, java.util.function.Predicate<L> blank) {
        List<List<L>> out = new ArrayList<>();
        List<L> page = new ArrayList<>();
        for (L l : lines) {
            if (page.isEmpty() && blank.test(l)) continue;
            page.add(l);
            if (page.size() >= Math.max(1, perPage)) {
                out.add(page);
                page = new ArrayList<>();
            }
        }
        while (!page.isEmpty() && blank.test(page.get(page.size() - 1))) page.remove(page.size() - 1);
        if (!page.isEmpty() || out.isEmpty()) out.add(page);
        return out;
    }

    // ================================================================================================================ where she was
    /** A place in the book: an entry and its screen page (entry null: the contents; chapter set: that chapter's list). */
    public record Place(String chapter, String entry, int page) {
        public static final Place HOME = new Place(null, null, 0);
    }

    /** Back: the place before this one (HOME when there's none). */
    public static Place back(List<Place> history) {
        if (history.isEmpty()) return Place.HOME;
        return history.remove(history.size() - 1);
    }
}
