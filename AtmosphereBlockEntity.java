package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Atmosphere Generator (docs/32): melts ice into air and keeps a sealed room breathable in orbit. It fills the air out from
 * its six sides; walls, glass, shut doors, anything solid stops it (anything you could walk through, or an open door, lets the
 * air out). Open to space (or walls past its reach): it says it leaks, and where; a room bigger than it fills: too big. Ice keeps
 * it going (packed ice nine times as long, blue ice 81), and FE.
 */
public class AtmosphereBlockEntity extends PowerBlockEntity {
    public static final int ICE = 0;
    public static final int[][] AT = {{8, 20}};
    private long air;
    private OrbitLife.Room room;
    private OrbitLife.AirStatus status = OrbitLife.AirStatus.NO_ROOM;
    private boolean registered;

    public AtmosphereBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.ATMOSPHERE_BE.get(), pos, state, rules().capacity(), rules().maxInput(), 0, 1);
    }

    static OrbitLife.AtmosphereRules rules() {
        return DateALiveConfig.atmosphereRules();
    }

    @Override
    public Kind kind() {
        return Kind.ATMOSPHERE;
    }

    @Override
    public List<SlotSpec> slots() {
        return List.of(new SlotSpec(ICE, AT[0][0], AT[0][1], false));
    }

    /** 1 ice, 2 packed ice, 3 blue ice, 0 neither. */
    public static int iceLevel(ItemStack s) {
        return s.is(Items.BLUE_ICE) ? 3 : s.is(Items.PACKED_ICE) ? 2 : s.is(Items.ICE) ? 1 : 0;
    }

    @Override
    public boolean mayInsert(int slot, ItemStack stack) {
        return slot == ICE && iceLevel(stack) > 0;
    }

    public OrbitLife.Room room() { return room; }
    public OrbitLife.AirStatus airStatus() { return status; }
    public long air() { return air; }

    boolean needed() {
        return this.level != null && MoonService.airless(this.level);       // orbit, and the Moon (docs/36)
    }

    /** Fills the room again from its sides. */
    public void scan() {
        BlockPos o = this.worldPosition;
        room = OrbitLife.room((x, y, z) -> {
            BlockPos at = o.offset(x, y, z);
            BlockState s = this.level.getBlockState(at);
            return s.isAir() || s.getCollisionShape(this.level, at).isEmpty() || openDoor(s);
        }, rules());
    }

    /** An open door, trapdoor or gate lets the air out (shut, it's a wall). */
    static boolean openDoor(BlockState s) {
        Block b = s.getBlock();
        return (b instanceof DoorBlock || b instanceof TrapDoorBlock || b instanceof FenceGateBlock) && s.hasProperty(BlockStateProperties.OPEN) && s.getValue(BlockStateProperties.OPEN);
    }

    @Override
    protected void tick() {
        OrbitLife.AtmosphereRules r = rules();
        boolean needed = needed();
        if (room == null || this.level.getGameTime() % 40 == 0) scan();
        ItemStack ice = inventory.getStackInSlot(ICE);
        status = OrbitLife.airStatus(needed, room, air, iceLevel(ice) > 0, energy.getEnergyStored(), r);
        // draw in ice while the air left is under a minute's worth
        if (needed && room != null && room.sealed() && air < (long) room.volume() * 60 && iceLevel(ice) > 0) {
            air += OrbitLife.iceWorth(iceLevel(ice), r);
            ice.shrink(1);
            inventory.setStackInSlot(ICE, ice);
            status = OrbitLife.airStatus(needed, room, air, iceLevel(inventory.getStackInSlot(ICE)) > 0, energy.getEnergyStored(), r);
        }
        boolean on = status == OrbitLife.AirStatus.SEALED;
        if (on) {
            energy.use(OrbitLife.fePerTick(room.volume(), r));
            if (this.level.getGameTime() % 20 == 0) air = Math.max(0, air - room.volume());
            if (!registered || this.level.getGameTime() % 40 == 0) {
                Set<Long> cells = new HashSet<>();
                for (long c : room.cells()) {
                    int[] d = OrbitLife.unpack(c);
                    cells.add(OrbitLife.pack(this.worldPosition.getX() + d[0], this.worldPosition.getY() + d[1], this.worldPosition.getZ() + d[2]));
                }
                OrbitLifeService.putRoom(this.level, this.worldPosition, cells);
                registered = true;
            }
        } else if (registered) {
            OrbitLifeService.removeRoom(this.level, this.worldPosition);
            registered = false;
        }
        if (getBlockState().hasProperty(PowerMachineBlock.ACTIVE) && getBlockState().getValue(PowerMachineBlock.ACTIVE) != on)
            this.level.setBlock(this.worldPosition, getBlockState().setValue(PowerMachineBlock.ACTIVE, on), 3);
        setChanged();
    }

    @Override
    public void setRemoved() {
        if (this.level != null) OrbitLifeService.removeRoom(this.level, this.worldPosition);
        registered = false;
        super.setRemoved();
    }

    /** 6 the room's size, 7-9 where it leaks (from it), 10 whether it does, 11-12 seconds the air lasts, 13 FE a tick. */
    @Override
    protected int extra(int index) {
        int[] leak = room == null ? null : room.leak();
        int vol = room == null ? 0 : room.volume();
        long lasts = Math.min(0xFFFFFFFFL, OrbitLife.lasts(air, vol));
        return switch (index) {
            case 6 -> vol;
            case 7 -> leak == null ? 0 : leak[0];
            case 8 -> leak == null ? 0 : leak[1];
            case 9 -> leak == null ? 0 : leak[2];
            case 10 -> leak == null ? 0 : 1;
            case 11 -> lo(lasts);
            case 12 -> hi(lasts);
            case 13 -> OrbitLife.fePerTick(vol, rules());
            default -> 0;
        };
    }

    @Override
    protected int status() {
        return status.ordinal();
    }

    @Override
    protected void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("air", air);
    }

    @Override
    protected void load(CompoundTag tag, HolderLookup.Provider registries) {
        air = tag.getLong("air");
    }
}
