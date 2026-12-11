package datealive;

import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * Short things a spirit says out loud (shown in a speech bubble) when no AI is set up, or when the AI cannot answer.
 * [PLAYER_NAME] is the player, [ITEM] the gift, [PLACE] the date place.
 */
public final class SpiritLines {
    private SpiritLines() {}

    /** Gift reactions by tier: 0 hated, 1 unimpressed, 2 liked, 3 her favourite. */
    public static final List<List<String>> GIFT = List.of(
            List.of("Is this supposed to be a joke?", "You thought I'd want [ITEM]? Really?", "Take it back. I mean it."),
            List.of("Oh. [ITEM]. Thanks, I guess.", "Hm. It's... fine.", "I'll find a place for it. Somewhere."),
            List.of("[ITEM]? That's sweet of you.", "Oh, I like this! Thank you.", "You picked this for me? Hehe."),
            List.of("[ITEM]! How did you know?!", "This is exactly what I wanted. Exactly!", "You remembered... I could hug you."));

    public static final Map<CommentTracker.Moment, List<String>> COMMENTS = Map.ofEntries(
            Map.entry(CommentTracker.Moment.NIGHTFALL, List.of("It's getting dark. Stay close, okay?", "Night already? The monsters will be out soon.", "The stars are coming out.")),
            Map.entry(CommentTracker.Moment.SUNRISE, List.of("Morning! We made it through the night.", "Look, the sun's coming up.", "I like mornings with you.")),
            Map.entry(CommentTracker.Moment.RAIN, List.of("Rain... I don't mind it, actually.", "We're getting soaked!", "Listen to the rain.")),
            Map.entry(CommentTracker.Moment.THUNDER, List.of("That thunder was loud!", "A storm. Let's not stand under any trees.", "Thunderstorms make me restless.")),
            Map.entry(CommentTracker.Moment.NEW_BIOME, List.of("Oh, this place looks different.", "I've never been here before.", "Where are we now?")),
            Map.entry(CommentTracker.Moment.NETHER, List.of("It's so hot here...", "This place feels wrong. Let's be quick.", "Don't fall in the lava, [PLAYER_NAME].")),
            Map.entry(CommentTracker.Moment.END, List.of("It's so dark and empty here.", "I can feel something huge nearby.", "Stay close. I mean it.")),
            Map.entry(CommentTracker.Moment.HOME, List.of("Home again. Finally.", "Fresh air! I missed it.", "Let's not do that again too soon.")),
            Map.entry(CommentTracker.Moment.LOW_HEALTH, List.of("[PLAYER_NAME]! You're hurt!", "Be careful! You're bleeding!", "Let me handle the next one. Please.")),
            Map.entry(CommentTracker.Moment.BIG_KILL, List.of("You did it! That was amazing.", "That thing was huge. Are you okay?", "Remind me never to make you angry.")),
            Map.entry(CommentTracker.Moment.QUIET, List.of("Hey, [PLAYER_NAME]... nothing. I just like being here.", "It's nice, walking around like this.", "Where are we going next?")));

    public static final List<String> DATE_ASKED = List.of("A date? I'd love to see [PLACE]!", "Okay... take me to [PLACE]?", "Yes! Somewhere like [PLACE], please.");
    public static final List<String> DATE_ARRIVED = List.of("We're here! It's beautiful.", "Oh... this is perfect.", "You found it! Let's talk for a bit.");
    public static final List<String> DATE_MISSED = List.of("I guess we never made it...", "I really wanted to see [PLACE].", "Maybe next time, then.");
    public static final List<String> DATE_LAPSED = List.of("I thought we'd talk a little...", "Well. It was a nice view, anyway.", "I'll head back, then.");
    public static final List<String> SUMMONED = List.of("You called? I'm here.", "There you are! I came as fast as I could.", "Did you miss me?");

    /** Date events ([ITEM] is what she wishes for, or the gift she got). */
    public static final Map<DateEvent.Kind, List<String>> EVENT_START = Map.of(
            DateEvent.Kind.WISH, List.of("I could really go for [ITEM] right now...", "Hey [PLAYER_NAME]... could you find me [ITEM]?", "You know what would make this perfect? [ITEM]."),
            DateEvent.Kind.AMBUSH, List.of("Monsters?! [PLAYER_NAME], help!", "Of all the times... stay with me!", "They're coming! Watch out!"),
            DateEvent.Kind.STAY, List.of("Let's just stay here a while, okay?", "Stay with me a little? It's so peaceful.", "Can we just sit here for a bit?"),
            DateEvent.Kind.LOST, List.of("Oh no, my ribbon! I must have dropped it...", "My ribbon's gone! Can you help me look?", "Wait... where's my ribbon?"));
    public static final Map<DateEvent.Kind, List<String>> EVENT_SUCCESS = Map.of(
            DateEvent.Kind.WISH, List.of("For me? You actually found [ITEM]!", "Thank you... this is perfect.", "You really went and got it! Thank you!"),
            DateEvent.Kind.AMBUSH, List.of("You were amazing!", "Thank you for protecting me.", "That was close... my hero."),
            DateEvent.Kind.STAY, List.of("That was really nice. Thank you.", "I could stay like this forever.", "Thanks for staying with me."),
            DateEvent.Kind.LOST, List.of("My ribbon! You found it!", "Thank you so much... it means a lot to me.", "You found it! I owe you one."));
    public static final List<String> EVENT_FAILED = List.of("Oh well... it's okay.", "That didn't go as planned, did it?", "Never mind. Let's just talk.");

    /** AST raids. */
    public static final List<String> RAID_WARNING = List.of("Something's watching us... AST!", "I can feel them coming. Be careful.", "They found me... stay close.");
    public static final List<String> RAID_WON = List.of("They're gone... thank you for protecting me.", "You stood up to the AST for me...", "We did it! Thank you.");
    public static final List<String> RAID_ESCAPED = List.of("I think we lost them.", "They're gone, for now...", "Let's not wait for them to come back.");

    /** Freed from an AST camp. */
    public static final List<String> FREED = List.of("You came for me! I knew you would.", "Get me out of here... thank you!", "I was so scared... let's go home.");

    /** Demon Kings. */
    public static final List<String> BROKEN = List.of("Why... why won't you just leave me alone...", "It hurts... everything hurts...", "Go away... there's nothing left of me.");
    public static final List<String> RESCUED = List.of("...I'm back. You found me.", "I heard your voice... thank you.", "I'm sorry... thank you for not giving up on me.");
    public static final List<String> RESCUE_FAILED = List.of("Your words mean nothing!", "Liar! Get away from me!", "You don't understand anything!");

    public static String pick(List<String> lines, IntUnaryOperator rnd) {
        return lines.get(rnd.applyAsInt(lines.size()));
    }

    public static String fill(String line, String playerName, String item, String place) {
        return line.replace("[PLAYER_NAME]", playerName == null ? "" : playerName)
                .replace("[ITEM]", item == null ? "" : item)
                .replace("[PLACE]", place == null ? "" : place);
    }
}
