package datealive;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * The rules of a conversation with a spirit, and how one is put together.
 *
 * Plain Java with no Minecraft classes, on purpose: the server and the client build the very same conversation from the
 * same few numbers (spirit, stage, a random seed), and the server can replay what the player chose to work out the result
 * itself. The client only ever reports WHICH KIND of answer was picked, never points.
 *
 * How a talk goes: she picks a few exchanges ("beats") from her current stage, asks the first, and after every answer she
 * reacts in her own voice (SpiritVoices) and asks the next.
 *   - good answer     +6    neutral +2    bad -8
 *   - a bad answer costs patience: the second bad answer and she walks away
 *   - a TERRIBLE answer (a bad answer to a beat marked terrible) ends the talk at once and costs -25
 *   - finishing with no bad answer: +3 bonus; every answer good: another +6
 * The spirits Nahemah and Satan are guarded: gains are divided by 3 and losses doubled (like gifts).
 */
public final class ConversationEngine {
    private ConversationEngine() {}

    // =================================================================================================================
    // THE RULES - change these numbers to rebalance conversations
    // =================================================================================================================
    public static final int POINTS_GOOD = 6;
    public static final int POINTS_NEUTRAL = 2;
    public static final int POINTS_BAD = -8;
    public static final int POINTS_TERRIBLE = -25;     // a terrible answer: she ends the talk on the spot
    public static final int BONUS_CLEAN = 3;           // finished the whole talk without one bad answer
    public static final int BONUS_PERFECT = 6;         // ...and every answer was good (on top of the clean bonus)
    public static final int STRIKES = 2;               // this many bad answers and she loses patience and walks away
    public static final long PENDING_TICKS = 12000L;   // a talk that was started has to be finished within 10 minutes

    /** The three kinds of answer. The client sends these numbers, never points. */
    public static final int GOOD = 0;
    public static final int NEUTRAL = 1;
    public static final int BAD = 2;

    /** How many exchanges a talk has at each stage of the relationship. */
    public static int beatsFor(String stage) {
        return switch (stage) {
            case SpiritDialogueBank.CURIOUS, SpiritDialogueBank.FRIENDLY, SpiritDialogueBank.CLOSE, SpiritDialogueBank.BONDED -> 3;
            default -> 2;       // rogue, stranger, ready, strained: short talks
        };
    }

    /** Gains of the guarded spirits are divided by 3 and their losses doubled. Everybody else is unchanged. */
    public static int adjustForSpirit(String spirit, int delta) {
        String id = normalize(spirit);
        if (id.equals("nahemah") || id.equals("satan")) return delta > 0 ? delta / 3 : delta * 2;
        return delta;
    }

    public static String normalize(String spirit) {
        return spirit == null ? "" : spirit.toLowerCase(Locale.ROOT).trim();
    }

    // =================================================================================================================
    // BUILDING A CONVERSATION
    // =================================================================================================================

    /** The beats a spirit can pick from at a stage. A happy sealed spirit also borrows her friendlier chats, so she does not repeat herself. */
    static List<DialogueNode> candidates(String spirit, String stage) {
        List<DialogueNode> list = new ArrayList<>(SpiritDialogueBank.beats(spirit, stage));
        if (stage.equals(SpiritDialogueBank.BONDED)) {
            list.addAll(SpiritDialogueBank.beats(spirit, SpiritDialogueBank.CLOSE));
            list.addAll(SpiritDialogueBank.beats(spirit, SpiritDialogueBank.FRIENDLY));
        }
        return list;
    }

    /**
     * One conversation, ready to play. reactions.get(i)[role] is what she says after answer "role" to beat i.
     * candidateCount: how many beats she could have picked from (for the "already heard" memory).
     */
    public record Conversation(String spirit, String stage, int candidateCount, List<Integer> beatIds,
                               List<DialogueNode> beats, List<String[]> reactions,
                               String walkout, String perfect, String fine, String mixed) {}

    /** Hands out the lines of one list in a shuffled order, starting over when it runs out. */
    private static final class Dealer {
        private final List<String> lines;
        private int next = 0;

        Dealer(List<String> source, Random rnd) {
            this.lines = new ArrayList<>(source);
            Collections.shuffle(this.lines, rnd);
        }

        String next() {
            if (lines.isEmpty()) return "...";
            return lines.get(next++ % lines.size());
        }
    }

    /**
     * Builds the conversation. The same inputs always give the same conversation, on the client and on the server.
     *
     * @param avoidMask bit i set = beat number i of the candidate list was heard recently. Unheard beats are preferred;
     *                  if there are not enough, heard ones fill up.
     */
    public static Conversation build(String spirit, int affection, boolean sealed, long seed, long avoidMask) {
        String id = normalize(spirit);
        String stage = SpiritDialogueBank.stageFor(affection, sealed);
        List<DialogueNode> candidates = candidates(id, stage);
        if (candidates.isEmpty()) candidates = List.of(SpiritDialogueBank.SILENCE);
        int wanted = Math.min(beatsFor(stage), candidates.size());

        Random rnd = new Random(seed);
        List<Integer> fresh = new ArrayList<>();
        List<Integer> heard = new ArrayList<>();
        for (int i = 0; i < candidates.size(); i++) {
            if (((avoidMask >>> i) & 1L) == 0L) fresh.add(i);
            else heard.add(i);
        }
        Collections.shuffle(fresh, rnd);
        Collections.shuffle(heard, rnd);
        List<Integer> order = new ArrayList<>(fresh);
        order.addAll(heard);

        List<Integer> beatIds = new ArrayList<>(order.subList(0, wanted));
        List<DialogueNode> beats = new ArrayList<>();
        for (int beatId : beatIds) beats.add(candidates.get(beatId));

        SpiritVoices.Voice voice = SpiritVoices.of(id);
        Dealer good = new Dealer(voice.good(), rnd);
        Dealer neutral = new Dealer(voice.neutral(), rnd);
        Dealer bad = new Dealer(voice.bad(), rnd);
        List<String[]> reactions = new ArrayList<>();
        for (int i = 0; i < wanted; i++) reactions.add(new String[]{good.next(), neutral.next(), bad.next()});

        return new Conversation(id, stage, candidates.size(), List.copyOf(beatIds), List.copyOf(beats), List.copyOf(reactions),
                new Dealer(voice.walkout(), rnd).next(), new Dealer(voice.perfect(), rnd).next(),
                new Dealer(voice.fine(), rnd).next(), new Dealer(voice.mixed(), rnd).next());
    }

    // =================================================================================================================
    // PLAYING A CONVERSATION
    // =================================================================================================================

    /**
     * What one answer did.
     * reaction: what she says back (the walk-out line if she leaves). closing: her last line when the talk ends normally.
     */
    public record Outcome(int role, int points, boolean terrible, String reaction, boolean ended, String closing) {}

    /** One playthrough. The screen plays it live; the server replays the player's choices through the same code. */
    public static final class Run {
        private final Conversation conv;
        private int answered, good, neutral, bad, points;
        private boolean walkedOut, hitTerrible;

        public Run(Conversation conv) {
            this.conv = conv;
        }

        public Conversation conversation() { return conv; }
        public int answered() { return answered; }
        public int good() { return good; }
        public int neutral() { return neutral; }
        public int bad() { return bad; }
        public int points() { return points; }
        public boolean walkedOut() { return walkedOut; }
        public boolean terribleHit() { return hitTerrible; }

        /** Over: she walked away, or every beat was answered. */
        public boolean finished() { return walkedOut || answered >= conv.beats().size(); }

        /** Every beat answered and she did not walk away. */
        public boolean completed() { return !walkedOut && answered >= conv.beats().size(); }

        /** The beat she is asking now, or null when the talk is over. */
        public DialogueNode current() { return finished() ? null : conv.beats().get(answered); }

        public int patienceLeft() { return Math.max(0, STRIKES - bad); }

        /** Bonuses only count for a talk that was finished. */
        public int bonus() {
            if (!completed()) return 0;
            int b = 0;
            if (bad == 0) b += BONUS_CLEAN;
            if (good == conv.beats().size()) b += BONUS_PERFECT;
            return b;
        }

        /** The affection change this talk is worth right now (guarded spirits already taken into account). */
        public int delta() { return adjustForSpirit(conv.spirit(), points + bonus()); }

        public Outcome answer(int role) {
            if (finished()) throw new IllegalStateException("the conversation is over");
            if (role < GOOD || role > BAD) throw new IllegalArgumentException("unknown answer " + role);

            DialogueNode beat = conv.beats().get(answered);
            String[] lines = conv.reactions().get(answered);
            answered++;

            boolean terrible = role == BAD && beat.terribleBad();
            int pts = role == GOOD ? POINTS_GOOD : role == NEUTRAL ? POINTS_NEUTRAL : (terrible ? POINTS_TERRIBLE : POINTS_BAD);
            points += pts;
            if (role == GOOD) good++;
            else if (role == NEUTRAL) neutral++;
            else bad++;

            if (terrible || bad >= STRIKES) {                 // she has had enough
                walkedOut = true;
                hitTerrible = terrible;
                return new Outcome(role, pts, terrible, conv.walkout(), true, null);
            }
            if (answered >= conv.beats().size()) {            // the last beat: she wraps up
                String closing = bad > 0 ? conv.mixed() : (good == conv.beats().size() ? conv.perfect() : conv.fine());
                return new Outcome(role, pts, false, lines[role], true, closing);
            }
            return new Outcome(role, pts, false, lines[role], false, null);
        }
    }

    // =================================================================================================================
    // SETTLING A CONVERSATION (server side)
    // =================================================================================================================

    /** What the server remembers about a talk it started. */
    public record Pending(int targetId, String spirit, int affection, boolean sealed, long seed, long avoidMask, long startTick) {}

    /**
     * The verdict on what the player reported. problem == null means it is valid. cancelled: nothing was answered, so
     * nothing happens (and no waiting time starts).
     */
    public record Settlement(String problem, boolean cancelled, String stage, int answered, int good, int neutral, int bad,
                             boolean completed, boolean walkedOut, boolean terrible, int points, int delta, long newSeenMask) {
        public boolean valid() { return problem == null; }
    }

    private static Settlement invalid(String why) {
        return new Settlement(why, false, "", 0, 0, 0, 0, false, false, false, 0, 0, 0L);
    }

    /**
     * Replays the player's choices through the same rules and says what it was worth. Nothing the client says can be
     * worth more than a real playthrough.
     */
    public static Settlement settle(Pending p, int claimedTarget, int[] choices, long now) {
        if (claimedTarget != p.targetId()) return invalid("that is not the spirit you started talking to");
        if (now < p.startTick() || now - p.startTick() > PENDING_TICKS) return invalid("the conversation has expired");
        if (choices == null) return invalid("no answers sent");

        Conversation conv = build(p.spirit(), p.affection(), p.sealed(), p.seed(), p.avoidMask());
        if (choices.length > conv.beats().size()) return invalid("more answers than the conversation has");

        Run run = new Run(conv);
        long seen = p.avoidMask();
        for (int role : choices) {
            if (role < GOOD || role > BAD) return invalid("unknown answer");
            if (run.finished()) return invalid("answered after the conversation ended");
            seen |= 1L << conv.beatIds().get(run.answered());
            run.answer(role);
        }

        // once she has said everything there is to say, start the memory over
        long all = conv.candidateCount() >= 64 ? -1L : (1L << conv.candidateCount()) - 1L;
        if ((seen & all) == all) seen = 0L;

        return new Settlement(null, choices.length == 0, conv.stage(), run.answered(), run.good(), run.neutral(), run.bad(),
                run.completed(), run.walkedOut(), run.terribleHit(), run.points() + run.bonus(), run.delta(), seen);
    }
}
