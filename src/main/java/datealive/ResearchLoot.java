package datealive;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Where Blank Formulas and Formula Blueprints turn up: chests in villages, in ruins and temples, and in the old archives
 * (strongholds, mansions, ancient cities...). Each group has its loot tables and its own chances. Plain Java: the game's loot
 * modifier (ResearchLootModifier) asks it with the table's name and two random numbers.
 */
public final class ResearchLoot {
    private ResearchLoot() {}

    public enum Group { VILLAGE, RUINS, ARCHIVES }

    /**
     * One group.
     * @param tables loot table names; one ending in "*" covers every table that starts with what comes before it
     * @param blankChance percent chance a chest has a Blank Formula
     * @param blueprintChance percent chance it has a Formula Blueprint
     */
    public record GroupRules(List<String> tables, int blankChance, int blueprintChance) {}

    public record Rules(Map<Group, GroupRules> groups) {
        public static final Rules DEFAULT = new Rules(defaults());

        public GroupRules get(Group g) {
            return groups.get(g);
        }
    }

    public static final List<String> VILLAGE_TABLES = List.of("minecraft:chests/village/*");
    public static final List<String> RUIN_TABLES = List.of("minecraft:chests/desert_pyramid", "minecraft:chests/jungle_temple",
            "minecraft:chests/igloo_chest", "minecraft:chests/ruined_portal", "minecraft:chests/shipwreck_*", "minecraft:chests/buried_treasure",
            "minecraft:chests/underwater_ruin_*", "minecraft:chests/pillager_outpost", "minecraft:chests/simple_dungeon",
            "minecraft:chests/abandoned_mineshaft");
    public static final List<String> ARCHIVE_TABLES = List.of("minecraft:chests/stronghold_*", "minecraft:chests/woodland_mansion",
            "minecraft:chests/ancient_city", "minecraft:chests/end_city_treasure", "minecraft:chests/trial_chambers/reward*");
    public static final int[] BLANK_CHANCE = {10, 15, 25}, BLUEPRINT_CHANCE = {2, 5, 12};

    private static Map<Group, GroupRules> defaults() {
        Map<Group, GroupRules> m = new EnumMap<>(Group.class);
        m.put(Group.VILLAGE, new GroupRules(VILLAGE_TABLES, BLANK_CHANCE[0], BLUEPRINT_CHANCE[0]));
        m.put(Group.RUINS, new GroupRules(RUIN_TABLES, BLANK_CHANCE[1], BLUEPRINT_CHANCE[1]));
        m.put(Group.ARCHIVES, new GroupRules(ARCHIVE_TABLES, BLANK_CHANCE[2], BLUEPRINT_CHANCE[2]));
        return Map.copyOf(m);
    }

    /** Whether a table name fits a pattern ("minecraft:chests/village/*" fits every village chest). */
    public static boolean matches(String pattern, String table) {
        if (pattern == null || table == null) return false;
        String p = pattern.trim();
        if (p.endsWith("*")) return table.startsWith(p.substring(0, p.length() - 1));
        return table.equals(p);
    }

    /** The group a loot table belongs to (the first that lists it), or null. */
    public static Group group(String table, Rules r) {
        for (Group g : Group.values()) {
            GroupRules gr = r.get(g);
            if (gr == null) continue;
            for (String p : gr.tables()) if (matches(p, table)) return g;
        }
        return null;
    }

    /** What a chest of this group gets: {@code a} and {@code b} are random numbers from 0 to 9999. */
    public static boolean[] roll(Group g, Rules r, int a, int b) {
        GroupRules gr = g == null ? null : r.get(g);
        if (gr == null) return new boolean[]{false, false};
        return new boolean[]{a < gr.blankChance() * 100, b < gr.blueprintChance() * 100};
    }
}
