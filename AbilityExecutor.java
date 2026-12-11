package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AbilityExecutor {
    public static final net.minecraft.resources.ResourceLocation ALEPH_SPEED_ID = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "aleph_speed");
    public static final net.minecraft.resources.ResourceLocation BET_SLOW_ID = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "bet_slow");
    public static final net.minecraft.resources.ResourceLocation ZAYIN_FREEZE_ID = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "zayin_freeze");
    public static void execute(Player player, String ability) {
        if (ability.equals("none")) return;
        if (AngelUseService.handles(ability)) {   // a non-combat Angel use (docs/30)
            AngelUseService.use(player, ability);
            return;
        }
        if (MetatronCannons.waitForCannons(player, ability)) return;   // the cannons gather behind you first; it's cast as they arrive

        switch (ability) {
            case "Summon Sword": summonWeapon(player, DateALiveMod.SANDALPHON_SWORD.get(), "Summon Sword"); break;
            case "Summon Halberd": summonWeapon(player, DateALiveMod.CAMAEL_HALBERD.get(), "Summon Halberd"); break;
            case "Summon Pistol": summonWeapon(player, DateALiveMod.ZAFKIEL_PISTOL.get(), "Summon Pistol"); break;
            case "Summon Musket": summonWeapon(player, DateALiveMod.ZAFKIEL_MUSKET.get(), "Summon Musket"); break;
            case "Energy Slash": fireEnergySlash(player, false); break;
            case "Summon Yoshinon": summonWeapon(player, DateALiveMod.YOSHINON_PUPPET.get(), "Summon Yoshinon"); break;
            case "Summon Lance": summonWeapon(player, DateALiveMod.RAPHAEL_LANCE.get(), "Summon Lance"); break;
            // Gabriel's organ, Haniel's broom and Rasiel's book are no longer held: they appear in their skills (AngelEntity).
            // Metatron's cannons are a toggle: out (floating behind you, firing by themselves) or away.
            case "Summon Cannons": MetatronCannons.toggle(player); break;
            case "Summon Dark Cannons": MetatronCannons.toggle(player, Angels.Kind.DARK_CANNON); break;     // Satan's, the dark form's
            case "Cannon Auto-Fire":
                if (!isOnCooldown(player, "Cannon Auto-Fire")) {
                    setCooldown(player, "Cannon Auto-Fire", 10);
                    MetatronCannons.toggleAutoFire(player);
                }
                break;
            case "Halvanhelev (Final Sword)": castHalvanhelev(player); break;
            // === CAMAEL ===
            case "Megiddo (Cannon)": fireMegiddo(player); break;
            case "Camael (Fireball)": castCamaelFireball(player); break;
            case "Flame Pillar": castFlamePillar(player); break;

            // === ZADKIEL ===
            case "Frost Wave": castFrostWave(player); break;
            case "Ice Dome": castIceDome(player); break;
            case "Zadkiel (Blizzard)": castBlizzard(player); break;

            // === RAPHAEL ===
            case "Wind Dash": castWindDash(player); break;
            case "Hurricane": castHurricane(player); break;
            case "El Shiryon": castElShiryon(player); break;

            // === GABRIEL ===
            case "March": castMarch(player); break;
            case "Rondo": castRondo(player); break;
            case "Solo": castSolo(player); break;
            case "Requiem": castRequiem(player); break;
            case "Symphony": castSymphony(player); break;
            case "Fantasia": castFantasia(player); break;

            // === MICHAEL ===
            case "Summon Key": summonWeapon(player, DateALiveMod.MICHAEL_KEY.get(), "Summon Key"); break;
            case "Segva (Seal)": castSegva(player); break;
            case "Lataib (Teleport)": castLataibTeleport(player); break;
            case "Lataib (Meteor)": castLataibMeteor(player); break;
            case "Lataib (Redirect)": castLataibRedirect(player); break;
            case "Shifuru (Awaken)": castShifuru(player); break;
            case "Jerez (Decompose)": castJerez(player); break;
            case "Zodiac Beam": castZodiacBeam(player); break;

            // === METATRON ===
            case "Shemesh": castShemesh(player); break;
            case "Mal'akh": castMalakh(player); break;
            case "Kadour": castKadour(player); break;
            case "Artelif": castArtelif(player); break;
            case "Magen (Shield)": castMagen(player); break;

            // === RASIEL ===
            case "Omniscience (Reveal)": castOmniscience(player); break;
            case "Manifest (Draw)": castManifest(player); break;
            case "Future Scribe": castFutureScribe(player); break;
            case "Future Entry (Dodge)": castFutureEntry(player); break;

            // === HANIEL ===
            case "Kaleidoscope (Mimic)": castKaleidoscope(player); break;
            case "Thousand-Pen (Morph)": castThousandPen(player); break;
            case "Fairy Tale (Banish)": castFairyTale(player); break;
            case "Mirror Shield (Dodge)": castMirrorShield(player); break;
            // === ZAFKIEL ===
            case "Aleph (1)": castAleph(player); break;
            case "Bet (2)": castBet(player); break;
            case "Gimel (3)": castGimel(player); break;
            case "Dalet (4)": castDalet(player); break;
            case "Hei (5)": castHei(player); break;
            case "Vav (6)": castVav(player); break;
            case "Zayin (7)": castZayin(player); break;
            case "Het (8)": castHet(player); break;
            case "Tet (9)": castTet(player); break;
            case "Yud (10)": castYud(player); break;
            case "Yud Aleph (11)": castYudAleph(player); break;
            case "Yud Bet (12)": castYudBet(player); break;
            case "City of Devouring Time": toggleDevouringTime(player); break;
            case "Shadow Realm": castShadowRealm(player); break;
            // === DEMON KINGS ===
            case "Summon Dark Sword": summonWeapon(player, DateALiveMod.NAHEMAH_SWORD.get(), "Summon Dark Sword"); break;
            case "Paverschlev": castPaverschlev(player); break;
            case "Dark Energy": castDarkEnergy(player); break;
            case "Despair Ray": castDespairRay(player); break;
            case "Extirpation": castExtirpation(player); break;
            // (Beelzebub's dark book is no longer held: it appears in her skills, like Rasiel's)
            case "Grimm Tale (Wither)": castGrimmTale(player); break;
            case "Shadow Spawn": castShadowSpawn(player); break;
            case "Summon Saber": summonWeapon(player, DateALiveMod.LUCIFUGUS_SABER.get(), "Summon Saber"); break;
            // === LUCIFUGUS ===
            case "Cancer (Sartan)": castSartan(player); break;
            case "Leo (Arie)": castArie(player); break;
            case "Virgo (Betulah)": castBetulah(player); break;
            case "Libra (Moznaim)": castMoznaim(player); break;
            case "Scorpio (Akrab)": castAkrab(player); break;
            case "Aquarius (D'li)": castDli(player); break;
            case "Gemini (Teomim)": castTeomim(player); break;
            case "Taurus (Shawl)": castShawl(player); break;
            case "Sagittarius (Keshet)": castKeshet(player); break;
        }
    }

    // ===============================================================
    // ================== CUSTOM SYSTEMS (CD & NERF) =================
    // ===============================================================

    /** Whether this ability is still recharging (without saying so). */
    static boolean coolingDown(Player player, String abilityName) {
        return player.level().getGameTime() < player.getPersistentData().getLong("cd_" + abilityName);
    }

    private static boolean isOnCooldown(Player player, String abilityName) {
        long currentTick = player.level().getGameTime();
        long cooldownEnd = player.getPersistentData().getLong("cd_" + abilityName);
        if (currentTick < cooldownEnd) {
            if (player.isCreative()) return true; // Silent auto-block for creative spam
            int secondsLeft = (int) Math.ceil((cooldownEnd - currentTick) / 20.0);
            player.displayClientMessage(Component.literal("§c[" + abilityName + "] is recharging! (" + secondsLeft + "s)"), true);
            return true;
        }
        return false;
    }

    private static void setCooldown(Player player, String abilityName, int ticks) {
        ticks = SpiritProgress.cast(player, abilityName, ticks);       // experience for the use, and her casting speed
        if (player.isCreative()) {
            player.getPersistentData().putLong("cd_" + abilityName, player.level().getGameTime() + Math.min(ticks, 10));
        } else {
            player.getPersistentData().putLong("cd_" + abilityName, player.level().getGameTime() + ticks);
        }
    }

    // Helper: If Haniel is mimicking this ability, slash its power/range to 20%
    private static float getMimicNerf(Player player, String abilityName) {
        if (player.getData(DateALiveMod.SPIRIT_TYPE).equals("haniel") && player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty()) { // FIX: a Shido who sealed Haniel is not a mimic
            if (!SpiritAbilities.getAbilities("haniel").contains(abilityName)) {
                return 0.2f; // 20% efficiency!
            }
        }
        return 1.0f; // 100% efficiency
    }

    // ===============================================================
    // ================== WEAPON ABILITY LOGIC =======================
    // ===============================================================
    /** Sandalphon's charged Energy Slash (held right-click, let go at full charge): bigger, through the ground, cutting it. */
    public static void fireChargedEnergySlash(Player player) {
        fireEnergySlash(player, true);
    }

    /** The crescent of a charged slash is tipped this much (degrees), like a diagonal cut. */
    static final float CHARGED_SLASH_ROLL = -20.0F;

    private static void fireEnergySlash(Player player, boolean charged) {
        Level level = player.level();
        Item sword = DateALiveMod.SANDALPHON_SWORD.get();
        if (player.getMainHandItem().getItem() != sword) {
            player.displayClientMessage(Component.literal("§cYou must be holding Sandalphon to do this!"), true);
            return;
        }
        if (player.getCooldowns().isOnCooldown(sword)) return;

        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 2 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Energy Slash")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Energy Slash");
            SpiritProgress.pay(player, cost, "Energy Slash");
            player.getCooldowns().addCooldown(sword, 20);

            EnergySlashEntity slash = new EnergySlashEntity(level, player);
            slash.setStyle(charged, charged ? CHARGED_SLASH_ROLL : 0.0F);
            slash.getPersistentData().putInt("power_multiplier", (int) Math.max(1, powerMultiplier * mimicNerf));
            slash.getPersistentData().putBoolean("is_shido", isShido);
            slash.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 3.0F * mimicNerf, 1.0F);
            level.addFreshEntity(slash);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.5F);
        }
    }

    private static void fireMegiddo(Player player) {
        Level level = player.level();
        Item halberd = DateALiveMod.CAMAEL_HALBERD.get();
        if (player.getMainHandItem().getItem() != halberd) {
            player.displayClientMessage(Component.literal("§cYou must be holding Halberd to fire Megiddo!"), true);
            return;
        }
        if (player.getCooldowns().isOnCooldown(halberd)) return;

        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 15 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Megiddo (Cannon)")) return;

        if (!level.isClientSide()) {
            SpiritProgress.pay(player, cost, "Megiddo (Cannon)");
            player.getCooldowns().addCooldown(halberd, 100);
            // the halberd unfolds into its cannon in her hands; it fires (megiddoBlast) once it has unfolded
            CamaelCannon.cast(player);
        }
    }

    /** Megiddo's blast, from the halberd's cannon form (CamaelCannon), where she looks as it goes off. */
    static void megiddoBlast(Player player) {
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        {
            float mimicNerf = getMimicNerf(player, "Megiddo (Cannon)");

            // 1. Calculate trajectory and exact impact point
            double maxRange = (30.0 + (5.0 * powerMultiplier)) * mimicNerf;
            if (isShido) maxRange *= 0.6;

            net.minecraft.world.phys.HitResult hitResult = player.pick(maxRange, 0.0F, false);
            net.minecraft.world.phys.Vec3 impactPos = hitResult.getLocation();

            net.minecraft.world.phys.Vec3 eyePos = player.getEyePosition();
            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);

            if (level instanceof ServerLevel serverLevel) {
                // 2. Draw a massive, thick beam of fire and lava leading to the impact point
                double distanceToImpact = eyePos.distanceTo(impactPos);
                for (double d = 0; d < distanceToImpact; d += 0.5) {
                    net.minecraft.world.phys.Vec3 p = eyePos.add(lookVec.scale(d));
                    serverLevel.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 10, 0.4, 0.4, 0.4, 0.05);
                    serverLevel.sendParticles(ParticleTypes.LAVA, p.x, p.y, p.z, 2, 0.2, 0.2, 0.2, 0.0);
                }

                // 3. Trigger the massive explosion at the coordinates!
                float explosionRadius = (3.0F + (powerMultiplier * 1.0F)) * mimicNerf;
                if (isShido) explosionRadius *= 0.6F;

                level.explode(player, impactPos.x, impactPos.y, impactPos.z, explosionRadius, Level.ExplosionInteraction.TNT);

                // 4. Over-the-top explosion visuals and audio
                serverLevel.sendParticles(ParticleTypes.FLASH, impactPos.x, impactPos.y, impactPos.z, 5, 1.0, 1.0, 1.0, 0.0);
                serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, impactPos.x, impactPos.y, impactPos.z, 100, explosionRadius, explosionRadius, explosionRadius, 0.2);

                level.playSound(null, player.blockPosition(), SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.PLAYERS, 2.0F, 0.8F);
                level.playSound(null, BlockPos.containing(impactPos), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 4.0F, 0.5F);
            }

            // 5. Scorch anything caught directly inside the beam path before the explosion
            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().expandTowards(lookVec.scale(maxRange)).inflate(3.0D);
            java.util.List<net.minecraft.world.entity.Entity> targets = level.getEntities(player, hitBox);
            float damage = 12.0F * powerMultiplier * mimicNerf;
            if (isShido) damage *= 0.5F;

            for (net.minecraft.world.entity.Entity target : targets) {
                net.minecraft.world.phys.Vec3 dirToTarget = target.position().subtract(player.position()).normalize();
                if (BeamTargeting.isHit(player, lookVec, target, 2.0D) && target != player) {
                    target.hurt(level.damageSources().inFire(), damage);
                    target.igniteForSeconds((int) (5 * powerMultiplier * mimicNerf));
                }
            }
        }
    }
    private static void castCamaelFireball(Player player) {
        if (isOnCooldown(player, "Camael (Fireball)")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 10 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Camael (Fireball)")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Camael (Fireball)");
            SpiritProgress.pay(player, cost, "Camael (Fireball)");
            setCooldown(player, "Camael (Fireball)", 60);

            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);

            net.minecraft.world.entity.projectile.LargeFireball fireball = new net.minecraft.world.entity.projectile.LargeFireball(net.minecraft.world.entity.EntityType.FIREBALL, level);
            fireball.setPos(player.getX() + lookVec.x, player.getEyeY(), player.getZ() + lookVec.z);
            fireball.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.0F, 1.0F);

            // Scale the fireball's explosion power based on the player's throttle!
            net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
            fireball.saveWithoutId(tag);
            tag.putByte("ExplosionPower", (byte) Math.max(1, (2 + powerMultiplier) * mimicNerf));
            fireball.load(tag);

            level.addFreshEntity(fireball);
            level.playSound(null, player.blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 2.0F, 0.8F);
        }
    }

    private static void castFlamePillar(Player player) {
        if (isOnCooldown(player, "Flame Pillar")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 20 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Flame Pillar")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Flame Pillar");
            SpiritProgress.pay(player, cost, "Flame Pillar");
            setCooldown(player, "Flame Pillar", 200);

            double radius = (4.0 + powerMultiplier) * mimicNerf;

            if (level instanceof ServerLevel serverLevel) {
                // Draw a massive cylinder of fire erupting from the ground
                for (double yOffset = 0; yOffset < 6; yOffset += 0.5) {
                    serverLevel.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + yOffset, player.getZ(), 30, radius/2, 0.0, radius/2, 0.1);
                    serverLevel.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + yOffset, player.getZ(), 5, radius/2, 0.0, radius/2, 0.0);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 2.0F, 0.5F);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 1.5F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().inflate(radius);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

            float damage = 10.0F * powerMultiplier * mimicNerf;
            if (isShido) damage *= 0.5F;

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    target.hurt(level.damageSources().inFire(), damage);
                    target.igniteForSeconds((int)(5 * powerMultiplier * mimicNerf)); // Set them on fire
                    target.setDeltaMovement(0, 0.8, 0); // Knock them violently upward inside the pillar
                    target.hurtMarked = true;
                }
            }
        }
    }
    private static void summonWeapon(Player player, Item weaponItem, String ability) {
        boolean alreadyHasWeapon = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).getItem() == weaponItem) {
                alreadyHasWeapon = true;
                break;
            }
        }
        if (alreadyHasWeapon) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                if (player.getInventory().getItem(i).getItem() == weaponItem) {
                    player.getInventory().setItem(i, ItemStack.EMPTY);
                }
            }
            if (!player.level().isClientSide()) {
                player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
                if (player.level() instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1, player.getZ(), 15, 0.5, 0.5, 0.5, 0.05);
                }
            }
            player.displayClientMessage(Component.literal("§8Weapon dismissed."), true);
            return;
        }

        if (!SpiritProgress.canPay(player, 10, ability)) return;
        if (!player.level().isClientSide()) {
            SpiritProgress.pay(player, 10, ability);
        }
        ItemStack currentMainHand = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!currentMainHand.isEmpty() && !(currentMainHand.getItem() instanceof SpiritWeaponItem)) {
            if (!player.getInventory().add(currentMainHand.copy())) {
                player.drop(currentMainHand.copy(), false);
            }
            currentMainHand.shrink(currentMainHand.getCount());
        }
        for (int i = 0; i < 36; i++) {
            if (player.getInventory().getItem(i).getItem() instanceof SpiritWeaponItem) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weaponItem));
        player.level().playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5F, 2.0F);
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.ENCHANTED_HIT, player.getX(), player.getY() + 1, player.getZ(), 20, 0.5, 0.5, 0.5, 0.2);
        }
    }


    // ===============================================================
    // ================== ZADKIEL ABILITY LOGIC ======================
    // ===============================================================

    private static void castFrostWave(Player player) {
        if (isOnCooldown(player, "Frost Wave")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 5 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Frost Wave")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Frost Wave");
            SpiritProgress.pay(player, cost, "Frost Wave");
            setCooldown(player, "Frost Wave", 40);

            double range = (15.0 + (3.0 * powerMultiplier)) * mimicNerf;
            if (isShido) range *= 0.6;
            net.minecraft.world.phys.Vec3 eyePos = player.getEyePosition();
            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);

            if (level instanceof ServerLevel serverLevel) {
                for (double d = 0; d < range; d += 0.5) {
                    net.minecraft.world.phys.Vec3 p = eyePos.add(lookVec.scale(d));
                    serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 10, 0.5, 0.5, 0.5, 0.05);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 2.0F, 1.0F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().expandTowards(lookVec.scale(range)).inflate(2.0D);
            java.util.List<net.minecraft.world.entity.Entity> targets = level.getEntities(player, hitBox);
            float damage = 5.0F * powerMultiplier * mimicNerf;
            if (isShido) damage *= 0.5F;

            for (net.minecraft.world.entity.Entity target : targets) {
                if (target instanceof net.minecraft.world.entity.LivingEntity livingTarget && target != player) {
                    net.minecraft.world.phys.Vec3 dirToTarget = target.position().subtract(player.position()).normalize();
                    if (BeamTargeting.isHit(player, lookVec, target, 2.0D)) {
                        livingTarget.hurt(level.damageSources().freeze(), damage);
                        livingTarget.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, (int)(100 * powerMultiplier * mimicNerf), 2));
                    }
                }
            }
        }
    }

    private static void castIceDome(Player player) {
        if (isOnCooldown(player, "Ice Dome")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 20 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Ice Dome")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Ice Dome");
            SpiritProgress.pay(player, cost, "Ice Dome");
            setCooldown(player, "Ice Dome", 300);

            int radius = (int) Math.max(2, (3 + powerMultiplier) * mimicNerf);
            if (isShido) radius -= 1;
            BlockPos center = player.blockPosition();

            for (int x = -radius; x <= radius; x++) {
                for (int y = -radius; y <= radius; y++) {
                    for (int z = -radius; z <= radius; z++) {
                        double distance = Math.sqrt(x*x + y*y + z*z);
                        // Fuzz the radius by +/- 0.5 blocks for organic crystal growth
                        double fuzzyRadius = radius + (level.random.nextDouble() - 0.5);

                        if (distance >= fuzzyRadius - 0.8 && distance <= fuzzyRadius + 0.8) {
                            BlockPos pos = center.offset(x, y + (radius/2), z);
                            if (level.getBlockState(pos).canBeReplaced() || level.getBlockState(pos).isAir()) {
                                level.setBlock(pos, Blocks.ICE.defaultBlockState(), 3);
                            }
                        }
                    }
                }
            }
            level.playSound(null, center, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 2.0F, 0.5F);
        }
    }
    private static void castHalvanhelev(Player player) {
        if (isOnCooldown(player, "Halvanhelev (Final Sword)")) return;
        Level level = player.level();
        Item sword = DateALiveMod.SANDALPHON_SWORD.get();
        if (player.getMainHandItem().getItem() != sword) {
            player.displayClientMessage(Component.literal("§cYou must be holding Sandalphon!"), true);
            return;
        }

        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 35 * powerMultiplier;
        if (!SpiritProgress.canPay(player, cost, "Halvanhelev (Final Sword)")) return;

        if (!level.isClientSide()) {
            SpiritProgress.pay(player, cost, "Halvanhelev (Final Sword)");
            setCooldown(player, "Halvanhelev (Final Sword)", 500);
            // the throne's pieces gather into the giant sword, which comes down ahead of you (HalvanhelevEntity)
            if (level instanceof ServerLevel sl) HalvanhelevEntity.cast(sl, player, powerMultiplier);
        }
    }
    private static void castBlizzard(Player player) {
        if (isOnCooldown(player, "Zadkiel (Blizzard)")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 40 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Zadkiel (Blizzard)")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Zadkiel (Blizzard)");
            SpiritProgress.pay(player, cost, "Zadkiel (Blizzard)");
            setCooldown(player, "Zadkiel (Blizzard)", 600);

            double radius = (10.0 + (5.0 * powerMultiplier)) * mimicNerf;
            if (isShido) radius *= 0.6;

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ITEM_SNOWBALL, player.getX(), player.getY() + 1.0, player.getZ(), 200, radius/2, 2.0, radius/2, 0.2);
                serverLevel.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 100, radius/2, 2.0, radius/2, 0.1);
                level.playSound(null, player.blockPosition(), SoundEvents.WEATHER_RAIN, SoundSource.PLAYERS, 3.0F, 0.1F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().inflate(radius);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);
            float damage = 8.0F * powerMultiplier * mimicNerf;
            if (isShido) damage *= 0.5F;

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    target.hurt(level.damageSources().freeze(), damage);
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, (int)(200 * powerMultiplier * mimicNerf), 4));
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, (int)(200 * powerMultiplier * mimicNerf), 2));
                    BlockPos targetPos = target.blockPosition();
                    if (level.getBlockState(targetPos).isAir()) {
                        level.setBlock(targetPos, Blocks.ICE.defaultBlockState(), 3);
                    }
                }
            }
        }
    }

    // ===============================================================
    // ================== RAPHAEL ABILITY LOGIC ======================
    // ===============================================================

    private static void castWindDash(Player player) {
        if (isOnCooldown(player, "Wind Dash")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 3 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Wind Dash")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Wind Dash");
            SpiritProgress.pay(player, cost, "Wind Dash");
            setCooldown(player, "Wind Dash", 40);

            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);
            double dashSpeed = (1.5 + (powerMultiplier * 0.5)) * mimicNerf;
            if (isShido) dashSpeed *= 0.7;

            player.setDeltaMovement(lookVec.x * dashSpeed, lookVec.y * dashSpeed, lookVec.z * dashSpeed);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.5, 0.5, 0.5, 0.2);
                serverLevel.sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 1.0, player.getZ(), 15, 0.5, 0.5, 0.5, 0.1);
                level.playSound(null, player.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 2.0F, 1.5F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().inflate(2.0D).move(lookVec.scale(2.0));
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);
            float damage = 4.0F * powerMultiplier * mimicNerf;

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    target.hurt(level.damageSources().flyIntoWall(), damage);
                    target.knockback(1.5F * mimicNerf, -lookVec.x, -lookVec.z);
                }
            }
        }
    }

    private static void castHurricane(Player player) {
        if (isOnCooldown(player, "Hurricane")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 15 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Hurricane")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Hurricane");
            SpiritProgress.pay(player, cost, "Hurricane");
            setCooldown(player, "Hurricane", 200);

            double radius = (6.0 + (2.0 * powerMultiplier)) * mimicNerf;
            if (isShido) radius *= 0.7;

            if (level instanceof ServerLevel serverLevel) {
                for(int i = 0; i < 50; i++) {
                    double offsetX = (level.random.nextDouble() - 0.5) * radius * 2;
                    double offsetZ = (level.random.nextDouble() - 0.5) * radius * 2;
                    serverLevel.sendParticles(ParticleTypes.CLOUD, player.getX() + offsetX, player.getY(), player.getZ() + offsetZ, 1, 0, 1.0, 0, 0.1);
                    serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX() + offsetX, player.getY() + 1.0, player.getZ() + offsetZ, 1, 0, 0, 0, 0);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 2.0F, 0.5F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().inflate(radius);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

            float damage = 6.0F * powerMultiplier * mimicNerf;
            double upwardForce = (0.8 + (powerMultiplier * 0.2)) * mimicNerf;
            if (isShido) {
                damage *= 0.5F;
                upwardForce *= 0.8;
            }

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    target.hurt(level.damageSources().magic(), damage);
                    target.setDeltaMovement(0, upwardForce, 0);
                    target.hurtMarked = true;
                }
            }
        }
    }

    private static void castElShiryon(Player player) {
        if (isOnCooldown(player, "El Shiryon")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 25 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "El Shiryon")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "El Shiryon");
            SpiritProgress.pay(player, cost, "El Shiryon");
            setCooldown(player, "El Shiryon", 400);

            double range = (25.0 + (5.0 * powerMultiplier)) * mimicNerf;
            if (isShido) range *= 0.6;
            net.minecraft.world.phys.Vec3 eyePos = player.getEyePosition();
            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);

            if (level instanceof ServerLevel serverLevel) {
                for (double d = 0; d < range; d += 0.5) {
                    net.minecraft.world.phys.Vec3 p = eyePos.add(lookVec.scale(d));
                    serverLevel.sendParticles(ParticleTypes.POOF, p.x, p.y, p.z, 5, 0.3, 0.3, 0.3, 0.05);
                    serverLevel.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0.1);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.PLAYERS, 3.0F, 0.8F);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 2.0F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().expandTowards(lookVec.scale(range)).inflate(3.0D);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);
            float damage = 10.0F * powerMultiplier * mimicNerf;
            if (isShido) damage *= 0.5F;

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    net.minecraft.world.phys.Vec3 dirToTarget = target.position().subtract(player.position()).normalize();
                    if (BeamTargeting.isHit(player, lookVec, target, 1.5D)) {
                        target.hurt(level.damageSources().magic(), damage);
                        target.knockback(2.0F * mimicNerf, -lookVec.x, -lookVec.z);
                    }
                }
            }
        }
    }

    // ===============================================================
    // ================== GABRIEL ABILITY LOGIC ======================
    // ===============================================================

    private static void toggleSong(Player player, String songName) {
        String currentSong = player.getData(DateALiveMod.ACTIVE_SONG);
        if (currentSong.equals(songName)) {
            player.setData(DateALiveMod.ACTIVE_SONG, "none");
            player.displayClientMessage(Component.literal("§e[Music Stopped] You ended the song."), true);
        } else {
            player.setData(DateALiveMod.ACTIVE_SONG, songName);
            player.displayClientMessage(Component.literal("§d[Music Started] Now performing: " + songName + "!"), true);
            AngelEntity.keep(player, Angels.Kind.ORGAN);       // her organ rises behind her and plays while the song lasts
        }
    }

    private static void castMarch(Player player) {
        if (isOnCooldown(player, "March")) return;
        if (!player.level().isClientSide()) {
            setCooldown(player, "March", 20);
            toggleSong(player, "March");
        }
    }

    private static void castRequiem(Player player) {
        if (isOnCooldown(player, "Requiem")) return;
        if (!player.level().isClientSide()) {
            setCooldown(player, "Requiem", 20);
            toggleSong(player, "Requiem");
        }
    }

    private static void castFantasia(Player player) {
        if (isOnCooldown(player, "Fantasia")) return;
        if (!player.level().isClientSide()) {
            setCooldown(player, "Fantasia", 20);
            toggleSong(player, "Fantasia");
        }
    }

    private static void castRondo(Player player) {
        if (isOnCooldown(player, "Rondo")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 15 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Rondo")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Rondo");
            SpiritProgress.pay(player, cost, "Rondo");
            setCooldown(player, "Rondo", 100);
            AngelEntity.act(player, Angels.Kind.ORGAN, "blast");

            double range = (15.0 + (5.0 * powerMultiplier)) * mimicNerf;
            if (isShido) range *= 0.6;
            net.minecraft.world.phys.Vec3 eyePos = player.getEyePosition();
            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);

            if (level instanceof ServerLevel serverLevel) {
                for (double d = 0; d < range; d += 1.0) {
                    net.minecraft.world.phys.Vec3 p = eyePos.add(lookVec.scale(d));
                    serverLevel.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 1.0F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().expandTowards(lookVec.scale(range)).inflate(2.0D);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);
            float damage = 4.0F * powerMultiplier * mimicNerf;
            if (isShido) damage *= 0.5F;

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    net.minecraft.world.phys.Vec3 dirToTarget = target.position().subtract(player.position()).normalize();
                    if (BeamTargeting.isHit(player, lookVec, target, 2.0D)) {
                        target.hurt(level.damageSources().magic(), damage);
                        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, (int)(60 * powerMultiplier * mimicNerf), 10));
                    }
                }
            }
        }
    }

    private static void castSolo(Player player) {
        if (isOnCooldown(player, "Solo")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 20 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Solo")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Solo");
            SpiritProgress.pay(player, cost, "Solo");
            setCooldown(player, "Solo", 300);
            AngelEntity.act(player, Angels.Kind.ORGAN, "blast");

            double radius = (10.0 + (2.0 * powerMultiplier)) * mimicNerf;
            if (isShido) radius *= 0.6;

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.NOTE, player.getX(), player.getY() + 1.0, player.getZ(), 40, radius/2, 0.5, radius/2, 0.8);
                level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 2.0F, 0.8F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().inflate(radius);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    if (target instanceof Player pTarget) {
                        pTarget.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, (int)(100 * powerMultiplier * mimicNerf), 10));
                        pTarget.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, (int)(100 * powerMultiplier * mimicNerf), 0));
                        pTarget.displayClientMessage(Component.literal("§cGabriel's Solo has paralyzed you!"), true);
                    } else if (target instanceof net.minecraft.world.entity.Mob mobTarget) {
                        mobTarget.setTarget(null);
                        mobTarget.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, (int)(200 * powerMultiplier * mimicNerf), 0));
                    }
                }
            }
        }
    }

    private static void castSymphony(Player player) {
        if (isOnCooldown(player, "Symphony")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 20 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Symphony")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Symphony");
            SpiritProgress.pay(player, cost, "Symphony");
            setCooldown(player, "Symphony", 60);
            AngelEntity.act(player, Angels.Kind.ORGAN, "blast");

            net.minecraft.world.phys.Vec3 eyePos = player.getEyePosition();
            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);
            double range = 8.0 * mimicNerf;

            if (level instanceof ServerLevel serverLevel) {
                for (double d = 0; d < range; d += 0.5) {
                    net.minecraft.world.phys.Vec3 p = eyePos.add(lookVec.scale(d));
                    serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y - 0.5 + (d/4.0), p.z, 1, 0.0, 0.0, 0.0, 0.0);
                    serverLevel.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 1.0F, 1.5F);
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 0.8F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().expandTowards(lookVec.scale(range)).inflate(1.5D);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);
            float damage = 12.0F * powerMultiplier * mimicNerf;
            if (isShido) damage *= 0.5F;

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    net.minecraft.world.phys.Vec3 dirToTarget = target.position().subtract(player.position()).normalize();
                    if (BeamTargeting.isHit(player, lookVec, target, 3.0D)) {
                        target.hurt(level.damageSources().magic(), damage);
                        target.knockback(1.0F * mimicNerf, -lookVec.x, -lookVec.z);
                    }
                }
            }
        }
    }

    // ===============================================================
    // ================== MICHAEL ABILITY LOGIC ======================
    // ===============================================================

    private static void castSegva(Player player) {
        if (isOnCooldown(player, "Segva (Seal)")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 15 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Segva (Seal)")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Segva (Seal)");
            SpiritProgress.pay(player, cost, "Segva (Seal)");
            setCooldown(player, "Segva (Seal)", 400);

            double range = 20.0 * mimicNerf;
            net.minecraft.world.phys.HitResult hitResult = player.pick(range, 0.0F, false);
            net.minecraft.world.phys.Vec3 targetPos = hitResult.getLocation();

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ENCHANT, targetPos.x, targetPos.y + 1, targetPos.z, 30, 0.5, 1.0, 0.5, 0.1);
                level.playSound(null, BlockPos.containing(targetPos), SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 2.0F, 0.5F);
            }

            net.minecraft.world.phys.AABB hitBox = new net.minecraft.world.phys.AABB(targetPos.x - 2, targetPos.y - 2, targetPos.z - 2, targetPos.x + 2, targetPos.y + 2, targetPos.z + 2);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);
            int lockDuration = (int)(200 * powerMultiplier * mimicNerf);

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, lockDuration, 4));
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, lockDuration, 4));
                    if (target instanceof Player pTarget) {
                        for (int i = 0; i < 9; i++) {
                            pTarget.getCooldowns().addCooldown(pTarget.getInventory().getItem(i).getItem(), lockDuration);
                        }
                        pTarget.displayClientMessage(Component.literal("§cYour abilities and weapons have been locked by Segva!"), true);
                    }
                }
            }
        }
    }

    private static void castLataibTeleport(Player player) {
        if (isOnCooldown(player, "Lataib (Teleport)")) return;
        Level level = player.level();
        int cost = 5;
        if (!SpiritProgress.canPay(player, cost, "Lataib (Teleport)")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Lataib (Teleport)");
            SpiritProgress.pay(player, cost, "Lataib (Teleport)");
            setCooldown(player, "Lataib (Teleport)", 60);

            net.minecraft.world.phys.HitResult hitResult = player.pick(40.0 * mimicNerf, 0.0F, false);
            net.minecraft.world.phys.Vec3 tpPos = hitResult.getLocation();

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1, player.getZ(), 20, 0.5, 1.0, 0.5, 0.1);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
            }

            player.teleportTo(tpPos.x, tpPos.y, tpPos.z);

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.PORTAL, tpPos.x, tpPos.y + 1, tpPos.z, 20, 0.5, 1.0, 0.5, 0.1);
                level.playSound(null, BlockPos.containing(tpPos), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        }
    }

    private static void castLataibMeteor(Player player) {
        if (isOnCooldown(player, "Lataib (Meteor)")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 20 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Lataib (Meteor)")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Lataib (Meteor)");
            SpiritProgress.pay(player, cost, "Lataib (Meteor)");
            setCooldown(player, "Lataib (Meteor)", 300);

            net.minecraft.world.phys.HitResult hitResult = player.pick(30.0 * mimicNerf, 0.0F, false);
            net.minecraft.world.phys.Vec3 targetPos = hitResult.getLocation();

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.PORTAL, targetPos.x, targetPos.y + 10, targetPos.z, 50, 2.0, 0.1, 2.0, 0.1);
                level.playSound(null, BlockPos.containing(targetPos), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 2.0F, 0.5F);
            }

            net.minecraft.world.entity.projectile.LargeFireball meteor = new net.minecraft.world.entity.projectile.LargeFireball(net.minecraft.world.entity.EntityType.FIREBALL, level);
            meteor.setPos(targetPos.x, targetPos.y + 15, targetPos.z);
            meteor.shoot(0, -1, 0, 2.0F, 1.0F);

            net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
            meteor.saveWithoutId(tag);
            tag.putByte("ExplosionPower", (byte) Math.max(1, (3 + powerMultiplier) * mimicNerf));
            meteor.load(tag);
            level.addFreshEntity(meteor);
        }
    }

    private static void castLataibRedirect(Player player) {
        if (isOnCooldown(player, "Lataib (Redirect)")) return;
        Level level = player.level();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 10 * powerMultiplier;

        if (!SpiritProgress.canPay(player, cost, "Lataib (Redirect)")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Lataib (Redirect)");
            SpiritProgress.pay(player, cost, "Lataib (Redirect)");
            setCooldown(player, "Lataib (Redirect)", 600);

            int duration = (int)(100 * powerMultiplier * mimicNerf);

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.0, player.getZ(), 50, 1.0, 1.0, 1.0, 0.5);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 2.0F);
            }

            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, duration, 4));
            player.displayClientMessage(Component.literal("§dSpace Locked: Redirecting all incoming attacks to the void!"), true);
        }
    }

    private static void castShifuru(Player player) {
        if (isOnCooldown(player, "Shifuru (Awaken)")) return;
        Level level = player.level();
        int cost = 30;

        if (!SpiritProgress.canPay(player, cost, "Shifuru (Awaken)")) return;

        Item currentItem = player.getMainHandItem().getItem();
        if (currentItem != DateALiveMod.MICHAEL_KEY.get()) {
            player.displayClientMessage(Component.literal("§cYou must be holding Michael's Key form to Awaken it!"), true);
            return;
        }

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Shifuru (Awaken)");
            SpiritProgress.pay(player, cost, "Shifuru (Awaken)");
            setCooldown(player, "Shifuru (Awaken)", 1200);

            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DateALiveMod.MICHAEL_HALBERD.get()));
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 100, 1.0, 1.0, 1.0, 0.1);
                level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 1.0F, 1.5F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().inflate(15.0 * mimicNerf);
            java.util.List<Player> targets = level.getEntitiesOfClass(Player.class, hitBox);

            for (Player target : targets) {
                if (target.getData(DateALiveMod.IS_TRANSFORMED) || !target.getData(DateALiveMod.SEALED_SPIRITS).isEmpty()) {
                    ReiryokuPool.fill(target);                                          // or her magicules, with Tensura (docs/41)
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, (int)(600 * mimicNerf), 2));
                    target.displayClientMessage(Component.literal("§eMichael's Shifuru has unlocked your true potential! Reiryoku restored!"), true);
                }
            }
        }
    }

    private static void castJerez(Player player) {
        if (isOnCooldown(player, "Jerez (Decompose)")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 50 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Jerez (Decompose)")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Jerez (Decompose)");
            SpiritProgress.pay(player, cost, "Jerez (Decompose)");
            setCooldown(player, "Jerez (Decompose)", 600);

            double radius = (5.0 + (2.0 * powerMultiplier)) * mimicNerf;
            if (isShido) radius *= 0.6;

            net.minecraft.world.phys.HitResult hitResult = player.pick(20.0 * mimicNerf, 0.0F, false);
            BlockPos center = BlockPos.containing(hitResult.getLocation());

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SONIC_BOOM, center.getX(), center.getY(), center.getZ(), 10, radius/2, radius/2, radius/2, 0.0);
                level.playSound(null, center, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 3.0F, 0.5F);
            }

            int r = (int) radius;
            // FIX: the crater is carved over several ticks, from the middle outwards (BlockCarver). It used to change up to tens of
            // thousands of blocks in ONE tick with full neighbour updates, which froze the server.
            if (level instanceof ServerLevel craterLevel) {
                BlockCarver.scheduleCrater(craterLevel, center, r, 1.0D, 0.8D);
            }

            net.minecraft.world.phys.AABB hitBox = new net.minecraft.world.phys.AABB(center).inflate(radius);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);
            float damage = 15.0F * powerMultiplier * mimicNerf;
            if (isShido) damage *= 0.5F;

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    target.hurt(level.damageSources().magic(), damage);
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, (int)(200 * mimicNerf), 4));
                }
            }
        }
    }

    private static void castZodiacBeam(Player player) {
        if (isOnCooldown(player, "Zodiac Beam")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 20 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Zodiac Beam")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Zodiac Beam");
            SpiritProgress.pay(player, cost, "Zodiac Beam");
            setCooldown(player, "Zodiac Beam", 300);

            double range = (30.0 + (5.0 * powerMultiplier)) * mimicNerf;
            if (isShido) range *= 0.6;
            net.minecraft.world.phys.Vec3 eyePos = player.getEyePosition();
            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);

            if (level instanceof ServerLevel serverLevel) {
                for (double d = 0; d < range; d += 0.5) {
                    net.minecraft.world.phys.Vec3 p = eyePos.add(lookVec.scale(d));
                    serverLevel.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0.05);
                    serverLevel.sendParticles(ParticleTypes.FIREWORK, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.05);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 2.0F, 1.5F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().expandTowards(lookVec.scale(range)).inflate(2.0D);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);
            float damage = 10.0F * powerMultiplier * mimicNerf;
            if (isShido) damage *= 0.5F;

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    net.minecraft.world.phys.Vec3 dirToTarget = target.position().subtract(player.position()).normalize();
                    if (BeamTargeting.isHit(player, lookVec, target, 1.5D)) {
                        target.hurt(level.damageSources().magic(), damage);
                        target.igniteForSeconds((int)(5 * mimicNerf));
                    }
                }
            }
        }
    }

    // ===============================================================
    // ================== METATRON ABILITY LOGIC =====================
    // ===============================================================

    private static void castShemesh(Player player) {
        if (isOnCooldown(player, "Shemesh")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 30 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Shemesh")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Shemesh");
            SpiritProgress.pay(player, cost, "Shemesh");
            setCooldown(player, "Shemesh", 400);

            net.minecraft.world.phys.HitResult hitResult = player.pick(40.0 * mimicNerf, 0.0F, false);
            net.minecraft.world.phys.Vec3 targetPos = hitResult.getLocation();

            if (level instanceof ServerLevel serverLevel) {
                int barrageCount = (int) Math.max(1, (6 + (powerMultiplier * 2)) * mimicNerf);
                java.util.List<net.minecraft.world.phys.Vec3> strikes = new java.util.ArrayList<>();
                for (int i = 0; i < barrageCount; i++) {
                    double offsetX = (level.random.nextDouble() - 0.5) * 15 * mimicNerf;
                    double offsetZ = (level.random.nextDouble() - 0.5) * 15 * mimicNerf;
                    strikes.add(new net.minecraft.world.phys.Vec3(targetPos.x + offsetX, targetPos.y, targetPos.z + offsetZ));

                    serverLevel.sendParticles(ParticleTypes.END_ROD, targetPos.x + offsetX, targetPos.y + 20, targetPos.z + offsetZ, 20, 0.1, 10.0, 0.1, 0.1);

                    float explosionSize = (2.0F + (powerMultiplier * 0.5F)) * mimicNerf;
                    if (isShido) explosionSize *= 0.6F;

                    level.explode(player, targetPos.x + offsetX, targetPos.y, targetPos.z + offsetZ, explosionSize, Level.ExplosionInteraction.TNT);
                }
                MetatronCannons.volley(player, strikes);              // her cannons fire on the places it strikes
                level.playSound(null, BlockPos.containing(targetPos), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 3.0F, 0.5F);
            }
        }
    }

    private static void castMalakh(Player player) {
        if (isOnCooldown(player, "Mal'akh")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 15 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Mal'akh")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Mal'akh");
            SpiritProgress.pay(player, cost, "Mal'akh");
            setCooldown(player, "Mal'akh", 600);

            int duration = (int)(400 * powerMultiplier * mimicNerf);
            player.getPersistentData().putInt("malakh_flight_ticks", duration);

            net.minecraft.world.entity.ai.attributes.AttributeInstance speedAttr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            if (speedAttr != null) {
                speedAttr.removeModifier(SpiritFormEvents.MALAKH_SPEED_ID);
                speedAttr.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(SpiritFormEvents.MALAKH_SPEED_ID, 0.05 * powerMultiplier * mimicNerf, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
            }
            player.getAbilities().mayfly = true;
            player.getAbilities().setFlyingSpeed(0.05F + (0.03F * powerMultiplier * mimicNerf));
            player.onUpdateAbilities();

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.FIREWORK, player.getX(), player.getY() + 1.0, player.getZ(), 50, 1.0, 1.0, 1.0, 0.2);
                level.playSound(null, player.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 2.0F, 1.5F);
            }
            player.displayClientMessage(Component.literal("§eMal'akh Formation: Flight parameters engaged!"), true);
        }
    }

    private static void castKadour(Player player) {
        if (isOnCooldown(player, "Kadour")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 10 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Kadour")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Kadour");
            SpiritProgress.pay(player, cost, "Kadour");
            setCooldown(player, "Kadour", 100);

            double radius = 25.0 * mimicNerf;
            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().inflate(radius);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

            int maxTargets = Math.max(1, (int)((2 + powerMultiplier) * mimicNerf));
            int count = 0;
            float damage = 8.0F * powerMultiplier * mimicNerf;
            if (isShido) damage *= 0.6F;

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player && !target.isAlliedTo(player) && count < maxTargets) {
                    if (level instanceof ServerLevel serverLevel) {
                        // from one of her cannons if they're out (it turns and fires), else from her
                        net.minecraft.world.phys.Vec3 aim = target.position().add(0, target.getBbHeight() * 0.6, 0);
                        net.minecraft.world.phys.Vec3 from = MetatronCannons.origin(player, count, aim);
                        double distance = from.distanceTo(aim);
                        net.minecraft.world.phys.Vec3 dir = aim.subtract(from).normalize();
                        for (double d = 0; d < distance; d += 0.5) {
                            net.minecraft.world.phys.Vec3 p = from.add(dir.scale(d));
                            serverLevel.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                        }
                    }
                    target.hurt(level.damageSources().magic(), damage);
                    count++;
                }
            }
            if (count > 0) {
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 2.0F, 2.0F);
            }
        }
    }

    private static void castArtelif(Player player) {
        if (isOnCooldown(player, "Artelif")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 40 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Artelif")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Artelif");
            SpiritProgress.pay(player, cost, "Artelif");
            setCooldown(player, "Artelif", 400);

            double range = (35.0 + (5.0 * powerMultiplier)) * mimicNerf;
            if (isShido) range *= 0.6;

            net.minecraft.world.phys.Vec3 eyePos = player.getEyePosition();
            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);

            if (level instanceof ServerLevel serverLevel) {
                for (double d = 0; d < range; d += 0.5) {
                    net.minecraft.world.phys.Vec3 p = eyePos.add(lookVec.scale(d));
                    serverLevel.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 5, 0.5, 0.5, 0.5, 0.05);
                    serverLevel.sendParticles(ParticleTypes.FLASH, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                MetatronCannons.volley(player, java.util.List.of(eyePos.add(lookVec.scale(Math.min(range, 24.0)))));   // her cannons fire with it
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 3.0F, 1.5F);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0F, 0.5F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().expandTowards(lookVec.scale(range)).inflate(3.0D);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

            float damage = 20.0F * powerMultiplier * mimicNerf;
            if (isShido) damage *= 0.5F;

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    net.minecraft.world.phys.Vec3 dirToTarget = target.position().subtract(player.position()).normalize();
                    if (BeamTargeting.isHit(player, lookVec, target, 1.5D)) {
                        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, (int)(60 * mimicNerf), 10));
                        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, (int)(60 * mimicNerf), 0));
                        target.hurt(level.damageSources().magic(), damage);
                        target.igniteForSeconds((int)(5 * mimicNerf));
                    }
                }
            }
        }
    }

    private static void castMagen(Player player) {
        if (isOnCooldown(player, "Magen (Shield)")) return;
        Level level = player.level();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 15 * powerMultiplier;

        if (!SpiritProgress.canPay(player, cost, "Magen (Shield)")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Magen (Shield)");
            SpiritProgress.pay(player, cost, "Magen (Shield)");
            setCooldown(player, "Magen (Shield)", 400);

            int duration = (int)(100 * powerMultiplier * mimicNerf);

            if (level instanceof ServerLevel serverLevel) {
                for (int i = 0; i < 30; i++) {
                    double angle = i * (Math.PI * 2 / 30);
                    double x = Math.cos(angle) * 1.5;
                    double z = Math.sin(angle) * 1.5;
                    serverLevel.sendParticles(ParticleTypes.END_ROD, player.getX() + x, player.getY() + 1.0, player.getZ() + z, 1, 0, 0, 0, 0);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 1.0F, 2.0F);
            }

            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, duration, 4));
            player.displayClientMessage(Component.literal("§eMagen engaged. Defensive formation holding."), true);
        }
    }

    // ===============================================================
    // ================== RASIEL ABILITY LOGIC =======================
    // ===============================================================

    private static void castOmniscience(Player player) {
        if (isOnCooldown(player, "Omniscience (Reveal)")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 10 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Omniscience (Reveal)")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Omniscience (Reveal)");
            SpiritProgress.pay(player, cost, "Omniscience (Reveal)");
            setCooldown(player, "Omniscience (Reveal)", 400);
            AngelEntity.keep(player, Angels.Kind.BOOK);        // the book opens before her, its pages turning

            double radius = (30.0 + (10.0 * powerMultiplier)) * mimicNerf;
            if (isShido) radius *= 0.6;

            if (level instanceof ServerLevel serverLevel) {
                for (int i = 0; i < 50; i++) {
                    double angle = i * (Math.PI * 2 / 50);
                    double x = Math.cos(angle) * 3.0;
                    double z = Math.sin(angle) * 3.0;
                    serverLevel.sendParticles(ParticleTypes.ENCHANT, player.getX() + x, player.getY() + 1.0, player.getZ() + z, 2, 0, 0, 0, 0.5);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 2.0F, 1.5F);
            }

            player.removeEffect(net.minecraft.world.effect.MobEffects.BLINDNESS);
            player.removeEffect(net.minecraft.world.effect.MobEffects.DARKNESS);
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, (int)(600 * mimicNerf), 0, false, false));

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().inflate(radius);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

            int targetCount = 0;
            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player && !target.isAlliedTo(player)) {
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, (int)(600 * mimicNerf), 0));
                    targetCount++;
                }
            }
            player.displayClientMessage(Component.literal("§eOmniscience active: Revealed " + targetCount + " hidden targets!"), true);
        }
    }

    private static void castManifest(Player player) {
        if (isOnCooldown(player, "Manifest (Draw)")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 30 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Manifest (Draw)")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Manifest (Draw)");
            SpiritProgress.pay(player, cost, "Manifest (Draw)");
            setCooldown(player, "Manifest (Draw)", 600);
            AngelEntity.act(player, Angels.Kind.BOOK, "write");

            int wolvesToDraw = Math.max(1, (int)((1 + powerMultiplier) * mimicNerf));
            if (isShido) wolvesToDraw = Math.max(1, wolvesToDraw / 2);

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1.0, player.getZ(), 50, 1.0, 0.5, 1.0, 0.1);
                level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 2.0F, 0.5F);
                level.playSound(null, player.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 1.0F, 1.0F);
            }

            for (int i = 0; i < wolvesToDraw; i++) {
                net.minecraft.world.entity.animal.Wolf wolf = net.minecraft.world.entity.EntityType.WOLF.create(level);
                if (wolf != null) {
                    double offsetX = (level.random.nextDouble() - 0.5) * 4;
                    double offsetZ = (level.random.nextDouble() - 0.5) * 4;
                    wolf.setPos(player.getX() + offsetX, player.getY(), player.getZ() + offsetZ);
                    wolf.tame(player);
                    wolf.setTarget(player.getLastHurtMob());
                    wolf.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, (int)(1200 * mimicNerf), 1));
                    wolf.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, (int)(1200 * mimicNerf), 1));
                    wolf.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, (int)(1200 * mimicNerf), 0));
                    level.addFreshEntity(wolf);
                }
            }
            player.displayClientMessage(Component.literal("§eRasiel: Manifested " + wolvesToDraw + " allied beasts!"), true);
        }
    }

    private static void castFutureScribe(Player player) {
        if (isOnCooldown(player, "Future Scribe")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 25 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Future Scribe")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Future Scribe");
            SpiritProgress.pay(player, cost, "Future Scribe");
            setCooldown(player, "Future Scribe", 300);
            AngelEntity.act(player, Angels.Kind.BOOK, "write");

            double range = (20.0 + (5.0 * powerMultiplier)) * mimicNerf;
            if (isShido) range *= 0.6;

            net.minecraft.world.phys.Vec3 eyePos = player.getEyePosition();
            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);

            if (level instanceof ServerLevel serverLevel) {
                for (double d = 0; d < range; d += 0.5) {
                    net.minecraft.world.phys.Vec3 p = eyePos.add(lookVec.scale(d));
                    serverLevel.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y, p.z, 5, 0.1, 0.1, 0.1, 0.01);
                    serverLevel.sendParticles(ParticleTypes.ENCHANT, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 2.0F, 0.5F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().expandTowards(lookVec.scale(range)).inflate(2.0D);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

            float damage = 8.0F * powerMultiplier * mimicNerf;
            if (isShido) damage *= 0.5F;

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player && !target.isAlliedTo(player)) {
                    net.minecraft.world.phys.Vec3 dirToTarget = target.position().subtract(player.position()).normalize();
                    if (BeamTargeting.isHit(player, lookVec, target, 1.5D)) {
                        target.hurt(level.damageSources().magic(), damage);
                        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, (int)(200 * mimicNerf), 2));
                        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, (int)(200 * mimicNerf), 2));
                    }
                }
            }
        }
    }

    private static void castFutureEntry(Player player) {
        if (isOnCooldown(player, "Future Entry (Dodge)")) return;
        if (!player.level().isClientSide()) {
            setCooldown(player, "Future Entry (Dodge)", 20);
            boolean isActive = player.getData(DateALiveMod.RASIEL_DODGE_ACTIVE);
            if (isActive) {
                player.setData(DateALiveMod.RASIEL_DODGE_ACTIVE, false);
                player.displayClientMessage(Component.literal("§e[Future Entry] You closed the book. Auto-Dodge deactivated."), true);
            } else {
                player.setData(DateALiveMod.RASIEL_DODGE_ACTIVE, true);
                player.displayClientMessage(Component.literal("§d[Future Entry] The future is written: Auto-Dodge activated!"), true);
                AngelEntity.keep(player, Angels.Kind.BOOK);    // the book stays open before her while it's on
            }
        }
    }

    // ===============================================================
    // ================== HANIEL ABILITY LOGIC =======================
    // ===============================================================

    private static void castKaleidoscope(Player player) {
        if (isOnCooldown(player, "Kaleidoscope (Mimic)")) return;
        if (!player.level().isClientSide()) {
            setCooldown(player, "Kaleidoscope (Mimic)", 40);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer((net.minecraft.server.level.ServerPlayer) player, new HanielMagicSystem.OpenHanielMenuPayload(0));
        }
    }

    private static void castThousandPen(Player player) {
        if (isOnCooldown(player, "Thousand-Pen (Morph)")) return;
        if (!player.level().isClientSide()) {
            setCooldown(player, "Thousand-Pen (Morph)", 40);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer((net.minecraft.server.level.ServerPlayer) player, new HanielMagicSystem.OpenHanielMenuPayload(1));
        }
    }

    private static void castMirrorShield(Player player) {
        if (isOnCooldown(player, "Mirror Shield (Dodge)")) return;
        if (!player.level().isClientSide()) {
            setCooldown(player, "Mirror Shield (Dodge)", 20);
            boolean isActive = player.getData(DateALiveMod.HANIEL_DODGE_ACTIVE);
            if (isActive) {
                player.setData(DateALiveMod.HANIEL_DODGE_ACTIVE, false);
                player.displayClientMessage(Component.literal("§e[Mirror Shield] Auto-Dodge deactivated."), true);
            } else {
                player.setData(DateALiveMod.HANIEL_DODGE_ACTIVE, true);
                player.displayClientMessage(Component.literal("§d[Mirror Shield] Auto-Dodge activated!"), true);
                AngelEntity.keep(player, Angels.Kind.BROOM);   // the broom guards in front of her, its mirror grown into a shield
            }
        }
    }

    private static void castFairyTale(Player player) {
        if (isOnCooldown(player, "Fairy Tale (Banish)")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 30 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Fairy Tale (Banish)")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Fairy Tale (Banish)");
            SpiritProgress.pay(player, cost, "Fairy Tale (Banish)");
            setCooldown(player, "Fairy Tale (Banish)", 600);
            AngelEntity.act(player, Angels.Kind.BROOM, "sweep");

            double range = 20.0 * mimicNerf;
            net.minecraft.world.phys.HitResult hitResult = player.pick(range, 0.0F, false);
            net.minecraft.world.phys.Vec3 targetPos = hitResult.getLocation();

            net.minecraft.world.phys.AABB hitBox = new net.minecraft.world.phys.AABB(targetPos.x - 2, targetPos.y - 2, targetPos.z - 2, targetPos.x + 2, targetPos.y + 2, targetPos.z + 2);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

            boolean hit = false;
            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player && !target.isAlliedTo(player)) {
                    // 1. Save their original position
                    target.getPersistentData().putIntArray("fairy_tale_pos", new int[]{(int)target.getX(), (int)target.getY(), (int)target.getZ()});

                    // 2. Set the duration
                    target.getPersistentData().putInt("fairy_tale_ticks", (int)(200 * powerMultiplier * mimicNerf));

                    // 3. Make them completely blind and invincible
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, (int)(200 * powerMultiplier * mimicNerf), 0, false, false));
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, (int)(200 * powerMultiplier * mimicNerf), 255, false, false));
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, (int)(200 * powerMultiplier * mimicNerf), 0, false, false));

                    // 4. Banish them to the sky void (Y=315)
                    target.teleportTo(target.getX(), 315, target.getZ());
                    hit = true;
                }
            }

            if (hit && level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SQUID_INK, targetPos.x, targetPos.y + 1, targetPos.z, 50, 1.0, 2.0, 1.0, 0.1);
                level.playSound(null, BlockPos.containing(targetPos), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.5F);
                player.displayClientMessage(Component.literal("§5[Fairy Tale] Targets banished to the void!"), true);
            }
        }
    }
// ===============================================================
    // ================== ZAFKIEL ABILITY LOGIC ======================
    // ===============================================================

    private static boolean consumeZafkielTime(Player player, int costInTicks) {
        if (player.isCreative()) return true;

        int time = player.getData(DateALiveMod.ZAFKIEL_TIME);
        if (time >= costInTicks) {
            player.setData(DateALiveMod.ZAFKIEL_TIME, time - costInTicks);
            return true;
        }

        // FIXED: Change the warning message depending on who is out of time!
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        if (isShido) {
            player.displayClientMessage(Component.literal("§cNot enough Time remaining! Your borrowed lifespan is exhausted!"), true);
        } else {
            player.displayClientMessage(Component.literal("§cNot enough Time remaining! Use the City of Devouring Time to refill!"), true);
        }
        return false;
    }

    private static void toggleDevouringTime(Player player) {
        // FIXED: Hard-lock for Shido
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        if (isShido) {
            player.displayClientMessage(Component.literal("§cAs a human, you cannot manifest the City of Devouring Time!"), true);
            return;
        }

        if (isOnCooldown(player, "City of Devouring Time")) return;
        if (!player.level().isClientSide()) {
            setCooldown(player, "City of Devouring Time", 20);
            boolean isActive = player.getData(DateALiveMod.DEVOURING_TIME_ACTIVE);
            player.setData(DateALiveMod.DEVOURING_TIME_ACTIVE, !isActive);
            if (!isActive) player.displayClientMessage(Component.literal("§d[Zafkiel] City of Devouring Time expanded!"), true);
            else player.displayClientMessage(Component.literal("§8[Zafkiel] Shadows retracted."), true);
        }
    }

    private static void castAleph(Player player) {
        if (isOnCooldown(player, "Aleph (1)")) return;
        float mimicNerf = getMimicNerf(player, "Aleph (1)");
        if (!player.level().isClientSide() && consumeZafkielTime(player, 200)) {
            setCooldown(player, "Aleph (1)", 100);

            net.minecraft.world.phys.Vec3 eyePos = player.getEyePosition();
            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);
            double dashDistance = 10.0 * mimicNerf;
            net.minecraft.world.phys.Vec3 targetPos = eyePos.add(lookVec.scale(dashDistance));

            net.minecraft.world.phys.HitResult hitResult = player.level().clip(new net.minecraft.world.level.ClipContext(
                    eyePos, targetPos,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE,
                    player));

            net.minecraft.world.phys.Vec3 finalPos = hitResult.getLocation();
            if (hitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                finalPos = finalPos.subtract(lookVec.scale(0.5));
            }

            player.teleportTo(finalPos.x, finalPos.y, finalPos.z);

            player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 2.0F);

            net.minecraft.world.entity.ai.attributes.AttributeInstance speed = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.removeModifier(ALEPH_SPEED_ID);
                speed.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ALEPH_SPEED_ID, 0.1 * mimicNerf, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
                // Track the expiration in the player's data instead of relying on a potion timer
                player.getPersistentData().putLong("aleph_timeout", player.level().getGameTime() + (int)(100 * mimicNerf));
            }
        }
    }

    private static void castBet(Player player) {
        if (isOnCooldown(player, "Bet (2)")) return;
        float mimicNerf = getMimicNerf(player, "Bet (2)");
        if (!player.level().isClientSide() && consumeZafkielTime(player, 300)) {
            setCooldown(player, "Bet (2)", 100);
            shootTimeBullet(player, mimicNerf, target -> {
                if (target instanceof Player p) {
                    net.minecraft.world.entity.ai.attributes.AttributeInstance speed = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
                    if (speed != null) {
                        speed.removeModifier(BET_SLOW_ID);
                        speed.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(BET_SLOW_ID, -0.05, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
                    }
                    p.getPersistentData().putLong("bet_timeout", p.level().getGameTime() + (int)(100 * mimicNerf));
                    p.displayClientMessage(Component.literal("§c[Bet] Your time has been slowed!"), true);
                } else {
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, (int)(100 * mimicNerf), 3));
                }
            });
        }
    }
    private static void castGimel(Player player) {
        if (isOnCooldown(player, "Gimel (3)")) return;
        float mimicNerf = getMimicNerf(player, "Gimel (3)");
        if (!player.level().isClientSide() && consumeZafkielTime(player, 400)) {
            setCooldown(player, "Gimel (3)", 100);
            shootTimeBullet(player, mimicNerf, target -> {
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, (int)(100 * mimicNerf), 2));
                // Age crops in a radius
                if (player.level() instanceof ServerLevel sl) {
                    for (BlockPos p : BlockPos.betweenClosed(target.blockPosition().offset(-3, -2, -3), target.blockPosition().offset(3, 2, 3))) {
                        if (sl.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.CropBlock crop) {
                            sl.setBlock(p, crop.getStateForAge(crop.getMaxAge()), 3);
                            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX()+0.5, p.getY()+0.5, p.getZ()+0.5, 5, 0.2, 0.2, 0.2, 0);
                        }
                    }
                }
            });
        }
    }

    private static void castDalet(Player player) {
        if (isOnCooldown(player, "Dalet (4)")) return;
        float mimicNerf = getMimicNerf(player, "Dalet (4)");
        if (!player.level().isClientSide() && consumeZafkielTime(player, 600)) {
            setCooldown(player, "Dalet (4)", 300);

            // 1. Self-Cast (Heal & Cleasne self)
            player.heal(10.0F);
            player.removeAllEffects();
            revertInversion(player);
            player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 2.0F);
            player.displayClientMessage(Component.literal("§a[Dalet] Physical time rewound. Injuries and impurities cleared."), true);

            // 2. Shoot Time Bullet (Heal & Cleanse targets)
            shootTimeBullet(player, mimicNerf, target -> {
                target.heal(10.0F * mimicNerf);
                target.removeAllEffects();
                // an inverted Spirit hit by someone else's Dalet is brought back and stays a Spirit (docs/42). Her own Dalet
                // can't: revertInversion leaves a Spirit who inverted by choice as she is.
                if (target instanceof net.minecraft.server.level.ServerPlayer inv && target != player && QliphaService.inverted(inv)) {
                    QliphaService.bringBack(inv, player instanceof net.minecraft.server.level.ServerPlayer by ? by : null);
                }
                revertInversion(target);

                if (target instanceof Player p) {
                    p.displayClientMessage(Component.literal("§a[Dalet] Your timeline was restored by Zafkiel!"), true);
                }
            });

            // 3. Raycast for Dropped Crystals to revert them!
            Level level = player.level();
            net.minecraft.world.phys.Vec3 eyePos = player.getEyePosition();
            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);
            double range = 40.0 * mimicNerf;

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().expandTowards(lookVec.scale(range)).inflate(2.0D);
            java.util.List<net.minecraft.world.entity.item.ItemEntity> items = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, hitBox);

            for (net.minecraft.world.entity.item.ItemEntity item : items) {
                net.minecraft.world.phys.Vec3 dirToTarget = item.position().subtract(player.position()).normalize();
                if (BeamTargeting.isHit(player, lookVec, item, 1.0D)) {
                    revertCrystalItem(item);
                }
            }
        }
    }

    private static void castHei(Player player) {
        if (isOnCooldown(player, "Hei (5)")) return;
        if (!player.level().isClientSide() && consumeZafkielTime(player, 600)) {
            setCooldown(player, "Hei (5)", 400);
            // Re-uses the Rasiel Dodge tracker since they function identically!
            player.setData(DateALiveMod.RASIEL_DODGE_ACTIVE, true);
            player.displayClientMessage(Component.literal("§d[Hei] Future foresight granted. Auto-dodge activated."), true);
        }
    }

    private static void castVav(Player player) {
        if (isOnCooldown(player, "Vav (6)")) return;
        if (!player.level().isClientSide()) {
            setCooldown(player, "Vav (6)", 20);
            int[] recall = player.getData(DateALiveMod.ZAFKIEL_RECALL_DATA);

            if (recall[1] == -999) { // Changed to -999
                if (consumeZafkielTime(player, 100)) {
                    player.setData(DateALiveMod.ZAFKIEL_RECALL_DATA, new int[]{(int)player.getX(), (int)player.getY(), (int)player.getZ(), (int)player.getHealth()});
                    player.displayClientMessage(Component.literal("§e[Vav] Time anchor placed."), true);
                }
            } else {
                if (consumeZafkielTime(player, 500)) {
                    player.teleportTo(recall[0] + 0.5, recall[1], recall[2] + 0.5);
                    player.setHealth(recall[3]);
                    player.setData(DateALiveMod.ZAFKIEL_RECALL_DATA, new int[]{0, -999, 0, 0}); // Reset to -999
                    player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.5F);
                    player.displayClientMessage(Component.literal("§a[Vav] Recalled to anchor point!"), true);
                }
            }
        }
    }
    private static void castZayin(Player player) {
        if (isOnCooldown(player, "Zayin (7)")) return;
        float mimicNerf = getMimicNerf(player, "Zayin (7)");
        if (!player.level().isClientSide() && consumeZafkielTime(player, 1200)) {
            setCooldown(player, "Zayin (7)", 400);
            shootTimeBullet(player, mimicNerf, target -> {
                if (target instanceof Player p) {
                    net.minecraft.world.entity.ai.attributes.AttributeInstance speed = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
                    if (speed != null) {
                        speed.removeModifier(ZAYIN_FREEZE_ID);
                        // Using ADD_MULTIPLIED_TOTAL with -1.0 mathematically drops their speed perfectly to 0.0!
                        speed.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ZAYIN_FREEZE_ID, -1.0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                    }
                    p.getPersistentData().putLong("zayin_timeout", p.level().getGameTime() + (int)(100 * mimicNerf));
                    p.displayClientMessage(Component.literal("§c[Zayin] Your time has been frozen!"), true);
                } else {
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, (int)(100 * mimicNerf), 255));
                }
                target.level().playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.0F, 0.5F);
            });
        }
    }

    private static void castHet(Player player) {
        if (isOnCooldown(player, "Het (8)")) return;
        float mimicNerf = getMimicNerf(player, "Het (8)");
        if (!player.level().isClientSide() && consumeZafkielTime(player, 2400)) {
            setCooldown(player, "Het (8)", 600);
            net.minecraft.world.entity.monster.Skeleton clone = net.minecraft.world.entity.EntityType.SKELETON.create(player.level());
            if (clone != null) {
                clone.setPos(player.getX(), player.getY(), player.getZ());
                clone.getPersistentData().putString("morph_identity", player.getUUID().toString());
                clone.setCustomName(player.getName());
                clone.setTarget(player.getLastHurtMob());

                clone.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(DateALiveMod.ZAFKIEL_PISTOL.get()));
                clone.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.0F);

                clone.goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.Goal() {
                    private int shootTimer = 10;
                    @Override
                    public boolean canUse() { return clone.getTarget() != null && clone.getTarget().isAlive(); }
                    @Override
                    public void tick() {
                        net.minecraft.world.entity.LivingEntity t = clone.getTarget();
                        clone.getLookControl().setLookAt(t, 30.0F, 30.0F);
                        if (clone.distanceToSqr(t) > 144.0D) {
                            clone.getNavigation().moveTo(t, 1.2D);
                        } else {
                            clone.getNavigation().stop();
                        }
                        if (--shootTimer <= 0) {
                            if (clone.getMainHandItem().getItem() instanceof ZafkielGunItem gun) {
                                gun.fireAtTarget(clone.level(), clone, t);
                            }
                            shootTimer = (int)(20 / Math.max(0.5f, mimicNerf)); // Shoots slower if mimicked by Haniel
                        }
                    }
                });

                // FIX: the clone fights for you instead of against you, and does not burn in daylight
                ZafkielClones.prepare(clone, player, true);
                player.level().addFreshEntity(clone);
                player.displayClientMessage(Component.literal("§d[Het] Temporal clone deployed."), true);
            }
        }
    }

    private static void castTet(Player player) {
        if (isOnCooldown(player, "Tet (9)")) return;
        float mimicNerf = getMimicNerf(player, "Tet (9)");
        if (!player.level().isClientSide() && consumeZafkielTime(player, 200)) {
            setCooldown(player, "Tet (9)", 100);
            shootTimeBullet(player, mimicNerf, target -> {
                net.minecraft.world.phys.AABB hitBox = target.getBoundingBox().inflate(30.0 * mimicNerf);
                java.util.List<net.minecraft.world.entity.LivingEntity> entities = target.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);
                for (net.minecraft.world.entity.LivingEntity e : entities) {
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, (int)(200 * mimicNerf), 0));
                }
            });
        }
    }

    private static void castYud(Player player) {
        if (isOnCooldown(player, "Yud (10)")) return;
        float mimicNerf = getMimicNerf(player, "Yud (10)");
        if (!player.level().isClientSide() && consumeZafkielTime(player, 600)) {
            setCooldown(player, "Yud (10)", 200);
            shootTimeBullet(player, mimicNerf, target -> {
                target.removeAllEffects();

                // FIXED: Only try to send a message if the target is actually a player!
                if (target instanceof Player p) {
                    p.displayClientMessage(Component.literal("§c[Yud] Your temporal buffs have been erased."), true);
                }
            });
        }
    }

    private static void castYudAleph(Player player) {
        if (isOnCooldown(player, "Yud Aleph (11)")) return;
        float mimicNerf = getMimicNerf(player, "Yud Aleph (11)");
        if (!player.level().isClientSide() && consumeZafkielTime(player, 1200)) {
            setCooldown(player, "Yud Aleph (11)", 400);
            shootTimeBullet(player, mimicNerf, target -> {
                target.getPersistentData().putIntArray("fairy_tale_pos", new int[]{(int)target.getX(), (int)target.getY(), (int)target.getZ()});
                target.getPersistentData().putInt("fairy_tale_ticks", (int)(200 * mimicNerf));
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, (int)(200 * mimicNerf), 0, false, false));
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, (int)(200 * mimicNerf), 255, false, false));
                target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, (int)(200 * mimicNerf), 0, false, false));
                target.teleportTo(target.getX(), 315, target.getZ());
            });
        }
    }

    private static void castYudBet(Player player) {
        if (isOnCooldown(player, "Yud Bet (12)")) return;
        if (!player.level().isClientSide() && consumeZafkielTime(player, 6000)) { // Costs 5 minutes of her time!
            setCooldown(player, "Yud Bet (12)", 1200);
            int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);

            int secondsToRewind = 10 * powerMultiplier; // Rewinds 10, 20, 30, or 40 seconds based on throttle!
            int blockRadius = 20;  // Safe 20-block radius for world-altering damage
            int entityRadius = 100; // Massive 100-block radius for entity position and revival

            if (player.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY(), player.getZ(), 5, 0, 0, 0, 0);
                serverLevel.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 2.0F, 0.5F);

                // Trigger the engine with the split radiuses!
                ZafkielTimeEngine.executeYudBet(serverLevel, player.blockPosition(), blockRadius, entityRadius, secondsToRewind);

                player.displayClientMessage(Component.literal("§5[Yud Bet] Time reversed by " + secondsToRewind + " seconds! (Radius: Blocks 20m / Entities 100m)"), true);
            }
        }
    }

    // Helper to process the raycast for the gun bullets
    private static void shootTimeBullet(Player player, float mimicNerf, java.util.function.Consumer<net.minecraft.world.entity.LivingEntity> hitAction) {
        Level level = player.level();
        net.minecraft.world.phys.Vec3 eyePos = player.getEyePosition();
        net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);
        double range = 40.0 * mimicNerf;

        if (level instanceof ServerLevel serverLevel) {
            for (double d = 0; d < range; d += 0.5) {
                net.minecraft.world.phys.Vec3 p = eyePos.add(lookVec.scale(d));
                serverLevel.sendParticles(ParticleTypes.SMOKE, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 2.0F);
        }

        // FIX: the bullet hits the NEAREST target on the line of fire and a wall stops it. It used to be a wide cone that ignored
        // walls and hit whoever was first in a list.
        net.minecraft.world.entity.LivingEntity hit = BeamTargeting.findFirst(player, lookVec, range, 1.0D);
        if (hit != null) {
            hitAction.accept(hit);
        }
    }
    private static void castShadowRealm(Player player) {
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        if (isShido) {
            player.displayClientMessage(Component.literal("§cYour human body cannot handle opening the Shadow Realm!"), true);
            return;
        }

        if (isOnCooldown(player, "Shadow Realm")) return;
        if (!player.level().isClientSide() && consumeZafkielTime(player, 600)) {
            setCooldown(player, "Shadow Realm", 100);

            net.minecraft.server.MinecraftServer server = player.getServer();
            if (server == null) return;

            // Check if we are currently inside the pocket dimension
            boolean inShadowRealm = player.level().dimension().equals(DateALiveMod.SHADOW_REALM);

            // If we are in the Shadow Realm, target the Overworld. If in the Overworld, target the Shadow Realm!
            net.minecraft.resources.ResourceKey<Level> targetDim = inShadowRealm ? Level.OVERWORLD : DateALiveMod.SHADOW_REALM;
            ServerLevel targetLevel = server.getLevel(targetDim);

            if (targetLevel != null) {
                double x = player.getX();
                // If returning to the Overworld, spawn them at the highest solid block. If going to the void, spawn at Y=100.
                double y = inShadowRealm ? targetLevel.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int)x, (int)player.getZ()) : 100.0;
                if (y <= 0) y = 100.0; // Fallback safety
                double z = player.getZ();

                // If jumping into the void, instantly build a 30x30 dark arena beneath them so they don't fall
                if (!inShadowRealm) {
                    BlockPos center = new BlockPos((int)x, 99, (int)z);
                    for (int dx = -15; dx <= 15; dx++) {
                        for (int dz = -15; dz <= 15; dz++) {
                            targetLevel.setBlock(center.offset(dx, 0, dz), Blocks.BLACK_CONCRETE.defaultBlockState(), 3);
                            // Clear a 4-block high pocket of air just in case
                            for (int dy = 1; dy <= 4; dy++) {
                                targetLevel.setBlock(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                            }
                        }
                    }
                }

                // Drag ALL entities within 15 blocks into the portal with her!
                net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().inflate(15.0);
                java.util.List<net.minecraft.world.entity.Entity> entities = player.level().getEntities(player, hitBox);

                // Teleport the player
                player.teleportTo(targetLevel, x, y, z, java.util.Collections.emptySet(), player.getYRot(), player.getXRot());
                player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.5F);

                // Teleport the victims (slightly scattered so they don't suffocate inside each other)
                for (net.minecraft.world.entity.Entity entity : entities) {
                    if (entity instanceof net.minecraft.world.entity.LivingEntity) {
                        double scatterX = x + (server.overworld().random.nextDouble() - 0.5) * 6;
                        double scatterZ = z + (server.overworld().random.nextDouble() - 0.5) * 6;
                        entity.teleportTo(targetLevel, scatterX, y, scatterZ, java.util.Collections.emptySet(), entity.getYRot(), entity.getXRot());
                    }
                }

                if (inShadowRealm) {
                    player.displayClientMessage(Component.literal("§8[Shadow Realm] Released targets back into reality."), true);
                } else {
                    player.displayClientMessage(Component.literal("§5[Shadow Realm] Dragged targets into the pocket dimension!"), true);
                }
            }
        }
    }
    // ===============================================================
    // ================== DEMON KING (INVERSE) LOGIC =================
    // ===============================================================

    private static void castPaverschlev(Player player) {
        if (isOnCooldown(player, "Paverschlev")) return;
        Level level = player.level();
        boolean isShido = !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 40 * powerMultiplier;
        if (isShido) cost = Math.max(1, cost / 2);

        if (!SpiritProgress.canPay(player, cost, "Paverschlev")) return;

        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Paverschlev");
            SpiritProgress.pay(player, cost, "Paverschlev");
            setCooldown(player, "Paverschlev", 400);

            net.minecraft.world.phys.HitResult hitResult = player.pick(35.0 * mimicNerf, 0.0F, false);
            net.minecraft.world.phys.Vec3 targetPos = hitResult.getLocation();

            float explosionSize = 5.0F * powerMultiplier * mimicNerf;
            if (isShido) explosionSize *= 0.6F;

            // --- NEW: Organic Crater Carving ---
            int r = (int) (explosionSize * 1.5);
            BlockPos center = BlockPos.containing(targetPos);
            // FIX: the crater is carved over several ticks, from the middle outwards (BlockCarver). It used to change up to tens of
            // thousands of blocks in ONE tick with full neighbour updates, which froze the server.
            if (level instanceof ServerLevel craterLevel) {
                BlockCarver.scheduleCrater(craterLevel, center, r, 1.2D, 0.75D);
            }

            // Run explosion as NONE to apply entity damage and sounds without lagging block updates
            level.explode(player, targetPos.x, targetPos.y, targetPos.z, explosionSize, Level.ExplosionInteraction.NONE);

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SQUID_INK, targetPos.x, targetPos.y, targetPos.z, 100, 3.0, 3.0, 3.0, 0.2);
                serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, targetPos.x, targetPos.y, targetPos.z, 50, 2.0, 2.0, 2.0, 0.1);
            }
            level.playSound(null, BlockPos.containing(targetPos), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 2.0F, 0.5F);
        }
    }
    private static void castDarkEnergy(Player player) {
        if (isOnCooldown(player, "Dark Energy")) return;
        Level level = player.level();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 15 * powerMultiplier;

        if (!SpiritProgress.canPay(player, cost, "Dark Energy")) return;
        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Dark Energy");
            SpiritProgress.pay(player, cost, "Dark Energy");
            setCooldown(player, "Dark Energy", 60);

            net.minecraft.world.phys.Vec3 eyePos = player.getEyePosition();
            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);
            double range = 25.0 * mimicNerf;

            if (level instanceof ServerLevel serverLevel) {
                for (double d = 0; d < range; d += 0.5) {
                    net.minecraft.world.phys.Vec3 p = eyePos.add(lookVec.scale(d));
                    serverLevel.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y, p.z, 2, 0.2, 0.2, 0.2, 0.0);
                    serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 2.0F, 0.8F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().expandTowards(lookVec.scale(range)).inflate(2.0D);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    net.minecraft.world.phys.Vec3 dirToTarget = target.position().subtract(player.position()).normalize();
                    if (BeamTargeting.isHit(player, lookVec, target, 1.5D)) {
                        target.hurt(level.damageSources().magic(), 12.0F * powerMultiplier * mimicNerf);
                        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, (int)(100 * mimicNerf), 1));
                    }
                }
            }
        }
    }

    private static void castDespairRay(Player player) {
        if (isOnCooldown(player, "Despair Ray")) return;
        Level level = player.level();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 30 * powerMultiplier;

        if (!SpiritProgress.canPay(player, cost, "Despair Ray")) return;
        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Despair Ray");
            SpiritProgress.pay(player, cost, "Despair Ray");
            setCooldown(player, "Despair Ray", 200);

            net.minecraft.world.phys.Vec3 eyePos = player.getEyePosition();
            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);
            double range = 40.0 * mimicNerf;

            if (level instanceof ServerLevel serverLevel) {
                for (double d = 0; d < range; d += 0.5) {
                    net.minecraft.world.phys.Vec3 p = eyePos.add(lookVec.scale(d));
                    serverLevel.sendParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                    serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0.05);
                }
                MetatronCannons.volley(player, Angels.Kind.DARK_CANNON, java.util.List.of(eyePos.add(lookVec.scale(Math.min(range, 24.0)))));   // her dark cannons fire with it
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 0.5F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().expandTowards(lookVec.scale(range)).inflate(3.0D);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    net.minecraft.world.phys.Vec3 dirToTarget = target.position().subtract(player.position()).normalize();
                    if (BeamTargeting.isHit(player, lookVec, target, 1.5D)) {
                        target.hurt(level.damageSources().magic(), 18.0F * powerMultiplier * mimicNerf);
                        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, (int)(100 * mimicNerf), 0));
                    }
                }
            }
        }
    }

    private static void castExtirpation(Player player) {
        if (isOnCooldown(player, "Extirpation")) return;
        Level level = player.level();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 50 * powerMultiplier;

        if (!SpiritProgress.canPay(player, cost, "Extirpation")) return;
        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Extirpation");
            SpiritProgress.pay(player, cost, "Extirpation");
            setCooldown(player, "Extirpation", 600);

            double radius = (15.0 + (5.0 * powerMultiplier)) * mimicNerf;
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1, player.getZ(), 300, radius/2, radius/2, radius/2, 0.1);
                serverLevel.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1, player.getZ(), 5, 0.0, 0.0, 0.0, 0.0);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 4.0F, 0.5F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().inflate(radius);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);
            java.util.List<net.minecraft.world.phys.Vec3> struck = new java.util.ArrayList<>();
            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) struck.add(target.position().add(0, target.getBbHeight() * 0.6, 0));
            }
            MetatronCannons.volley(player, Angels.Kind.DARK_CANNON, struck);         // her dark cannons fire on those it strikes

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    // Massive Vacuum effect + Damage
                    target.hurt(level.damageSources().magic(), 20.0F * powerMultiplier * mimicNerf);
                    target.setDeltaMovement(0, 1.5, 0); // Knocks them violently into the air
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, (int)(200 * mimicNerf), 2));
                }
            }
        }
    }

    private static void castGrimmTale(Player player) {
        if (isOnCooldown(player, "Grimm Tale (Wither)")) return;
        Level level = player.level();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 25 * powerMultiplier;

        if (!SpiritProgress.canPay(player, cost, "Grimm Tale (Wither)")) return;
        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Grimm Tale (Wither)");
            SpiritProgress.pay(player, cost, "Grimm Tale (Wither)");
            setCooldown(player, "Grimm Tale (Wither)", 400);
            AngelEntity.keep(player, Angels.Kind.DARK_BOOK);   // her dark book opens before her, its pages turning

            double radius = 20.0 * mimicNerf;
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ELDER_GUARDIAN, player.getX(), player.getY() + 1, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 2.0F, 0.1F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().inflate(radius);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player && !target.isAlliedTo(player)) {
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, (int)(300 * mimicNerf), 2));
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, (int)(300 * mimicNerf), 3));
                    target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, (int)(100 * mimicNerf), 0));
                }
            }
        }
    }

    private static void castShadowSpawn(Player player) {
        if (isOnCooldown(player, "Shadow Spawn")) return;
        Level level = player.level();
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        int cost = 30 * powerMultiplier;

        if (!SpiritProgress.canPay(player, cost, "Shadow Spawn")) return;
        if (!level.isClientSide()) {
            float mimicNerf = getMimicNerf(player, "Shadow Spawn");
            SpiritProgress.pay(player, cost, "Shadow Spawn");
            setCooldown(player, "Shadow Spawn", 600);
            AngelEntity.act(player, Angels.Kind.DARK_BOOK, "write");   // it writes the shadows into being

            int wolvesToDraw = Math.max(1, (int)((2 + powerMultiplier) * mimicNerf));
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1.0, player.getZ(), 50, 1.0, 0.5, 1.0, 0.1);
                level.playSound(null, player.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 1.0F, 0.5F); // Lower pitch for dark wolves
            }

            // Spawn invisible, heavily buffed wolves that emit smoke to act as "Shadows"
            for (int i = 0; i < wolvesToDraw; i++) {
                net.minecraft.world.entity.animal.Wolf wolf = net.minecraft.world.entity.EntityType.WOLF.create(level);
                if (wolf != null) {
                    double offsetX = (level.random.nextDouble() - 0.5) * 4;
                    double offsetZ = (level.random.nextDouble() - 0.5) * 4;
                    wolf.setPos(player.getX() + offsetX, player.getY(), player.getZ() + offsetZ);
                    wolf.tame(player);
                    wolf.setTarget(player.getLastHurtMob());

                    int buffDuration = (int)(1200 * mimicNerf);
                    wolf.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, buffDuration, 0, false, false));
                    wolf.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, buffDuration, 3));
                    wolf.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, buffDuration, 2));
                    wolf.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, buffDuration, 4));
                    level.addFreshEntity(wolf);
                }
            }
            player.displayClientMessage(Component.literal("§5[Beelzebub] Shadow Beasts manifested!"), true);
        }
    }

    // ===============================================================
    // ================== LUCIFUGUS (INVERSE KURUMI) LOGIC ===========
    // ===============================================================

    private static void castSartan(Player player) {
        if (isOnCooldown(player, "Cancer (Sartan)")) return;
        if (!player.level().isClientSide() && consumeZafkielTime(player, 100)) {
            setCooldown(player, "Cancer (Sartan)", 100);
            player.getPersistentData().putBoolean("sartan_block_active", true);
            player.displayClientMessage(Component.literal("§5[Sartan] Spatial shield deployed. Awaiting impact."), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 2.0F);
        }
    }

    private static void castArie(Player player) {
        if (isOnCooldown(player, "Leo (Arie)")) return;
        if (!player.level().isClientSide() && consumeZafkielTime(player, 300)) {
            setCooldown(player, "Leo (Arie)", 200);

            // --- NEW: Save the exact starting coordinates ---
            player.getPersistentData().putDouble("arie_return_x", player.getX());
            player.getPersistentData().putDouble("arie_return_y", player.getY());
            player.getPersistentData().putDouble("arie_return_z", player.getZ());

            // 1. Leave a physical clone behind to act as your "body"
            net.minecraft.world.entity.monster.Skeleton dummy = net.minecraft.world.entity.EntityType.SKELETON.create(player.level());
            if (dummy != null) {
                dummy.setPos(player.getX(), player.getY(), player.getZ());
                dummy.getPersistentData().putString("morph_identity", player.getUUID().toString());
                dummy.getPersistentData().putBoolean("is_arie_dummy", true);
                dummy.getPersistentData().putString("dummy_owner", player.getUUID().toString());
                dummy.setCustomName(player.getName());
                dummy.setNoAi(true);
                dummy.setInvulnerable(true);
                player.level().addFreshEntity(dummy);
            }

            // 2. Make your real self an invisible, invulnerable phantom
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 200, 0, false, false));
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 200, 255, false, false));

            // 3. Spawn and mount the bullet
            LeoBulletEntity bullet = new LeoBulletEntity(player.level(), player);
            bullet.setPos(player.getX(), player.getEyeY(), player.getZ());
            player.level().addFreshEntity(bullet);
            player.startRiding(bullet, true);

            player.level().playSound(null, player.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 2.0F, 0.5F);
            player.displayClientMessage(Component.literal("§5[Arie] Astral projection engaged. Steering bullet."), true);
        }
    }

    private static void castBetulah(Player player) {
        if (isOnCooldown(player, "Virgo (Betulah)")) return;
        if (!player.level().isClientSide()) {
            setCooldown(player, "Virgo (Betulah)", 20);

            // FIX: Betulah now keeps its OWN anchor. It used to share Vav's recall array, but it treated
            // "no anchor" as Y = 0 while Vav uses Y = -999, so the first cast teleported you into the void.
            net.minecraft.nbt.CompoundTag data = player.getPersistentData();
            String currentDim = player.level().dimension().location().toString();

            if (!data.getBoolean("betulah_anchor_set")) {
                if (consumeZafkielTime(player, 100)) {
                    data.putInt("betulah_x", (int) player.getX());
                    data.putInt("betulah_y", (int) player.getY());
                    data.putInt("betulah_z", (int) player.getZ());
                    data.putString("betulah_dim", currentDim);
                    data.putBoolean("betulah_anchor_set", true);
                    player.displayClientMessage(Component.literal("§5[Betulah] Anchor set."), true);
                }
            } else if (!currentDim.equals(data.getString("betulah_dim"))) {
                // An anchor from another dimension would drop you at random coordinates, so it just fades away
                data.putBoolean("betulah_anchor_set", false);
                player.displayClientMessage(Component.literal("§c[Betulah] The anchor was in another dimension and faded away."), true);
            } else {
                if (consumeZafkielTime(player, 200)) {
                    player.teleportTo(data.getInt("betulah_x") + 0.5, data.getInt("betulah_y"), data.getInt("betulah_z") + 0.5);
                    data.putBoolean("betulah_anchor_set", false);
                    player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.5F);
                    player.displayClientMessage(Component.literal("§5[Betulah] Spatial coordinates collapsed. Teleporting."), true);
                }
            }
        }
    }

    private static void castMoznaim(Player player) {
        if (isOnCooldown(player, "Libra (Moznaim)")) return;
        float mimicNerf = getMimicNerf(player, "Libra (Moznaim)");
        if (!player.level().isClientSide() && consumeZafkielTime(player, 500)) {
            setCooldown(player, "Libra (Moznaim)", 300);
            shootTimeBullet(player, mimicNerf, target -> {
                // Spatial Swap!
                double tempX = target.getX();
                double tempY = target.getY();
                double tempZ = target.getZ();

                target.teleportTo(player.getX(), player.getY(), player.getZ());
                player.teleportTo(tempX, tempY, tempZ);

                if (player.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY(), player.getZ(), 50, 1.0, 1.0, 1.0, 0.1);
                    sl.sendParticles(ParticleTypes.PORTAL, target.getX(), target.getY(), target.getZ(), 50, 1.0, 1.0, 1.0, 0.1);
                    sl.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.5F);
                }
                player.displayClientMessage(Component.literal("§5[Moznaim] Spatial equilibrium forced. Positions swapped."), true);
            });
        }
    }

    private static void castAkrab(Player player) {
        if (isOnCooldown(player, "Scorpio (Akrab)")) return;
        float mimicNerf = getMimicNerf(player, "Scorpio (Akrab)");
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        if (!player.level().isClientSide() && consumeZafkielTime(player, 600)) {
            setCooldown(player, "Scorpio (Akrab)", 200);
            Level level = player.level();
            net.minecraft.world.phys.Vec3 eyePos = player.getEyePosition();
            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);
            double range = 25.0 * mimicNerf;

            if (level instanceof ServerLevel serverLevel) {
                // Shotgun blast effect
                for(int i = 0; i < 5; i++) {
                    double offsetX = (level.random.nextDouble() - 0.5) * 0.5;
                    double offsetY = (level.random.nextDouble() - 0.5) * 0.5;
                    double offsetZ = (level.random.nextDouble() - 0.5) * 0.5;
                    for (double d = 0; d < range; d += 1.0) {
                        net.minecraft.world.phys.Vec3 p = eyePos.add(lookVec.add(offsetX, offsetY, offsetZ).normalize().scale(d));
                        serverLevel.sendParticles(ParticleTypes.ENCHANTED_HIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                    }
                }
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 2.0F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().expandTowards(lookVec.scale(range)).inflate(3.0D);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    net.minecraft.world.phys.Vec3 dirToTarget = target.position().subtract(player.position()).normalize();
                    if (BeamTargeting.isHit(player, lookVec, target, 2.0D)) {
                        target.hurt(level.damageSources().magic(), 8.0F * powerMultiplier * mimicNerf);
                        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, (int)(200 * mimicNerf), 2));
                        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, (int)(100 * mimicNerf), 1));
                    }
                }
            }
        }
    }

    private static void castDli(Player player) {
        if (isOnCooldown(player, "Aquarius (D'li)")) return;
        if (!player.level().isClientSide() && consumeZafkielTime(player, 800)) {
            setCooldown(player, "Aquarius (D'li)", 400);
            player.heal(15.0F);
            player.removeAllEffects();
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.FALLING_WATER, player.getX(), player.getY() + 2.0, player.getZ(), 100, 0.5, 1.0, 0.5, 0.1);
                sl.playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            player.displayClientMessage(Component.literal("§5[D'li] Physical anomalies purged. Health restored."), true);
        }
    }

    private static void castTeomim(Player player) {
        if (isOnCooldown(player, "Gemini (Teomim)")) return;
        if (!player.level().isClientSide() && consumeZafkielTime(player, 1000)) {
            setCooldown(player, "Gemini (Teomim)", 600);

            for (int i = 0; i < 2; i++) {
                net.minecraft.world.entity.monster.Skeleton clone = net.minecraft.world.entity.EntityType.SKELETON.create(player.level());
                if (clone != null) {
                    clone.setPos(player.getX() + (i == 0 ? 1 : -1), player.getY(), player.getZ());
                    clone.getPersistentData().putString("morph_identity", player.getUUID().toString());
                    clone.setCustomName(player.getName());
                    clone.setTarget(player.getLastHurtMob());
                    clone.setHealth(5.0F);
                    clone.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 9999, 1, false, false));

                    clone.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(DateALiveMod.ZAFKIEL_PISTOL.get()));
                    clone.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0.0F);

                    clone.goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.Goal() {
                        private int shootTimer = 20;
                        @Override
                        public boolean canUse() { return clone.getTarget() != null && clone.getTarget().isAlive(); }
                        @Override
                        public void tick() {
                            net.minecraft.world.entity.LivingEntity t = clone.getTarget();
                            clone.getLookControl().setLookAt(t, 30.0F, 30.0F);
                            if (clone.distanceToSqr(t) > 144.0D) {
                                clone.getNavigation().moveTo(t, 1.2D);
                            } else {
                                clone.getNavigation().stop();
                            }
                            if (--shootTimer <= 0) {
                                if (clone.getMainHandItem().getItem() instanceof ZafkielGunItem gun) {
                                    gun.fireAtTarget(clone.level(), clone, t);
                                }
                                shootTimer = 40;
                            }
                        }
                    });

                    // FIX: the clone fights for you instead of against you, and does not burn in daylight
                    ZafkielClones.prepare(clone, player, true);
                    player.level().addFreshEntity(clone);
                }
            }
            player.displayClientMessage(Component.literal("§5[Teomim] Degraded temporal clones manifested."), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5F, 1.5F);
        }
    }

    private static void castShawl(Player player) {
        if (isOnCooldown(player, "Taurus (Shawl)")) return;
        float mimicNerf = getMimicNerf(player, "Taurus (Shawl)");
        int powerMultiplier = player.getData(DateALiveMod.ABILITY_POWER_MULTIPLIER);
        if (!player.level().isClientSide() && consumeZafkielTime(player, 400)) {
            setCooldown(player, "Taurus (Shawl)", 100);

            net.minecraft.world.phys.Vec3 lookVec = player.getViewVector(1.0F);
            player.setDeltaMovement(lookVec.x * 3.0, lookVec.y * 3.0, lookVec.z * 3.0);
            player.hurtMarked = true;

            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.5, 0.5, 0.5, 0.1);
                sl.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.0F, 0.5F);
            }

            net.minecraft.world.phys.AABB hitBox = player.getBoundingBox().inflate(3.0D).move(lookVec.scale(3.0));
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = player.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    target.hurt(player.level().damageSources().magic(), 15.0F * powerMultiplier * mimicNerf);
                }
            }
        }
    }

    private static void castKeshet(Player player) {
        // 1. One-time use per life check! (Creative Mode completely bypasses this)
        if (player.getPersistentData().getBoolean("keshet_used") && !player.isCreative()) {
            player.displayClientMessage(Component.literal("§c[Keshet] The bow string is broken. This ultimate can only be used once per life!"), true);
            return;
        }

        // Keshet requires 90% of your maximum allowed Zafkiel time to even cast!
        int cost = (int)(12000 * 0.9); // 10,800 ticks
        if (!player.level().isClientSide() && consumeZafkielTime(player, cost)) {

            // Mark the ability as used for this life (Only applies to Survival/Adventure players)
            if (!player.isCreative()) {
                player.getPersistentData().putBoolean("keshet_used", true);
                setCooldown(player, "Sagittarius (Keshet)", 2400);
            }

            net.minecraft.world.phys.HitResult hitResult = player.pick(100.0, 0.0F, false);
            net.minecraft.world.phys.Vec3 targetPos = hitResult.getLocation();
            Level level = player.level();

            // --- NEW: Instant, Lag-Free Organic City Destroyer ---
            int r = 35;
            BlockPos center = BlockPos.containing(targetPos);
            // FIX: the crater is carved over several ticks, from the middle outwards (BlockCarver). It used to change up to tens of
            // thousands of blocks in ONE tick with full neighbour updates, which froze the server.
            if (level instanceof ServerLevel craterLevel) {
                BlockCarver.scheduleCrater(craterLevel, center, r, 1.2D, 0.75D);
            }

            // Run vanilla explosion as NONE so it doesn't calculate 100,000 raycasts for blocks
            level.explode(player, targetPos.x, targetPos.y, targetPos.z, 35.0F, Level.ExplosionInteraction.NONE);

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.FLASH, targetPos.x, targetPos.y, targetPos.z, 20, 0.0, 0.0, 0.0, 0.0);
                serverLevel.sendParticles(ParticleTypes.SQUID_INK, targetPos.x, targetPos.y, targetPos.z, 1000, 10.0, 10.0, 10.0, 0.5);
                serverLevel.sendParticles(ParticleTypes.SONIC_BOOM, targetPos.x, targetPos.y, targetPos.z, 5, 0.0, 0.0, 0.0, 0.0);
                level.playSound(null, BlockPos.containing(targetPos), SoundEvents.WITHER_DEATH, SoundSource.PLAYERS, 10.0F, 0.1F);

                // Strike the crater with 5 dark lightning bolts simultaneously
                for (int i = 0; i < 5; i++) {
                    double offsetX = (level.random.nextDouble() - 0.5) * 10;
                    double offsetZ = (level.random.nextDouble() - 0.5) * 10;
                    net.minecraft.world.entity.LightningBolt lightning = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(level);
                    if (lightning != null) {
                        lightning.moveTo(targetPos.x + offsetX, targetPos.y, targetPos.z + offsetZ);
                        level.addFreshEntity(lightning);
                    }
                }
            }

            // 3. Unavoidable Absolute Damage (Ignores Dodge and Shields!)
            net.minecraft.world.phys.AABB hitBox = new net.minecraft.world.phys.AABB(targetPos.x, targetPos.y, targetPos.z, targetPos.x, targetPos.y, targetPos.z).inflate(45.0D);
            java.util.List<net.minecraft.world.entity.LivingEntity> targets = level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, hitBox);

            for (net.minecraft.world.entity.LivingEntity target : targets) {
                if (target != player) {
                    if (target instanceof Player pTarget) {
                        pTarget.setData(DateALiveMod.RASIEL_DODGE_ACTIVE, false);
                        pTarget.setData(DateALiveMod.HANIEL_DODGE_ACTIVE, false);
                    }
                    target.invulnerableTime = 0;
                    target.hurt(level.damageSources().fellOutOfWorld(), 1000.0F);
                }
            }

            player.displayClientMessage(Component.literal("§5[Keshet] Absolute destruction administered. The weapon has shattered."), true);
        }
    }
    // ===============================================================
    // ================== TIME REVERSAL LOGIC ============
    // ===============================================================
    public static String getNormalFromInverse(String demonKing) {
        return switch (demonKing.toLowerCase()) {
            case "nahemah" -> "sandalphon";
            case "satan" -> "metatron";
            case "beelzebub" -> "rasiel";
            case "lucifugus" -> "zafkiel";
            default -> null;
        };
    }

    public static void revertInversion(net.minecraft.world.entity.LivingEntity target) {
        // 1. Revert Inverted Players
        if (target instanceof Player pTarget) {
            if (pTarget.getData(DateALiveMod.IS_INVERSE)) {
                String spirit = pTarget.getData(DateALiveMod.SPIRIT_TYPE);
                String normalForm = getNormalFromInverse(spirit);

                if (normalForm != null) {
                    pTarget.setData(DateALiveMod.SPIRIT_TYPE, normalForm);
                    pTarget.setData(DateALiveMod.IS_INVERSE, false);
                    pTarget.setData(DateALiveMod.IS_TRANSFORMED, false); // Forces detransform

                    // Delete the Dark Armor and Weapons from their inventory
                    for (int i = 0; i < 36; i++) {
                        net.minecraft.world.item.Item item = pTarget.getInventory().getItem(i).getItem();
                        if (item instanceof SpiritWeaponItem || item instanceof AstralDressItem) {
                            pTarget.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
                        }
                    }

                    pTarget.displayClientMessage(Component.literal("§d[Time Reversal] Your Qlipha crystal was cleansed! You are restored."), true);
                    if (pTarget.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.END_ROD, pTarget.getX(), pTarget.getY() + 1.0, pTarget.getZ(), 50, 0.5, 1.0, 0.5, 0.1);
                    }
                }
            }
        }
        // 2. Revert Inverted NPC Spirits
        else if (target.getPersistentData().getBoolean("is_spirit_ritual")) {
            if (target.getPersistentData().getBoolean("is_inverse")) {
                // every Demon King (InverseService also knows spirits without a canon inverse form)
                String normalForm = InverseService.purifiedIdentity(target.getPersistentData());

                if (normalForm != null) {
                    InverseService.clearInverse(target);
                    target.getPersistentData().putString("spirit_identity", normalForm);
                    SpiritPersona.refreshName(target);

                    if (target instanceof SpiritEntity spiritEntity) {
                        spiritEntity.equipAstralDress(normalForm);
                        spiritEntity.setTarget(null); // Calm them down
                        spiritEntity.applyBossStats(normalForm); // <-- STATS RESTORED HERE
                        spiritEntity.heal(spiritEntity.getMaxHealth());
                    }

                    if (target.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.0, target.getZ(), 50, 0.5, 1.0, 0.5, 0.1);
                    }
                }
            }
        }
    }

    public static void revertCrystalItem(net.minecraft.world.entity.item.ItemEntity itemEntity) {
        net.minecraft.world.item.Item item = itemEntity.getItem().getItem();
        net.minecraft.world.item.Item newCrystal = null;

        if (item == DateALiveMod.CRYSTAL_NAHEMAH.get()) newCrystal = DateALiveMod.CRYSTAL_SANDALPHON.get();
        else if (item == DateALiveMod.CRYSTAL_SATAN.get()) newCrystal = DateALiveMod.CRYSTAL_METATRON.get();
        else if (item == DateALiveMod.CRYSTAL_BEELZEBUB.get()) newCrystal = DateALiveMod.CRYSTAL_RASIEL.get();
        else if (item == DateALiveMod.CRYSTAL_LUCIFUGUS.get()) newCrystal = DateALiveMod.CRYSTAL_ZAFKIEL.get();

        if (newCrystal != null) {
            net.minecraft.world.item.ItemStack newStack = new net.minecraft.world.item.ItemStack(newCrystal, itemEntity.getItem().getCount());
            newStack.applyComponents(itemEntity.getItem().getComponents()); // Preserve names/data
            itemEntity.setItem(newStack);

            if (itemEntity.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.END_ROD, itemEntity.getX(), itemEntity.getY() + 0.5, itemEntity.getZ(), 20, 0.2, 0.2, 0.2, 0.1);
            }
        }
    }
}