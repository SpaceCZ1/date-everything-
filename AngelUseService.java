package datealive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Non-combat Angel uses in the world (docs/30). They're cast from the quick wheel like any skill (AbilityExecutor hands them
 * here), paid in Reiryoku, and recharge. A use that finds nothing to do says so and costs nothing.
 *
 * <p>What they may change: blocks only where the player could build (spawn protection and the world border, adventure mode),
 * never a bunker's blocks (unless it's hers, if allowed), and only where other mods' claims allow (the same break and place
 * events a player's own would send). Gamerules switch them all off, each group off, or every block change off; the settings
 * are in [angelUses]. The rules and shapes are in AngelUses.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class AngelUseService {
    private AngelUseService() {}

    static final String CALM = "datealive_calm_until", DISGUISE = "datealive_disguise_until", SEEK = "datealive_seek_structure", GROUPS = "datealive_use_groups";
    /** How far she reaches to pick the block a use works on. */
    static final double REACH = 6.0;

    static AngelUses.Rules rules() {
        return DateALiveConfig.angelUseRules();
    }

    // ================================================================================================================ gamerules
    public static boolean usesOn(Level l) { return l.getGameRules().getBoolean(DateALiveMod.ANGEL_USES_RULE); }
    public static boolean editsOn(Level l) { return l.getGameRules().getBoolean(DateALiveMod.ANGEL_BLOCK_EDITS_RULE); }

    public static boolean groupOn(Level l, AngelUses.Group g) {
        return l.getGameRules().getBoolean(switch (g) {
            case BUILDING -> DateALiveMod.ANGEL_BUILDING_RULE;
            case FARMING -> DateALiveMod.ANGEL_FARMING_RULE;
            case TRAVEL -> DateALiveMod.ANGEL_TRAVEL_RULE;
            case HELPING -> DateALiveMod.ANGEL_HELPING_RULE;
        });
    }

    // ================================================================================================================ who
    /** Whether this ability is a use. */
    public static boolean handles(String ability) {
        return AngelUses.find(ability) != null;
    }

    /** Who is casting: a Shido (sealed spirits), her own Angel (her spirit, or her Resonance partner's), or Haniel mimicking. */
    public static AngelUses.Caster caster(Player p, AngelUses.Use u) {
        if (!p.getData(DateALiveMod.SEALED_SPIRITS).isEmpty()) return AngelUses.Caster.SHIDO;
        if (u.spirit.equals(p.getData(DateALiveMod.SPIRIT_TYPE)) || u.spirit.equals(p.getData(DateALiveMod.SECONDARY_SPIRIT_TYPE))
                || u.spirit.equals(p.getData(DateALiveMod.TERTIARY_SPIRIT_TYPE))) return AngelUses.Caster.OWN;
        return AngelUses.Caster.MIMIC;
    }

    /** The spirit whose level counts: the use's own, or Haniel's when she mimics it. */
    static String levelSpirit(Player p, AngelUses.Use u, AngelUses.Caster c) {
        return c == AngelUses.Caster.MIMIC ? p.getData(DateALiveMod.SPIRIT_TYPE) : u.spirit;
    }

    /** The uses she has now, for the wheel and the server's check: those of each spirit she draws on, at her level in it. */
    public static List<String> available(Player p) {
        List<String> out = new ArrayList<>();
        AngelUses.Rules r = rules();
        String sealed = p.getData(DateALiveMod.SEALED_SPIRITS);
        if (!sealed.isEmpty()) {
            for (String s : sealed.split(",")) if (!s.trim().isEmpty()) addMissing(out, AngelUses.available(s.trim(), SpiritProgress.level(p, s.trim()), r));
            return out;
        }
        String primary = p.getData(DateALiveMod.SPIRIT_TYPE);
        int level = SpiritProgress.level(p, primary);
        addMissing(out, AngelUses.available(primary, level, r));
        if (primary.equals("haniel")) {
            String mimic = p.getData(DateALiveMod.HANIEL_MIMIC_TARGET);
            if (!mimic.equals("none")) addMissing(out, AngelUses.available(mimic, level, r));
        }
        for (String partner : Westcott.partners(primary, p.getData(DateALiveMod.SECONDARY_SPIRIT_TYPE), p.getData(DateALiveMod.TERTIARY_SPIRIT_TYPE)))
            addMissing(out, AngelUses.available(partner, SpiritProgress.level(p, partner), r));     // the second, and the Catalyst's third (docs/37)
        return out;
    }

    /** What she'd pay for it now: its cost for her (a Shido pays less), less her Efficiency upgrades, as for any skill. */
    public static int costFor(Player p, AngelUses.Use u, AngelUses.Rules r) {
        return SpiritProgress.cost(p, AngelUses.cost(u, caster(p, u), r), u.title);
    }

    /** Its recharge for her, in seconds, with her Casting Speed upgrades (as SpiritProgress.cast works it out). */
    public static int cooldownFor(Player p, AngelUses.Use u, AngelUses.Rules r) {
        int ticks = AngelUses.cooldownTicks(u, r);
        String owner = Progression.owner(SpiritProgress.powers(p), u.title);
        if (owner != null) ticks = Progression.cooldown(ticks, SpiritProgress.rank(p, owner, Progression.Branch.CASTING), SpiritProgress.rules(p).tree());
        return (int) Math.ceil(ticks / 20.0);
    }

    private static void addMissing(List<String> to, List<String> from) {
        for (String s : from) if (!to.contains(s)) to.add(s);
    }

    // ================================================================================================================ casting
    /** What a use did: a line for her, or why it did nothing (then it costs nothing and doesn't recharge). */
    record Outcome(String text, boolean done) {
        static Outcome did(String text) { return new Outcome(text, true); }
        static Outcome no(String why) { return new Outcome(why, false); }
    }

    /** Casts it (server side): the checks, the cost, the use, the recharge, a line, the advancements. */
    public static void use(Player player, String ability) {
        AngelUses.Use u = AngelUses.find(ability);
        if (u == null || !(player instanceof ServerPlayer sp) || player.level().isClientSide()) return;
        AngelUses.Rules r = rules();
        AngelUses.Caster c = caster(sp, u);
        String spirit = levelSpirit(sp, u, c);
        Level level = sp.level();
        String why = AngelUses.refusal(u, usesOn(level), groupOn(level, u.group), editsOn(level), SpiritProgress.level(sp, spirit), SpiritProgress.name(spirit), r);
        if (why == null && u.kind.edits && !sp.mayBuild()) why = "You can't change blocks here";
        if (why != null) {
            tell(sp, "§c" + why);
            return;
        }
        long now = level.getGameTime(), until = sp.getPersistentData().getLong("cd_" + u.title);
        if (now < until) {
            if (!sp.isCreative()) tell(sp, "§c[" + u.title + "] is recharging! (" + (int) Math.ceil((until - now) / 20.0) + "s)");
            return;
        }
        int cost = AngelUses.cost(u, c, r);
        if (!SpiritProgress.canPay(sp, cost, u.title)) return;
        Outcome o = run(sp, u, c, r);
        if (!o.done()) {
            tell(sp, "§c" + o.text());
            return;
        }
        SpiritProgress.pay(sp, cost, u.title);
        int ticks = SpiritProgress.cast(sp, u.title, AngelUses.cooldownTicks(u, r));
        sp.getPersistentData().putLong("cd_" + u.title, now + (sp.isCreative() ? Math.min(ticks, 10) : ticks));
        tell(sp, "§a✧ " + u.title + ": §f" + o.text());
        int groups = sp.getPersistentData().getInt(GROUPS) | (1 << u.group.ordinal());
        sp.getPersistentData().putInt(GROUPS, groups);
        ModAdvancements.award(sp, "angel_at_work");
        if (groups == (1 << AngelUses.Group.values().length) - 1) ModAdvancements.award(sp, "odd_jobs");
    }

    static void tell(Player p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    static Outcome run(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        return switch (u.kind) {
            case LUMBER -> lumber(p, u, c, r);
            case QUARRY -> quarry(p, u, c, r);
            case PLATFORM -> platform(p, u, c, r);
            case BRIDGE -> bridge(p, u, c, r);
            case FREEZE -> freeze(p, u, c, r);
            case RAIN -> rain(p, u, c, r);
            case SMELT -> smelt(p, u, c, r);
            case HEAL -> heal(p, u, c, r);
            case CLEAR -> clear(p, u, c, r);
            case GROW -> grow(p, u, c, r);
            case AGE -> age(p, u, c, r);
            case HASTEN -> hasten(p, u, c, r);
            case TAILWIND -> tailwind(p, u, c, r);
            case UPDRAFT -> updraft(p, u, c, r);
            case GATHER -> gather(p, u, c, r);
            case CALM -> calm(p, u, c, r);
            case BREED -> breed(p, u, c, r);
            case CONCERT -> concert(p, u, c, r);
            case SWAP -> swap(p, u, c, r);
            case REPAIR -> repair(p, u, c, r);
            case DISGUISE -> disguise(p, u, c, r);
            case ORES -> ores(p, u, c, r);
            case STRUCTURE -> structure(p, u, c, r);
            case LOST -> lost(p);
            case LIGHTS -> lights(p, u, c, r);
            case SCAN -> scan(p, u, c, r);
            case ASCEND -> ascend(p, u, c, r);
            case ENDER -> ender(p);
            case HOME -> home(p, u, c, r);
            case CLEANSE -> cleanse(p, u, c, r);
        };
    }

    static int num(AngelUses.Use u, String name, AngelUses.Caster c, AngelUses.Rules r) {
        return AngelUses.param(u, name, c, r);
    }

    // ================================================================================================================ what protects blocks
    /** Whether she may change this block: spawn protection and the border, bunkers, other mods' claims (break or place events). */
    public static boolean mayEdit(ServerPlayer p, BlockPos pos, BlockState state, boolean breaking, AngelUses.GeneralRules g) {
        Level level = p.level();
        if (!level.isLoaded(pos)) return false;
        if (g.spawnProtection() && !level.mayInteract(p, pos)) return false;
        if (state.getBlock() instanceof SpacequakeShelterBlock) return false;
        if (g.bunkers()) {
            ShelterCoreBlockEntity core = BunkerService.bunkerAt(level, pos);
            if (core != null && !(g.bunkerOwners() && p.getUUID().equals(core.owner()))) return false;
        }
        if (g.claimEvents()) {
            if (breaking) {
                if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, p)).isCanceled()) return false;
            } else {
                BlockSnapshot snap = BlockSnapshot.create(level.dimension(), level, pos);
                if (NeoForge.EVENT_BUS.post(new BlockEvent.EntityPlaceEvent(snap, level.getBlockState(pos.below()), p)).isCanceled()) return false;
            }
        }
        return true;
    }

    /** Breaks it for her: what it drops (as cut with {@code tool}) to her feet, or where it stood. */
    static void cut(ServerPlayer p, BlockPos pos, BlockState state, ItemStack tool, AngelUses.GeneralRules g, boolean effect) {
        ServerLevel level = p.serverLevel();
        BlockEntity be = level.getBlockEntity(pos);
        List<ItemStack> drops = Block.getDrops(state, level, pos, be, p, tool);
        if (effect) level.levelEvent(2001, pos, Block.getId(state));
        level.removeBlock(pos, false);
        for (ItemStack s : drops) {
            if (s.isEmpty()) continue;
            if (g.dropsAtFeet()) {
                ItemEntity e = new ItemEntity(level, p.getX(), p.getY() + 0.2, p.getZ(), s);
                e.setNoPickUpDelay();
                level.addFreshEntity(e);
            } else {
                Block.popResource(level, pos, s);
            }
        }
    }

    /** "23 logs", with "(4 left alone)" for the ones protection kept. */
    static String count(int n, String one, String many, int kept) {
        return n + " " + (n == 1 ? one : many) + (kept > 0 ? " §7(" + kept + " protected, left alone)" : "");
    }

    static BlockHitResult looked(ServerPlayer p) {
        HitResult hit = p.pick(REACH, 1.0F, false);
        return hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK ? b : null;
    }

    static BlockPos at(int[] c) { return new BlockPos(c[0], c[1], c[2]); }

    static void sound(ServerPlayer p, SoundEvent s, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, 0.8F, pitch);
    }

    static void puff(ServerPlayer p, ParticleOptions type, int n) {
        p.serverLevel().sendParticles(type, p.getX(), p.getY() + 1.0, p.getZ(), n, 0.6, 0.6, 0.6, 0.02);
    }

    // ================================================================================================================ building & gathering
    static Outcome lumber(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        BlockHitResult hit = looked(p);
        ServerLevel level = p.serverLevel();
        if (hit == null || !level.getBlockState(hit.getBlockPos()).is(BlockTags.LOGS)) return Outcome.no("Look at a tree's log to fell it");
        BlockPos start = hit.getBlockPos();
        List<int[]> tree = AngelUses.tree(start.getX(), start.getY(), start.getZ(), (x, y, z) -> level.getBlockState(new BlockPos(x, y, z)).is(BlockTags.LOGS),
                num(u, "maxLogs", c, r), num(u, "reach", c, r));
        int cut = 0, kept = 0;
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        for (int[] t : tree) {
            BlockPos pos = at(t);
            BlockState s = level.getBlockState(pos);
            if (!mayEdit(p, pos, s, true, r.general())) {
                kept++;
                continue;
            }
            cut(p, pos, s, axe, r.general(), cut < 6);
            cut++;
        }
        if (cut == 0) return Outcome.no("That tree is protected");
        sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F);
        return Outcome.did(count(cut, "log", "logs", kept));
    }

    /** What a quarry cuts: stone, dirt and sand (pickaxe or shovel blocks), no harder than its most, nothing with contents. */
    static boolean quarries(BlockState s, Level level, BlockPos pos, int maxHardness) {
        if (s.isAir() || !s.getFluidState().isEmpty() || s.hasBlockEntity() || s.getBlock() instanceof AngelConstructBlock) return false;
        float h = s.getDestroySpeed(level, pos);
        if (h < 0 || h > maxHardness) return false;
        return s.is(BlockTags.MINEABLE_WITH_PICKAXE) || s.is(BlockTags.MINEABLE_WITH_SHOVEL);
    }

    static Outcome quarry(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        BlockHitResult hit = looked(p);
        if (hit == null) return Outcome.no("Look at the stone, dirt or sand to cut into");
        ServerLevel level = p.serverLevel();
        Direction d = hit.getDirection().getOpposite();
        BlockPos h = hit.getBlockPos();
        List<int[]> cells = AngelUses.tunnel(h.getX(), h.getY(), h.getZ(), d.getStepX(), d.getStepY(), d.getStepZ(),
                num(u, "width", c, r), num(u, "height", c, r), num(u, "depth", c, r));
        int maxHardness = r.use(u).param(u.kind, "maxHardness");
        int cut = 0, kept = 0;
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE), shovel = new ItemStack(Items.DIAMOND_SHOVEL);
        for (int[] t : cells) {
            BlockPos pos = at(t);
            BlockState s = level.getBlockState(pos);
            if (!quarries(s, level, pos, maxHardness)) continue;
            if (!mayEdit(p, pos, s, true, r.general())) {
                kept++;
                continue;
            }
            cut(p, pos, s, s.is(BlockTags.MINEABLE_WITH_PICKAXE) ? pick : shovel, r.general(), cut < 8);
            cut++;
        }
        if (cut == 0) return Outcome.no(kept > 0 ? "It's protected there" : "Nothing there it can cut");
        sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F);
        return Outcome.did(count(cut, "block", "blocks", kept));
    }

    /** Whether a construct can go here: air, water, or something a block replaces (grass), but never lava. */
    static boolean open(BlockState s) {
        return s.canBeReplaced() && !s.getFluidState().is(FluidTags.LAVA);
    }

    static Outcome platform(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        ServerLevel level = p.serverLevel();
        BlockPos feet = p.blockPosition();
        int seconds = r.use(u).param(u.kind, "seconds");
        AngelConstructBlock.Look look = u.spirit.equals("nahemah") ? AngelConstructBlock.Look.DARK_THRONE : AngelConstructBlock.Look.THRONE;
        int built = 0, kept = 0;
        for (int[] t : AngelUses.square(feet.getX(), feet.getY() - 1, feet.getZ(), num(u, "size", c, r))) {
            BlockPos pos = at(t);
            BlockState s = level.getBlockState(pos);
            if (!open(s)) continue;
            if (!mayEdit(p, pos, s, false, r.general())) {
                kept++;
                continue;
            }
            AngelConstructBlock.build(level, pos, look, seconds);
            built++;
        }
        if (built == 0) return Outcome.no(kept > 0 ? "It's protected here" : "There's already ground under you");
        p.fallDistance = 0;
        if (p.getDeltaMovement().y < 0) {
            p.setDeltaMovement(p.getDeltaMovement().x, 0, p.getDeltaMovement().z);
            p.hurtMarked = true;
        }
        sound(p, SoundEvents.AMETHYST_BLOCK_BREAK, 0.6F);
        return Outcome.did(count(built, "step", "steps", kept));
    }

    static Outcome bridge(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        ServerLevel level = p.serverLevel();
        BlockPos feet = p.blockPosition();
        Vec3 look = p.getLookAngle();
        int seconds = r.use(u).param(u.kind, "seconds");
        int built = 0, kept = 0;
        for (int[] t : AngelUses.bridge(feet.getX(), feet.getY() - 1, feet.getZ(), look.x, look.z, num(u, "length", c, r), num(u, "width", c, r))) {
            BlockPos pos = at(t);
            BlockState s = level.getBlockState(pos);
            if (!open(s)) continue;
            if (!mayEdit(p, pos, s, false, r.general())) {
                kept++;
                continue;
            }
            AngelConstructBlock.build(level, pos, AngelConstructBlock.Look.ICE, seconds);
            built++;
        }
        if (built == 0) return Outcome.no(kept > 0 ? "It's protected that way" : "There's no gap that way to bridge");
        sound(p, SoundEvents.POWDER_SNOW_STEP, 0.8F);
        puff(p, ParticleTypes.SNOWFLAKE, 20);
        return Outcome.did(count(built, "block of ice", "blocks of ice", kept));
    }

    static Outcome freeze(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        ServerLevel level = p.serverLevel();
        BlockPos feet = p.blockPosition();
        boolean lava = r.use(u).param(u.kind, "lavaToObsidian") == 1;
        int water = 0, molten = 0, kept = 0;
        for (int[] t : AngelUses.disc(feet.getX(), feet.getY(), feet.getZ(), num(u, "radius", c, r), 4, 2)) {
            BlockPos pos = at(t);
            BlockState s = level.getBlockState(pos);
            FluidState f = level.getFluidState(pos);
            BlockState into = null;
            if (s.is(net.minecraft.world.level.block.Blocks.WATER) && f.isSource() && level.getBlockState(pos.above()).isAir()) {
                into = net.minecraft.world.level.block.Blocks.ICE.defaultBlockState();
            } else if (lava && f.is(FluidTags.LAVA)) {
                into = (f.isSource() ? net.minecraft.world.level.block.Blocks.OBSIDIAN : net.minecraft.world.level.block.Blocks.COBBLESTONE).defaultBlockState();
            }
            if (into == null) continue;
            if (!mayEdit(p, pos, s, false, r.general())) {
                kept++;
                continue;
            }
            level.setBlock(pos, into, 3);
            if (into.is(net.minecraft.world.level.block.Blocks.ICE)) water++;
            else molten++;
        }
        if (water + molten == 0) return Outcome.no(kept > 0 ? "It's protected here" : "No open water" + (lava ? " or lava" : "") + " near you");
        sound(p, SoundEvents.POWDER_SNOW_STEP, 0.6F);
        puff(p, ParticleTypes.SNOWFLAKE, 30);
        return Outcome.did(water + " water frozen" + (molten > 0 ? ", " + molten + " lava turned to stone" : "") + (kept > 0 ? " §7(" + kept + " protected, left alone)" : ""));
    }

    /** What Clearing Flame burns: plants and things a block would replace (not water, lava, fire or air), cobwebs, leaves if set. */
    static boolean burns(BlockState s, boolean leaves) {
        if (s.isAir() || !s.getFluidState().isEmpty() || s.is(BlockTags.FIRE) || s.hasBlockEntity()) return false;
        if (s.is(net.minecraft.world.level.block.Blocks.COBWEB) || s.is(BlockTags.SMALL_FLOWERS)) return true;
        if (leaves && s.is(BlockTags.LEAVES)) return true;
        return s.is(BlockTags.REPLACEABLE);
    }

    static Outcome clear(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        ServerLevel level = p.serverLevel();
        BlockPos feet = p.blockPosition();
        boolean leaves = r.use(u).param(u.kind, "leaves") == 1;
        int burned = 0, kept = 0;
        for (int[] t : AngelUses.disc(feet.getX(), feet.getY(), feet.getZ(), num(u, "radius", c, r), 2, 4)) {
            BlockPos pos = at(t);
            BlockState s = level.getBlockState(pos);
            if (!burns(s, leaves)) continue;
            if (!mayEdit(p, pos, s, true, r.general())) {
                kept++;
                continue;
            }
            level.removeBlock(pos, false);
            if (burned < 12) level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0.01);
            burned++;
        }
        if (burned == 0) return Outcome.no(kept > 0 ? "It's protected here" : "Nothing near you to burn away");
        sound(p, SoundEvents.BLAZE_SHOOT, 1.2F);
        return Outcome.did(count(burned, "plant burned away", "plants burned away", kept));
    }

    static Outcome smelt(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        ServerLevel level = p.serverLevel();
        ItemStack stack = p.getOffhandItem();
        Optional<RecipeHolder<SmeltingRecipe>> recipe = stack.isEmpty() ? Optional.empty()
                : level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level);
        if (recipe.isEmpty()) {
            stack = p.getMainHandItem();
            recipe = stack.isEmpty() ? Optional.empty() : level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level);
        }
        if (recipe.isEmpty()) return Outcome.no("Hold something a furnace would smelt");
        SmeltingRecipe sr = recipe.get().value();
        ItemStack one = sr.getResultItem(level.registryAccess());
        int n = AngelUses.smelts(stack.getCount(), num(u, "maxItems", c, r));
        String what = stack.getHoverName().getString();
        stack.shrink(n);
        int out = one.getCount() * n;
        while (out > 0) {
            ItemStack give = one.copyWithCount(Math.min(out, one.getMaxStackSize()));
            out -= give.getCount();
            if (!p.getInventory().add(give)) p.drop(give, false);
        }
        int xp = (int) Math.floor(sr.getExperience() * n);
        if (level.random.nextFloat() < sr.getExperience() * n - xp) xp++;
        if (xp > 0) p.giveExperiencePoints(xp);
        sound(p, SoundEvents.BLAZE_SHOOT, 0.8F);
        puff(p, ParticleTypes.FLAME, 12);
        return Outcome.did(n + " " + what + " smelted");
    }

    static Outcome gather(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        int radius = num(u, "radius", c, r);
        AABB box = p.getBoundingBox().inflate(radius);
        int items = 0, orbs = 0;
        for (ItemEntity e : p.level().getEntitiesOfClass(ItemEntity.class, box, e -> e.isAlive() && e.distanceToSqr(p) <= (double) radius * radius)) {
            e.setPos(p.getX(), p.getY() + 0.2, p.getZ());
            e.setDeltaMovement(Vec3.ZERO);
            items++;
        }
        for (ExperienceOrb e : p.level().getEntitiesOfClass(ExperienceOrb.class, box, e -> e.isAlive() && e.distanceToSqr(p) <= (double) radius * radius)) {
            e.setPos(p.getX(), p.getY() + 0.2, p.getZ());
            e.setDeltaMovement(Vec3.ZERO);
            orbs++;
        }
        if (items + orbs == 0) return Outcome.no("Nothing dropped within " + radius + " blocks");
        sound(p, SoundEvents.PHANTOM_FLAP, 1.2F);
        puff(p, ParticleTypes.CLOUD, 15);
        return Outcome.did(items + (items == 1 ? " item" : " items") + (orbs > 0 ? " and " + orbs + (orbs == 1 ? " orb" : " orbs") : "") + " blown to you");
    }

    static Outcome swap(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        ItemStack in = p.getOffhandItem();
        if (!(in.getItem() instanceof BlockItem bi)) return Outcome.no("Hold the block to swap in, in your off hand");
        Block into = bi.getBlock();
        if (into instanceof EntityBlock) return Outcome.no("A block with contents can't be swapped in");
        BlockHitResult hit = looked(p);
        if (hit == null) return Outcome.no("Look at the blocks to swap");
        ServerLevel level = p.serverLevel();
        BlockPos h = hit.getBlockPos();
        BlockState target = level.getBlockState(h);
        if (target.is(into)) return Outcome.no("They're that block already");
        int axis = switch (hit.getDirection().getAxis()) {
            case X -> 0;
            case Y -> 1;
            case Z -> 2;
        };
        int done = 0, kept = 0;
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        for (int[] t : AngelUses.face(h.getX(), h.getY(), h.getZ(), axis, num(u, "size", c, r))) {
            if (!p.isCreative() && in.isEmpty()) break;
            BlockPos pos = at(t);
            BlockState s = level.getBlockState(pos);
            if (!s.is(target.getBlock()) || s.hasBlockEntity() || s.getDestroySpeed(level, pos) < 0) continue;
            if (!mayEdit(p, pos, s, true, r.general())) {
                kept++;
                continue;
            }
            cut(p, pos, s, pick, r.general(), false);
            level.setBlock(pos, into.defaultBlockState(), 3);
            if (!p.isCreative()) in.shrink(1);
            done++;
        }
        if (done == 0) return Outcome.no(kept > 0 ? "They're protected" : "Nothing there to swap");
        sound(p, SoundEvents.AMETHYST_BLOCK_BREAK, 1.4F);
        return Outcome.did(count(done, "block swapped", "blocks swapped", kept));
    }

    // ================================================================================================================ farming & time
    /** What Hasten Growth grows: crops and saplings (and sweet berries) that bone meal would. */
    static boolean grows(BlockState s) {
        return s.getBlock() instanceof BonemealableBlock && (s.is(BlockTags.CROPS) || s.is(BlockTags.SAPLINGS) || s.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH));
    }

    static Outcome grow(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        ServerLevel level = p.serverLevel();
        BlockPos feet = p.blockPosition();
        int times = r.use(u).param(u.kind, "times"), max = num(u, "maxPlants", c, r), grown = 0;
        for (int[] t : AngelUses.disc(feet.getX(), feet.getY(), feet.getZ(), num(u, "radius", c, r), 2, 3)) {
            if (grown >= max) break;
            BlockPos pos = at(t);
            BlockState s = level.getBlockState(pos);
            if (!grows(s) || !(s.getBlock() instanceof BonemealableBlock b) || !b.isValidBonemealTarget(level, pos, s)) continue;
            if (r.general().spawnProtection() && !level.mayInteract(p, pos)) continue;
            for (int i = 0; i < times; i++) {
                BlockState now = level.getBlockState(pos);
                if (!(now.getBlock() instanceof BonemealableBlock nb) || !nb.isValidBonemealTarget(level, pos, now)) break;
                nb.performBonemeal(level, level.random, pos, now);
            }
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0);
            grown++;
        }
        if (grown == 0) return Outcome.no("Nothing growing near you");
        sound(p, SoundEvents.AMETHYST_BLOCK_BREAK, 0.5F);
        return Outcome.did(grown + (grown == 1 ? " plant" : " plants") + " moved forward in time");
    }

    static Outcome age(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        int radius = num(u, "radius", c, r), max = num(u, "maxAnimals", c, r), young = 0, ready = 0;
        for (AgeableMob m : p.level().getEntitiesOfClass(AgeableMob.class, p.getBoundingBox().inflate(radius), m -> m.isAlive() && m.distanceToSqr(p) <= (double) radius * radius)) {
            if (young + ready >= max) break;
            if (m.isBaby()) {
                m.setAge(0);
                young++;
            } else if (m.getAge() > 0) {
                m.setAge(0);
                ready++;
            } else {
                continue;
            }
            p.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY() + 0.8, m.getZ(), 4, 0.3, 0.3, 0.3, 0);
        }
        if (young + ready == 0) return Outcome.no("No young animals, or ones waiting to breed again, near you");
        sound(p, SoundEvents.AMETHYST_BLOCK_BREAK, 0.7F);
        return Outcome.did(young + " grown up, " + ready + " ready to breed again");
    }

    /** Runs one furnace, smoker, blast furnace, campfire or brewing stand ahead; false for anything else. */
    static boolean runAhead(Level level, BlockPos pos, BlockEntity be, int ticks) {
        if (be instanceof AbstractFurnaceBlockEntity f) {
            for (int i = 0; i < ticks; i++) AbstractFurnaceBlockEntity.serverTick(level, pos, level.getBlockState(pos), f);
        } else if (be instanceof BrewingStandBlockEntity b) {
            for (int i = 0; i < ticks; i++) BrewingStandBlockEntity.serverTick(level, pos, level.getBlockState(pos), b);
        } else if (be instanceof CampfireBlockEntity cf) {
            for (int i = 0; i < ticks; i++) CampfireBlockEntity.cookTick(level, pos, level.getBlockState(pos), cf);
        } else {
            return false;
        }
        return true;
    }

    static Outcome hasten(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        ServerLevel level = p.serverLevel();
        BlockPos feet = p.blockPosition();
        int radius = num(u, "radius", c, r), ticks = r.use(u).param(u.kind, "ticks"), max = num(u, "maxBlocks", c, r), n = 0;
        for (int[] t : AngelUses.ball(feet.getX(), feet.getY(), feet.getZ(), radius)) {
            if (n >= max) break;
            BlockPos pos = at(t);
            BlockEntity be = level.getBlockEntity(pos);
            if (be == null) continue;
            if (r.general().spawnProtection() && !level.mayInteract(p, pos)) continue;
            if (!runAhead(level, pos, be, ticks)) continue;
            level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.2);
            n++;
        }
        if (n == 0) return Outcome.no("No furnace, smoker, campfire or brewing stand within " + radius + " blocks");
        sound(p, SoundEvents.AMETHYST_BLOCK_BREAK, 0.4F);
        return Outcome.did(n + (n == 1 ? " hearth" : " hearths") + " run " + (ticks / 20) + " seconds ahead");
    }

    static Outcome breed(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        int radius = num(u, "radius", c, r), max = num(u, "maxAnimals", c, r), n = 0;
        for (Animal a : p.level().getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(radius), a -> a.isAlive() && a.distanceToSqr(p) <= (double) radius * radius)) {
            if (n >= max) break;
            if (a.isBaby() || a.getAge() != 0 || !a.canFallInLove()) continue;
            a.setInLove(p);
            n++;
        }
        if (n == 0) return Outcome.no("No grown animals near you ready to breed");
        sound(p, SoundEvents.NOTE_BLOCK_HARP.value(), 1.2F);
        return Outcome.did(n + (n == 1 ? " animal" : " animals") + " in love");
    }

    // ================================================================================================================ travel & finding
    static Outcome tailwind(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        int radius = num(u, "radius", c, r), ticks = r.use(u).param(u.kind, "seconds") * 20, speed = r.use(u).param(u.kind, "speedLevel") - 1, n = 0;
        for (LivingEntity e : friends(p, radius, false)) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, speed));
            e.addEffect(new MobEffectInstance(MobEffects.JUMP, ticks, 0));
            n++;
        }
        sound(p, SoundEvents.PHANTOM_FLAP, 0.8F);
        puff(p, ParticleTypes.CLOUD, 20);
        return Outcome.did("the wind is with " + (n <= 1 ? "you" : "you and " + (n - 1) + " more"));
    }

    /** Her and those she looks after within the radius: players, her own pets, and villagers if {@code villagers}. */
    static List<LivingEntity> friends(ServerPlayer p, int radius, boolean villagers) {
        List<LivingEntity> out = new ArrayList<>();
        out.add(p);
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius),
                e -> e != p && e.isAlive() && e.distanceToSqr(p) <= (double) radius * radius)) {
            if (e instanceof Player || (e instanceof TamableAnimal t && t.isOwnedBy(p)) || (villagers && e instanceof AbstractVillager)) out.add(e);
        }
        return out;
    }

    static Outcome updraft(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        double v = AngelUses.launchSpeed(num(u, "height", c, r));
        p.setDeltaMovement(p.getDeltaMovement().x, v, p.getDeltaMovement().z);
        p.hurtMarked = true;
        p.fallDistance = 0;
        int glide = r.use(u).param(u.kind, "glideSeconds");
        if (glide > 0) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, glide * 20 + 40, 0));
        sound(p, SoundEvents.PHANTOM_FLAP, 1.0F);
        puff(p, ParticleTypes.CLOUD, 25);
        return Outcome.did("up you go");
    }

    static Outcome disguise(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        int seconds = r.use(u).param(u.kind, "seconds");
        p.getPersistentData().putLong(DISGUISE, p.level().getGameTime() + seconds * 20L);
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), m -> m.getTarget() == p)) m.setTarget(null);
        puff(p, ParticleTypes.ENCHANT, 30);
        sound(p, SoundEvents.AMETHYST_BLOCK_BREAK, 1.6F);
        return Outcome.did("mobs don't know you for " + seconds + " seconds (until you attack)");
    }

    public static boolean disguised(Player p) {
        return p.level().getGameTime() < p.getPersistentData().getLong(DISGUISE);
    }

    static Outcome ores(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        ServerLevel level = p.serverLevel();
        BlockPos feet = p.blockPosition();
        int radius = num(u, "radius", c, r);
        Map<Block, BlockPos> nearest = new LinkedHashMap<>();
        for (int[] t : AngelUses.ball(feet.getX(), feet.getY() + 1, feet.getZ(), radius)) {
            BlockPos pos = at(t);
            BlockState s = level.getBlockState(pos);
            if (s.is(Tags.Blocks.ORES)) nearest.putIfAbsent(s.getBlock(), pos);
        }
        if (nearest.isEmpty()) return Outcome.no("No ores within " + radius + " blocks");
        int shown = 0;
        for (Map.Entry<Block, BlockPos> e : nearest.entrySet()) {
            if (shown++ >= 8) break;
            BlockPos o = e.getValue();
            p.sendSystemMessage(Component.literal("§a✧ §f" + e.getKey().getName().getString() + "§7: "
                    + AngelUses.where(o.getX() - feet.getX(), o.getY() - feet.getY(), o.getZ() - feet.getZ())));
        }
        BlockPos first = nearest.values().iterator().next();
        trail(p, Vec3.atCenterOf(first));
        sound(p, SoundEvents.AMETHYST_BLOCK_BREAK, 1.8F);
        return Outcome.did(nearest.size() + (nearest.size() == 1 ? " kind" : " kinds") + " of ore found (in chat)");
    }

    /** Sparks only she sees, from her eyes toward a spot (at most 8 blocks of it). */
    static void trail(ServerPlayer p, Vec3 to) {
        Vec3 from = p.getEyePosition();
        Vec3 d = to.subtract(from);
        double len = Math.min(8.0, d.length());
        if (len <= 0) return;
        Vec3 step = d.normalize();
        for (double s = 0.8; s < len; s += 0.6) {
            Vec3 q = from.add(step.scale(s));
            p.serverLevel().sendParticles(p, ParticleTypes.END_ROD, true, q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
    }

    static Outcome structure(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        List<String> list = r.general().structures();
        int i = AngelUses.nextStructure(p.getPersistentData().getInt(SEEK) - 1, list.size());
        if (i < 0) return Outcome.no("There are no kinds of structure to seek on this server");
        p.getPersistentData().putInt(SEEK, i + 1);
        String id = list.get(i);
        String name = AngelUses.structureName(id);
        ResourceLocation rl = ResourceLocation.tryParse(id.startsWith("#") ? id.substring(1) : id);
        if (rl == null) return Outcome.no("\"" + id + "\" isn't a structure kind");
        TagKey<Structure> tag = TagKey.create(Registries.STRUCTURE, rl);
        BlockPos at = p.serverLevel().findNearestMapStructure(tag, p.blockPosition(), num(u, "searchChunks", c, r), false);
        sound(p, SoundEvents.AMETHYST_BLOCK_BREAK, 1.8F);
        if (at == null) return Outcome.did("no " + name + " within " + num(u, "searchChunks", c, r) + " chunks");
        trail(p, new Vec3(at.getX() + 0.5, p.getEyeY(), at.getZ() + 0.5));
        return Outcome.did("the nearest " + name + " is " + AngelUses.where(at.getX() - p.getBlockX(), 0, at.getZ() - p.getBlockZ()));
    }

    static Outcome lost(ServerPlayer p) {
        BlockPos feet = p.blockPosition();
        Optional<GlobalPos> death = p.getLastDeathLocation();
        if (death.isPresent()) {
            GlobalPos g = death.get();
            p.sendSystemMessage(Component.literal("§a✧ §fWhere you last died§7: " + (g.dimension().equals(p.level().dimension())
                    ? AngelUses.where(g.pos().getX() - feet.getX(), g.pos().getY() - feet.getY(), g.pos().getZ() - feet.getZ())
                    : "in " + g.dimension().location().getPath().replace('_', ' '))));
        } else {
            p.sendSystemMessage(Component.literal("§a✧ §fYou haven't died yet."));
        }
        BlockPos home = p.getRespawnPosition();
        ResourceKey<Level> dim = home != null ? p.getRespawnDimension() : Level.OVERWORLD;
        String what = home != null ? "Your bed or respawn point" : "The world spawn";
        if (home == null && p.getServer() != null) home = p.getServer().overworld().getSharedSpawnPos();
        if (home != null) {
            p.sendSystemMessage(Component.literal("§a✧ §f" + what + "§7: " + (dim.equals(p.level().dimension())
                    ? AngelUses.where(home.getX() - feet.getX(), home.getY() - feet.getY(), home.getZ() - feet.getZ())
                    : "in " + dim.location().getPath().replace('_', ' '))));
        }
        sound(p, SoundEvents.AMETHYST_BLOCK_BREAK, 1.8F);
        return Outcome.did("read (in chat)");
    }

    static Outcome lights(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        ServerLevel level = p.serverLevel();
        BlockPos feet = p.blockPosition();
        int seconds = r.use(u).param(u.kind, "seconds");
        List<int[]> spots = AngelUses.lights(feet.getX(), feet.getY() + 1, feet.getZ(), num(u, "radius", c, r), r.use(u).param(u.kind, "spacing"),
                num(u, "maxLights", c, r), (x, y, z) -> dark(level, new BlockPos(x, y, z)));
        int set = 0, kept = 0;
        for (int[] t : spots) {
            BlockPos pos = at(t);
            BlockState s = level.getBlockState(pos);
            if (!mayEdit(p, pos, s, false, r.general())) {
                kept++;
                continue;
            }
            AngelConstructBlock.build(level, pos, AngelConstructBlock.Look.LIGHT, seconds);
            set++;
        }
        if (set == 0) return Outcome.no(kept > 0 ? "It's protected here" : "No dark places near you");
        sound(p, SoundEvents.BEACON_AMBIENT, 1.6F);
        return Outcome.did(count(set, "orb of light", "orbs of light", kept));
    }

    /** A place for an orb: empty, dark (light below 8), with ground one or two blocks under it. */
    static boolean dark(Level level, BlockPos pos) {
        if (!level.getBlockState(pos).isAir() || level.getMaxLocalRawBrightness(pos) >= 8) return false;
        return level.getBlockState(pos.below()).isSolid() || (level.getBlockState(pos.below()).isAir() && level.getBlockState(pos.below(2)).isSolid());
    }

    static Outcome scan(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        int radius = num(u, "radius", c, r), ticks = r.use(u).param(u.kind, "seconds") * 20, n = 0;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius),
                e -> e != p && e.isAlive() && e.distanceToSqr(p) <= (double) radius * radius)) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false));
            n++;
        }
        sound(p, SoundEvents.BEACON_AMBIENT, 2.0F);
        if (n == 0) return Outcome.did("nothing alive within " + radius + " blocks");
        return Outcome.did(n + (n == 1 ? " creature" : " creatures") + " lit up");
    }

    static Outcome ascend(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        ServerLevel level = p.serverLevel();
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ());
        AngelUses.Rise rise = AngelUses.rise(p.getBlockY(), top, level.dimensionType().hasCeiling(), num(u, "maxRise", c, r));
        if (rise.refusal() != null) return Outcome.no(rise.refusal());
        int from = p.getBlockY();
        puff(p, ParticleTypes.END_ROD, 20);
        p.teleportTo(level, p.getX(), rise.toY(), p.getZ(), p.getYRot(), p.getXRot());
        p.fallDistance = 0;
        puff(p, ParticleTypes.END_ROD, 20);
        sound(p, SoundEvents.BEACON_AMBIENT, 1.4F);
        return Outcome.did((rise.toY() - from) + " blocks up, to the sky");
    }

    static Outcome ender(ServerPlayer p) {
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> ChestMenu.threeRows(id, inv, pl.getEnderChestInventory()), Component.translatable("container.enderchest")));
        sound(p, SoundEvents.IRON_TRAPDOOR_OPEN, 1.2F);
        return Outcome.did("your ender chest");
    }

    static Outcome home(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        if (p.getServer() == null) return Outcome.no("There's no home to go to");
        BlockPos home = p.getRespawnPosition();
        ResourceKey<Level> dim = home != null ? p.getRespawnDimension() : Level.OVERWORLD;
        ServerLevel to = p.getServer().getLevel(dim);
        if (to == null) return Outcome.no("Your home's dimension is gone");
        if (home == null) home = to.getSharedSpawnPos();
        if (!dim.equals(p.level().dimension()) && r.use(u).param(u.kind, "crossDimension") != 1) return Outcome.no("Your home is in another dimension");
        int[] spot = AngelUses.standAt(home.getX(), home.getY(), home.getZ(), (x, y, z) -> standable(to, new BlockPos(x, y, z)));
        if (spot == null) return Outcome.no("There's no room to stand at your home");
        puff(p, ParticleTypes.PORTAL, 40);
        p.teleportTo(to, spot[0] + 0.5, spot[1], spot[2] + 0.5, p.getYRot(), p.getXRot());
        p.fallDistance = 0;
        puff(p, ParticleTypes.PORTAL, 40);
        sound(p, SoundEvents.PORTAL_TRIGGER, 1.6F);
        return Outcome.did("home");
    }

    /** Room to stand: feet and head free and dry, ground under. */
    static boolean standable(Level level, BlockPos pos) {
        BlockState feet = level.getBlockState(pos), head = level.getBlockState(pos.above()), under = level.getBlockState(pos.below());
        return feet.getCollisionShape(level, pos).isEmpty() && head.getCollisionShape(level, pos.above()).isEmpty() && feet.getFluidState().isEmpty()
                && !under.getCollisionShape(level, pos.below()).isEmpty();
    }

    // ================================================================================================================ helping people
    static Outcome rain(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        ServerLevel level = p.serverLevel();
        BlockPos feet = p.blockPosition();
        int radius = num(u, "radius", c, r), fires = 0, fields = 0, people = 0;
        boolean edits = editsOn(level) && p.mayBuild();
        if (edits) {
            for (int[] t : AngelUses.disc(feet.getX(), feet.getY(), feet.getZ(), radius, 3, 4)) {
                BlockPos pos = at(t);
                BlockState s = level.getBlockState(pos);
                if (s.is(BlockTags.FIRE)) {
                    if (!mayEdit(p, pos, s, true, r.general())) continue;
                    level.removeBlock(pos, false);
                    fires++;
                } else if (s.getBlock() instanceof FarmBlock && s.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
                    if (r.general().spawnProtection() && !level.mayInteract(p, pos)) continue;
                    level.setBlock(pos, s.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), 2);
                    fields++;
                }
            }
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius), e -> e.isOnFire() && e.distanceToSqr(p) <= (double) radius * radius)) {
            e.clearFire();
            people++;
        }
        level.sendParticles(ParticleTypes.FALLING_WATER, p.getX(), p.getY() + 4, p.getZ(), 60, radius / 2.0, 0.5, radius / 2.0, 0);
        sound(p, SoundEvents.GENERIC_EXTINGUISH_FIRE, 1.0F);
        if (fires + fields + people == 0) return Outcome.did("a gentle rain (nothing was burning)");
        return Outcome.did(fires + (fires == 1 ? " fire" : " fires") + " out, " + people + " no longer burning, " + fields + " farmland watered");
    }

    static Outcome heal(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        int radius = num(u, "radius", c, r), health = num(u, "health", c, r), regen = r.use(u).param(u.kind, "regenSeconds") * 20, n = 0;
        for (LivingEntity e : friends(p, radius, true)) {
            if (health > 0) e.heal(health);
            if (regen > 0) e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, regen, 0));
            p.serverLevel().sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + e.getBbHeight() + 0.3, e.getZ(), 2, 0.3, 0.2, 0.3, 0);
            n++;
        }
        sound(p, SoundEvents.BLAZE_SHOOT, 1.6F);
        return Outcome.did((n <= 1 ? "you're" : n + " are") + " healed");
    }

    static Outcome calm(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        int radius = num(u, "radius", c, r), n = 0;
        long until = p.level().getGameTime() + r.use(u).param(u.kind, "seconds") * 20L;
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(radius), m -> m.isAlive() && m.distanceToSqr(p) <= (double) radius * radius)) {
            if (!calms(m)) continue;
            m.setTarget(null);
            if (m instanceof NeutralMob nm) nm.stopBeingAngry();
            m.getPersistentData().putLong(CALM, until);
            p.serverLevel().sendParticles(ParticleTypes.NOTE, m.getX(), m.getY() + m.getBbHeight() + 0.3, m.getZ(), 1, 0, 0, 0, 0.5);
            n++;
        }
        sound(p, SoundEvents.NOTE_BLOCK_HARP.value(), 0.8F);
        if (n == 0) return Outcome.did("a lullaby (no one needed calming)");
        return Outcome.did(n + (n == 1 ? " mob calmed" : " mobs calmed"));
    }

    /** Whom a lullaby calms: hostile and neutral mobs, never a boss or someone's pet. */
    static boolean calms(Mob m) {
        if (m.getType().is(Tags.EntityTypes.BOSSES)) return false;
        if (m instanceof TamableAnimal t && t.isTame()) return false;
        return m instanceof Enemy || m instanceof NeutralMob;
    }

    public static boolean calm(Entity e) {
        return e != null && e.level().getGameTime() < e.getPersistentData().getLong(CALM);
    }

    static Outcome concert(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        int radius = num(u, "radius", c, r), ticks = r.use(u).param(u.kind, "seconds") * 20, hero = r.use(u).param(u.kind, "heroLevel") - 1;
        List<AbstractVillager> crowd = p.level().getEntitiesOfClass(AbstractVillager.class, p.getBoundingBox().inflate(radius),
                v -> v.isAlive() && v.distanceToSqr(p) <= (double) radius * radius);
        if (crowd.isEmpty()) return Outcome.no("No villagers within " + radius + " blocks to play for");
        int n = 0;
        for (LivingEntity e : friends(p, radius, false)) {
            if (!(e instanceof Player pl)) continue;
            pl.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, ticks, hero));
            n++;
        }
        for (AbstractVillager v : crowd) p.serverLevel().sendParticles(ParticleTypes.NOTE, v.getX(), v.getY() + v.getBbHeight() + 0.3, v.getZ(), 1, 0, 0, 0, 0.5);
        sound(p, SoundEvents.NOTE_BLOCK_HARP.value(), 1.0F);
        return Outcome.did(crowd.size() + (crowd.size() == 1 ? " villager" : " villagers") + " listened; Hero of the Village for " + (n <= 1 ? "you" : n + " players"));
    }

    static Outcome repair(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        ItemStack s = p.getMainHandItem();
        if (s.isEmpty() || !s.isDamageableItem()) return Outcome.no("Hold a tool, weapon or armor to mend");
        int mend = AngelUses.mend(s.getDamageValue(), s.getMaxDamage(), num(u, "percent", c, r));
        if (mend <= 0) return Outcome.no("It isn't damaged");
        s.setDamageValue(s.getDamageValue() - mend);
        puff(p, ParticleTypes.ENCHANT, 20);
        sound(p, SoundEvents.SMITHING_TABLE_USE, 1.4F);
        return Outcome.did(mend + " durability mended");
    }

    static Outcome cleanse(ServerPlayer p, AngelUses.Use u, AngelUses.Caster c, AngelUses.Rules r) {
        int radius = num(u, "radius", c, r), removed = 0;
        for (LivingEntity e : friends(p, radius, false)) {
            if (!(e instanceof Player pl)) continue;
            for (MobEffectInstance i : new ArrayList<>(pl.getActiveEffects())) {
                if (i.getEffect().value().getCategory() != MobEffectCategory.HARMFUL) continue;
                pl.removeEffect(i.getEffect());
                removed++;
            }
        }
        puff(p, ParticleTypes.TOTEM_OF_UNDYING, 20);
        sound(p, SoundEvents.IRON_TRAPDOOR_OPEN, 0.8F);
        if (removed == 0) return Outcome.did("nothing harmful to unlock");
        return Outcome.did(removed + (removed == 1 ? " harmful effect" : " harmful effects") + " unlocked");
    }

    // ================================================================================================================ events
    /** A calm mob doesn't go after a player, and no mob goes after a disguised one. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (!(target instanceof Player p) || event.getEntity().level().isClientSide()) return;
        if (calm(event.getEntity()) || disguised(p)) event.setCanceled(true);
    }

    /** Hurting a calm mob ends its calm; attacking anything ends a disguise. */
    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide()) return;
        if (calm(e)) e.getPersistentData().remove(CALM);
        if (event.getSource().getEntity() instanceof Player p && disguised(p)) {
            p.getPersistentData().remove(DISGUISE);
            tell(p, "§7Your disguise drops.");
        }
    }
}
