package datealive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Camael's halberd unfolds into a cannon for Megiddo: its blade splits into two fins and its shaft becomes a glowing barrel
 * (the item models {@code camael_halberd_unfolding} and {@code camael_cannon}, picked by the "cannon" property). Megiddo fires
 * once it has unfolded; then it folds back (the timing: {@link CannonForm}). The time you cast it is synced ({@code MEGIDDO_AT}), so your
 * game (and others') shows the cannon at the right moments. SERVER side for the firing; {@link #form} for the models.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class CamaelCannon {
    private CamaelCannon() {}

    static final String FIRE_AT = "datealive_megiddo_fire_at";

    /** The "cannon" property of the halberd in someone's hands now ({@link CannonForm#form}). */
    public static float form(Player holder) {
        if (holder == null) return 0;
        long at = holder.getData(DateALiveMod.MEGIDDO_AT);
        return at <= 0 ? 0 : CannonForm.form(holder.level().getGameTime() - at);
    }

    /** Megiddo is cast: the halberd unfolds, and fires once it has. */
    static void cast(Player player) {
        long now = player.level().getGameTime();
        player.setData(DateALiveMod.MEGIDDO_AT, now);
        player.getPersistentData().putLong(FIRE_AT, now + CannonForm.UNFOLD);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 1.2F, 0.6F);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8F, 0.5F);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        long at = player.getPersistentData().getLong(FIRE_AT);
        if (at <= 0 || player.level().getGameTime() < at) return;
        player.getPersistentData().remove(FIRE_AT);
        // still holding it (it unfolded in her hands): it fires where she looks now
        if (player.isAlive() && player.getMainHandItem().getItem() == DateALiveMod.CAMAEL_HALBERD.get()) AbilityExecutor.megiddoBlast(player);
    }
}
