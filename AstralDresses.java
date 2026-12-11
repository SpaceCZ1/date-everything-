package datealive;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The astral dresses each spirit can appear in: three designs per spirit (the first like her own, two new ones), which one a
 * player picked for each spirit (kept as text on the player: "sandalphon:1,zafkiel:0"), and where each design's model and
 * texture are ({@code geo/armor/<spirit>_<style>.geo.json}, {@code textures/armor/<spirit>_<style>.png}). The dress items carry
 * the design they show ({@link AstralDressItem#style}). Plain Java (no Minecraft), so it can be tested.
 */
public final class AstralDresses {
    private AstralDresses() {}

    /** How many designs each spirit has. */
    public static final int STYLES = 3;

    /** A design: its name, and a line about it for the picker. */
    public record Style(String name, String about) {}

    /** The spirits whose dresses have been made, in the order they were made: all fourteen now. Anyone else wears the plain dress. */
    private static final Map<String, Style[]> DESIGNS = new LinkedHashMap<>();
    static {
        DESIGNS.put("sandalphon", new Style[]{
                new Style("Adonai Melek", "Her own: violet plate and gold, with a skirt of pale light."),
                new Style("Throne Guard", "Silver knight's plate under an indigo tabard and a half cape."),
                new Style("Starlit Gown", "A night-blue ball gown scattered with gold stars.")});
        DESIGNS.put("zafkiel", new Style[]{
                new Style("Elohim", "Her own: black and crimson frills, a corset and a clock brooch."),
                new Style("Clockwork Duelist", "A brass-buttoned tailcoat with gear trim, and a small top hat."),
                new Style("Silver Hour", "A white and silver dress hemmed with the hours of a clock.")});
        DESIGNS.put("camael", new Style[]{
                new Style("Elohim Gibor", "Her own: a white robe with long flame-red sleeves, and flame horns."),
                new Style("Ember General", "Crimson plates laced with gold, and a flame plume."),
                new Style("Phoenix Dancer", "Orange and gold feathers layered into a dancer's dress, with a crest.")});
        DESIGNS.put("zadkiel", new Style[]{
                new Style("El", "Her own: a green hooded coat with rabbit ears over a white frilled dress."),
                new Style("Frost Princess", "An ice-blue gown with crystal shoulders and a snowflake tiara."),
                new Style("Winter Walk", "A snug knit sweater, a long scarf, earmuffs and fur boots.")});
        // the second four
        DESIGNS.put("raphael", new Style[]{
                new Style("Eloah", "Her own: deep purple bound with crossing straps, a wind-lifted cape, wind fins."),
                new Style("Sky Courier", "A fur-collared flight jacket, a long scarf on the wind, and goggles."),
                new Style("Gale Dancer", "A white and teal dress with waves at the hem, ribbons blown from her wrists.")});
        DESIGNS.put("gabriel", new Style[]{
                new Style("Shaddai El Chai", "Her own: a lavender and white idol's gown with a big bow, gold trim, a tiara."),
                new Style("Encore Rocker", "A studded black jacket, a red tartan skirt, buckled boots and a headband."),
                new Style("Opera Diva", "A wine-red gown worked with gold, a cream ruff, and a hem that flares.")});
        DESIGNS.put("haniel", new Style[]{
                new Style("YHVH Tzabaoth", "Her own: a witch's tall bent hat, a teal cape, a green dress, striped stockings."),
                new Style("Mirror Masquerade", "Harlequin diamonds of purple and teal, a silver ruff and a half mask."),
                new Style("Forest Sprite", "A dress of layered leaves, vine sleeves, leaf wings and a crown of flowers.")});
        DESIGNS.put("metatron", new Style[]{
                new Style("Ehyeh", "Her own: a white and silver gown, crystal feathers at the shoulders, a sheer veil."),
                new Style("Seraph Armor", "White plate edged in gold, wings of white feathers, a golden halo."),
                new Style("Sky Cadet", "A navy uniform with silver buttons, a short cape, a pleated skirt and a beret.")});
        // the third three
        DESIGNS.put("rasiel", new Style[]{
                new Style("YHVH", "Her own: a navy robe with a wide white collar, a gold clasp, a hood lined in white."),
                new Style("Ink Scholar", "A green scholar's gown, a ribbon tie, round glasses and a graduate's cap."),
                new Style("Starchart Seer", "A midnight robe charted with stars, an astrolabe, a ring tilted about her head.")});
        DESIGNS.put("michael", new Style[]{
                new Style("El Shaddai", "Her own: a white robe starred with gold, trailing sleeves, golden keys in her hair."),
                new Style("Keybearer Knight", "A navy coat with key buckles, a brass chain, brass plates and a keyhole circlet."),
                new Style("Zodiac Empress", "A violet gown of golden zodiac wheels and a radiant collar of gold rays.")});
        DESIGNS.put("nahemah", new Style[]{
                new Style("Nahemah", "Her own: black plate split by glowing violet seams, spiked shoulders, horns."),
                new Style("Shadow Queen", "A black gown laced with crimson, a collar of spikes, a long cape and a crown."),
                new Style("Night Reaver", "A long black coat, hood up, violet light along its seams, a ragged hem.")});
        // the last three
        DESIGNS.put("satan", new Style[]{
                new Style("Satan", "Her own: a black gown, black crystal feathers, small black wings, a crown of feathers."),
                new Style("Black Vanguard", "A black battle suit lined with red light, gunmetal plates, thrusters and a visor."),
                new Style("Ash Raven", "A charcoal coat with a mantle and a tail of black feathers, feathers at her temples.")});
        DESIGNS.put("beelzebub", new Style[]{
                new Style("Beelzebub", "Her own: a black habit with teal runes, ink running down it, a veil, a crown of ink."),
                new Style("Briar Rose", "A dark green gown wound with thorny briars, red roses and a crown of thorns."),
                new Style("Page Wraith", "A gown of torn pages written in ink, loose pages at the sleeves, quills in her hair.")});
        DESIGNS.put("lucifugus", new Style[]{
                new Style("Lucifugus", "Her own: black and bone-white frills, a black clock, a crown of clock hands."),
                new Style("Spider Lily", "A black kimono patterned with red spider lilies, a crimson obi, hanging sleeves."),
                new Style("Falling Sands", "A black gown with gold sand pouring down it, puffed shoulders, an hourglass.")});
    }

    /** The inverted spirits: theirs are demon dresses (as their dress pieces are named). */
    private static final java.util.Set<String> INVERSE = java.util.Set.of("nahemah", "satan", "beelzebub", "lucifugus");

    /** "Demon Dress" for an inverted spirit, else "Astral Dress". */
    public static String kind(String spirit) {
        return spirit != null && INVERSE.contains(spirit) ? "Demon Dress" : "Astral Dress";
    }

    /** The spirits that have their designs, in order. */
    public static List<String> designed() {
        return List.copyOf(DESIGNS.keySet());
    }

    /** Whether this spirit's dresses have been made (else she wears the plain dress, and there's nothing to pick). */
    public static boolean designed(String spirit) {
        return spirit != null && DESIGNS.containsKey(spirit);
    }

    /** Design {@code style} of this spirit (null if there's no such design). */
    public static Style style(String spirit, int style) {
        Style[] s = spirit == null ? null : DESIGNS.get(spirit);
        return s == null || style < 0 || style >= s.length ? null : s[style];
    }

    /** Its name, or "" if there's no such design. */
    public static String name(String spirit, int style) {
        Style s = style(spirit, style);
        return s == null ? "" : s.name();
    }

    // ================================================================================================================ the player's picks
    /** The design this player picked for {@code spirit}, from their picks ({@code data}); -1 if they haven't picked one. */
    public static int chosen(String data, String spirit) {
        if (data == null || spirit == null) return -1;
        for (String entry : data.split(",")) {
            int c = entry.indexOf(':');
            if (c <= 0 || !entry.substring(0, c).trim().equals(spirit)) continue;
            try {
                int s = Integer.parseInt(entry.substring(c + 1).trim());
                return s >= 0 && s < STYLES ? s : -1;
            } catch (NumberFormatException e) {
                return -1;
            }
        }
        return -1;
    }

    /** The design she appears in: the one picked, else the first (like her own). */
    public static int worn(String data, String spirit) {
        return Math.max(0, chosen(data, spirit));
    }

    /** The picks with {@code spirit}'s set to {@code style} (the others kept, unreadable entries dropped). */
    public static String choose(String data, String spirit, int style) {
        Map<String, Integer> picks = new LinkedHashMap<>();
        if (data != null) {
            for (String entry : data.split(",")) {
                int c = entry.indexOf(':');
                if (c <= 0) continue;
                String who = entry.substring(0, c).trim();
                int s = chosen(entry, who);
                if (!who.isEmpty() && s >= 0) picks.put(who, s);
            }
        }
        if (spirit != null && !spirit.isEmpty() && style >= 0 && style < STYLES) picks.put(spirit, style);
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, Integer> e : picks.entrySet()) {
            if (out.length() > 0) out.append(',');
            out.append(e.getKey()).append(':').append(e.getValue());
        }
        return out.toString();
    }

    // ================================================================================================================ the items and files
    /** Whose dress piece an item is, from its id ("sandalphon_helmet" is Sandalphon's). */
    public static String spiritOf(String itemPath) {
        if (itemPath == null) return "";
        int u = itemPath.lastIndexOf('_');
        return u <= 0 ? "" : itemPath.substring(0, u);
    }

    /** Design {@code style}'s model, texture and (shared, empty) animations, under assets/datealive/. */
    public static String model(String spirit, int style) {
        return "geo/armor/" + spirit + "_" + style + ".geo.json";
    }

    public static String texture(String spirit, int style) {
        return "textures/armor/" + spirit + "_" + style + ".png";
    }

    public static final String ANIMATIONS = "animations/armor/astral_dress.animation.json";

    /** The bones every design has, in the order head, body, right arm, left arm, right leg, left leg, right boot, left boot (as
     *  GeckoLib's armor renderer finds them), and where each one turns from (model pixels, Bedrock axes as in the file). */
    public static final String[] BONES = {"armorHead", "armorBody", "armorRightArm", "armorLeftArm", "armorRightLeg", "armorLeftLeg", "armorRightBoot", "armorLeftBoot"};
    public static final double[][] PIVOTS = {{0, 24, 0}, {0, 24, 0}, {-5, 22, 0}, {5, 22, 0}, {-2, 12, 0}, {2, 12, 0}, {-2, 12, 0}, {2, 12, 0}};
}
