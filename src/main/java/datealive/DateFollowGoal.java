package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.UUID;

/**
 * While she is on a date (or an outing in her story), she walks with the player (like a sealed spirit follows her owner). If she falls far behind
 * she catches up by teleporting next to them, as sealed spirits already do. She does not follow into other dimensions.
 */
public class DateFollowGoal extends Goal {
    private static final double START = 4.0 * 4.0;      // starts walking when further than 4 blocks
    private static final double STOP = 2.5 * 2.5;
    private static final double CATCH_UP = 16.0 * 16.0;

    private final Mob mob;
    private int teleportCooldown;

    public DateFollowGoal(Mob mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    private Player partner() {
        UUID id = DateService.partnerOf(mob);
        if (id == null) id = RouteService.outingPartner(mob);              // an outing in her story (docs/45)
        MinecraftServer server = mob.level().getServer();
        if (id == null || server == null) return null;
        Player p = server.getPlayerList().getPlayer(id);
        return p != null && p.level() == mob.level() ? p : null;
    }

    @Override
    public boolean canUse() {
        Player p = partner();
        return p != null && mob.getTarget() == null && mob.distanceToSqr(p) > START;
    }

    @Override
    public boolean canContinueToUse() {
        Player p = partner();
        return p != null && mob.getTarget() == null && mob.distanceToSqr(p) > STOP;
    }

    @Override
    public void tick() {
        Player p = partner();
        if (p == null) return;
        mob.getLookControl().setLookAt(p, 10.0F, mob.getMaxHeadXRot());
        if (teleportCooldown > 0) teleportCooldown--;
        if (mob.distanceToSqr(p) > CATCH_UP && teleportCooldown == 0) {
            BlockPos ground = p.blockPosition();
            while (ground.getY() > mob.level().getMinBuildHeight() && mob.level().getBlockState(ground.below()).isAir()) ground = ground.below();
            mob.teleportTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5);
            mob.getNavigation().stop();
            teleportCooldown = 60;
        } else {
            mob.getNavigation().moveTo(p, 1.1D);
        }
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }
}
