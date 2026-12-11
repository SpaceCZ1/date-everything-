package datealive;

import com.google.gson.JsonParser;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.animation.layered.modifier.MirrorIfLeftHandModifier;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.layered.IAnimation;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.bones.AdvancedPlayerAnimBone;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.PlayState;
import com.zigythebird.playeranimcore.loading.UniversalAnimLoader;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * {@link FullBodyAnimations} played by the Player Animation Library: our own animation layer on every player, playing the
 * animations {@link SpiritWeaponAnimations} writes out (mirrored for left-handed players). Only loaded when that library is
 * installed. CLIENT ONLY.
 */
final class PalFullBodyAnimations implements FullBodyAnimations {
    /** Our layer on each player, and how it stacks with other mods' animations (higher goes on top). */
    static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "spirit_weapons");
    static final int PRIORITY = 1500;
    static final String[] LEGS = {"right_leg", "left_leg"};

    /** The animations by name. */
    private final Map<String, Animation> animations;
    /** Who's playing what (entity id): which animation, and the weapon it's for (null: any). */
    private final Map<Integer, Playing> playing = new HashMap<>();

    record Playing(String key, SpiritWeaponStyle style) {}

    private PalFullBodyAnimations(Map<String, Animation> animations) {
        this.animations = animations;
    }

    /** Makes the animations and adds our layer to every player (once, when the game starts). */
    static void register() {
        Map<String, Animation> made = UniversalAnimLoader.loadAnimations(JsonParser.parseString(SpiritWeaponAnimations.json()).getAsJsonObject());
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, PRIORITY, PalFullBodyAnimations::newLayer);
        FullBodyAnimations.set(new PalFullBodyAnimations(new HashMap<>(made)));
    }

    /** A player's layer: plays only what we start, mirrored for the left-handed, legs left to walking when they're busy. */
    static IAnimation newLayer(AbstractClientPlayer player) {
        PlayerAnimationController c = new PlayerAnimationController(player, (controller, data, setter) -> PlayState.STOP);
        c.addModifierLast(new MirrorIfLeftHandModifier());
        c.setPostAnimationSetupConsumer(bones -> {
            if (FullBodyAnimations.feetBusy(player)) {
                for (String leg : LEGS) {
                    AdvancedPlayerAnimBone b = bones.apply(leg);
                    if (b != null) b.setEnabled(false);
                }
            }
        });
        return c;
    }

    /** This player's layer (null if they have none: not one the library animates). */
    static PlayerAnimationController layer(AbstractClientPlayer player) {
        try {
            return PlayerAnimationAccess.getPlayerAnimationLayer(player, LAYER) instanceof PlayerAnimationController c ? c : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override
    public void attack(Player player, SpiritWeaponStyle style, int combo, boolean chained) {
        play(player, SpiritWeaponAnimations.attackKey(style, combo), style, chained);
    }

    @Override
    public void charged(Player player) {
        play(player, SpiritWeaponAnimations.CHARGED, SpiritWeaponStyle.GREATSWORD, true);
    }

    @Override
    public void cast(Player player) {
        play(player, SpiritWeaponAnimations.CAST, null, true);
    }

    /** Starts an animation (cross-fading from the one playing, if it follows on from it). */
    private void play(Player player, String key, SpiritWeaponStyle style, boolean fade) {
        if (!(player instanceof AbstractClientPlayer p) || !FullBodyAnimations.canPlay(p)) return;
        Animation anim = animations.get(key);
        PlayerAnimationController c = layer(p);
        if (anim == null || c == null) return;
        if (fade && c.isActive()) {
            c.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(SpiritWeaponAnimations.CHAIN_FADE, EasingType.EASE_IN_OUT_SINE), anim);
        } else {
            c.triggerAnimation(anim);
        }
        playing.put(p.getId(), new Playing(key, style));
    }

    @Override
    public void tick(Level level) {
        if (level == null) {
            playing.clear();
            return;
        }
        Iterator<Map.Entry<Integer, Playing>> it = playing.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Playing> e = it.next();
            PlayerAnimationController c = level.getEntity(e.getKey()) instanceof AbstractClientPlayer p ? layer(p) : null;
            if (c == null || !c.isActive()) {
                it.remove();
                continue;
            }
            Player p = c.getPlayer();
            if (!FullBodyAnimations.canPlay(p) || !FullBodyAnimations.stillHolding(p, e.getValue().style())) {
                c.stop();
                it.remove();
                continue;
            }
            if (FullBodyAnimations.feetBusy(p)) {
                for (String leg : LEGS) {
                    AdvancedPlayerAnimBone b = c.getBone(leg);
                    if (b != null) b.setEnabled(false);
                }
            }
        }
    }
}
