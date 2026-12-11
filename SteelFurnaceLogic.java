package datealive;

/**
 * What the Steel Blast Furnace does each tick. Plain Java, so it can be tested on its own; the block entity moves the
 * items when this says so.
 *
 * One iron ingot and one piece of coal (or charcoal) become one steel ingot. The furnace burns fuel like a normal
 * furnace: a fuel item lights it for its burn time, and it only takes new fuel when it has something to make.
 */
public final class SteelFurnaceLogic {
    /** Ticks to make one steel ingot (15 seconds). */
    public static final int COOK_TICKS = 300;

    private int progress;
    private int burn;
    private int maxBurn;

    /** What has to happen to the items after a tick. */
    public record Step(boolean takeFuel, boolean craft) {
        public static final Step NOTHING = new Step(false, false);
    }

    /**
     * @param formed     the brick structure is complete
     * @param canCraft   there is iron and coal to use, and room in the output
     * @param nextFuel   burn time of the item in the fuel slot (0 if none)
     */
    public Step tick(boolean formed, boolean canCraft, int nextFuel) {
        if (burn > 0) burn--;
        boolean work = formed && canCraft;
        boolean takeFuel = false;
        if (burn == 0 && work && nextFuel > 0) {
            burn = nextFuel;
            maxBurn = nextFuel;
            takeFuel = true;
        }
        boolean craft = false;
        if (work && burn > 0) {
            if (++progress >= COOK_TICKS) {
                progress = 0;
                craft = true;
            }
        } else if (!work) {
            progress = 0;
        } else {
            progress = Math.max(0, progress - 2);            // out of fuel: it cools down slowly
        }
        return takeFuel || craft ? new Step(takeFuel, craft) : Step.NOTHING;
    }

    public boolean lit() { return burn > 0; }
    public int progress() { return progress; }
    public int burn() { return burn; }
    public int maxBurn() { return maxBurn; }

    public void load(int progress, int burn, int maxBurn) {
        this.progress = Math.max(0, Math.min(COOK_TICKS - 1, progress));
        this.burn = Math.max(0, burn);
        this.maxBurn = Math.max(this.burn, maxBurn);
    }
}
