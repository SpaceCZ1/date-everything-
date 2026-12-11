package datealive;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

/**
 * The server settings as the operators' screen and /datealive config see them (docs/40): each setting's kind, default,
 * range, choices and comment; turning typed text into a value (or saying why not); showing a value; searching; and the
 * names people read ("timeLimitMinutes" is "Time limit minutes").
 *
 * <p>Plain Java. SettingsIndex builds the settings from the game's config spec.
 */
public final class ConfigEdit {
    private ConfigEdit() {}

    public enum Kind { BOOLEAN, INT, LONG, DOUBLE, ENUM, STRING, LIST, OTHER }

    /** One setting: its dotted path, kind, default, range (null: none), the choices for a switch or a list of names, its comment. */
    public record Setting(String path, Kind kind, Object defaultValue, Double min, Double max, List<String> choices, String comment) {
        /** Its section: the first part of its path. */
        public String section() {
            int dot = path.indexOf('.');
            return dot < 0 ? "" : path.substring(0, dot);
        }

        /** Its own name: the last part of its path. */
        public String name() {
            return path.substring(path.lastIndexOf('.') + 1);
        }
    }

    /** A value read from text, or why it couldn't be. */
    public record Result(Object value, String error) {
        public boolean ok() {
            return error == null;
        }

        static Result bad(String why) {
            return new Result(null, why);
        }
    }

    /** The kind a default value says. */
    public static Kind kind(Object defaultValue) {
        if (defaultValue instanceof Boolean) return Kind.BOOLEAN;
        if (defaultValue instanceof Integer) return Kind.INT;
        if (defaultValue instanceof Long) return Kind.LONG;
        if (defaultValue instanceof Double || defaultValue instanceof Float) return Kind.DOUBLE;
        if (defaultValue instanceof Enum<?>) return Kind.ENUM;
        if (defaultValue instanceof String) return Kind.STRING;
        if (defaultValue instanceof List<?>) return Kind.LIST;
        return Kind.OTHER;
    }

    /** An enum default's choices, in order. */
    public static List<String> choices(Object defaultValue) {
        List<String> out = new ArrayList<>();
        if (defaultValue instanceof Enum<?> e) for (Object c : e.getDeclaringClass().getEnumConstants()) out.add(((Enum<?>) c).name());
        return out;
    }

    /** Text turned into the value for this setting: a switch takes on/off (true/false, yes/no), a number must be in range, a
     *  choice must be one of the choices (any case), a list is items separated by commas. */
    public static Result parse(Setting s, String text) {
        String t = text == null ? "" : text.trim();
        switch (s.kind()) {
            case BOOLEAN -> {
                String l = t.toLowerCase(Locale.ROOT);
                if (List.of("true", "on", "yes", "1").contains(l)) return new Result(true, null);
                if (List.of("false", "off", "no", "0").contains(l)) return new Result(false, null);
                return Result.bad("on or off");
            }
            case INT, LONG, DOUBLE -> {
                String n = t.replace("_", "").replace(",", "");
                double d;
                Object v;
                try {
                    if (s.kind() == Kind.DOUBLE) {
                        d = Double.parseDouble(n);
                        if (!Double.isFinite(d)) return Result.bad("a number");
                        v = d;
                    } else if (s.kind() == Kind.INT) {
                        int i = Integer.parseInt(n);
                        d = i;
                        v = i;
                    } else {
                        long l = Long.parseLong(n);
                        d = l;
                        v = l;
                    }
                } catch (NumberFormatException e) {
                    return Result.bad(s.kind() == Kind.DOUBLE ? "a number" : "a whole number");
                }
                if ((s.min() != null && d < s.min()) || (s.max() != null && d > s.max()))
                    return Result.bad("from " + show(number(s.min(), s.kind())) + " to " + show(number(s.max(), s.kind())));
                return new Result(v, null);
            }
            case ENUM -> {
                for (String c : s.choices()) if (c.equalsIgnoreCase(t.replace(' ', '_'))) return new Result(enumValue(s.defaultValue(), c), null);
                return Result.bad("one of " + String.join(", ", s.choices()));
            }
            case LIST -> {
                List<String> out = new ArrayList<>();
                if (!t.isEmpty()) for (String part : t.split(",")) if (!part.trim().isEmpty()) out.add(part.trim());
                return new Result(out, null);
            }
            case STRING -> {
                return new Result(t, null);
            }
            default -> {
                return Result.bad("not something you can change here");
            }
        }
    }

    private static Object number(Double d, Kind k) {
        if (d == null) return "?";
        return switch (k) {
            case INT -> (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, d));
            case LONG -> d.longValue();
            default -> d;
        };
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object enumValue(Object def, String name) {
        return Enum.valueOf((Class) ((Enum<?>) def).getDeclaringClass(), name);
    }

    /** A value for people to read: on/off, numbers with separators, a list joined with commas, a choice in words. */
    public static String show(Object v) {
        if (v == null) return "?";
        if (v instanceof Boolean b) return b ? "on" : "off";
        if (v instanceof Integer || v instanceof Long) return String.format(Locale.ROOT, "%,d", ((Number) v).longValue());
        if (v instanceof Double || v instanceof Float) {
            String s = String.format(Locale.ROOT, "%,.3f", ((Number) v).doubleValue());
            while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
            return s.endsWith(".") ? s.substring(0, s.length() - 1) : s;
        }
        if (v instanceof Enum<?> e) {                                   // "MATERIALS_AND_BLANK": "Materials and blank"
            String n = e.name().toLowerCase(Locale.ROOT).replace('_', ' ');
            return n.isEmpty() ? n : Character.toUpperCase(n.charAt(0)) + n.substring(1);
        }
        if (v instanceof List<?> l) {
            List<String> parts = new ArrayList<>();
            for (Object o : l) parts.add(String.valueOf(o));
            return String.join(", ", parts);
        }
        return String.valueOf(v);
    }

    /** The text to put in the box when editing (numbers without separators, so they parse back). */
    public static String edit(Object v) {
        if (v instanceof Integer || v instanceof Long) return String.valueOf(v);
        if (v instanceof Enum<?> e) return e.name();
        if (v instanceof Double d && Double.isFinite(d)) return java.math.BigDecimal.valueOf(d).stripTrailingZeros().toPlainString();
        return show(v);
    }

    /** Whether two values are the same setting value (a list of the same items; numbers of the same value). */
    public static boolean same(Object a, Object b) {
        if (a instanceof Number x && b instanceof Number y) return x.doubleValue() == y.doubleValue();
        return a == null ? b == null : a.equals(b) || show(a).equals(show(b));
    }

    /** "timeLimitMinutes" as people read it: "Time limit minutes"; "astEP": "AST EP". */
    public static String label(String name) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            boolean upper = Character.isUpperCase(c) || Character.isDigit(c) && i > 0 && !Character.isDigit(name.charAt(i - 1));
            boolean nextLower = i + 1 < name.length() && Character.isLowerCase(name.charAt(i + 1));
            boolean prevUpper = i > 0 && Character.isUpperCase(name.charAt(i - 1));
            if (i > 0 && upper && (!prevUpper || nextLower)) b.append(' ');
            b.append(i == 0 ? Character.toUpperCase(c) : (upper && nextLower ? Character.toLowerCase(c) : c));
        }
        StringBuilder out = new StringBuilder();
        for (String w : b.toString().replace('_', ' ').split(" ")) {
            if (w.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            String lower = w.toLowerCase(Locale.ROOT);
            out.append(ACRONYMS.contains(lower) ? w.toUpperCase(Locale.ROOT)
                    : NAMES.contains(lower) ? Character.toUpperCase(lower.charAt(0)) + lower.substring(1) : w);
        }
        return out.toString();
    }

    /** Names a label keeps capitalized ("reiryokuToMagicules": "Reiryoku to magicules"; docs/41). */
    static final Set<String> NAMES = Set.of("reiryoku", "spirit", "spirits", "shido", "westcott", "angel", "angels", "tensura", "sephira");

    /** Words a label keeps in capitals ("alertAst": "Alert AST"). */
    static final Set<String> ACRONYMS = Set.of("ast", "dem", "fe", "ai", "api", "url", "hp", "ep", "xp", "hud", "ui", "tnt", "gui", "id", "ids");

    /** The sections, in the order their first setting comes. */
    public static List<String> sections(List<Setting> all) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        for (Setting s : all) out.add(s.section());
        return new ArrayList<>(out);
    }

    /** The settings whose path, name or comment has every word typed (any case); the ones whose name matches come first. */
    public static List<Setting> search(List<Setting> all, String query, Function<Setting, String> label) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return List.of();
        String[] words = q.split("\\s+");
        List<Setting> named = new ArrayList<>(), rest = new ArrayList<>();
        for (Setting s : all) {
            String name = (s.path() + " " + label.apply(s)).toLowerCase(Locale.ROOT);
            String every = name + " " + (s.comment() == null ? "" : s.comment().toLowerCase(Locale.ROOT));
            if (allIn(name, words)) named.add(s);
            else if (allIn(every, words)) rest.add(s);
        }
        named.addAll(rest);
        return named;
    }

    private static boolean allIn(String s, String[] words) {
        for (String w : words) if (!s.contains(w)) return false;
        return true;
    }
}
