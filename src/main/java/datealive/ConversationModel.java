package datealive;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.UnaryOperator;

/**
 * Everything the conversation window does, without drawing it: who said what, her "typing...", when the player may
 * answer, the score so far and the summary at the end. ConversationScreen only draws this. Plain Java, so it can be
 * tested without the game.
 *
 * Her lines are queued and appear one at a time after a short pause, like someone typing; a click skips the wait.
 */
public final class ConversationModel {

    public enum Who { HER, YOU, GAME }

    /** One line in the chat. feedback is how she took YOUR previous message (a ConversationEngine role, or -1). */
    public record Entry(Who who, String text, int feedback, int points, boolean terrible) {
        static Entry her(String text) { return new Entry(Who.HER, text, -1, 0, false); }
        static Entry you(String text) { return new Entry(Who.YOU, text, -1, 0, false); }
        static Entry game(String text) { return new Entry(Who.GAME, text, -1, 0, false); }
    }

    /** What the window was opened with (a copy of OpenConversationPayload). */
    public record Info(int targetId, boolean ai, String name, String personality, String power, String identity, int affection,
                       boolean sealed, long seed, long avoidMask, int maxMessages, int maxMessageLength,
                       int lifeGood, int lifeNeutral, int lifeBad, String notice, int dateBonus, int hints, int hintWrong) {}

    /** A message from the server in an AI talk (a copy of ChatReplyPayload). */
    public record Reply(int kind, String text, int role, int points, boolean terrible, int messagesLeft, int patienceLeft,
                        int good, int neutral, int bad, int endReason, int delta, int newAffection) {}

    /** How the window talks to the server. */
    public interface Sender {
        /** Fraxinus was asked: AI talks get the advice from the server; scripted talks only tell it (nothing comes back). */
        default void advice() {}

        void chat(String text);
        void finish(int[] choices);
    }

    public enum Mood { PERFECT, GOOD, OVER, WALKED_OUT, INTERRUPTED }

    /** The result card at the end. */
    public record Summary(Mood mood, int good, int neutral, int bad, int affectionBefore, int affectionAfter,
                          int lifeGood, int lifeNeutral, int lifeBad, int dateBonus) {
        public int delta() { return affectionAfter - affectionBefore; }
    }

    private final Info info;
    private final UnaryOperator<String> fill;
    private final Sender sender;
    private final List<Entry> log = new ArrayList<>();
    private final ArrayDeque<Entry> queue = new ArrayDeque<>();
    private int wait;

    private int good, neutral, bad, patience, messagesLeft;
    private boolean opened, waiting, ended, finishSent;
    private Summary summary;

    // scripted talks only
    private final ConversationEngine.Run run;
    private final List<Integer> choices = new ArrayList<>();
    private int[] order = {0, 1, 2};

    // Fraxinus
    private int hintsLeft;
    private boolean advicePending;
    private int hintSlot = -1, hintBeat = -1;

    public ConversationModel(Info info, UnaryOperator<String> fill, Sender sender) {
        this.info = info;
        this.fill = fill;
        this.sender = sender;
        this.patience = ConversationEngine.STRIKES;
        this.hintsLeft = Math.max(0, info.hints());
        if (info.notice() != null && !info.notice().isBlank()) log.add(Entry.game(info.notice()));
        if (info.ai()) {
            run = null;
            messagesLeft = info.maxMessages();
            waiting = true;                                     // her opening line is on its way
        } else {
            run = new ConversationEngine.Run(ConversationEngine.build(info.identity(), info.affection(), info.sealed(), info.seed(), info.avoidMask()));
            messagesLeft = run.conversation().beats().size();
            opened = true;
            askCurrentBeat();
        }
    }

    // =================================================================================================================
    // READING (for the screen)
    // =================================================================================================================
    public Info info() { return info; }
    public List<Entry> log() { return Collections.unmodifiableList(log); }
    public int good() { return good; }
    public int neutral() { return neutral; }
    public int bad() { return bad; }
    public int patienceLeft() { return patience; }
    public int messagesLeft() { return messagesLeft; }
    public boolean ended() { return ended; }

    /** She is "typing": her next line is queued, or the AI has not answered yet. */
    public boolean typing() {
        if (!queue.isEmpty()) return queue.peek().who() == Who.HER;
        return info.ai() && waiting && !ended;
    }

    /** The player may answer now. */
    public boolean canAnswer() {
        if (ended || !queue.isEmpty()) return false;
        if (info.ai()) return opened && !waiting && messagesLeft > 0;
        return run.current() != null;
    }

    /** The result card, once the talk is over and her last line has appeared. */
    public Summary summary() {
        return queue.isEmpty() ? summary : null;
    }

    /** Scripted talks: the three answers on screen, in their shuffled order. */
    public List<String> answers() {
        if (info.ai() || run.current() == null) return List.of();
        DialogueNode beat = run.current();
        List<String> out = new ArrayList<>();
        for (int role : order) out.add(fill.apply(role == ConversationEngine.GOOD ? beat.goodAnswer()
                : role == ConversationEngine.NEUTRAL ? beat.neutralAnswer() : beat.badAnswer()));
        return out;
    }

    // =================================================================================================================
    // FRAXINUS
    // =================================================================================================================

    public int hintsLeft() { return hintsLeft; }

    /** The answer on screen Fraxinus pointed at (scripted talks), or -1. */
    public int hintSlot() {
        return !info.ai() && run.current() != null && hintBeat == run.answered() ? hintSlot : -1;
    }

    public boolean canAskFraxinus() {
        if (hintsLeft <= 0 || advicePending || ended || !queue.isEmpty()) return false;
        return info.ai() ? opened && !waiting && messagesLeft > 0 : run.current() != null && hintBeat != run.answered();
    }

    /** "Ask Fraxinus": scripted talks point at an answer right away; AI talks ask the server. */
    public boolean askFraxinus() {
        if (!canAskFraxinus()) return false;
        hintsLeft--;
        if (info.ai()) {
            advicePending = true;
            log.add(Entry.game("[Fraxinus] ...listening in."));
            sender.advice();
            return true;
        }
        boolean wrong = Fraxinus.wrong(info.seed(), run.answered(), info.hintWrong());
        hintSlot = Fraxinus.pick(order, wrong);
        hintBeat = run.answered();
        log.add(Entry.game(Fraxinus.format(Fraxinus.speaker(wrong), Fraxinus.scripted(wrong, answers().get(hintSlot)))));
        sender.advice();                // only so the server knows (for the advancement): the hint itself is shown here
        return true;
    }

    /** AI talks: the advice arrived. */
    public void onAdvice(String speaker, String text) {
        advicePending = false;
        if (!ended) log.add(Entry.game(Fraxinus.format(speaker, text)));
    }

    // =================================================================================================================
    // TIME
    // =================================================================================================================

    /** Called every game tick (20 per second). */
    public void tick() {
        if (queue.isEmpty()) return;
        if (--wait > 0) return;
        log.add(queue.poll());
        wait = queue.isEmpty() ? 0 : delayFor(queue.peek());
    }

    /** Shows everything queued at once (the player clicked). */
    public void skip() {
        while (!queue.isEmpty()) log.add(queue.poll());
        wait = 0;
    }

    private void enqueue(Entry e) {
        if (queue.isEmpty()) wait = delayFor(e);
        queue.add(e);
    }

    /** A pause that grows a little with the length of the line, like typing: 0.4 to 1.6 seconds. */
    static int delayFor(Entry e) {
        if (e.who() == Who.GAME) return 4;
        return 8 + Math.min(24, e.text().length() / 4);
    }

    // =================================================================================================================
    // SCRIPTED TALKS
    // =================================================================================================================

    private void askCurrentBeat() {
        DialogueNode beat = run.current();
        if (beat == null) return;
        // the same shuffle every time for this beat, so resizing the window does not reorder the buttons
        List<Integer> roles = new ArrayList<>(List.of(ConversationEngine.GOOD, ConversationEngine.NEUTRAL, ConversationEngine.BAD));
        Collections.shuffle(roles, new Random(info.seed() * 31 + run.answered()));
        order = roles.stream().mapToInt(Integer::intValue).toArray();
        enqueue(Entry.her(fill.apply(beat.prompt())));
    }

    /** The player picked answer number slot (0, 1 or 2 on screen). */
    public boolean choose(int slot) {
        if (info.ai() || !canAnswer() || slot < 0 || slot > 2) return false;
        int role = order[slot];
        log.add(Entry.you(answers().get(slot)));
        choices.add(role);
        ConversationEngine.Outcome o = run.answer(role);
        good = run.good();
        neutral = run.neutral();
        bad = run.bad();
        patience = run.patienceLeft();
        messagesLeft = run.conversation().beats().size() - run.answered();
        enqueue(new Entry(Who.HER, fill.apply(o.reaction()), role, o.points(), o.terrible()));
        if (o.ended()) {
            if (run.walkedOut()) enqueue(Entry.game(info.name() + " walked away."));
            else if (o.closing() != null) enqueue(Entry.her(fill.apply(o.closing())));
            Mood mood = run.walkedOut() ? Mood.WALKED_OUT : run.good() == run.conversation().beats().size() ? Mood.PERFECT
                    : run.bad() == 0 ? Mood.GOOD : Mood.OVER;
            int bonus = run.walkedOut() ? 0 : info.dateBonus();         // the server adds the same date bonus
            end(mood, info.affection(), info.affection() + run.delta() + bonus, bonus);
            sendFinish();                                        // the server settles it now, while the last lines appear
        } else {
            askCurrentBeat();
        }
        return true;
    }

    // =================================================================================================================
    // AI TALKS
    // =================================================================================================================

    /** The player sends a message. Returns false when that is not possible right now. */
    public boolean send(String text) {
        if (!info.ai() || !canAnswer()) return false;
        String t = text == null ? "" : text.strip();
        if (t.isEmpty()) return false;
        if (t.length() > info.maxMessageLength()) t = t.substring(0, info.maxMessageLength());
        log.add(Entry.you(t));
        waiting = true;
        sender.chat(t);
        return true;
    }

    /** A message from the server arrived. */
    public void onReply(Reply r) {
        if (!info.ai() || ended) return;
        waiting = false;
        good = r.good();
        neutral = r.neutral();
        bad = r.bad();
        patience = r.patienceLeft();
        messagesLeft = r.messagesLeft();
        switch (r.kind()) {
            case 0 -> {                                          // ChatReplyPayload.OPENING
                opened = true;
                enqueue(Entry.her(r.text()));
            }
            case 1 -> enqueue(new Entry(Who.HER, r.text(), r.role(), r.points(), r.terrible()));
            default -> {                                         // END
                if (!r.text().isBlank()) enqueue(Entry.game(r.text()));
                if (r.endReason() == 2) enqueue(Entry.game(info.name() + " walked away."));
                Mood mood = switch (r.endReason()) {
                    case 2 -> Mood.WALKED_OUT;
                    case 1 -> r.good() == info.maxMessages() ? Mood.PERFECT : r.bad() == 0 ? Mood.GOOD : Mood.OVER;
                    case 3 -> Mood.OVER;
                    default -> Mood.INTERRUPTED;
                };
                int after = r.newAffection();
                boolean said = r.good() + r.neutral() + r.bad() > 0;
                int bonus = said && r.endReason() != 2 && r.endReason() != 5 ? info.dateBonus() : 0;   // already in the server's delta
                end(mood, after - r.delta(), after, bonus);
                finishSent = true;                               // the server ended it; nothing to report
            }
        }
    }

    // =================================================================================================================
    // ENDING
    // =================================================================================================================

    private void end(Mood mood, int before, int after, int dateBonus) {
        ended = true;
        waiting = false;
        summary = new Summary(mood, good, neutral, bad, before, after,
                info.lifeGood() + good, info.lifeNeutral() + neutral, info.lifeBad() + bad, dateBonus);
    }

    /** The window is closing: tell the server once (it settles a scripted talk, or ends an AI one). */
    public void leave() {
        sendFinish();
    }

    /** Another conversation window replaced this one; the server already knows, so say nothing. */
    public void markReplaced() {
        finishSent = true;
    }

    private void sendFinish() {
        if (finishSent) return;
        finishSent = true;
        int[] c = new int[info.ai() ? 0 : choices.size()];
        for (int i = 0; i < c.length; i++) c[i] = choices.get(i);
        sender.finish(c);
    }
}
