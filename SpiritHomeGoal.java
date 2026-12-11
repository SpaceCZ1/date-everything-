package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/**
 * Life at her Spirit Bed: she stays within her area, sleeps in her bed at night, and by day works through the jobs her
 * area allows (SpiritJobs), one shift each, putting what she makes into the chest next to her bed. With nothing to do
 * she strolls around. Fighting, talks and dates come first (they use other goals, or pause this one).
 */
public class SpiritHomeGoal extends Goal {
    private static final int COOK_TICKS = 400, CARE_TICKS = 400;

    private final Mob spirit;
    private SpiritJobs.Job job;
    private long shiftEnd, nextWander, nextWalk, fullUntil;
    private BlockPos workPos;
    private int workTicks;

    public SpiritHomeGoal(Mob spirit) {
        this.spirit = spirit;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (spirit.level().isClientSide() || spirit.getTarget() != null) return false;
        var d = spirit.getPersistentData();
        return d.getBoolean("is_sealed") && d.getInt("interaction_ticks") <= 0 && !d.getBoolean(AstCampService.HELD) && SpiritHome.atHome(spirit);
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        spirit.getNavigation().stop();
        if (spirit.isSleeping()) spirit.stopSleeping();
        workPos = null;
        workTicks = 0;
    }

    @Override
    public void tick() {
        if (!(spirit.level() instanceof ServerLevel level)) return;
        BlockPos bed = SpiritHome.bed(spirit);
        int r = SpiritHome.radius(spirit);
        long now = level.getGameTime();
        if (!(level.getBlockEntity(bed) instanceof SpiritBedBlockEntity be)) {
            if (level.isLoaded(bed)) SpiritHome.moveOut(spirit);            // her bed is gone
            return;
        }
        double home = spirit.distanceToSqr(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5);
        if (home > (2.0 * r + 16) * (2.0 * r + 16)) {                    // far away (pushed, fell...): back she goes
            spirit.teleportTo(bed.getX() + 1.5, bed.getY(), bed.getZ() + 0.5);
            return;
        }
        if (SpiritJobs.night(level.getDayTime())) {
            sleep(bed, home, now);
            return;
        }
        if (spirit.isSleeping()) spirit.stopSleeping();
        if (home > (r + 4.0) * (r + 4.0)) {
            walk(bed, now, 1.0);
            status("coming home");
            return;
        }

        SpiritWork.Scan scan = be.scan();
        List<SpiritJobs.Job> active = SpiritJobs.active(SpiritHome.jobs(spirit), SpiritHome.jobsOff(spirit), scan.census());
        if (job == null || now >= shiftEnd || !active.contains(job)) {
            job = SpiritJobs.next(active, job);
            shiftEnd = now + SpiritJobs.SHIFT_TICKS;
            workPos = null;
            workTicks = 0;
        }
        if (job == null) {
            wander(level, bed, r, now);
            status("resting");
            return;
        }
        boolean needsChest = job != SpiritJobs.Job.GUARDING;
        if (needsChest && !scan.census().chest()) {
            wander(level, bed, r, now);
            status("needs a chest next to her bed");
            return;
        }
        if (needsChest && now < fullUntil) {                                   // she stops while her chest is full
            wander(level, bed, r, now);
            status("her chest is full");
            return;
        }
        switch (job) {
            case GUARDING -> guard(level, bed, r, now);
            case FARMING -> farm(level, bed, r, scan, now);
            case ANIMAL_CARE -> animals(level, bed, r, now);
            case COOKING -> cook(level, bed, r, scan, now);
            case FISHING -> craft(level, bed, r, scan.water(), SpiritJobs.FISHING, ParticleTypes.SPLASH, now);
            case MINING -> craft(level, bed, r, scan.stone(), SpiritJobs.MINING, ParticleTypes.CRIT, now);
            case WOODCUTTING -> craft(level, bed, r, scan.logs(),
                    scan.logItem() == null ? List.of() : List.of(new SpiritJobs.Loot(scan.logItem(), 1, 1, 2)), ParticleTypes.CRIT, now);
            case GATHERING -> craft(level, bed, r, scan.flowers(), SpiritJobs.gathering(scan.census(), scan.flowerItem()), ParticleTypes.HAPPY_VILLAGER, now);
        }
    }

    // =================================================================================================================
    // THE JOBS
    // =================================================================================================================

    private void guard(ServerLevel level, BlockPos bed, int r, long now) {
        AABB area = new AABB(bed).inflate(r, 6, r);
        List<Mob> monsters = level.getEntitiesOfClass(Mob.class, area, m -> m instanceof Enemy && m.isAlive() && !(m instanceof SpiritEntity));
        if (!monsters.isEmpty()) {
            Mob nearest = monsters.get(0);
            for (Mob m : monsters) if (m.distanceToSqr(spirit) < nearest.distanceToSqr(spirit)) nearest = m;
            spirit.setTarget(nearest);                                       // her fighting takes over from here
            status("Guarding: chasing off a monster");
            return;
        }
        wander(level, bed, r, now);
        status("Guarding");
    }

    private void farm(ServerLevel level, BlockPos bed, int r, SpiritWork.Scan scan, long now) {
        if (workPos == null || !mature(level, workPos)) {
            workPos = null;
            for (BlockPos p : scan.matureCrops()) {
                if (mature(level, p)) {
                    workPos = p;
                    break;
                }
            }
        }
        if (workPos == null) {
            wander(level, bed, r, now);
            status("Farming: waiting for the crops to grow");
            return;
        }
        status("Farming");
        if (!near(workPos, 2.5)) {
            walk(workPos, now, 1.0);
            return;
        }
        BlockState state = level.getBlockState(workPos);
        CropBlock crop = (CropBlock) state.getBlock();
        boolean full = false;
        for (ItemStack drop : Block.getDrops(state, level, workPos, null)) {
            if (!SpiritWork.store(level, bed, drop)) {
                Block.popResource(level, bed.above(), drop);
                full = true;
            }
        }
        level.setBlock(workPos, crop.getStateForAge(0), 3);                 // and plants it again
        spirit.swing(InteractionHand.MAIN_HAND);
        workPos = null;
        if (full) chestFull(now);
    }

    private static boolean mature(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.getBlock() instanceof CropBlock crop && crop.isMaxAge(s);
    }

    private void animals(ServerLevel level, BlockPos bed, int r, long now) {
        status("Caring for the animals");
        List<Animal> animals = level.getEntitiesOfClass(Animal.class, new AABB(bed).inflate(r, 6, r), a -> a.isAlive());
        if (animals.isEmpty()) {
            wander(level, bed, r, now);
            return;
        }
        Animal a = animals.get(Math.floorMod((int) (now / CARE_TICKS), animals.size()));
        if (spirit.distanceToSqr(a) > 9) {
            if (now >= nextWalk) {
                spirit.getNavigation().moveTo(a, 1.0);
                nextWalk = now + 20;
            }
            return;
        }
        if (++workTicks < CARE_TICKS) return;
        workTicks = 0;
        spirit.swing(InteractionHand.MAIN_HAND);
        level.sendParticles(ParticleTypes.HEART, a.getX(), a.getY() + 1, a.getZ(), 3, 0.3, 0.3, 0.3, 0);
        if (a instanceof Sheep sheep && !sheep.isSheared() && !sheep.isBaby()) {
            sheep.setSheared(true);
            if (!SpiritWork.store(level, bed, SpiritWork.stack("minecraft:" + sheep.getColor().getName() + "_wool", 1 + spirit.getRandom().nextInt(2)))) chestFull(now);
        } else if (a instanceof Chicken && spirit.getRandom().nextBoolean()) {
            if (!SpiritWork.store(level, bed, SpiritWork.stack("minecraft:egg", 1))) chestFull(now);
        }
        // a pair of grown-ups of the same kind, if there aren't too many already
        if (!a.isBaby() && a.canFallInLove() && !a.isInLove()) {
            long same = animals.stream().filter(o -> o.getClass() == a.getClass()).count();
            if (same < 12) {
                for (Animal o : animals) {
                    if (o != a && o.getClass() == a.getClass() && !o.isBaby() && o.canFallInLove() && !o.isInLove() && o.distanceToSqr(a) < 64) {
                        a.setInLove(null);
                        o.setInLove(null);
                        break;
                    }
                }
            }
        }
    }

    private void cook(ServerLevel level, BlockPos bed, int r, SpiritWork.Scan scan, long now) {
        if (scan.cookers().isEmpty()) return;
        BlockPos cooker = scan.cookers().get(0);
        status("Cooking");
        if (!near(cooker, 2.5)) {
            walk(cooker, now, 1.0);
            return;
        }
        if (++workTicks % 40 == 0) level.sendParticles(ParticleTypes.SMOKE, cooker.getX() + 0.5, cooker.getY() + 1.1, cooker.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.01);
        if (workTicks < COOK_TICKS) return;
        workTicks = 0;
        ItemStack raw = SpiritWork.takeRawFood(level, bed);
        if (raw.isEmpty()) {
            status("Cooking: no raw food in her chest");
            shiftEnd = now;                                                    // nothing to cook: on to the next job
            return;
        }
        ItemStack cooked = SpiritWork.stack(SpiritJobs.COOKED.get(SpiritWork.idOf(raw.getItem())), raw.getCount());
        spirit.swing(InteractionHand.MAIN_HAND);
        if (!SpiritWork.store(level, bed, cooked)) {
            SpiritWork.store(level, bed, raw);                                 // try to put it back
            chestFull(now);
        }
    }

    /** Fishing, mining, woodcutting and gathering: work at a spot for a while, then something lands in her chest. */
    private void craft(ServerLevel level, BlockPos bed, int r, List<BlockPos> spots, List<SpiritJobs.Loot> loot, ParticleOptions fx, long now) {
        if (spots.isEmpty() || loot.isEmpty()) {
            wander(level, bed, r, now);
            return;
        }
        if (workPos == null) workPos = spots.get(spirit.getRandom().nextInt(spots.size()));
        status(job.label);
        if (!near(workPos, 3.0)) {
            walk(workPos, now, 1.0);
            return;
        }
        spirit.getNavigation().stop();
        spirit.getLookControl().setLookAt(workPos.getX() + 0.5, workPos.getY() + 0.5, workPos.getZ() + 0.5);
        if (++workTicks % 20 == 0) {
            spirit.swing(InteractionHand.MAIN_HAND);
            level.sendParticles(fx, workPos.getX() + 0.5, workPos.getY() + 1.0, workPos.getZ() + 0.5, 3, 0.3, 0.2, 0.3, 0.02);
        }
        if (workTicks < DateALiveConfig.homeWorkTicks()) return;
        workTicks = 0;
        workPos = null;
        Map.Entry<String, Integer> got = SpiritJobs.roll(loot, bound -> spirit.getRandom().nextInt(bound));
        if (got != null && !SpiritWork.store(level, bed, SpiritWork.stack(got.getKey(), got.getValue()))) chestFull(now);
    }

    // =================================================================================================================
    // MOVING, SLEEPING
    // =================================================================================================================

    private void sleep(BlockPos bed, double home, long now) {
        status("sleeping");
        if (spirit.isSleeping()) return;
        if (home > 4.0) {
            walk(bed, now, 1.0);
            return;
        }
        spirit.getNavigation().stop();
        spirit.startSleeping(bed);
    }

    private void wander(ServerLevel level, BlockPos bed, int r, long now) {
        if (now < nextWander) return;
        nextWander = now + 100 + spirit.getRandom().nextInt(120);
        int x = bed.getX() + spirit.getRandom().nextInt(2 * r + 1) - r;
        int z = bed.getZ() + spirit.getRandom().nextInt(2 * r + 1) - r;
        spirit.getNavigation().moveTo(x + 0.5, bed.getY(), z + 0.5, 0.8);
    }

    private void walk(BlockPos to, long now, double speed) {
        if (now < nextWalk && spirit.getNavigation().isInProgress()) return;
        nextWalk = now + 20;
        spirit.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, speed);
    }

    private boolean near(BlockPos p, double reach) {
        return spirit.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) <= reach * reach;
    }

    private void chestFull(long now) {
        status("her chest is full");
        fullUntil = now + 600;                                                  // she checks again in 30 seconds
        workPos = null;
        workTicks = 0;
    }

    private void status(String s) {
        spirit.getPersistentData().putString(SpiritHome.STATUS, s);
    }

    /** For tests. */
    SpiritJobs.Job job() {
        return job;
    }
}
