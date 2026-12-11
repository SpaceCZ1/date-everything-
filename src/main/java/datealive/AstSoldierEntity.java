package datealive;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import javax.annotation.Nullable;

public class AstSoldierEntity extends Monster implements RangedAttackMob {

    private boolean isMelee;

    // We store both movement controllers to swap them on the fly
    private final MoveControl groundMoveControl;
    private final FlyingMoveControl flyMoveControl;

    public AstSoldierEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);

        this.groundMoveControl = new MoveControl(this);
        this.flyMoveControl = new FlyingMoveControl(this, 20, true);

        // Default to ground movement
        this.moveControl = this.groundMoveControl;
    }

    // Use a Flying Navigator globally so they never get stuck when transitioning
    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.FLYING_SPEED, 0.25D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // In a squad, the squad's plan comes first (it blocks the attack goals below while it runs)
        this.goalSelector.addGoal(1, new AstSquadGoal(this));

        // Idle wandering behavior (Ground)
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, net.minecraft.world.entity.player.Player.class, 8.0F));

        // Targeting Rules
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, SpiritEntity.class, true));
    }

    // ==========================================
    // COMBAT ROLE ASSIGNMENT & AI UPDATES
    // ==========================================

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData spawnData) {
        // 35% chance to spawn as a Melee Striker, 65% chance to be an Aerial Unit
        this.isMelee = this.random.nextFloat() < 0.35F;

        this.populateDefaultEquipmentSlots(this.random, difficulty);
        this.updateCombatGoals();

        return super.finalizeSpawn(level, difficulty, reason, spawnData);
    }

    @Override
    protected void populateDefaultEquipmentSlots(net.minecraft.util.RandomSource random, DifficultyInstance difficulty) {
        super.populateDefaultEquipmentSlots(random, difficulty);

        // Equip Full CR-Unit Armor
        this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(DateALiveMod.CR_UNIT_HELMET.get()));
        this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(DateALiveMod.CR_UNIT_CHESTPLATE.get()));
        this.setItemSlot(EquipmentSlot.LEGS, new ItemStack(DateALiveMod.CR_UNIT_LEGGINGS.get()));
        this.setItemSlot(EquipmentSlot.FEET, new ItemStack(DateALiveMod.CR_UNIT_BOOTS.get()));

        // Equip Modded Weapons based on Class
        if (this.isMelee) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            this.setCustomName(Component.literal("§bAST Striker"));
        } else {
            // 70% chance for Laser Sniper, 30% chance for Missile Bombardier
            if (random.nextFloat() < 0.7F) {
                this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(DateALiveMod.AST_LASER_RIFLE.get()));
                this.setCustomName(Component.literal("§bAST Sniper"));
            } else {
                this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(DateALiveMod.AST_MISSILE_LAUNCHER.get()));
                this.setCustomName(Component.literal("§bAST Bombardier"));
            }
        }

        // Prevent armor and weapons from dropping as loot when killed
        this.setDropChance(EquipmentSlot.HEAD, 0.0f);
        this.setDropChance(EquipmentSlot.CHEST, 0.0f);
        this.setDropChance(EquipmentSlot.LEGS, 0.0f);
        this.setDropChance(EquipmentSlot.FEET, 0.0f);
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0f);

        this.setCustomNameVisible(true);
    }

    /** A squad gives this soldier a role: the Vanguard fights up close, everyone else shoots. */
    public void setMelee(boolean melee) {
        this.isMelee = melee;
    }

    private void updateCombatGoals() {
        if (this.level() != null && !this.level().isClientSide) {
            if (this.isMelee) {
                // Melee Strikers charge in at 1.5x speed
                this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.5D, false));
            } else {
                // Determine fire rate based on equipped weapon
                int fireRate = this.getMainHandItem().getItem() == DateALiveMod.AST_MISSILE_LAUNCHER.get() ? 60 : 20;
                // Ranged attack without needing a bow-drawing animation
                this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0D, fireRate, 24.0F));
            }
        }
    }

    // ==========================================
    // DYNAMIC REALIZER FLIGHT LOGIC
    // ==========================================

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide() || !this.isAlive()) return;

        // ==========================================
        // CINEMATIC KNOCKBACK (Shattering Environment)
        // ==========================================
        int launchTicks = this.getPersistentData().getInt("launch_ticks");
        if (launchTicks > 0) {
            this.getPersistentData().putInt("launch_ticks", launchTicks - 1);

            // If the AST is flying backward from a massive hit, shatter fragile blocks in their path!
            if (net.neoforged.neoforge.event.EventHooks.canEntityGrief(this.level(), this)) {
                net.minecraft.core.BlockPos pos = this.blockPosition();
                for (int x = -1; x <= 1; x++) {
                    for (int y = 0; y <= 2; y++) {
                        for (int z = -1; z <= 1; z++) {
                            net.minecraft.core.BlockPos checkPos = pos.offset(x, y, z);
                            net.minecraft.world.level.block.state.BlockState state = this.level().getBlockState(checkPos);

                            // Shatter blocks with a destroy speed of 1.0 or less (Glass, Leaves, Wood, Ice)
                            if (!state.isAir() && state.getDestroySpeed(this.level(), checkPos) >= 0 && state.getDestroySpeed(this.level(), checkPos) <= 1.0F) {
                                this.level().destroyBlock(checkPos, true);
                            }
                        }
                    }
                }
            }
        }

        LivingEntity target = this.getTarget();
        // ==========================================
        // COMMANDER AI (Mercenary Logic)
        // ==========================================
        String commanderUUID = this.getPersistentData().getString("ast_commander");
        if (!commanderUUID.isEmpty()) {
            net.minecraft.world.entity.player.Player commander = this.level().getServer().getPlayerList().getPlayer(java.util.UUID.fromString(commanderUUID));

            if (commander != null && commander.isAlive()) {
                // 1. Defend the Commander!
                if (commander.getLastHurtByMob() != null && commander.getLastHurtByMob() != this) {
                    this.setTarget(commander.getLastHurtByMob());
                }

                // 2. Follow the Commander if there are no enemies
                if (this.getTarget() == null) {
                    double distToCommander = this.distanceTo(commander);
                    if (distToCommander > 20.0D) {
                        // Ignite thrusters to catch up
                        this.setNoGravity(true);
                        this.moveControl = this.flyMoveControl;
                        net.minecraft.world.phys.Vec3 dir = commander.position().subtract(this.position()).normalize().scale(0.8);
                        this.setDeltaMovement(dir);
                    } else if (distToCommander > 5.0D) {
                        // Walk normally to them
                        this.setNoGravity(false);
                        this.moveControl = this.groundMoveControl;
                        this.getNavigation().moveTo(commander, 1.2D);
                    } else {
                        this.getNavigation().stop();
                    }
                }
            }
        }
        // If they have a target, ACTIVATE REALIZERS (Flight)
        if (target != null && target.isAlive()) {
            this.setNoGravity(true);
            if (this.moveControl != this.flyMoveControl) {
                this.moveControl = this.flyMoveControl;
            }

            int groundY = this.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, this.getBlockX(), this.getBlockZ());
            double distance = this.distanceTo(target);

            // ==========================================
            // TACTICAL RETREAT & FLIGHT LOGIC
            // ==========================================
            if (this.getY() > groundY + 15.0D) {
                net.minecraft.world.phys.Vec3 currentMovement = this.getDeltaMovement();
                this.setDeltaMovement(currentMovement.x, -0.1, currentMovement.z); // Force descend
            }
            // NEW: Tactical Retreat for Snipers
            else if (!this.isMelee && distance < 6.0D) {
                // Ignite thrusters and fly backward rapidly to create distance
                net.minecraft.world.phys.Vec3 away = this.position().subtract(target.position()).normalize().scale(0.3);
                this.setDeltaMovement(this.getDeltaMovement().add(away.x, 0.05, away.z));
            }
            // Standard Sniper Ascent
            else if (!this.isMelee && this.getY() < target.getY() + 8.0D && this.getY() < groundY + 12.0D) {
                this.setDeltaMovement(this.getDeltaMovement().add(0, 0.05, 0));
            }
            // Standard Melee Dive-bomb
            else if (this.isMelee && distance > 5.0D && this.getY() < target.getY() + 3.0D && this.getY() < groundY + 10.0D) {
                this.setDeltaMovement(this.getDeltaMovement().add(0, 0.03, 0));
            }

            // Render Realizer thruster particles
            if (this.tickCount % 2 == 0 && this.level() instanceof net.minecraft.server.level.ServerLevel sl) {
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, this.getX(), this.getY() + 0.5, this.getZ(), 1, 0.1, 0.1, 0.1, 0.02);
            }
        } else {
            this.setNoGravity(false);
            if (this.moveControl != this.groundMoveControl) {
                this.moveControl = this.groundMoveControl;
            }
        }
    }
    // ==========================================
    // DAMAGE & FALL LOGIC
    // ==========================================

    @Override
    public void performRangedAttack(LivingEntity target, float pullProgress) {
        // Automatically check if they are holding our custom AstWeaponItem
        if (this.getMainHandItem().getItem() instanceof AstWeaponItem weapon) {
            // Fires the exact logic you built in AstWeaponItem.java!
            weapon.fireAtTarget(this.level(), this, target);
        }
    }

    // AST Territory fields protect them from fall damage when their Realizers deactivate!
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos) {
    }

    // ==========================================
    // SAVE & LOAD DATA (Persistence)
    // ==========================================

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putBoolean("is_melee", this.isMelee);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.isMelee = compound.getBoolean("is_melee");
        this.updateCombatGoals();
    }
}