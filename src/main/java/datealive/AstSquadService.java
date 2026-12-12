package datealive;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * AST squads (the rules are in AstSquadPlan). A squad is formed for every raid strike team and every camp guard. The
 * service picks the target, tells each member where to be and when it may fire (AstSquadGoal does it), handles shields,
 * radio chatter, backup, morale and the moment they try to capture a weak spirit.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class AstSquadService {
    private AstSquadService() {}

    public static final String SQUAD = "ast_squad", ROLE = "ast_role", ELITE = "ast_elite";
    public static final String ANCHOR_X = "ast_anchor_x", ANCHOR_Y = "ast_anchor_y", ANCHOR_Z = "ast_anchor_z";
    private static final int BACKUP_DELAY = 200, FLEE_TICKS = 120;

    static final class Squad {
        final UUID id;
        final ServerLevel level;
        final List<UUID> members = new ArrayList<>();
        int original;
        UUID focus;                       // the spirit they came for (raids)
        UUID owner;                       // her owner (raids)
        double[] anchor;                  // camp guards: where they stand guard
        boolean backupCalled;
        long backupAt = -1;
        long lastChatter = -1000;
        boolean captainDown;
        double[] lastTargetPos;
        double targetMoved = 99;
        final Map<UUID, Long> regroupUntil = new HashMap<>();
        final Map<UUID, Long> fleeUntil = new HashMap<>();
        final Map<UUID, AstSquadPlan.Shield> shields = new HashMap<>();
        final Map<UUID, Long> hitBy = new HashMap<>();   // last time the owner hit a member

        Squad(UUID id, ServerLevel level) {
            this.id = id;
            this.level = level;
        }
    }

    private static final Map<UUID, Squad> SQUADS = new HashMap<>();

    /** The server stopped (in single player: you left the world): its AST squads are forgotten (each one holds on to its world) (docs/38). */
    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        clearAll();
    }

    // =================================================================================================================
    // FORMING
    // =================================================================================================================

    /**
     * Makes a squad of soldiers that are already in the world. focus/owner: a raid on this spirit of this player;
     * anchor: camp guards standing guard there. Returns the squad id.
     */
    public static UUID form(ServerLevel level, List<AstSoldierEntity> soldiers, LivingEntity focus, ServerPlayer owner, double[] anchor, int alert) {
        Squad squad = new Squad(UUID.randomUUID(), level);
        squad.focus = focus == null ? null : focus.getUUID();
        squad.owner = owner == null ? null : owner.getUUID();
        squad.anchor = anchor;
        List<AstSquadPlan.Role> roles = AstSquadPlan.roles(soldiers.size(), level.random::nextInt);
        int elites = AstSquadPlan.elites(alert);
        for (int i = 0; i < soldiers.size(); i++) {
            AstSoldierEntity s = soldiers.get(i);
            join(squad, s, roles.get(i), i < elites);
        }
        squad.original = squad.members.size();
        SQUADS.put(squad.id, squad);
        if (!soldiers.isEmpty() && focus != null) chatter(squad, soldiers.get(0), AstSquadPlan.Call.ENGAGE, true);
        return squad.id;
    }

    private static void join(Squad squad, AstSoldierEntity s, AstSquadPlan.Role role, boolean elite) {
        CompoundTag d = s.getPersistentData();
        d.putString(SQUAD, squad.id.toString());
        d.putString(ROLE, role.name());
        d.putBoolean(ELITE, elite);
        if (squad.anchor != null) {
            d.putDouble(ANCHOR_X, squad.anchor[0]);
            d.putDouble(ANCHOR_Y, squad.anchor[1]);
            d.putDouble(ANCHOR_Z, squad.anchor[2]);
        }
        dress(s, role, elite);
        if (elite) squad.shields.put(s.getUUID(), new AstSquadPlan.Shield(AstSquadPlan.SHIELD_HP));
        squad.members.add(s.getUUID());
    }

    private static void dress(AstSoldierEntity s, AstSquadPlan.Role role, boolean elite) {
        s.setMelee(role == AstSquadPlan.Role.VANGUARD);
        ItemStack weapon = switch (role) {
            case CAPTAIN, SNIPER -> new ItemStack(DateALiveMod.AST_LASER_RIFLE.get());
            case BOMBARDIER -> new ItemStack(DateALiveMod.AST_MISSILE_LAUNCHER.get());
            case VANGUARD -> new ItemStack(Items.IRON_SWORD);
        };
        s.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        s.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        s.setCustomName(Component.literal((elite ? "§6Elite " : "§b") + role.title));
        s.setCustomNameVisible(true);
        AttributeInstance hp = s.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(role.health);
        s.setHealth(s.getMaxHealth());
    }

    /** Camp guards survive restarts: a guard whose squad was forgotten rebuilds it from the soldiers around it. */
    private static Squad rebuild(AstSoldierEntity s, UUID id) {
        if (!(s.level() instanceof ServerLevel level)) return null;
        CompoundTag d = s.getPersistentData();
        if (!d.contains(ANCHOR_X)) return null;                   // a raid squad from before a restart: it is over
        Squad squad = new Squad(id, level);
        squad.anchor = new double[]{d.getDouble(ANCHOR_X), d.getDouble(ANCHOR_Y), d.getDouble(ANCHOR_Z)};
        for (AstSoldierEntity o : level.getEntitiesOfClass(AstSoldierEntity.class, s.getBoundingBox().inflate(64),
                o -> id.toString().equals(o.getPersistentData().getString(SQUAD)))) {
            squad.members.add(o.getUUID());
            if (o.getPersistentData().getBoolean(ELITE)) squad.shields.put(o.getUUID(), new AstSquadPlan.Shield(AstSquadPlan.SHIELD_HP));
        }
        squad.original = squad.members.size();
        SQUADS.put(id, squad);
        return squad;
    }

    private static Squad squadOf(AstSoldierEntity s) {
        String raw = s.getPersistentData().getString(SQUAD);
        if (raw.isEmpty()) return null;
        UUID id;
        try {
            id = UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
        Squad squad = SQUADS.get(id);
        return squad != null ? squad : rebuild(s, id);
    }

    public static AstSquadPlan.Role roleOf(AstSoldierEntity s) {
        return AstSquadPlan.Role.of(s.getPersistentData().getString(ROLE));
    }

    // =================================================================================================================
    // ORDERS (AstSquadGoal asks every tick)
    // =================================================================================================================

    /** What a member should do: fight `target` from `goTo`, regroup, or flee. Null: not in a squad. */
    public record Order(LivingEntity target, double[] goTo, AstSquadPlan.Role role, boolean regrouping, boolean fleeing, boolean mayFire) {}

    public static Order orderFor(AstSoldierEntity s) {
        Squad squad = squadOf(s);
        if (squad == null) return null;
        long now = s.level().getGameTime();
        AstSquadPlan.Role role = roleOf(s);
        UUID me = s.getUUID();

        Long flee = squad.fleeUntil.get(me);
        if (flee != null) {
            LivingEntity t = target(squad, s);
            double[] away = t == null ? new double[]{s.getX(), s.getY() + 10, s.getZ()}
                    : AstSquadPlan.regroupPoint(s.getX(), s.getZ(), t.getX(), t.getZ(), null);
            return new Order(null, new double[]{away[0], s.getY() + 12, away[2]}, role, false, true, false);
        }
        LivingEntity target = target(squad, s);
        if (target == null) {
            if (squad.anchor == null) return null;
            double angle = (members(squad).indexOf(me) + 1) * 1.7;           // guards spread around the camp
            return new Order(null, new double[]{squad.anchor[0] + Math.cos(angle) * 5, squad.anchor[1], squad.anchor[2] + Math.sin(angle) * 5},
                    role, false, false, false);
        }
        Long regroup = squad.regroupUntil.get(me);
        if (regroup != null && now < regroup) {
            double[] cap = captainPos(squad);
            double[] p = AstSquadPlan.regroupPoint(s.getX(), s.getZ(), target.getX(), target.getZ(), cap);
            return new Order(target, new double[]{p[0], Double.isNaN(p[1]) ? s.getY() : p[1], p[2]}, role, true, false, false);
        }
        List<UUID> ring = members(squad);
        int slot = Math.max(0, ring.indexOf(me));
        double[] pos = AstSquadPlan.position(slot, ring.size(), role, target.getX(), target.getY(), target.getZ(), now);
        if (AstCaptureService.contained(target)) {                       // the field is up: hold the ring around her, don't shoot
            return new Order(target, pos, role, true, false, false);
        }
        boolean mayFire = role != AstSquadPlan.Role.BOMBARDIER || squad.targetMoved < AstSquadPlan.STILL_DISTANCE;
        return new Order(target, pos, role, false, false, mayFire);
    }

    /** The squad's target, as this member sees it. */
    private static LivingEntity target(Squad squad, AstSoldierEntity s) {
        ServerLevel level = squad.level;
        if (squad.anchor != null) {                                     // camp guards: anyone who comes too close
            ServerPlayer near = null;
            double best = AstCapture.GUARD_RANGE * AstCapture.GUARD_RANGE;
            for (ServerPlayer p : level.players()) {
                if (p.isSpectator() || p.isCreative() || !p.isAlive()) continue;
                double d = p.distanceToSqr(squad.anchor[0], squad.anchor[1], squad.anchor[2]);
                if (d <= best) {
                    best = d;
                    near = p;
                }
            }
            return near;
        }
        // a Vanguard turns on the owner if he keeps hitting the squad
        if (roleOf(s) == AstSquadPlan.Role.VANGUARD && squad.owner != null) {
            Long hit = squad.hitBy.get(squad.owner);
            if (hit != null && level.getGameTime() - hit < 100) {
                ServerPlayer owner = level.getServer().getPlayerList().getPlayer(squad.owner);
                if (owner != null && owner.level() == level && owner.isAlive() && owner.distanceTo(s) < 24) return owner;
            }
        }
        if (squad.focus == null) return null;
        Entity e = level.getEntity(squad.focus);
        if (!(e instanceof LivingEntity l) || !l.isAlive() || AstCampService.held(l.getUUID())) return null;   // taken away: done
        return l;
    }

    private static List<UUID> members(Squad squad) {
        List<UUID> out = new ArrayList<>();
        for (UUID id : squad.members) {
            if (squad.level.getEntity(id) instanceof AstSoldierEntity s && s.isAlive() && !squad.fleeUntil.containsKey(id)) out.add(id);
        }
        return out;
    }

    private static double[] captainPos(Squad squad) {
        for (UUID id : squad.members) {
            if (squad.level.getEntity(id) instanceof AstSoldierEntity s && s.isAlive() && roleOf(s) == AstSquadPlan.Role.CAPTAIN) {
                return new double[]{s.getX(), s.getY(), s.getZ()};
            }
        }
        return null;
    }

    // =================================================================================================================
    // THE SQUAD'S HALF-SECOND
    // =================================================================================================================

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 10 != 0 || SQUADS.isEmpty()) return;
        for (Squad squad : new ArrayList<>(SQUADS.values())) step(squad);
    }

    private static void step(Squad squad) {
        ServerLevel level = squad.level;
        long now = level.getGameTime();
        List<AstSoldierEntity> alive = new ArrayList<>();
        for (UUID id : new ArrayList<>(squad.members)) {
            Entity e = level.getEntity(id);
            if (e instanceof AstSoldierEntity s && s.isAlive()) alive.add(s);
        }
        // fleeing members leave after a while
        for (Map.Entry<UUID, Long> f : new ArrayList<>(squad.fleeUntil.entrySet())) {
            if (now >= f.getValue() && level.getEntity(f.getKey()) instanceof AstSoldierEntity s) {
                level.sendParticles(ParticleTypes.CLOUD, s.getX(), s.getY() + 1, s.getZ(), 15, 0.5, 0.5, 0.5, 0.1);
                s.discard();
                alive.remove(s);
            }
        }
        if (alive.isEmpty() && squad.backupAt < 0) {
            SQUADS.remove(squad.id);
            return;
        }

        // how much the target moved (bombardiers wait for her to stand still)
        LivingEntity focus = squad.focus == null ? null : level.getEntity(squad.focus) instanceof LivingEntity l ? l : null;
        if (focus != null) {
            double[] p = {focus.getX(), focus.getY(), focus.getZ()};
            if (squad.lastTargetPos != null) {
                double dx = p[0] - squad.lastTargetPos[0], dy = p[1] - squad.lastTargetPos[1], dz = p[2] - squad.lastTargetPos[2];
                squad.targetMoved = Math.sqrt(dx * dx + dy * dy + dz * dz) * 2;     // per second (this runs twice a second)
            }
            squad.lastTargetPos = p;
        }

        // shields come back once
        for (AstSoldierEntity s : alive) {
            AstSquadPlan.Shield shield = squad.shields.get(s.getUUID());
            if (shield != null && shield.tick(now)) {
                chatter(squad, s, AstSquadPlan.Call.SHIELD_UP, true);
                level.sendParticles(ParticleTypes.END_ROD, s.getX(), s.getY() + 1, s.getZ(), 20, 0.7, 0.9, 0.7, 0.02);
            }
        }

        // regroup ends
        squad.regroupUntil.entrySet().removeIf(r -> now >= r.getValue());

        // backup
        boolean captainAlive = alive.stream().anyMatch(s -> roleOf(s) == AstSquadPlan.Role.CAPTAIN);
        int fighting = (int) alive.stream().filter(s -> !squad.fleeUntil.containsKey(s.getUUID())).count();
        if (AstSquadPlan.callBackup(fighting, squad.original, squad.backupCalled, captainAlive) && focus != null) {
            squad.backupCalled = true;
            squad.backupAt = now + BACKUP_DELAY;
            alive.stream().filter(s -> roleOf(s) == AstSquadPlan.Role.CAPTAIN).findFirst()
                    .ifPresent(c -> chatter(squad, c, AstSquadPlan.Call.BACKUP, true));
        }
        if (squad.backupAt >= 0 && now >= squad.backupAt) {
            squad.backupAt = -1;
            if (focus != null && focus.isAlive()) dropBackup(squad, focus);
        }

        // capture a weak spirit
        if (focus != null && squad.owner != null && !alive.isEmpty() && DateALiveConfig.astCapture() && AstCapture.weak(focus.getHealth(), focus.getMaxHealth())
                && !AstCaptureService.contained(focus) && !AstCampService.held(focus.getUUID())) {
            AstSoldierEntity caller = alive.stream().filter(s -> roleOf(s) == AstSquadPlan.Role.CAPTAIN).findFirst().orElse(alive.get(0));
            if (AstCaptureService.start(focus, squad.owner, squad.id)) chatter(squad, caller, AstSquadPlan.Call.CAPTURE, true);
        }

        // focus-fire call now and then
        if (focus != null && !alive.isEmpty() && level.random.nextInt(12) == 0) {
            chatter(squad, alive.get(level.random.nextInt(alive.size())), AstSquadPlan.Call.FOCUS, false);
        }
    }

    private static void dropBackup(Squad squad, LivingEntity focus) {
        ServerLevel level = squad.level;
        int n = AstSquadPlan.backupSize(squad.original);
        for (int i = 0; i < n; i++) {
            AstSoldierEntity s = DateALiveMod.AST_SOLDIER.get().create(level);
            if (s == null) continue;
            double angle = level.random.nextDouble() * Math.PI * 2;
            s.setPos(focus.getX() + Math.cos(angle) * 20, focus.getY() + 15, focus.getZ() + Math.sin(angle) * 20);
            s.finalizeSpawn(level, level.getCurrentDifficultyAt(s.blockPosition()), MobSpawnType.EVENT, null);
            s.setPersistenceRequired();
            s.getPersistentData().putString(AstRaidService.RAID_TAG, squad.owner == null ? "" : squad.owner.toString());
            level.addFreshEntity(s);
            join(squad, s, i % 2 == 0 ? AstSquadPlan.Role.SNIPER : AstSquadPlan.Role.BOMBARDIER, false);
            s.setTarget(focus);
            level.sendParticles(ParticleTypes.CLOUD, s.getX(), s.getY(), s.getZ(), 20, 1, 1, 1, 0.1);
        }
        squad.original += n;
    }

    /** A radio line over a member's head (not more than one every few seconds per squad, unless it matters). */
    static void chatter(Squad squad, AstSoldierEntity s, AstSquadPlan.Call call, boolean important) {
        long now = squad.level.getGameTime();
        if (!important && now - squad.lastChatter < AstSquadPlan.CHATTER_TICKS) return;
        squad.lastChatter = now;
        SpeechBubbles.say(s, AstSquadPlan.line(call, squad.level.random::nextInt));      // (bubbles strip colour codes)
    }

    /** For AstSquadGoal: a radio line from this member. */
    public static void say(AstSoldierEntity s, AstSquadPlan.Call call) {
        Squad squad = squadOf(s);
        if (squad != null) chatter(squad, s, call, false);
    }

    // =================================================================================================================
    // DAMAGE AND DEATH
    // =================================================================================================================

    /** Shields soak up damage; badly hurt members pull back; the owner hitting them is remembered. */
    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof AstSoldierEntity s) || s.level().isClientSide()) return;
        Squad squad = squadOf(s);
        if (squad == null) return;
        long now = s.level().getGameTime();
        if (event.getSource().getEntity() instanceof ServerPlayer p) squad.hitBy.put(p.getUUID(), now);

        AstSquadPlan.Shield shield = squad.shields.get(s.getUUID());
        if (shield != null && shield.up()) {
            float through = shield.absorb(event.getAmount(), now);
            squad.level.sendParticles(ParticleTypes.ENCHANTED_HIT, s.getX(), s.getY() + 1, s.getZ(), 12, 0.6, 0.8, 0.6, 0.1);
            if (!shield.up()) {
                if (event.getSource().getEntity() instanceof ServerPlayer breaker) ModAdvancements.award(breaker, "shield_breaker");
                squad.level.playSound(null, s.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.0F, 1.4F);
                chatter(squad, s, AstSquadPlan.Call.SHIELD_DOWN, true);
            }
            if (through <= 0) {
                event.setCanceled(true);
                return;
            }
            event.setAmount(through);
        }

        float after = s.getHealth() - event.getAmount();
        if (after > 0 && after <= s.getMaxHealth() * AstSquadPlan.REGROUP_HEALTH && !squad.regroupUntil.containsKey(s.getUUID())
                && roleOf(s) != AstSquadPlan.Role.CAPTAIN) {
            squad.regroupUntil.put(s.getUUID(), now + AstSquadPlan.REGROUP_TICKS);
            chatter(squad, s, AstSquadPlan.Call.REGROUP, true);
        } else if (squad.level.random.nextInt(4) == 0) {
            chatter(squad, s, AstSquadPlan.Call.HIT, false);
        }
    }

    /** The Captain falling breaks the squad's nerve: each member may flee. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof AstSoldierEntity s) || s.level().isClientSide()) return;
        Squad squad = squadOf(s);
        if (squad == null) return;
        squad.regroupUntil.remove(s.getUUID());
        if (roleOf(s) != AstSquadPlan.Role.CAPTAIN || squad.captainDown) return;
        squad.captainDown = true;
        long now = s.level().getGameTime();
        boolean said = false;
        for (UUID id : squad.members) {
            if (id.equals(s.getUUID()) || !(squad.level.getEntity(id) instanceof AstSoldierEntity m) || !m.isAlive()) continue;
            if (!said) {
                chatter(squad, m, AstSquadPlan.Call.CAPTAIN_DOWN, true);
                said = true;
            }
            if (squad.level.random.nextInt(100) < AstSquadPlan.FLEE_CHANCE) squad.fleeUntil.put(id, now + FLEE_TICKS);
        }
    }

    // =================================================================================================================
    // FOR OTHER CLASSES
    // =================================================================================================================

    /** Everyone who ever joined the squad (the raid counts them). */
    public static List<UUID> roster(UUID squadId) {
        Squad squad = squadId == null ? null : SQUADS.get(squadId);
        return squad == null ? List.of() : List.copyOf(squad.members);
    }

    public static boolean exists(UUID squadId) {
        return squadId != null && SQUADS.containsKey(squadId);
    }

    /** The raid is over: forget the squad. */
    public static void disband(UUID squadId) {
        if (squadId != null) SQUADS.remove(squadId);
    }

    static boolean fleeing(UUID squadId, UUID member) {
        Squad squad = SQUADS.get(squadId);
        return squad != null && squad.fleeUntil.containsKey(member);
    }

    static boolean regrouping(UUID squadId, UUID member) {
        Squad squad = SQUADS.get(squadId);
        return squad != null && squad.regroupUntil.containsKey(member);
    }

    static AstSquadPlan.Shield shieldOf(UUID squadId, UUID member) {
        Squad squad = SQUADS.get(squadId);
        return squad == null ? null : squad.shields.get(member);
    }

    static boolean backupCalled(UUID squadId) {
        Squad squad = SQUADS.get(squadId);
        return squad != null && squad.backupCalled;
    }

    static void clearAll() {
        SQUADS.clear();
    }
}
