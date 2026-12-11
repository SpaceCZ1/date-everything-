package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Raphael's lance: each thrust sends a spiral of wind ahead ({@link LanceWind}) that hurts and pushes back what it catches.
 * A heavy thrust (first person) is timed from the swing the client reports, to go as the blow lands; a plain hit (third person)
 * sends it at once. SERVER side.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class RaphaelLance {
    private RaphaelLance() {}

    static final String WIND_AT = "datealive_lance_wind_at";
    /** True while the wind deals its damage (so its own hits don't send more wind). */
    private static boolean blowing;

    /** A heavy thrust started: its wind goes as the blow lands. */
    static void thrust(ServerPlayer player, int combo) {
        player.getPersistentData().putLong(WIND_AT, player.level().getGameTime() + LanceWind.delay(combo));
    }

    /** A plain hit with the lance (not a heavy thrust): its wind goes now. */
    static void hit(Player player) {
        if (blowing || !(player instanceof ServerPlayer sp)) return;
        long now = player.level().getGameTime(), last = player.getPersistentData().getLong(SpiritWeaponSwingPayload.LAST_RELAY);
        if (now >= last && now - last <= SpiritWeaponStyle.LANCE.ticks + 5) return;     // a heavy thrust: its wind is already on its way
        blow(sp);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        long at = player.getPersistentData().getLong(WIND_AT);
        if (at <= 0 || player.level().getGameTime() < at) return;
        player.getPersistentData().remove(WIND_AT);
        if (player.isAlive() && SpiritWeapons.style(player.getMainHandItem()) == SpiritWeaponStyle.LANCE) blow(player);
    }

    /** The wind: a coil of air ahead of you, a gust, and what it catches is hurt and thrown back. */
    static void blow(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition(), look = player.getViewVector(1.0F);
        for (double[] p : LanceWind.coil(look.x, look.y, look.z, 0.25)) {
            level.sendParticles(ParticleTypes.CLOUD, eye.x + p[0], eye.y + p[1] - 0.2, eye.z + p[2], 1, 0, 0, 0, 0.01);
        }
        Vec3 end = eye.add(look.scale(LanceWind.REACH));
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, end.x, end.y - 0.2, end.z, 1, 0, 0, 0, 0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 1.0F, 1.6F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.4F);
        int power = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        boolean shido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        AABB box = new AABB(eye, end).inflate(LanceWind.RADIUS);
        blowing = true;
        try {
            for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (t == player || t.isAlliedTo(player)) continue;
                Vec3 c = t.position().add(0, t.getBbHeight() * 0.5, 0).subtract(eye);
                if (!LanceWind.catches(c.x, c.y, c.z, look.x, look.y, look.z)) continue;
                t.hurt(level.damageSources().playerAttack(player), LanceWind.damage(power, shido));
                t.push(look.x * LanceWind.PUSH, 0.25 + Math.max(0, look.y) * 0.4, look.z * LanceWind.PUSH);
                t.hurtMarked = true;
            }
        } finally {
            blowing = false;
        }
    }
}
