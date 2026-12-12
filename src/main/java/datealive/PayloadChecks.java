package datealive;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Checks the SERVER runs on what a client asks for.
 *
 * The client is only a remote control. A modified client can send any packet with any content at any time, so
 * every request has to be checked here before anything happens (is she really a spirit? is she close enough?
 * is the number one the screen can really send?). The buttons on the screens only DISPLAY what is allowed.
 */
public final class PayloadChecks {
    private PayloadChecks() {}

    /** How close you have to be to a spirit to give her a gift, talk to her or seal her. */
    public static final double INTERACT_RANGE = 8.0D;

    // (the waits between talks and between gifts are settings: DateALiveConfig.talkCooldownTicks() and giftCooldownTicks())

    /**
     * How many ticks are left of a cooldown that started at tick "last" (0 means it never started). Zero means she is
     * ready. The server checks this before she talks or accepts a gift, and the dating menu shows it, so the two always
     * agree.
     */
    public static int ticksLeft(long last, long now, int cooldown) {
        if (last == 0L || cooldown <= 0) return 0;
        long left = last + cooldown - now;
        return left > 0 ? (int) Math.min(left, cooldown) : 0;
    }

    /** "45 s" under a minute, otherwise whole minutes rounded up ("10 min"). Never "0" while she is still waiting. */
    public static String waitText(int ticks) {
        int secs = Math.max(1, (ticks + 19) / 20);
        return secs < 60 ? secs + " s" : (secs + 59) / 60 + " min";
    }

    /** The only three values the dialogue / reaction screens can send (good, neutral, bad). */
    public static boolean isAllowedAffectionChange(int change) {
        return change == 15 || change == 5 || change == -20;
    }

    /** Is this player the one who sealed this spirit? */
    public static boolean isOwner(Player player, LivingEntity spirit) {
        return player.getUUID().toString().equals(spirit.getPersistentData().getString("sealed_by"));
    }

    /** A transformed True Spirit player who can be dated (the same rule the right-click event uses). */
    public static boolean isDatablePlayerSpirit(Player other) {
        boolean transformed = other.getData(DateALiveMod.IS_TRANSFORMED);
        boolean isShido = !other.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        return transformed && !isShido && !other.getData(DateALiveMod.IS_INVERSE);
    }

    /**
     * May this player give a gift to / talk to / seal this entity right now?
     * Yes if she is a spirit (wild NPC, or a player spirit), she is alive and close by, and if she is already
     * sealed only her owner may.
     */
    public static boolean canDate(Player player, Entity entity) {
        if (entity == null || entity == player || !(entity instanceof LivingEntity living) || !living.isAlive()) return false;
        if (player.distanceToSqr(living) > INTERACT_RANGE * INTERACT_RANGE) return false;

        if (living instanceof Player other) {
            return isDatablePlayerSpirit(other) && !other.getPersistentData().getBoolean("is_sealed");
        }
        if (!living.getPersistentData().getBoolean("is_spirit_ritual")) return false;
        return !living.getPersistentData().getBoolean("is_sealed") || isOwner(player, living);
    }

    /** Same as canDate, but only for NPC spirits (the dialogue screen is not used on player spirits). */
    public static boolean canDateNpc(Player player, Entity entity) {
        return !(entity instanceof Player) && canDate(player, entity);
    }
}
