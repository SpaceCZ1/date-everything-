package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = DateALiveMod.MODID)
public class SpiritCombatEvents {

    @SubscribeEvent
    public static void onPlayerAttack(LivingIncomingDamageEvent event) {
        // Ensure the source of the damage is a Player
        if (event.getSource().getEntity() instanceof Player player) {
            ItemStack weapon = player.getMainHandItem();

            // =========================================================
            // PURIFIED INVERSE BUFF EVALUATION
            // =========================================================

            // 1. Sandalphon Bonus (Requires purified Tenka)
            if (weapon.getItem() == DateALiveMod.SANDALPHON_SWORD.get()) {
                if (player.getPersistentData().getBoolean("purified_inverse_sandalphon")) {
                    // Apply a 10% damage increase
                    float originalDamage = event.getAmount();
                    event.setAmount(originalDamage * 1.10F);

                    // Render dark particle effects to visually indicate the purified power
                    if (player.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.DRAGON_BREATH,
                                event.getEntity().getX(),
                                event.getEntity().getY() + 1.0,
                                event.getEntity().getZ(),
                                5, 0.2, 0.2, 0.2, 0);
                    }
                }
            }

            // 2. Metatron Bonus (Requires purified Satan): her feathers are gone, so it's her floating cannons' shots now
            if (event.getSource().getDirectEntity() instanceof AngelEntity cannon && cannon.kind() == Angels.Kind.CANNON) {
                if (player.getPersistentData().getBoolean("purified_inverse_metatron")) {
                    float originalDamage = event.getAmount();
                    event.setAmount(originalDamage * 1.10F);

                    if (player.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                                event.getEntity().getX(),
                                event.getEntity().getY() + 1.0,
                                event.getEntity().getZ(),
                                5, 0.2, 0.2, 0.2, 0.05);
                    }
                }
            }

            // 3. Raphael's lance: a plain hit (not a heavy thrust, whose wind is timed already) sends its spiral of wind
            if (weapon.getItem() == DateALiveMod.RAPHAEL_LANCE.get() && event.getSource().getDirectEntity() == player) RaphaelLance.hit(player);

            // 4. Michael's Key: a golden keyhole flashes on what it strikes, facing you, and turns open
            if (weapon.getItem() == DateALiveMod.MICHAEL_KEY.get() && event.getSource().getDirectEntity() == player
                    && player.level() instanceof ServerLevel sl) {
                net.minecraft.world.entity.LivingEntity target = event.getEntity();
                net.minecraft.world.phys.Vec3 toYou = player.position().subtract(target.position()).multiply(1, 0, 1);
                double len = toYou.length();
                net.minecraft.world.phys.Vec3 at = target.position().add(0, target.getBbHeight() * 0.55, 0)
                        .add(len < 1e-4 ? net.minecraft.world.phys.Vec3.ZERO : toYou.scale((target.getBbWidth() * 0.5 + 0.15) / len));
                AngelEntity.keyhole(sl, at, player.getYRot() + 180);
                sl.playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_OPEN, net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.7F);
            }
        }
    }
}