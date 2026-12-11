package datealive;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * An angel out for a skill (which one and how it behaves: {@link Angels}): Gabriel's organ, Haniel's broom, Rasiel's book, one
 * of Metatron's cannons, or the keyhole Michael's Key leaves. It floats with its spirit (drawn glued to her by
 * {@link AngelRenderer}), plays its animations (GeckoLib), stays while a toggle keeps it out or for a moment after it last did
 * something, and vanishes when she's no longer a spirit. Everything it shows comes from its synced data, so it looks right even
 * to someone who only just came near. It isn't saved with the world.
 */
public class AngelEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.INT);
    /** A cannon's place in the arc (of COUNT). */
    private static final EntityDataAccessor<Integer> SLOT = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COUNT = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.INT);
    /** A toggle is keeping it out (the organ's song, the broom's guard, the book's reading). */
    private static final EntityDataAccessor<Boolean> HELD = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.BOOLEAN);
    /** What it's doing ({@link Angels.Kind#action}, -1 nothing) and since when (game time). */
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION_TIME = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> VANISHING = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.BOOLEAN);
    /** A cannon's target (entity id, -1 none), or a point it aims at until AIM_UNTIL (game time). */
    private static final EntityDataAccessor<Integer> TARGET_ID = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> AIM_X = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AIM_Y = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AIM_Z = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> AIM_UNTIL = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.INT);
    /** A flying cannon: its next shot (game time; it darts out toward the aim point to fire then), and the time a skill
     *  gathered the cannons behind you from and until ({@link Angels#cannonAt}). */
    private static final EntityDataAccessor<Integer> FIRE_AT = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FORM_FROM = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FORM_UNTIL = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.INT);
    /** Where its dart is headed (world). */
    private static final EntityDataAccessor<Float> DART_X = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DART_Y = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DART_Z = SynchedEntityData.defineId(AngelEntity.class, EntityDataSerializers.FLOAT);
    static final int NEVER = -1_000_000;

    private UUID owner;
    /** It stays until this game time when no toggle keeps it out. */
    private long lingerUntil;
    private int vanishTicks;
    /** Client: when it began to vanish (its own ticks), and the last action it started playing. */
    private int vanishSeen = -1;
    private int lastActionTime = Integer.MIN_VALUE;
    private AnimatableInstanceCache cache;

    public AngelEntity(EntityType<? extends AngelEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(OWNER_ID, -1);
        builder.define(SLOT, 0);
        builder.define(COUNT, 1);
        builder.define(HELD, false);
        builder.define(ACTION, -1);
        builder.define(ACTION_TIME, 0);
        builder.define(VANISHING, false);
        builder.define(TARGET_ID, -1);
        builder.define(AIM_X, 0F);
        builder.define(AIM_Y, 0F);
        builder.define(AIM_Z, 0F);
        builder.define(AIM_UNTIL, 0);
        builder.define(FIRE_AT, NEVER);
        builder.define(FORM_FROM, NEVER);
        builder.define(FORM_UNTIL, NEVER);
        builder.define(DART_X, 0F);
        builder.define(DART_Y, 0F);
        builder.define(DART_Z, 0F);
    }

    public Angels.Kind kind() {
        return Angels.Kind.of(this.entityData.get(KIND));
    }

    public int slot() {
        return this.entityData.get(SLOT);
    }

    public int count() {
        return this.entityData.get(COUNT);
    }

    public boolean held() {
        return this.entityData.get(HELD);
    }

    public boolean vanishing() {
        return this.entityData.get(VANISHING);
    }

    public int ownerId() {
        return this.entityData.get(OWNER_ID);
    }

    public int targetId() {
        return this.entityData.get(TARGET_ID);
    }

    public int fireAt() {
        return this.entityData.get(FIRE_AT);
    }

    /** The point a cannon is told to aim at, if it still is (null: none). */
    public Vec3 aimPoint() {
        if (this.level().getGameTime() >= this.entityData.get(AIM_UNTIL)) return null;
        return new Vec3(this.entityData.get(AIM_X), this.entityData.get(AIM_Y), this.entityData.get(AIM_Z));
    }

    /** Its spirit (either side), or null. */
    public Player owner() {
        if (this.level().isClientSide()) return this.level().getEntity(ownerId()) instanceof Player p ? p : null;
        return owner == null ? null : this.level().getPlayerByUUID(owner);
    }

    // ================================================================================================================ life
    @Override
    public void tick() {
        super.tick();
        Angels.Kind k = kind();
        if (k == Angels.Kind.KEYHOLE) {
            if (!this.level().isClientSide() && this.tickCount >= Angels.KEYHOLE_TICKS) this.discard();
            return;
        }
        Player p = owner();
        if (p != null) follow(p);
        if (this.level().isClientSide()) {
            if (vanishing() && vanishSeen < 0) vanishSeen = this.tickCount;
            return;
        }
        if (vanishing()) {
            if (++vanishTicks >= k.vanishTicks) this.discard();
            return;
        }
        if (p == null || !p.isAlive() || p.level() != this.level() || !SpiritAbilities.isSpiritUser(p)) {
            vanish();
            return;
        }
        boolean held = keptOut(k, p);
        if (held != held()) this.entityData.set(HELD, held);
        if (!held && this.level().getGameTime() > lingerUntil) {
            vanish();
            return;
        }
        if (k.cannon()) MetatronCannons.tick(this, p);
    }

    /** Whether a toggle keeps this angel out: a song for the organ, Mirror Shield for the broom, Future Entry for the book, and
     *  the cannons until they're sent away. */
    static boolean keptOut(Angels.Kind k, Player p) {
        return switch (k) {
            case ORGAN -> !"none".equals(p.getData(DateALiveMod.ACTIVE_SONG));
            case BROOM -> p.getData(DateALiveMod.HANIEL_DODGE_ACTIVE);
            case BOOK -> p.getData(DateALiveMod.RASIEL_DODGE_ACTIVE);
            case CANNON, DARK_CANNON -> true;
            case DARK_BOOK -> false;
            case KEYHOLE -> false;
        };
    }

    /** Which way it faces with this spirit: her body's way, or where she looks. */
    static float anchorYaw(Angels.Kind k, Player p) {
        return k.anchor == Angels.Anchor.HEAD ? p.getYHeadRot() : p.yBodyRot;
    }

    /** Floats at its place with her (the renderer glues it to her exactly; this keeps it near for the game). */
    void follow(Player p) {
        Angels.Kind k = kind();
        float yaw = anchorYaw(k, p);
        double[] o = k.cannon() ? cannonOffset(p.getX(), p.getY(), p.getZ(), this.level().getGameTime(), yaw)
                : Angels.place(k, slot(), count(), this.tickCount, yaw);
        this.setPos(p.getX() + o[0], p.getY() + o[1], p.getZ() + o[2]);
        this.setYRot(yaw);
    }

    /** A flying cannon's place from her feet (at x, y, z) at {@code now} (game ticks), as {@link Angels#cannonAt} has it. */
    double[] cannonOffset(double x, double y, double z, double now, float yaw) {
        return Angels.cannonAt(slot(), count(), now, yaw, this.entityData.get(FORM_FROM), this.entityData.get(FORM_UNTIL), fireAt(), dartTarget(x, y, z));
    }

    /** Where its dart is headed, from her feet (at x, y, z): the point it was sent to shoot at (null: none). */
    double[] dartTarget(double x, double y, double z) {
        if (fireAt() == NEVER) return null;
        return new double[]{this.entityData.get(DART_X) - x, this.entityData.get(DART_Y) - y, this.entityData.get(DART_Z) - z};
    }

    /** Which way it's flying at {@code now}, from her feet at (x, y, z), facing {@code yaw}. */
    double[] heading(double x, double y, double z, double now, float yaw) {
        return Angels.heading(slot(), count(), now, yaw, this.entityData.get(FORM_FROM), this.entityData.get(FORM_UNTIL), fireAt(), dartTarget(x, y, z));
    }

    /** How gathered behind her it is now (0..1). */
    public double gathered(double now) {
        return Angels.formation(now, this.entityData.get(FORM_FROM), this.entityData.get(FORM_UNTIL));
    }

    /** A skill uses the cannons: they gather into the arc behind her (carrying on smoothly if they're on the way) and stay a while. */
    public void gather() {
        long now = this.level().getGameTime();
        double f = gathered(now);
        if (f < 0.999) this.entityData.set(FORM_FROM, (int) Math.floor(Angels.gatherFrom(now, f)));
        this.entityData.set(FORM_UNTIL, (int) (now + Angels.FORM_HOLD));
    }

    /** How long until it's all the way into the arc behind her (ticks; 0 if it is, or isn't gathering). */
    public int gatherWait(long now) {
        return gathered(now) <= 0 ? 0 : Angels.gatherWait(now, this.entityData.get(FORM_FROM));
    }

    /** Whether it's free to set off on a dart (not darting, not gathered for a skill). */
    public boolean canDart(long now) {
        return now > fireAt() + Angels.DART_HOLD + Angels.DART_BACK && gathered(now) <= 0;
    }

    /** Sets off on a dart toward {@code at}: it flies out and fires as it arrives, DART_OUT ticks from now. */
    public void dartAt(Vec3 at, long now) {
        this.entityData.set(DART_X, (float) at.x);
        this.entityData.set(DART_Y, (float) at.y);
        this.entityData.set(DART_Z, (float) at.z);
        this.entityData.set(FIRE_AT, (int) (now + Angels.DART_OUT));
        aimAt(at, Angels.DART_OUT + Angels.DART_HOLD);
    }

    /** Where its last dart was headed (world). */
    public Vec3 dartPoint() {
        return new Vec3(this.entityData.get(DART_X), this.entityData.get(DART_Y), this.entityData.get(DART_Z));
    }

    /** Starts vanishing (its animation), then it's gone. */
    public void vanish() {
        if (this.level().isClientSide() || vanishing()) return;
        if (kind().vanishTicks <= 0) {
            this.discard();
            return;
        }
        this.entityData.set(VANISHING, true);
        this.entityData.set(TARGET_ID, -1);
        vanishTicks = 0;
    }

    /** Does one of its actions now, and stays a moment after. */
    public void act(String name) {
        Angels.Kind k = kind();
        int i = k.action(name);
        if (i < 0 || this.level().isClientSide()) return;
        this.entityData.set(ACTION, i);
        this.entityData.set(ACTION_TIME, (int) this.level().getGameTime());
        linger(k.action(i).ticks() + k.linger);
    }

    /** Stays at least this many more ticks. */
    void linger(int ticks) {
        lingerUntil = Math.max(lingerUntil, this.level().getGameTime() + ticks);
    }

    public void setTarget(int entityId) {
        if (this.entityData.get(TARGET_ID) != entityId) this.entityData.set(TARGET_ID, entityId);
    }

    /** Aims at a point for a while (a skill fired from the cannons). */
    public void aimAt(Vec3 at, int ticks) {
        this.entityData.set(AIM_X, (float) at.x);
        this.entityData.set(AIM_Y, (float) at.y);
        this.entityData.set(AIM_Z, (float) at.z);
        this.entityData.set(AIM_UNTIL, (int) (this.level().getGameTime() + ticks));
    }

    // ================================================================================================================ calling them (server)
    /** This spirit's angels of this kind that aren't vanishing (either side; on the server, near her). */
    public static List<AngelEntity> of(Player p, Angels.Kind kind) {
        List<AngelEntity> out = new ArrayList<>();
        for (AngelEntity a : p.level().getEntitiesOfClass(AngelEntity.class, p.getBoundingBox().inflate(32))) {
            if (a.kind() == kind && !a.vanishing() && a.ownerId() == p.getId()) out.add(a);
        }
        return out;
    }

    /** Her angel of this kind: the one that's out, or a new one (server only; null on the client). */
    public static AngelEntity ensure(Player p, Angels.Kind kind) {
        if (!(p.level() instanceof ServerLevel level)) return null;
        List<AngelEntity> out = of(p, kind);
        if (!out.isEmpty()) return out.get(0);
        return spawn(level, p, kind, 0, 1);
    }

    static AngelEntity spawn(ServerLevel level, Player p, Angels.Kind kind, int slot, int count) {
        AngelEntity a = new AngelEntity(DateALiveMod.ANGEL.get(), level);
        a.entityData.set(KIND, kind.ordinal());
        a.entityData.set(OWNER_ID, p.getId());
        a.entityData.set(SLOT, slot);
        a.entityData.set(COUNT, count);
        a.owner = p.getUUID();
        a.follow(p);
        a.linger(kind.appearTicks + kind.linger);
        level.addFreshEntity(a);
        return a;
    }

    /** Her angel does something (called up if it isn't out). */
    public static void act(Player p, Angels.Kind kind, String action) {
        AngelEntity a = ensure(p, kind);
        if (a != null) a.act(action);
    }

    /** Keeps her angel out (called up if it isn't): a toggle that holds it is on. */
    public static void keep(Player p, Angels.Kind kind) {
        AngelEntity a = ensure(p, kind);
        if (a != null) a.linger(kind.linger);
    }

    /** Sends her angels of this kind away. */
    public static void dismiss(Player p, Angels.Kind kind) {
        if (p.level().isClientSide()) return;
        for (AngelEntity a : of(p, kind)) a.vanish();
    }

    /** Michael's keyhole on something it hit: at {@code at}, facing {@code yaw} (toward whoever struck). */
    public static void keyhole(ServerLevel level, Vec3 at, float yaw) {
        AngelEntity a = new AngelEntity(DateALiveMod.ANGEL.get(), level);
        a.entityData.set(KIND, Angels.Kind.KEYHOLE.ordinal());
        a.moveTo(at.x, at.y, at.z, yaw, 0);
        level.addFreshEntity(a);
    }

    // ================================================================================================================ GeckoLib
    private static final Map<Angels.Kind, Map<String, RawAnimation>> RAW = new EnumMap<>(Angels.Kind.class);

    static RawAnimation raw(Angels.Kind k, String name) {
        return RAW.computeIfAbsent(k, x -> new HashMap<>()).computeIfAbsent(name, n -> {
            String anim = k.animation(n);
            if (k.loops(n)) return RawAnimation.begin().thenLoop(anim);
            return n.equals("vanish") || k == Angels.Kind.KEYHOLE ? RawAnimation.begin().thenPlayAndHold(anim) : RawAnimation.begin().thenPlay(anim);
        });
    }

    /** The animation it should be playing now (client), as {@link Angels#animation} decides from its synced state. */
    String animationNow(float partialTick) {
        double age = this.tickCount + partialTick;
        double vanishAge = vanishSeen < 0 ? -1 : this.tickCount - vanishSeen + partialTick;
        double actionAge = this.level().getGameTime() - this.entityData.get(ACTION_TIME) + partialTick;
        return Angels.animation(kind(), age, vanishAge, this.entityData.get(ACTION), actionAge, held());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3, state -> {
            Angels.Kind k = kind();
            String name = animationNow(state.getPartialTick());
            RawAnimation r = raw(k, name);
            int at = this.entityData.get(ACTION_TIME);
            if (k.action(name) >= 0 && at != lastActionTime) {
                // a new action: start it over, even if the last one was the same
                lastActionTime = at;
                if (state.isCurrentAnimation(r)) state.resetCurrentAnimation();
            }
            return state.setAndContinue(r);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        if (cache == null) cache = GeckoLibUtil.createInstanceCache(this);
        return cache;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    /** Not saved: it only lives while her skill does. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
