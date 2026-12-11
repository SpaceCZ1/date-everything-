package datealive;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * What the journal knows about one spirit, for one player. Kept on the server (SpiritJournal saves it with the world)
 * and refreshed whenever the spirit is nearby. Plain Java.
 */
public final class JournalEntry {
    public static final int MAX_NOTES = 8;
    public static final int MAX_MEMORIES = DateEventService.MAX_MEMORIES;

    public final UUID spirit;
    public String name = "", personality = "", identity = "", status = "wild", dimension = "minecraft:overworld";
    public String lovedGift = "", lastDatePlace = "";
    public int affection, good, neutral, bad, walkouts, gifts, dates;
    public boolean sealedByYou;
    public double x, y, z;
    public long firstMet, lastSeen, lastSummon;
    public final List<String> notes = new ArrayList<>();
    /** Shared memories: date events, a raid you fought off, the day you brought her back. */
    public final List<String> memories = new ArrayList<>();
    /** Her Spirit Bed ("bed at 120, 64, -30 · wanders 12 blocks · now: farming"), or "". */
    public String home = "";
    /** Where the AST hold her ("the AST camp at X: 120, Z: -340"), or "". */
    public String heldAt = "";
    /** Her 3 jobs, one line each ("FARMING|Farming|✔ 12 crops|0", see SpiritHome.jobLines). */
    public final List<String> jobLines = new ArrayList<>();
    /** Jobs you switched off for her (Job names). Your choice, so it is kept here and copied onto her. */
    public final Set<String> jobsOff = new LinkedHashSet<>();
    /** She has a bed but is out (with you): the journal offers "Send home". */
    public boolean canSendHome;

    public JournalEntry(UUID spirit) {
        this.spirit = spirit;
    }

    /** What the journal screen shows for one spirit (everything already turned into text). */
    public record View(String uuid, String name, String personality, String power, String status, int affection, String stage,
                       boolean sealedByYou, String where, int metDay, int seenDay, int good, int neutral, int bad, int walkouts,
                       int gifts, String lovedGift, int dates, String lastDatePlace, int summonWait, String dateInfo,
                       List<String> notes, List<String> memories, String home, List<String> jobs, boolean canSendHome) {}

    /**
     * @param now            current game time
     * @param summonCooldown ticks between summons
     * @param dateInfo       e.g. "Taking her to a flower field (8 min left)", or ""
     */
    public View view(long now, int summonCooldown, String dateInfo) {
        boolean sealed = status.equals("sealed");
        String stage = switch (status) {
            case "gone" -> "Gone";
            case "demon king" -> "Demon King";
            case "rogue" -> "Rogue";
            case "captured" -> "Captured";
            default -> stageLabel(SpiritDialogueBank.stageFor(affection, sealed));
        };
        int wait = lastSummon == 0 ? 0 : (int) Math.max(0, lastSummon + summonCooldown - now);
        return new View(spirit.toString(), name, SpiritPersonas.personality(personality).label(), SpiritPersonas.powerLabel(identity),
                status, affection, stage, sealedByYou, status.equals("captured") && !heldAt.isEmpty() ? heldAt : where(), day(firstMet), day(lastSeen), good, neutral, bad, walkouts,
                gifts, lovedGift, dates, lastDatePlace, sealedByYou && sealed ? wait : 0, dateInfo == null ? "" : dateInfo, List.copyOf(notes),
                List.copyOf(memories), home, sealedByYou ? List.copyOf(jobLines) : List.of(), sealedByYou && canSendHome);
    }

    /** "Overworld  120, 64, -40". */
    public String where() {
        String dim = dimension.replace("minecraft:", "");
        dim = switch (dim) {
            case "overworld" -> "Overworld";
            case "the_nether" -> "Nether";
            case "the_end" -> "The End";
            default -> dim.replace('_', ' ');
        };
        return String.format(Locale.ROOT, "%s  %d, %d, %d", dim, (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
    }

    /** Minecraft day number (day 1 is the first). */
    public static int day(long tick) {
        return (int) (tick / 24000L) + 1;
    }

    public static String stageLabel(String stage) {
        return switch (stage) {
            case SpiritDialogueBank.ROGUE -> "Hostile";
            case SpiritDialogueBank.STRANGER -> "Stranger";
            case SpiritDialogueBank.CURIOUS -> "Curious";
            case SpiritDialogueBank.FRIENDLY -> "Friends";
            case SpiritDialogueBank.CLOSE -> "Close";
            case SpiritDialogueBank.READY -> "Ready to be sealed";
            case SpiritDialogueBank.STRAINED -> "Feeling neglected";
            case SpiritDialogueBank.BONDED -> "Bonded";
            default -> stage;
        };
    }
}
