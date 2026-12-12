package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;

/**
 * A Territory Perimeter Pylon. Powered, it raises a Territory: it links to the nearest powered pylons within range (two each,
 * so a ring of them closes; Power.links), and the wall between two linked pylons throws back any enemy that tries to cross it
 * and hurts it; nothing hostile gets close to a pylon either. Players pass freely. Each pylon uses power while it's up (an RTG
 * runs two). Gamerule perimeterPylons false: they stay down.
 */
public class PylonBlockEntity extends PowerBlockEntity {
    private boolean up, awarded;
    private int links;

    public PylonBlockEntity(BlockPos pos, BlockState state) {
        super(DateALiveMod.PYLON_BE.get(), pos, state, rules().capacity(), rules().capacity(), 0, 0);
    }

    static Power.PylonRules rules() {
        return DateALiveConfig.pylonRules();
    }

    public boolean up() { return up; }
    public int links() { return links; }

    @Override
    public void onLoad() {
        super.onLoad();
        PowerIndex.add(PowerIndex.PYLONS, this.level, this.worldPosition);
    }

    @Override
    public void setRemoved() {
        PowerIndex.remove(PowerIndex.PYLONS, this.level, this.worldPosition);
        super.setRemoved();
    }

    @Override
    public void broken(net.minecraft.world.level.Level level, BlockPos pos) {
        PowerIndex.remove(PowerIndex.PYLONS, level, pos);
        super.broken(level, pos);
    }

    /** The powered pylons near enough to link, this one first. */
    List<PylonBlockEntity> neighbours(Power.PylonRules r) {
        List<PylonBlockEntity> out = new ArrayList<>();
        out.add(this);
        for (BlockPos p : PowerIndex.near(PowerIndex.PYLONS, this.level, this.worldPosition, r.linkRange() * 2.0)) {
            if (p.equals(this.worldPosition)) continue;
            if (this.level.getBlockEntity(p) instanceof PylonBlockEntity other && other.up) out.add(other);
        }
        return out;
    }

    /** This pylon's links: the pylons it's linked to. */
    public List<PylonBlockEntity> linked() {
        Power.PylonRules r = rules();
        List<PylonBlockEntity> near = neighbours(r);
        List<int[]> spots = new ArrayList<>();
        for (PylonBlockEntity p : near) spots.add(new int[]{p.worldPosition.getX(), p.worldPosition.getY(), p.worldPosition.getZ()});
        List<PylonBlockEntity> out = new ArrayList<>();
        for (int[] l : Power.links(spots, r)) {
            if (l[0] == 0) out.add(near.get(l[1]));
            else if (l[1] == 0) out.add(near.get(l[0]));
        }
        return out;
    }

    @Override
    protected void tick() {
        Power.PylonRules r = rules();
        boolean allowed = this.level.getGameRules().getBoolean(DateALiveMod.PERIMETER_PYLONS_RULE);
        int need = Math.max(0, r.fePerTick());
        up = allowed && energy.getEnergyStored() >= need;
        if (up) energy.use(need);
        if (getBlockState().getValue(PowerMachineBlock.ACTIVE) != up) this.level.setBlock(this.worldPosition, getBlockState().setValue(PowerMachineBlock.ACTIVE, up), 3);
        if (!up || !(this.level instanceof ServerLevel sl) || this.level.getGameTime() % 2 != 0) return;
        List<PylonBlockEntity> linked = linked();
        links = linked.size();
        for (PylonBlockEntity other : linked) {
            if (other.worldPosition.asLong() < this.worldPosition.asLong()) continue;          // each wall is kept by one of its two
            wall(sl, other, r);
        }
        repel(sl, r);
        if (links > 0 && !awarded) {
            ServerPlayer p = ownerPlayer();
            if (p != null) {
                ModAdvancements.award(p, "perimeter");
                awarded = true;
            }
        }
    }

    /** The wall from here to another pylon: enemies crossing it (or right at it) are thrown back the way they came. */
    void wall(ServerLevel level, PylonBlockEntity other, Power.PylonRules r) {
        double ax = this.worldPosition.getX() + 0.5, az = this.worldPosition.getZ() + 0.5, bx = other.worldPosition.getX() + 0.5, bz = other.worldPosition.getZ() + 0.5;
        double y0 = Math.min(this.worldPosition.getY(), other.worldPosition.getY()) - 1, y1 = Math.max(this.worldPosition.getY(), other.worldPosition.getY()) + Math.max(1, r.height());
        AABB box = new AABB(Math.min(ax, bx) - 2, y0, Math.min(az, bz) - 2, Math.max(ax, bx) + 2, y1, Math.max(az, bz) + 2);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e instanceof Enemy && e.isAlive())) {
            boolean crossing = Power.crosses(e.xo, e.zo, e.getX(), e.getZ(), ax, az, bx, bz);
            if (!crossing && Power.distance(ax, az, bx, bz, e.getX(), e.getZ()) > 0.8) continue;
            double side = Power.side(ax, az, bx, bz, e.xo, e.zo);
            if (side == 0) side = Power.side(ax, az, bx, bz, e.getX(), e.getZ());
            double nx = -(bz - az), nz = bx - ax, len = Math.max(1e-6, Math.sqrt(nx * nx + nz * nz));
            nx /= len;
            nz /= len;
            if (side < 0) {
                nx = -nx;
                nz = -nz;
            }
            if (crossing) e.teleportTo(e.xo, e.getY(), e.zo);
            e.setDeltaMovement(new Vec3(nx * 0.8, 0.3, nz * 0.8));
            e.hurtMarked = true;
            if (r.damage() > 0) e.hurt(level.damageSources().magic(), r.damage() / 10.0F);
        }
        if (level.getGameTime() % 20 == 0) {
            double dx = bx - ax, dz = bz - az, len = Math.sqrt(dx * dx + dz * dz);
            for (double t = 0; t <= len; t += 1.5) {
                double f = len == 0 ? 0 : t / len;
                for (int h = 1; h <= Math.max(1, r.height()); h += 2) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, ax + dx * f, y0 + 1 + h, az + dz * f, 1, 0.05, 0.2, 0.05, 0);
                }
            }
        }
    }

    /** Nothing hostile comes close to the pylon itself. */
    void repel(ServerLevel level, Power.PylonRules r) {
        double cx = this.worldPosition.getX() + 0.5, cz = this.worldPosition.getZ() + 0.5;
        double radius = Math.max(0, r.repelRadius());
        if (radius <= 0) return;
        AABB box = new AABB(this.worldPosition).inflate(radius, Math.max(1, r.height()), radius);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e instanceof Enemy && e.isAlive())) {
            double dx = e.getX() - cx, dz = e.getZ() - cz, d = Math.sqrt(dx * dx + dz * dz);
            if (d > radius) continue;
            double k = d < 1e-3 ? 1 : 1 / d;
            e.setDeltaMovement(new Vec3(dx * k * 0.7, 0.25, dz * k * 0.7));
            e.hurtMarked = true;
        }
    }

    @Override
    public IEnergyStorage energyFor(Direction side) {
        return energy;
    }

    @Override
    public String statusLine() {
        Power.PylonRules r = rules();
        if (!this.level.getGameRules().getBoolean(DateALiveMod.PERIMETER_PYLONS_RULE)) return "§7[Perimeter Pylon] Pylons are off in this world.";
        if (!up) return "§c[Perimeter Pylon] Down: it needs " + r.fePerTick() + " FE/t.";
        int n = linked().size();
        return "§b[Perimeter Pylon] §fTerritory up, " + n + " link" + (n == 1 ? "" : "s") + " §7(pylons link within " + r.linkRange() + " blocks).";
    }
}
