package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * A geyser vent: hot steam from deep down, at a heat (60-100%, set when the world made it) that a geothermal plant built over it
 * turns into power. Left wild, it erupts every few minutes (gamerule geyserEruptions): a column of scalding steam that throws
 * anyone in it upward. A Geothermal Turbine on top caps it. It hisses, and steam seeps from it, so it can be found by ear.
 */
public class GeyserVentBlockEntity extends BlockEntity {
    private int heat;
    private int wait = -1, erupting;

    public GeyserVentBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.GEYSER_VENT_BE.get(), pos, state);
    }

    static Power.GeyserRules rules() {
        return DateALiveConfig.geyserRules();
    }

    /** Its heat, in percent (one placed by hand, or from an older world, gets one from where it is). */
    public int heat() {
        if (heat <= 0) {
            Power.GeyserRules r = rules();
            long seed = this.worldPosition.asLong() * 0x9E3779B97F4A7C15L;
            int lo = Power.clamp(Math.min(r.heatMin(), r.heatMax()), 1, 100), hi = Power.clamp(Math.max(r.heatMin(), r.heatMax()), lo, 100);
            heat = lo + (int) Math.floorMod(seed >>> 7, (long) (hi - lo + 1));
            setChanged();
        }
        return heat;
    }

    public void setHeat(int h) {
        heat = Power.clamp(h, 1, 100);
        setChanged();
    }

    /** Whether a plant caps it (a turbine right on top). */
    public boolean capped() {
        return this.level != null && this.level.getBlockState(this.worldPosition.above()).is(DateALiveMod.GEOTHERMAL_TURBINE.get());
    }

    public boolean erupting() {
        return erupting > 0;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        PowerIndex.add(PowerIndex.GEYSERS, this.level, this.worldPosition);
    }

    @Override
    public void setRemoved() {
        PowerIndex.remove(PowerIndex.GEYSERS, this.level, this.worldPosition);
        super.setRemoved();
    }

    public void broken() {
        PowerIndex.remove(PowerIndex.GEYSERS, this.level, this.worldPosition);
    }

    public void serverTick() {
        if (!(this.level instanceof ServerLevel level)) return;
        Power.GeyserRules r = rules();
        BlockPos pos = this.worldPosition;
        long now = level.getGameTime();
        if (capped()) {
            erupting = 0;
            return;
        }
        if (now % 40 == 0) level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 2, 0.15, 0.05, 0.15, 0.01);
        if (now % 120 == 0) level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.35F, 0.6F);
        if (!level.getGameRules().getBoolean(DateALiveMod.GEYSER_ERUPTIONS_RULE)) {
            erupting = 0;
            return;
        }
        if (erupting > 0) {
            erupt(level, r);
            erupting--;
            if (erupting == 0) wait = Power.eruptionWait(level.getRandom().nextLong(), r);
            return;
        }
        if (wait < 0) wait = Power.eruptionWait(level.getRandom().nextLong(), r);
        if (--wait <= 0) {
            erupting = Math.max(1, r.eruptSeconds()) * 20;
            level.playSound(null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 2.0F, 0.5F);
            setChanged();
        }
    }

    /** A tick of an eruption: the steam column, and what it does to those in it. */
    void erupt(ServerLevel level, Power.GeyserRules r) {
        BlockPos pos = this.worldPosition;
        int height = Math.max(1, r.eruptHeight());
        if (level.getGameTime() % 3 == 0) {
            for (int y = 1; y <= height; y += 2) {
                level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + y, pos.getZ() + 0.5, 3, 0.25, 0.4, 0.25, 0.02);
            }
        }
        AABB column = new AABB(pos.getX() - 0.3, pos.getY() + 1, pos.getZ() - 0.3, pos.getX() + 1.3, pos.getY() + 1 + height, pos.getZ() + 1.3);
        List<LivingEntity> caught = level.getEntitiesOfClass(LivingEntity.class, column, e -> e.isAlive() && !e.isSpectator());
        for (LivingEntity e : caught) {
            Vec3 v = e.getDeltaMovement();
            e.setDeltaMovement(v.x, Math.max(v.y, 0.9), v.z);
            e.hurtMarked = true;
            e.fallDistance = 0;
            if (level.getGameTime() % 20 == 0 && r.eruptDamage() > 0) e.hurt(level.damageSources().hotFloor(), r.eruptDamage() / 10.0F);
        }
    }

    public String statusLine() {
        return "§6[Geyser Vent] §fHeat " + heat() + "%. " + (capped() ? "§aCapped by a plant." : erupting() ? "§cErupting!" : "§7Wild: cap it with a Geothermal Turbine.");
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("heat", heat);
        tag.putInt("wait", wait);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        heat = tag.getInt("heat");
        wait = tag.contains("wait") ? tag.getInt("wait") : -1;
    }
}
