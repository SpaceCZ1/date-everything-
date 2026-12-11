package datealive;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * The CR-Unit Fabricator's multiblock (plain Java): a 3x3 platform under it (iron blocks, redstone blocks in the corners) and
 * the eight spots around it on that platform, where add-ons go: a Realizer Calibrator, a Precision Forge, a Mana Reactor and
 * Assembly Arms. Each add-on counts once, the arms up to the config's maxArms.
 *
 *   on the platform      the platform
 *     A A A                R I R
 *     A F A                I I I
 *     A A A                R I R
 *   F the Fabricator, A any add-on (or nothing), I iron block, R redstone block
 */
public final class FabricatorShape {
    private FabricatorShape() {}

    /** What a spot holds, as far as the Fabricator cares. */
    public enum Found { IRON, REDSTONE, CALIBRATOR, FORGE, REACTOR, ARM, AIR, OTHER }

    /** A spot relative to the Fabricator. */
    public record Spot(int dx, int dy, int dz) {
        public boolean corner() { return dx != 0 && dz != 0; }
    }

    public static final List<Spot> PLATFORM, RING;

    static {
        List<Spot> p = new ArrayList<>(), r = new ArrayList<>();
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                p.add(new Spot(dx, -1, dz));
                if (dx != 0 || dz != 0) r.add(new Spot(dx, 0, dz));
            }
        }
        PLATFORM = List.copyOf(p);
        RING = List.copyOf(r);
    }

    /** What a platform spot needs. */
    public static Found need(Spot s) {
        return s.corner() ? Found.REDSTONE : Found.IRON;
    }

    /** The platform spots that don't hold what they need. */
    public static List<Spot> wrong(Function<Spot, Found> at) {
        List<Spot> out = new ArrayList<>();
        for (Spot s : PLATFORM) if (at.apply(s) != need(s)) out.add(s);
        return out;
    }

    /** "3 iron blocks and 1 redstone block missing in the platform under it". */
    public static String problem(List<Spot> wrong) {
        int iron = 0, red = 0;
        for (Spot s : wrong) {
            if (s.corner()) red++;
            else iron++;
        }
        List<String> parts = new ArrayList<>();
        if (iron > 0) parts.add(iron + (iron == 1 ? " iron block" : " iron blocks"));
        if (red > 0) parts.add(red + (red == 1 ? " redstone block" : " redstone blocks"));
        return parts.isEmpty() ? "" : String.join(" and ", parts) + " missing in the platform under it";
    }

    /** The add-ons around it. */
    public record Addons(Set<FabricatorRecipes.Addon> present, int arms) {
        public static final Addons NONE = new Addons(EnumSet.noneOf(FabricatorRecipes.Addon.class), 0);

        public boolean has(FabricatorRecipes.Addon a) {
            return present.contains(a);
        }

        /** As one number, for the screen: a bit for each kind, the arms above them. */
        public int bits() {
            int b = 0;
            for (FabricatorRecipes.Addon a : present) if (a != FabricatorRecipes.Addon.ARM) b |= 1 << a.ordinal();
            return b | (arms << 4);
        }

        public static Addons fromBits(int bits) {
            Set<FabricatorRecipes.Addon> s = EnumSet.noneOf(FabricatorRecipes.Addon.class);
            for (FabricatorRecipes.Addon a : FabricatorRecipes.Addon.values()) {
                if (a != FabricatorRecipes.Addon.ARM && (bits & (1 << a.ordinal())) != 0) s.add(a);
            }
            int arms = Math.max(0, bits >> 4);
            if (arms > 0) s.add(FabricatorRecipes.Addon.ARM);
            return new Addons(s, arms);
        }
    }

    /** The add-ons on the ring (arms counted up to maxArms). */
    public static Addons addons(Function<Spot, Found> at, int maxArms) {
        Set<FabricatorRecipes.Addon> s = EnumSet.noneOf(FabricatorRecipes.Addon.class);
        int arms = 0;
        for (Spot spot : RING) {
            switch (at.apply(spot)) {
                case CALIBRATOR -> s.add(FabricatorRecipes.Addon.CALIBRATOR);
                case FORGE -> s.add(FabricatorRecipes.Addon.FORGE);
                case REACTOR -> s.add(FabricatorRecipes.Addon.REACTOR);
                case ARM -> arms++;
                default -> { }
            }
        }
        arms = Math.max(0, Math.min(arms, maxArms));
        if (arms > 0) s.add(FabricatorRecipes.Addon.ARM);
        return new Addons(s, arms);
    }

    /** The relative spots a Fabricator could be at, seen from one of its add-ons (to light it up when it's connected). */
    public static List<int[]> fabricatorsNear() {
        List<int[]> out = new ArrayList<>();
        for (Spot s : RING) out.add(new int[]{-s.dx(), -s.dy(), -s.dz()});
        return out;
    }
}
