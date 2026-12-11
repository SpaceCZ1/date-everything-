package datealive;

import net.minecraft.client.Minecraft;

import java.util.List;

/** Opens the Spirit Journal. CLIENT ONLY (the payload calls it with plain data). */
public final class JournalClient {
    private JournalClient() {}

    public static void open(List<JournalEntry.View> entries, String alert) {
        Minecraft mc = Minecraft.getInstance();
        SpiritJournalScreen screen = new SpiritJournalScreen(entries, alert);
        // a refresh (after switching a job, sending her home...) keeps the spirit you were looking at
        if (mc.screen instanceof SpiritJournalScreen old) screen.keep(old.selectedUuid(), old.scroll());
        mc.setScreen(screen);
    }
}
