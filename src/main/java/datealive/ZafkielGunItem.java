package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;


// We extend SpiritWeaponItem so it still functions as a melee sword if you left-click!
public class ZafkielGunItem extends SpiritWeaponItem {
    private final boolean isMusket;

    public ZafkielGunItem(Tier tier, Properties properties, boolean isMusket) {
        super(tier, properties);
        this.isMusket = isMusket;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // 1. Safety Check: Only transformed Spirits or Shido can fire the guns
        if (!player.getData(DateALiveMod.IS_TRANSFORMED) && player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty()) {
            return InteractionResultHolder.pass(stack);
        }

        int cost = isMusket ? 4 : 2; // Musket hits harder, so it costs slightly more Reiryoku
        String skill = isMusket ? "Summon Musket" : "Summon Pistol";
        if (!SpiritProgress.canPay(player, cost, skill)) return InteractionResultHolder.fail(stack);

        if (!level.isClientSide()) {
            // Deduct Reiryoku & fire
            SpiritProgress.pay(player, cost, skill);
            fireGun(level, player, player.getViewVector(1.0F));

            // Weapon Cooldowns (Pistol = 4 ticks, Musket = 15 ticks)
            player.getCooldowns().addCooldown(this, isMusket ? 15 : 4);

            // everyone around sees your arms kick with the shot (your own game sees the cooldown start)
            if (player instanceof ServerPlayer sp) {
                PacketDistributor.sendToPlayersTrackingEntity(sp, new SpiritWeaponSwingSyncPayload(sp.getId(), SpiritWeaponSwingSyncPayload.SHOT, 0));
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    // === NEW: AI & NPC SHOOTING BRIDGE ===
    // Allows Kurumi Boss, Skeleton Clones, or AST to fire Zafkiel guns at a target
    public void fireAtTarget(Level level, LivingEntity shooter, LivingEntity target) {
        Vec3 direction = target.position().add(0, target.getEyeHeight() / 2.0, 0)
                .subtract(shooter.position().add(0, shooter.getEyeHeight(), 0)).normalize();
        fireGun(level, shooter, direction);
    }

    // === UNIVERSAL HITSCAN GUN ENGINE ===
    public void fireGun(Level level, LivingEntity shooter, Vec3 lookVec) {
        if (level.isClientSide()) return;

        // 1. Play Gunfire Sound
        level.playSound(null, shooter.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.HOSTILE, isMusket ? 1.0F : 0.5F, isMusket ? 1.5F : 2.0F);

        // 2. Calculate Hitscan Raycast
        Vec3 eyePos = shooter.getEyePosition();
        double range = isMusket ? 40.0 : 20.0; // Musket shoots twice as far

        // 3. Draw Bullet Trail Particles
        if (level instanceof ServerLevel serverLevel) {
            for (double d = 0; d < range; d += 1.0) {
                Vec3 p = eyePos.add(lookVec.scale(d));
                serverLevel.sendParticles(ParticleTypes.SMOKE, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                if (d % 2 == 0) {
                    serverLevel.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                }
            }
        }

        // 4. Hit Detection (below, with BeamTargeting)

        // Calculate Damage
        float damage = isMusket ? 12.0F : 6.0F;

        if (shooter instanceof Player player) {
            boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
            int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
            damage *= (powerMultiplier / 4.0F);
            if (isShido) damage *= 0.5F;
        }

        // FIX: the NEAREST target on the line of fire, and a wall stops the bullet. It used to be a wide cone that ignored
        // walls and hit whoever was first in a list.
        LivingEntity target = BeamTargeting.findFirst(shooter, lookVec, range, 1.0D);
        if (target != null) {
            target.hurt(level.damageSources().magic(), damage);
            target.invulnerableTime = 0; // Reset I-frames for rapid-fire capability
        }
    }
}