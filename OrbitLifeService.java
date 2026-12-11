package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Living in orbit (docs/32), in the world: the air (what holds it in, the bar, the vacuum's damage, what each way of breathing
 * costs), the Atmosphere Generators' rooms, low gravity (for the living, and for things: arrows, drops), knockback drift, and
 * the solar flares (their bar, who they reach, what they burn, the shuttles they drain).
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class OrbitLifeService {
    private OrbitLifeService() {}

    public static final ResourceKey<DamageType> VACUUM = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "vacuum"));
    public static final ResourceKey<DamageType> FLARE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "solar_flare"));
    static final ResourceLocation GRAVITY = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "orbit_gravity");
    /** The way of breathing she was told about last (persistent data), so it's said once. */
    static final String TOLD = "datealive_air_source";

    static DamageSource damage(ServerLevel level, ResourceKey<DamageType> key) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
    }

    public static boolean vacuumOn(Level l) {
        return l.getGameRules().getBoolean(DateALiveMod.ORBIT_VACUUM_RULE);
    }

    public static boolean gravityOn(Level l) {
        return l.getGameRules().getBoolean(DateALiveMod.ORBIT_GRAVITY_RULE);
    }

    // ================================================================================================================ rooms
    /** Each world's sealed rooms: each generator's room, its blocks (packed, in the world). */
    static final Map<ResourceKey<Level>, Map<BlockPos, Set<Long>>> ROOMS = new HashMap<>();

    public static void putRoom(Level level, BlockPos generator, Set<Long> cells) {
        ROOMS.computeIfAbsent(level.dimension(), k -> new HashMap<>()).put(generator.immutable(), cells);
    }

    public static void removeRoom(Level level, BlockPos generator) {
        Map<BlockPos, Set<Long>> m = ROOMS.get(level.dimension());
        if (m != null) m.remove(generator);
    }

    /** Whether this block is in a sealed, working room. */
    public static boolean inRoom(Level level, BlockPos p) {
        Map<BlockPos, Set<Long>> m = ROOMS.get(level.dimension());
        if (m == null || m.isEmpty()) return false;
        long key = OrbitLife.pack(p.getX(), p.getY(), p.getZ());
        for (Set<Long> cells : m.values()) if (cells.contains(key)) return true;
        return false;
    }

    // ================================================================================================================ the air
    /** Whether a Territory Shield's dome, up, is around this spot. */
    public static boolean inDome(Level level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        for (BlockPos s : PowerIndex.near(DemUnits.SHIELDS, level, pos, ShieldGeneratorBlockEntity.rules().maxRadius() + 1)) {
            if (level.getBlockEntity(s) instanceof ShieldGeneratorBlockEntity g && g.up() && g.inside(at)) return true;
        }
        return false;
    }

    /** Whether her own Territory can hold the air in: a Wizard with the module running and strength left. */
    public static boolean territoryUp(Player p) {
        return WizardSuit.online(p, Wizards.Kind.TERRITORY) > 0 && WizardSuit.territory(p) > 0;
    }

    /** A Wizard nearby whose Territory takes her in (not herself), or null. */
    public static Player ally(Player p, OrbitLife.LifeRules r) {
        if (r.territoryShare() <= 0) return null;
        double r2 = (double) r.territoryShare() * r.territoryShare();
        for (Player o : p.level().players()) {
            if (o != p && o.isAlive() && o.distanceToSqr(p) <= r2 && territoryUp(o)) return o;
        }
        return null;
    }

    public static OrbitLife.Around around(Player p, OrbitLife.LifeRules r) {
        boolean creative = p.isCreative() || p.isSpectator();
        boolean shuttle = p.getVehicle() instanceof ShuttleEntity;
        boolean room = inRoom(p.level(), BlockPos.containing(p.getEyePosition()));
        boolean dome = inDome(p.level(), p.position());
        boolean territory = territoryUp(p);
        boolean ally = !territory && ally(p, r) != null;
        int tier = -1;
        boolean torn = false;
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        if (Boolean.TRUE.equals(p.getData(DateALiveMod.IS_TRANSFORMED)) && chest.getItem() instanceof AstralDressItem) {
            tier = AstralDressItem.tier(chest);
            torn = AstralDressItem.torn(chest);
        }
        boolean reiryoku = ReiryokuPool.get(p) > 0;
        return new OrbitLife.Around(creative, shuttle, room, dome, territory, ally, tier, torn, reiryoku);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        Level level = p.level();
        boolean airless = MoonService.airless(level);                // orbit, and the Moon (docs/36)
        if (level.isClientSide()) {
            // the air bar: the server's, not the game's own refill
            if (airless && !p.isEyeInFluid(FluidTags.WATER)) p.setAirSupply(p.getData(DateALiveMod.ORBIT_AIR));
            return;
        }
        OrbitLife.LifeRules r = DateALiveConfig.lifeRules();
        if (!airless) {
            air(p, r.maxAir());
            return;
        }
        if (p.isEyeInFluid(FluidTags.WATER)) {                // under water the game's own air bar runs
            air(p, Math.min(r.maxAir(), Math.max(0, p.getAirSupply())));
            return;
        }
        breathe(p, r, level.getGameTime());
    }

    /** Her air, written only when it changes: it's sent to her game each time it's written (docs/38: it was every tick). */
    static void air(Player p, int air) {
        if (p.getData(DateALiveMod.ORBIT_AIR) != air) p.setData(DateALiveMod.ORBIT_AIR, air);
    }

    /** One tick of breathing in orbit: the source, the air, what it costs, the damage, what she's told. */
    static void breathe(Player p, OrbitLife.LifeRules r, long now) {
        OrbitLife.Source s = OrbitLife.source(true, around(p, r), r);
        int before = p.getData(DateALiveMod.ORBIT_AIR);
        int air = OrbitLife.nextAir(before, s, r, now, NeuralService.extra(p).vacuumAirPercent());   // Vacuum Lungs (docs/34)
        air(p, air);
        p.setAirSupply(air);
        if (now % 20 == 0) {
            if (s == OrbitLife.Source.TERRITORY) territoryPays(p, r);
            else if (s == OrbitLife.Source.ALLY_TERRITORY) {
                Player o = ally(p, r);
                if (o != null) territoryPays(o, r);
            }
        }
        if (OrbitLife.dressPays(s, now, r)) ReiryokuPool.spend(p, Math.max(0, r.dressReiryoku()));
        if (OrbitLife.hurts(air, now) && p.level() instanceof ServerLevel sl) p.hurt(damage(sl, VACUUM), r.damage());
        String told = p.getPersistentData().getString(TOLD);
        if (!told.equals(s.name()) && s != OrbitLife.Source.CREATIVE) {
            p.getPersistentData().putString(TOLD, s.name());
            p.displayClientMessage(Component.literal(s.text), true);
            if (s == OrbitLife.Source.ROOM && p instanceof ServerPlayer sp) ModAdvancements.award(sp, "breathe_easy");
        }
    }

    static void territoryPays(Player p, OrbitLife.LifeRules r) {
        int t = WizardSuit.territory(p);
        p.setData(DateALiveMod.TERRITORY, Math.max(0, t - Math.max(0, r.territoryPerSecond())));
        if (r.territoryHeat() > 0) WizardSuit.addHeat(p, r.territoryHeat() * Wizards.UNIT);
    }

    // ================================================================================================================ low gravity
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        // This runs for every entity, every tick, in every dimension: the gravity rules are only looked up when they're needed (docs/38).
        Entity e = event.getEntity();
        Level level = e.level();
        if (e instanceof LivingEntity le) {
            if (level.isClientSide() || !(le.tickCount % 10 == 0 || le.tickCount < 2)) return;     // twice a second, and as it arrives
            OrbitLife.GravityRules low = MoonService.gravity(level);     // orbit's or the Moon's (docs/36); null: normal
            lowGravity(le, low != null, low != null ? low : OrbitLife.GravityRules.DEFAULT);
            return;
        }
        if (e.isNoGravity() || e.onGround()) return;
        OrbitLife.GravityRules low = MoonService.gravity(level);
        if (low == null) return;
        Vec3 v = e.getDeltaMovement();
        if (v.lengthSqr() < 1e-6) return;
        e.setDeltaMovement(v.x, v.y + OrbitLife.lift(e.getGravity(), low), v.z);
    }

    /** Puts low gravity on (or takes it off): gravity, fall damage, jump. */
    public static void lowGravity(LivingEntity le, boolean on, OrbitLife.GravityRules g) {
        set(le.getAttribute(Attributes.GRAVITY), on, g.gravityPercent());
        set(le.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER), on, g.fallDamagePercent());
        set(le.getAttribute(Attributes.JUMP_STRENGTH), on, g.jumpPercent());
    }

    static void set(AttributeInstance a, boolean on, int percent) {
        if (a == null) return;
        AttributeModifier m = a.getModifier(GRAVITY);
        double want = OrbitLife.modifier(percent);
        if (on && (m == null || m.amount() != want)) {             // new, or the settings changed
            if (m != null) a.removeModifier(GRAVITY);
            a.addTransientModifier(new AttributeModifier(GRAVITY, want, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (!on && m != null) a.removeModifier(GRAVITY);
    }

    /** Knockback carries you further up there: nothing to stop you. */
    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent event) {
        LivingEntity le = event.getEntity();
        OrbitLife.GravityRules g = MoonService.gravity(le.level());   // orbit's or the Moon's (docs/36)
        if (le instanceof Player p && NeuralService.extra(p).steadyInOrbit()) return;     // Zero-G Legs (docs/34)
        if (g != null) event.setStrength(event.getStrength() * Math.max(0, g.knockbackPercent()) / 100F);
    }

    // ================================================================================================================ solar flares
    static final ServerBossEvent BAR = new ServerBossEvent(Component.literal("☀"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
    /** The flare as of this tick (CALM before a tick has run). */
    static OrbitLife.Flare now = new OrbitLife.Flare(OrbitLife.Phase.CALM, Long.MAX_VALUE, -1, null);
    /** Who was in orbit when this flare began (for "Weathered the Storm"). */
    static final Set<UUID> AT_START = new HashSet<>();
    static int startedNumber = -1;

    public static boolean flaring() {
        return now.phase() == OrbitLife.Phase.FLARE;
    }

    public static boolean flaresOn(Level l) {
        return l.getGameRules().getBoolean(DateALiveMod.SOLAR_FLARES_RULE);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        flares(event.getServer());
    }

    static void flares(MinecraftServer server) {
        ServerLevel orbit = server.getLevel(DateALiveMod.ORBIT);
        OrbitLife.FlareRules r = DateALiveConfig.flareRules();
        if (orbit == null || !flaresOn(orbit) || !r.flares()) {
            now = new OrbitLife.Flare(OrbitLife.Phase.CALM, Long.MAX_VALUE, -1, null);
            BAR.removeAllPlayers();
            return;
        }
        OrbitLife.Flare was = now;
        now = OrbitLife.flare(orbit.getSeed(), orbit.getGameTime(), r);
        bar(orbit, r);
        if (now.phase() == OrbitLife.Phase.FLARE && startedNumber != now.number()) {
            startedNumber = now.number();
            AT_START.clear();
            for (ServerPlayer p : orbit.players()) if (p.isAlive()) AT_START.add(p.getUUID());
            orbit.playSound(null, 0, 128, 0, SoundEvents.BEACON_POWER_SELECT, SoundSource.AMBIENT, 4.0F, 0.5F);
        }
        if (was.phase() == OrbitLife.Phase.FLARE && now.phase() != OrbitLife.Phase.FLARE) {
            for (ServerPlayer p : orbit.players()) {
                if (p.isAlive() && AT_START.contains(p.getUUID())) {
                    ModAdvancements.award(p, "flare_survived");
                    p.displayClientMessage(Component.literal("§e☀ The flare has passed."), true);
                }
            }
            AT_START.clear();
        }
        if (now.phase() != OrbitLife.Phase.FLARE) return;
        long t = orbit.getGameTime();
        if (t % 40 == 0) for (ServerPlayer p : orbit.players()) burn(orbit, p, r);
        if (t % 20 == 0) {
            for (Entity e : orbit.getAllEntities()) {
                if (e instanceof ShuttleEntity s && s.isAlive() && exposed(orbit, s.position().add(0, 1, 0), r)) s.setBattery(s.battery() - Math.max(0, r.shuttleDrain()));
            }
        }
    }

    static void bar(ServerLevel orbit, OrbitLife.FlareRules r) {
        if (now.phase() == OrbitLife.Phase.CALM) {
            BAR.removeAllPlayers();
            return;
        }
        boolean flare = now.phase() == OrbitLife.Phase.FLARE;
        long whole = (flare ? Math.max(1, r.flareSeconds()) : Math.max(1, r.warningSeconds())) * 20L;
        BAR.setName(Component.literal(OrbitLife.bar(now)));
        BAR.setColor(flare ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
        BAR.setProgress(Math.max(0F, Math.min(1F, now.ticksLeft() / (float) whole)));
        Set<ServerPlayer> want = new HashSet<>(orbit.players());
        for (ServerPlayer p : new HashSet<>(BAR.getPlayers())) if (!want.contains(p)) BAR.removePlayer(p);
        for (ServerPlayer p : want) if (!BAR.getPlayers().contains(p)) BAR.addPlayer(p);
    }

    /** Whether the sun reaches this spot: nothing solid along the way to it. */
    static boolean exposed(ServerLevel level, Vec3 at, OrbitLife.FlareRules r) {
        return OrbitLife.exposed((x, y, z) -> level.getBlockState(new BlockPos(x, y, z)).isSolid(), at.x, at.y, at.z, now.dir(), r.shadeRange());
    }

    /** A flare's two seconds on someone: what stands between, or the burn. */
    static void burn(ServerLevel orbit, ServerPlayer p, OrbitLife.FlareRules r) {
        if (p.isCreative() || p.isSpectator() || !p.isAlive() || p.getVehicle() instanceof ShuttleEntity) return;
        if (!exposed(orbit, p.getEyePosition(), r)) return;
        int blind = NeuralService.extra(p).flareBlindSeconds();             // Monocrystal Optics: the flare's light (docs/34)
        if (blind > 0) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, blind * 20, 0, false, true));
        int dmg = Math.max(0, Math.round(r.damage()));
        ShieldGeneratorBlockEntity dome = null;
        for (BlockPos s : PowerIndex.near(DemUnits.SHIELDS, orbit, p.blockPosition(), ShieldGeneratorBlockEntity.rules().maxRadius() + 1)) {
            if (orbit.getBlockEntity(s) instanceof ShieldGeneratorBlockEntity g && g.up() && g.inside(p.position())) dome = g;
        }
        if (dome != null) {
            dome.absorb(Math.max(1, dmg), null);
            return;
        }
        if (r.heat() > 0 && WizardProgress.isWizard(p)) WizardSuit.addHeat(p, r.heat() * 2 * Wizards.UNIT);
        if (territoryUp(p)) {
            int t = WizardSuit.territory(p);
            p.setData(DateALiveMod.TERRITORY, Math.max(0, t - dmg * 10));
            return;
        }
        p.hurt(damage(orbit, FLARE), r.damage());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ROOMS.clear();
        BAR.removeAllPlayers();
        AT_START.clear();
        startedNumber = -1;
        now = new OrbitLife.Flare(OrbitLife.Phase.CALM, Long.MAX_VALUE, -1, null);
    }
}
