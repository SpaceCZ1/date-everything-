package datealive;

import net.minecraft.client.Minecraft;

/** Opens the Spirit Bed window. CLIENT ONLY: the payload calls this with plain data (the same rule as JournalClient). */
public final class BedClient {
    private BedClient() {}

    public static void open(OpenBedPayload data) {
        Minecraft.getInstance().setScreen(new SpiritBedScreen(data));
    }
}
