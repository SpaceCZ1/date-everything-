package datealive;

/**
 * One exchange in a conversation: what she says and three possible answers.
 * terribleBad: the bad answer is so hurtful that it ends the whole conversation at once (see ConversationEngine).
 */
public record DialogueNode(String prompt, String goodAnswer, String neutralAnswer, String badAnswer, boolean terribleBad) {

    /** The usual beat: a bad answer is just a bad answer. */
    public DialogueNode(String prompt, String goodAnswer, String neutralAnswer, String badAnswer) {
        this(prompt, goodAnswer, neutralAnswer, badAnswer, false);
    }
}
