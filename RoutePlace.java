package datealive;

import java.util.function.Predicate;

/**
 * The places a Spirit's story takes you (docs/45, docs/46), and how to tell you're there: the date places she knows already,
 * and the stories' own (the Nether, somewhere high at sunset, outside at midnight, at sunrise or at noon, out in a thunderstorm,
 * deep underground).
 * Plain Java over a WorldSpot.
 */
public enum RoutePlace {
    VILLAGE(DatePlace.VILLAGE::matches),
    SNOW(DatePlace.SNOW::matches),
    MOUNTAIN_TOP(DatePlace.MOUNTAIN_TOP::matches),
    STARS(DatePlace.STARS::matches),
    RAIN(DatePlace.RAIN::matches),
    FLOWER_FIELD(DatePlace.FLOWER_FIELD::matches),
    WATERSIDE(DatePlace.WATERSIDE::matches),
    NETHER(s -> s != null && s.nether()),
    /** Up high (y 100 and over) under the open sky, as the sun goes down. */
    SUNSET_HIGH(s -> s != null && s.overworld() && s.y() >= 100 && s.skyVisible() && s.timeOfDayTicks() >= 11500 && s.timeOfDayTicks() < 13500),
    /** Under the open sky around midnight (an hour either side: ticks 17000 to 19000). */
    MIDNIGHT(s -> s != null && s.overworld() && s.skyVisible() && s.timeOfDayTicks() >= 17000 && s.timeOfDayTicks() < 19000),
    /** Under the open sky as the sun comes up (ticks 23000 to 24000, then 0 to 1000). */
    SUNRISE(s -> s != null && s.overworld() && s.skyVisible() && (s.timeOfDayTicks() >= 23000 || s.timeOfDayTicks() < 1000)),
    /** Out in a thunderstorm: rain falling where you stand, and thunder. */
    THUNDER(s -> s != null && s.thundering() && s.rainingHere()),
    BEACH(DatePlace.BEACH::matches),
    DESERT(DatePlace.DESERT::matches),
    FOREST(DatePlace.FOREST::matches),
    // round 44's (docs/47)
    /** Under the open sky around noon (an hour either side: ticks 5000 to 7000), with no rain. */
    NOON(s -> s != null && s.overworld() && s.skyVisible() && !s.raining() && s.timeOfDayTicks() >= 5000 && s.timeOfDayTicks() < 7000),
    /** Deep underground in the overworld: y 40 or lower, with no sky overhead. */
    UNDERGROUND(s -> s != null && s.overworld() && !s.skyVisible() && s.y() <= 40),
    JUNGLE(DatePlace.JUNGLE::matches);

    private final Predicate<WorldSpot> test;

    RoutePlace(Predicate<WorldSpot> test) {
        this.test = test;
    }

    public boolean matches(WorldSpot spot) {
        return spot != null && test.test(spot);
    }
}
