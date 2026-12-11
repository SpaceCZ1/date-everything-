package datealive;

/**
 * When Camael's halberd is a cannon ({@link CamaelCannon}): it unfolds as Megiddo is cast, fires once it has, stays a cannon a
 * moment, then folds back. Plain Java (no Minecraft), so it can be tested.
 */
public final class CannonForm {
    private CannonForm() {}

    /** Unfolding (ticks; Megiddo fires as it's done), staying a cannon, folding back. */
    public static final int UNFOLD = 6, HOLD = 20, FOLD = 6;

    /** The halberd's form {@code since} ticks after casting: 0 the halberd, 0.5 halfway (unfolding or folding), 1 the cannon. */
    public static float form(double since) {
        if (!(since >= 0) || since >= UNFOLD + HOLD + FOLD) return 0;
        if (since < UNFOLD / 2.0) return 0.5F;
        if (since < UNFOLD + HOLD) return 1;
        return since < UNFOLD + HOLD + FOLD / 2.0 ? 1 : 0.5F;
    }
}
