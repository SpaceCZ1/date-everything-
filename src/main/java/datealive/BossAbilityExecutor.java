package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;

public class BossAbilityExecutor {

    public static void execute(SpiritEntity boss, String ability, LivingEntity target, Vec3 lockedPos, Vec3 lockedDir) {
        Level level = boss.level();
        if (level.isClientSide()) return;

        int currentR = boss.getPersistentData().getInt("current_reiryoku");
        int cost = 15;
        if (currentR < cost) return;
        boss.getPersistentData().putInt("current_reiryoku", currentR - cost);

        switch (ability) {
            // === SANDALPHON ===
            case "Energy Slash":
                EnergySlashEntity slash = new EnergySlashEntity(level, boss);
                slash.getPersistentData().putInt("power_multiplier", 3);
                slash.shoot(lockedDir.x, lockedDir.y, lockedDir.z, 1.5F, 1.0F);
                level.addFreshEntity(slash);
                level.playSound(null, boss.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.0F, 1.5F);
                break;
            case "Halvanhelev (Final Sword)":
                level.playSound(null, boss.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3.0F, 0.5F);
                AABB halvanhelevBox = boss.getBoundingBox().expandTowards(lockedDir.scale(15.0)).inflate(4.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, halvanhelevBox)) {
                    if (v != boss && BeamTargeting.isHit(boss, lockedDir, v, 3.0D)) {
                        v.hurt(level.damageSources().magic(), 18.0F);
                        if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.EXPLOSION, v.getX(), v.getY(), v.getZ(), 2, 1.0, 1.0, 1.0, 0.0);
                    }
                }
                break;

            // === ZAFKIEL ===
            case "Aleph (1)":
                boss.teleportTo(lockedPos.x, lockedPos.y, lockedPos.z);
                boss.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 2));
                level.playSound(null, boss.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 2.0F);
                break;
            case "Bet (2)":
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                if (level instanceof ServerLevel sl2) sl2.sendParticles(ParticleTypes.SMOKE, target.getX(), target.getY() + 1, target.getZ(), 10, 0.2, 0.5, 0.2, 0.05);
                level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.0F, 0.5F);
                break;
            case "Gimel (3)":
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                if (level instanceof ServerLevel sl3) sl3.sendParticles(ParticleTypes.SMOKE, target.getX(), target.getY() + 1, target.getZ(), 10, 0.2, 0.5, 0.2, 0.05);
                level.playSound(null, target.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 1.0F, 1.5F);
                break;
            case "Dalet (4)":
                boss.heal(15.0F);
                boss.removeAllEffects();
                if (level instanceof ServerLevel sl4) sl4.sendParticles(ParticleTypes.HAPPY_VILLAGER, boss.getX(), boss.getY() + 1, boss.getZ(), 20, 0.5, 0.5, 0.5, 0.1);
                level.playSound(null, boss.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.HOSTILE, 1.0F, 2.0F);
                break;
            case "Hei (5)":
                boss.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1));
                break;
            case "Vav (6)":
                boss.teleportTo(lockedPos.x, lockedPos.y, lockedPos.z);
                level.playSound(null, boss.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.5F);
                break;
            case "Zayin (7)":
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 255));
                target.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, 250));
                level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
                break;
            case "Het (8)":
                Skeleton clone = EntityType.SKELETON.create(level);
                if (clone != null) {
                    clone.setPos(boss.getX(), boss.getY(), boss.getZ());
                    clone.setCustomName(boss.getCustomName());
                    clone.setTarget(target);

                    // 1. Equip the Zafkiel Pistol and prevent it from dropping as loot
                    clone.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(DateALiveMod.ZAFKIEL_PISTOL.get()));
                    clone.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.0F);

                    // 2. Inject a custom firing squad AI directly into the Skeleton's brain
                    clone.goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.Goal() {
                        private int shootTimer = 10;
                        @Override
                        public boolean canUse() { return clone.getTarget() != null && clone.getTarget().isAlive(); }
                        @Override
                        public void tick() {
                            LivingEntity t = clone.getTarget();
                            clone.getLookControl().setLookAt(t, 30.0F, 30.0F);

                            // Maintain a 12-block firing distance
                            if (clone.distanceToSqr(t) > 144.0D) {
                                clone.getNavigation().moveTo(t, 1.2D);
                            } else {
                                clone.getNavigation().stop();
                            }

                            // Fire the pistol once per second
                            if (--shootTimer <= 0) {
                                if (clone.getMainHandItem().getItem() instanceof ZafkielGunItem gun) {
                                    gun.fireAtTarget(clone.level(), clone, t);
                                }
                                shootTimer = 20;
                            }
                        }
                    });
                    // FIX: the clone does not burn in daylight
                    ZafkielClones.prepare(clone, boss, false);
                    level.addFreshEntity(clone);
                }
                break;
            case "Tet (9)":
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                break;
            case "Yud (10)":
                target.removeAllEffects();
                level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.HOSTILE, 1.0F, 1.0F);
                break;
            case "Yud Aleph (11)":
                target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 9));
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                if (level instanceof ServerLevel sl11) sl11.sendParticles(ParticleTypes.SQUID_INK, target.getX(), target.getY() + 1, target.getZ(), 30, 1.0, 1.0, 1.0, 0.1);
                break;

            // === CAMAEL ===
            case "Camael (Fireball)":
                level.playSound(null, boss.blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.HOSTILE, 2.0F, 0.8F);
                LargeFireball fb = new LargeFireball(EntityType.FIREBALL, level);
                fb.setPos(boss.getX() + lockedDir.x, boss.getEyeY(), boss.getZ() + lockedDir.z);
                fb.shoot(lockedDir.x, lockedDir.y, lockedDir.z, 2.0F, 1.0F);
                level.addFreshEntity(fb);
                break;
            case "Flame Pillar":
                if (level instanceof ServerLevel slPillar) {
                    for (double yOffset = 0; yOffset < 6; yOffset += 0.5) {
                        slPillar.sendParticles(ParticleTypes.FLAME, lockedPos.x, lockedPos.y + yOffset, lockedPos.z, 30, 2.0, 0.0, 2.0, 0.1);
                        slPillar.sendParticles(ParticleTypes.LAVA, lockedPos.x, lockedPos.y + yOffset, lockedPos.z, 5, 2.0, 0.0, 2.0, 0.0);
                    }
                }
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 2.0F, 0.5F);
                AABB pillarBox = new AABB(BlockPos.containing(lockedPos)).inflate(4.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, pillarBox)) {
                    if (v != boss) {
                        v.hurt(level.damageSources().inFire(), 14.0F);
                        v.igniteForSeconds(5);
                        v.setDeltaMovement(0, 0.8, 0);
                    }
                }
                break;
            case "Megiddo (Cannon)":
                level.playSound(null, boss.blockPosition(), SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.HOSTILE, 3.0F, 0.8F);
                AABB megiddoBox = boss.getBoundingBox().expandTowards(lockedDir.scale(25.0)).inflate(2.0D);
                if (level instanceof ServerLevel slMegiddo) {
                    for (double d = 0; d < 25.0; d += 1.0) {
                        Vec3 p = boss.getEyePosition().add(lockedDir.scale(d));
                        slMegiddo.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 5, 0.2, 0.2, 0.2, 0.05);
                        slMegiddo.sendParticles(ParticleTypes.LAVA, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.0);
                    }
                }
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, megiddoBox)) {
                    if (v != boss && BeamTargeting.isHit(boss, lockedDir, v, 2.0D)) {
                        v.hurt(level.damageSources().inFire(), 18.0F);
                        v.igniteForSeconds(5);
                    }
                }
                break;

            // === ZADKIEL ===
            case "Frost Wave":
                if (level instanceof ServerLevel slFrost) slFrost.sendParticles(ParticleTypes.SNOWFLAKE, lockedPos.x, lockedPos.y + 1, lockedPos.z, 50, 2.0, 2.0, 2.0, 0.1);
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.HOSTILE, 2.0F, 1.0F);
                AABB frostCone = boss.getBoundingBox().expandTowards(lockedDir.scale(10.0)).inflate(3.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, frostCone)) {
                    if (v != boss) {
                        v.hurt(level.damageSources().freeze(), 12.0F);
                        v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                    }
                }
                break;
            case "Ice Dome":
                BlockPos targetPos = BlockPos.containing(lockedPos);
                for (int x = -2; x <= 2; x++) {
                    for (int y = -1; y <= 2; y++) {
                        for (int z = -2; z <= 2; z++) {
                            BlockPos icePos = targetPos.offset(x, y, z);
                            if (level.getBlockState(icePos).isAir()) {
                                level.setBlock(icePos, Blocks.ICE.defaultBlockState(), 3);
                            }
                        }
                    }
                }
                level.playSound(null, targetPos, SoundEvents.GLASS_PLACE, SoundSource.HOSTILE, 2.0F, 0.5F);
                break;
            case "Zadkiel (Blizzard)":
                if (level instanceof ServerLevel slBliz) {
                    slBliz.sendParticles(ParticleTypes.ITEM_SNOWBALL, lockedPos.x, lockedPos.y + 1, lockedPos.z, 200, 5.0, 2.0, 5.0, 0.2);
                    slBliz.sendParticles(ParticleTypes.CLOUD, lockedPos.x, lockedPos.y + 1, lockedPos.z, 100, 5.0, 2.0, 5.0, 0.1);
                }
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.WEATHER_RAIN, SoundSource.HOSTILE, 3.0F, 0.1F);
                AABB blizzardBox = new AABB(BlockPos.containing(lockedPos)).inflate(6.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, blizzardBox)) {
                    if (v != boss) {
                        v.hurt(level.damageSources().freeze(), 16.0F);
                        v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
                    }
                }
                break;

            // === RAPHAEL ===
            case "Wind Dash":
                boss.setDeltaMovement(lockedDir.scale(2.5));
                if (level instanceof ServerLevel slWind) slWind.sendParticles(ParticleTypes.CLOUD, boss.getX(), boss.getY() + 1, boss.getZ(), 30, 0.5, 0.5, 0.5, 0.2);
                level.playSound(null, boss.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 2.0F, 1.5F);
                break;
            case "Hurricane":
                if (level instanceof ServerLevel slHurr) slHurr.sendParticles(ParticleTypes.CLOUD, lockedPos.x, lockedPos.y, lockedPos.z, 50, 3.0, 1.0, 3.0, 0.1);
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 2.0F, 0.5F);
                AABB hurricaneBox = new AABB(BlockPos.containing(lockedPos)).inflate(4.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, hurricaneBox)) {
                    if (v != boss) {
                        v.hurt(level.damageSources().magic(), 12.0F);
                        v.setDeltaMovement(0, 1.2, 0);
                    }
                }
                break;
            case "El Shiryon":
                if (level instanceof ServerLevel slShir) slShir.sendParticles(ParticleTypes.POOF, lockedPos.x, lockedPos.y, lockedPos.z, 30, 1.0, 1.0, 1.0, 0.1);
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.HOSTILE, 3.0F, 0.8F);
                AABB shiryonBox = boss.getBoundingBox().expandTowards(lockedDir.scale(15.0)).inflate(3.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, shiryonBox)) {
                    if (v != boss && BeamTargeting.isHit(boss, lockedDir, v, 2.0D)) {
                        v.hurt(level.damageSources().magic(), 16.0F);
                    }
                }
                break;

            // === GABRIEL ===
            case "March":
                boss.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
                boss.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
                break;
            case "Rondo":
                if (level instanceof ServerLevel slRondo) slRondo.sendParticles(ParticleTypes.SONIC_BOOM, lockedPos.x, lockedPos.y, lockedPos.z, 5, 1.0, 1.0, 1.0, 0.0);
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2.0F, 1.0F);
                AABB rondoBox = boss.getBoundingBox().expandTowards(lockedDir.scale(20.0)).inflate(2.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, rondoBox)) {
                    if (v != boss) v.hurt(level.damageSources().magic(), 14.0F);
                }
                break;
            case "Solo":
                if (level instanceof ServerLevel slSolo) slSolo.sendParticles(ParticleTypes.NOTE, lockedPos.x, lockedPos.y + 1, lockedPos.z, 30, 4.0, 1.0, 4.0, 0.8);
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.HOSTILE, 2.0F, 0.8F);
                AABB soloBox = new AABB(BlockPos.containing(lockedPos)).inflate(6.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, soloBox)) {
                    if (v != boss) {
                        v.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                        v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                    }
                }
                break;
            case "Requiem":
                boss.heal(20.0F);
                break;
            case "Symphony":
                if (level instanceof ServerLevel slSym) {
                    slSym.sendParticles(ParticleTypes.SWEEP_ATTACK, lockedPos.x, lockedPos.y + 1, lockedPos.z, 10, 2.0, 0.0, 2.0, 0.0);
                    slSym.sendParticles(ParticleTypes.SONIC_BOOM, lockedPos.x, lockedPos.y + 1, lockedPos.z, 2, 0.0, 0.0, 0.0, 0.0);
                }
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 1.0F, 1.5F);
                AABB symBox = new AABB(BlockPos.containing(lockedPos)).inflate(5.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, symBox)) {
                    if (v != boss) v.hurt(level.damageSources().magic(), 18.0F);
                }
                break;
            case "Fantasia":
                boss.heal(30.0F);
                boss.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
                if (level instanceof ServerLevel slFan) slFan.sendParticles(ParticleTypes.HEART, boss.getX(), boss.getY() + 2, boss.getZ(), 10, 1.0, 1.0, 1.0, 0.0);
                break;

            // === MICHAEL ===
            case "Segva (Seal)":
                if (level instanceof ServerLevel slSeg) slSeg.sendParticles(ParticleTypes.ENCHANT, target.getX(), target.getY() + 1, target.getZ(), 30, 0.5, 1.0, 0.5, 0.1);
                level.playSound(null, target.blockPosition(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.HOSTILE, 2.0F, 0.5F);
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 4));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4));
                break;
            case "Lataib (Teleport)":
                if (level instanceof ServerLevel slLat1) slLat1.sendParticles(ParticleTypes.PORTAL, boss.getX(), boss.getY() + 1, boss.getZ(), 20, 0.5, 1.0, 0.5, 0.1);
                boss.teleportTo(lockedPos.x, lockedPos.y, lockedPos.z);
                if (level instanceof ServerLevel slLat2) slLat2.sendParticles(ParticleTypes.PORTAL, boss.getX(), boss.getY() + 1, boss.getZ(), 20, 0.5, 1.0, 0.5, 0.1);
                level.playSound(null, boss.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 1.0F);
                break;
            case "Lataib (Meteor)":
                if (level instanceof ServerLevel slMet) slMet.sendParticles(ParticleTypes.PORTAL, lockedPos.x, lockedPos.y + 10, lockedPos.z, 50, 2.0, 0.1, 2.0, 0.1);
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.PORTAL_TRAVEL, SoundSource.HOSTILE, 2.0F, 0.5F);
                LargeFireball meteor = new LargeFireball(EntityType.FIREBALL, level);
                meteor.setPos(lockedPos.x, lockedPos.y + 15, lockedPos.z);
                meteor.shoot(0, -1, 0, 1.5F, 1.0F);
                level.addFreshEntity(meteor);
                break;
            case "Lataib (Redirect)":
            case "Magen (Shield)":
            case "Cancer (Sartan)":
                boss.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 3));
                if (level instanceof ServerLevel slMagen) slMagen.sendParticles(ParticleTypes.ENCHANT, boss.getX(), boss.getY() + 1, boss.getZ(), 50, 1.0, 1.0, 1.0, 0.5);
                level.playSound(null, boss.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.0F, 2.0F);
                break;
            case "Shifuru (Awaken)":
                boss.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 2));
                if (level instanceof ServerLevel slShi) slShi.sendParticles(ParticleTypes.END_ROD, boss.getX(), boss.getY() + 1, boss.getZ(), 100, 1.0, 1.0, 1.0, 0.1);
                level.playSound(null, boss.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0F, 1.5F);
                break;
            case "Jerez (Decompose)":
                if (level instanceof ServerLevel slJer) {
                    slJer.sendParticles(ParticleTypes.SONIC_BOOM, lockedPos.x, lockedPos.y, lockedPos.z, 10, 4.0, 1.0, 4.0, 0.0);
                }
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 3.0F, 0.5F);
                AABB jerezBox = new AABB(BlockPos.containing(lockedPos)).inflate(6.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, jerezBox)) {
                    if (v != boss) {
                        v.hurt(level.damageSources().magic(), 22.0F);
                        v.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
                    }
                }
                break;
            case "Zodiac Beam":
                level.playSound(null, boss.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.0F, 1.5F);
                AABB zodiacBox = boss.getBoundingBox().expandTowards(lockedDir.scale(30.0)).inflate(2.0D);
                if (level instanceof ServerLevel slZod) {
                    for (double d = 0; d < 30.0; d += 1.0) {
                        Vec3 p = boss.getEyePosition().add(lockedDir.scale(d));
                        slZod.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0.05);
                        slZod.sendParticles(ParticleTypes.FIREWORK, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.05);
                    }
                }
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, zodiacBox)) {
                    if (v != boss && BeamTargeting.isHit(boss, lockedDir, v, 1.5D)) {
                        v.hurt(level.damageSources().magic(), 18.0F);
                        v.igniteForSeconds(3);
                    }
                }
                break;

            // === METATRON ===
            case "Shemesh":
                if (level instanceof ServerLevel slShem) slShem.sendParticles(ParticleTypes.EXPLOSION_EMITTER, lockedPos.x, lockedPos.y + 1, lockedPos.z, 5, 2.0, 1.0, 2.0, 0.0);
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3.0F, 0.5F);
                AABB shemeshBox = new AABB(BlockPos.containing(lockedPos)).inflate(5.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, shemeshBox)) {
                    if (v != boss) v.hurt(level.damageSources().magic(), 25.0F);
                }
                break;
            case "Mal'akh":
                boss.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1));
                if (level instanceof ServerLevel slMal) slMal.sendParticles(ParticleTypes.FIREWORK, boss.getX(), boss.getY() + 1, boss.getZ(), 50, 1.0, 1.0, 1.0, 0.2);
                level.playSound(null, boss.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 2.0F, 1.5F);
                break;
            case "Kadour":
                if (level instanceof ServerLevel slKad) slKad.sendParticles(ParticleTypes.END_ROD, lockedPos.x, lockedPos.y + 1, lockedPos.z, 30, 2.0, 2.0, 2.0, 0.0);
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.0F, 2.0F);
                AABB kadourBox = new AABB(BlockPos.containing(lockedPos)).inflate(4.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, kadourBox)) {
                    if (v != boss) v.hurt(level.damageSources().magic(), 14.0F);
                }
                break;
            case "Artelif":
                level.playSound(null, boss.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 3.0F, 1.5F);
                AABB artelifBox = boss.getBoundingBox().expandTowards(lockedDir.scale(30.0)).inflate(3.0D);
                if (level instanceof ServerLevel slArt) {
                    for (double d = 0; d < 30.0; d += 1.0) {
                        Vec3 p = boss.getEyePosition().add(lockedDir.scale(d));
                        slArt.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 5, 0.5, 0.5, 0.5, 0.05);
                        slArt.sendParticles(ParticleTypes.FLASH, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                    }
                }
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, artelifBox)) {
                    if (v != boss && BeamTargeting.isHit(boss, lockedDir, v, 1.5D)) {
                        v.hurt(level.damageSources().magic(), 22.0F);
                        v.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
                    }
                }
                break;

            // === RASIEL ===
            case "Omniscience (Reveal)":
                if (level instanceof ServerLevel slOmn) slOmn.sendParticles(ParticleTypes.ENCHANT, boss.getX(), boss.getY() + 1, boss.getZ(), 50, 4.0, 1.0, 4.0, 0.5);
                level.playSound(null, boss.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.HOSTILE, 2.0F, 1.5F);
                AABB omniBox = new AABB(boss.blockPosition()).inflate(25.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, omniBox)) {
                    if (v != boss) v.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
                }
                break;
            case "Manifest (Draw)":
                for (int i = 0; i < 3; i++) {
                    Wolf wolf = EntityType.WOLF.create(level);
                    if (wolf != null) {
                        wolf.setPos(boss.getX() + (level.random.nextDouble() - 0.5) * 4, boss.getY(), boss.getZ() + (level.random.nextDouble() - 0.5) * 4);
                        wolf.setTarget(target);
                        wolf.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
                        wolf.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
                        level.addFreshEntity(wolf);
                    }
                }
                if (level instanceof ServerLevel slMan) slMan.sendParticles(ParticleTypes.SQUID_INK, boss.getX(), boss.getY() + 1, boss.getZ(), 50, 1.0, 0.5, 1.0, 0.1);
                level.playSound(null, boss.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 2.0F, 0.5F);
                break;
            case "Future Scribe":
                if (level instanceof ServerLevel slScr) slScr.sendParticles(ParticleTypes.SQUID_INK, lockedPos.x, lockedPos.y + 1, lockedPos.z, 30, 2.0, 1.0, 2.0, 0.1);
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.HOSTILE, 2.0F, 0.5F);
                AABB scribeBox = new AABB(BlockPos.containing(lockedPos)).inflate(4.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, scribeBox)) {
                    if (v != boss) {
                        v.hurt(level.damageSources().magic(), 12.0F);
                        v.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
                    }
                }
                break;

            // === HANIEL ===
            case "Kaleidoscope (Mimic)":
                BossAbilityExecutor.execute(boss, "Megiddo (Cannon)", target, lockedPos, lockedDir);
                break;
            case "Thousand-Pen (Morph)":
                for (int i = 0; i < 4; i++) {
                    Pig pig = EntityType.PIG.create(level);
                    if (pig != null) {
                        pig.setPos(boss.getX() + (level.random.nextDouble() - 0.5) * 4, boss.getY(), boss.getZ() + (level.random.nextDouble() - 0.5) * 4);
                        level.addFreshEntity(pig);
                    }
                }
                if (level instanceof ServerLevel slMor) slMor.sendParticles(ParticleTypes.POOF, boss.getX(), boss.getY() + 1, boss.getZ(), 30, 1.0, 1.0, 1.0, 0.1);
                break;
            case "Fairy Tale (Banish)":
                if (level instanceof ServerLevel slFai) slFai.sendParticles(ParticleTypes.SQUID_INK, lockedPos.x, lockedPos.y + 1, lockedPos.z, 50, 2.0, 2.0, 2.0, 0.1);
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.5F);
                AABB fairyBox = new AABB(BlockPos.containing(lockedPos)).inflate(4.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, fairyBox)) {
                    if (v != boss) {
                        v.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60, 4));
                        v.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                    }
                }
                break;

            // === NAHEMAH ===
            case "Paverschlev":
                if (level instanceof ServerLevel slPav) {
                    slPav.sendParticles(ParticleTypes.SQUID_INK, lockedPos.x, lockedPos.y + 1, lockedPos.z, 100, 4.0, 2.0, 4.0, 0.2);
                    slPav.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, lockedPos.x, lockedPos.y + 1, lockedPos.z, 50, 3.0, 2.0, 3.0, 0.1);
                }
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 2.0F, 0.5F);
                AABB pavBox = new AABB(BlockPos.containing(lockedPos)).inflate(6.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, pavBox)) {
                    if (v != boss) v.hurt(level.damageSources().magic(), 28.0F);
                }
                break;
            case "Dark Energy":
                level.playSound(null, boss.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 2.0F, 0.8F);
                AABB darkBox = boss.getBoundingBox().expandTowards(lockedDir.scale(20.0)).inflate(3.0D);
                if (level instanceof ServerLevel slDar) {
                    for (double d = 0; d < 20.0; d += 1.0) {
                        Vec3 p = boss.getEyePosition().add(lockedDir.scale(d));
                        slDar.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y, p.z, 5, 0.5, 0.5, 0.5, 0.0);
                        slDar.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                    }
                }
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, darkBox)) {
                    if (v != boss && BeamTargeting.isHit(boss, lockedDir, v, 2.5D)) {
                        v.hurt(level.damageSources().magic(), 18.0F);
                        v.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                    }
                }
                break;

            // === SATAN ===
            case "Despair Ray":
                level.playSound(null, boss.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 3.0F, 0.5F);
                AABB despairBox = boss.getBoundingBox().expandTowards(lockedDir.scale(35.0)).inflate(4.0D);
                if (level instanceof ServerLevel slDes) {
                    for (double d = 0; d < 35.0; d += 1.0) {
                        Vec3 p = boss.getEyePosition().add(lockedDir.scale(d));
                        slDes.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                        slDes.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y, p.z, 5, 0.5, 0.5, 0.5, 0.05);
                    }
                }
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, despairBox)) {
                    if (v != boss && BeamTargeting.isHit(boss, lockedDir, v, 1.5D)) {
                        v.hurt(level.damageSources().magic(), 26.0F);
                        v.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                    }
                }
                break;
            case "Extirpation":
                if (level instanceof ServerLevel slExt) {
                    slExt.sendParticles(ParticleTypes.SQUID_INK, lockedPos.x, lockedPos.y + 1, lockedPos.z, 300, 8.0, 4.0, 8.0, 0.1);
                    slExt.sendParticles(ParticleTypes.FLASH, lockedPos.x, lockedPos.y + 1, lockedPos.z, 5, 0.0, 0.0, 0.0, 0.0);
                }
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4.0F, 0.5F);
                AABB extBox = new AABB(BlockPos.containing(lockedPos)).inflate(10.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, extBox)) {
                    if (v != boss) {
                        v.hurt(level.damageSources().magic(), 30.0F);
                        v.setDeltaMovement(0, 1.5, 0);
                        v.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 2));
                    }
                }
                break;

            // === BEELZEBUB ===
            case "Grimm Tale (Wither)":
                if (level instanceof ServerLevel slGri) slGri.sendParticles(ParticleTypes.ELDER_GUARDIAN, lockedPos.x, lockedPos.y + 1, lockedPos.z, 1, 0.0, 0.0, 0.0, 0.0);
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.HOSTILE, 2.0F, 0.1F);
                AABB grimmBox = new AABB(BlockPos.containing(lockedPos)).inflate(8.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, grimmBox)) {
                    if (v != boss) {
                        v.addEffect(new MobEffectInstance(MobEffects.WITHER, 300, 2));
                        v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 3));
                        v.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                    }
                }
                break;
            case "Shadow Spawn":
                if (level instanceof ServerLevel slSha) slSha.sendParticles(ParticleTypes.SQUID_INK, boss.getX(), boss.getY() + 1, boss.getZ(), 50, 2.0, 1.0, 2.0, 0.1);
                level.playSound(null, boss.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.HOSTILE, 1.0F, 0.5F);
                for (int i = 0; i < 4; i++) {
                    Wolf shadowWolf = EntityType.WOLF.create(level);
                    if (shadowWolf != null) {
                        shadowWolf.setPos(boss.getX() + (level.random.nextDouble() - 0.5) * 6, boss.getY(), boss.getZ() + (level.random.nextDouble() - 0.5) * 6);
                        shadowWolf.setTarget(target);
                        shadowWolf.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 0, false, false));
                        shadowWolf.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 2));
                        shadowWolf.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 1));
                        level.addFreshEntity(shadowWolf);
                    }
                }
                break;

            // === LUCIFUGUS ===
            case "Leo (Arie)":
                LeoBulletEntity bullet = new LeoBulletEntity(level, boss);
                bullet.setPos(boss.getX(), boss.getEyeY(), boss.getZ());
                bullet.shoot(lockedDir.x, lockedDir.y, lockedDir.z, 2.0F, 0.0F);
                level.addFreshEntity(bullet);
                level.playSound(null, boss.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 2.0F, 0.5F);
                break;
            case "Virgo (Betulah)":
                boss.teleportTo(lockedPos.x, lockedPos.y, lockedPos.z);
                if (level instanceof ServerLevel slVir) slVir.sendParticles(ParticleTypes.PORTAL, boss.getX(), boss.getY() + 1, boss.getZ(), 50, 1.0, 1.0, 1.0, 0.1);
                level.playSound(null, boss.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.5F);
                break;
            case "Libra (Moznaim)":
                double tempX = target.getX();
                double tempY = target.getY();
                double tempZ = target.getZ();
                target.teleportTo(boss.getX(), boss.getY(), boss.getZ());
                boss.teleportTo(tempX, tempY, tempZ);
                if (level instanceof ServerLevel slLib) {
                    slLib.sendParticles(ParticleTypes.PORTAL, boss.getX(), boss.getY() + 1, boss.getZ(), 50, 1.0, 1.0, 1.0, 0.1);
                    slLib.sendParticles(ParticleTypes.PORTAL, target.getX(), target.getY() + 1, target.getZ(), 50, 1.0, 1.0, 1.0, 0.1);
                }
                level.playSound(null, boss.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.5F);
                break;
            case "Scorpio (Akrab)":
                level.playSound(null, boss.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.0F, 2.0F);
                AABB scorpioBox = boss.getBoundingBox().expandTowards(lockedDir.scale(15.0)).inflate(4.0D);
                if (level instanceof ServerLevel slSco) {
                    for (double d = 0; d < 15.0; d += 1.0) {
                        Vec3 p = boss.getEyePosition().add(lockedDir.scale(d));
                        slSco.sendParticles(ParticleTypes.ENCHANTED_HIT, p.x, p.y, p.z, 10, 1.0, 1.0, 1.0, 0.0);
                    }
                }
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, scorpioBox)) {
                    if (v != boss && BeamTargeting.isHit(boss, lockedDir, v, 3.0D)) {
                        v.hurt(level.damageSources().magic(), 14.0F);
                        v.addEffect(new MobEffectInstance(MobEffects.POISON, 160, 2));
                    }
                }
                break;
            case "Aquarius (D'li)":
                boss.heal(25.0F);
                boss.removeAllEffects();
                if (level instanceof ServerLevel slAqu) slAqu.sendParticles(ParticleTypes.FALLING_WATER, boss.getX(), boss.getY() + 2.0, boss.getZ(), 100, 1.0, 1.0, 1.0, 0.1);
                level.playSound(null, boss.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.HOSTILE, 1.0F, 1.0F);
                break;
            case "Gemini (Teomim)":
                for (int i = 0; i < 2; i++) {
                    Skeleton cloneTeomim = EntityType.SKELETON.create(level);
                    if (cloneTeomim != null) {
                        cloneTeomim.setPos(boss.getX() + (i == 0 ? 2 : -2), boss.getY(), boss.getZ());
                        cloneTeomim.setCustomName(boss.getCustomName());
                        cloneTeomim.setTarget(target);
                        cloneTeomim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 9999, 1, false, false));

                        // Equip Pistols
                        cloneTeomim.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(DateALiveMod.ZAFKIEL_PISTOL.get()));
                        cloneTeomim.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.0F);

                        // Degraded AI (Shoots slower than regular Het clones)
                        cloneTeomim.goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.Goal() {
                            private int shootTimer = 20;
                            @Override
                            public boolean canUse() { return cloneTeomim.getTarget() != null && cloneTeomim.getTarget().isAlive(); }
                            @Override
                            public void tick() {
                                LivingEntity t = cloneTeomim.getTarget();
                                cloneTeomim.getLookControl().setLookAt(t, 30.0F, 30.0F);
                                if (cloneTeomim.distanceToSqr(t) > 144.0D) {
                                    cloneTeomim.getNavigation().moveTo(t, 1.2D);
                                } else {
                                    cloneTeomim.getNavigation().stop();
                                }
                                if (--shootTimer <= 0) {
                                    if (cloneTeomim.getMainHandItem().getItem() instanceof ZafkielGunItem gun) {
                                        gun.fireAtTarget(cloneTeomim.level(), cloneTeomim, t);
                                    }
                                    shootTimer = 40; // Takes 2 seconds to fire instead of 1
                                }
                            }
                        });
                        // FIX: the clone does not burn in daylight
                        ZafkielClones.prepare(cloneTeomim, boss, false);
                        level.addFreshEntity(cloneTeomim);
                    }
                }
                level.playSound(null, boss.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.5F, 1.5F);
                break;
            case "Taurus (Shawl)":
                boss.setDeltaMovement(lockedDir.scale(3.0));
                if (level instanceof ServerLevel slTau) slTau.sendParticles(ParticleTypes.SWEEP_ATTACK, boss.getX(), boss.getY() + 1.0, boss.getZ(), 20, 1.0, 0.5, 1.0, 0.1);
                level.playSound(null, boss.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2.0F, 0.5F);
                break;
            case "Sagittarius (Keshet)":
                if (level instanceof ServerLevel slKes) {
                    slKes.sendParticles(ParticleTypes.FLASH, lockedPos.x, lockedPos.y + 1, lockedPos.z, 10, 0.0, 0.0, 0.0, 0.0);
                    slKes.sendParticles(ParticleTypes.SQUID_INK, lockedPos.x, lockedPos.y + 1, lockedPos.z, 200, 6.0, 3.0, 6.0, 0.2);
                }
                level.playSound(null, BlockPos.containing(lockedPos), SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 4.0F, 0.1F);
                AABB keshetBox = new AABB(BlockPos.containing(lockedPos)).inflate(8.0D);
                for (LivingEntity v : level.getEntitiesOfClass(LivingEntity.class, keshetBox)) {
                    if (v != boss) v.hurt(level.damageSources().magic(), 40.0F);
                }
                break;

            default:
                level.playSound(null, boss.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.0F, 2.0F);
                break;
        }
    }
}