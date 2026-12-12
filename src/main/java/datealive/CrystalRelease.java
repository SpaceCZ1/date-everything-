package datealive;

import java.util.ArrayList;
import java.util.List;

/**
 * The rules for giving up a Sephira crystal with a Purification Seal (plain Java). The player becomes human again. In
 * survival the crystal is lost for good (and the seal is used up); in creative the crystal comes back as an item.
 * Another crystal can be used afterwards, as for anyone who never had one.
 */
public final class CrystalRelease {
    private CrystalRelease() {}

    /** refusal: why not (null = go ahead); crystalsBack: spirit identities whose crystal is handed back (creative only). */
    public record Result(String refusal, List<String> crystalsBack) {
        public boolean ok() {
            return refusal == null;
        }
    }

    public static final String NOT_A_SPIRIT = "You don't carry a Sephira crystal. There is nothing to release.";
    public static final String SHIDO = "Your power comes from the spirits you sealed, not from a crystal.";
    public static final String TRANSFORMED = "Detransform first (quick wheel: Detransform), then use the seal.";

    /**
     * @param primary     the player's spirit ("none" if human); secondary: a Resonance spirit, or "none"
     * @param shido       the player seals spirits instead (his power isn't a crystal)
     */
    public static Result decide(String primary, String secondary, boolean shido, boolean transformed, boolean creative) {
        if (shido) return new Result(SHIDO, List.of());
        if (primary == null || primary.isEmpty() || primary.equals("none")) return new Result(NOT_A_SPIRIT, List.of());
        if (transformed) return new Result(TRANSFORMED, List.of());
        List<String> back = new ArrayList<>();
        if (creative) {
            back.add(primary);
            if (secondary != null && !secondary.isEmpty() && !secondary.equals("none") && !secondary.equals(primary)) back.add(secondary);
        }
        return new Result(null, List.copyOf(back));
    }

    /** The crystal item of a spirit: "datealive:crystal_zafkiel". */
    public static String crystalId(String identity) {
        return DateALiveMod.MODID + ":crystal_" + identity;
    }

    /** What the player is told afterwards. */
    public static String message(String primary, boolean creative) {
        String name = primary.isEmpty() ? primary : Character.toUpperCase(primary.charAt(0)) + primary.substring(1);
        return creative
                ? "§d" + name + "'s power leaves you. You are human again. (Creative: the crystal is back in your inventory.)"
                : "§d" + name + "'s power leaves you, and the crystal crumbles to dust. You are human again.";
    }
}
