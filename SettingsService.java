package datealive;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Changing the server settings in game (docs/40): the settings screen (opened with /datealive settings) and /datealive
 * config, difficulty and compat. Operators (and the host of a single-player world) can change them; anyone can look. A change
 * is checked, set, saved to the file, sent to every player, and applied to enemies already about when it's a difficulty or
 * power setting. Configured and the file work as before: this changes nothing about them.
 */
@EventBusSubscriber(modid = DateALiveMod.MODID)
public final class SettingsService {
    private SettingsService() {}

    static final Logger LOGGER = LogUtils.getLogger();

    /** What came of a change: the line to show. */
    public record Outcome(boolean ok, String message) {
        static Outcome bad(String why) {
            return new Outcome(false, why);
        }
    }

    /** Whether she may change server settings: an operator, or the host of a single-player world. */
    public static boolean canEdit(ServerPlayer p) {
        MinecraftServer s = p.getServer();
        return s != null && (p.hasPermissions(2) || s.isSingleplayerOwner(p.getGameProfile()));
    }

    /** Opens the screen for her (to look; to change things if she may). */
    public static void open(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new OpenSettingsPayload(canEdit(p), Compat.status(p.getServer())));
    }

    /** A change asked for from the screen. */
    public static void request(ServerPlayer p, SetSettingPayload m) {
        String who = p.getGameProfile().getName();
        Outcome o = canEdit(p) ? change(p.getServer(), who, m.path(), m.value(), m.reset()) : Outcome.bad("Only operators can change settings.");
        if (!o.ok()) PacketDistributor.sendToPlayer(p, new SettingChangedPayload(m.path(), "", who, o.message()));
    }

    /** A setting's name for people. */
    static String label(ConfigEdit.Setting s) {
        return s.section() + " › " + ConfigEdit.label(s.name());
    }

    /**
     * Changes a setting: the value checked (or its default, to reset), set, saved, sent to every player; enemies about updated
     * when it's a [difficulty], [compat] or [tensura] setting. Server thread.
     */
    public static Outcome change(MinecraftServer server, String who, String path, String text, boolean reset) {
        ConfigEdit.Setting s = SettingsIndex.find(path);
        if (s == null) return Outcome.bad("There's no setting " + path + ".");
        Object value;
        if (reset) value = s.defaultValue();
        else {
            ConfigEdit.Result r = ConfigEdit.parse(s, text);
            if (!r.ok()) return Outcome.bad(label(s) + ": " + r.error() + ".");
            value = r.value();
        }
        if (!SettingsIndex.accepts(path, value)) return Outcome.bad(label(s) + ": not a value it takes.");
        Object before = SettingsIndex.current(path);
        if (!SettingsIndex.set(path, value)) return Outcome.bad("The server settings aren't loaded yet.");
        DateALiveConfig.SERVER_SPEC.save();
        String edit = ConfigEdit.edit(value);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) PacketDistributor.sendToPlayer(p, new SettingChangedPayload(path, edit, who, ""));
        if (path.startsWith("difficulty.") || path.startsWith("compat.") || path.startsWith("tensura.")) DifficultyService.refreshAll(server);
        LOGGER.info("{} set {} to {} (was {})", who, path, ConfigEdit.show(value), ConfigEdit.show(before));
        return new Outcome(true, label(s) + ": " + ConfigEdit.show(value) + (ConfigEdit.same(before, value) ? " (as it was)" : " (was " + ConfigEdit.show(before) + ")"));
    }

    // =================================================================================================================
    // THE COMMAND
    // =================================================================================================================

    /** A setting described: its value, default, range, choices, comment. */
    public static List<String> describe(String path) {
        ConfigEdit.Setting s = SettingsIndex.find(path);
        if (s == null) return List.of("There's no setting " + path + ".");
        List<String> out = new ArrayList<>();
        out.add(path + " = " + ConfigEdit.show(SettingsIndex.current(path)));
        String more = "default " + ConfigEdit.show(s.defaultValue());
        if (s.min() != null && s.max() != null) more += ", " + ConfigEdit.show(s.kind() == ConfigEdit.Kind.DOUBLE ? s.min() : (Object) s.min().longValue())
                + " to " + ConfigEdit.show(s.kind() == ConfigEdit.Kind.DOUBLE ? s.max() : (Object) s.max().longValue());
        if (!s.choices().isEmpty()) more += "; " + String.join(", ", s.choices());
        out.add("  (" + more + ")");
        if (!s.comment().isBlank()) out.add("  " + s.comment().replace('\n', ' '));
        return out;
    }

    /** Settings matching the words (at most max), with their values. */
    public static List<String> find(String query, int max) {
        List<ConfigEdit.Setting> found = ConfigEdit.search(SettingsIndex.all(), query, s -> ConfigEdit.label(s.name()));
        List<String> out = new ArrayList<>();
        for (int i = 0; i < found.size() && i < max; i++) out.add(found.get(i).path() + " = " + ConfigEdit.show(SettingsIndex.current(found.get(i).path())));
        if (found.isEmpty()) out.add("No setting matches \"" + query + "\".");
        else if (found.size() > max) out.add("... and " + (found.size() - max) + " more.");
        return out;
    }

    /** The difficulty now: the preset and each category's share. */
    public static List<String> difficulty() {
        Difficulty.Rules r = DateALiveConfig.difficultyRules();
        List<String> out = new ArrayList<>();
        out.add("Difficulty: " + r.preset().label() + (Difficulty.neutral(r) ? " (nothing changed)" : ""));
        for (Difficulty.Category c : Difficulty.Category.values())
            out.add("  " + c.label + ": " + Difficulty.percent(r, c) + "%" + (r.adjust(c) != 100 ? " (adjusted " + r.adjust(c) + "%)" : ""));
        return out;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("datealive")
                .then(Commands.literal("settings").executes(c -> {
                    open(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("config").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("get").then(Commands.argument("path", StringArgumentType.word()).suggests(SettingsService::paths)
                                .executes(c -> lines(c, describe(StringArgumentType.getString(c, "path"))))))
                        .then(Commands.literal("set").then(Commands.argument("path", StringArgumentType.word()).suggests(SettingsService::paths)
                                .then(Commands.argument("value", StringArgumentType.greedyString())
                                        .executes(c -> outcome(c, change(c.getSource().getServer(), c.getSource().getTextName(),
                                                StringArgumentType.getString(c, "path"), StringArgumentType.getString(c, "value"), false))))))
                        .then(Commands.literal("reset").then(Commands.argument("path", StringArgumentType.word()).suggests(SettingsService::paths)
                                .executes(c -> outcome(c, change(c.getSource().getServer(), c.getSource().getTextName(), StringArgumentType.getString(c, "path"), "", true)))))
                        .then(Commands.literal("find").then(Commands.argument("words", StringArgumentType.greedyString())
                                .executes(c -> lines(c, find(StringArgumentType.getString(c, "words"), 20))))))
                .then(Commands.literal("difficulty").requires(s -> s.hasPermission(2))
                        .executes(c -> lines(c, difficulty()))
                        .then(Commands.argument("preset", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(Difficulty.Preset.values()).map(p -> p.name().toLowerCase(java.util.Locale.ROOT)), b))
                                .executes(c -> outcome(c, change(c.getSource().getServer(), c.getSource().getTextName(), "difficulty.preset",
                                        StringArgumentType.getString(c, "preset"), false)))))
                .then(Commands.literal("compat").requires(s -> s.hasPermission(2))
                        .executes(c -> lines(c, Compat.status(c.getSource().getServer())))));
    }

    static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> paths(CommandContext<CommandSourceStack> c,
                                                                                                  com.mojang.brigadier.suggestion.SuggestionsBuilder b) {
        return SharedSuggestionProvider.suggest(SettingsIndex.all().stream().map(ConfigEdit.Setting::path), b);
    }

    static int lines(CommandContext<CommandSourceStack> c, List<String> lines) {
        for (String l : lines) c.getSource().sendSuccess(() -> Component.literal(l), false);
        return lines.size();
    }

    static int outcome(CommandContext<CommandSourceStack> c, Outcome o) throws CommandSyntaxException {
        if (o.ok()) c.getSource().sendSuccess(() -> Component.literal(o.message()), true);
        else c.getSource().sendFailure(Component.literal(o.message()));
        return o.ok() ? 1 : 0;
    }
}
