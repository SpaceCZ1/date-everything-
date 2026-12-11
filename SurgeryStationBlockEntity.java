package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Neural Surgery Station: a body diagram with eight slots, one for each part of the body. Put an implant in its slot to
 * have it installed; click one of yours (shown faded in its empty slot) to have it taken out. Operate: it takes a few seconds
 * (stay close) and FE for each change. What's taken out comes back in its slot. Runs on FE like the other machines.
 */
public class SurgeryStationBlockEntity extends PowerBlockEntity {
    static final int DONE_TICKS = 60;

    private int marks;                     // slots marked to empty, for the patient
    private UUID patient;
    private int ticksLeft = -1;            // operating while 0 or more
    private long doneAt = -1000;

    public SurgeryStationBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.SURGERY_STATION_BE.get(), pos, state, rules().capacity(), rules().maxInput(), 0, Implants.Slot.values().length);
    }

    static Implants.StationRules rules() {
        return DateALiveConfig.implantRules().station();
    }

    // ================================================================================================================ the window
    @Override
    public Kind kind() {
        return Kind.SURGERY;
    }

    @Override
    public List<SlotSpec> slots() {
        List<SlotSpec> out = new java.util.ArrayList<>();
        for (Implants.Slot s : Implants.Slot.values()) {
            int[] at = Implants.Station.at(s);
            out.add(new SlotSpec(s.ordinal(), at[0], at[1], false));
        }
        return out;
    }

    @Override
    public boolean mayInsert(int slot, ItemStack stack) {
        Implants.Implant i = ImplantItem.of(stack);
        return i != null && i.slot.ordinal() == slot;
    }

    public int marks() {
        return marks;
    }

    public boolean operating() {
        return ticksLeft >= 0;
    }

    /** What's staged in its slots (null where empty or not an implant for that slot). */
    Implants.Implant[] staged() {
        Implants.Implant[] out = new Implants.Implant[Implants.Slot.values().length];
        for (Implants.Slot s : Implants.Slot.values()) {
            Implants.Implant i = ImplantItem.of(inventory.getStackInSlot(s.ordinal()));
            out[s.ordinal()] = i != null && i.slot == s ? i : null;
        }
        return out;
    }

    /** The surgery it would do on her. */
    public Implants.Plan plan(ServerPlayer p) {
        return Implants.plan(NeuralService.installed(p), staged(), p.getUUID().equals(patient) ? marks : 0, rules());
    }

    /** 0-7: mark (or unmark) one of her implants to take out; 8: Operate. */
    @Override
    public boolean button(ServerPlayer player, int id) {
        if (operating()) return false;
        if (id >= 0 && id < Implants.Slot.values().length) {
            if (!player.getUUID().equals(patient)) {
                patient = player.getUUID();
                marks = 0;
            }
            Implants.Slot s = Implants.Slot.values()[id];
            if (NeuralService.installed(player).get(s) == null) return false;
            marks ^= 1 << id;
            setChanged();
            return true;
        }
        if (id == Implants.Station.OPERATE) {
            start(player);
            return true;
        }
        return false;
    }

    /** Operate: checks her and the station, then starts (or, with surgerySeconds 0, does it at once). */
    public String start(ServerPlayer p) {
        if (!p.getUUID().equals(patient)) {
            patient = p.getUUID();
            marks = 0;
        }
        Implants.Plan plan = plan(p);
        String no = Implants.refusal(NeuralService.implantsOn(p.level()), NeuralService.eligible(p), plan, energy.getEnergyStored(), rules());
        if (no != null) {
            p.displayClientMessage(Component.literal("§c" + no + "."), true);
            return no;
        }
        ticksLeft = Math.max(0, rules().surgerySeconds()) * 20;
        p.displayClientMessage(Component.literal("§bSurgery: " + plan.changes() + (plan.changes() == 1 ? " change" : " changes") + ". §7Hold still."), true);
        this.level.playSound(null, this.worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.6F);
        if (ticksLeft == 0) finish();
        setChanged();
        return null;
    }

    ServerPlayer patientPlayer() {
        if (patient == null || !(this.level instanceof ServerLevel sl) || sl.getServer() == null) return null;
        return sl.getServer().getPlayerList().getPlayer(patient);
    }

    boolean near(ServerPlayer p) {
        double r = rules().reach() + 0.5;
        return p.level() == this.level && p.isAlive() && p.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= r * r;
    }

    @Override
    protected void tick() {
        if (!operating()) return;
        ServerPlayer p = patientPlayer();
        if (p == null || !near(p)) {
            ticksLeft = -1;
            if (p != null) p.displayClientMessage(Component.literal("§cSurgery stopped: you moved away from the station."), true);
            setChanged();
            return;
        }
        if (ticksLeft % 10 == 0 && this.level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.0, p.getZ(), 4, 0.25, 0.4, 0.25, 0.05);
        }
        if (--ticksLeft <= 0) finish();
    }

    /** Done: the plan as it stands now (power permitting); what came out goes back in its slot. */
    void finish() {
        ticksLeft = -1;
        ServerPlayer p = patientPlayer();
        if (p == null) return;
        Implants.Plan plan = plan(p);
        String no = Implants.refusal(NeuralService.implantsOn(p.level()), NeuralService.eligible(p), plan, energy.getEnergyStored(), rules());
        if (no != null) {
            p.displayClientMessage(Component.literal("§c" + no + "."), true);
            return;
        }
        energy.use(plan.fe());
        for (Implants.Slot s : plan.install().keySet()) inventory.setStackInSlot(s.ordinal(), ItemStack.EMPTY);
        ItemStack[] out = NeuralService.operate(p, plan);
        for (int i = 0; i < out.length; i++) {
            if (out[i].isEmpty()) continue;
            if (inventory.getStackInSlot(i).isEmpty()) inventory.setStackInSlot(i, out[i]);
            else if (!p.getInventory().add(out[i])) p.drop(out[i], false);
        }
        marks = 0;
        doneAt = this.level.getGameTime();
        Map<Implants.Slot, Implants.Implant> now = NeuralService.installed(p);
        p.displayClientMessage(Component.literal("§aSurgery done. §7Load " + Implants.load(now, DateALiveConfig.implantRules()) + " of "
                + NeuralService.tolerance(p) + "."), true);
        this.level.playSound(null, this.worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 1.2F);
        setChanged();
    }

    @Override
    protected int status() {
        if (operating()) return Implants.Station.Status.OPERATING.ordinal();
        if (this.level != null && this.level.getGameTime() - doneAt < DONE_TICKS) return Implants.Station.Status.DONE.ordinal();
        int changes = changes();
        if (changes == 0) return Implants.Station.Status.IDLE.ordinal();
        return energy.getEnergyStored() >= changes * Math.max(0, rules().fePerImplant()) ? Implants.Station.Status.READY.ordinal() : Implants.Station.Status.NO_POWER.ordinal();
    }

    /** What's staged or marked (what the window counts; the surgery itself leaves out implants she already has). */
    int changes() {
        int n = Integer.bitCount(marks);
        for (Implants.Implant i : staged()) if (i != null) n++;
        return n;
    }

    /** 6 the marks, 7 seconds left, 8 changes, 9-10 their FE. */
    @Override
    protected int extra(int index) {
        long fe = (long) changes() * Math.max(0, rules().fePerImplant());
        return switch (index) {
            case 6 -> marks;
            case 7 -> operating() ? (ticksLeft + 19) / 20 : 0;
            case 8 -> changes();
            case 9 -> lo(fe);
            case 10 -> hi(fe);
            default -> 0;
        };
    }

    /** For tests: finish now. */
    void hurry() {
        if (operating()) ticksLeft = 1;
    }
}
