package datealive;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import java.util.UUID;

public class SpiritEntity extends Monster {

    public SpiritEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos) {
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 200.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.35D)
                .add(Attributes.FLYING_SPEED, 0.60D)
                .add(Attributes.ATTACK_DAMAGE, 15.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();

        // Action Goals
        this.goalSelector.addGoal(2, new SpiritCombatGoal(this));
        this.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(this));

        // On a date she walks with the player (DateService decides who)
        this.goalSelector.addGoal(3, new DateFollowGoal(this));

        // Living at her Spirit Bed: jobs by day, sleep at night (only while she is in home mode)
        this.goalSelector.addGoal(4, new SpiritHomeGoal(this));

        // Idle Wandering (Walks naturally when peaceful)
        this.goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(9, new net.minecraft.world.entity.ai.goal.LookAtPlayerGoal(this, net.minecraft.world.entity.player.Player.class, 8.0F));

        // The Boss Engine
        this.goalSelector.addGoal(1, new BossCombatManagerGoal(this));

        // Targeting Rules
        this.targetSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(this, AstSoldierEntity.class, true));
    }

    // FIX: Spirits extend Monster, so vanilla deleted them on Peaceful difficulty and also when
    // you walked far away. A spirit you are dating should stay where she is.
    @Override
    public boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide() || !this.isAlive()) return;

        boolean isSealed = this.getPersistentData().getBoolean("is_sealed");
        String identity = this.getPersistentData().getString("spirit_identity");

        // ==========================================
        // DYNAMIC GRAVITY & ALTITUDE LIMITER
        // ==========================================
        if (!isSealed && this.getTarget() != null) {
            this.setNoGravity(true);

            // Find the physical ground beneath the Spirit
            int groundY = this.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, this.getBlockX(), this.getBlockZ());

            // Limit absolute flight height to 15 blocks above the dirt
            if (this.getY() > groundY + 15.0D) {
                net.minecraft.world.phys.Vec3 currentMovement = this.getDeltaMovement();
                this.setDeltaMovement(currentMovement.x, -0.1, currentMovement.z);
            }
        } else {
            this.setNoGravity(false);
        }

        // ==========================================
        // HAZARD EVASION ENGINE (Lava, Fire, Magma)
        // ==========================================
        boolean inHazard = this.isInLava() ||
                this.isOnFire() ||
                this.level().getBlockState(this.blockPosition().below()).is(Blocks.MAGMA_BLOCK) ||
                this.level().getBlockState(this.blockPosition()).is(Blocks.FIRE) ||
                this.level().getBlockState(this.blockPosition()).is(Blocks.SOUL_FIRE);

        if (inHazard) {
            if (identity.equals("camael")) {
                // Kotori absorbs fire!
                this.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 200, 0, false, false));
                this.clearFire();
            } else {
                // Everyone else blasts upward to escape
                this.setNoGravity(true);
                net.minecraft.world.phys.Vec3 currentMove = this.getDeltaMovement();

                if (currentMove.y < 0.4) {
                    double escapeX = currentMove.x + (this.random.nextDouble() - 0.5) * 0.4;
                    double escapeZ = currentMove.z + (this.random.nextDouble() - 0.5) * 0.4;
                    this.setDeltaMovement(escapeX, 0.4, escapeZ);
                }

                if (this.tickCount % 5 == 0 && this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY(), this.getZ(), 5, 0.5, 0.2, 0.5, 0.1);
                }
            }
        }
        int dodgeCooldown = this.getPersistentData().getInt("spirit_dodge_cooldown");
        if (dodgeCooldown > 0) {
            this.getPersistentData().putInt("spirit_dodge_cooldown", dodgeCooldown - 1);
        } else if (!isSealed && this.getTarget() != null) {
            // Scan for any projectiles (AST Lasers, Missiles, Arrows) within 5 blocks
            java.util.List<net.minecraft.world.entity.projectile.Projectile> projectiles =
                    this.level().getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, this.getBoundingBox().inflate(5.0D));

            if (!projectiles.isEmpty()) {
                // 35% chance to instantly dodge an incoming projectile
                if (this.random.nextFloat() < 0.35F) {
                    // Calculate a perpendicular vector (left or right) to her current look direction
                    net.minecraft.world.phys.Vec3 right = this.getViewVector(1.0F).yRot((float)Math.PI / 2).normalize().scale(3.0);
                    if (this.random.nextBoolean()) right = right.scale(-1); // Randomly choose left or right

                    this.teleportTo(this.getX() + right.x, this.getY(), this.getZ() + right.z);

                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 1, this.getZ(), 20, 0.5, 1.0, 0.5, 0.1);
                        this.level().playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 2.0F);
                    }
                    this.getPersistentData().putInt("spirit_dodge_cooldown", 40); // 2 second cooldown before next dodge
                } else {
                    this.getPersistentData().putInt("spirit_dodge_cooldown", 10); // Half-second cooldown if she chose not to dodge
                }
            }
        }

        // ==========================================
        // INIT BOSS STATS & REIRYOKU
        // ==========================================
        if (!this.getPersistentData().getBoolean("initialized_reiryoku") && !identity.isEmpty()) {
            this.applyBossStats(identity);
            this.getPersistentData().putBoolean("initialized_reiryoku", true);
        }

        // ==========================================
        // UNIVERSAL REIRYOKU REGENERATION
        // ==========================================
        if (this.tickCount % 20 == 0 && !identity.isEmpty()) {
            int maxReiryoku = SpiritStats.get(identity).maxReiryoku();
            int currentReiryoku = this.getPersistentData().getInt("current_reiryoku");

            if (currentReiryoku < maxReiryoku) {
                this.getPersistentData().putInt("current_reiryoku", currentReiryoku + 1);
            }
            if (identity.equals("camael") && this.getHealth() < this.getMaxHealth()) {
                if (currentReiryoku >= 5) {
                    this.heal(2.0F);
                    this.getPersistentData().putInt("current_reiryoku", currentReiryoku - 5);
                    if (this.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.0, this.getZ(), 5, 0.3, 0.5, 0.3, 0.05);
                    }
                }
            }
        }

        // ==========================================
        // DIALOGUE FREEZE MECHANIC
        // ==========================================
        if (this.getTarget() != null) {
            this.getPersistentData().putInt("interaction_ticks", 0);
        }

        int interactTicks = this.getPersistentData().getInt("interaction_ticks");
        if (interactTicks > 0) {
            this.getPersistentData().putInt("interaction_ticks", interactTicks - 1);
            this.getNavigation().stop();

            Player nearest = this.level().getNearestPlayer(this, 8.0D);
            if (nearest != null) {
                this.getLookControl().setLookAt(nearest, 30.0F, 30.0F);
            }
        }

        // ==========================================
        // WILD COMBAT AI COOLDOWNS
        // ==========================================
        if (!isSealed && this.getTarget() != null) {
            int cooldown = this.getPersistentData().getInt("ability_cooldown");
            if (cooldown > 0) {
                this.getPersistentData().putInt("ability_cooldown", cooldown - 1);
            }
        }

        // ==========================================
        // SEALED FOLLOWER AI
        // ==========================================
        if (isSealed) {
            int mode = this.getPersistentData().getInt("spirit_mode");
            String ownerUuidStr = this.getPersistentData().getString("sealed_by");

            int tpCooldown = this.getPersistentData().getInt("teleport_cooldown");
            if (tpCooldown > 0) {
                this.getPersistentData().putInt("teleport_cooldown", tpCooldown - 1);
            }

            if (this.getTarget() instanceof Player targetPlayer && targetPlayer.getUUID().toString().equals(ownerUuidStr)) {
                this.setTarget(null);
            }

            if (!ownerUuidStr.isEmpty()) {
                Player owner = this.level().getServer().getPlayerList().getPlayer(UUID.fromString(ownerUuidStr));

                if (owner != null && interactTicks == 0) {
                    if (mode == 0) {
                        double distance = this.distanceTo(owner);

                        if (distance > 15.0D) {
                            if (tpCooldown <= 0) {
                                BlockPos safePos = owner.blockPosition();

                                while (safePos.getY() > this.level().getMinBuildHeight() && this.level().getBlockState(safePos.below()).isAir()) {
                                    safePos = safePos.below();
                                }

                                this.teleportTo(safePos.getX() + 0.5, safePos.getY(), safePos.getZ() + 0.5);

                                if (this.level() instanceof ServerLevel sl) {
                                    sl.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY() + 1.0, this.getZ(), 20, 0.5, 1.0, 0.5, 0.1);
                                }
                                this.level().playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 1.0F);

                                this.getPersistentData().putInt("teleport_cooldown", 60);
                                this.getNavigation().stop();
                            }
                        }
                        else if (distance > 3.0D) {
                            this.getNavigation().moveTo(owner, 1.0D);
                        }
                        else {
                            this.getNavigation().stop();
                        }
                    }
                }
            }

            if (mode == 1) {
                this.getNavigation().stop();
            }
        }
    }

    // ==========================================
    // DYNAMIC THREAT ASSESSMENT
    // ==========================================
    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        boolean wasHurt = super.hurt(source, amount);

        if (wasHurt && !this.level().isClientSide() && this.isAlive() && !this.getPersistentData().getBoolean("is_sealed")) {
            if (source.getEntity() instanceof net.minecraft.world.entity.LivingEntity attacker) {
                if (attacker != this.getTarget()) {
                    this.setTarget(attacker);

                    if (this.distanceToSqr(attacker) > 100.0D && this.getPersistentData().getInt("current_reiryoku") >= 15) {
                        this.teleportTo(attacker.getX(), attacker.getY(), attacker.getZ());
                        this.getPersistentData().putInt("current_reiryoku", this.getPersistentData().getInt("current_reiryoku") - 15);

                        if (this.level() instanceof ServerLevel sl) {
                            sl.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY() + 1.0, this.getZ(), 20, 0.5, 1.0, 0.5, 0.1);
                        }
                        this.level().playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 1.0F);
                    }
                }
            }
        }
        return wasHurt;
    }

    // ==========================================
    // DYNAMIC BOSS SCALING SYSTEM
    // ==========================================
    public void applyBossStats(String identity) {
        SpiritStats.Profile profile = SpiritStats.get(identity);

        this.getPersistentData().putInt("current_reiryoku", profile.maxReiryoku());

        net.minecraft.world.entity.ai.attributes.AttributeInstance hpAttr = this.getAttribute(Attributes.MAX_HEALTH);
        if (hpAttr != null) hpAttr.setBaseValue(200.0D + (profile.bonusHealth() * 10));

        net.minecraft.world.entity.ai.attributes.AttributeInstance dmgAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmgAttr != null) dmgAttr.setBaseValue(15.0D + (profile.bonusDamage() * 1.5));

        net.minecraft.world.entity.ai.attributes.AttributeInstance spdAttr = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (spdAttr != null) spdAttr.setBaseValue(0.35D + profile.bonusSpeed());
        net.minecraft.world.entity.ai.attributes.AttributeInstance flyAttr = this.getAttribute(Attributes.FLYING_SPEED);
        if (flyAttr != null) {
            if (identity.equals("metatron") || identity.equals("satan")) {
                flyAttr.setBaseValue(1.5D);
            } else if (identity.equals("raphael") || identity.equals("lucifugus")) {
                flyAttr.setBaseValue(1.2D);
            } else if (identity.equals("sandalphon") || identity.equals("camael") || identity.equals("michael") || identity.equals("nahemah")) {
                flyAttr.setBaseValue(0.6D);
            } else {
                flyAttr.setBaseValue(0.9D);
            }
        }

        this.setHealth(this.getMaxHealth());
    }

    // ==========================================
    // INTERACTION OVERRIDE (Sealing)
    // ==========================================
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.level().isClientSide() && hand == InteractionHand.MAIN_HAND) {
            int currentAffection = this.getPersistentData().getInt("spirit_affection");
            boolean isSealed = this.getPersistentData().getBoolean("is_sealed");

            // FIX: sealing used to be coded here AND in DatingAndSealingSystem.executeSealing. This copy never gave
            // Shido the spirit's power, and only this copy could purify a Demon King. Now there is one routine.
            if (currentAffection >= 100 && !isSealed) {
                DatingAndSealingSystem.executeSealing(player, this);
                return InteractionResult.SUCCESS;
            }
        }
        return super.mobInteract(player, hand);
    }

    public void setSpiritMode(int mode) {
        this.getPersistentData().putInt("spirit_mode", mode);
        if (mode == 1) {
            this.getNavigation().stop();
            this.clearRestriction();
        } else if (mode == 2) {
            // with a Spirit Bed, "wandering" means living there: she keeps to the area you chose
            if (SpiritHome.hasHome(this)) this.restrictTo(SpiritHome.bed(this), SpiritHome.radius(this) + 2);
            else this.restrictTo(this.blockPosition(), 30);
        } else {
            this.clearRestriction();
        }
    }

    // ==========================================
    // ASTRAL DRESS EQUIP LOGIC
    // ==========================================
    public void equipAstralDress(String identity) {
        net.minecraft.world.item.Item helmet = null, chestplate = null, leggings = null, boots = null, weapon = null;

        switch (identity) {
            case "sandalphon":
                helmet = DateALiveMod.SANDALPHON_HELMET.get(); chestplate = DateALiveMod.SANDALPHON_CHESTPLATE.get(); leggings = DateALiveMod.SANDALPHON_LEGGINGS.get(); boots = DateALiveMod.SANDALPHON_BOOTS.get();
                weapon = DateALiveMod.SANDALPHON_SWORD.get();
                break;
            case "zafkiel":
                helmet = DateALiveMod.ZAFKIEL_HELMET.get(); chestplate = DateALiveMod.ZAFKIEL_CHESTPLATE.get(); leggings = DateALiveMod.ZAFKIEL_LEGGINGS.get(); boots = DateALiveMod.ZAFKIEL_BOOTS.get();
                weapon = DateALiveMod.ZAFKIEL_MUSKET.get();
                this.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, new net.minecraft.world.item.ItemStack(DateALiveMod.ZAFKIEL_PISTOL.get()));
                this.setDropChance(net.minecraft.world.entity.EquipmentSlot.OFFHAND, 0.0F);
                break;
            case "camael":
                helmet = DateALiveMod.CAMAEL_HELMET.get(); chestplate = DateALiveMod.CAMAEL_CHESTPLATE.get(); leggings = DateALiveMod.CAMAEL_LEGGINGS.get(); boots = DateALiveMod.CAMAEL_BOOTS.get();
                weapon = DateALiveMod.CAMAEL_HALBERD.get();
                break;
            case "zadkiel":
                helmet = DateALiveMod.ZADKIEL_HELMET.get(); chestplate = DateALiveMod.ZADKIEL_CHESTPLATE.get(); leggings = DateALiveMod.ZADKIEL_LEGGINGS.get(); boots = DateALiveMod.ZADKIEL_BOOTS.get();
                weapon = DateALiveMod.YOSHINON_PUPPET.get();
                break;
            case "raphael":
                helmet = DateALiveMod.RAPHAEL_HELMET.get(); chestplate = DateALiveMod.RAPHAEL_CHESTPLATE.get(); leggings = DateALiveMod.RAPHAEL_LEGGINGS.get(); boots = DateALiveMod.RAPHAEL_BOOTS.get();
                weapon = DateALiveMod.RAPHAEL_LANCE.get();
                break;
            case "gabriel":
                helmet = DateALiveMod.GABRIEL_HELMET.get(); chestplate = DateALiveMod.GABRIEL_CHESTPLATE.get(); leggings = DateALiveMod.GABRIEL_LEGGINGS.get(); boots = DateALiveMod.GABRIEL_BOOTS.get();
                // (no weapon: her organ only appears in her skills)
                break;
            case "haniel":
                helmet = DateALiveMod.HANIEL_HELMET.get(); chestplate = DateALiveMod.HANIEL_CHESTPLATE.get(); leggings = DateALiveMod.HANIEL_LEGGINGS.get(); boots = DateALiveMod.HANIEL_BOOTS.get();
                // (no weapon: her broom only appears in her skills)
                break;
            case "metatron":
                helmet = DateALiveMod.METATRON_HELMET.get(); chestplate = DateALiveMod.METATRON_CHESTPLATE.get(); leggings = DateALiveMod.METATRON_LEGGINGS.get(); boots = DateALiveMod.METATRON_BOOTS.get();
                // (no weapon: her cannons only appear in her skills)
                break;
            case "rasiel":
                helmet = DateALiveMod.RASIEL_HELMET.get(); chestplate = DateALiveMod.RASIEL_CHESTPLATE.get(); leggings = DateALiveMod.RASIEL_LEGGINGS.get(); boots = DateALiveMod.RASIEL_BOOTS.get();
                // (no weapon: her book only appears in her skills)
                break;
            case "michael":
                helmet = DateALiveMod.MICHAEL_HELMET.get(); chestplate = DateALiveMod.MICHAEL_CHESTPLATE.get(); leggings = DateALiveMod.MICHAEL_LEGGINGS.get(); boots = DateALiveMod.MICHAEL_BOOTS.get();
                weapon = DateALiveMod.MICHAEL_KEY.get();
                break;
            case "nahemah":
                helmet = DateALiveMod.NAHEMAH_HELMET.get(); chestplate = DateALiveMod.NAHEMAH_CHESTPLATE.get(); leggings = DateALiveMod.NAHEMAH_LEGGINGS.get(); boots = DateALiveMod.NAHEMAH_BOOTS.get();
                weapon = DateALiveMod.NAHEMAH_SWORD.get();
                break;
            case "satan":
                helmet = DateALiveMod.SATAN_HELMET.get(); chestplate = DateALiveMod.SATAN_CHESTPLATE.get(); leggings = DateALiveMod.SATAN_LEGGINGS.get(); boots = DateALiveMod.SATAN_BOOTS.get();
                // (no weapon: her dark cannons only appear in her skills)
                break;
            case "beelzebub":
                helmet = DateALiveMod.BEELZEBUB_HELMET.get(); chestplate = DateALiveMod.BEELZEBUB_CHESTPLATE.get(); leggings = DateALiveMod.BEELZEBUB_LEGGINGS.get(); boots = DateALiveMod.BEELZEBUB_BOOTS.get();
                // (no weapon: her dark book only appears in her skills)
                break;
            case "lucifugus":
                helmet = DateALiveMod.LUCIFUGUS_HELMET.get(); chestplate = DateALiveMod.LUCIFUGUS_CHESTPLATE.get(); leggings = DateALiveMod.LUCIFUGUS_LEGGINGS.get(); boots = DateALiveMod.LUCIFUGUS_BOOTS.get();
                weapon = DateALiveMod.LUCIFUGUS_SABER.get();
                break;
        }

        if (helmet != null) {
            this.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(helmet));
            this.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(chestplate));
            this.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new net.minecraft.world.item.ItemStack(leggings));
            this.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new net.minecraft.world.item.ItemStack(boots));

            this.setDropChance(net.minecraft.world.entity.EquipmentSlot.HEAD, 0.0F);
            this.setDropChance(net.minecraft.world.entity.EquipmentSlot.CHEST, 0.0F);
            this.setDropChance(net.minecraft.world.entity.EquipmentSlot.LEGS, 0.0F);
            this.setDropChance(net.minecraft.world.entity.EquipmentSlot.FEET, 0.0F);
        }

        if (weapon != null) {
            this.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(weapon));
            this.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.0F);
        }
    }
}
