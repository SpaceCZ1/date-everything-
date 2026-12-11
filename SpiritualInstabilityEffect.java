package datealive;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Spiritual Instability: shows that a spirit overdrew her Reiryoku (SpiritProgress keeps the instability itself, in percent,
 * and sets this effect while there is any). Level II: past 90%, when small spacequake shockwaves can go off around her.
 * The effect itself does nothing else.
 */
public class SpiritualInstabilityEffect extends MobEffect {
    public SpiritualInstabilityEffect() {
        super(MobEffectCategory.HARMFUL, 0x7A2BD6);
    }
}
