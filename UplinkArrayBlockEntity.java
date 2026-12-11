package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Uplink Array (docs/35): the orbit end of the Earth–orbit uplink. Placed in orbit, it joins its owner's list (UplinkData),
 * and from then on their Uplink Dishes on Earth work, whether this chunk is loaded or not. Broken, it leaves the list. Anywhere
 * but orbit it does nothing. It needs no power: DEM's satellites lend it theirs.
 */
public class UplinkArrayBlockEntity extends PowerBlockEntity {
    public UplinkArrayBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.UPLINK_ARRAY_BE.get(), pos, state, 0, 0, 0, 0);
    }

    /** Whether it's where it works. */
    public boolean inOrbit() {
        return this.level != null && OrbitService.inOrbit(this.level);
    }

    static String dimension(Level level) {
        return level.dimension().location().toString();
    }

    /** Joins its owner's list (only in orbit). */
    void link() {
        if (owner == null || !(this.level instanceof ServerLevel sl) || sl.getServer() == null || !inOrbit()) return;
        UplinkData.get(sl.getServer()).add(owner, dimension(sl), this.worldPosition);
    }

    @Override
    public void placed(net.minecraft.world.entity.LivingEntity by) {
        link();
        if (by instanceof ServerPlayer p && inOrbit()) ModAdvancements.award(p, "uplink_array");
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
        if (!inOrbit()) return "§cUplink Array: §7only works in orbit.";
        if (owner == null) return "§7Uplink Array: nobody's yet. Use it to make it yours.";
        int n = this.level instanceof ServerLevel sl && sl.getServer() != null ? UplinkData.get(sl.getServer()).count(owner) : 0;
        return "§bUplink Array: §7linked. Its owner's Uplink Dishes on Earth can reach it" + (n > 1 ? " (" + n + " arrays)." : ".");
    }

    @Override
    public void broken(Level level, BlockPos pos) {
        super.broken(level, pos);
        if (owner != null && level instanceof ServerLevel sl && sl.getServer() != null) UplinkData.get(sl.getServer()).remove(owner, dimension(sl), pos);
    }

    @Override
    protected void tick() {}
}
