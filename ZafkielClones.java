package datealive;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.UUID;

/**
 * Setup for the skeleton "clones" of Zafkiel (Het, Teomim) and her boss version.
 *
 * FIX: the clones are plain vanilla skeletons, and a vanilla skeleton attacks the NEAREST PLAYER - right after the
 * cast that is the player who summoned it. They also caught fire in daylight and died.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class ZafkielClones {
    private static final String CLONE_TAG = "datealive_gun_clone";

    private ZafkielClones() {}

    /**
     * Call this right before adding the clone to the world.
     * @param friendlyToOwner true for a player's clone: it stops attacking players by itself and only fights whoever the owner fights
     */
    public static void prepare(Skeleton clone, LivingEntity owner, boolean friendlyToOwner) {
        clone.getPersistentData().putBoolean(CLONE_TAG, true);   // marks it for the no-burning rule below
        if (!friendlyToOwner) return;

        // Remove the vanilla "attack the nearest player" goals
        for (WrappedGoal goal : new ArrayList<>(clone.targetSelector.getAvailableGoals())) {
            clone.targetSelector.removeGoal(goal.getGoal());
        }
        clone.targetSelector.addGoal(1, new AssistOwnerGoal(clone, owner.getUUID()));
    }

    /** Clones do not burn in daylight (the sun sets them on fire every tick, so the fire is put out every tick). */
    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Skeleton clone
                && !clone.level().isClientSide()
                && clone.getRemainingFireTicks() > 0
                && clone.getPersistentData().getBoolean(CLONE_TAG)) {
            clone.clearFire();
        }
    }

    /** Targets whatever the owner just attacked, or whatever just attacked the owner. */
    private static class AssistOwnerGoal extends Goal {
        private final Skeleton clone;
        private final UUID ownerId;

        AssistOwnerGoal(Skeleton clone, UUID ownerId) {
            this.clone = clone;
            this.ownerId = ownerId;
            this.setFlags(EnumSet.of(Goal.Flag.TARGET));
        }

        private LivingEntity findEnemy() {
            Player owner = clone.level().getPlayerByUUID(ownerId);
            if (owner == null) return null;
            LivingEntity enemy = owner.getLastHurtMob();
            if (!isValidEnemy(enemy, owner)) enemy = owner.getLastHurtByMob();
            return isValidEnemy(enemy, owner) ? enemy : null;
        }

        private boolean isValidEnemy(LivingEntity enemy, Player owner) {
            return enemy != null && enemy.isAlive() && enemy != clone && enemy != owner;
        }

        @Override
        public boolean canUse() {
            return findEnemy() != null;
        }

        @Override
        public void start() {
            clone.setTarget(findEnemy());
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = clone.getTarget();
            return target != null && target.isAlive();
        }
    }
}
