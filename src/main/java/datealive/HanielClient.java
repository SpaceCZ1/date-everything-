package datealive;

import net.minecraft.client.Minecraft;

/**
 * Opens the Haniel menus. CLIENT ONLY.
 *
 * FIX: this used to be written straight into the payload class in HanielMagicSystem. That class is also loaded on a
 * dedicated server, and Java checks every method of a class when it loads it, which needs the Screen classes - and the
 * server does not have them. Result: the dedicated server crashed. Now the payload only calls this class with a plain number,
 * so a server never has to look at it.
 */
public final class HanielClient {
    private HanielClient() {}

    public static void openMenu(int menuType) {
        Minecraft.getInstance().setScreen(menuType == 0 ? new HanielMagicSystem.HanielMimicScreen() : new HanielMagicSystem.HanielMorphScreen());
    }
}
