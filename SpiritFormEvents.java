package datealive;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = DateALiveMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class SpiritFormEvents {

    // === CUSTOM ATTRIBUTE IDs FOR BUFFS ===
    public static final ResourceLocation MALAKH_SPEED_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "malakh_speed");
    public static final ResourceLocation GABRIEL_DMG_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "gabriel_dmg");
    public static final ResourceLocation GABRIEL_SPEED_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "gabriel_speed");
    public static final ResourceLocation GABRIEL_ARMOR_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "gabriel_armor");

    @SubscribeEvent
    public static void onIncomingDamage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (player.level().isClientSide() || !player.isAlive()) return;

            // === RASIEL & HANIEL PASSIVE: AUTO-DODGE ===
            if (player.getData(DateALiveMod.RASIEL_DODGE_ACTIVE) || player.getData(DateALiveMod.HANIEL_DODGE_ACTIVE)) {
                int dodgeCost = 15; // Burst drain per hit dodged!

                String dodgeSkill = player.getData(DateALiveMod.RASIEL_DODGE_ACTIVE) ? "Future Entry (Dodge)" : "Mirror Shield (Dodge)";
                if (player.isCreative() || SpiritProgress.drain(player, dodgeCost, dodgeSkill)) {   // her efficiency, and experience
                    event.setCanceled(true);
                    // the broom's mirror flashes, or the book writes the hit away
                    if (player.getData(DateALiveMod.HANIEL_DODGE_ACTIVE)) AngelEntity.act(player, Angels.Kind.BROOM, "shine");
                    if (player.getData(DateALiveMod.RASIEL_DODGE_ACTIVE)) AngelEntity.act(player, Angels.Kind.BOOK, "write");
                    if (player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.5, 0.5, 0.5, 0.05);
                        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.5, 0.5, 0.5, 0.1);
                        player.level().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.5F);
                    }
                    return;
                } else {
                    player.setData(DateALiveMod.RASIEL_DODGE_ACTIVE, false);
                    player.setData(DateALiveMod.HANIEL_DODGE_ACTIVE, false);
                    player.displayClientMessage(Component.literal("§c[Auto-Dodge] Reiryoku depleted! Reality rewrite failed!"), true);
                }
            }

            // === METATRON PASSIVE: AUTO-DODGE ===
            boolean isTransformed = player.getData(DateALiveMod.IS_TRANSFORMED);
            boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();

            if (isTransformed || isShido) {
                String spiritType = player.getData(DateALiveMod.SPIRIT_TYPE);
                String sealedList = player.getData(DateALiveMod.SEALED_SPIRITS);
                String secondarySpirit = player.getData(DateALiveMod.SECONDARY_SPIRIT_TYPE);
                String thirdSpirit = player.getData(DateALiveMod.TERTIARY_SPIRIT_TYPE);

                if (spiritType.equals("metatron") || secondarySpirit.equals("metatron") || thirdSpirit.equals("metatron") || sealedList.contains("metatron")) {
                    long currentTick = player.level().getGameTime();
                    long dodgeCd = player.getPersistentData().getLong("metatron_dodge_cd");

                    if (currentTick > dodgeCd) {
                        event.setCanceled(true);
                        net.minecraft.world.phys.Vec3 look = player.getViewVector(1.0F);
                        double tpX = player.getX() - look.x * 6.0;
                        double tpY = player.getY() + 0.5;
                        double tpZ = player.getZ() - look.z * 6.0;

                        if (player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.5, 1.0, 0.5, 0.1);
                            player.level().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.5F);
                        }

                        player.teleportTo(tpX, tpY, tpZ);
                        player.displayClientMessage(Component.literal("§e[Passive] Metatron Auto-Dodge activated!"), true);
                        player.getPersistentData().putLong("metatron_dodge_cd", currentTick + 100);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !player.isAlive()) return;

        long currentTick = player.level().getGameTime();

        // ===================================================
        // === UNIVERSAL AURA CLEANUP ENGINE =================
        // ===================================================
        long gabrielTimeout = player.getPersistentData().getLong("gabriel_aura_timeout");
        if (gabrielTimeout > 0 && currentTick > gabrielTimeout) {
            AttributeInstance dmg = player.getAttribute(Attributes.ATTACK_DAMAGE);
            AttributeInstance spd = player.getAttribute(Attributes.MOVEMENT_SPEED);
            AttributeInstance arm = player.getAttribute(Attributes.ARMOR);
            if (dmg != null) dmg.removeModifier(GABRIEL_DMG_ID);
            if (spd != null) spd.removeModifier(GABRIEL_SPEED_ID);
            if (arm != null) arm.removeModifier(GABRIEL_ARMOR_ID);
            player.getPersistentData().putLong("gabriel_aura_timeout", 0);
        }

        // === ZAFKIEL BULLET CLEANUP ENGINE ===
        long alephTimeout = player.getPersistentData().getLong("aleph_timeout");
        if (alephTimeout > 0 && currentTick > alephTimeout) {
            AttributeInstance spd = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (spd != null) spd.removeModifier(AbilityExecutor.ALEPH_SPEED_ID);
            player.getPersistentData().putLong("aleph_timeout", 0);
        }

        long betTimeout = player.getPersistentData().getLong("bet_timeout");
        if (betTimeout > 0 && currentTick > betTimeout) {
            AttributeInstance spd = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (spd != null) spd.removeModifier(AbilityExecutor.BET_SLOW_ID);
            player.getPersistentData().putLong("bet_timeout", 0);
        }

        long zayinTimeout = player.getPersistentData().getLong("zayin_timeout");
        if (zayinTimeout > 0 && currentTick > zayinTimeout) {
            AttributeInstance spd = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (spd != null) spd.removeModifier(AbilityExecutor.ZAYIN_FREEZE_ID);
            player.getPersistentData().putLong("zayin_timeout", 0);
        }

        boolean isTransformed = player.getData(DateALiveMod.IS_TRANSFORMED);
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();

        // FIX: older saves have a Shido whose SPIRIT_TYPE was set to his first spirit. A Shido's power comes from his sealed list only.
        if (isShido && !player.getData(DateALiveMod.SPIRIT_TYPE).equals("none")) {
            player.setData(DateALiveMod.SPIRIT_TYPE, "none");
        }

        // ===================================================
        // === AST "WANTED" REINFORCEMENTS SYSTEM ============
        // ===================================================
        if (isTransformed && player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            if (serverLevel.dimension() == net.minecraft.world.level.Level.OVERWORLD) {
                int astTimer = player.getPersistentData().getInt("ast_wanted_timer");

                // Initialize timer to 3 minutes (3600 ticks) when you transform
                if (astTimer <= 0) {
                    astTimer = 3600;
                } else {
                    astTimer--;

                    // Wave deploys when timer hits 1
                    if (astTimer == 1) {
                        int squadSize = 2 + serverLevel.random.nextInt(3); // Drops 2 to 4 AST soldiers

                        for (int i = 0; i < squadSize; i++) {
                            AstSoldierEntity ast = DateALiveMod.AST_SOLDIER.get().create(serverLevel);
                            if (ast != null) {
                                // Spawn them clustered 25 blocks directly above you
                                double offsetX = (serverLevel.random.nextDouble() - 0.5) * 16.0;
                                double offsetZ = (serverLevel.random.nextDouble() - 0.5) * 16.0;
                                ast.setPos(player.getX() + offsetX, player.getY() + 25.0, player.getZ() + offsetZ);
                                // FIX: finalizeSpawn gives the soldier its gear, its class and its attack goals (without it they just floated around).
                                ast.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(ast.blockPosition()), net.minecraft.world.entity.MobSpawnType.EVENT, null);

                                // Instantly lock onto the Spirit
                                ast.setTarget(player);
                                serverLevel.addFreshEntity(ast);

                                serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, ast.getX(), ast.getY(), ast.getZ(), 20, 1.0, 1.0, 1.0, 0.1);
                            }
                        }

                        player.displayClientMessage(Component.literal("§c[WARNING] High Reiryoku signature detected. AST Reinforcements are engaging!"), true);
                        serverLevel.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.WITHER_SPAWN, net.minecraft.sounds.SoundSource.HOSTILE, 0.5F, 1.5F);

                        // Reset timer for the next wave
                        astTimer = 3600;
                    }
                }
                player.getPersistentData().putInt("ast_wanted_timer", astTimer);
            }
        } else {
            // De-escalation Phase: If you revert to human form
            if (player.getPersistentData().getInt("ast_wanted_timer") > 0) {
                player.getPersistentData().putInt("ast_wanted_timer", 0);
                player.displayClientMessage(Component.literal("§8[System] Reiryoku signature vanished. Evading AST radar."), true);

                // Clear AST tracking. Any AST fighting you instantly lose their target
                java.util.List<AstSoldierEntity> nearbyAst = player.level().getEntitiesOfClass(AstSoldierEntity.class, player.getBoundingBox().inflate(50.0D));
                for (AstSoldierEntity ast : nearbyAst) {
                    if (ast.getTarget() == player) {
                        ast.setTarget(null);
                    }
                }
            }
        }

        if (isTransformed || isShido) {
            String spiritType = player.getData(DateALiveMod.SPIRIT_TYPE);
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(20.0F);

            // ===================================================
            // === MAL'AKH FLIGHT MANAGER ========================
            // ===================================================
            int flightTicks = player.getPersistentData().getInt("malakh_flight_ticks");
            if (flightTicks > 0) {
                player.getPersistentData().putInt("malakh_flight_ticks", flightTicks - 1);

                if (!player.getAbilities().mayfly) {
                    player.getAbilities().mayfly = true;
                    player.onUpdateAbilities();
                }

                if (flightTicks == 1) {
                    AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
                    if (speedAttr != null) speedAttr.removeModifier(MALAKH_SPEED_ID);

                    player.getAbilities().setFlyingSpeed(0.05F);
                    if (!player.isCreative() && !player.isSpectator()) {
                        player.getAbilities().mayfly = false;
                        player.getAbilities().flying = false;
                        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 100, 0, false, false));
                        player.displayClientMessage(Component.literal("§cMal'akh flight formation ended."), true);
                    }
                    player.onUpdateAbilities();
                }
            }
            // ===================================================
            // === ZAFKIEL PASSIVES: TIME DRAIN & DEVOURING CASTLE
            // ===================================================
            if (spiritType.equals("zafkiel") || player.getData(DateALiveMod.SEALED_SPIRITS).contains("zafkiel")) {
                int zafkielTime = player.getData(DateALiveMod.ZAFKIEL_TIME);
                boolean devouringActive = player.getData(DateALiveMod.DEVOURING_TIME_ACTIVE);

                if (isTransformed) {
                    if (player.tickCount % 100 == 0) { // 100 times slower!
                        zafkielTime--;
                        if (zafkielTime <= 0) {
                            if (!player.isCreative()) {
                                player.hurt(player.level().damageSources().magic(), 1000.0F); // Time is up. Instant Death.
                                player.displayClientMessage(Component.literal("§4Your time has run out..."), true);
                                player.setData(DateALiveMod.DEVOURING_TIME_ACTIVE, false);
                            }
                            zafkielTime = 0;
                        }
                    }
                }

                // 2. City of Devouring Time Logic
                if (devouringActive && zafkielTime > 0) {
                    int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
                    double radius = 15.0 + (5.0 * powerMultiplier);
                    if (isShido) radius *= 0.6;

                    if (player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                        // Draw a massive shadow dome
                        // FIX: every particle here is a packet to every nearby player. 40 of them EVERY tick was a lot of network traffic for
                        // one spirit, so the dome is drawn every 4th tick (60 particles) instead.
                        for (int i = 0; i < (player.tickCount % 4 == 0 ? 60 : 0); i++) {
                            double theta = 2 * Math.PI * serverLevel.random.nextDouble();
                            double phi = Math.acos(2 * serverLevel.random.nextDouble() - 1);
                            double x = player.getX() + radius * Math.sin(phi) * Math.cos(theta);
                            double y = player.getY() + 1.0 + radius * Math.cos(phi);
                            double z = player.getZ() + radius * Math.sin(phi) * Math.sin(theta);
                            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SQUID_INK, x, y, z, 1, 0, 0, 0, 0);
                        }
                        if (player.tickCount % 40 == 0) serverLevel.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.AMBIENT_CAVE.value(), net.minecraft.sounds.SoundSource.PLAYERS, 2.0F, 0.5F);
                    }

                    // Siphon Life from everyone inside
                    if (player.tickCount % 20 == 0) {
                        net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().inflate(radius);
                        java.util.List<net.minecraft.world.entity.LivingEntity> victims = player.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

                        int stolenTime = 0;
                        for (net.minecraft.world.entity.LivingEntity victim : victims) {
                            if (victim != player && !victim.isAlliedTo(player)) {
                                victim.hurt(player.level().damageSources().magic(), 1.0F); // Sluggish shadow damage
                                victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                                victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 40, 2));
                                stolenTime += 60; // Steals 3 seconds of Time per victim per second!
                            }
                        }
                        // Add the stolen time back to her pool!
                        zafkielTime = Math.min(12000, zafkielTime + stolenTime);
                    }
                }

                // FIX: only write when the value really changed (this used to be written, and so possibly sent to the client, every tick)
                if (zafkielTime != player.getData(DateALiveMod.ZAFKIEL_TIME)) {
                    player.setData(DateALiveMod.ZAFKIEL_TIME, zafkielTime);
                }
            }

            // ===================================================
            // === REIRYOKU & CONTINUOUS ABILITY DRAIN ===========
            // ===================================================
            int currentReiryoku = ReiryokuPool.get(player);                    // or Tensura's magicules (docs/41)
            int maxReiryoku = ReiryokuPool.max(player);

            if (player.isCreative()) {
                // FIX: only write when it is not full yet (creative players wrote it every tick)
                if (currentReiryoku != maxReiryoku) ReiryokuPool.fill(player);
                currentReiryoku = maxReiryoku;
            }

            String activeSong = player.getData(DateALiveMod.ACTIVE_SONG);
            boolean rasielDodgeActive = player.getData(DateALiveMod.RASIEL_DODGE_ACTIVE);
            boolean hanielDodgeActive = player.getData(DateALiveMod.HANIEL_DODGE_ACTIVE);
            boolean isDraining = (!activeSong.equals("none") || rasielDodgeActive || hanielDodgeActive);

            if (isDraining) {
                if (player.tickCount % 20 == 0 && !player.level().isClientSide()) {
                    int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
                    int drainPerSecond = 0;

                    if (!activeSong.equals("none")) {
                        int songCost = switch (activeSong) {
                            case "March" -> 1 * powerMultiplier;
                            case "Requiem" -> 2 * powerMultiplier;
                            case "Fantasia" -> 5 * powerMultiplier;
                            default -> 0;
                        };
                        if (isShido) songCost = Math.max(1, songCost / 2);
                        drainPerSecond += songCost;
                    }

                    if (rasielDodgeActive || hanielDodgeActive) {
                        int dodgeCost = 1 * powerMultiplier;
                        if (isShido) dodgeCost = Math.max(1, dodgeCost / 2);
                        drainPerSecond += dodgeCost;
                    }

                    String drainSkill = !activeSong.equals("none") ? activeSong : rasielDodgeActive ? "Future Entry (Dodge)" : "Mirror Shield (Dodge)";
                    if (!player.isCreative() && !SpiritProgress.drain(player, drainPerSecond, drainSkill)) {   // her efficiency, and experience
                        if (!activeSong.equals("none")) {
                            player.setData(DateALiveMod.ACTIVE_SONG, "none");
                            player.displayClientMessage(Component.literal("§c[Music Stopped] You ran out of Reiryoku!"), true);
                        }
                        if (rasielDodgeActive || hanielDodgeActive) {
                            player.setData(DateALiveMod.RASIEL_DODGE_ACTIVE, false);
                            player.setData(DateALiveMod.HANIEL_DODGE_ACTIVE, false);
                            player.displayClientMessage(Component.literal("§c[Auto-Dodge] You ran out of Reiryoku! Deactivated."), true);
                        }
                    } else {

                        // Keep the angels these toggles hold out (called back if they went: a relog, a trip through a portal)
                        if (hanielDodgeActive) AngelEntity.keep(player, Angels.Kind.BROOM);
                        if (rasielDodgeActive) AngelEntity.keep(player, Angels.Kind.BOOK);
                        if (!activeSong.equals("none")) AngelEntity.keep(player, Angels.Kind.ORGAN);

                        // Ambient Particles for Toggles
                        if (rasielDodgeActive || hanielDodgeActive) {
                            net.minecraft.server.level.ServerLevel serverLevel = (net.minecraft.server.level.ServerLevel) player.level();
                            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.0, player.getZ(), 2, 0.5, 0.5, 0.5, 0.1);
                        }

                        // Execute Song Auras
                        if (!activeSong.equals("none")) {
                            // FIX: a Haniel who is mimicking Gabriel sings at the weakest power tier (mimicked abilities work at 20%).
                            // This rule lived in the removed SpiritActiveAbilitiesHandler. (A Shido who sealed Haniel is not affected.)
                            int songPower = (spiritType.equals("haniel") && !isShido) ? 1 : powerMultiplier;
                            double radius = 10.0 + (3.0 * songPower);
                            if (isShido) radius *= 0.7;

                            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().inflate(radius);
                            java.util.List<net.minecraft.world.entity.LivingEntity> targets = player.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);
                            net.minecraft.server.level.ServerLevel serverLevel = (net.minecraft.server.level.ServerLevel) player.level();

                            if (activeSong.equals("March")) {
                                serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.NOTE, player.getX(), player.getY() + 1.5, player.getZ(), 5, radius/2, 0.5, radius/2, 0.6);
                                if (player.tickCount % 40 == 0) player.level().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.2F);

                                for (net.minecraft.world.entity.LivingEntity target : targets) {
                                    if (isSongAlly(player, target)) {
                                        if (target instanceof Player pTarget) {
                                            AttributeInstance dmg = pTarget.getAttribute(Attributes.ATTACK_DAMAGE);
                                            AttributeInstance spd = pTarget.getAttribute(Attributes.MOVEMENT_SPEED);
                                            AttributeInstance arm = pTarget.getAttribute(Attributes.ARMOR);

                                            if (dmg != null && !dmg.hasModifier(GABRIEL_DMG_ID)) dmg.addTransientModifier(new AttributeModifier(GABRIEL_DMG_ID, 4.0 * songPower, AttributeModifier.Operation.ADD_VALUE));
                                            if (spd != null && !spd.hasModifier(GABRIEL_SPEED_ID)) spd.addTransientModifier(new AttributeModifier(GABRIEL_SPEED_ID, 0.03 * songPower, AttributeModifier.Operation.ADD_VALUE));
                                            if (arm != null && !arm.hasModifier(GABRIEL_ARMOR_ID)) arm.addTransientModifier(new AttributeModifier(GABRIEL_ARMOR_ID, 4.0 * songPower, AttributeModifier.Operation.ADD_VALUE));

                                            pTarget.getPersistentData().putLong("gabriel_aura_timeout", currentTick + 30);
                                        } else {
                                            target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 40, 1, false, false));
                                            target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 40, 1, false, false));
                                            target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 40, 0, false, false));
                                        }
                                    }
                                }
                            }
                            else if (activeSong.equals("Requiem")) {
                                serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.NOTE, player.getX(), player.getY() + 1.5, player.getZ(), 5, radius/2, 0.5, radius/2, 0.3);
                                if (player.tickCount % 40 == 0) player.level().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.8F);

                                for (net.minecraft.world.entity.LivingEntity target : targets) {
                                    if (isSongAlly(player, target)) {
                                        target.heal(1.0F + (songPower * 0.5F));
                                    }
                                }
                            }
                            else if (activeSong.equals("Fantasia")) {
                                serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.NOTE, player.getX(), player.getY() + 1.5, player.getZ(), 10, radius/2, 1.0, radius/2, 0.9);
                                serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, player.getX(), player.getY() + 2.0, player.getZ(), 2, radius/2, 0.5, radius/2, 0.0);
                                if (player.tickCount % 40 == 0) {
                                    player.level().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), net.minecraft.sounds.SoundSource.PLAYERS, 2.0F, 1.0F);
                                    player.level().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), net.minecraft.sounds.SoundSource.PLAYERS, 2.0F, 0.5F);
                                }

                                for (net.minecraft.world.entity.LivingEntity target : targets) {
                                    if (isSongAlly(player, target)) {
                                        target.heal(2.0F + songPower);

                                        if (target instanceof Player pTarget) {
                                            AttributeInstance dmg = pTarget.getAttribute(Attributes.ATTACK_DAMAGE);
                                            AttributeInstance spd = pTarget.getAttribute(Attributes.MOVEMENT_SPEED);
                                            AttributeInstance arm = pTarget.getAttribute(Attributes.ARMOR);

                                            if (dmg != null && !dmg.hasModifier(GABRIEL_DMG_ID)) dmg.addTransientModifier(new AttributeModifier(GABRIEL_DMG_ID, 8.0 * songPower, AttributeModifier.Operation.ADD_VALUE));
                                            if (spd != null && !spd.hasModifier(GABRIEL_SPEED_ID)) spd.addTransientModifier(new AttributeModifier(GABRIEL_SPEED_ID, 0.06 * songPower, AttributeModifier.Operation.ADD_VALUE));
                                            if (arm != null && !arm.hasModifier(GABRIEL_ARMOR_ID)) arm.addTransientModifier(new AttributeModifier(GABRIEL_ARMOR_ID, 8.0 * songPower, AttributeModifier.Operation.ADD_VALUE));

                                            pTarget.getPersistentData().putLong("gabriel_aura_timeout", currentTick + 30);
                                        } else {
                                            target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 40, 2, false, false));
                                            target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 40, 2, false, false));
                                            target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 40, 1, false, false));
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else if (currentReiryoku < maxReiryoku && ReiryokuPool.regenerates(player)) {   // with Tensura: its own regen (docs/41)
                net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim = player.level().dimension();
                int baseInterval = 20;
                if (dim == net.minecraft.world.level.Level.OVERWORLD) baseInterval = 40;
                else if (dim == net.minecraft.world.level.Level.END) baseInterval = 5;

                int regenInterval = SpiritProgress.regenInterval(player, baseInterval);   // faster with her recovery upgrades
                if (player.tickCount % regenInterval == 0) {
                    ReiryokuPool.set(player, currentReiryoku + 1);
                }
            } else if (currentReiryoku > maxReiryoku && !ReiryokuPool.magicules(player)) {   // Tensura looks after its own max
                ReiryokuPool.set(player, maxReiryoku);
            }

            // Camael Regeneration
            String sealedSpiritsList = player.getData(DateALiveMod.SEALED_SPIRITS);
            if (spiritType.equals("camael") || sealedSpiritsList.contains("camael")) {
                if (player.getHealth() < player.getMaxHealth() && player.tickCount % 20 == 0) {
                    int freshReiryoku = ReiryokuPool.get(player);
                    if (freshReiryoku >= 5) {
                        player.heal(4.0F);
                        ReiryokuPool.spend(player, 5);
                        if (player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 5, 0.3, 0.5, 0.3, 0.05);
                        }
                    }
                }
            }

            if (isTransformed && !isShido) {
                dressUp(player, QliphaService.dress(player, spiritType));       // inverted: her Demon King's, for the four that have one (docs/42)
            }
            cleanInventory(player, false);
        } else {
            cleanInventory(player, true);
        }
    }

    // FIX: songs buff the singer, her team / pets and every other player in range. This is how the old, removed
    // song handler worked, and it is what makes Gabriel a support spirit when nobody uses scoreboard teams.
    private static boolean isSongAlly(net.minecraft.world.entity.LivingEntity singer, net.minecraft.world.entity.LivingEntity target) {
        return target == singer || target instanceof Player || target.isAlliedTo(singer);
    }

    /**
     * Keeps her astral dress on, in the design picked for her: a missing or wrong piece is replaced (what was there goes back in
     * the inventory), and a piece showing another design is changed to the picked one (so a new pick shows at once).
     */
    public static void dressUp(Player player, String spiritType) {
        Item[] dress = AstralDressItem.pieces(spiritType);
        if (dress == null) return;
        int style = AstralDresses.worn(player.getData(DateALiveMod.DRESS_STYLES), spiritType);
        enforceArmor(player, EquipmentSlot.HEAD, dress[0], style);
        enforceArmor(player, EquipmentSlot.CHEST, dress[1], style);
        enforceArmor(player, EquipmentSlot.LEGS, dress[2], style);
        enforceArmor(player, EquipmentSlot.FEET, dress[3], style);
    }

    private static void enforceArmor(Player player, EquipmentSlot slot, Item correctItem, int style) {
        if (correctItem != null) {
            ItemStack current = player.getItemBySlot(slot);
            if (current.getItem() != correctItem) {
                if (!current.isEmpty() && !(current.getItem() instanceof AstralDressItem)) {
                    if (!player.getInventory().add(current)) {
                        player.drop(current, false);
                    }
                }
                player.setItemSlot(slot, AstralDressItem.styled(correctItem, style));
            } else if (AstralDressItem.style(current) != style) {
                AstralDressItem.setStyle(current, style);
            }
            SpiritProgress.dressLook(player, player.getItemBySlot(slot));   // its tier (and whether it's torn): what it shows, how it protects
        }
    }

    private static void cleanInventory(Player player, boolean isHuman) {
        for (int i = 0; i < 36; i++) {
            Item item = player.getInventory().getItem(i).getItem();
            if (item instanceof AstralDressItem || (isHuman && item instanceof SpiritWeaponItem)) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
        Item offhandItem = player.getOffhandItem().getItem();
        if (offhandItem instanceof AstralDressItem || (isHuman && offhandItem instanceof SpiritWeaponItem)) {
            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
        Item cursorItem = player.containerMenu.getCarried().getItem();
        if (cursorItem instanceof AstralDressItem || (isHuman && cursorItem instanceof SpiritWeaponItem)) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
        }
    }

    @SubscribeEvent
    public static void onItemDrop(ItemTossEvent event) {
        Item item = event.getEntity().getItem().getItem();
        if (item instanceof AstralDressItem || item instanceof SpiritWeaponItem) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Player) {
            event.getDrops().removeIf(drop -> {
                Item item = drop.getItem().getItem();
                return item instanceof AstralDressItem || item instanceof SpiritWeaponItem;
            });
        }
    }

    // ===============================================================
    // === FAIRY TALE BANISHMENT ENGINE ==============================
    // ===============================================================
    @SubscribeEvent
    public static void onLivingTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.LivingEntity entity)) return;
        if (entity.level().isClientSide()) return;

        int voidTicks = entity.getPersistentData().getInt("fairy_tale_ticks");
        if (voidTicks > 0) {
            voidTicks--;
            entity.getPersistentData().putInt("fairy_tale_ticks", voidTicks);

            // Keep them frozen in the air at Y=315 so they don't fall to their death
            entity.setDeltaMovement(0, 0, 0);
            entity.hasImpulse = true;
            entity.fallDistance = 0;

            // Return them to reality!
            if (voidTicks == 0) {
                int[] pos = entity.getPersistentData().getIntArray("fairy_tale_pos");
                if (pos != null && pos.length == 3) {
                    entity.teleportTo(pos[0] + 0.5, pos[1], pos[2] + 0.5);
                    entity.removeEffect(net.minecraft.world.effect.MobEffects.BLINDNESS);
                    entity.removeEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE);
                    entity.removeEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY);

                    if (entity.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SQUID_INK, pos[0], pos[1] + 1, pos[2], 50, 1.0, 2.0, 1.0, 0.1);
                        entity.level().playSound(null, net.minecraft.core.BlockPos.containing(pos[0], pos[1], pos[2]), net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.5F);
                    }
                }
            }
        }
    }

    // FIX: vanilla resets attribute modifiers when a player dies, so Shido's bonuses, a Resonance spirit's bonuses and the
    // transformation bonuses were gone until the next seal or transform. They are applied again after respawning.
    @SubscribeEvent
    public static void onRespawn(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;

        if (!player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty() || !player.getData(DateALiveMod.SECONDARY_SPIRIT_TYPE).equals("none")
                || !player.getData(DateALiveMod.TERTIARY_SPIRIT_TYPE).equals("none")) {
            SpiritStats.updateShidoStats(player);
        }
        if (player.getData(DateALiveMod.IS_TRANSFORMED) && player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty()) {
            TransformPayload.applyFormModifiers(player);
        }
    }
}