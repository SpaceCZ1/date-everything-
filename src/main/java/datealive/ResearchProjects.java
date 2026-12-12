package datealive;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a Formula Lab can research (plain Java): the Spirit Formula, as before (a Blank Formula and a Formula Blueprint), and
 * the Fabricator Blueprints the CR-Unit Fabricator needs for its tier II and III gear (a Blank Schematic; tier III also needs
 * the tier II blueprint it builds on, which comes back). The player picks one with the arrows in the lab's window.
 *
 * Each project has its materials (up to 4 kinds, as ResearchMaterials reads them), its power and its difficulty (a percent of
 * the world's researchDifficulty gamerule). From the config's [research.blueprints].
 */
public final class ResearchProjects {
    private ResearchProjects() {}

    public static final String FORMULA = "spirit_formula";
    public static final String BLANK_FORMULA = "datealive:blank_formula", BLANK_SCHEMATIC = "datealive:blank_schematic";

    /**
     * @param family the Fabricator family whose blueprint it makes (null: the Spirit Formula)
     * @param blank the item it writes on
     * @param prerequisite a Fabricator family whose blueprint must be in the lab too (null: none); for the Spirit Formula,
     *                     the Formula Blueprint is always needed
     */
    public record Project(String id, String title, FabricatorRecipes.Family family, String blank, String prerequisite, List<String> materials,
                          int energy, int difficulty) {
        public boolean formula() {
            return family == null;
        }

        /** What goes in the blueprint slot, for the screen ("" for nothing). */
        public String blueprintText() {
            if (formula()) return "a Formula Blueprint";
            FabricatorRecipes.Family f = prerequisite == null ? null : FabricatorRecipes.Family.of(prerequisite);
            return f == null ? "" : "the " + f.title + " blueprint";
        }
    }

    /**
     * @param materials by family id
     * @param energy power a blueprint research needs, by tier
     * @param difficulty percent of the world's difficulty, by tier
     */
    public record Rules(Map<String, List<String>> materials, int[] energy, int[] difficulty) {
        public static final Rules DEFAULT = new Rules(defaultMaterials(), new int[]{60_000, 100_000, 160_000}, new int[]{80, 110, 140});

        public List<String> materials(FabricatorRecipes.Family f) {
            List<String> m = materials.get(f.id);
            return m == null ? defaultMaterials().getOrDefault(f.id, List.of()) : m;
        }

        /** The most power any one of them needs. */
        public int maxEnergy() {
            int m = 0;
            for (int e : energy) m = Math.max(m, e);
            return m;
        }
    }

    static Map<String, List<String>> defaultMaterials() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("mk1_suit", List.of("8 datealive:steel_ingot", "2 minecraft:redstone"));
        m.put("basic_weapons", List.of("6 datealive:steel_ingot", "2 minecraft:gold_ingot"));
        m.put("license", List.of("4 datealive:steel_ingot", "1 minecraft:diamond"));
        m.put("modules_1", List.of("4 minecraft:redstone", "2 minecraft:gold_ingot", "2 datealive:steel_ingot"));
        m.put("mk2_suit", List.of("8 datealive:steel_ingot", "4 minecraft:diamond", "4 minecraft:redstone", "2 minecraft:gold_ingot"));
        m.put("modules_2", List.of("4 minecraft:diamond", "8 minecraft:redstone", "4 minecraft:quartz", "2 minecraft:ender_pearl"));
        m.put("sniper", List.of("8 datealive:steel_ingot", "2 minecraft:diamond", "1 minecraft:spyglass", "4 minecraft:redstone"));
        m.put("mk3_suit", List.of("2 minecraft:netherite_ingot", "4 minecraft:diamond", "2 datealive:spirit_ore", "8 datealive:steel_ingot"));
        m.put("modules_3", List.of("1 minecraft:netherite_ingot", "4 minecraft:diamond", "2 datealive:spirit_ore", "4 minecraft:amethyst_shard"));
        m.put("blaster", List.of("2 minecraft:netherite_ingot", "4 minecraft:diamond", "2 datealive:spirit_ore", "4 minecraft:tnt"));
        m.put("dem_mk2", List.of("8 datealive:steel_ingot", "4 minecraft:diamond", "4 minecraft:crying_obsidian", "2 minecraft:ender_eye"));
        m.put("dem_mk3", List.of("2 minecraft:netherite_ingot", "4 minecraft:diamond", "4 datealive:spirit_ore", "4 minecraft:crying_obsidian"));
        return m;
    }

    /**
     * What the lab can research: the Spirit Formula first, then a blueprint for each family that needs one (none when the
     * gamerule fabricatorBlueprints is off: no recipe needs a blueprint then).
     */
    public static List<Project> projects(FormulaResearch.Rules formula, Rules r, FabricatorRecipes.Rules fab) {
        List<Project> out = new ArrayList<>();
        out.add(new Project(FORMULA, "Spirit Formula", null, BLANK_FORMULA, null, formula.materials(), formula.energyCost(), 100));
        if (!fab.blueprints()) return out;
        for (FabricatorRecipes.Family f : FabricatorRecipes.Family.values()) {
            if (!fab.needsBlueprint(f)) continue;
            FabricatorRecipes.Family pre = f.prerequisite == null ? null : FabricatorRecipes.Family.of(f.prerequisite);
            String prerequisite = pre != null && fab.needsBlueprint(pre) ? pre.id : null;       // a free family has no blueprint to need
            out.add(new Project(f.id, f.title + " Blueprint", f, BLANK_SCHEMATIC, prerequisite, r.materials(f), r.energy()[f.tier - 1],
                    r.difficulty()[f.tier - 1]));
        }
        return out;
    }

    /** The minigame's difficulty for a project: its percent of the world's (from 25 to 300). */
    public static int difficulty(int world, Project p) {
        return Math.max(25, Math.min(300, (int) Math.round(world * p.difficulty() / 100.0)));
    }

    /** The project at this place, wrapping round. */
    public static Project at(List<Project> all, int index) {
        return all.isEmpty() ? null : all.get(Math.floorMod(index, all.size()));
    }
}
