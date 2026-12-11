package datealive;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server side of speech bubbles: puts a line over a spirit's head for everyone nearby. */
public final class SpeechBubbles {
    private SpeechBubbles() {}

    /** Shown while the AI writes her line. */
    public static final String THINKING = "...";

    public static void say(LivingEntity spirit, String text) {
        String t = SpiritReply.cleanLine(text, 300);
        if (t.isEmpty()) return;
        send(spirit, t, durationFor(t));
    }

    /** "..." over her head until her line arrives (at most 10 seconds). */
    public static void thinking(LivingEntity spirit) {
        send(spirit, THINKING, 200);
    }

    /** 3 seconds plus a little per letter, at most 12 seconds. */
    public static int durationFor(String text) {
        return Math.min(240, 60 + text.length() * 2);
    }

    private static void send(LivingEntity spirit, String text, int ticks) {
        PacketDistributor.sendToPlayersTrackingEntity(spirit, new SpeechBubblePayload(spirit.getId(), text, ticks));
    }
}
