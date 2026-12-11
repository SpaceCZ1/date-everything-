package datealive;

import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

/**
 * The full-body third-person animations: the legs taking a stance and stepping into each blow, the body leaning into it, with
 * the arms of {@link SpiritWeaponThirdPerson}; for the heavy weapons' attacks, letting a charged slash go, and casting
 * Halvanhelev. Played by the Player Animation Library ({@code PalFullBodyAnimations}, made from {@link SpiritWeaponAnimations}),
 * behind this plain interface so nothing else in the mod loads that library's classes (and the tests can stand in for it).
 * Everyone near you sees them, since everyone's game plays them from the same messages as the arm swings.
 *
 * <p>They don't play while you sneak, swim or fly with an elytra, and stop if you put the weapon away. While you walk, jump
 * or ride, your legs keep doing that and only the upper body swings. CLIENT ONLY.
 */
public interface FullBodyAnimations {
    /** Player Animation Library's mod id. */
    String LIBRARY = "player_animation_library";

    /** {@code player} started attack {@code combo} with this weapon; {@code chained}: it follows straight on from the last one. */
    default void attack(Player player, SpiritWeaponStyle style, int combo, boolean chained) {}

    /** {@code player} let their charged slash go. */
    default void charged(Player player) {}

    /** {@code player} is casting Halvanhelev. */
    default void cast(Player player) {}

    /** Each client tick (null: no world): stops what shouldn't go on, and gives the legs back to walking. */
    default void tick(Level level) {}

    /** No full-body animations (the library isn't there, or they couldn't be made): the arms alone. */
    FullBodyAnimations NONE = new FullBodyAnimations() {};

    static FullBodyAnimations get() {
        return Holder.current;
    }

    static void set(FullBodyAnimations animations) {
        Holder.current = animations == null ? NONE : animations;
    }

    /** When the game starts: plays them through the Player Animation Library, if it's there. */
    static void setUp() {
        if (!ModList.get().isLoaded(LIBRARY)) {
            LogUtils.getLogger().warn("Date A Live: Player Animation Library isn't installed; third person keeps the arm swings only.");
            return;
        }
        try {
            PalFullBodyAnimations.register();
        } catch (Throwable t) {
            LogUtils.getLogger().warn("Date A Live: couldn't set up the full-body animations; third person keeps the arm swings only.", t);
        }
    }

    /** Whether a full-body animation may play for this player: not while sneaking (the game's crouch), swimming, gliding or asleep. */
    static boolean canPlay(Player p) {
        return !p.isCrouching() && !p.isSwimming() && !p.isVisuallySwimming() && !p.isFallFlying() && !p.isSleeping();
    }

    /** Whether this player's legs are busy (walking, in the air, riding): then they keep doing that, and only the upper body swings. */
    static boolean feetBusy(Player p) {
        return p.walkAnimation.speed() > 0.1F || !p.onGround() || p.isPassenger();
    }

    /** Whether an animation for this weapon (null: any) can go on: they still hold it. */
    static boolean stillHolding(Player p, SpiritWeaponStyle style) {
        return style == null || SpiritWeapons.melee(p.getMainHandItem()) == style;
    }

    /** Where the current animations live (an interface can't hold a changing field itself). */
    final class Holder {
        private Holder() {}

        static volatile FullBodyAnimations current = NONE;
    }
}
