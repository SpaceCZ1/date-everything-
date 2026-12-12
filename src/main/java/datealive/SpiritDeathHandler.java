package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = DateALiveMod.MODID)
public class SpiritDeathHandler {

    // FIX: chance (in percent) that a dying spirit drops her crystal. This is now the ONLY place crystals drop
    // from (the old SpiritDropsHandler added a second, random crystal on top of this one).
    private static final int CRYSTAL_DROP_CHANCE_PERCENT = 12;

    @SubscribeEvent
    public static void onEntityDeath(LivingDeathEvent event) {
        LivingEntity deadEntity = event.getEntity();
        if (deadEntity.level().isClientSide()) return;

        // ==========================================
        // 1. PLAYERS DIE NORMALLY (But trigger Grief)
        // ==========================================
        if (deadEntity instanceof Player player) {
            boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();

            // If Shido dies, his sealed Spirits watch it happen and go completely berserk!
            if (isShido) {
                List<LivingEntity> nearbySpirits = player.level().getEntitiesOfClass(
                        LivingEntity.class,
                        player.getBoundingBox().inflate(64.0D),
                        e -> e.getPersistentData().getBoolean("is_spirit_ritual") &&
                                e.getPersistentData().getBoolean("is_sealed") &&
                                player.getUUID().toString().equals(e.getPersistentData().getString("sealed_by"))
                );

                for (LivingEntity spiritMob : nearbySpirits) {
                    forceNpcInversion(spiritMob, (ServerPlayer) player, "§4[WARNING] " + spiritMob.getName().getString() + " watched you die! The grief caused her to Invert!", InverseRules.Cause.OWNER_DIED);
                }
            }

            return; // Players no longer Invert! They just die and respawn.
        }

        // ==========================================
        // 2. NPC SPIRIT INVERSION & CRYSTAL DROPS
        // ==========================================
        if (deadEntity.getPersistentData().getBoolean("is_spirit_ritual")) {
            String identity = deadEntity.getPersistentData().getString("spirit_identity");
            boolean isAlreadyInverse = deadEntity.getPersistentData().getBoolean("is_inverse");
            boolean isSealed = deadEntity.getPersistentData().getBoolean("is_sealed");
            boolean shouldInvert = false;

            // Determine if they should Invert instead of dying (every spirit can, unless the config keeps it to the canon four)
            if (InverseRules.canInvert(identity, isAlreadyInverse, DateALiveConfig.inverseRules())) {
                if (isSealed) {
                    shouldInvert = true; // 100% chance if they are Sealed!
                } else {
                    // 20% chance if they are wild Spacequake Spirits!
                    if (deadEntity.level().random.nextInt(100) < 20) {
                        shouldInvert = true;
                    }
                }
            }

            if (shouldInvert) {
                event.setCanceled(true); // Prevent death!

                ServerPlayer shido = null;
                if (isSealed) {
                    String ownerUUID = deadEntity.getPersistentData().getString("sealed_by");
                    if (ownerUUID != null && !ownerUUID.isEmpty()) {
                        shido = deadEntity.level().getServer().getPlayerList().getPlayer(UUID.fromString(ownerUUID));
                    }
                }

                forceNpcInversion(deadEntity, shido, "§4[CRITICAL WARNING]: You let " + identity.toUpperCase() + " die! Her despair forced an Inversion!", InverseRules.Cause.STRUCK_DOWN);
            } else {
                // NORMAL DEATH: She actually dies.

                // A. Sever the corridor if she was sealed
                if (isSealed) {
                    String ownerUUID = deadEntity.getPersistentData().getString("sealed_by");
                    if (ownerUUID != null && !ownerUUID.isEmpty()) {
                        ServerPlayer shido = deadEntity.level().getServer().getPlayerList().getPlayer(UUID.fromString(ownerUUID));
                        loseCorridor(deadEntity, shido, identity);
                    }
                }

                // B. Chance to drop her Sephira crystal. Demon Kings drop their own Qlipha crystal, so those stay obtainable.
                if (deadEntity.level().random.nextInt(100) < CRYSTAL_DROP_CHANCE_PERCENT) {
                    Item crystalItem = getCrystalItem(identity);
                    if (crystalItem != null) {
                        ItemEntity drop = new ItemEntity(deadEntity.level(), deadEntity.getX(), deadEntity.getY() + 0.5, deadEntity.getZ(), new ItemStack(crystalItem));
                        deadEntity.level().addFreshEntity(drop);
                    }
                }
            }
        }
    }

    // ==========================================
    // HELPER: THE MASTER NPC INVERSION TRIGGER
    // ==========================================
    public static boolean forceNpcInversion(LivingEntity spiritMob, ServerPlayer shido, String warningMessage) {
        return forceNpcInversion(spiritMob, shido, warningMessage, InverseRules.Cause.DESPAIR);
    }

    /** cause: why she fell (her AI is told, so she can talk about it when you try to bring her back). */
    public static boolean forceNpcInversion(LivingEntity spiritMob, ServerPlayer shido, String warningMessage, InverseRules.Cause cause) {
        String identity = spiritMob.getPersistentData().getString("spirit_identity");

        // 1-2. Flip identity and stats, heal to full. InverseService: the canon four change into their inverse form;
        //      every other spirit keeps her angel but turns dark and stronger.
        if (!InverseService.becomeDemonKing(spiritMob, cause)) return false;
        String inverseForm = spiritMob.getPersistentData().getString("spirit_identity");

        // 3. Physically Equip Dark Armor (the canon four have their own)
        if (!inverseForm.equals(identity)) equipDemonKingArmor(spiritMob, inverseForm);

        // 4. Shatter the Seal and Target Shido!
        if (spiritMob.getPersistentData().getBoolean("is_sealed")) {
            spiritMob.getPersistentData().putBoolean("is_sealed", false);
            if (shido != null) {
                severCorridor(shido, identity); // Rips the power away from Shido
                shido.sendSystemMessage(Component.literal(warningMessage));

                // Aggro Shido immediately for revenge!
                if (spiritMob instanceof net.minecraft.world.entity.Mob mob) {
                    mob.setTarget(shido);
                }
            } else {
                // FIX: her owner is offline, so remember the loss for when he logs in
                loseCorridor(spiritMob, null, identity);
            }
        }

        // 5. Cinematic Dark Spacequake
        triggerInverseEffects(spiritMob);

        // 6. The AST notice a Demon King
        if (spiritMob.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            AstRaidService.raiseNear(sl, spiritMob.blockPosition(), 64, AstAlert.Cause.DEMON_KING);
        }
        return true;
    }

    private static Item getCrystalItem(String angel) {
        return switch (angel.toLowerCase()) {
            case "sandalphon" -> DateALiveMod.CRYSTAL_SANDALPHON.get();
            case "zafkiel" -> DateALiveMod.CRYSTAL_ZAFKIEL.get();
            case "camael" -> DateALiveMod.CRYSTAL_CAMAEL.get();
            case "zadkiel" -> DateALiveMod.CRYSTAL_ZADKIEL.get();
            case "raphael" -> DateALiveMod.CRYSTAL_RAPHAEL.get();
            case "gabriel" -> DateALiveMod.CRYSTAL_GABRIEL.get();
            case "haniel" -> DateALiveMod.CRYSTAL_HANIEL.get();
            case "metatron" -> DateALiveMod.CRYSTAL_METATRON.get();
            case "rasiel" -> DateALiveMod.CRYSTAL_RASIEL.get();
            case "michael" -> DateALiveMod.CRYSTAL_MICHAEL.get();
            // FIX: the Demon King crystals (only the old random handler ever dropped these)
            case "nahemah" -> DateALiveMod.CRYSTAL_NAHEMAH.get();
            case "satan" -> DateALiveMod.CRYSTAL_SATAN.get();
            case "beelzebub" -> DateALiveMod.CRYSTAL_BEELZEBUB.get();
            case "lucifugus" -> DateALiveMod.CRYSTAL_LUCIFUGUS.get();
            default -> null;
        };
    }

    private static void triggerInverseEffects(LivingEntity entity) {
        Level level = entity.level();
        if (!level.isClientSide()) {
            // Creates a massive non-destructive dark explosion!
            level.explode(null, entity.getX(), entity.getY(), entity.getZ(), 8.0F, Level.ExplosionInteraction.NONE);

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SQUID_INK, entity.getX(), entity.getY() + 1.0, entity.getZ(), 300, 3.0, 3.0, 3.0, 0.2);
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, entity.getX(), entity.getY() + 1.0, entity.getZ(), 100, 2.0, 2.0, 2.0, 0.1);
                // The Jumpscare ghost particle
                serverLevel.sendParticles(ParticleTypes.ELDER_GUARDIAN, entity.getX(), entity.getY() + 1.0, entity.getZ(), 1, 0.0, 0.0, 0.0, 0.0);

                net.minecraft.world.entity.LightningBolt lightning = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(level);
                if (lightning != null) {
                    lightning.moveTo(entity.position());
                    level.addFreshEntity(lightning);
                }
            }
            level.playSound(null, entity.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 5.0F, 0.5F);
        }
    }

    private static void equipDemonKingArmor(LivingEntity entity, String inverseForm) {
        switch (inverseForm) {
            case "nahemah":
                entity.setItemSlot(EquipmentSlot.HEAD, new ItemStack(DateALiveMod.NAHEMAH_HELMET.get()));
                entity.setItemSlot(EquipmentSlot.CHEST, new ItemStack(DateALiveMod.NAHEMAH_CHESTPLATE.get()));
                entity.setItemSlot(EquipmentSlot.LEGS, new ItemStack(DateALiveMod.NAHEMAH_LEGGINGS.get()));
                entity.setItemSlot(EquipmentSlot.FEET, new ItemStack(DateALiveMod.NAHEMAH_BOOTS.get()));
                entity.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(DateALiveMod.NAHEMAH_SWORD.get()));
                break;
            case "satan":
                entity.setItemSlot(EquipmentSlot.HEAD, new ItemStack(DateALiveMod.SATAN_HELMET.get()));
                entity.setItemSlot(EquipmentSlot.CHEST, new ItemStack(DateALiveMod.SATAN_CHESTPLATE.get()));
                entity.setItemSlot(EquipmentSlot.LEGS, new ItemStack(DateALiveMod.SATAN_LEGGINGS.get()));
                entity.setItemSlot(EquipmentSlot.FEET, new ItemStack(DateALiveMod.SATAN_BOOTS.get()));
                // (no weapon: Satan's dark cannons only appear in her skills)
                break;
            case "beelzebub":
                entity.setItemSlot(EquipmentSlot.HEAD, new ItemStack(DateALiveMod.BEELZEBUB_HELMET.get()));
                entity.setItemSlot(EquipmentSlot.CHEST, new ItemStack(DateALiveMod.BEELZEBUB_CHESTPLATE.get()));
                entity.setItemSlot(EquipmentSlot.LEGS, new ItemStack(DateALiveMod.BEELZEBUB_LEGGINGS.get()));
                entity.setItemSlot(EquipmentSlot.FEET, new ItemStack(DateALiveMod.BEELZEBUB_BOOTS.get()));
                // (no weapon: Beelzebub's dark book only appears in her skills)
                break;
            case "lucifugus":
                entity.setItemSlot(EquipmentSlot.HEAD, new ItemStack(DateALiveMod.LUCIFUGUS_HELMET.get()));
                entity.setItemSlot(EquipmentSlot.CHEST, new ItemStack(DateALiveMod.LUCIFUGUS_CHESTPLATE.get()));
                entity.setItemSlot(EquipmentSlot.LEGS, new ItemStack(DateALiveMod.LUCIFUGUS_LEGGINGS.get()));
                entity.setItemSlot(EquipmentSlot.FEET, new ItemStack(DateALiveMod.LUCIFUGUS_BOOTS.get()));
                entity.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(DateALiveMod.LUCIFUGUS_SABER.get()));
                break;
        }
    }

    public static void severCorridor(ServerPlayer shido, String lostIdentity) {
        // FIX: only ONE corridor to this spirit is lost (the same spirit can be sealed twice), and her power only goes when
        // no corridor to her is left. It used to remove every entry of that name at once.
        java.util.List<String> entries = new java.util.ArrayList<>();
        for (String s : shido.getData(DateALiveMod.SEALED_SPIRITS).split(",")) {
            if (!s.trim().isEmpty()) entries.add(s.trim());
        }
        entries.remove(lostIdentity);
        String updatedSealed = String.join(",", entries);
        shido.setData(DateALiveMod.SEALED_SPIRITS, updatedSealed);

        if (updatedSealed.isEmpty()) {
            shido.setData(DateALiveMod.SPIRIT_TYPE, "none");
        }

        SpiritStats.updateShidoStats(shido);
        if (entries.contains(lostIdentity)) {
            shido.sendSystemMessage(Component.literal("§4[WARNING]: A Corridor to " + lostIdentity.toUpperCase() + " has been shattered! Another one is still open, so her power stays."));
        } else {
            shido.sendSystemMessage(Component.literal("§4[WARNING]: Despair has shattered the Corridor to " + lostIdentity.toUpperCase() + "! Her power is gone!"));
        }
    }

    // FIX: when a sealed spirit was lost while her owner was OFFLINE, nothing could remove the corridor, so he kept her power
    // forever. Now the loss is remembered (PendingCorridorLosses) and applied when he logs in.
    public static void loseCorridor(LivingEntity spirit, ServerPlayer owner, String identity) {
        if (owner != null) {
            severCorridor(owner, identity);
            return;
        }
        String ownerUUID = spirit.getPersistentData().getString("sealed_by");
        if (ownerUUID.isEmpty() || spirit.level().getServer() == null) return;
        try {
            PendingCorridorLosses.get(spirit.level().getServer()).add(UUID.fromString(ownerUUID), identity);
        } catch (IllegalArgumentException ignored) {
            // not a valid UUID: nothing to remember
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getServer() == null) return;
        for (String identity : PendingCorridorLosses.get(player.getServer()).take(player.getUUID())) {
            severCorridor(player, identity);
        }
    }
}