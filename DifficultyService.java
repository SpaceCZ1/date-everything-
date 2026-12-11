package datealive;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Difficulty presets and power scaling, applied (docs/40). This mod's enemies (the AST, DEM's Bandersnatch, Nibelcol and
 * Adepti, Westcott, and Spirits who aren't sealed to anyone) get their health from the preset and from the strongest player
 * near when they appear; what they deal to players from the preset and the player they hit. Space hazards (vacuum, solar
 * flares) from the preset. The rest (skill costs, recharge, affection, experience, attention) is applied where it happens,
 * through {@link #factor}.
 *
 * <p>Changing the settings (the screen, the command, the file, Configured) updates every enemy already loaded.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class DifficultyService {
    private DifficultyService() {}

    static final ResourceLocation HEALTH_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "difficulty_health");
    /** The power scaling an enemy got when it appeared (kept, so it doesn't change when its chunk loads again). */
    static final String POWER = "datealive_power_factor";

    /** A category's factor now (1: unchanged). */
    public static double factor(Difficulty.Category c) {
        return Difficulty.factor(DateALiveConfig.difficultyRules(), c);
    }

    /** An affection change with the preset: gains scaled, losses as they are. */
    public static int affection(int change) {
        return Difficulty.gain(change, factor(Difficulty.Category.AFFECTION));
    }

    /** What kind of enemy a creature of this mod is, from its type's name and a Spirit's state; null: not an enemy. */
    public static String kindOf(String typePath, boolean inverse, boolean sealed) {
        return switch (typePath) {
            case "ast_soldier" -> "ast";
            case "bandersnatch" -> "bandersnatch";
            case "nibelcol" -> "nibelcol";
            case "adeptus_wizard" -> "adeptus";
            case "isaac_westcott" -> "westcott";
            case "spirit_mob" -> inverse ? "demon_king" : sealed ? null : "spirit";
            default -> null;
        };
    }

    /** What kind of enemy this is, or null if it isn't one (a sealed Spirit isn't; nor anything of another mod). */
    public static String kind(Entity e) {
        if (!(e instanceof LivingEntity) || e instanceof Player) return null;
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
        if (id == null || !DateALiveMod.MODID.equals(id.getNamespace())) return null;
        CompoundTag d = e.getPersistentData();
        return kindOf(id.getPath(), d.getBoolean("is_inverse"), d.getBoolean("is_sealed"));
    }

    // =================================================================================================================
    // HEALTH
    // =================================================================================================================

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity e)) return;
        String kind = kind(e);
        if (kind == null) {
            clear(e);
            return;
        }
        CompoundTag d = e.getPersistentData();
        if (!d.contains(POWER) && event.getLevel() instanceof ServerLevel level)
            d.putDouble(POWER, Compat.enemyFactorAt(level, e.getX(), e.getY(), e.getZ()));
        apply(e);
        Compat.appeared(e, kind);
    }

    /** The health factor an enemy should have now: the preset's, times the power it was met with (if that's on). */
    static double healthFactor(LivingEntity e) {
        double power = DateALiveConfig.compatRules().scaleHealth() && DateALiveConfig.compatRules().mode() != PowerScale.Mode.OFF
                ? Math.max(0.01, e.getPersistentData().contains(POWER) ? e.getPersistentData().getDouble(POWER) : 1.0) : 1.0;
        return factor(Difficulty.Category.ENEMY_HEALTH) * power;
    }

    /** Sets an enemy's health to the difficulty and its power, keeping how hurt it is. */
    public static void apply(LivingEntity e) {
        setFactor(e, healthFactor(e));
    }

    /** Takes the difficulty's health off (a Spirit sealed to someone is no enemy). */
    public static void clear(LivingEntity e) {
        AttributeInstance a = e.getAttribute(Attributes.MAX_HEALTH);
        if (a != null && a.getModifier(HEALTH_ID) != null) setFactor(e, 1.0);
    }

    static void setFactor(LivingEntity e, double f) {
        AttributeInstance a = e.getAttribute(Attributes.MAX_HEALTH);
        if (a == null || !e.isAlive()) return;
        AttributeModifier now = a.getModifier(HEALTH_ID);
        double was = now == null ? 0 : now.amount(), want = f - 1.0;
        if (Math.abs(was - want) < 1e-6) return;
        float ratio = e.getMaxHealth() > 0 ? e.getHealth() / e.getMaxHealth() : 1F;
        if (Math.abs(want) < 1e-6) a.removeModifier(HEALTH_ID);
        else a.addOrReplacePermanentModifier(new AttributeModifier(HEALTH_ID, want, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        e.setHealth(Math.max(1F, ratio * e.getMaxHealth()));
    }

    /** Every enemy loaded, again (after the settings change); returns how many. Server thread. */
    public static int refreshAll(MinecraftServer server) {
        int n = 0;
        for (ServerLevel level : server.getAllLevels())
            for (Entity en : level.getAllEntities())
                if (en instanceof LivingEntity e) {
                    if (kind(e) != null) {
                        apply(e);
                        n++;
                    } else clear(e);
                }
        return n;
    }

    /** The server settings changed (the file, Configured, the screen, the command): enemies updated on the server's thread. */
    public static void onConfigReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() != DateALiveConfig.SERVER_SPEC) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) server.execute(() -> refreshAll(server));
    }

    // =================================================================================================================
    // DAMAGE
    // =================================================================================================================

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) return;
        DamageSource src = event.getSource();
        if (src.is(OrbitLifeService.VACUUM) || src.is(OrbitLifeService.FLARE)) {
            double f = factor(Difficulty.Category.HAZARDS);
            if (f != 1.0) event.setAmount((float) (event.getAmount() * f));
            return;
        }
        if (!(target instanceof Player p) || kind(src.getEntity()) == null) return;
        PowerScale.Rules r = DateALiveConfig.compatRules();
        double f = factor(Difficulty.Category.ENEMY_DAMAGE) * (r.scaleDamage() ? Compat.enemyFactor(p) : 1.0);
        if (f != 1.0) event.setAmount((float) (event.getAmount() * f));
    }
}
