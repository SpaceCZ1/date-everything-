package datealive;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Non-combat Angel uses (docs/30): what a spirit's Angel does when there's nothing to fight. Plain Java, no Minecraft: every use,
 * its spirit, group and numbers, who may use it, what it costs, the shapes it works on (a tree, a tunnel, a bridge, a platform, a
 * disc of ground, the dark spots of a cave, a safe spot to arrive at), directions in words, and the wheel's tooltip.
 *
 * <p>Each use sits on the quick wheel after its spirit's combat skills, marked {@link #MARK}. AngelUseService does them in the world.
 */
public final class AngelUses {
    private AngelUses() {}

    /** What a use looks like on the quick wheel, before its name. */
    public static final String MARK = "§a✧§r ";

    // ================================================================================================================ groups and kinds
    /** The four groups, each with its own gamerule. */
    public enum Group {
        BUILDING("Building & gathering", "angelBuilding"),
        FARMING("Farming & time", "angelFarming"),
        TRAVEL("Travel & finding", "angelTravel"),
        HELPING("Helping people", "angelHelping");

        public final String title, gamerule;

        Group(String title, String gamerule) {
            this.title = title;
            this.gamerule = gamerule;
        }
    }

    /** One of a use's numbers: its name in the settings file, what it is, whether a Shido or a mimic gets less of it, its range. */
    public record Param(String name, String about, boolean scales, int min, int max) {}

    private static Param p(String name, String about, boolean scales, int min, int max) { return new Param(name, about, scales, min, max); }

    /** What a use does in the world (several uses can share one). {@code edits}: it changes blocks (gamerule angelBlockEdits). */
    public enum Kind {
        LUMBER(true, p("maxLogs", "Most logs one cut fells", true, 1, 1024), p("reach", "How far from the log you look at the tree may spread, in blocks", true, 1, 64)),
        QUARRY(true, p("width", "Tunnel width, in blocks", true, 1, 15), p("height", "Tunnel height, in blocks", true, 1, 15),
                p("depth", "Tunnel depth, in blocks", true, 1, 64), p("maxHardness", "The hardest block it cuts (stone 1.5, deepslate 3, obsidian 50)", false, 0, 100)),
        PLATFORM(true, p("size", "Platform width, in blocks", true, 1, 15), p("seconds", "Seconds before it fades (0: it stays)", false, 0, 86400)),
        BRIDGE(true, p("length", "Bridge length, in blocks", true, 1, 128), p("width", "Bridge width, in blocks", true, 1, 9),
                p("seconds", "Seconds before it melts (0: it stays)", false, 0, 86400)),
        FREEZE(true, p("radius", "Radius, in blocks", true, 1, 32), p("lavaToObsidian", "1: lava turns to obsidian (and flowing lava to cobblestone) too; 0: water only", false, 0, 1)),
        RAIN(false, p("radius", "Radius, in blocks", true, 1, 32)),
        SMELT(false, p("maxItems", "Most items one use smelts", true, 1, 64)),
        HEAL(false, p("radius", "Radius, in blocks", true, 1, 32), p("health", "Health healed, in half-hearts", true, 0, 100),
                p("regenSeconds", "Seconds of Regeneration after", false, 0, 600)),
        CLEAR(true, p("radius", "Radius, in blocks", true, 1, 16), p("leaves", "1: leaves burn too; 0: not", false, 0, 1)),
        GROW(false, p("radius", "Radius, in blocks", true, 1, 32), p("times", "Bone meal's worth of growth each plant gets", false, 1, 16),
                p("maxPlants", "Most plants one use grows", true, 1, 1024)),
        AGE(false, p("radius", "Radius, in blocks", true, 1, 32), p("maxAnimals", "Most animals one use ages", true, 1, 256)),
        HASTEN(false, p("radius", "Radius, in blocks", true, 1, 16), p("ticks", "Ticks each block is run ahead (20 a second)", false, 1, 12000),
                p("maxBlocks", "Most furnaces and stands one use hastens", true, 1, 256)),
        TAILWIND(false, p("radius", "Radius, in blocks", true, 0, 32), p("seconds", "Seconds it lasts", false, 1, 3600), p("speedLevel", "Speed level (1 = Speed I)", false, 1, 5)),
        UPDRAFT(false, p("height", "How high it throws you, in blocks", true, 1, 64), p("glideSeconds", "Seconds of Slow Falling after", false, 0, 120)),
        GATHER(false, p("radius", "Radius, in blocks", true, 1, 64)),
        CALM(false, p("radius", "Radius, in blocks", true, 1, 64), p("seconds", "Seconds they stay calm (unless someone hurts them)", false, 1, 3600)),
        BREED(false, p("radius", "Radius, in blocks", true, 1, 32), p("maxAnimals", "Most animals one use sets in love", true, 1, 256)),
        CONCERT(false, p("radius", "Radius, in blocks", true, 1, 64), p("seconds", "Seconds it lasts", false, 1, 3600),
                p("heroLevel", "Hero of the Village level (1 = I)", false, 1, 5)),
        SWAP(true, p("size", "Most blocks swapped: a square this wide on the face you look at", true, 1, 9)),
        REPAIR(false, p("percent", "Durability mended, percent of the item's whole", true, 1, 100)),
        DISGUISE(false, p("seconds", "Seconds it lasts (attacking ends it)", false, 1, 3600)),
        ORES(false, p("radius", "Radius searched, in blocks", true, 1, 48)),
        STRUCTURE(false, p("searchChunks", "How far it searches, in chunks", true, 1, 256)),
        LOST(false),
        LIGHTS(true, p("radius", "Radius, in blocks", true, 1, 32), p("maxLights", "Most orbs one use sets", true, 1, 128),
                p("spacing", "Fewest blocks between two orbs", false, 1, 32), p("seconds", "Seconds before they fade (0: they stay)", false, 0, 86400)),
        SCAN(false, p("radius", "Radius, in blocks", true, 1, 128), p("seconds", "Seconds they glow", false, 1, 600)),
        ASCEND(false, p("maxRise", "Most blocks it lifts you", true, 1, 400)),
        ENDER(false),
        HOME(false, p("crossDimension", "1: it takes you home from another dimension too; 0: only in the same one", false, 0, 1)),
        CLEANSE(false, p("radius", "Radius, in blocks", true, 0, 32));

        public final boolean edits;
        public final List<Param> params;

        Kind(boolean edits, Param... params) {
            this.edits = edits;
            this.params = List.of(params);
        }

        public int index(String param) {
            for (int i = 0; i < params.size(); i++) if (params.get(i).name().equals(param)) return i;
            throw new IllegalArgumentException(name() + " has no " + param);
        }
    }

    // ================================================================================================================ the uses
    /**
     * Every use: its name (on the wheel), spirit, kind, group, Reiryoku cost, recharge in seconds, the spirit level it needs, its
     * numbers (in the kind's order) and what it does (with the numbers as %1$d, %2$d...).
     */
    public enum Use {
        // Sandalphon (Tohka)
        LUMBER_CLEAVE("Lumber Cleave", "sandalphon", Kind.LUMBER, Group.BUILDING, 6, 3, 1, new int[]{64, 10},
                "Fells the tree whose log you look at (up to %1$d logs) in one cut. The logs drop at your feet."),
        QUARRY_CUT("Quarry Cut", "sandalphon", Kind.QUARRY, Group.BUILDING, 10, 4, 5, new int[]{3, 3, 5, 6},
                "Cuts a %1$d×%2$d tunnel %3$d deep into the stone, dirt or sand you look at. The blocks drop at your feet."),
        THRONE_STEP("Throne Step", "sandalphon", Kind.PLATFORM, Group.TRAVEL, 4, 2, 10, new int[]{3, 30},
                "Raises a %1$d×%1$d step of Sandalphon's throne under your feet. It breaks a fall, and fades after %2$d seconds."),
        // Zadkiel (Yoshino)
        ICE_BRIDGE("Ice Bridge", "zadkiel", Kind.BRIDGE, Group.BUILDING, 6, 3, 1, new int[]{20, 3, 120},
                "Freezes a bridge %1$d blocks long and %2$d wide the way you face, over water or thin air (never on lava). It melts after %3$d seconds."),
        FROZEN_LAKE("Frozen Lake", "zadkiel", Kind.FREEZE, Group.BUILDING, 8, 5, 5, new int[]{8, 1},
                "Freezes the water's surface within %1$d blocks into ice you can walk on, and lava into obsidian."),
        GENTLE_RAIN("Gentle Rain", "zadkiel", Kind.RAIN, Group.HELPING, 5, 5, 10, new int[]{8},
                "Rain within %1$d blocks: fires go out, burning people and mobs stop burning, farmland is watered."),
        // Camael (Kotori)
        FORGE_FLAME("Forge Flame", "camael", Kind.SMELT, Group.BUILDING, 5, 3, 1, new int[]{16},
                "Smelts the stack in your off hand (or else your main hand) as a furnace would, up to %1$d items, with the experience."),
        HEALING_FLAMES("Healing Flames", "camael", Kind.HEAL, Group.HELPING, 10, 10, 5, new int[]{6, 8, 5},
                "Heals you, the players, your pets and the villagers within %1$d blocks by %2$d half-hearts, then Regeneration for %3$d seconds."),
        CLEARING_FLAME("Clearing Flame", "camael", Kind.CLEAR, Group.BUILDING, 4, 3, 10, new int[]{5, 0},
                "Burns away the grass, ferns, flowers, vines and cobwebs within %1$d blocks, with no fire left behind."),
        // Zafkiel (Kurumi)
        HASTEN_GROWTH("Hasten Growth", "zafkiel", Kind.GROW, Group.FARMING, 8, 6, 1, new int[]{6, 2, 48},
                "Moves the crops and saplings within %1$d blocks forward in time: %2$d bone meal's worth each, up to %3$d plants."),
        AGE_FORWARD("Age Forward", "zafkiel", Kind.AGE, Group.FARMING, 6, 8, 5, new int[]{8, 16},
                "Grows up the young animals within %1$d blocks, and lets the grown ones breed again (up to %2$d)."),
        QUICKEN_HEARTHS("Quicken Hearths", "zafkiel", Kind.HASTEN, Group.FARMING, 8, 10, 10, new int[]{4, 400, 16},
                "Runs the furnaces, smokers, blast furnaces, campfires and brewing stands within %1$d blocks %2$d ticks ahead (20 ticks a second)."),
        // Raphael (the Yamai)
        TAILWIND("Tailwind", "raphael", Kind.TAILWIND, Group.TRAVEL, 5, 20, 1, new int[]{8, 60, 2},
                "Speed (level %3$d) and Jump Boost for %2$d seconds, for you, your pets and the players within %1$d blocks."),
        UPDRAFT("Updraft", "raphael", Kind.UPDRAFT, Group.TRAVEL, 4, 4, 5, new int[]{12, 10},
                "Throws you %1$d blocks up, then you glide down for %2$d seconds."),
        WIND_GATHER("Wind Gather", "raphael", Kind.GATHER, Group.BUILDING, 3, 3, 10, new int[]{16},
                "Blows every dropped item and experience orb within %1$d blocks to your feet."),
        // Gabriel (Miku)
        LULLABY("Lullaby", "gabriel", Kind.CALM, Group.HELPING, 10, 20, 1, new int[]{12, 30},
                "Hostile and angry mobs within %1$d blocks calm down and leave players alone for %2$d seconds, unless someone hurts them."),
        PASTORAL_SONG("Pastoral Song", "gabriel", Kind.BREED, Group.FARMING, 8, 30, 5, new int[]{8, 12},
                "The grown animals within %1$d blocks fall in love, no food needed (up to %2$d)."),
        VILLAGE_CONCERT("Village Concert", "gabriel", Kind.CONCERT, Group.HELPING, 12, 120, 10, new int[]{16, 120, 1},
                "Play for the villagers within %1$d blocks: you and the players there get Hero of the Village (level %3$d) for %2$d seconds."),
        // Haniel (Natsumi)
        MIRROR_SWAP("Mirror Swap", "haniel", Kind.SWAP, Group.BUILDING, 4, 1, 1, new int[]{3},
                "Turns up to %1$d×%1$d of the block you look at into the block in your off hand, which it uses up. You get the old ones."),
        RESTORE("Restore", "haniel", Kind.REPAIR, Group.HELPING, 10, 10, 5, new int[]{25},
                "Mends the tool, weapon or armor in your main hand by %1$d%% of its durability."),
        DISGUISE("Disguise", "haniel", Kind.DISGUISE, Group.TRAVEL, 8, 60, 10, new int[]{60},
                "For %1$d seconds mobs don't see you as a threat and won't go after you, until you attack."),
        // Rasiel (Nia)
        SEEK_ORE("Seek Ore", "rasiel", Kind.ORES, Group.TRAVEL, 6, 10, 1, new int[]{16},
                "Reads the ores within %1$d blocks: the nearest of each kind, how far and which way, with sparks toward the nearest."),
        SEEK_STRUCTURE("Seek Structure", "rasiel", Kind.STRUCTURE, Group.TRAVEL, 15, 30, 5, new int[]{64},
                "How far and which way the nearest structure of the next kind on the list is (within %1$d chunks)."),
        SEEK_THE_LOST("Seek the Lost", "rasiel", Kind.LOST, Group.TRAVEL, 4, 10, 10, new int[]{},
                "How far and which way the place you last died is, and your bed or respawn point."),
        // Metatron (Origami)
        LIGHT_ORBS("Light Orbs", "metatron", Kind.LIGHTS, Group.TRAVEL, 8, 8, 1, new int[]{12, 12, 6, 600},
                "Sets up to %2$d orbs of light in the dark places within %1$d blocks. They fade after %4$d seconds."),
        SKY_SCAN("Sky Scan", "metatron", Kind.SCAN, Group.TRAVEL, 6, 15, 5, new int[]{48, 15},
                "Every creature within %1$d blocks glows for %2$d seconds, seen through walls."),
        ASCEND("Ascend", "metatron", Kind.ASCEND, Group.TRAVEL, 12, 30, 10, new int[]{160},
                "Lifts you straight up to the open sky above you, up to %1$d blocks (not under a ceiling like the Nether's)."),
        // Michael (Mukuro)
        KEY_SPACE("Key Space", "michael", Kind.ENDER, Group.TRAVEL, 5, 3, 1, new int[]{},
                "Unlocks your ender chest, wherever you are."),
        UNLOCK("Unlock (Cleanse)", "michael", Kind.CLEANSE, Group.HELPING, 8, 15, 5, new int[]{6},
                "Unlocks you and the players within %1$d blocks from every harmful effect."),
        RETURN_HOME("Return Home", "michael", Kind.HOME, Group.TRAVEL, 25, 300, 10, new int[]{0},
                "Opens a door to your bed or respawn point, and through it you go."),
        // the Demon Kings
        SHADOW_QUARRY("Shadow Quarry", "nahemah", Kind.QUARRY, Group.BUILDING, 14, 5, 1, new int[]{5, 5, 4, 6},
                "Cuts a %1$d×%2$d tunnel %3$d deep into the stone, dirt or sand you look at. The blocks drop at your feet."),
        DARK_THRONE("Dark Throne", "nahemah", Kind.PLATFORM, Group.TRAVEL, 4, 2, 10, new int[]{5, 30},
                "Raises a %1$d×%1$d step of Nahemah's dark throne under your feet. It breaks a fall, and fades after %2$d seconds."),
        DARK_SCAN("Dark Scan", "satan", Kind.SCAN, Group.TRAVEL, 8, 15, 1, new int[]{64, 20},
                "Every creature within %1$d blocks glows for %2$d seconds, seen through walls."),
        DARK_ASCENT("Dark Ascent", "satan", Kind.ASCEND, Group.TRAVEL, 12, 30, 10, new int[]{160},
                "Lifts you straight up to the open sky above you, up to %1$d blocks (not under a ceiling like the Nether's)."),
        GRIM_INDEX_ORES("Grim Index (Ores)", "beelzebub", Kind.ORES, Group.TRAVEL, 6, 10, 1, new int[]{24},
                "Reads the ores within %1$d blocks: the nearest of each kind, how far and which way, with sparks toward the nearest."),
        GRIM_INDEX_PLACES("Grim Index (Places)", "beelzebub", Kind.STRUCTURE, Group.TRAVEL, 15, 30, 10, new int[]{96},
                "How far and which way the nearest structure of the next kind on the list is (within %1$d chunks)."),
        DEVOURING_GROWTH("Devouring Growth", "lucifugus", Kind.GROW, Group.FARMING, 8, 6, 1, new int[]{8, 3, 64},
                "Moves the crops and saplings within %1$d blocks forward in time: %2$d bone meal's worth each, up to %3$d plants."),
        STOLEN_HOURS("Stolen Hours", "lucifugus", Kind.HASTEN, Group.FARMING, 8, 10, 10, new int[]{6, 600, 24},
                "Runs the furnaces, smokers, blast furnaces, campfires and brewing stands within %1$d blocks %2$d ticks ahead (20 ticks a second).");

        public final String title, spirit, about;
        public final Kind kind;
        public final Group group;
        final int cost, cooldownSeconds, level;
        final int[] params;

        Use(String title, String spirit, Kind kind, Group group, int cost, int cooldownSeconds, int level, int[] params, String about) {
            if (params.length != kind.params.size()) throw new IllegalArgumentException(title + ": " + kind + " takes " + kind.params.size() + " numbers");
            this.title = title;
            this.spirit = spirit;
            this.kind = kind;
            this.group = group;
            this.cost = cost;
            this.cooldownSeconds = cooldownSeconds;
            this.level = level;
            this.params = params;
            this.about = about;
        }

        /** Its id in the settings file. */
        public String id() { return name().toLowerCase(Locale.ROOT); }

        /** Its settings as shipped. */
        public UseRules defaults() { return new UseRules(true, cost, cooldownSeconds, level, params.clone()); }
    }

    /** A spirit's Angel by name, with whose it is: "Sandalphon (Tohka)". */
    public static String spiritTitle(String spirit) {
        String who = switch (spirit) {
            case "sandalphon" -> "Tohka";
            case "zadkiel" -> "Yoshino";
            case "camael" -> "Kotori";
            case "zafkiel" -> "Kurumi";
            case "raphael" -> "the Yamai";
            case "gabriel" -> "Miku";
            case "haniel" -> "Natsumi";
            case "rasiel" -> "Nia";
            case "metatron" -> "Origami";
            case "michael" -> "Mukuro";
            case "nahemah" -> "Tenka";
            case "satan" -> "inverse Origami";
            case "beelzebub" -> "inverse Nia";
            case "lucifugus" -> "inverse Kurumi";
            default -> "";
        };
        String name = spirit.isEmpty() ? "" : spirit.substring(0, 1).toUpperCase(Locale.ROOT) + spirit.substring(1);
        return who.isEmpty() ? name : name + " (" + who + ")";
    }

    /** The use with this name on the wheel (with or without the mark), or null for anything else. */
    public static Use find(String name) {
        if (name == null) return null;
        String n = name.startsWith(MARK) ? name.substring(MARK.length()) : name;
        for (Use u : Use.values()) if (u.title.equals(n)) return u;
        return null;
    }

    /** Every use of this spirit, in order. */
    public static List<Use> of(String spirit) {
        List<Use> out = new ArrayList<>();
        for (Use u : Use.values()) if (u.spirit.equalsIgnoreCase(spirit == null ? "" : spirit.trim())) out.add(u);
        return out;
    }

    // ================================================================================================================ the rules
    /**
     * Everything at once: on or off, who pays and gets how much (a Shido, Haniel mimicking), whether they set off AST alerts,
     * what protects blocks (spawn protection and world border, bunkers, other mods' claims through the break and place events),
     * where what they cut drops, and the kinds of structure Seek Structure looks for, in turn.
     */
    public record GeneralRules(boolean enabled, int shidoCostPercent, int shidoPowerPercent, int mimicPowerPercent, boolean alertAst,
                               boolean spawnProtection, boolean bunkers, boolean bunkerOwners, boolean claimEvents, boolean dropsAtFeet,
                               List<String> structures) {
        public static final List<String> STRUCTURES = List.of("minecraft:village", "minecraft:mineshaft", "minecraft:ruined_portal", "minecraft:shipwreck",
                "minecraft:ocean_ruin");
        public static final GeneralRules DEFAULT = new GeneralRules(true, 50, 60, 20, false, true, true, true, true, true, STRUCTURES);
    }

    /** One use's settings. */
    public record UseRules(boolean enabled, int cost, int cooldownSeconds, int level, int[] params) {
        public int param(Kind kind, String name) { return params[kind.index(name)]; }
    }

    public record Rules(GeneralRules general, Map<Use, UseRules> uses) {
        public static final Rules DEFAULT = defaults();

        public UseRules use(Use u) {
            UseRules r = uses.get(u);
            return r != null ? r : u.defaults();
        }

        private static Rules defaults() {
            Map<Use, UseRules> m = new EnumMap<>(Use.class);
            for (Use u : Use.values()) m.put(u, u.defaults());
            return new Rules(GeneralRules.DEFAULT, m);
        }
    }

    // ================================================================================================================ who, and what it costs
    /** Who is casting it: her own Angel, a Shido through his Corridors, or Haniel mimicking someone else's. */
    public enum Caster { OWN, SHIDO, MIMIC }

    /** Its Reiryoku cost for this caster (a Shido pays less; a mimic pays in full). */
    public static int cost(Use u, Caster c, Rules r) {
        int base = r.use(u).cost();
        if (base <= 0) return 0;
        return c == Caster.SHIDO ? Math.max(1, base * r.general().shidoCostPercent() / 100) : base;
    }

    /** How much of a use's numbers this caster gets, in percent. */
    public static int power(Caster c, Rules r) {
        return switch (c) {
            case OWN -> 100;
            case SHIDO -> r.general().shidoPowerPercent();
            case MIMIC -> r.general().mimicPowerPercent();
        };
    }

    /** One of its numbers for this caster: the ones that scale shrink with a Shido's or a mimic's power (never below 1). */
    public static int param(Use u, String name, Caster c, Rules r) {
        int v = r.use(u).param(u.kind, name);
        Param p = u.kind.params.get(u.kind.index(name));
        int pct = power(c, r);
        if (!p.scales() || pct == 100 || v <= 0) return v;
        return Math.max(1, (int) Math.round(v * pct / 100.0));
    }

    /** Recharge in ticks. */
    public static int cooldownTicks(Use u, Rules r) { return Math.max(0, r.use(u).cooldownSeconds()) * 20; }

    /**
     * Why she can't use it now, or null. {@code usesOn}: gamerule angelUses; {@code groupOn}: her group's gamerule;
     * {@code editsOn}: angelBlockEdits; {@code level}: her level in its spirit; {@code spiritName}: that spirit's name.
     */
    public static String refusal(Use u, boolean usesOn, boolean groupOn, boolean editsOn, int level, String spiritName, Rules r) {
        if (!usesOn || !r.general().enabled()) return "Angel uses are off on this server";
        if (!r.use(u).enabled()) return u.title + " is off on this server";
        if (!groupOn) return u.group.title + " uses are off on this server";
        if (u.kind.edits && !editsOn) return "Angel uses can't change blocks on this server";
        if (level < r.use(u).level()) return "You need " + spiritName + " level " + r.use(u).level() + " for " + u.title;
        return null;
    }

    /** The uses of this spirit she has now (on and at her level), as the wheel lists them. */
    public static List<String> available(String spirit, int level, Rules r) {
        List<String> out = new ArrayList<>();
        if (!r.general().enabled()) return out;
        for (Use u : of(spirit)) {
            UseRules ur = r.use(u);
            if (ur.enabled() && level >= ur.level()) out.add(u.title);
        }
        return out;
    }

    // ================================================================================================================ words
    /** What it does, with its numbers. */
    public static String describe(Use u, Rules r) {
        int[] v = r.use(u).params();
        Object[] args = new Object[v.length];
        for (int i = 0; i < v.length; i++) args[i] = v[i];
        return String.format(Locale.ROOT, u.about, args);
    }

    /** The wheel's tooltip for a use: its name and group, what it does (wrapped), and its cost and recharge for this caster. */
    public static List<String> tooltip(Use u, Caster c, Rules r, int wrap) {
        return tooltip(u, cost(u, c, r), r.use(u).cooldownSeconds(), r, wrap);
    }

    /** ...with what she'd really pay and wait (her Efficiency and Casting Speed upgrades count, as for any skill). */
    public static List<String> tooltip(Use u, int cost, int cooldownSeconds, Rules r, int wrap) {
        List<String> out = new ArrayList<>();
        out.add("§a✧ " + u.title + " §7(" + u.group.title + ")");
        for (String line : wrap(describe(u, r), wrap)) out.add("§f" + line);
        out.add("§7" + cost + " Reiryoku, " + cooldownSeconds + "s recharge" + (u.kind.edits ? ", changes blocks" : ""));
        return out;
    }

    /** Words wrapped to lines of at most {@code width} characters. */
    public static List<String> wrap(String text, int width) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String w : text.split(" ")) {
            if (line.length() > 0 && line.length() + 1 + w.length() > width) {
                out.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(w);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    /** Which way (dx, dz) points, in eight words (north is -z, east is +x); "here" when it's straight above or below. */
    public static String direction(int dx, int dz) {
        if (dx == 0 && dz == 0) return "here";
        double deg = Math.toDegrees(Math.atan2(dx, -dz));
        if (deg < 0) deg += 360;
        String[] names = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
        return names[(int) Math.round(deg / 45.0) % 8];
    }

    /** How far and which way a place is, as "23 blocks north-east, 8 below". */
    public static String where(int dx, int dy, int dz) {
        int flat = (int) Math.round(Math.sqrt((double) dx * dx + (double) dz * dz));
        StringBuilder s = new StringBuilder();
        if (flat > 0 || dy == 0) s.append(flat).append(flat == 1 ? " block " : " blocks ").append(direction(dx, dz));
        if (dy != 0) {
            if (s.length() > 0) s.append(", ");
            s.append(Math.abs(dy)).append(dy > 0 ? " above" : " below");
        }
        return s.toString();
    }

    /** A structure tag's id as words: "minecraft:ruined_portal" → "ruined portal". */
    public static String structureName(String id) {
        String s = id.startsWith("#") ? id.substring(1) : id;
        int colon = s.indexOf(':');
        if (colon >= 0) s = s.substring(colon + 1);
        int slash = s.lastIndexOf('/');
        if (slash >= 0) s = s.substring(slash + 1);
        return s.replace('_', ' ');
    }

    /** The next structure on the list after {@code index} (it wraps round); -1 for an empty list. */
    public static int nextStructure(int index, int count) {
        if (count <= 0) return -1;
        return Math.floorMod(index + 1, count);
    }

    // ================================================================================================================ shapes
    /** A predicate on a block's coordinates. */
    @FunctionalInterface
    public interface At {
        boolean test(int x, int y, int z);
    }

    /**
     * A tree: the logs joined to the start (by faces, edges or corners), nearest first, at most {@code max}, none more than
     * {@code reach} blocks sideways from it or more than {@code reach} below it. Empty if the start isn't a log.
     */
    public static List<int[]> tree(int sx, int sy, int sz, At log, int max, int reach) {
        List<int[]> out = new ArrayList<>();
        if (max <= 0 || !log.test(sx, sy, sz)) return out;
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{sx, sy, sz});
        seen.add(key(sx, sy, sz));
        while (!queue.isEmpty() && out.size() < max) {
            int[] c = queue.poll();
            out.add(c);
            for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dy == 0 && dz == 0) continue;
                int x = c[0] + dx, y = c[1] + dy, z = c[2] + dz;
                if (Math.abs(x - sx) > reach || Math.abs(z - sz) > reach || y < sy - reach) continue;
                if (seen.add(key(x, y, z)) && log.test(x, y, z)) queue.add(new int[]{x, y, z});
            }
        }
        return out;
    }

    private static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    /**
     * A tunnel: starting at the block looked at (hx, hy, hz) and going {@code depth} blocks the way (dx, dy, dz) points (one of
     * the six). Going sideways it's {@code width} across and {@code height} high, centred on that block; going up or down it's
     * {@code width} along x and {@code height} along z. Nearest first.
     */
    public static List<int[]> tunnel(int hx, int hy, int hz, int dx, int dy, int dz, int width, int height, int depth) {
        List<int[]> out = new ArrayList<>();
        for (int d = 0; d < depth; d++) {
            for (int a = -(width - 1) / 2; a <= width / 2; a++) {
                for (int b = -(height - 1) / 2; b <= height / 2; b++) {
                    int x = hx + dx * d, y = hy + dy * d, z = hz + dz * d;
                    if (dy != 0) {
                        x += a;
                        z += b;
                    } else if (dx != 0) {
                        z += a;
                        y += b;
                    } else {
                        x += a;
                        y += b;
                    }
                    out.add(new int[]{x, y, z});
                }
            }
        }
        return out;
    }

    /** A square {@code size} wide at height y, centred on (cx, cz). */
    public static List<int[]> square(int cx, int y, int cz, int size) {
        List<int[]> out = new ArrayList<>();
        for (int a = -(size - 1) / 2; a <= size / 2; a++) for (int b = -(size - 1) / 2; b <= size / 2; b++) out.add(new int[]{cx + a, y, cz + b});
        out.sort(Comparator.comparingInt(c -> (c[0] - cx) * (c[0] - cx) + (c[2] - cz) * (c[2] - cz)));
        return out;
    }

    /**
     * A bridge: from under her feet (x, y, z) the way she faces (one of four, from (fx, fz)), {@code length} long and
     * {@code width} wide, at height y. Nearest first.
     */
    public static List<int[]> bridge(int x, int y, int z, double fx, double fz, int length, int width) {
        int dx = 0, dz = 0;
        if (Math.abs(fx) >= Math.abs(fz)) dx = fx >= 0 ? 1 : -1;
        else dz = fz >= 0 ? 1 : -1;
        List<int[]> out = new ArrayList<>();
        for (int d = 0; d < length; d++) {
            for (int a = -(width - 1) / 2; a <= width / 2; a++) {
                out.add(new int[]{x + dx * d + (dz != 0 ? a : 0), y, z + dz * d + (dx != 0 ? a : 0)});
            }
        }
        return out;
    }

    /** The square {@code size} wide on the face looked at: the plane through (hx, hy, hz) across the face's axis (0 x, 1 y, 2 z). */
    public static List<int[]> face(int hx, int hy, int hz, int axis, int size) {
        List<int[]> out = new ArrayList<>();
        for (int a = -(size - 1) / 2; a <= size / 2; a++) for (int b = -(size - 1) / 2; b <= size / 2; b++) {
            out.add(switch (axis) {
                case 0 -> new int[]{hx, hy + a, hz + b};
                case 1 -> new int[]{hx + a, hy, hz + b};
                default -> new int[]{hx + a, hy + b, hz};
            });
        }
        out.sort(Comparator.comparingInt(c -> Math.abs(c[0] - hx) + Math.abs(c[1] - hy) + Math.abs(c[2] - hz)));
        return out;
    }

    /** Every block within {@code radius} of (cx, cy, cz), from {@code below} under to {@code above} over it, nearest first. */
    public static List<int[]> disc(int cx, int cy, int cz, int radius, int below, int above) {
        List<int[]> out = new ArrayList<>();
        int r2 = radius * radius;
        for (int dy = -below; dy <= above; dy++) for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            if (dx * dx + dz * dz <= r2) out.add(new int[]{cx + dx, cy + dy, cz + dz});
        }
        out.sort(Comparator.comparingInt(c -> (c[0] - cx) * (c[0] - cx) + (c[1] - cy) * (c[1] - cy) + (c[2] - cz) * (c[2] - cz)));
        return out;
    }

    /** Every block within {@code radius} of (cx, cy, cz) (a ball), nearest first. */
    public static List<int[]> ball(int cx, int cy, int cz, int radius) {
        List<int[]> out = new ArrayList<>();
        int r2 = radius * radius;
        for (int dy = -radius; dy <= radius; dy++) for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            if (dx * dx + dy * dy + dz * dz <= r2) out.add(new int[]{cx + dx, cy + dy, cz + dz});
        }
        out.sort(Comparator.comparingInt(c -> (c[0] - cx) * (c[0] - cx) + (c[1] - cy) * (c[1] - cy) + (c[2] - cz) * (c[2] - cz)));
        return out;
    }

    /**
     * Where the light orbs go: dark spots within {@code radius}, nearest first, no two closer than {@code spacing} (on any
     * axis), at most {@code max}.
     */
    public static List<int[]> lights(int cx, int cy, int cz, int radius, int spacing, int max, At dark) {
        List<int[]> out = new ArrayList<>();
        for (int[] c : ball(cx, cy, cz, radius)) {
            if (out.size() >= max) break;
            if (!dark.test(c[0], c[1], c[2])) continue;
            boolean near = false;
            for (int[] o : out) {
                if (Math.abs(o[0] - c[0]) < spacing && Math.abs(o[1] - c[1]) < spacing && Math.abs(o[2] - c[2]) < spacing) {
                    near = true;
                    break;
                }
            }
            if (!near) out.add(c);
        }
        return out;
    }

    /** A spot to arrive at near (x, y, z) where she can stand (feet and head clear, ground under), nearest first; null if none. */
    public static int[] standAt(int x, int y, int z, At standable) {
        int[] dys = {0, 1, -1, 2, -2};
        for (int r = 0; r <= 2; r++) {
            for (int dy : dys) {
                for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    if (standable.test(x + dx, y + dy, z + dz)) return new int[]{x + dx, y + dy, z + dz};
                }
            }
        }
        return null;
    }

    /** Ascend: where she rises to (the open sky over her column, {@code top}) from her feet at {@code feet}, or why not. */
    public record Rise(int toY, String refusal) {}

    public static Rise rise(int feet, int top, boolean ceiling, int maxRise) {
        if (ceiling) return new Rise(feet, "There's no open sky to rise to here");
        if (top <= feet) return new Rise(feet, "You're already under the open sky");
        if (top - feet > maxRise) return new Rise(feet, "The open sky is " + (top - feet) + " blocks up, too far (" + maxRise + ")");
        return new Rise(top, null);
    }

    /** The upward speed (blocks a tick) that throws a player {@code height} blocks up (gravity 0.08, drag 0.98 a tick). */
    public static double launchSpeed(int height) {
        double lo = 0, hi = 6;
        for (int i = 0; i < 50; i++) {
            double mid = (lo + hi) / 2;
            if (apex(mid) >= height) hi = mid;
            else lo = mid;
        }
        return hi;
    }

    /** How high a throw at this speed goes. */
    public static double apex(double v) {
        double y = 0, best = 0;
        for (int t = 0; t < 400 && v > 0; t++) {
            y += v;
            best = Math.max(best, y);
            v = (v - 0.08) * 0.98;
        }
        return best;
    }

    /** Durability Restore mends: a share of the whole, at least 1, never more than the damage. */
    public static int mend(int damage, int maxDamage, int percent) {
        if (damage <= 0 || maxDamage <= 0) return 0;
        return Math.min(damage, Math.max(1, (int) Math.ceil(maxDamage * percent / 100.0)));
    }

    /** What Forge Flame smelts of a stack: all of it, up to its most. */
    public static int smelts(int have, int max) { return Math.max(0, Math.min(have, max)); }
}
