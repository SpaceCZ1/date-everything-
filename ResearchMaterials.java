package datealive;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The materials a formula research uses, as the config lists them ("4 minecraft:diamond", "1 #c:ingots/iron"), and whether
 * the lab's material slots hold them. Plain Java (the game wraps its item stacks as {@link Stack}).
 */
public final class ResearchMaterials {
    private ResearchMaterials() {}

    /** The lab has this many material slots, so at most this many kinds. */
    public static final int MAX_KINDS = 4;
    public static final List<String> DEFAULT = List.of("4 minecraft:diamond", "1 datealive:spirit_ore", "2 datealive:steel_ingot");

    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    /** {@code count} of an item, or of anything in a tag ({@code tag} true, id without the '#'). */
    public record Need(int count, String id, boolean tag) {
        /** "4 minecraft:diamond", "1 #c:ingots/iron". */
        @Override
        public String toString() {
            return count + " " + (tag ? "#" : "") + id;
        }
    }

    /** What was read, and the lines that couldn't be (with why). */
    public record Parsed(List<Need> needs, List<String> errors) {}

    /** One material slot's stack. */
    public interface Stack {
        String id();
        int count();
        boolean hasTag(String tag);
    }

    public static Parsed parse(List<String> lines) {
        Map<String, Need> needs = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();
        for (String raw : lines == null ? List.<String>of() : lines) {
            String line = raw == null ? "" : raw.trim();
            if (line.isEmpty()) continue;
            String[] parts = line.split("\\s+");
            int count = 1;
            String id;
            if (parts.length == 2) {
                try {
                    count = Integer.parseInt(parts[0]);
                } catch (NumberFormatException e) {
                    errors.add("\"" + line + "\": the count isn't a number");
                    continue;
                }
                id = parts[1];
            } else if (parts.length == 1) {
                id = parts[0];
            } else {
                errors.add("\"" + line + "\": write it as \"4 minecraft:diamond\"");
                continue;
            }
            if (count < 1 || count > 64) {
                errors.add("\"" + line + "\": the count must be 1 to 64");
                continue;
            }
            boolean tag = id.startsWith("#");
            if (tag) id = id.substring(1);
            if (!ID.matcher(id).matches()) {
                errors.add("\"" + line + "\": not an item id (like minecraft:diamond) or a tag (like #c:ingots/iron)");
                continue;
            }
            String key = (tag ? "#" : "") + id;
            Need had = needs.get(key);
            if (had == null && needs.size() >= MAX_KINDS) {
                errors.add("\"" + line + "\": the lab has " + MAX_KINDS + " material slots, so at most " + MAX_KINDS + " kinds");
                continue;
            }
            int total = had == null ? count : had.count() + count;
            if (total > 64) {
                errors.add("\"" + line + "\": more than 64 of one kind");
                continue;
            }
            needs.put(key, new Need(total, id, tag));
        }
        return new Parsed(List.copyOf(needs.values()), List.copyOf(errors));
    }

    static boolean matches(Need n, Stack s) {
        if (s == null || s.count() <= 0) return false;
        return n.tag() ? s.hasTag(n.id()) : n.id().equals(s.id());
    }

    /**
     * How many to take from each slot, or null if the slots don't hold everything. Single items are taken first, then tags
     * from what's left.
     */
    public static int[] plan(List<Need> needs, List<? extends Stack> slots) {
        int[] take = new int[slots.size()];
        return fill(needs, slots, take, null) ? take : null;
    }

    /** What the slots are short of (empty = all there), with how many more of each. */
    public static List<Need> missing(List<Need> needs, List<? extends Stack> slots) {
        List<Need> out = new ArrayList<>();
        fill(needs, slots, new int[slots.size()], out);
        return out;
    }

    private static boolean fill(List<Need> needs, List<? extends Stack> slots, int[] take, List<Need> missing) {
        boolean ok = true;
        for (boolean tagPass : new boolean[]{false, true}) {
            for (Need n : needs) {
                if (n.tag() != tagPass) continue;
                int left = n.count();
                for (int i = 0; i < slots.size() && left > 0; i++) {
                    Stack s = slots.get(i);
                    if (!matches(n, s)) continue;
                    int got = Math.min(left, s.count() - take[i]);
                    if (got <= 0) continue;
                    take[i] += got;
                    left -= got;
                }
                if (left > 0) {
                    ok = false;
                    if (missing != null) missing.add(new Need(left, n.id(), n.tag()));
                }
            }
        }
        return ok;
    }
}
