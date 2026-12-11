package datealive;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What the CR-Unit Fabricator makes, on its 9x9 grid: each recipe's pattern, what it needs besides (add-ons around the
 * Fabricator, a blueprint in its blueprint slot), how long it takes and how much power. Plain Java (items are named by id), so
 * it can be tested; AstFabricatorBlockEntity runs it.
 *
 * Tier I (the Mk I CR-Unit, the laser rifle, the missile launcher, the laser blade) needs nothing but the Fabricator. Realizer
 * gear (the License, modules, Bandwidth Coils) needs a Realizer Calibrator add-on. Tier II needs a Precision Forge, tier III a
 * Precision Forge and a Mana Reactor. Tier II and III also need their blueprint, researched in a Formula Lab (config
 * freeBlueprints says which families don't; gamerule fabricatorBlueprints false: none do). Assembly Arms make it faster.
 */
public final class FabricatorRecipes {
    private FabricatorRecipes() {}

    /** The blocks that go around the Fabricator, on its platform. */
    public enum Addon {
        CALIBRATOR("Realizer Calibrator"), FORGE("Precision Forge"), REACTOR("Mana Reactor"), ARM("Assembly Arm");

        public final String title;

        Addon(String title) { this.title = title; }
    }

    /** Recipes come in families; one blueprint covers a family. */
    public enum Family {
        MK1_SUIT("mk1_suit", "Mk I CR-Unit", 1, null),
        BASIC_WEAPONS("basic_weapons", "Basic Weapons", 1, null),
        LICENSE("license", "Realizer License", 1, null),
        MODULES_1("modules_1", "Tier I Modules", 1, null),
        MK2_SUIT("mk2_suit", "Mk II CR-Unit", 2, null),
        MODULES_2("modules_2", "Tier II Modules", 2, null),
        SNIPER("sniper", "Sniper Rifle", 2, null),
        MK3_SUIT("mk3_suit", "Mk III CR-Unit", 3, "mk2_suit"),
        MODULES_3("modules_3", "Tier III Modules", 3, "modules_2"),
        BLASTER("blaster", "Heavy Blaster", 3, "sniper"),
        DEM_MK2("dem_mk2", "DEM Mk II", 2, null),
        DEM_MK3("dem_mk3", "DEM Mk III", 3, "dem_mk2");

        public final String id, title;
        public final int tier;
        /** Researching its blueprint needs this family's blueprint in the lab too (it comes back). Null: none. */
        public final String prerequisite;

        Family(String id, String title, int tier, String prerequisite) {
            this.id = id;
            this.title = title;
            this.tier = tier;
            this.prerequisite = prerequisite;
        }

        public static Family of(String id) {
            for (Family f : values()) if (f.id.equals(id)) return f;
            return null;
        }
    }

    /** The families that need no blueprint unless the config says otherwise. */
    public static final List<String> FREE = List.of("mk1_suit", "basic_weapons", "license", "modules_1");

    /** The Reiryoku Container: in a recipe it has to be full (and it's left in the grid, emptied, when the craft is done). */
    public static final String CONTAINER = "datealive:reiryoku_container";
    /** What the grid calls a container that isn't full enough (it matches nothing). */
    public static final String UNFILLED = "datealive:reiryoku_container_unfilled";

    /** What the pattern letters stand for. */
    public static final Map<Character, String> KEY = new LinkedHashMap<>();

    static {
        KEY.put('S', "datealive:steel_block");
        KEY.put('i', "datealive:steel_ingot");
        KEY.put('c', "datealive:realizer_circuit");
        KEY.put('o', "datealive:spirit_ore");
        KEY.put('G', "minecraft:gold_block");
        KEY.put('D', "minecraft:diamond_block");
        KEY.put('R', "minecraft:redstone_block");
        KEY.put('T', "minecraft:tnt");
        KEY.put('g', "minecraft:glass");
        KEY.put('d', "minecraft:diamond");
        KEY.put('n', "minecraft:netherite_ingot");
        KEY.put('q', "minecraft:quartz");
        KEY.put('r', "minecraft:redstone");
        KEY.put('p', "minecraft:phantom_membrane");
        KEY.put('O', "minecraft:obsidian");
        KEY.put('b', "minecraft:blaze_rod");
        KEY.put('e', "minecraft:ender_eye");
        KEY.put('C', CONTAINER);                                   // a Reiryoku Container, full (config [reiryoku] suitReiryokuPerContainer)
    }

    /**
     * @param id its name in code; result the item it makes (an id)
     * @param small quick to make (modules, coils, the License, the blade): half the usual time
     */
    public record Recipe(String id, String title, Family family, Set<Addon> addons, String[] pattern, String result, boolean small) {
        public int tier() { return family.tier; }

        /** How many items of each kind the pattern takes, by id. */
        public Map<String, Integer> totals() {
            Map<String, Integer> out = new LinkedHashMap<>();
            for (String row : pattern) for (char c : row.toCharArray()) if (c != '.') out.merge(KEY.get(c), 1, Integer::sum);
            return out;
        }

        /** The item a grid slot (0..80) needs, or null for an empty one. */
        public String at(int slot) {
            char c = pattern[slot / 9].charAt(slot % 9);
            return c == '.' ? null : KEY.get(c);
        }
    }

    public static final List<Recipe> ALL = new ArrayList<>();

    private static void add(String id, String title, Family f, Set<Addon> addons, String result, boolean small, String... rows) {
        ALL.add(new Recipe(id, title, f, addons, rows, result, small));
    }

    private static final Set<Addon> NONE = java.util.Collections.unmodifiableSet(EnumSet.noneOf(Addon.class)),
            CAL = java.util.Collections.unmodifiableSet(EnumSet.of(Addon.CALIBRATOR)),
            T2 = java.util.Collections.unmodifiableSet(EnumSet.of(Addon.FORGE)),
            T2CAL = java.util.Collections.unmodifiableSet(EnumSet.of(Addon.FORGE, Addon.CALIBRATOR)),
            T3 = java.util.Collections.unmodifiableSet(EnumSet.of(Addon.FORGE, Addon.REACTOR)),
            T3CAL = java.util.Collections.unmodifiableSet(EnumSet.of(Addon.FORGE, Addon.REACTOR, Addon.CALIBRATOR));

    /** A module: its kind's material (x) in a frame of circuits; tiers add diamonds, then netherite and spirit ore. */
    private static String[] module(int tier, char x) {
        String[] p = switch (tier) {
            case 1 -> new String[]{".........", ".........", "..iiiii..", "..icXci..", "..iXcXi..", "..iiiii..", ".........", ".........", "........."};
            case 2 -> new String[]{".........", "...iii...", "..icXci..", "..iXdXi..", "..icXci..", "...iii...", ".........", ".........", "........."};
            default -> new String[]{".........", "..iiiii..", ".icXnXci.", ".iXcocXi.", ".icXnXci.", "..iiiii..", ".........", ".........", "........."};
        };
        for (int i = 0; i < p.length; i++) p[i] = p[i].replace('X', x);
        return p;
    }

    static {
        // ---- tier I: the Fabricator alone
        add("cr_unit_helmet", "Mk I Headgear", Family.MK1_SUIT, NONE, "datealive:cr_unit_helmet", false,
                ".........", "...SSS...", "..SiiiS..", "..SgRgS..", "..S...S..", ".........", ".........", ".........", ".........");
        add("cr_unit_chestplate", "Mk I Wiring Suit", Family.MK1_SUIT, NONE, "datealive:cr_unit_chestplate", false,
                "....R....", "...SSS...", "..S.g.S..", ".SS...SS.", "R.S.S.S.R", ".SS...SS.", "..SSSSS..", "...SSS...", "....R....");
        add("cr_unit_leggings", "Mk I Leg Guards", Family.MK1_SUIT, NONE, "datealive:cr_unit_leggings", false,
                ".........", "..SSSSS..", "..SiRiS..", "..Si.iS..", "..S...S..", "..S...S..", "..i...i..", ".........", ".........");
        add("cr_unit_boots", "Mk I Thruster Boots", Family.MK1_SUIT, NONE, "datealive:cr_unit_boots", false,
                ".........", ".........", ".........", "..S...S..", "..S...S..", ".SS...SS.", ".SR...RS.", ".ii...ii.", ".........");
        add("laser_rifle", "Laser Rifle", Family.BASIC_WEAPONS, NONE, "datealive:ast_laser_rifle", false,
                ".........", ".........", ".........", "..iiiii..", ".RSGGGS..", "..iiiii..", ".........", ".........", ".........");
        add("missile_launcher", "Missile Launcher", Family.BASIC_WEAPONS, NONE, "datealive:ast_missile_launcher", false,
                ".........", "..S...S..", "..SSSSS..", ".SSTTTS..", ".SSTDTS..", ".SSTTTS..", "..SSSSS..", "..S...S..", ".........");
        add("laser_blade", "Laser Blade", Family.BASIC_WEAPONS, NONE, "datealive:laser_blade", true,
                "....g....", "....g....", "....g....", "....g....", "...iRi...", "...SGS...", "....i....", "....i....", ".........");
        // ---- Realizer gear: a Realizer Calibrator
        add("realizer_license", "Realizer License", Family.LICENSE, CAL, "datealive:realizer_license", true,
                ".........", ".........", "..iiiii..", "..icGci..", "..iqdqi..", "..iiiii..", ".........", ".........", ".........");
        add("bandwidth_coil", "Bandwidth Coil", Family.MODULES_1, CAL, "datealive:bandwidth_coil", true,
                ".........", ".........", "...rrr...", "..rcicr..", "..rcicr..", "...rrr...", ".........", ".........", ".........");
        char[] mats = {'p', 'O', 'b', 'e'};
        Family[] moduleFamilies = {Family.MODULES_1, Family.MODULES_2, Family.MODULES_3};
        List<Set<Addon>> moduleAddons = List.of(CAL, T2CAL, T3CAL);
        for (int tier = 1; tier <= 3; tier++) {
            for (Wizards.Kind k : Wizards.Kind.values()) {
                String id = "module_" + k.id + "_" + tier;
                add(id, k.title + " " + Wizards.roman(tier), moduleFamilies[tier - 1], moduleAddons.get(tier - 1), "datealive:" + id, true,
                        module(tier, mats[k.ordinal()]));
            }
            if (tier == 1) {
                // ---- tier II: a Precision Forge and blueprints
                add("cr_unit_mk2_helmet", "Mk II Headgear", Family.MK2_SUIT, T2, "datealive:cr_unit_mk2_helmet", false,
                        ".........", "...SSS...", "..ScdcS..", "..SgRgS..", "..S.C.S..", "..i...i..", ".........", ".........", ".........");
                add("cr_unit_mk2_chestplate", "Mk II Wiring Suit", Family.MK2_SUIT, T2, "datealive:cr_unit_mk2_chestplate", false,
                        "....R....", "...SSS...", "..SCgCS..", ".SScdcSS.", "R.S.D.S.R", ".SScdcSS.", "..SSSSS..", "...SSS...", "....R....");
                add("cr_unit_mk2_leggings", "Mk II Leg Guards", Family.MK2_SUIT, T2, "datealive:cr_unit_mk2_leggings", false,
                        ".........", "..SSSSS..", "..ScRcS..", "..SdCdS..", "..S...S..", "..S...S..", "..i...i..", ".........", ".........");
                add("cr_unit_mk2_boots", "Mk II Thruster Boots", Family.MK2_SUIT, T2, "datealive:cr_unit_mk2_boots", false,
                        ".........", ".........", ".........", "..S...S..", "..c...c..", ".SS.C.SS.", ".SR...RS.", ".dp...pd.", ".........");
                // ---- DEM Industries' own line: darker plating, more Reiryoku
                add("dem_mk2_helmet", "DEM II Headgear", Family.DEM_MK2, T2, "datealive:dem_mk2_helmet", false,
                        ".........", "...OOO...", "..OcCcO..", "..OgRgO..", "..O.C.O..", "..i...i..", ".........", ".........", ".........");
                add("dem_mk2_chestplate", "DEM II Wiring Suit", Family.DEM_MK2, T2, "datealive:dem_mk2_chestplate", false,
                        "....R....", "...OSO...", "..OCgCO..", ".OScdcSO.", "R.O.D.O.R", ".OScdcSO.", "..OSCSO..", "...OOO...", "....R....");
                add("dem_mk2_leggings", "DEM II Leg Guards", Family.DEM_MK2, T2, "datealive:dem_mk2_leggings", false,
                        ".........", "..OOOOO..", "..OcRcO..", "..OdCdO..", "..O.C.O..", "..O...O..", "..i...i..", ".........", ".........");
                add("dem_mk2_boots", "DEM II Thruster Boots", Family.DEM_MK2, T2, "datealive:dem_mk2_boots", false,
                        ".........", ".........", ".........", "..O...O..", "..c...c..", ".OO.C.OO.", ".OR.C.RO.", ".dp...pd.", ".........");
                add("sniper_rifle", "Sniper Rifle", Family.SNIPER, T2, "datealive:cr_sniper_rifle", false,
                        ".........", ".........", "....e....", "iiiiiiiii", ".RSGcGSd.", "..i.i....", ".........", ".........", ".........");
            }
            if (tier == 2) {
                // ---- tier III: a Precision Forge, a Mana Reactor and blueprints
                add("cr_unit_mk3_helmet", "Mk III Headgear", Family.MK3_SUIT, T3, "datealive:cr_unit_mk3_helmet", false,
                        ".........", "...SnS...", "..ScocS..", "..SgDgS..", "..SC.CS..", "..n...n..", ".........", ".........", ".........");
                add("cr_unit_mk3_chestplate", "Mk III Wiring Suit", Family.MK3_SUIT, T3, "datealive:cr_unit_mk3_chestplate", false,
                        "....D....", "...SnS...", "..SCgCS..", ".SScocSS.", "D.S.D.S.D", ".SScncSS.", "..SSnSS..", "...SCS...", "....D....");
                add("cr_unit_mk3_leggings", "Mk III Leg Guards", Family.MK3_SUIT, T3, "datealive:cr_unit_mk3_leggings", false,
                        ".........", "..SSnSS..", "..ScocS..", "..SdCdS..", "..S.C.S..", "..n...n..", "..i...i..", ".........", ".........");
                add("cr_unit_mk3_boots", "Mk III Thruster Boots", Family.MK3_SUIT, T3, "datealive:cr_unit_mk3_boots", false,
                        ".........", ".........", ".........", "..SC.CS..", "..c...c..", ".SS...SS.", ".Sn...nS.", ".dp...pd.", "..o...o..");
                add("dem_mk3_helmet", "DEM III Headgear", Family.DEM_MK3, T3, "datealive:dem_mk3_helmet", false,
                        ".........", "...OnO...", "..OcCcO..", "..OgDgO..", "..OC.CO..", "..n...n..", ".........", ".........", ".........");
                add("dem_mk3_chestplate", "DEM III Wiring Suit", Family.DEM_MK3, T3, "datealive:dem_mk3_chestplate", false,
                        "....D....", "...OnO...", "..OCgCO..", ".OScocSO.", "D.O.D.O.D", ".OScncSO.", "..OCnCO..", "...OOO...", "....D....");
                add("dem_mk3_leggings", "DEM III Leg Guards", Family.DEM_MK3, T3, "datealive:dem_mk3_leggings", false,
                        ".........", "..OOnOO..", "..OcocO..", "..OdCdO..", "..OC.CO..", "..n...n..", "..i...i..", ".........", ".........");
                add("dem_mk3_boots", "DEM III Thruster Boots", Family.DEM_MK3, T3, "datealive:dem_mk3_boots", false,
                        ".........", ".........", ".........", "..O...O..", "..cC.Cc..", ".OO.C.OO.", ".On...nO.", ".dp...pd.", "..o...o..");
                add("heavy_blaster", "Heavy Blaster", Family.BLASTER, T3, "datealive:cr_heavy_blaster", false,
                        ".........", "..SSSSS..", ".SDcncDS.", "SSRoooRSS", ".SDcncDS.", "..SSSSS..", "...i.i...", ".........", ".........");
            }
        }
    }

    /** The recipe at this place in ALL, wrapping round; null if there are none. */
    public static Recipe get(int index) {
        if (ALL.isEmpty()) return null;
        return ALL.get(Math.floorMod(index, ALL.size()));
    }

    public static int indexOf(String id) {
        for (int i = 0; i < ALL.size(); i++) if (ALL.get(i).id().equals(id)) return i;
        return -1;
    }

    /** The first recipe of the family after (dir 1) or before (dir -1) the one at {@code index}'s. */
    public static int nextFamily(int index, int dir) {
        int n = ALL.size();
        if (n == 0) return 0;
        int i = Math.floorMod(index, n);
        Family from = ALL.get(i).family();
        for (int step = 1; step <= n; step++) {
            int j = Math.floorMod(i + dir * step, n);
            if (ALL.get(j).family() != from) {
                if (dir < 0) {                                         // to the start of that family
                    Family f = ALL.get(j).family();
                    while (ALL.get(Math.floorMod(j - 1, n)).family() == f && Math.floorMod(j - 1, n) != i) j = Math.floorMod(j - 1, n);
                }
                return j;
            }
        }
        return i;
    }

    // =================================================================================================================
    // THE RULES (config [fabricator])
    // =================================================================================================================

    /**
     * @param energyCapacity power the Fabricator stores; maxInput the most it takes in a tick
     * @param craftSeconds how long a craft takes, by tier (the small ones half that)
     * @param fePerTick power a craft uses each tick it runs, by tier (it waits, not fails, when there's too little)
     * @param armPercent time each Assembly Arm takes off, in percent; maxArms how many count
     * @param free the families that need no blueprint
     * @param blueprintUses crafts a Fabricator Blueprint lasts (0: forever)
     * @param blueprints gamerule fabricatorBlueprints (false: no recipe needs one)
     */
    public record Rules(int energyCapacity, int maxInput, int[] craftSeconds, int[] fePerTick, int armPercent, int maxArms, List<String> free,
                        int blueprintUses, boolean blueprints) {
        public static final Rules DEFAULT = new Rules(200_000, 2_000, new int[]{60, 80, 120}, new int[]{50, 120, 250}, 25, 2, FREE, 0, true);

        public Rules withBlueprints(boolean on) {
            return new Rules(energyCapacity, maxInput, craftSeconds, fePerTick, armPercent, maxArms, free, blueprintUses, on);
        }

        /** Whether this family's recipes need their blueprint in the Fabricator. */
        public boolean needsBlueprint(Family f) {
            return blueprints && !free.contains(f.id);
        }
    }

    /** Ticks a craft takes with this many arms (at least 20). */
    public static int ticks(Recipe r, int arms, Rules rules) {
        int base = rules.craftSeconds()[r.tier() - 1] * 20;
        if (r.small()) base /= 2;
        int off = Math.max(0, Math.min(arms, rules.maxArms())) * rules.armPercent();
        return Math.max(20, base * Math.max(10, 100 - off) / 100);
    }

    /** Power a tick, so the craft uses the same power in all however many arms make it faster. */
    public static int fePerTick(Recipe r, int arms, Rules rules) {
        int base = rules.craftSeconds()[r.tier() - 1] * 20;
        if (r.small()) base /= 2;
        long total = (long) rules.fePerTick()[r.tier() - 1] * Math.max(20, base);
        return (int) Math.max(0, (total + ticks(r, arms, rules) - 1) / ticks(r, arms, rules));
    }

    // =================================================================================================================
    // THE GRID
    // =================================================================================================================

    /** The grid slots (0..80) that are wrong for this recipe: the wrong item, a missing one, or something in a slot that should be empty. */
    public static List<Integer> wrong(Recipe r, List<String> grid) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < 81; i++) {
            String want = r.at(i), have = i < grid.size() ? grid.get(i) : null;
            if (want == null ? have != null : !want.equals(have)) out.add(i);
        }
        return out;
    }

    public static boolean matches(Recipe r, List<String> grid) {
        return wrong(r, grid).isEmpty();
    }

    /**
     * Filling the grid from a player's inventory: for each empty slot the recipe needs, the inventory slot to take one from (in
     * slot order), or -1 when there's none left. Slots already filled (rightly or not) are left alone.
     * @param inventory the player's inventory slots, by item id (null for empty) and count
     */
    public static int[] fill(Recipe r, List<String> grid, List<String> inventory, List<Integer> counts) {
        int[] left = new int[inventory.size()];
        for (int i = 0; i < left.length; i++) left[i] = inventory.get(i) == null ? 0 : counts.get(i);
        int[] from = new int[81];
        for (int slot = 0; slot < 81; slot++) {
            from[slot] = -1;
            String want = r.at(slot);
            if (want == null || (slot < grid.size() && grid.get(slot) != null)) continue;
            for (int i = 0; i < left.length; i++) {
                if (left[i] > 0 && want.equals(inventory.get(i))) {
                    left[i]--;
                    from[slot] = i;
                    break;
                }
            }
        }
        return from;
    }

    // =================================================================================================================
    // WHAT THE SCREEN SAYS
    // =================================================================================================================

    public enum Status {
        READY, BUSY, NOT_BUILT, NEEDS_ADDON, NEEDS_BLUEPRINT, EMPTY, WRONG_ITEMS, OUTPUT_FULL, NO_POWER, UNFILLED;

        public boolean ready() { return this == READY; }
    }

    /** The first thing in the way of crafting the selected recipe, in the order a player would fix them. */
    public static Status status(boolean busy, boolean built, boolean addons, boolean blueprint, boolean gridEmpty, boolean gridMatches,
                                boolean outputRoom, long energy, int fePerTick) {
        return status(busy, built, addons, blueprint, gridEmpty, gridMatches, false, outputRoom, energy, fePerTick);
    }

    /** ...where {@code unfilled}: the grid would match if its Reiryoku Containers were full enough. */
    public static Status status(boolean busy, boolean built, boolean addons, boolean blueprint, boolean gridEmpty, boolean gridMatches,
                                boolean unfilled, boolean outputRoom, long energy, int fePerTick) {
        if (busy) return Status.BUSY;
        if (!built) return Status.NOT_BUILT;
        if (!addons) return Status.NEEDS_ADDON;
        if (!blueprint) return Status.NEEDS_BLUEPRINT;
        if (gridEmpty) return Status.EMPTY;
        if (!gridMatches) return unfilled ? Status.UNFILLED : Status.WRONG_ITEMS;
        if (!outputRoom) return Status.OUTPUT_FULL;
        if (energy < fePerTick) return Status.NO_POWER;
        return Status.READY;
    }

    public static String text(Status s) {
        return switch (s) {
            case READY -> "Ready to craft";
            case BUSY -> "Crafting...";
            case NOT_BUILT -> "The platform isn't built";
            case NEEDS_ADDON -> "An add-on is missing";
            case NEEDS_BLUEPRINT -> "Put in its blueprint";
            case EMPTY -> "Fill the grid (or press Fill)";
            case WRONG_ITEMS -> "The grid doesn't match";
            case UNFILLED -> "Its Reiryoku Containers aren't full";
            case OUTPUT_FULL -> "Empty the output slot first";
            case NO_POWER -> "Not enough power";
        };
    }

    /** The add-ons a recipe needs that aren't there. */
    public static List<Addon> missing(Recipe r, Set<Addon> present) {
        List<Addon> out = new ArrayList<>();
        for (Addon a : r.addons()) if (!present.contains(a)) out.add(a);
        return out;
    }
}
