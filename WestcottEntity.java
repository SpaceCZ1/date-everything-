package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Isaac Westcott, Demon King Sovereign (docs/37): he rises from the throne in DEM's Hidden Lunar Ark when someone who hasn't
 * beaten him comes near it. Beelzebub in hand, he fights with a storm of black pages at range, ink blades up close and blinks;
 * calls waves of Nibelcol and corrupted Bandersnatches, more as his health falls; and rewrites his pattern to counter the last
 * kind of weapon that hurt him (Westcott). With nobody left to fight he goes back to his throne. His fall gives each player who
 * hurt him and hadn't beaten him before a Sovereign Crystal (WestcottService).
 */
public class WestcottEntity extends Monster {
    /** The kind he's countering (Westcott.Kind's ordinal), for his look on the players' games. */
    static final EntityDataAccessor<Integer> COUNTERING = SynchedEntityData.defineId(WestcottEntity.class, EntityDataSerializers.INT);

    BlockPos throne;
    final Map<UUID, Float> hurtBy = new LinkedHashMap<>();
    final List<UUID> summons = new ArrayList<>();
    long lastRewrite = -1_000_000;
    Westcott.Phase phase = Westcott.Phase.DIRECTOR;
    int pageCd = 40, bladeCd = 20, blinkCd = 100, waveCd = 100, idle;
    final ServerBossEvent bar = new ServerBossEvent(Component.literal("§4Isaac Westcott §7· Demon King Sovereign"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);

    public WestcottEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 500;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        Westcott.Rules r = Westcott.Rules.DEFAULT;
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, r.health())
                .add(Attributes.ARMOR, r.armor())
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.ATTACK_DAMAGE, r.bladeDamage() / 10.0);
    }

    static Westcott.Rules rules() {
        return DateALiveConfig.westcottRules();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COUNTERING, Westcott.Kind.OTHER.ordinal());
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    /** Where he sits, and the settings' health and armour, Beelzebub in his hand. */
    public void rise(BlockPos throne) {
        this.throne = throne.immutable();
        Westcott.Rules r = rules();
        set(Attributes.MAX_HEALTH, Math.max(1, r.health()));
        set(Attributes.ARMOR, Math.max(0, r.armor()));
        set(Attributes.ATTACK_DAMAGE, Math.max(0, r.bladeDamage()) / 10.0);
        this.setHealth(this.getMaxHealth());
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(DateALiveMod.BEELZEBUB.get()));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        this.setCustomName(Component.literal("§4Isaac Westcott"));
        this.setCustomNameVisible(true);
        this.restrictTo(throne, Math.max(8, r.arenaRange()));
    }

    /** A spawn egg's Westcott (or a summoned one) guards where he appears; the throne's is set by WestcottService.wake. */
    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty,
                                                                   MobSpawnType reason, net.minecraft.world.entity.SpawnGroupData data) {
        net.minecraft.world.entity.SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data);
        if (throne == null) rise(this.blockPosition());
        return out;
    }

    private void set(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a, double v) {
        var inst = this.getAttribute(a);
        if (inst != null) inst.setBaseValue(v);
    }

    public Westcott.Kind countering() {
        return Westcott.Kind.values()[Math.max(0, Math.min(Westcott.Kind.values().length - 1, this.entityData.get(COUNTERING)))];
    }

    void setCountering(Westcott.Kind k) {
        this.entityData.set(COUNTERING, k.ordinal());
    }

    public BlockPos throne() {
        return throne;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // ================================================================================================================ being hurt
    /** What kind of harm this is (Westcott.classify). */
    static Westcott.Kind kind(DamageSource s) {
        boolean magic = s.getEntity() != null && (s.is(DamageTypes.MAGIC) || s.is(DamageTypes.INDIRECT_MAGIC) || s.is(DamageTypeTags.IS_FIRE)
                || s.is(DamageTypeTags.IS_FREEZING) || s.is(DamageTypes.SONIC_BOOM));
        boolean direct = s.getEntity() != null && s.getDirectEntity() == s.getEntity();
        return Westcott.classify(s.is(DamageTypeTags.IS_EXPLOSION), s.is(DamageTypeTags.IS_PROJECTILE), magic, direct);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide() || this.isInvulnerableTo(source)) return super.hurt(source, amount);
        Westcott.Rules r = rules();
        Westcott.Kind k = kind(source);
        Westcott.Kind was = countering();
        float taken = Westcott.taken(amount, k, was, r);
        boolean hurt = super.hurt(source, taken);
        if (!hurt) return false;                                         // a blow he shrugged off (just hurt): nothing changes
        if (source.getEntity() instanceof Player p && taken > 0) hurtBy.merge(p.getUUID(), taken, Float::sum);
        if (k == was && k != Westcott.Kind.OTHER) counter(k, source.getEntity());
        long now = this.level().getGameTime();
        if (this.isAlive() && Westcott.rewrites(was, k, now, lastRewrite, r)) rewrite(k, now);
        if (this.isAlive()) {
            Westcott.Phase p = Westcott.phase(this.getHealth(), this.getMaxHealth());
            if (p != phase) {
                phase = p;
                say("§4Westcott: §f" + p.line);
                waveCd = 0;                                               // a new phase opens with a wave
                this.playSound(SoundEvents.WITHER_AMBIENT, 2.0F, 0.6F);
            }
        }
        return hurt;
    }

    /** Beelzebub rewrites him to counter this kind. */
    void rewrite(Westcott.Kind k, long now) {
        setCountering(k);
        lastRewrite = now;
        say(k.line);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ENCHANT, this.getX(), this.getY() + 1.2, this.getZ(), 80, 0.8, 1.0, 0.8, 1.0);
            sl.playSound(null, this.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 2.0F, 0.6F);
            if (k == Westcott.Kind.EXPLOSIVE) summon(sl, 2, 0);          // shields of Nibelcol
        }
    }

    /** A blow of the kind he's countering, turned back on whoever struck it. */
    void counter(Westcott.Kind k, Entity by) {
        if (!(by instanceof LivingEntity l) || l == this) return;
        switch (k) {
            case MELEE -> {
                Vec3 away = l.position().subtract(this.position()).normalize();
                l.knockback(1.2, -away.x, -away.z);
                l.hurtMarked = true;
            }
            case SPIRIT -> {
                if (l instanceof Player p) {
                    ReiryokuPool.spend(p, Math.max(0, rules().drainReiryoku()));       // or her magicules, with Tensura (docs/41)
                }
            }
            default -> {}
        }
    }

    // ================================================================================================================ fighting
    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) {
            if (this.random.nextInt(2) == 0) this.level().addParticle(ParticleTypes.SQUID_INK, this.getX() + (this.random.nextDouble() - 0.5), this.getY() + 1.0,
                    this.getZ() + (this.random.nextDouble() - 0.5), 0, 0.02, 0);
            return;
        }
        bar.setProgress(Math.max(0F, Math.min(1F, this.getHealth() / this.getMaxHealth())));
        if (!(this.level() instanceof ServerLevel sl)) return;
        fight(sl);
    }

    void fight(ServerLevel sl) {
        Westcott.Rules r = rules();
        if (this.tickCount % 40 == 0 && twin(sl)) return;
        if (pageCd > 0) pageCd--;
        if (bladeCd > 0) bladeCd--;
        if (blinkCd > 0) blinkCd--;
        if (waveCd > 0) waveCd--;
        LivingEntity t = this.getTarget();
        if (t != null && (!t.isAlive() || t instanceof Player p && (p.isSpectator() || p.isCreative()) || !inArena(t))) {
            this.setTarget(null);
            t = null;
        }
        if (t == null) {
            if (++idle >= Math.max(1, r.resetSeconds()) * 20) home(sl);
            return;
        }
        idle = 0;
        this.getLookControl().setLookAt(t, 30F, 30F);
        double d = this.distanceTo(t);
        String a = Westcott.attack(d, countering());
        Westcott.Range range = Westcott.range(countering());
        if (this.tickCount % 5 != 0) {
            // he picks his footing a few times a second
        } else if (range == Westcott.Range.FAR && d < 9) {
            Vec3 away = this.position().subtract(t.position()).normalize().scale(4);
            this.getNavigation().moveTo(this.getX() + away.x, this.getY(), this.getZ() + away.z, 1.2);
        } else if (d > (range == Westcott.Range.CLOSE ? 2.5 : 7)) {
            this.getNavigation().moveTo(t, 1.0);
        } else {
            this.getNavigation().stop();
        }
        switch (a) {
            case "blade" -> {
                if (bladeCd == 0) blade(t);
            }
            case "pages" -> {
                if (pageCd == 0) pages(sl, t);
            }
            default -> {
                if (blinkCd == 0) blink(sl, t, range == Westcott.Range.FAR);
                else if (pageCd == 0 && d > 3.5) pages(sl, t);
                else if (bladeCd == 0 && d <= 3.5) blade(t);
            }
        }
        if (waveCd == 0) {
            int alive = alive(sl);
            int[] w = Westcott.wave(phase, alive, r);
            summon(sl, w[0], w[1]);
            waveCd = Math.max(20, r.waveSeconds() * 20 * Westcott.quicken(phase) / 100);
        }
    }

    /** Only one of him at a throne (one woken as his chunk was still loading, say): the one further along stays. */
    boolean twin(ServerLevel sl) {
        if (throne == null) return false;
        for (WestcottEntity o : sl.getEntitiesOfClass(WestcottEntity.class, this.getBoundingBox().inflate(Math.max(8, rules().arenaRange()) * 2.0), e -> e != this && e.isAlive())) {
            if (!throne.equals(o.throne)) continue;
            if (keep(this, o) != this) {
                dismiss(sl);
                bar.removeAllPlayers();
                this.discard();
                return true;
            }
        }
        return false;
    }

    /** Of two of him: the more hurt; the same: the one with the lower id. */
    static WestcottEntity keep(WestcottEntity a, WestcottEntity b) {
        float fa = a.getHealth() / Math.max(1F, a.getMaxHealth()), fb = b.getHealth() / Math.max(1F, b.getMaxHealth());
        if (fa != fb) return fa < fb ? a : b;
        return a.getUUID().compareTo(b.getUUID()) <= 0 ? a : b;
    }

    boolean inArena(LivingEntity t) {
        return throne == null || t.distanceToSqr(throne.getX() + 0.5, throne.getY(), throne.getZ() + 0.5) <= (double) rules().arenaRange() * rules().arenaRange();
    }

    /** Ink blades: a sweeping blow. */
    void blade(LivingEntity t) {
        this.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        t.hurt(this.damageSources().mobAttack(this), Math.max(0, rules().bladeDamage()) / 10F);
        t.knockback(0.6, this.getX() - t.getX(), this.getZ() - t.getZ());
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.6F);
        bladeCd = Westcott.cooldown(rules().bladeTicks(), phase);
    }

    /** A storm of black pages: magic, along the line to her (a wall in the way stops it). */
    void pages(ServerLevel sl, LivingEntity t) {
        Vec3 from = this.getEyePosition(), to = t.getEyePosition();
        Vec3 step = to.subtract(from).scale(1 / 12.0);
        for (int i = 1; i <= 12; i++) {
            Vec3 at = from.add(step.scale(i));
            sl.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y, at.z, 2, 0.1, 0.1, 0.1, 0.01);
            sl.sendParticles(ParticleTypes.ENCHANT, at.x, at.y, at.z, 2, 0.2, 0.2, 0.2, 0.3);
        }
        if (this.hasLineOfSight(t)) t.hurt(this.damageSources().indirectMagic(this, this), Math.max(0, rules().pageDamage()) / 10F);
        this.playSound(SoundEvents.BOOK_PAGE_TURN, 1.6F, 0.5F);
        pageCd = Westcott.cooldown(rules().pageTicks(), phase);
    }

    /** A blink: behind her, or away from her (countering blades). */
    void blink(ServerLevel sl, LivingEntity t, boolean away) {
        double range = Math.max(2, rules().blinkRange());
        Vec3 dir = away ? this.position().subtract(t.position()) : t.position().subtract(this.position());
        dir = new Vec3(dir.x, 0, dir.z);
        dir = dir.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : dir.normalize();
        Vec3 go = away ? this.position().add(dir.scale(range)) : t.position().add(dir.scale(2.0));
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY() + 1, this.getZ(), 30, 0.4, 0.8, 0.4, 0.1);
        boolean inside = throne == null || go.distanceToSqr(throne.getX() + 0.5, throne.getY(), throne.getZ() + 0.5) <= (double) rules().arenaRange() * rules().arenaRange();
        if (inside && this.level().noCollision(this, this.getBoundingBox().move(go.subtract(this.position())))) {
            this.teleportTo(go.x, go.y, go.z);                          // never out of his arena, never into a wall
        }
        sl.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.4F, 0.5F);
        blinkCd = Westcott.cooldown(rules().blinkTicks(), phase);
    }

    /** His summons still up. */
    int alive(ServerLevel sl) {
        summons.removeIf(id -> !(sl.getEntity(id) instanceof LivingEntity l) || !l.isAlive());
        return summons.size();
    }

    /** Nibelcol and corrupted Bandersnatches, around him, after whoever's nearest. */
    void summon(ServerLevel sl, int nibelcol, int bandersnatches) {
        LivingEntity t = this.getTarget();
        for (int i = 0; i < nibelcol + bandersnatches; i++) {
            Mob m = i < nibelcol ? DateALiveMod.NIBELCOL.get().create(sl) : DateALiveMod.BANDERSNATCH.get().create(sl);
            if (m == null) continue;
            double a = this.random.nextDouble() * Math.PI * 2;
            m.moveTo(this.getX() + Math.cos(a) * 4, this.getY() + 2 + this.random.nextInt(3), this.getZ() + Math.sin(a) * 4, this.random.nextFloat() * 360F, 0F);
            m.finalizeSpawn(sl, sl.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            m.setPersistenceRequired();
            if (m instanceof NibelcolEntity nib) nib.setRally(throne != null ? throne : this.blockPosition());
            if (m instanceof BandersnatchEntity bs) {
                bs.setHome(throne != null ? throne : this.blockPosition(), Math.max(8, rules().arenaRange()));
                m.setCustomName(Component.literal("§5Corrupted Bandersnatch"));
                m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 600, 0, false, true));
                m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 600, 0, false, true));
            }
            m.getPersistentData().putBoolean(WestcottService.SUMMONED, true);
            if (t != null) m.setTarget(t);
            sl.addFreshEntity(m);
            summons.add(m.getUUID());
            sl.sendParticles(ParticleTypes.SQUID_INK, m.getX(), m.getY() + 0.8, m.getZ(), 16, 0.4, 0.6, 0.4, 0.05);
        }
        if (nibelcol + bandersnatches > 0) sl.playSound(null, this.blockPosition(), SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 2.0F, 0.6F);
    }

    /** His summons gone. */
    void dismiss(ServerLevel sl) {
        for (UUID id : summons) {
            Entity e = sl.getEntity(id);
            if (e != null) e.discard();
        }
        summons.clear();
    }

    /** Nobody left to fight: back to his throne, whole again, to wait. */
    void home(ServerLevel sl) {
        dismiss(sl);
        say("§4Westcott §7closes Beelzebub and returns to his throne.");
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY() + 1, this.getZ(), 60, 0.6, 1.0, 0.6, 0.2);
        bar.removeAllPlayers();
        this.discard();
    }

    /** Tells everyone in his hall. */
    void say(String text) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        for (ServerPlayer p : sl.players()) {
            if (throne == null ? p.distanceToSqr(this) < 64 * 64 : p.distanceToSqr(throne.getX(), throne.getY(), throne.getZ()) < 64 * 64) {
                p.displayClientMessage(Component.literal(text), false);
            }
        }
    }

    // ================================================================================================================ his fall
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel sl) {
            dismiss(sl);
            bar.removeAllPlayers();
            WestcottService.fallen(sl, this);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    // ================================================================================================================ saving
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (throne != null) {
            tag.putInt("throneX", throne.getX());
            tag.putInt("throneY", throne.getY());
            tag.putInt("throneZ", throne.getZ());
        }
        tag.putInt("countering", this.entityData.get(COUNTERING));
        ListTag hurt = new ListTag();
        for (Map.Entry<UUID, Float> e : hurtBy.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("id", e.getKey());
            t.putFloat("by", e.getValue());
            hurt.add(t);
        }
        tag.put("hurtBy", hurt);
        ListTag sum = new ListTag();
        for (UUID id : summons) {
            CompoundTag t = new CompoundTag();
            t.putUUID("id", id);
            sum.add(t);
        }
        tag.put("summons", sum);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("throneX")) throne = new BlockPos(tag.getInt("throneX"), tag.getInt("throneY"), tag.getInt("throneZ"));
        if (tag.contains("countering")) this.entityData.set(COUNTERING, tag.getInt("countering"));
        hurtBy.clear();
        ListTag hurt = tag.getList("hurtBy", Tag.TAG_COMPOUND);
        for (int i = 0; i < hurt.size(); i++) hurtBy.put(hurt.getCompound(i).getUUID("id"), hurt.getCompound(i).getFloat("by"));
        summons.clear();
        ListTag sum = tag.getList("summons", Tag.TAG_COMPOUND);
        for (int i = 0; i < sum.size(); i++) summons.add(sum.getCompound(i).getUUID("id"));
        phase = Westcott.phase(this.getHealth(), this.getMaxHealth());
    }

}
