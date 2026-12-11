package datealive;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One AI conversation in progress, and its rules. Plain Java, so the rules can be tested without the game.
 *
 * She opens the talk, then the player gets a fixed number of messages. After each one the AI rates it (-10..10) and
 * the server turns that into affection, capped so that a fooled AI can only do limited good:
 *   score >= 3  good,   -2..2  neutral,   <= -3  bad (costs patience)
 *   points = the score, capped at +maxGainPerMessage / -maxLossPerMessage
 *   the second bad message, or one that makes her leave on the spot ("end"), and she walks away;
 *   leaving on the spot costs walkoutPenalty instead of the message's own points
 *   finishing every message with no bad one: +3; every message good: +6 more (as in scripted talks)
 *   the whole talk can gain at most +maxGainPerTalk
 * Nahemah and Satan are guarded: gains are divided by 3 and losses doubled.
 */
public final class AiTalk {

    public record Rules(int maxMessages, int maxGainPerMessage, int maxLossPerMessage, int walkoutPenalty, int maxGainPerTalk) {
        public static final Rules DEFAULT = new Rules(6, 8, 12, 20, 30);
    }

    /** What one player message did. role is ConversationEngine.GOOD / NEUTRAL / BAD. */
    public record Verdict(int role, int points, boolean terrible, boolean ended, boolean walkedOut) {}

    public final int targetId;
    public final String identity;
    public final String spiritName;
    public final String stage;
    public final int affectionAtStart;
    public final long startTick;
    public final Rules rules;

    private final List<AiRequests.ChatTurn> turns = new ArrayList<>();
    private boolean opened, ended, walkedOut, terrible, completed, waiting;
    private int messages, good, neutral, bad, points;

    public AiTalk(int targetId, String identity, String spiritName, String stage, int affectionAtStart, long startTick, Rules rules) {
        this.targetId = targetId;
        this.identity = identity;
        this.spiritName = spiritName;
        this.stage = stage;
        this.affectionAtStart = affectionAtStart;
        this.startTick = startTick;
        this.rules = rules;
    }

    // ---- reading ------------------------------------------------------------------------------------------------------
    public List<AiRequests.ChatTurn> turns() { return Collections.unmodifiableList(turns); }
    public boolean opened() { return opened; }
    public boolean ended() { return ended; }
    public boolean walkedOut() { return walkedOut; }
    public boolean terrible() { return terrible; }
    public boolean completed() { return completed; }
    public int messages() { return messages; }
    public int good() { return good; }
    public int neutral() { return neutral; }
    public int bad() { return bad; }
    public int points() { return points; }
    public int messagesLeft() { return Math.max(0, rules.maxMessages() - messages); }
    public int patienceLeft() { return Math.max(0, ConversationEngine.STRIKES - bad); }

    /** A request is on its way: the player must wait for her answer before sending another message. */
    public boolean waiting() { return waiting; }
    public void setWaiting(boolean waiting) { this.waiting = waiting; }

    /** The player may send a message now. */
    public boolean canSend() { return opened && !ended && !waiting && messages < rules.maxMessages(); }

    // ---- the turns, as they will be sent to the AI ---------------------------------------------------------------------

    /** The turns for the opening request: the game's stage direction. */
    public List<AiRequests.ChatTurn> openingTurns() {
        return List.of(new AiRequests.ChatTurn(true, SpiritChatPrompt.OPENING));
    }

    /** The turns for the next request: everything so far plus the player's new message. */
    public List<AiRequests.ChatTurn> turnsWith(String playerText) {
        List<AiRequests.ChatTurn> list = new ArrayList<>(turns);
        list.add(new AiRequests.ChatTurn(true, playerText));
        return list;
    }

    // ---- changing ------------------------------------------------------------------------------------------------------

    /** Her opening line arrived. */
    public void open(SpiritReply reply) {
        if (opened) throw new IllegalStateException("already opened");
        turns.add(new AiRequests.ChatTurn(true, SpiritChatPrompt.OPENING));
        turns.add(new AiRequests.ChatTurn(false, new SpiritReply(reply.reply(), 0, false, "", true).toHistoryJson()));
        opened = true;
    }

    /** Her answer to the player's message arrived: scores it and decides whether the talk goes on. */
    public Verdict answer(String playerText, SpiritReply reply) {
        if (!opened || ended) throw new IllegalStateException("the conversation is not open");
        if (messages >= rules.maxMessages()) throw new IllegalStateException("no messages left");
        messages++;
        turns.add(new AiRequests.ChatTurn(true, playerText));
        turns.add(new AiRequests.ChatTurn(false, reply.toHistoryJson()));

        boolean leaves = reply.end();
        int score = SpiritReply.clamp(reply.score(), -10, 10);
        int role = leaves || score <= -3 ? ConversationEngine.BAD : score >= 3 ? ConversationEngine.GOOD : ConversationEngine.NEUTRAL;
        int pts = leaves ? -rules.walkoutPenalty() : SpiritReply.clamp(score, -rules.maxLossPerMessage(), rules.maxGainPerMessage());
        points += pts;
        if (role == ConversationEngine.GOOD) good++;
        else if (role == ConversationEngine.NEUTRAL) neutral++;
        else bad++;

        if (leaves || bad >= ConversationEngine.STRIKES) {
            ended = true;
            walkedOut = true;
            terrible = leaves;
        } else if (messages >= rules.maxMessages()) {
            ended = true;
            completed = true;
        }
        return new Verdict(role, pts, leaves, ended, walkedOut);
    }

    /** The service refused to answer the player's message (usually because of what was written): she walks away. */
    public Verdict refused(String playerText) {
        return answer(playerText, new SpiritReply("...", -10, true, "", false));
    }

    /** The player leaves, or the talk is cut short. */
    public void close() {
        ended = true;
    }

    /** Bonus for a talk finished with no bad message (+3), and with every message good (+6 more). */
    public int bonus() {
        if (!completed) return 0;
        int b = 0;
        if (bad == 0) b += ConversationEngine.BONUS_CLEAN;
        if (good == messages) b += ConversationEngine.BONUS_PERFECT;
        return b;
    }

    /** What this talk does to her affection, with every cap applied. */
    public int delta() {
        int total = Math.min(points + bonus(), rules.maxGainPerTalk());
        return ConversationEngine.adjustForSpirit(identity, total);
    }
}
