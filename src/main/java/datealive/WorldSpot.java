package datealive;

import java.util.Locale;

/**
 * Everything the spirits need to know about a spot in the world: where it is, what kind of place, time and weather.
 * Plain data (WorldSpots reads it from the game), so date places and comments can be tested without Minecraft.
 *
 * @param dimension  e.g. "minecraft:overworld"
 * @param biome      e.g. "minecraft:flower_forest"
 * @param village    inside a village
 * @param snowy      cold enough to snow here
 * @param rainingHere rain is actually falling on this spot (raining, sky open, not a desert or snowy biome)
 */
public record WorldSpot(String dimension, String biome, boolean beach, boolean forest, boolean ocean, boolean river,
                        boolean jungle, boolean badlands, boolean snowy, boolean village, int y, boolean skyVisible,
                        long dayTime, boolean raining, boolean thundering, boolean rainingHere) {

    public boolean overworld() { return "minecraft:overworld".equals(dimension); }
    public boolean nether() { return "minecraft:the_nether".equals(dimension); }
    public boolean end() { return "minecraft:the_end".equals(dimension); }

    /** Ticks into the current day, 0..23999 (0 = sunrise). */
    public int timeOfDayTicks() { return (int) Math.floorMod(dayTime, 24000L); }

    public boolean night() {
        int t = timeOfDayTicks();
        return t >= 13000 && t < 23000;
    }

    public boolean underground() { return !skyVisible && y < 50; }

    /** "flower forest" from "minecraft:flower_forest". */
    public String biomeName() {
        String b = biome == null ? "" : biome;
        int colon = b.indexOf(':');
        return (colon >= 0 ? b.substring(colon + 1) : b).replace('_', ' ').toLowerCase(Locale.ROOT);
    }

    public String timeOfDay() {
        int t = timeOfDayTicks();
        if (t < 1000) return "early morning";
        if (t < 6000) return "morning";
        if (t < 11000) return "afternoon";
        if (t < 13000) return "evening, around sunset";
        if (t < 23000) return "night";
        return "dawn";
    }

    /** One or two sentences for the AI: where you are, when, and the weather. */
    public String describe() {
        StringBuilder s = new StringBuilder();
        if (nether()) s.append("You are in the Nether (").append(biomeName()).append("), a burning hellish dimension.");
        else if (end()) s.append("You are in the End, a dark void dimension of floating islands.");
        else {
            s.append("You are ");
            if (village) s.append("in a village, in ");
            else if (underground()) s.append("underground, in ");
            else s.append("in ");
            s.append(article(biomeName())).append(' ').append(biomeName()).append(", in the ").append(timeOfDay()).append('.');
            if (skyVisible) {
                if (thundering && rainingHere) s.append(" There is a thunderstorm.");
                else if (rainingHere) s.append(" It is raining.");
                else if (raining && snowy) s.append(" It is snowing.");
                else if (!raining) s.append(night() ? " The night sky is clear." : " The sky is clear.");
            }
        }
        return s.toString();
    }

    private static String article(String word) {
        return !word.isEmpty() && "aeiou".indexOf(word.charAt(0)) >= 0 ? "an" : "a";
    }
}
