package datealive;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Spirit routes (docs/45), in plain Java: a Spirit's story in chapters, unlocked as her affection grows. Each chapter is a few
 * steps: a scene (her lines, sometimes a choice), an outing (take her somewhere: she follows you), a gift (bring her
 * something, found or made). Choices add to a score and set flags; later lines depend on the flags, and the last chapter's
 * ending on the score: sealed (sealing is open), just friends (ask again later), she leaves, or she inverts. The stories are
 * written for each Angel (Routes): her name and personality are her own. RouteService does the Minecraft side.
 */
public final class Route {
    private Route() {}

    /** The [routes] settings. */
    public record Rules(boolean enabled, boolean gateSealing, int daysBetween, int chapterAffection, boolean aiVoice, int retryDays,
                        boolean canLeave, boolean canInvert) {
        public static final Rules DEFAULT = new Rules(true, true, 1, 3, true, 3, true, true);
    }

    public static final long DAY = 24000L;

    // =================================================================================================================
    // A STORY
    // =================================================================================================================

    /** Who says a line: her, Zadkiel's puppet, the narration, or Raphael's twin (docs/46). */
    public enum Speaker { HER, PUPPET, NARRATION, TWIN }

    /** One line. Shown only if she has flag ifFlag (null: always) and hasn't unlessFlag (null: never hidden). */
    public record Line(Speaker speaker, String text, String ifFlag, String unlessFlag) {
        public Line when(String flag) { return new Line(speaker, text, flag, unlessFlag); }
        public Line unless(String flag) { return new Line(speaker, text, ifFlag, flag); }
        public boolean shows(Set<String> flags) {
            return (ifFlag == null || flags.contains(ifFlag)) && (unlessFlag == null || !flags.contains(unlessFlag));
        }
    }

    public static Line her(String text) { return new Line(Speaker.HER, text, null, null); }
    public static Line puppet(String text) { return new Line(Speaker.PUPPET, text, null, null); }
    public static Line said(String text) { return new Line(Speaker.NARRATION, text, null, null); }
    public static Line twin(String text) { return new Line(Speaker.TWIN, text, null, null); }

    /** An answer: what you say, what it adds to the score, the flag it sets (null: none), and what follows. */
    public record Option(String text, int weight, String flag, List<Line> reply) {}

    public static Option option(String text, int weight, String flag, Line... reply) { return new Option(text, weight, flag, List.of(reply)); }

    public sealed interface Step permits Scene, Go, Bring {}

    /** Her lines, then maybe a choice (no options: you just read on). */
    public record Scene(List<Line> lines, List<Option> options) implements Step {}

    /** Take her somewhere: what she asks for, and what the place is called for you. */
    public record Go(RoutePlace place, String ask, String hint) implements Step {}

    /** Bring her an item (by its id), as many as count. */
    public record Bring(String item, int count, String ask, String hint) implements Step {}

    public static Scene scene(List<Line> lines, Option... options) { return new Scene(lines, List.of(options)); }

    /** A chapter: its number (1..), title, the affection it needs, its steps, and the memory she keeps of it. */
    public record Chapter(int number, String title, int affection, List<Step> steps, String memory) {}

    public enum Ending {
        NONE("", ""), SEALED("Sealed", "she trusts you with her power"), FRIENDS("Just friends", "not yet: ask her again later"),
        LEFT("She left", "she's gone"), INVERTED("Inverted", "her despair turned her into a Demon King");
        public final String label, meaning;
        Ending(String label, String meaning) { this.label = label; this.meaning = meaning; }
    }

    /**
     * Her story: whose (her Angel), its title and a line about it, its chapters, the lines each ending closes with, and the
     * scores: at least sealScore is the good ending, at least friendsScore just friends, below that she leaves; with the
     * betrayal flag and below sealScore, or at invertScore and below, she inverts.
     */
    public record Story(String identity, String title, String blurb, List<Chapter> chapters, Map<Ending, List<Line>> endings,
                        int sealScore, int friendsScore, int invertScore, String betrayal) {
        public Chapter chapter(int number) { return number >= 1 && number <= chapters.size() ? chapters.get(number - 1) : null; }
        public int last() { return chapters.size(); }
    }

    // =================================================================================================================
    // WHERE SHE IS IN IT
    // =================================================================================================================

    /**
     * done: chapters finished; active: one is under way, at step; score and base (the score when the current or last chapter
     * began: a retry of the last chapter starts from it); flags; partner (who's in her story with her); lastDone and endedAt
     * (game time); ending.
     */
    public record State(int done, boolean active, int step, int score, int base, Set<String> flags, String partner, long lastDone,
                        Ending ending, long endedAt) {
        public static final State NEW = new State(0, false, 0, 0, 0, Set.of(), "", 0, Ending.NONE, 0);

        public State flags(Set<String> f) { return new State(done, active, step, score, base, Set.copyOf(f), partner, lastDone, ending, endedAt); }

        /** Kept on her as one line: "d=1;a=1;s=2;sc=3;b=1;f=promise,shared;p=<uuid>;t=24000;e=NONE;et=0". */
        public String format() {
            return "d=" + done + ";a=" + (active ? 1 : 0) + ";s=" + step + ";sc=" + score + ";b=" + base + ";f=" + String.join(",", new java.util.TreeSet<>(flags))
                    + ";p=" + partner + ";t=" + lastDone + ";e=" + ending.name() + ";et=" + endedAt;
        }

        /** Read back (anything missing or unreadable: as new). */
        public static State parse(String s) {
            if (s == null || s.isBlank()) return NEW;
            int done = 0, step = 0, score = 0, base = 0;
            boolean active = false;
            Set<String> flags = new LinkedHashSet<>();
            String partner = "";
            long last = 0, ended = 0;
            Ending ending = Ending.NONE;
            for (String part : s.split(";")) {
                int eq = part.indexOf('=');
                if (eq < 0) continue;
                String k = part.substring(0, eq), v = part.substring(eq + 1);
                try {
                    switch (k) {
                        case "d" -> done = Math.max(0, Integer.parseInt(v));
                        case "a" -> active = v.equals("1");
                        case "s" -> step = Math.max(0, Integer.parseInt(v));
                        case "sc" -> score = Integer.parseInt(v);
                        case "b" -> base = Integer.parseInt(v);
                        case "f" -> { for (String f : v.split(",")) if (!f.isBlank()) flags.add(f.trim()); }
                        case "p" -> partner = v;
                        case "t" -> last = Long.parseLong(v);
                        case "e" -> ending = Ending.valueOf(v);
                        case "et" -> ended = Long.parseLong(v);
                        default -> { }
                    }
                } catch (IllegalArgumentException e) {
                    // that one stays as new
                }
            }
            return new State(done, active, step, score, base, Set.copyOf(flags), partner, last, ending, ended);
        }
    }

    // =================================================================================================================
    // WHAT CAN HAPPEN NOW
    // =================================================================================================================

    public enum Avail { NONE, START, ACTIVE, WAIT, OTHER, DONE, RETRY }

    /** What the dating menu says about her story, and whether its button does something. */
    public record Menu(Avail avail, String info) {
        public boolean pressable() { return avail == Avail.START || avail == Avail.ACTIVE || avail == Avail.RETRY; }
    }

    /**
     * Her story as the dating menu shows it to this player. story: hers (null: she has none yet); you: the player's UUID;
     * blocked: she can't take part now (rogue, a Demon King, sealed already), with why.
     */
    public static Menu menu(Story story, State s, Rules r, String you, int affection, long now, String blocked) {
        if (story == null || !r.enabled()) return new Menu(Avail.NONE, "");
        if (s.ending() == Ending.SEALED) return new Menu(Avail.DONE, "Her story is told");
        if (blocked != null) return new Menu(Avail.WAIT, blocked);
        if (!s.partner().isEmpty() && !s.partner().equals(you)) return new Menu(Avail.OTHER, "Her story is with someone else");
        if (s.ending() == Ending.FRIENDS) {
            long left = s.endedAt() + (long) Math.max(0, r.retryDays()) * DAY - now;
            return left > 0 ? new Menu(Avail.WAIT, "Ask her again in " + days(left)) : new Menu(Avail.RETRY, "Ask her again: " + title(story, story.last()));
        }
        if (s.ending() != Ending.NONE) return new Menu(Avail.DONE, s.ending().label);
        if (s.active()) {
            Chapter c = story.chapter(s.done() + 1);
            Step step = c == null || s.step() >= c.steps().size() ? null : c.steps().get(s.step());
            return new Menu(Avail.ACTIVE, step instanceof Go g ? "Take her " + to(g.hint()) : step instanceof Bring b ? "Bring her " + b.hint() : "Continue: " + title(story, s.done() + 1));
        }
        Chapter next = story.chapter(s.done() + 1);
        if (next == null) return new Menu(Avail.DONE, "");
        if (affection < next.affection()) return new Menu(Avail.WAIT, "Chapter " + next.number() + " at " + next.affection() + " affection");
        long wait = s.done() == 0 ? 0 : s.lastDone() + (long) Math.max(0, r.daysBetween()) * DAY - now;
        if (wait > 0) return new Menu(Avail.WAIT, "Chapter " + next.number() + " in " + days(wait));
        return new Menu(Avail.START, title(story, next.number()));
    }

    /**
     * "to a village", but "out in the rain", "under a clear night sky", "somewhere by the water": the way to say where you take
     * her (docs/47: "Take her to out in the rain" read wrong).
     */
    public static String to(String hint) {
        for (String w : new String[]{"out ", "outside ", "under ", "deep ", "somewhere ", "up ", "down "}) if (hint.startsWith(w)) return hint;
        return "to " + hint;
    }

    static String title(Story story, int n) {
        Chapter c = story.chapter(n);
        return c == null ? "" : "Chapter " + n + ": " + c.title();
    }

    /** "1 day", "2 days", "less than a day" (a Minecraft day is 20 minutes). */
    public static String days(long ticks) {
        if (ticks < DAY) return "less than a day";
        long d = (ticks + DAY - 1) / DAY;
        return d + (d == 1 ? " day" : " days");
    }

    /** Why she can't be sealed yet (null: she can, as far as her story goes). */
    public static String sealProblem(Story story, State s, Rules r) {
        if (story == null || !r.enabled() || !r.gateSealing()) return null;
        if (s.ending() == Ending.SEALED) return null;
        if (s.ending() == Ending.FRIENDS) return "§cShe isn't ready yet. Ask her again later.";
        if (s.ending() != Ending.NONE) return "§cHer story ended another way.";
        return "§cShe isn't ready yet: her story isn't finished (" + s.done() + " of " + story.last() + " chapters).";
    }

    // =================================================================================================================
    // MOVING THROUGH IT
    // =================================================================================================================

    /** A chapter begins (or the last one again, after just friends): from its first step, the score as it was before it. */
    public static State begin(Story story, State s, String you) {
        if (s.ending() == Ending.FRIENDS) {
            State r = replay(story, s);
            return new State(r.done(), true, 0, r.score(), r.base(), r.flags(), you, r.lastDone(), Ending.NONE, 0);
        }
        return new State(s.done(), true, 0, s.score(), s.score(), s.flags(), you, s.lastDone(), s.ending(), s.endedAt());
    }

    /**
     * Her last chapter, to be lived again (asked again after "just friends", or brought back after inverting): from where it
     * began, but never so low that your best can't win her (she gives you another chance), and what you said in it forgotten
     * (a betrayal last time isn't one this time). Not begun: the menu offers it.
     */
    public static State replay(Story story, State s) {
        Chapter last = story.chapter(story.last());
        int base = Math.max(s.base(), story.sealScore() - best(last));
        Set<String> flags = new LinkedHashSet<>(s.flags());
        for (Step st : last.steps()) if (st instanceof Scene sc) for (Option o : sc.options()) if (o.flag() != null) flags.remove(o.flag());
        return new State(story.last() - 1, false, 0, base, base, flags, s.partner(), s.lastDone(), Ending.NONE, 0);
    }

    /** The most a chapter's answers can add. */
    public static int best(Chapter c) {
        int sum = 0;
        for (Step st : c.steps()) {
            if (!(st instanceof Scene sc) || sc.options().isEmpty()) continue;
            int hi = Integer.MIN_VALUE;
            for (Option o : sc.options()) hi = Math.max(hi, o.weight());
            sum += hi;
        }
        return sum;
    }

    /** The current step (null: none). */
    public static Step current(Story story, State s) {
        if (!s.active()) return null;
        Chapter c = story.chapter(s.done() + 1);
        return c == null || s.step() >= c.steps().size() ? null : c.steps().get(s.step());
    }

    /** A choice made (option: its index; -1 for a scene without options): its score and flag. Doesn't move on. */
    public static State choose(State s, Scene scene, int option) {
        if (option < 0 || option >= scene.options().size()) return s;
        Option o = scene.options().get(option);
        Set<String> flags = new LinkedHashSet<>(s.flags());
        if (o.flag() != null) flags.add(o.flag());
        return new State(s.done(), s.active(), s.step(), s.score() + o.weight(), s.base(), Collections.unmodifiableSet(flags), s.partner(), s.lastDone(), s.ending(), s.endedAt());
    }

    /** On to the next step; past the last one, the chapter is done (and after the last chapter, the story ends). */
    public static State advance(Story story, State s, long now) {
        Chapter c = story.chapter(s.done() + 1);
        if (c == null) return s;
        if (s.step() + 1 < c.steps().size()) return new State(s.done(), true, s.step() + 1, s.score(), s.base(), s.flags(), s.partner(), s.lastDone(), s.ending(), s.endedAt());
        int done = s.done() + 1;
        Ending e = done >= story.last() ? ending(story, s) : Ending.NONE;
        return new State(done, false, 0, s.score(), s.base(), s.flags(), s.partner(), now, e, e == Ending.NONE ? 0 : now);
    }

    /** The ending her score and flags give. */
    public static Ending ending(Story story, State s) {
        boolean betrayed = story.betrayal() != null && s.flags().contains(story.betrayal());
        if ((betrayed && s.score() < story.sealScore()) || s.score() <= story.invertScore()) return Ending.INVERTED;
        if (s.score() >= story.sealScore()) return Ending.SEALED;
        if (s.score() >= story.friendsScore()) return Ending.FRIENDS;
        return Ending.LEFT;
    }

    /** The ending as the server's settings allow it (no inverting: she leaves; no leaving: just friends). */
    public static Ending allowed(Ending e, Rules r) {
        if (e == Ending.INVERTED && !r.canInvert()) e = Ending.LEFT;
        if (e == Ending.LEFT && !r.canLeave()) e = Ending.FRIENDS;
        return e;
    }

    /** The lines she says (the flags decide which), in order. */
    public static List<Line> shown(List<Line> lines, Set<String> flags) {
        List<Line> out = new ArrayList<>();
        for (Line l : lines) if (l.shows(flags)) out.add(l);
        return out;
    }

    // =================================================================================================================
    // WORDS
    // =================================================================================================================

    /** Who's in the lines: her name, yours, her puppet's (Zadkiel's), her Angel, her twin's (Raphael's). */
    public record Names(String her, String you, String puppet, String power, String twin) {
        public Names(String her, String you, String puppet, String power) { this(her, you, puppet, power, ""); }
    }

    /** {name}, {you}, {puppet}, {power} and {twin} filled in. */
    public static String fill(String text, Names n) {
        return text.replace("{name}", n.her()).replace("{you}", n.you()).replace("{puppet}", n.puppet()).replace("{power}", n.power())
                .replace("{twin}", n.twin());
    }

    /** The speaker's name over a line ("" for narration). */
    public static String speaker(Speaker s, Names n) {
        return switch (s) {
            case HER -> n.her();
            case PUPPET -> n.puppet();
            case NARRATION -> "";
            case TWIN -> n.twin();
        };
    }

    /** The token a scene is sent with: which chapter and step, so a late answer can't land on the wrong one. */
    public static int token(State s) {
        return (s.done() + 1) * 100 + s.step();
    }
}
