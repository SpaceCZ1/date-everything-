package datealive;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Each player's gender and body (docs/43; the rules are in PlayerGender): asking on the first join, /datealive gender,
 * keeping her choice (checked), and how the mod speaks of her and what her model is (the rest of the mod asks here).
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class GenderService {
    private GenderService() {}

    public static String gender(Player p) {
        return p.getData(DateALiveMod.GENDER);
    }

    /** A Spirit transformed (not a Sealer): a girl while it lasts, if the server says so. */
    public static boolean spiritNow(Player p) {
        return p.getData(DateALiveMod.IS_TRANSFORMED) && p.getData(DateALiveMod.SEALED_SPIRITS).isEmpty()
                && !"none".equals(p.getData(DateALiveMod.SPIRIT_TYPE));
    }

    /** How the mod speaks of her now (he, she, they). */
    public static PlayerGender.Kind addressed(Player p) {
        return PlayerGender.addressed(gender(p), spiritNow(p), DateALiveConfig.genderRules());
    }

    /** Whether her model is feminine now. */
    public static boolean feminine(Player p) {
        return PlayerGender.feminine(gender(p), p.getData(DateALiveMod.BODY), spiritNow(p), DateALiveConfig.genderRules());
    }

    /** For the AI ("Kurumi is a woman (she/her)."; "" when she hasn't chosen). */
    public static String aiLine(Player p) {
        return PlayerGender.aiLine(p.getName().getString(), gender(p));
    }

    /** Her choice, keeping her sliders as they are (the Female Gender Mod's menu). */
    public static String choose(ServerPlayer p, String gender, String body, int chest) {
        return choose(p, gender, body, chest, p.getData(DateALiveMod.SHAPE));
    }

    /**
     * Her choice (the screen's, or the Female Gender Mod's menu's) and her sliders. Returns why not, or null. With changing
     * switched off, her gender and body stay as they are (the first choice is always hers), but the sliders are hers to move.
     */
    public static String choose(ServerPlayer p, String gender, String body, int chest, String shape) {
        if (!PlayerGender.chosen(gender)) return "Male, Female or Other.";
        PlayerGender.Rules r = DateALiveConfig.genderRules();
        boolean had = PlayerGender.chosen(gender(p));
        String newBody = PlayerGender.body(gender, body);
        BodyShape.Shape s = BodyShape.shape(chest, shape);
        boolean sameWho = had && gender.equals(gender(p)) && newBody.equals(p.getData(DateALiveMod.BODY));
        boolean sameShape = s.size() == p.getData(DateALiveMod.CHEST) && s.rest().equals(BodyShape.shape(p.getData(DateALiveMod.CHEST), p.getData(DateALiveMod.SHAPE)).rest())
                && !p.getData(DateALiveMod.SHAPE).isEmpty();
        if (sameWho && sameShape) return null;
        if (had && !sameWho && !r.allowChange()) {
            p.displayClientMessage(Component.literal("§cChanging it is switched off on this server."), true);
            return "Changing it is switched off on this server.";
        }
        p.setData(DateALiveMod.GENDER, gender);
        p.setData(DateALiveMod.BODY, newBody);
        p.setData(DateALiveMod.CHEST, s.size());
        p.setData(DateALiveMod.SHAPE, s.rest());
        p.displayClientMessage(Component.literal("§d" + (sameWho ? "Your shape is saved." : PlayerGender.chosenLine(gender, newBody))), true);
        return null;
    }

    /** Asked on the first join (a player who hasn't chosen yet). */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && !PlayerGender.chosen(gender(p)) && DateALiveConfig.genderRules().askOnJoin()) {
            PacketDistributor.sendToPlayer(p, new OpenGenderPayload(true));
        }
    }

    /** /datealive gender: the screen again (with changing switched off, its gender row is locked: the sliders still move). */
    static int open(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new OpenGenderPayload(!PlayerGender.chosen(gender(p))));
        return 1;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("datealive").then(Commands.literal("gender")
                .executes(c -> open(c.getSource().getPlayerOrException()))));
    }
}
