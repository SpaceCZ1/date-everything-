package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;

/**
 * A geothermal plant's turbine: on a geyser vent, with 8 Geothermal Casings around the vent at its height (Power.RING), and up
 * to 8 Heat Exchangers on top of the casings, around the turbine. It makes power steadily, more from a hotter vent and with
 * more exchangers (Power.geothermal), and sends it to the blocks around it; cables can plug into its casings too. It caps the
 * vent: no more eruptions.
 */
public class GeothermalTurbineBlockEntity extends PowerBlockEntity {
    private int missing = Power.RING.length, exchangers, output;
    private boolean vent, checked, awarded;

    public GeothermalTurbineBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.GEOTHERMAL_TURBINE_BE.get(), pos, state, rules().capacity(), 0, rules().pushRate(), 0);
    }

    static Power.GeothermalRules rules() {
        return DateALiveConfig.geothermalRules();
    }

    public GeyserVentBlockEntity vent() {
        return this.level != null && this.level.getBlockEntity(this.worldPosition.below()) instanceof GeyserVentBlockEntity v ? v : null;
    }

    public int missing() { return missing; }
    public int exchangers() { return exchangers; }
    public int output() { return output; }

    /** Looks at the vent, the casings and the exchangers now; returns how many casings are missing. */
    public int refreshShape() {
        checked = true;
        GeyserVentBlockEntity v = vent();
        vent = v != null;
        int m = 0, ex = 0;
        BlockPos base = this.worldPosition.below();
        for (int[] c : Power.RING) {
            if (!this.level.getBlockState(base.offset(c[0], 0, c[1])).is(DateALiveMod.GEOTHERMAL_CASING.get())) m++;
            if (this.level.getBlockState(this.worldPosition.offset(c[0], 0, c[1])).is(DateALiveMod.HEAT_EXCHANGER.get())) ex++;
        }
        missing = m;
        exchangers = ex;
        output = vent ? Power.geothermal(v.heat(), missing, exchangers, rules()) : 0;
        return m;
    }

    /** The casing spots that are wrong. */
    public List<BlockPos> wrongSpots() {
        List<BlockPos> out = new ArrayList<>();
        BlockPos base = this.worldPosition.below();
        for (int[] c : Power.RING) {
            BlockPos at = base.offset(c[0], 0, c[1]);
            if (!this.level.getBlockState(at).is(DateALiveMod.GEOTHERMAL_CASING.get())) out.add(at);
        }
        return out;
    }

    /** The turbine whose plant a Geothermal Casing at {@code casing} belongs to, as power others draw from (null: none). */
    public static IEnergyStorage forCasing(Level level, BlockPos casing) {
        for (int[] c : Power.RING) {
            BlockPos turbine = casing.offset(-c[0], 1, -c[1]);
            if (level.isLoaded(turbine) && level.getBlockEntity(turbine) instanceof GeothermalTurbineBlockEntity t && t.vent() != null) return t.energy;
        }
        return null;
    }

    public Power.GeoStatus geoStatus() {
        return Power.geoStatus(vent, missing, energy.getEnergyStored(), energy.getMaxEnergyStored());
    }

    @Override
    protected void tick() {
        if (!checked || this.level.getGameTime() % 40 == 0) refreshShape();
        int made = energy.add(output);
        int left = rules().pushRate() - pushEnergy(rules().pushRate());
        if (left > 0 && missing == 0) pushThroughCasings(left);
        boolean on = made > 0;
        if (getBlockState().getValue(PowerMachineBlock.ACTIVE) != on) this.level.setBlock(this.worldPosition, getBlockState().setValue(PowerMachineBlock.ACTIVE, on), 3);
        if (on && !awarded) {
            ServerPlayer p = ownerPlayer();
            if (p != null) {
                ModAdvancements.award(p, "geothermal_plant");
                awarded = true;
            }
        }
    }

    /** Power out through the casings: to whatever is beside or under them, outside the plant (the exchangers sit on top). */
    int pushThroughCasings(int max) {
        BlockPos vent = this.worldPosition.below();
        int sent = 0;
        for (int[] c : Power.RING) {
            BlockPos casing = vent.offset(c[0], 0, c[1]);
            for (Direction d : Direction.values()) {
                if (sent >= max) return sent;
                if (d == Direction.UP) continue;
                BlockPos at = casing.relative(d);
                if (at.getY() == vent.getY() && Math.abs(at.getX() - vent.getX()) <= 1 && Math.abs(at.getZ() - vent.getZ()) <= 1) continue;
                sent += pushTo(at, d.getOpposite(), max - sent);
            }
        }
        return sent;
    }

    @Override
    public IEnergyStorage energyFor(Direction side) {
        return energy;
    }

    @Override
    public Kind kind() {
        return Kind.GEOTHERMAL;
    }

    @Override
    public void use(ServerPlayer player) {
        int m = refreshShape();
        if (vent() == null) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("§c[Geothermal] It has to stand right on a geyser vent."), true);
        } else if (m > 0 && this.level instanceof net.minecraft.server.level.ServerLevel sl) {
            for (BlockPos at : wrongSpots()) {
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.ANGRY_VILLAGER, at.getX() + 0.5, at.getY() + 0.9, at.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0);
            }
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("§c[Geothermal] " + Power.GeoStatus.CASINGS.text(m) + " around the vent. The marked spots are wrong."), true);
        }
        super.use(player);
    }

    @Override
    protected int status() {
        return geoStatus().ordinal();
    }

    @Override
    protected int extra(int i) {
        GeyserVentBlockEntity v = vent();
        return switch (i) {
            case 6 -> v == null ? 0 : v.heat();
            case 7 -> exchangers;
            case 8 -> missing;
            case 9 -> lo(output);
            case 10 -> hi(output);
            default -> 0;
        };
    }
}
