package datealive;

import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

public class SpiritAbilities {
    public static List<String> getAbilities(String spiritType) {
        return switch (spiritType.toLowerCase()) {
            case "sandalphon" -> List.of("Summon Sword", "Halvanhelev (Final Sword)", "Energy Slash");
            case "zafkiel" -> List.of("Summon Pistol", "Summon Musket", "Aleph (1)", "Bet (2)", "Gimel (3)", "Dalet (4)", "Hei (5)", "Vav (6)", "Zayin (7)", "Het (8)", "Tet (9)", "Yud (10)", "Yud Aleph (11)", "Yud Bet (12)", "City of Devouring Time", "Shadow Realm");
            case "camael" -> List.of("Summon Halberd", "Megiddo (Cannon)", "Camael (Fireball)", "Flame Pillar");
            case "zadkiel" -> List.of("Summon Yoshinon", "Frost Wave", "Ice Dome", "Zadkiel (Blizzard)");
            case "raphael" -> List.of("Summon Lance", "Wind Dash", "Hurricane", "El Shiryon");
            case "gabriel" -> List.of("March", "Rondo", "Solo", "Requiem", "Symphony", "Fantasia");
            case "michael" -> List.of("Summon Key", "Segva (Seal)", "Lataib (Teleport)", "Lataib (Meteor)", "Lataib (Redirect)", "Shifuru (Awaken)", "Jerez (Decompose)", "Zodiac Beam");
            case "metatron" -> List.of("Summon Cannons", "Cannon Auto-Fire", "Shemesh", "Mal'akh", "Kadour", "Artelif", "Magen (Shield)");
            case "rasiel" -> List.of("Omniscience (Reveal)", "Manifest (Draw)", "Future Scribe", "Future Entry (Dodge)");
            case "haniel" -> List.of("Kaleidoscope (Mimic)", "Thousand-Pen (Morph)", "Fairy Tale (Banish)", "Mirror Shield (Dodge)");
            case "nahemah" -> List.of("Summon Dark Sword", "Paverschlev", "Dark Energy");
            case "satan" -> List.of("Summon Dark Cannons", "Cannon Auto-Fire", "Despair Ray", "Extirpation");
            case "beelzebub" -> List.of("Grimm Tale (Wither)", "Shadow Spawn");
            case "lucifugus" -> List.of("Summon Saber", "Cancer (Sartan)", "Leo (Arie)", "Virgo (Betulah)", "Libra (Moznaim)", "Scorpio (Akrab)", "Aquarius (D'li)", "Gemini (Teomim)", "Taurus (Shawl)", "Sagittarius (Keshet)");
            default -> List.of("Basic Attack");
        };
    }

    /** True when this player can use spirit abilities right now (a transformed True Spirit, or Shido). */
    public static boolean isSpiritUser(Player player) {
        return player.getData(DateALiveMod.IS_TRANSFORMED) || !player.getData(DateALiveMod.SEALED_SPIRITS).isEmpty();
    }

    /**
     * Every ability this player may use right now.
     * ONE place for this rule: the ability wheel (client) builds its menu from it, and the server uses it to check
     * what a client asks for (a modified client could otherwise bind or cast anything). The non-combat Angel uses come last.
     */
    public static List<String> getAvailableAbilities(Player player) {
        List<String> result = new ArrayList<>();
        String sealedList = player.getData(DateALiveMod.SEALED_SPIRITS);

        if (!sealedList.isEmpty()) {
            // Shido: the abilities of every spirit he sealed...
            for (String spirit : sealedList.split(",")) {
                if (spirit.trim().isEmpty()) continue;
                addMissing(result, known(player, spirit.trim()));
            }
            // ...except the two that need a real Spirit body
            result.remove("City of Devouring Time");
            result.remove("Shadow Realm");
        } else {
            // True Spirit: her own abilities, what Haniel is mimicking, and a Resonance partner's abilities
            String primary = player.getData(DateALiveMod.SPIRIT_TYPE);
            addMissing(result, known(player, primary));

            if (primary.equals("haniel")) {
                String mimicTarget = player.getData(DateALiveMod.HANIEL_MIMIC_TARGET);
                if (!mimicTarget.equals("none")) addMissing(result, getAbilities(mimicTarget));
            }

            for (String partner : Westcott.partners(primary, player.getData(DateALiveMod.SECONDARY_SPIRIT_TYPE), player.getData(DateALiveMod.TERTIARY_SPIRIT_TYPE)))
                addMissing(result, known(player, partner));               // her Resonance partners: the second, and the Catalyst's third (docs/37)
        }
        // then the non-combat uses of those Angels (docs/30), after the combat skills on the wheel
        addMissing(result, AngelUseService.available(player));
        return result;
    }

    /** The skills of this spirit she knows: with progression on, the ones she starts with and the ones learned in that spirit's
     *  tree (SpiritProgress); every one when it's off. Skills outside every tree always count. (What Haniel mimics isn't in
     *  this: she can only mimic once she has learned Kaleidoscope.) */
    static List<String> known(Player player, String spirit) {
        List<String> out = new ArrayList<>();
        for (String a : getAbilities(spirit)) {
            boolean inTree = Progression.index(spirit, a) >= 0 || Progression.leader(spirit, a) != null;
            if (!inTree || SpiritProgress.knows(player, spirit, a)) out.add(a);
        }
        return out;
    }

    private static void addMissing(List<String> target, List<String> abilities) {
        for (String ability : abilities) {
            if (!target.contains(ability)) target.add(ability);
        }
    }
}