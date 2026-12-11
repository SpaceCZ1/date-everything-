package datealive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The settings on the player's side (docs/40): opening the screen, sending changes, and following changes as they happen.
 * Client only.
 */
public final class SettingsClient {
    private SettingsClient() {}

    /** The server said: open the screen. */
    public static void open(OpenSettingsPayload p) {
        Minecraft.getInstance().setScreen(new SettingsScreen(p.canEdit(), p.status()));
    }

    /** A change for the server to check and make. */
    public static void send(String path, String value, boolean reset) {
        PacketDistributor.sendToServer(new SetSettingPayload(path, value, reset));
    }

    /**
     * A setting changed (or hers couldn't be). A player on another computer takes it into her copy of the server's settings at
     * once (in single player, the server's copy is hers). The screen, if open, says so.
     */
    public static void changed(SettingChangedPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (!p.failed() && mc.getSingleplayerServer() == null) {
            ConfigEdit.Setting s = SettingsIndex.find(p.path());
            if (s != null) {
                ConfigEdit.Result r = ConfigEdit.parse(s, p.value());
                if (r.ok()) SettingsIndex.set(p.path(), r.value());
            }
        }
        if (mc.screen instanceof SettingsScreen screen) screen.changed(p);
        else if (p.failed() && mc.player != null) mc.player.displayClientMessage(Component.literal("§c" + p.error()), false);
    }

    /** A setting's name: from the language file (datealive.configuration.<name>, as NeoForge's own screen looks for), else made from it. */
    public static String label(ConfigEdit.Setting s) {
        String key = "datealive.configuration." + s.name();
        return I18n.exists(key) ? I18n.get(key) : ConfigEdit.label(s.name());
    }

    /**
     * The Mods list's Config button: NeoForge's own settings screen for the three files. Not with Configured installed: it
     * makes a screen for every mod, this one included, and a mod's own registration would hide it.
     */
    public static void registerConfigScreen(ModContainer container) {
        if (!ModList.get().isLoaded("configured")) container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
