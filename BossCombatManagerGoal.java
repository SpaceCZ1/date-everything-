package datealive;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

public class BossCombatManagerGoal extends Goal {
    private final SpiritEntity boss;
    private LivingEntity target;
    private String chosenAbility = "";
    private int chargeTicks;
    private final int maxCharge = 30; // 1.5 Seconds for player to dodge!
    private Vec3 lockedPos;
    private Vec3 lockedDir;
    private String shape;

    public BossCombatManagerGoal(SpiritEntity boss) {
        this.boss = boss;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        this.target = this.boss.getTarget();
        if (this.target == null || !this.target.isAlive()) return false;

        // Only trigger if cooldown is 0
        return this.boss.getPersistentData().getInt("ability_cooldown") <= 0 && this.boss.distanceToSqr(this.target) < 600.0D;
    }

    @Override
    public void start() {
        this.chargeTicks = 0;
        this.lockedPos = this.target.position();
        this.lockedDir = this.target.position().subtract(this.boss.position()).normalize();
        this.boss.getPersistentData().putBoolean("is_charging_ultimate", true);

        // Dynamically pull from the exact same ability list the player uses!
        String identity = this.boss.getPersistentData().getString("spirit_identity");
        List<String> pool = new ArrayList<>(SpiritAbilities.getAbilities(identity));

        // Remove weapon summons and UI passives so the AI doesn't try to use them
        pool.removeIf(a -> a.startsWith("Summon") || a.contains("Realm") || a.contains("Time") || a.contains("Future Entry") || a.contains("Mirror")
                || a.equals("Cannon Auto-Fire"));

        if (!pool.isEmpty()) {
            this.chosenAbility = pool.get(this.boss.getRandom().nextInt(pool.size()));
        } else {
            this.chosenAbility = "Basic Attack";
        }

        // Determine telegraph shape dynamically
        if (chosenAbility.contains("Slash") || chosenAbility.contains("Beam") || chosenAbility.contains("Cannon") || chosenAbility.contains("Ray") || chosenAbility.contains("Zayin")) {
            this.shape = "BEAM";
        } else {
            this.shape = "CIRCLE";
        }

        this.boss.level().playSound(null, this.boss.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.0F, 1.0F);
    }

    @Override
    public void tick() {
        if (this.chosenAbility.isEmpty()) return;
        this.chargeTicks++;
        ServerLevel level = (ServerLevel) this.boss.level();

        // 1. TELEGRAPH PHASE
        if (this.chargeTicks < this.maxCharge) {
            if (this.shape.equals("BEAM")) {
                Vec3 start = this.boss.getEyePosition();
                for (double d = 0; d < 20.0; d += 1.0) {
                    Vec3 p = start.add(this.lockedDir.scale(d));
                    level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                }
            } else {
                double radius = 5.0;
                for (int i = 0; i < 20; i++) {
                    double angle = i * (Math.PI * 2 / 20);
                    double x = this.lockedPos.x + Math.cos(angle) * radius;
                    double z = this.lockedPos.z + Math.sin(angle) * radius;
                    level.sendParticles(ParticleTypes.FLAME, x, this.lockedPos.y + 0.2, z, 1, 0, 0, 0, 0);
                }
            }
        }
        // 2. EXECUTE PHASE
        else if (this.chargeTicks == this.maxCharge) {
            BossAbilityExecutor.execute(this.boss, this.chosenAbility, this.target, this.lockedPos, this.lockedDir);

            // Set 3-second cooldown before the next attack
            this.boss.getPersistentData().putInt("ability_cooldown", 60);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return this.chargeTicks <= this.maxCharge && !this.chosenAbility.isEmpty();
    }

    @Override
    public void stop() {
        this.boss.getPersistentData().putBoolean("is_charging_ultimate", false);
        super.stop();
    }
}