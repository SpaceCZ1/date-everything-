package datealive;

/**
 * A block a Reiryoku Conduit joins: something that gives Reiryoku to a conduit network (a Fissure Extractor, straight from its
 * fissure; a placed Reiryoku Container) or draws from one (a turret).
 */
public interface ReiryokuNode {
    /** Gives up to {@code max} Reiryoku to the network (with {@code simulate}, only says how much it would); returns it. */
    default int giveReiryoku(int max, boolean simulate) {
        return 0;
    }

    /** Whether the network draws from it before the others (stores before sources that cost power). */
    default boolean isStore() {
        return false;
    }
}
