package datealive;

/**
 * Starting and finishing a conversation, as far as bookkeeping goes: what the server remembers about a talk that is under
 * way (kept on the player), and what changes on the spirit when it ends.
 *
 * Plain Java over a small Store interface (TagStore wraps Minecraft's NBT) so every rule here can be tested without the
 * game. The Minecraft side (finding the spirit, checking she is close enough, messages, particles) lives in the three
 * payload classes.
 */
public final class ConversationService {
    private ConversationService() {}

    /** Somewhere to keep named numbers and text: in the game an NBT tag, in tests a map. */
    public interface Store {
        int getInt(String key);
        void putInt(String key, int value);
        long getLong(String key);
        void putLong(String key, long value);
        boolean getBoolean(String key);
        void putBoolean(String key, boolean value);
        String getString(String key);
        void putString(String key, String value);
        void remove(String key);
    }

    // ---- kept on the SPIRIT (the first five existed before conversations did) -------------------------------------
    public static final String AFFECTION = "spirit_affection";
    public static final String IS_SEALED = "is_sealed";
    public static final String IDENTITY = "spirit_identity";
    public static final String FAVORITE = "npc_favorite_item";
    public static final String LAST_TALK = "last_dialogue_time";
    public static final String LIFE_GOOD = "talk_good";               // how many good / neutral / bad answers you have
    public static final String LIFE_NEUTRAL = "talk_neutral";         // given this spirit over all your talks
    public static final String LIFE_BAD = "talk_bad";
    public static final String LIFE_WALKOUTS = "talk_walkouts";       // how often she walked away
    public static final String SEEN_PREFIX = "conv_seen_";            // + stage: which beats she said recently

    // ---- kept on the PLAYER while a talk is under way (one at a time) ----------------------------------------------
    static final String P_ACTIVE = "conv_active";
    static final String P_TARGET = "conv_target";
    static final String P_SPIRIT = "conv_spirit";
    static final String P_AFFECTION = "conv_affection";
    static final String P_SEALED = "conv_sealed";
    static final String P_SEED = "conv_seed";
    static final String P_AVOID = "conv_avoid";
    static final String P_TICK = "conv_tick";

    /** The answer to "can we start?". refusal == null means yes, and the rest tells the client how to build the same talk. */
    public record Started(String refusal, int targetId, String identity, int affection, boolean sealed, String favoriteItem,
                          long seed, long avoidMask, int lifeGood, int lifeNeutral, int lifeBad) {
        public boolean ok() { return refusal == null; }
    }

    /**
     * Starts a talk. The caller has already checked that she can be talked to and is close enough.
     *
     * @param talkWaitTicks how long until she will talk again (0 = now); the caller works it out with PayloadChecks
     */
    public static Started start(Store spirit, Store player, int targetId, long now, long seed, int talkWaitTicks) {
        if (talkWaitTicks > 0) {
            return new Started("She needs a little more time before you can talk again.", targetId, "", 0, false, "", 0L, 0L, 0, 0, 0);
        }
        String identity = spirit.getString(IDENTITY);
        if (identity.isEmpty()) identity = "sandalphon";
        int affection = spirit.getInt(AFFECTION);
        boolean sealed = spirit.getBoolean(IS_SEALED);
        String stage = SpiritDialogueBank.stageFor(affection, sealed);
        long avoid = spirit.getLong(SEEN_PREFIX + stage);
        String favorite = spirit.getString(FAVORITE);
        if (favorite.isEmpty()) favorite = "minecraft:bread";

        // remember it, so that what comes back can be checked against it
        player.putBoolean(P_ACTIVE, true);
        player.putInt(P_TARGET, targetId);
        player.putString(P_SPIRIT, identity);
        player.putInt(P_AFFECTION, affection);
        player.putBoolean(P_SEALED, sealed);
        player.putLong(P_SEED, seed);
        player.putLong(P_AVOID, avoid);
        player.putLong(P_TICK, now);

        return new Started(null, targetId, identity, affection, sealed, favorite, seed, avoid,
                spirit.getInt(LIFE_GOOD), spirit.getInt(LIFE_NEUTRAL), spirit.getInt(LIFE_BAD));
    }

    /** The result of finishing a talk. delta is already adjusted for guarded spirits. */
    public record Finished(String problem, boolean cancelled, String identity, int delta, int newAffection,
                           int good, int neutral, int bad, boolean completed, boolean walkedOut, boolean terrible) {
        public boolean valid() { return problem == null; }
    }

    private static Finished failed(String why) {
        return new Finished(why, false, "", 0, 0, 0, 0, 0, false, false, false);
    }

    /**
     * Finishes the talk with what the player chose. One shot: whatever happens, the talk is forgotten afterwards, so the
     * same report cannot be used twice. Valid answers change the spirit; a report with no answers (the player left at
     * once) changes nothing and starts no waiting time.
     */
    public static Finished finish(Store spirit, Store player, int targetId, int[] choices, long now) {
        if (!player.getBoolean(P_ACTIVE)) return failed("there is no conversation in progress");
        ConversationEngine.Pending pending = readPending(player);
        abandon(player);

        ConversationEngine.Settlement s = ConversationEngine.settle(pending, targetId, choices, now);
        if (!s.valid()) return failed(s.problem());

        int current = spirit.getInt(AFFECTION);
        if (s.cancelled()) return new Finished(null, true, pending.spirit(), 0, current, 0, 0, 0, false, false, false);

        int delta = DifficultyService.affection(s.delta());          // the difficulty (docs/40)
        int updated = current + delta;
        spirit.putInt(AFFECTION, updated);
        spirit.putLong(LAST_TALK, now);
        spirit.putInt(LIFE_GOOD, spirit.getInt(LIFE_GOOD) + s.good());
        spirit.putInt(LIFE_NEUTRAL, spirit.getInt(LIFE_NEUTRAL) + s.neutral());
        spirit.putInt(LIFE_BAD, spirit.getInt(LIFE_BAD) + s.bad());
        if (s.walkedOut()) spirit.putInt(LIFE_WALKOUTS, spirit.getInt(LIFE_WALKOUTS) + 1);
        spirit.putLong(SEEN_PREFIX + s.stage(), s.newSeenMask());

        return new Finished(null, false, pending.spirit(), delta, updated, s.good(), s.neutral(), s.bad(),
                s.completed(), s.walkedOut(), s.terrible());
    }

    /** Forgets a talk that was started. */
    public static void abandon(Store player) {
        player.remove(P_ACTIVE);
        player.remove(P_TARGET);
        player.remove(P_SPIRIT);
        player.remove(P_AFFECTION);
        player.remove(P_SEALED);
        player.remove(P_SEED);
        player.remove(P_AVOID);
        player.remove(P_TICK);
    }

    private static ConversationEngine.Pending readPending(Store player) {
        return new ConversationEngine.Pending(player.getInt(P_TARGET), player.getString(P_SPIRIT), player.getInt(P_AFFECTION),
                player.getBoolean(P_SEALED), player.getLong(P_SEED), player.getLong(P_AVOID), player.getLong(P_TICK));
    }
}
