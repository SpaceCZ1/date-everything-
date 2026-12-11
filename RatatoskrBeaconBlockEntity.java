package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Ratatoskr Beacon (docs/36): placed on the Moon, it joins its owner's list (MoonData), and from then on their shuttles fly
 * from orbit to the Moon without a booster and land at it. Broken, it leaves the list. Anywhere but the Moon it does nothing.
 * It needs no power.
 */
public class RatatoskrBeaconBlockEntity extends PowerBlockEntity {
    public RatatoskrBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.RATATOSKR_BEACON_BE.get(), pos, state, 0, 0, 0, 0);
    }

    public boolean onMoon() {
        return this.level != null && MoonService.onMoon(this.level);
    }

    static String dimension(Level level) {
        return level.dimension().location().toString();
    }

    /** Joins its owner's list (only on the Moon). */
    void link() {
        if (owner == null || !(this.level instanceof ServerLevel sl) || sl.getServer() == null || !onMoon()) return;
        MoonData.get(sl.getServer()).add(owner, dimension(sl), this.worldPosition);
        lit(true);
    }

    void lit(boolean on) {
        BlockState s = getBlockState();
        if (this.level != null && s.hasProperty(PowerMachineBlock.ACTIVE) && s.getValue(PowerMachineBlock.ACTIVE) != on)
            this.level.setBlock(this.worldPosition, s.setValue(PowerMachineBlock.ACTIVE, on), 3);
    }

    @Override
    public void placed(LivingEntity by) {
        link();
        if (by instanceof ServerPlayer p && onMoon() && owner != null) {
            ModAdvancements.award(p, "ratatoskr_beacon");
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("§bRatatoskr Beacon lit: §7your shuttles can find their way here now, no booster needed."), false);
        }
    }

    @Override
    public void use(ServerPlayer player) {
        if (owner == null) {
            setOwner(player.getUUID());
            link();
        }
        super.use(player);
    }

    @Override
    public String statusLine() {
        if (!onMoon()) return "§cRatatoskr Beacon: §7only works on the Moon.";
        if (owner == null) return "§7Ratatoskr Beacon: nobody's yet. Use it to make it yours.";
        return "§bRatatoskr Beacon: §7lit. Its owner's shuttles fly here from orbit without a booster.";
    }

    @Override
    public void broken(Level level, BlockPos pos) {
        super.broken(level, pos);
        if (owner != null && level instanceof ServerLevel sl && sl.getServer() != null) MoonData.get(sl.getServer()).remove(owner, dimension(sl), pos);
    }

    @Override
    protected void tick() {}
}
