package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Halvanhelev on the client: its caster is seen casting it, and the view shakes when it strikes, harder the nearer you are. CLIENT ONLY. */
public final class HalvanhelevClient {
    private HalvanhelevClient() {}

    /** It's just appeared: its caster (you or someone else) holds it up and brings it down with it, in third person. */
    static void started(HalvanhelevEntity e) {
        if (!(e.level().getEntity(e.getOwnerId()) instanceof Player caster)) return;
        SpiritWeaponThirdPerson.casting(caster, e);
        FullBodyAnimations.get().cast(caster);
    }

    static void impact(HalvanhelevEntity e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        double d = Math.sqrt(mc.player.distanceToSqr(e));
        float strength = (float) (HalvanhelevEntity.SHAKE * Math.max(0, 1 - d / HalvanhelevEntity.SHAKE_RANGE));
        if (strength > 0.1F) ScreenShake.start(strength, 18);
    }
}
