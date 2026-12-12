package datealive;

import java.util.List;
import java.util.Locale;
import java.util.function.IntUnaryOperator;

/**
 * Who a spirit is: a random name and a random personality, picked when she first appears. Her power (Sandalphon,
 * Zafkiel, ...) stays the same; only the person changes, so no two spirits are alike.
 *
 * Plain Java: SpiritPersona does the Minecraft side (saving it on her, showing her name).
 * To add names or personalities, add them to the lists below. Avoid names of characters from the anime.
 */
public final class SpiritPersonas {
    private SpiritPersonas() {}

    public static final List<String> NAMES = List.of(
            "Akane", "Akari", "Amane", "Aoi", "Ayame", "Chika", "Chiyo", "Emi", "Fumika", "Fuuka",
            "Hana", "Haruka", "Hikari", "Hinata", "Hotaru", "Iroha", "Izumi", "Kaede", "Kanade", "Kanon",
            "Kasumi", "Kiyomi", "Koharu", "Kokoro", "Mahiro", "Mei", "Midori", "Minori", "Misaki", "Mitsuki",
            "Nagisa", "Nanami", "Natsuki", "Noa", "Nozomi", "Riko", "Rin", "Saki", "Sakura", "Sayaka",
            "Sena", "Shiori", "Sora", "Suzu", "Tamaki", "Tomoe", "Tsubaki", "Umi", "Uta", "Wakaba",
            "Yui", "Yuki", "Yume", "Yoru", "Seren", "Lyra", "Elowen", "Maren", "Isolde", "Vesper",
            "Aurelia", "Celeste", "Liora", "Nyx");

    /** Names for the little hand puppet that talks for an ice spirit in the scripted conversations. */
    public static final List<String> PUPPET_NAMES = List.of(
            "Pom", "Bunbun", "Mochi", "Kuma", "Puchi", "Fluff", "Usako", "Momo", "Taro", "Pippa");

    /** A personality: a key saved on the spirit, a label for the screen, and how the AI should play her. */
    public record Personality(String key, String label, String description) {}

    public static final List<Personality> PERSONALITIES = List.of(
            new Personality("cheerful", "Cheerful",
                    "cheerful, curious and honest; says exactly what she thinks, gets excited about food and small everyday joys"),
            new Personality("tsundere", "Proud",
                    "proud and prickly; hides her affection behind teasing, denial and huffing, but is loyal underneath"),
            new Personality("shy", "Shy",
                    "shy and soft-spoken; easily flustered, stammers a little, warms up slowly and means every kind word"),
            new Personality("elegant", "Elegant",
                    "elegant, polite and teasing; enjoys playing with people a little, has a hint of danger, very perceptive"),
            new Personality("stoic", "Stoic",
                    "calm, blunt and matter-of-fact; speaks in short exact sentences and shows feelings through actions"),
            new Personality("diva", "Diva",
                    "dramatic and a bit vain; loves attention and compliments, sings and performs, secretly sensitive"),
            new Personality("gloomy", "Gloomy",
                    "gloomy and self-deprecating; distrusts compliments, expects to be let down, quietly hopes to be proven wrong"),
            new Personality("playful", "Playful",
                    "playful and nerdy; jokes constantly, talks about stories and games, hides sincerity behind humour"),
            new Personality("gentle", "Gentle",
                    "gentle and old-fashioned; speaks formally and softly, lonely, treasures small kindnesses"),
            new Personality("haughty", "Regal",
                    "haughty and commanding; speaks like royalty, looks down on people at first, softens slowly"),
            new Personality("energetic", "Energetic",
                    "loud, sporty and competitive; loves challenges and adventures, says everything with enthusiasm"),
            new Personality("mysterious", "Mysterious",
                    "quiet and mysterious; answers in short, slightly cryptic sentences, curious about people despite herself"));

    /** A spirit's identity, as saved on her. twin/puppet are only used by the scripted conversations of two powers. */
    public record Persona(String name, String personality, String twin, String puppet) {}

    /** Picks a random persona. rnd(bound) must return a number from 0 to bound - 1. */
    public static Persona random(IntUnaryOperator rnd) {
        String name = NAMES.get(rnd.applyAsInt(NAMES.size()));
        String twin = name;
        while (twin.equals(name)) twin = NAMES.get(rnd.applyAsInt(NAMES.size()));
        String puppet = PUPPET_NAMES.get(rnd.applyAsInt(PUPPET_NAMES.size()));
        String personality = PERSONALITIES.get(rnd.applyAsInt(PERSONALITIES.size())).key();
        return new Persona(name, personality, twin, puppet);
    }

    public static Personality personality(String key) {
        for (Personality p : PERSONALITIES) if (p.key().equals(key)) return p;
        return PERSONALITIES.get(0);
    }

    /** Her power, as a short description for the AI. Uses the base power for inverted (Demon King) forms. */
    public static String powerDescription(String identity) {
        return switch (identity == null ? "" : identity.toLowerCase(Locale.ROOT)) {
            case "sandalphon" -> "the power of Sandalphon: a giant broadsword drawn from a throne, and crushing strength";
            case "zafkiel" -> "the power of Zafkiel: a great clock, two old guns, and control over time";
            case "camael" -> "the power of Camael: fire and a huge flaming battle-axe";
            case "zadkiel" -> "the power of Zadkiel: ice, snow and freezing rain";
            case "raphael" -> "the power of Raphael: wind and storms, fast as a gale";
            case "gabriel" -> "the power of Gabriel: a voice that can sway and strengthen anyone who hears it";
            case "haniel" -> "the power of Haniel: transformation; she can turn into anyone or anything";
            case "metatron" -> "the power of Metatron: light, shining wings and beams";
            case "rasiel" -> "the power of Rasiel: a book that knows everything that has ever happened";
            case "michael" -> "the power of Michael: a key that can lock or open anything, even hearts";
            case "nahemah" -> "the power of Nahemah, the dark side of Sandalphon: a black sword born from despair. You are a Demon King now: cold, imperious and in pain";
            case "satan" -> "the power of Satan, the dark side of Metatron: black wings and ruinous light. You are a Demon King now: hollow, quiet and in pain";
            case "beelzebub" -> "the power of Beelzebub, the dark side of Rasiel: a dark book. You are a Demon King now: cruelly amused and lonely";
            case "lucifugus" -> "the power of Lucifugus, the dark side of Zafkiel: time turned cruel. You are a Demon King now: sweet-voiced and dangerous";
            default -> "the power of a Spirit, a being of great power";
        };
    }

    /** "Sandalphon" from "sandalphon". */
    public static String powerLabel(String identity) {
        if (identity == null || identity.isEmpty()) return "Spirit";
        return Character.toUpperCase(identity.charAt(0)) + identity.substring(1).toLowerCase(Locale.ROOT);
    }

    /** How she feels about the player at each stage of the relationship, for the AI. */
    public static String stageDescription(String stage) {
        return switch (stage) {
            case SpiritDialogueBank.ROGUE -> "you are hurt and angry with them; they betrayed your trust. You are hostile but part of you wants an apology";
            case SpiritDialogueBank.STRANGER -> "you do not know them. Humans have hunted you before, so you are wary and guarded";
            case SpiritDialogueBank.CURIOUS -> "you have met a few times; you are starting to get curious about them";
            case SpiritDialogueBank.FRIENDLY -> "you are friends now; you are relaxed around them and tease a little";
            case SpiritDialogueBank.CLOSE -> "you care about them deeply and are falling for them, though you may not say it outright";
            case SpiritDialogueBank.READY -> "you trust them completely and are ready to give them your power with a kiss";
            case SpiritDialogueBank.STRAINED -> "they sealed your power and you live with them, but lately they have been neglecting you and you feel hurt";
            case SpiritDialogueBank.BONDED -> "they sealed your power with a kiss; you live with them and you are in love";
            default -> "you have just met";
        };
    }
}
