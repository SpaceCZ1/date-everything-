package datealive;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;

/**
 * The kinds of place a spirit can ask to be taken on a date, and how to tell you are there.
 * She picks one when you ask her out: usually one her personality likes, sometimes anything.
 */
public enum DatePlace {
    BEACH("beach", "a beach", s -> s.overworld() && s.beach()),
    FLOWER_FIELD("flower field", "a field full of flowers", s -> s.overworld() && Lists.FLOWER_BIOMES.contains(s.biome())),
    FOREST("forest", "a quiet forest", s -> s.overworld() && s.forest()),
    MOUNTAIN_TOP("mountain top", "somewhere high up with a view", s -> s.overworld() && s.y() >= 120 && s.skyVisible()),
    SNOW("snowy place", "somewhere covered in snow", s -> s.overworld() && s.snowy() && s.skyVisible()),
    VILLAGE("village", "a village with people in it", WorldSpot::village),
    WATERSIDE("waterside", "somewhere by the water", s -> s.overworld() && (s.ocean() || s.river())),
    DESERT("desert", "a desert", s -> s.overworld() && ("minecraft:desert".equals(s.biome()) || s.badlands())),
    LUSH_CAVE("lush cave", "a lush cave", s -> "minecraft:lush_caves".equals(s.biome())),
    JUNGLE("jungle", "a jungle", s -> s.overworld() && s.jungle()),
    STARS("starry sky", "somewhere to watch the stars at night", s -> s.overworld() && s.night() && !s.raining() && s.skyVisible()),
    RAIN("rain walk", "a walk in the rain", WorldSpot::rainingHere);

    /** In a class of its own: Java does not allow an enum's entries to use the enum's own static fields. */
    private static final class Lists {
        static final Set<String> FLOWER_BIOMES = Set.of("minecraft:flower_forest", "minecraft:meadow", "minecraft:cherry_grove", "minecraft:sunflower_plains");
    }

    /** Short name for buttons and the journal ("flower field"). */
    public final String label;
    /** How she would say it ("a field full of flowers"). */
    public final String phrase;
    private final Predicate<WorldSpot> test;

    DatePlace(String label, String phrase, Predicate<WorldSpot> test) {
        this.label = label;
        this.phrase = phrase;
        this.test = test;
    }

    public boolean matches(WorldSpot spot) {
        return spot != null && test.test(spot);
    }

    /** The places each personality likes best. */
    static final Map<String, List<DatePlace>> FAVOURITES = Map.ofEntries(
            Map.entry("cheerful", List.of(VILLAGE, FLOWER_FIELD, BEACH)),
            Map.entry("tsundere", List.of(MOUNTAIN_TOP, FOREST, STARS)),
            Map.entry("shy", List.of(FLOWER_FIELD, LUSH_CAVE, RAIN)),
            Map.entry("elegant", List.of(STARS, VILLAGE, WATERSIDE)),
            Map.entry("stoic", List.of(MOUNTAIN_TOP, SNOW, FOREST)),
            Map.entry("diva", List.of(VILLAGE, BEACH, FLOWER_FIELD)),
            Map.entry("gloomy", List.of(RAIN, FOREST, LUSH_CAVE)),
            Map.entry("playful", List.of(JUNGLE, DESERT, VILLAGE)),
            Map.entry("gentle", List.of(FLOWER_FIELD, STARS, WATERSIDE)),
            Map.entry("haughty", List.of(MOUNTAIN_TOP, WATERSIDE, STARS)),
            Map.entry("energetic", List.of(BEACH, JUNGLE, DESERT)),
            Map.entry("mysterious", List.of(LUSH_CAVE, STARS, SNOW)));

    /** Two times in three a place her personality likes, otherwise any place. rnd(bound) returns 0..bound-1. */
    public static DatePlace pick(String personality, IntUnaryOperator rnd) {
        List<DatePlace> liked = FAVOURITES.get(personality);
        if (liked != null && rnd.applyAsInt(3) < 2) return liked.get(rnd.applyAsInt(liked.size()));
        DatePlace[] all = values();
        return all[rnd.applyAsInt(all.length)];
    }
}
