package datealive;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * Something that happens at the date spot, before the date talk. Plain Java (DateEventService does the Minecraft side).
 *
 *   WISH    she asks for something (sweet, a flower, something warm, something shiny): hand it to her
 *   AMBUSH  monsters show up: beat them all
 *   STAY    she wants to just stay a while (watch the stars, listen to the rain): stay close to her
 *   LOST    she lost her ribbon somewhere nearby: find it (it glows) and give it back
 *
 * Doing it well adds to the date bonus and becomes a memory she keeps; failing takes a little off the bonus.
 */
public final class DateEvent {
    public enum Kind { WISH, AMBUSH, STAY, LOST }

    public enum Wish {
        SWEET("something sweet"), FLOWER("a flower"), WARM("something warm to eat"), SHINY("something shiny");

        public final String phrase;

        Wish(String phrase) { this.phrase = phrase; }
    }

    public enum Result { RUNNING, SUCCESS, FAILED }

    /** chance: percent of dates that get an event; bonus / penalty: what doing it well / badly does to the date bonus. */
    public record Rules(int chancePercent, int bonus, int penalty) {
        public static final Rules DEFAULT = new Rules(75, 5, 3);
    }

    /** How long each kind may take. STAY needs STAY_NEEDED ticks close to her within its time. */
    public static final int WISH_TICKS = 3000, AMBUSH_TICKS = 1800, STAY_TICKS = 2400, LOST_TICKS = 2400;
    public static final int STAY_NEEDED = 900;
    /** "Close to her" for STAY. */
    public static final double STAY_DISTANCE = 6.0;

    public final Kind kind;
    public final Wish wish;                                   // only for WISH
    public final long start;
    public final long deadline;
    private int stayed;
    private int mobsLeft = -1;
    private Result result = Result.RUNNING;

    private DateEvent(Kind kind, Wish wish, long start) {
        this.kind = kind;
        this.wish = wish;
        this.start = start;
        this.deadline = start + switch (kind) {
            case WISH -> WISH_TICKS;
            case AMBUSH -> AMBUSH_TICKS;
            case STAY -> STAY_TICKS;
            case LOST -> LOST_TICKS;
        };
    }

    public static DateEvent of(Kind kind, Wish wish, long start) {
        if (kind == Kind.WISH && wish == null) throw new IllegalArgumentException("a wish needs to say what she wants");
        return new DateEvent(kind, kind == Kind.WISH ? wish : null, start);
    }

    /** What she might ask for at this place. */
    public static List<Wish> wishesAt(DatePlace place) {
        return switch (place) {
            case BEACH, WATERSIDE -> List.of(Wish.SHINY, Wish.SWEET, Wish.FLOWER);
            case FLOWER_FIELD -> List.of(Wish.FLOWER, Wish.SWEET);
            case FOREST, JUNGLE -> List.of(Wish.SWEET, Wish.FLOWER, Wish.WARM);
            case MOUNTAIN_TOP, SNOW, STARS, RAIN -> List.of(Wish.WARM, Wish.SWEET);
            case VILLAGE -> List.of(Wish.SWEET, Wish.FLOWER, Wish.WARM, Wish.SHINY);
            case DESERT, LUSH_CAVE -> List.of(Wish.SHINY, Wish.SWEET);
        };
    }

    /** Picks an event for this place. allowAmbush: monsters can spawn here (not on Peaceful). */
    public static DateEvent pick(DatePlace place, boolean allowAmbush, long now, IntUnaryOperator rnd) {
        List<Kind> kinds = new ArrayList<>(List.of(Kind.WISH, Kind.STAY, Kind.LOST));
        if (allowAmbush) kinds.add(Kind.AMBUSH);
        Kind kind = kinds.get(rnd.applyAsInt(kinds.size()));
        List<Wish> wishes = wishesAt(place);
        return of(kind, wishes.get(rnd.applyAsInt(wishes.size())), now);
    }

    /** What she wants to stay and do at this place ("watch the stars together"). */
    public static String stayPhrase(DatePlace place) {
        return switch (place) {
            case BEACH -> "watch the waves together";
            case FLOWER_FIELD -> "sit among the flowers together";
            case FOREST -> "listen to the forest together";
            case MOUNTAIN_TOP -> "enjoy the view together";
            case SNOW -> "watch the snow together";
            case VILLAGE -> "watch the village go by together";
            case WATERSIDE -> "sit by the water together";
            case DESERT -> "watch the dunes together";
            case LUSH_CAVE -> "watch the glowing cave together";
            case JUNGLE -> "listen to the jungle together";
            case STARS -> "watch the stars together";
            case RAIN -> "listen to the rain together";
        };
    }

    // =================================================================================================================
    // PROGRESS
    // =================================================================================================================

    public Result result() { return result; }
    public boolean running() { return result == Result.RUNNING; }
    public int stayed() { return stayed; }
    public int mobsLeft() { return mobsLeft; }
    public long ticksLeft(long now) { return Math.max(0, deadline - now); }

    /** STAY: another stretch of `ticks` went by, with the player close to her or not. */
    public Result stay(boolean close, int ticks) {
        if (kind != Kind.STAY || !running()) return result;
        if (close) stayed = Math.min(STAY_NEEDED, stayed + ticks);
        if (stayed >= STAY_NEEDED) result = Result.SUCCESS;
        return result;
    }

    /** AMBUSH: how many of the monsters are still alive. */
    public Result monsters(int alive) {
        if (kind != Kind.AMBUSH || !running()) return result;
        mobsLeft = alive;
        if (alive <= 0) result = Result.SUCCESS;
        return result;
    }

    /** WISH or LOST: the player handed her the right thing. */
    public Result delivered() {
        if ((kind == Kind.WISH || kind == Kind.LOST) && running()) result = Result.SUCCESS;
        return result;
    }

    /** Time is up (or the player left): fails if it is still running. */
    public Result timeCheck(long now) {
        if (running() && now >= deadline) result = Result.FAILED;
        return result;
    }

    public Result fail() {
        if (running()) result = Result.FAILED;
        return result;
    }

    // =================================================================================================================
    // TEXT
    // =================================================================================================================

    /** The task, for the action bar and the menu: "She'd love something sweet (1:30)". */
    public String task(DatePlace place, String name, long now) {
        String clock = clock(ticksLeft(now));
        return switch (kind) {
            case WISH -> name + " would love " + wish.phrase + ". Bring it to her (" + clock + ")";
            case AMBUSH -> "Monsters! Protect " + name + (mobsLeft > 0 ? " (" + mobsLeft + " left, " : " (") + clock + ")";
            case STAY -> name + " wants to " + stayPhrase(place) + ". Stay close (" + (stayed * 100 / STAY_NEEDED) + "%, " + clock + ")";
            case LOST -> name + " lost her ribbon nearby. Find it (it glows) and give it back (" + clock + ")";
        };
    }

    /** A few words for the dating menu: "Bring her something sweet". */
    public String shortTask() {
        return switch (kind) {
            case WISH -> "Bring her " + wish.phrase;
            case AMBUSH -> "Beat the monsters";
            case STAY -> "Stay close to her";
            case LOST -> "Find her lost ribbon";
        };
    }

    /** The memory she keeps when it went well ("the afternoon at a sunny beach when you brought her a cake"). */
    public String memory(DatePlace place, String item) {
        String what = switch (kind) {
            case WISH -> "you brought her " + (item == null || item.isBlank() ? wish.phrase : item);
            case AMBUSH -> "you fought off monsters to protect her";
            case STAY -> "you took the time to " + stayPhrase(place);
            case LOST -> "you found the ribbon she lost";
        };
        return "on a date at " + place.phrase + ", " + what;
    }

    /** What just happened, for her AI line: "[You asked them for something sweet...]". */
    public String started(DatePlace place, String playerName) {
        return switch (kind) {
            case WISH -> "[On your date, you feel like having " + wish.phrase + ". Ask " + playerName + " for it, sweetly.]";
            case AMBUSH -> "[Monsters are coming at you both on your date at " + place.phrase + ". React, and ask " + playerName + " to help.]";
            case STAY -> "[You want to " + stayPhrase(place) + " with " + playerName + " for a while. Ask them to stay close.]";
            case LOST -> "[You just noticed you lost your hair ribbon somewhere around here. You are upset and ask " + playerName + " to help find it.]";
        };
    }

    public String ended(String playerName, String item) {
        if (result == Result.SUCCESS) {
            return switch (kind) {
                case WISH -> "[" + playerName + " brought you " + (item == null || item.isBlank() ? wish.phrase : item) + ", just as you wished. You are touched.]";
                case AMBUSH -> "[" + playerName + " just beat every monster to protect you. You are grateful and a little impressed.]";
                case STAY -> "[You spent a quiet, lovely while together with " + playerName + ".]";
                case LOST -> "[" + playerName + " found your lost ribbon and gave it back. You are so relieved.]";
            };
        }
        return switch (kind) {
            case WISH -> "[" + playerName + " never brought you what you asked for. You are a bit let down, but you let it go.]";
            case AMBUSH -> "[The monsters got the better of the moment. You are shaken.]";
            case STAY -> "[" + playerName + " kept wandering off instead of staying with you. You are a little hurt.]";
            case LOST -> "[Your ribbon is lost for good. You are sad about it.]";
        };
    }

    public static String clock(long ticks) {
        long secs = (ticks + 19) / 20;
        return secs / 60 + ":" + String.format("%02d", secs % 60);
    }
}
