package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The containment field (the rules are in AstCapture). While it stands she cannot move or be hurt; your hits on her go
 * into the field. Break it in time and she is free; if it finishes, the AST take her to a camp (AstCampService).
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class AstCaptureService {
    private AstCaptureService() {}

    private static final class Hold {
        final UUID spirit, owner, squad;
        final ServerLevel level;
        final AstCapture.Field field;

        Hold(UUID spirit, UUID owner, UUID squad, ServerLevel level, AstCapture.Field field) {
            this.spirit = spirit;
            this.owner = owner;
            this.squad = squad;
            this.level = level;
            this.field = field;
        }
    }

    private static final Map<UUID, Hold> FIELDS = new HashMap<>();

    /** The server stopped (in single player: you left the world): its AST capture fields are forgotten (each one holds on to its world) (docs/38). */
    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        FIELDS.clear();
    }

    /** The AST deploy the field on her. False if she is already in one. */
    public static boolean start(LivingEntity spirit, UUID owner, UUID squad) {
        if (FIELDS.containsKey(spirit.getUUID()) || !(spirit.level() instanceof ServerLevel level)) return false;
        Hold hold = new Hold(spirit.getUUID(), owner, squad, level, new AstCapture.Field(level.getGameTime()));
        FIELDS.put(spirit.getUUID(), hold);
        holdStill(spirit);
        level.playSound(null, spirit.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.5F, 0.6F);
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(owner);
        if (p != null) {
            p.sendSystemMessage(Component.literal("§c[AST] Containment field on " + SpiritPersona.name(spirit) + "! Hit it (hit her) to break it before it seals: "
                    + AstCapture.FIELD_TICKS / 20 + " seconds!"));
        }
        return true;
    }

    public static boolean contained(LivingEntity spirit) {
        return FIELDS.containsKey(spirit.getUUID());
    }

    private static void holdStill(LivingEntity spirit) {
        if (spirit instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        spirit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 10, false, false));
    }

    /** Inside the field she takes no damage; the player's hits wear the field down instead. */
    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        Hold hold = FIELDS.get(event.getEntity().getUUID());
        if (hold == null) return;
        event.setCanceled(true);
        if (!(event.getSource().getEntity() instanceof Player)) return;
        LivingEntity spirit = event.getEntity();
        hold.level.sendParticles(ParticleTypes.ENCHANTED_HIT, spirit.getX(), spirit.getY() + 1, spirit.getZ(), 10, 0.5, 0.8, 0.5, 0.1);
        if (hold.field.hit(event.getAmount())) {
            FIELDS.remove(hold.spirit);
            if (event.getSource().getEntity() instanceof ServerPlayer breaker) ModAdvancements.award(breaker, "field_broken");
            hold.level.playSound(null, spirit.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.5F, 0.8F);
            hold.level.sendParticles(ParticleTypes.END_ROD, spirit.getX(), spirit.getY() + 1, spirit.getZ(), 40, 0.8, 1.0, 0.8, 0.1);
            spirit.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
            ServerPlayer owner = hold.level.getServer().getPlayerList().getPlayer(hold.owner);
            if (owner != null) owner.displayClientMessage(Component.literal("§aYou broke the containment field! " + SpiritPersona.name(spirit) + " is free."), true);
        }
    }

    /** She can't pick a target while held. */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && FIELDS.containsKey(event.getEntity().getUUID())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 5 != 0 || FIELDS.isEmpty()) return;
        for (Hold hold : new ArrayList<>(FIELDS.values())) {
            Entity e = hold.level.getEntity(hold.spirit);
            if (!(e instanceof LivingEntity spirit) || !spirit.isAlive()) {
                FIELDS.remove(hold.spirit);
                continue;
            }
            long now = hold.level.getGameTime();
            holdStill(spirit);
            for (int i = 0; i < 8; i++) {                     // the cage of light
                double a = (now / 5.0 + i) * Math.PI / 4;
                hold.level.sendParticles(ParticleTypes.END_ROD, spirit.getX() + Math.cos(a) * 1.2, spirit.getY() + (i % 3) * 0.8,
                        spirit.getZ() + Math.sin(a) * 1.2, 1, 0, 0, 0, 0);
            }
            ServerPlayer owner = server.getPlayerList().getPlayer(hold.owner);
            if (hold.field.done(now)) {
                FIELDS.remove(hold.spirit);
                AstCampService.takeToCamp(hold.level, spirit, hold.owner);
                continue;
            }
            if (owner != null && server.getTickCount() % 20 == 0) {
                owner.displayClientMessage(Component.literal("§cContainment field: " + hold.field.secondsLeft(now) + "s · strength "
                        + (int) Math.ceil(hold.field.hp()) + " · hit it!"), true);
            }
        }
    }

    /** For tests. */
    static AstCapture.Field fieldOf(UUID spirit) {
        Hold h = FIELDS.get(spirit);
        return h == null ? null : h.field;
    }
}
