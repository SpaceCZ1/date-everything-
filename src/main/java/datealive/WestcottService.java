package datealive;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.List;
import java.util.UUID;

/**
 * Isaac Westcott in the world (docs/37): he wakes when someone who hasn't beaten him walks up to his throne in DEM's Hidden
 * Lunar Ark; his fall gives each player who hurt him (and hadn't beaten him) a Sovereign Crystal, once ever; what the two gifts
 * it crafts into do once bound (asked by NeuralService and SpiritProgress); /westcott for operators.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class WestcottService {
    private WestcottService() {}

    /** His summons are marked: they drop nothing. */
    static final String SUMMONED = "datealive_westcott_summon";

    public static boolean fightOn(net.minecraft.world.level.Level level) {
        return level.getGameRules().getBoolean(DateALiveMod.WESTCOTT_RULE);
    }

    /** Her gifts (Westcott.Gift's bits). */
    public static int gifts(Player p) {
        return p == null ? 0 : p.getData(DateALiveMod.SOVEREIGN_GIFTS);
    }

    // ================================================================================================================ waking him
    /** Westcott, if he's up near this throne. */
    public static WestcottEntity awake(ServerLevel level, BlockPos throne) {
        double r = Math.max(8, DateALiveConfig.westcottRules().arenaRange()) + 16;
        List<WestcottEntity> l = level.getEntitiesOfClass(WestcottEntity.class, new AABB(throne).inflate(r), WestcottEntity::isAlive);
        return l.isEmpty() ? null : l.get(0);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer sp) || sp.tickCount % 10 != 0 || !(sp.level() instanceof ServerLevel l) || !MoonService.onMoon(l)) return;
        if (sp.isSpectator() || sp.isCreative() || l.getServer() == null) return;
        BlockPos throne = MoonService.throne(l);
        double d = Math.sqrt(sp.distanceToSqr(throne.getX() + 0.5, throne.getY(), throne.getZ() + 0.5));
        if (d > 20) return;
        if (!Westcott.wakes(fightOn(l), WestcottData.get(l.getServer()).beaten(sp.getUUID()), awake(l, throne) != null, d, DateALiveConfig.westcottRules())) return;
        wake(l, throne, sp);
    }

    /** He rises from his throne, after her. */
    public static WestcottEntity wake(ServerLevel level, BlockPos throne, ServerPlayer by) {
        WestcottEntity w = DateALiveMod.WESTCOTT.get().create(level);
        if (w == null) return null;
        w.moveTo(throne.getX() + 0.5, throne.getY(), throne.getZ() + 0.5, 0F, 0F);
        w.finalizeSpawn(level, level.getCurrentDifficultyAt(throne), MobSpawnType.EVENT, null);
        w.rise(throne);
        w.setTarget(by);
        level.addFreshEntity(w);
        level.sendParticles(ParticleTypes.SQUID_INK, throne.getX() + 0.5, throne.getY() + 1, throne.getZ() + 0.5, 120, 1.0, 1.5, 1.0, 0.1);
        level.playSound(null, throne, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 2.0F, 0.7F);
        w.say("§4✦ Isaac Westcott rises from the throne. §7\"So Ratatoskr's little hope has come all this way. Let's see what it's worth.\"");
        w.say("§4Westcott: §f" + Westcott.Phase.DIRECTOR.line);
        ModAdvancements.award(by, "westcott_woken");
        return w;
    }

    // ================================================================================================================ his fall
    /** He's fallen: each player who hurt him and hadn't beaten him gets a Sovereign Crystal (and their one win). */
    public static void fallen(ServerLevel level, WestcottEntity w) {
        if (level.getServer() == null) return;
        WestcottData data = WestcottData.get(level.getServer());
        for (UUID id : Westcott.rewarded(w.hurtBy, data.all())) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p == null) continue;                                     // gone: no win, she can try again
            data.win(id);
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(DateALiveMod.SOVEREIGN_CRYSTAL.get()));
            ModAdvancements.award(p, "westcott_defeated");
            p.displayClientMessage(Component.literal("§6✦ Isaac Westcott has fallen. §7What's left of Beelzebub's power settles into a Sovereign Crystal in your hands."), false);
        }
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("§4[System] §fThe Demon King Sovereign has fallen on the Moon."), false);
        level.sendParticles(ParticleTypes.END_ROD, w.getX(), w.getY() + 1, w.getZ(), 200, 1.5, 2.0, 1.5, 0.2);
    }

    /** His summons drop nothing. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity().getPersistentData().getBoolean(SUMMONED)) event.setCanceled(true);
    }

    // ================================================================================================================ the gifts
    /** Binds a gift to her: false (and she's told why) if she has it already. */
    public static boolean bind(ServerPlayer p, Westcott.Gift g) {
        int gifts = gifts(p);
        String why = Westcott.bindRefusal(gifts, g);
        if (why != null) {
            p.displayClientMessage(Component.literal("§c" + why), true);
            return false;
        }
        p.setData(DateALiveMod.SOVEREIGN_GIFTS, Westcott.with(gifts, g));
        if (g == Westcott.Gift.ZERO_STRAIN) NeuralService.setStrain(p, 0);
        p.displayClientMessage(Component.literal(g.bound), false);
        ModAdvancements.award(p, g == Westcott.Gift.ZERO_STRAIN ? "zero_strain" : "sephira_catalyst");
        if (p.level() instanceof ServerLevel sl) {
            sl.sendParticles(g == Westcott.Gift.ZERO_STRAIN ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 60, 0.5, 0.9, 0.5, 0.1);
            sl.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2F, 1.2F);
        }
        return true;
    }

    // ================================================================================================================ /westcott
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("westcott").requires(s -> s.hasPermission(2))
                .then(Commands.literal("forget").then(Commands.argument("player", EntityArgument.player()).executes(WestcottService::forget)))
                .then(Commands.literal("gifts").then(Commands.argument("player", EntityArgument.player()).executes(WestcottService::show))));
    }

    static int forget(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        boolean was = WestcottData.get(c.getSource().getServer()).forget(p.getUUID());
        c.getSource().sendSuccess(() -> Component.literal(was ? p.getName().getString() + " can face Westcott again." : p.getName().getString() + " hadn't beaten him."), true);
        return was ? 1 : 0;
    }

    static int show(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        int g = gifts(p);
        String s = p.getName().getString() + ": " + (WestcottData.get(c.getSource().getServer()).beaten(p.getUUID()) ? "has beaten Westcott" : "hasn't beaten Westcott")
                + "; Zero-Strain Core " + (Westcott.has(g, Westcott.Gift.ZERO_STRAIN) ? "bound" : "no") + "; Sephira Catalyst " + (Westcott.has(g, Westcott.Gift.CATALYST) ? "bound" : "no")
                + "; third Sephira " + p.getData(DateALiveMod.TERTIARY_SPIRIT_TYPE) + ".";
        c.getSource().sendSuccess(() -> Component.literal(s), false);
        return 1;
    }
}
