package datealive;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What a spirit says BACK during a conversation, in her own voice. The lines are general, so they fit whatever she just
 * asked.
 *
 *   good     after a good answer                                              (needs 3, so a short talk never repeats one)
 *   neutral  after a neutral answer                                           (2)
 *   bad      after a bad answer she lets pass                                 (3)
 *   walkout  she ends the talk: a terrible answer, or her patience ran out    (2)
 *   perfect  closing line when every answer was good                          (2)
 *   fine     closing line when there was no bad answer but not all were good  (2)
 *   mixed    closing line when she finished but a bad answer slipped through  (1)
 */
public final class SpiritVoices {
    private SpiritVoices() {}

    public record Voice(List<String> good, List<String> neutral, List<String> bad, List<String> walkout,
                        List<String> perfect, List<String> fine, List<String> mixed) {}

    private static final Map<String, Voice> VOICES = new HashMap<>();

    /** Used for any spirit without a voice of her own. */
    private static final Voice GENERIC = voice(
                List.of("That's kind of you.", "Thank you. I mean that.", "Hm. That actually helps."),
                List.of("I see.", "Okay."),
                List.of("That wasn't very nice.", "...That stung a little.", "Hm. I won't forget that."),
                List.of("I'm done talking. Please leave me alone.", "That's enough. I'm leaving."),
                List.of("That was a really good talk. Thank you.", "I feel lighter now. Let's do this again."),
                List.of("That was nice. Come talk to me again soon.", "I enjoyed that."),
                List.of("Well. That was... something. But I'm still here."));

    /** Her voice, or the generic one. Never null. */
    public static Voice of(String spirit) {
        String id = spirit == null ? "" : spirit.toLowerCase(Locale.ROOT).trim();
        Voice voice = VOICES.get(id);
        return voice != null ? voice : GENERIC;
    }

    private static Voice voice(List<String> good, List<String> neutral, List<String> bad, List<String> walkout,
                               List<String> perfect, List<String> fine, List<String> mixed) {
        return new Voice(good, neutral, bad, walkout, perfect, fine, mixed);
    }

    static {
        VOICES.put("sandalphon", voice(
                List.of("Hehe! I like talking to you.", "Really? That makes my chest feel warm!", "You say the nicest things, you know that?"),
                List.of("Hm. Okay.", "Mm. I guess so."),
                List.of("...That wasn't nice.", "Ow. Why would you say that?", "I don't get it. That felt mean."),
                List.of("I'm going now. Don't follow me.", "I... need to be alone for a bit."),
                List.of("That was the best talk ever! Let's do it again!", "I'm so happy right now. Thank you!"),
                List.of("That was fun! Come back soon, okay?", "Talking is nice. I like it."),
                List.of("Some of that was good, some wasn't. But I'm still here.")));
        VOICES.put("zafkiel", voice(
                List.of("Ara~ you do know how to talk to a lady.", "Ufufu. Keep going. I'm enjoying this.", "How charming. Do go on."),
                List.of("Hm. Is that all?", "Oh? How very polite."),
                List.of("Ara... that was a mistake.", "Careful. I keep count of those.", "Kihihi... bold. Foolish, but bold."),
                List.of("Our time is up. Do run along.", "I'm afraid this conversation has expired."),
                List.of("Marvelous. I'd call that time well spent.", "That was delightful. I may even miss you."),
                List.of("A pleasant way to pass the time.", "Ufufu. Until next time."),
                List.of("A bumpy conversation. Still, I stayed.")));
        VOICES.put("camael", voice(
                List.of("H-hmph. That wasn't bad.", "...Don't say stuff like that so casually.", "Okay, fine. That was kind of nice."),
                List.of("Whatever.", "Hm. If you say so."),
                List.of("What?! Say that again, I dare you.", "That was rude, you idiot.", "...You're making me angry."),
                List.of("That's it! I'm leaving!", "Go away. I mean it this time."),
                List.of("...That was great. Don't tell anyone I said so.", "You're not so bad, you know. Don't let it go to your head."),
                List.of("Hmph. It was okay. Come back sometime.", "Not bad. Not bad at all."),
                List.of("Some of that was annoying. But fine.")));
        VOICES.put("zadkiel", voice(
                List.of("A-ah... thank you. That's kind.", "[PUPPET]: See? Told you they were nice!", "...I'm glad I talked to you."),
                List.of("Oh. Um... okay.", "[PUPPET]: Hmm, a so-so answer."),
                List.of("...That hurt a little.", "[PUPPET]: Hey! That wasn't cool!", "U-um... why would you say that?"),
                List.of("I... I need to go. Sorry.", "[PUPPET]: That's enough. We're leaving."),
                List.of("That was really nice. Thank you. Truly.", "[PUPPET]: Best chat ever! Come back soon!"),
                List.of("I liked talking. Um... see you?", "[PUPPET]: Good job! [SPIRIT_NAME]'s smiling."),
                List.of("It was a little scary. But... okay.")));
        VOICES.put("raphael", voice(
                List.of("Kukuku! Well spoken, mortal! / Approval: [TWIN] agrees.", "A fine reply! / Satisfaction: [TWIN] is pleased.", "Hmph! Not bad at all!"),
                List.of("Hm. Acceptable. / Observation: [TWIN] is bored.", "Is that so?"),
                List.of("How rude! / Protest: [TWIN] is displeased.", "Fool! Watch your tongue! / Warning: [TWIN] is noting it.", "That was uncalled for!"),
                List.of("We are leaving! / Farewell. Do not follow.", "Enough! The wind calls us elsewhere."),
                List.of("A splendid talk! / Verdict: [TWIN] rates it highly.", "Kukuku! Come again, mortal! / Request: Please do."),
                List.of("A decent conversation. / Agreement: [TWIN] concurs.", "Kukuku, we enjoyed it."),
                List.of("A rocky talk. / Report: Mostly fine.")));
        VOICES.put("gabriel", voice(
                List.of("Aww, that's sweet~!", "Mm! You're good at this, Darling.", "Bravo! I'll allow it."),
                List.of("Hm. Not bad, not great.", "Okay. I suppose."),
                List.of("Excuse me?! That was rude!", "Ugh. Off-key, Darling.", "That was a terrible note to hit."),
                List.of("I'm done. The show is over.", "Don't call me. I'll call you."),
                List.of("That was a perfect duet! Encore, please!", "Darling, you were wonderful today!"),
                List.of("That was lovely. Do visit again~", "Nicely done. Next time, bring flowers."),
                List.of("A few sour notes, but we made it.")));
        VOICES.put("haniel", voice(
                List.of("...Oh. Th-thanks. I guess.", "You... really mean that? Okay.", "Huh. That's... nice to hear."),
                List.of("Hm. Right. Whatever.", "Yeah. I figured."),
                List.of("...Yeah. I thought so.", "Great. Just great. Thanks for that.", "I knew you'd say something like that."),
                List.of("Forget it. I'm leaving.", "I shouldn't have talked to you at all."),
                List.of("That was... actually nice. Don't make it weird.", "I... enjoyed that. Don't tell anyone."),
                List.of("That was okay. Better than I expected.", "Thanks for talking to me. Really."),
                List.of("Some of it hurt. But I'm still here, so.")));
        VOICES.put("metatron", voice(
                List.of("Positive response recorded.", "Acceptable. Better than acceptable.", "Noted. That was well said."),
                List.of("Understood. Continuing.", "Logged."),
                List.of("That response was suboptimal.", "Warning noted. Please reconsider.", "Unacceptable. Adjusting."),
                List.of("This conversation is terminated.", "I am withdrawing. Do not pursue."),
                List.of("Evaluation: excellent. Request: repeat.", "All parameters satisfied. Thank you."),
                List.of("Conversation concluded satisfactorily.", "Result: positive. Recommend continuing."),
                List.of("Result: mixed. Marginally acceptable.")));
        VOICES.put("rasiel", voice(
                List.of("Ooh, good line! Writing that down.", "Plot armor activated! Nice.", "Look at you, main character material."),
                List.of("Meh. Filler dialogue.", "Hm. Standard NPC response."),
                List.of("Yikes. That's a rewrite.", "Cut! That line is going in the bin.", "Oof. Bad choice, Boy."),
                List.of("Chapter over. Go away.", "I'm closing the book on this one."),
                List.of("Chapter of the year! Five stars!", "Peak storytelling. Let's write more!"),
                List.of("Solid scene. Would read again.", "Good chapter. See you in the next."),
                List.of("Uneven pacing, but it landed.")));
        VOICES.put("michael", voice(
                List.of("...[SPIRIT_NAME] is glad of those words.", "Thy words are gentle. [SPIRIT_NAME] thanks thee.", "A small door hath opened."),
                List.of("...[SPIRIT_NAME] hears thee.", "Mm. So it is."),
                List.of("...[SPIRIT_NAME]'s heart closeth a little.", "That was a cruel key to turn.", "[SPIRIT_NAME]... did not expect that."),
                List.of("[SPIRIT_NAME] bids thee farewell. Do not knock.", "The door is shut. Leave [SPIRIT_NAME]."),
                List.of("[SPIRIT_NAME]... enjoyed this. Come again.", "Thou hast opened every window today."),
                List.of("A good hour. [SPIRIT_NAME] is content.", "[SPIRIT_NAME] is glad thou camest."),
                List.of("Some doors opened. Some closed. Still.")));
        VOICES.put("nahemah", voice(
                List.of("...Hmph. Acceptable.", "Do not let that go to your head, human.", "Hm. You have some sense."),
                List.of("Spare me the pleasantries.", "...Continue."),
                List.of("Careful, human. My patience is thin.", "Insolent. I should crush you.", "You dare?"),
                List.of("Enough! Begone from my sight!", "I tire of you. Leave."),
                List.of("...That was not entirely unpleasant. Return.", "You are... tolerable. Come again."),
                List.of("Hmph. Fine. You may speak with me again.", "Acceptable. Do not be late."),
                List.of("Annoying. But you remain unharmed.")));
        VOICES.put("satan", voice(
                List.of("...That helped. A little.", "Hm. A warm thing. How odd.", "...I did not expect kindness."),
                List.of("...Noted.", "I hear you."),
                List.of("As expected. Everything ends badly.", "...Of course.", "Words. Only cruel words."),
                List.of("Enough. Leave me with the ash.", "Go. This is meaningless."),
                List.of("...Come back. I mean it. Please.", "Strange. I feel less... hollow."),
                List.of("...That was bearable. Return.", "Stay near. Next time, too."),
                List.of("Not all of it was cruel. That is something.")));
        VOICES.put("beelzebub", voice(
                List.of("Ooh, a plot twist. A kind one!", "Delightful. Do continue the story.", "You write a good line, you know."),
                List.of("A filler chapter. Fine.", "Mm. Predictable. Carry on."),
                List.of("Boo. That's a terrible line.", "Cruel! I love it, but also, ow.", "Hmm. The villain notes that."),
                List.of("The End. Go. Shoo.", "I've lost interest. Next chapter without you."),
                List.of("A happy ending! How unlike me. Return soon.", "Bravo! Sold out and tied with a bow."),
                List.of("A pleasant chapter. Don't ruin the next.", "Not bad. I'll allow a sequel."),
                List.of("A messy chapter, but it still ended.")));
        VOICES.put("lucifugus", voice(
                List.of("Ara~ you're sweeter than expected.", "Kihihi. Do that again.", "How delightful. I'm almost fond of you."),
                List.of("Hm. Dull, but charming.", "Oh? Go on, then."),
                List.of("Ara... that'll cost you.", "Kihihi... bold. And stupid.", "Careful, dear. Time is short."),
                List.of("Your time is up, dear. Out.", "Done. Don't make me stop your clock."),
                List.of("Ufufu. A perfect hour. I may keep you.", "Wonderful. You're mine again tomorrow."),
                List.of("Pleasant. Come back before I get bored.", "Kihihi. Until later."),
                List.of("Messy, but entertaining. Barely.")));
    }
}
