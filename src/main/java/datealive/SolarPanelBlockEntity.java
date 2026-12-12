package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Solar Panel (or an Advanced one): power from the sun, the most at noon under a clear sky, less in rain and storms, none at
 * night, under a roof, or in a dimension without a sun (Power.solar). It sends what it makes to the blocks around it.
 */
public class SolarPanelBlockEntity extends PowerBlockEntity {
    private int now = -1;                                    // -1: not worked out yet

    public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.SOLAR_PANEL_BE.get(), pos, state, capacity(state), 0, capacity(state), 0);
    }

    static Power.SolarRules rules() {
        return DateALiveConfig.solarRules();
    }

    static boolean advanced(BlockState state) {
        return state.is(DateALiveMod.ADVANCED_SOLAR_PANEL.get());
    }

    static int capacity(BlockState state) {
        return advanced(state) ? rules().advancedCapacity() : rules().basicCapacity();
    }

    public int peak() {
        return advanced(getBlockState()) ? rules().advancedPeak() : rules().basicPeak();
    }

    public int now() {
        return Math.max(0, now);
    }

    /** Whether it has the sky over it. */
    public boolean seesSky() {
        return this.level != null && this.level.canSeeSky(this.worldPosition.above());
    }

    @Override
    protected void tick() {
        if (this.level.getGameTime() % 20 == 0 || now < 0) {
            // clouds dim the sun everywhere, rain or snow or a desert's dry sky alike
            now = OrbitService.inOrbit(this.level) ? OrbitLife.orbitSolar(peak(), OrbitLifeService.flaring(), DateALiveConfig.flareRules())   // orbit: no air, no night (docs/32)
                    : Power.solar(peak(), this.level.getDayTime(), this.level.dimensionType().hasSkyLight(), seesSky(), this.level.isRaining(), this.level.isThundering(), rules());
            boolean on = now > 0;
            if (getBlockState().getValue(PowerMachineBlock.ACTIVE) != on) this.level.setBlock(this.worldPosition, getBlockState().setValue(PowerMachineBlock.ACTIVE, on), 3);
        }
        energy.add(now());
        pushEnergy(Math.max(now(), peak()) * 4);
    }

    @Override
    public String statusLine() {
        String why = OrbitService.inOrbit(this.level) ? (OrbitLifeService.flaring() ? " (orbit, in a solar flare)" : " (orbit: the sun never sets)")
                : !this.level.dimensionType().hasSkyLight() ? " (no sun here)" : !seesSky() ? " (no sky above it)" : now() == 0 ? " (night)" : "";
        return "§e[Solar Panel] §f" + now() + " FE/t now" + why + " §7(" + peak() + " at noon). Holds " + String.format("%,d", energy.getEnergyStored()) + " FE.";
    }
}
