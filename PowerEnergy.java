package datealive;

import net.neoforged.neoforge.energy.EnergyStorage;

/**
 * A power block's FE: what it takes in a tick from others (0: nothing, a generator), what it gives out a tick to others that
 * draw (0: nothing, a machine), and a way to add what it makes and use what it needs past those limits. It tells its block
 * entity whenever it changes, so the change is saved.
 */
public class PowerEnergy extends EnergyStorage {
    private final Runnable changed;

    public PowerEnergy(int capacity, int maxInput, int maxOutput, Runnable changed) {
        super(Math.max(0, capacity), Math.max(0, maxInput), Math.max(0, maxOutput));
        this.changed = changed;
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        int got = super.receiveEnergy(toReceive, simulate);
        if (got > 0 && !simulate) changed.run();
        return got;
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        int got = super.extractEnergy(toExtract, simulate);
        if (got > 0 && !simulate) changed.run();
        return got;
    }

    /** Adds what it made (up to its room); returns what fit. */
    public int add(int amount) {
        int got = Math.max(0, Math.min(amount, this.capacity - this.energy));
        this.energy += got;
        if (got > 0) changed.run();
        return got;
    }

    /** Uses up to {@code amount}; returns what it took. */
    public int use(int amount) {
        int got = Math.max(0, Math.min(this.energy, amount));
        this.energy -= got;
        if (got > 0) changed.run();
        return got;
    }

    public void set(int value) {
        this.energy = Math.max(0, Math.min(this.capacity, value));
    }

    public int room() {
        return Math.max(0, this.capacity - this.energy);
    }
}
