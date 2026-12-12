package datealive;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.UUID;

@EventBusSubscriber(modid = DateALiveMod.MODID)
public class AffectionDecayHandler {

    // =========================================================
    // 1. ACTIVE DECAY (Player hits the Spirit)
    // =========================================================
    @SubscribeEvent
    public static void onSpiritHurt(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;

        if (entity.getPersistentData().getBoolean("is_spirit_ritual") && entity.getPersistentData().getBoolean("is_sealed")) {
            int currentAffection = entity.getPersistentData().getInt("spirit_affection");
            String ownerUUID = entity.getPersistentData().getString("sealed_by");
            String identity = entity.getPersistentData().getString("spirit_identity");

            // FIX: only blows from a PLAYER cost affection. It used to be a flat 5 for ANY damage (AST lasers, fire, your own
            // area attacks...), so a spirit that fought next to you slowly came to hate you.
            if (!(event.getSource().getEntity() instanceof Player)) return;

            int loss = 5; // Default penalty
            if (event.getSource().getEntity() instanceof Player attacker) {
                if (attacker.getUUID().toString().equals(ownerUUID)) {
                    loss = 30; // Shido hitting his own spirit is a massive betrayal!
                    attacker.displayClientMessage(Component.literal("§cYou struck your sealed Spirit! Affection plummeted!"), true);
                } else {
                    loss = 10; // Another player hit her
                }
            }

            currentAffection -= loss;
            entity.getPersistentData().putInt("spirit_affection", currentAffection);

            ServerPlayer shido = findOwner(entity);

            processAffectionThresholds(entity, currentAffection, identity, shido, event);
        }
    }

    // =========================================================
    // 2. PASSIVE DECAY (Neglect over time)
    // =========================================================
    @SubscribeEvent
    public static void onSpiritTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;

        // Check once per minute (1200 ticks) to save server performance
        if (entity.level().isClientSide() || entity.tickCount % 1200 != 0) return;

        if (entity.getPersistentData().getBoolean("is_spirit_ritual") && entity.getPersistentData().getBoolean("is_sealed")) {

            // Read the timestamps we set in ProcessGift and ProcessDialogue
            long lastGift = entity.getPersistentData().getLong("last_gift_time");
            long lastDialogue = entity.getPersistentData().getLong("last_dialogue_time");
            long currentInteraction = Math.max(lastGift, lastDialogue);
            long lastRecordedInteraction = entity.getPersistentData().getLong("recorded_interaction_time");

            // Initialization right after sealing them for the first time
            if (lastRecordedInteraction == 0) {
                entity.getPersistentData().putLong("recorded_interaction_time", entity.level().getGameTime());
                entity.getPersistentData().putInt("neglect_ticks", 0);
                return;
            }

            // If the player interacted recently, completely reset the neglect timer!
            if (currentInteraction > lastRecordedInteraction) {
                entity.getPersistentData().putInt("neglect_ticks", 0);
                entity.getPersistentData().putLong("recorded_interaction_time", currentInteraction);
                return;
            }

            // Add 1 minute (1200 ticks) to the neglect timer
            int neglectTicks = entity.getPersistentData().getInt("neglect_ticks");
            neglectTicks += 1200;
            entity.getPersistentData().putInt("neglect_ticks", neglectTicks);

            // 3 Minecraft Days = 72,000 ticks. This is the "Grace Period".
            // After 3 days, they lose 5 Affection every 1 Minecraft Day (24,000 ticks).
            if (neglectTicks >= 72000 && neglectTicks % 24000 == 0) {
                int currentAffection = entity.getPersistentData().getInt("spirit_affection");
                currentAffection -= 5;
                entity.getPersistentData().putInt("spirit_affection", currentAffection);

                String ownerUUID = entity.getPersistentData().getString("sealed_by");
                String identity = entity.getPersistentData().getString("spirit_identity");
                ServerPlayer shido = findOwner(entity);

                if (shido != null) {
                    // Send a warning at exactly 50 and 25 affection
                    if (currentAffection == 50 || currentAffection == 25) {
                        shido.sendSystemMessage(Component.literal("§e[WARNING] " + SpiritPersona.name(entity) + " feels neglected... Her affection has dropped to " + currentAffection + "/100. Spend some time with her!"));
                    }
                }

                // Check if the neglect caused them to Invert or go Rogue!
                processAffectionThresholds(entity, currentAffection, identity, shido, null);
            }
        }
    }

    // =========================================================
    // 3. THRESHOLD EVALUATION (Inversions & Rogue Logic)
    // =========================================================
    private static void processAffectionThresholds(LivingEntity entity, int currentAffection, String identity, ServerPlayer shido, LivingIncomingDamageEvent event) {
        if (currentAffection <= -50) {
            InverseRules.Cause cause = event != null ? InverseRules.Cause.BETRAYED : InverseRules.Cause.NEGLECTED;
            boolean inverted = SpiritDeathHandler.forceNpcInversion(entity, shido, "§4[CRITICAL]: " + SpiritPersona.name(entity) + "'s heart was consumed by despair! She has Inverted!", cause);
            if (!inverted && entity.getPersistentData().getBoolean("is_sealed")) {
                executeRogueFallback(entity, identity, shido, event);
            }
        }
        else if (currentAffection < 0 && entity.getPersistentData().getBoolean("is_sealed")) {
            executeRogueFallback(entity, identity, shido, event);
        }
        else if (currentAffection <= 25 && event != null) { // Only spam the critical warning if it was from taking damage
            if (shido != null) {
                shido.displayClientMessage(Component.literal("§e[WARNING] " + SpiritPersona.name(entity) + "'s affection is critically low (" + currentAffection + "/100)! Give her gifts immediately!"), true);
            }
        }
    }

    private static void executeRogueFallback(LivingEntity entity, String identity, ServerPlayer shido, LivingIncomingDamageEvent event) {
        entity.getPersistentData().putBoolean("is_sealed", false);
        entity.getPersistentData().putBoolean("is_rogue", true);
        SpiritPersona.refreshName(entity);

        if (entity instanceof net.minecraft.world.entity.Mob mob) {
            if (event != null && event.getSource().getEntity() instanceof LivingEntity target) {
                mob.setTarget(target); // Target the person who hit her
            } else if (shido != null) {
                mob.setTarget(shido); // If neglected, target her owner out of anger!
            }
        }

        entity.level().playSound(null, entity.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.0F, 0.5F);

        // FIX: also remembered when the owner is offline (he loses her power when he logs in)
        SpiritDeathHandler.loseCorridor(entity, shido, identity);
        if (shido != null) {
            shido.sendSystemMessage(Component.literal("§4[WARNING]: " + SpiritPersona.name(entity) + "'s affection dropped below zero! The seal has broken and she has gone rogue!"));
        }
    }

    // =========================================================
    // 4. MOOD: the ONE place that reacts to a change in affection
    // =========================================================
    /**
     * FIX: gifts and dialogue used to carry their own copy of the "rogue" rules (and decided by looking for the
     * word "Rogue" inside her name). Now they all call this method. It also covers sealed spirits, which the
     * old copies got wrong (they only renamed her and left the seal and the corridor alone).
     *
     * @param actor the player who just gave a gift / talked to her (can be null)
     */
    public static void refreshMood(LivingEntity spirit, Player actor) {
        if (spirit.level().isClientSide()) return;

        int affection = spirit.getPersistentData().getInt("spirit_affection");
        String identity = spirit.getPersistentData().getString("spirit_identity");

        // Sealed spirits follow the stricter rules (the seal can break, she can invert)
        if (spirit.getPersistentData().getBoolean("is_sealed")) {
            processAffectionThresholds(spirit, affection, identity, findOwner(spirit), null);
            return;
        }

        // The name check is only there for spirits that went rogue before the is_rogue flag existed
        boolean rogue = spirit.getPersistentData().getBoolean("is_rogue")
                || (spirit.getCustomName() != null && spirit.getCustomName().getString().contains("Rogue"));

        if (affection >= 0 && rogue) {
            spirit.getPersistentData().putBoolean("is_rogue", false);
            SpiritPersona.refreshName(spirit);
            if (spirit instanceof net.minecraft.world.entity.Mob mob) mob.setTarget(null);
            if (actor != null) actor.sendSystemMessage(Component.literal("§aShe has calmed down and stopped attacking."));
        } else if (affection < 0 && !rogue) {
            spirit.getPersistentData().putBoolean("is_rogue", true);
            SpiritPersona.refreshName(spirit);
            if (actor != null && spirit instanceof net.minecraft.world.entity.Mob mob) mob.setTarget(actor);
            spirit.level().playSound(null, spirit.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.0F, 0.5F);
            if (actor != null) actor.sendSystemMessage(Component.literal("§4[WARNING]: Her affection dropped below zero! She is attacking!"));
        } else if (affection >= 100 && actor != null) {
            actor.sendSystemMessage(Component.literal("§dThe Spirit has warmed up to you! Her Reiryoku is unstable... Seal her now!"));
        }
    }

    // The owner lookup used to be copy-pasted in several places
    private static ServerPlayer findOwner(LivingEntity entity) {
        String ownerUUID = entity.getPersistentData().getString("sealed_by");
        if (ownerUUID.isEmpty() || entity.level().getServer() == null) return null;
        try {
            return entity.level().getServer().getPlayerList().getPlayer(UUID.fromString(ownerUUID));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String capitalize(String text) {
        if (text == null || text.isEmpty()) return "Spirit";
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }
}