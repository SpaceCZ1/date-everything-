package datealive;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

public class SpiritStats {
    public record Profile(int maxReiryoku, double bonusHealth, double bonusDamage, double bonusSpeed) {}

    private static final Map<String, Profile> STATS = new HashMap<>();
    private static final ResourceLocation STAT_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, "spirit_stat_boost");

    static {
        // Format: maxReiryoku, bonusHealth, bonusDamage, bonusSpeed
        STATS.put("sandalphon", new Profile(200, 20.0, 4.0, 0.02)); // Tohka: High physical, moderate energy
        STATS.put("zafkiel", new Profile(400, 0.0, 1.0, 0.05)); // Kurumi: High energy, fast, low physical
        STATS.put("camael", new Profile(250, 40.0, 5.0, 0.0)); // Kotori: High health, heavy hitter
        STATS.put("zadkiel", new Profile(300, 10.0, 0.0, 0.03)); // Yoshino: Defensive, high energy
        STATS.put("raphael", new Profile(250, 10.0, 3.0, 0.08)); // Yamai: Very fast
        STATS.put("gabriel", new Profile(350, 0.0, 0.0, 0.01)); // Miku: Very high energy, pure support
        STATS.put("haniel", new Profile(300, 0.0, 0.0, 0.04)); // Natsumi: High energy, sneaky
        STATS.put("metatron", new Profile(250, 10.0, 4.0, 0.02)); // Origami: Balanced ranged attacker
        STATS.put("rasiel", new Profile(500, -4.0, 0.0, 0.0)); // Nia: Pure utility, physically weak
        STATS.put("michael", new Profile(300, 10.0, 5.0, 0.0)); // Mukuro: Hard hitter

// Demon Kings
        STATS.put("nahemah", new Profile(300, 40.0, 8.0, 0.02)); // Tenka
        STATS.put("satan", new Profile(350, 20.0, 6.0, 0.04)); // Inverse Origami
        STATS.put("beelzebub", new Profile(600, -10.0, 2.0, 0.0)); // Inverse Nia: Insane mana, negative health
        STATS.put("lucifugus", new Profile(450, 10.0, 5.0, 0.06)); // Inverse Kurumi: High speed, lethal damage

        STATS.put("none", new Profile(0, 0.0, 0.0, 0.0)); // Base Human
    }

    public static Profile get(String identity) {
        return STATS.getOrDefault(identity.toLowerCase(), STATS.get("none"));
    }

    public static Profile getForPlayer(Player player) {
        String primary = player.getData(DateALiveMod.SPIRIT_TYPE);
        String secondary = player.getData(DateALiveMod.SECONDARY_SPIRIT_TYPE);
        String tertiary = player.getData(DateALiveMod.TERTIARY_SPIRIT_TYPE);      // the Catalyst's third (docs/37)
        String sealed = player.getData(DateALiveMod.SEALED_SPIRITS);

        int totalReiryoku = 0;
        double totalHealth = 0;
        double totalDamage = 0;
        double totalSpeed = 0;

        if (primary.equals("none") && sealed.isEmpty()) return STATS.get("none");

        // 1. True Spirits & Dual-Wield Resonance
        // FIX: a Shido's power comes only from the spirits he sealed. His SPIRIT_TYPE used to be set to the first spirit he
        // sealed, which made that spirit count at 125% (and she kept counting after he lost her).
        if (!primary.equals("none") && sealed.isEmpty()) {
            Profile p = get(primary);
            totalReiryoku += (int) Math.round(p.maxReiryoku() * SpiritProgress.reiryokuFactor(player, primary));   // her level and capacity
            totalHealth += p.bonusHealth();
            totalDamage += p.bonusDamage();
            totalSpeed += p.bonusSpeed();

            for (String partner : Westcott.partners(primary, secondary, tertiary)) {      // each Resonance partner gives 50% power
                Profile s = get(partner);
                totalReiryoku += (int) Math.round(s.maxReiryoku() / 2.0 * SpiritProgress.reiryokuFactor(player, partner));
                totalHealth += s.bonusHealth() / 2;
                totalDamage += s.bonusDamage() / 2;
                totalSpeed += s.bonusSpeed() / 2;
            }
        }

        // 2. Shido (Fractional accumulation of Sealed Spirits)
        if (!sealed.isEmpty()) {
            java.util.Set<String> counted = new java.util.HashSet<>(); // FIX: the same spirit sealed twice only counts once
            for (String s : sealed.split(",")) {
                if (s.trim().isEmpty() || !counted.add(s.trim())) continue;
                Profile p = get(s.trim());
                totalReiryoku += (int) Math.round(p.maxReiryoku() / 4.0 * SpiritProgress.reiryokuFactor(player, s.trim())); // Shido gains 25% of each sealed Spirit's power
                totalHealth += p.bonusHealth() / 4;
                totalDamage += p.bonusDamage() / 4;
                totalSpeed += p.bonusSpeed() / 4;
            }
            totalReiryoku = Math.max(100, totalReiryoku);
        }

        return new Profile(totalReiryoku, totalHealth, totalDamage, totalSpeed);
    }

    public static void updateShidoStats(Player player) {
        Profile combined = getForPlayer(player);

        applyModifier(player, Attributes.MAX_HEALTH, combined.bonusHealth());
        applyModifier(player, Attributes.ATTACK_DAMAGE, combined.bonusDamage());
        applyModifier(player, Attributes.MOVEMENT_SPEED, combined.bonusSpeed());

        if (!ReiryokuPool.magicules(player) && player.getData(DateALiveMod.REIRYOKU) > combined.maxReiryoku()) {   // Tensura keeps its own max (docs/41)
            player.setData(DateALiveMod.REIRYOKU, combined.maxReiryoku());
        }

        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void applyModifier(Player player, Holder<Attribute> attribute, double value) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(STAT_MODIFIER_ID);
            if (value != 0) {
                instance.addPermanentModifier(new AttributeModifier(STAT_MODIFIER_ID, value, AttributeModifier.Operation.ADD_VALUE));
            }
        }
    }
}