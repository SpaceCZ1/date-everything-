package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * A crashed DEM ship's core: its Bandersnatch guard. When a player (not in creative or spectator) comes within the config's
 * guardRange it launches a wave of Bandersnatch; when a wave is down it launches the next, until the waves are spent and the
 * ship is cleared. Until then the core and the ship's cargo crates can't be broken or opened. Gamerule shipGuards false: no
 * guards, and every crate opens.
 *
 * The world generation can't set up block entities, so a core sets itself up the first time it ticks.
 */
public class ShipCoreBlockEntity extends BlockEntity {
    private boolean started, cleared, waveOut;
    private int wavesLeft;
    private long nextWaveAt;

    public ShipCoreBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.SHIP_CORE_BE.get(), pos, state);
    }

    static Salvage.ShipRules rules() {
        return DateALiveConfig.shipRules();
    }

    public static boolean guarded(Level level) {
        return level == null || level.getGameRules().getBoolean(DateALiveMod.SHIP_GUARDS_RULE);
    }

    /** Whether its crates open: its guard beaten, or there's none (gamerule shipGuards, or no waves in the config). */
    public boolean unlocked() {
        Salvage.ShipRules r = rules();
        return cleared || !guarded(this.level) || r.guards() <= 0 || r.waves() <= 0;
    }

    // where the wrecks are, for the Uplink Dish's scan (docs/35)
    @Override
    public void onLoad() {
        super.onLoad();
        PowerIndex.add(PowerIndex.WRECKS, this.level, this.worldPosition);
    }

    @Override
    public void setRemoved() {
        PowerIndex.remove(PowerIndex.WRECKS, this.level, this.worldPosition);
        super.setRemoved();
    }

    public boolean cleared() { return cleared; }
    public int wavesLeft() { return started ? wavesLeft : Math.max(0, rules().waves()); }
    public boolean waveOut() { return waveOut; }

    public void tick() {
        if (!(this.level instanceof ServerLevel level) || level.getGameTime() % 20 != 0) return;
        second(level);
    }

    /** Once a second, on the server. */
    void second(ServerLevel level) {
        Salvage.ShipRules r = rules();
        if (!started) {
            Salvage.Guard g = Salvage.Guard.start(r, true);
            wavesLeft = g.wavesLeft();
            cleared = g.cleared();
            started = true;
            setChanged();
        }
        BlockPos pos = this.worldPosition;
        if (unlocked()) {
            if (level.random.nextInt(4) == 0) level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0.01);
            return;
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 3, 0.25, 0.2, 0.25, 0.05);
        if (!guards(level, r).isEmpty()) return;                              // the wave is still out
        if (waveOut) {
            waveOut = false;
            Salvage.Guard g = new Salvage.Guard(wavesLeft, false).waveDown();
            wavesLeft = g.wavesLeft();
            if (g.cleared()) {
                cleared = true;
                for (ServerPlayer p : near(level, r.guardRange() + 16)) {
                    p.displayClientMessage(Component.literal("§a[DEM Wreck] The last Bandersnatch is down: the wreck's cargo crates unlock."), false);
                    ModAdvancements.award(p, "ship_cleared");
                    if (OrbitService.inOrbit(level)) ModAdvancements.award(p, "derelict_cleared");   // a derelict in orbit (docs/32)
                }
                level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.5F, 0.6F);
                DemRaidService.wreckCleared(level, pos, r.guardRange() + 16);   // DEM notice who did it
            } else {
                nextWaveAt = level.getGameTime() + 100;
                for (ServerPlayer p : near(level, r.guardRange() + 16)) {
                    p.displayClientMessage(Component.literal("§6[DEM Wreck] Wave down. The launch bay is cycling: " + wavesLeft + " more to come."), true);
                }
            }
            setChanged();
            return;
        }
        List<ServerPlayer> intruders = near(level, r.guardRange());
        if (intruders.isEmpty() || level.getGameTime() < nextWaveAt) return;
        launch(level, r, intruders.get(0));
    }

    /** Players who'd wake the guard (or hear about it): alive, not in creative or spectator, within {@code range}. */
    List<ServerPlayer> near(ServerLevel level, int range) {
        List<ServerPlayer> out = new ArrayList<>();
        double r2 = (double) range * range;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.isCreative() || !p.isAlive()) continue;
            if (p.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= r2) out.add(p);
        }
        return out;
    }

    /** Its Bandersnatch that are still about. */
    List<BandersnatchEntity> guards(ServerLevel level, Salvage.ShipRules r) {
        BlockPos pos = this.worldPosition;
        return level.getEntitiesOfClass(BandersnatchEntity.class, new AABB(pos).inflate(r.guardRange() + 24.0), b -> b.isAlive() && pos.equals(b.home()));
    }

    void launch(ServerLevel level, Salvage.ShipRules r, ServerPlayer target) {
        BlockPos pos = this.worldPosition;
        int n = Math.max(1, Math.min(12, r.guards()));
        for (int i = 0; i < n; i++) {
            BandersnatchEntity b = DateALiveMod.BANDERSNATCH.get().create(level);
            if (b == null) continue;
            double a = Math.PI * 2 * i / n;
            b.moveTo(pos.getX() + 0.5 + Math.cos(a) * 3, pos.getY() + 6 + level.random.nextInt(3), pos.getZ() + 0.5 + Math.sin(a) * 3, level.random.nextFloat() * 360F, 0F);
            b.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
            b.setHome(pos, r.guardRange());
            b.setPersistenceRequired();
            b.setTarget(target);
            level.addFreshEntity(b);
            level.sendParticles(ParticleTypes.FLASH, b.getX(), b.getY(), b.getZ(), 1, 0, 0, 0, 0);
        }
        waveOut = true;
        int wave = Math.max(1, r.waves() - wavesLeft + 1);
        for (ServerPlayer p : near(level, r.guardRange() + 16)) {
            p.displayClientMessage(Component.literal("§c⚠ [DEM Wreck] Bandersnatch units launching! §7(wave " + wave + " of " + Math.max(wave, r.waves()) + ")"), true);
        }
        level.playSound(null, pos, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 2.0F, 1.4F);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("started", started);
        tag.putBoolean("cleared", cleared);
        tag.putBoolean("waveOut", waveOut);
        tag.putInt("wavesLeft", wavesLeft);
        tag.putLong("nextWaveAt", nextWaveAt);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        started = tag.getBoolean("started");
        cleared = tag.getBoolean("cleared");
        waveOut = tag.getBoolean("waveOut");
        wavesLeft = tag.getInt("wavesLeft");
        nextWaveAt = tag.getLong("nextWaveAt");
    }
}
