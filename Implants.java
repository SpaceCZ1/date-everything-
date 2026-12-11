package datealive;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * DEM Neural Augmentation (the Wizard Path): bio-implants in eight body slots, installed at a Neural Surgery Station, and Neural
 * Strain. Plain Java, no Minecraft: what each implant gives and costs, a Wizard's tolerance and what going past it does, how
 * strain builds, drains and what it does at each stage, the blackout, and the station's window.
 *
 * <p>Strain is kept in hundredths (0 to 10,000 = 0% to 100%). Heat is in Wizards.UNIT per point.
 */
public final class Implants {
    private Implants() {}

    public static final int MAX_STRAIN = 10_000;

    // ================================================================================================================ the body
    public enum Slot {
        BRAIN("Brain"), EYES("Eyes"), HEART("Heart"), LUNGS("Lungs"), SPINE("Spine"), ARMS("Arms"), LEGS("Legs"), SKIN("Skin");
        public final String title;
        Slot(String title) { this.title = title; }
        public String id() { return name().toLowerCase(Locale.ROOT); }
        public static Slot of(String s) {
            for (Slot x : values()) if (x.id().equalsIgnoreCase(s == null ? "" : s.trim())) return x;
            return null;
        }
    }

    /**
     * What kind of implant: the original DEM ones, the Monocrystal tier (one a slot, docs/34), the special ones (a power), and the
     * originals refined with Monocrystal (their good 1.5 times, their drawback halved, a point more load).
     */
    public enum Tier {
        BASIC("DEM"), MONOCRYSTAL("Monocrystal"), SPECIAL("Special"), REFINED("Refined");
        public final String title;
        Tier(String title) { this.title = title; }
    }

    /** The implants: their slot, name, and what they do in a line (the tooltip's; the numbers come from ImplantRules and MonoRules). */
    public enum Implant {
        CORTEX_OVERCLOCK(Slot.BRAIN, "Cortex Overclock"),
        SYNAPTIC_DAMPENER(Slot.BRAIN, "Synaptic Dampener"),
        DIRECT_LINK_OPTICS(Slot.EYES, "Direct-Link Optics"),
        ADRENAL_STABILIZER(Slot.HEART, "Adrenal Stabilizer"),
        REINFORCED_LUNGS(Slot.LUNGS, "Reinforced Lungs"),
        SPINAL_INTERFACE(Slot.SPINE, "Direct Spinal Interface"),
        NEURAL_SHUNT(Slot.SPINE, "Neural Shunt"),
        MYOMER_FIBERS(Slot.ARMS, "Myomer Arm Fibers"),
        REALIZER_GRIP(Slot.ARMS, "Realizer Grip"),
        KINETIC_LEGS(Slot.LEGS, "Kinetic Legs"),
        SUBDERMAL_WEAVE(Slot.SKIN, "Subdermal Weave"),
        // the Monocrystal tier (docs/34): one a slot
        LATTICE_CORTEX(Slot.BRAIN, "Lattice Cortex", Tier.MONOCRYSTAL, null),
        MONOCRYSTAL_OPTICS(Slot.EYES, "Monocrystal Optics", Tier.MONOCRYSTAL, null),
        CRYSTAL_HEART(Slot.HEART, "Crystal Heart", Tier.MONOCRYSTAL, null),
        VACUUM_LUNGS(Slot.LUNGS, "Vacuum Lungs", Tier.MONOCRYSTAL, null),
        LATTICE_SPINE(Slot.SPINE, "Lattice Spine", Tier.MONOCRYSTAL, null),
        MONOCRYSTAL_EDGE(Slot.ARMS, "Monocrystal Edge", Tier.MONOCRYSTAL, null),
        ZERO_G_LEGS(Slot.LEGS, "Zero-G Legs", Tier.MONOCRYSTAL, null),
        CRYSTAL_SKIN(Slot.SKIN, "Crystal Skin", Tier.MONOCRYSTAL, null),
        // the special ones: a power on the quick wheel (or, the Phase Skin, a save)
        ORACLE_JACK(Slot.BRAIN, "Oracle Jack", Tier.SPECIAL, "◇ Neural Scan"),
        VECTOR_LEGS(Slot.LEGS, "Vector Legs", Tier.SPECIAL, "◇ Zero-G Dash"),
        RESONANCE_HEART(Slot.HEART, "Resonance Heart", Tier.SPECIAL, "◇ Overpulse"),
        PHASE_SKIN(Slot.SKIN, "Phase Skin", Tier.SPECIAL, null),
        // the originals, refined
        REFINED_CORTEX_OVERCLOCK(CORTEX_OVERCLOCK),
        REFINED_SYNAPTIC_DAMPENER(SYNAPTIC_DAMPENER),
        REFINED_DIRECT_LINK_OPTICS(DIRECT_LINK_OPTICS),
        REFINED_ADRENAL_STABILIZER(ADRENAL_STABILIZER),
        REFINED_REINFORCED_LUNGS(REINFORCED_LUNGS),
        REFINED_SPINAL_INTERFACE(SPINAL_INTERFACE),
        REFINED_NEURAL_SHUNT(NEURAL_SHUNT),
        REFINED_MYOMER_FIBERS(MYOMER_FIBERS),
        REFINED_REALIZER_GRIP(REALIZER_GRIP),
        REFINED_KINETIC_LEGS(KINETIC_LEGS),
        REFINED_SUBDERMAL_WEAVE(SUBDERMAL_WEAVE);

        public final Slot slot;
        public final String title;
        public final Tier tier;
        /** Its quick-wheel power's name (the special ones), else null. */
        public final String power;
        private final Implant refines;

        Implant(Slot slot, String title) {
            this(slot, title, Tier.BASIC, null);
        }

        Implant(Slot slot, String title, Tier tier, String power) {
            this.slot = slot;
            this.title = title;
            this.tier = tier;
            this.power = power;
            this.refines = null;
        }

        Implant(Implant refines) {
            this.slot = refines.slot;
            this.title = "Refined " + refines.title;
            this.tier = Tier.REFINED;
            this.power = null;
            this.refines = refines;
        }

        public String id() { return name().toLowerCase(Locale.ROOT); }

        /** What it works as: a refined one, the original it refines; any other, itself. */
        public Implant base() { return refines == null ? this : refines; }

        public boolean refined() { return refines != null; }

        /** Its refined version (an original), else null. */
        public Implant refinedVersion() {
            for (Implant i : values()) if (i.refines == this) return i;
            return null;
        }

        /** The one whose quick-wheel power this is, or null. */
        public static Implant ofPower(String name) {
            if (name == null) return null;
            for (Implant i : values()) if (i.power != null && i.power.equals(name)) return i;
            return null;
        }

        /** Made in the Zero-G Foundry: the Monocrystal tier, the special ones and the refined ones, in that order. */
        public static List<Implant> foundry() {
            List<Implant> out = new ArrayList<>();
            for (Implant i : values()) if (i.tier != Tier.BASIC) out.add(i);
            return out;
        }

        public static Implant of(String s) {
            for (Implant x : values()) if (x.id().equalsIgnoreCase(s == null ? "" : s.trim())) return x;
            return null;
        }
    }

    // ================================================================================================================ the rules
    /** The station: power, how long surgery takes, what it costs the patient. */
    public record StationRules(boolean enabled, boolean wizardsOnly, int capacity, int maxInput, int fePerImplant, int surgerySeconds, int surgeryDamage,
                               int surgeryStrain, int reach) {
        public static final StationRules DEFAULT = new StationRules(true, true, 100_000, 2_000, 10_000, 5, 2, 10, 4);
    }

    /**
     * Strain: what builds it (hundredths of strain per point of heat, per technique, per melee hit with Myomer fibers), resting
     * (seconds without strain before it drains, and hundredths a second), the stages (percent), and the blackout.
     */
    public record StrainRules(int perHeat, int perTechnique, int perMeleeHit, int restDelaySeconds, int drainPerSecond, boolean sleepClears,
                              int headachePercent, int blurPercent, int heavyPercent, int blackoutSeconds, int blackoutAfterPercent, int implantsOffSeconds,
                              boolean resetOnDeath) {
        public static final StrainRules DEFAULT = new StrainRules(3, 300, 50, 8, 100, true, 40, 60, 80, 6, 75, 20, true);
    }

    /** Tolerance: how much implant load a Wizard takes, and what each point over it does. */
    public record ToleranceRules(int base, int levelsPerPoint, int overloadGainPercent, int overloadStrainPerSecond) {
        public static final ToleranceRules DEFAULT = new ToleranceRules(8, 10, 15, 10);
    }

    /** Every implant's load and numbers (percents unless said; strain in hundredths). */
    public record ImplantRules(
            int cortexLoad, int cortexBandwidth, int cortexRechargePercent, int cortexStrainPercent,
            int dampenerLoad, int dampenerStrainPercent, int dampenerAttackSpeedPercent,
            int opticsLoad, int opticsDamagePercent, int opticsScannerPercent, int opticsBlindSeconds,
            int adrenalLoad, int adrenalStrainPercent, int adrenalHealthPercent, int adrenalSeconds, int adrenalCooldownSeconds, int adrenalMaxHealth,
            int lungsLoad, int lungsHeatPercent, int lungsAir, int lungsDrainPercent,
            int spineLoad, int spineBandwidth, int spineBlackoutPercent,
            int shuntLoad, int shuntDrainPercent, int shuntBandwidth,
            int myomerLoad, int myomerDamagePercent, int myomerSpeedPercent,
            int gripLoad, int gripHeatPercent, int gripSpeedPercent,
            int legsLoad, int legsSpeedPercent, int legsSafeFall, int legsFlightPercent,
            int weaveLoad, int weaveArmor, int weaveToughness, int weaveSlowPercent) {
        public static final ImplantRules DEFAULT = new ImplantRules(
                4, 3, 15, 50,
                3, 30, 10,
                3, 15, 50, 3,
                3, 15, 30, 6, 60, 2,
                2, 15, 2, 20,
                4, 2, 50,
                3, 50, 1,
                3, 20, 10,
                2, 20, 10,
                3, 15, 6, 10,
                2, 4, 2, 5);

        public int load(Implant i) {
            return Math.max(0, switch (i) {
                case CORTEX_OVERCLOCK -> cortexLoad;
                case SYNAPTIC_DAMPENER -> dampenerLoad;
                case DIRECT_LINK_OPTICS -> opticsLoad;
                case ADRENAL_STABILIZER -> adrenalLoad;
                case REINFORCED_LUNGS -> lungsLoad;
                case SPINAL_INTERFACE -> spineLoad;
                case NEURAL_SHUNT -> shuntLoad;
                case MYOMER_FIBERS -> myomerLoad;
                case REALIZER_GRIP -> gripLoad;
                case KINETIC_LEGS -> legsLoad;
                case SUBDERMAL_WEAVE -> weaveLoad;
                default -> MonoRules.DEFAULT.load(i, this);         // the newer ones: Rules.load has the server's numbers
            });
        }
    }

    /**
     * The Monocrystal cyberware's numbers (docs/34): refining; the eight of the Monocrystal tier; the four special ones; the
     * Foundry's time. Percents unless said; strain in hundredths of a percent; times in seconds unless said.
     */
    public record MonoRules(
            int refinedBenefitPercent, int refinedDrawbackPercent, int refinedExtraLoad,
            int latticeLoad, int latticeBandwidth, int latticeRechargePercent, int latticeStrainPercent,
            int monoOpticsLoad, int monoOpticsDamagePercent, int monoOpticsScannerPercent, int monoOpticsBlindSeconds,
            int heartLoad, int heartHealth, int heartStrainPercent, int heartFirePercent,
            int vacuumLungsLoad, int vacuumAirPercent, int vacuumHeatPercent, int vacuumDrainPercent,
            int latticeSpineLoad, int latticeSpineBandwidth, int latticeSpineStrainPercent,
            int edgeLoad, int edgeDamagePercent, int edgeSpeedPercent, int edgeMeleeStrain,
            int zeroGLoad, int zeroGSpeedPercent, int zeroGSafeFall, int zeroGFlightPercent,
            int crystalSkinLoad, int crystalSkinArmor, int crystalSkinToughness, int crystalSkinProjectilePercent, int crystalSkinSlowPercent,
            int oracleLoad, int oracleRadius, int oracleSeconds, int oracleStrain, int oracleRecharge,
            int vectorLoad, int vectorDistance, int vectorStrain, int vectorRecharge,
            int resonanceLoad, int resonanceStrainPercent, int resonanceRecharge,
            int phaseLoad, int phaseCooldown, int phaseUntouchableTicks, int phaseStrain,
            int foundrySeconds) {
        public static final MonoRules DEFAULT = new MonoRules(
                150, 50, 1,
                5, 5, 25, 25,
                5, 25, 100, 3,
                5, 4, 20, 50,
                5, 25, 25, 20,
                5, 4, 15,
                5, 35, 15, 75,
                5, 20, 10, 15,
                5, 6, 3, 25, 8,
                4, 32, 10, 400, 30,
                4, 8, 200, 4,
                4, 50, 60,
                4, 300, 40, 2500,
                45);

        /** A newer implant's load (a refined one: its original's and refinedExtraLoad more). */
        public int load(Implant i, ImplantRules old) {
            if (i.refined()) return Math.max(0, old.load(i.base()) + refinedExtraLoad);
            return Math.max(0, switch (i) {
                case LATTICE_CORTEX -> latticeLoad;
                case MONOCRYSTAL_OPTICS -> monoOpticsLoad;
                case CRYSTAL_HEART -> heartLoad;
                case VACUUM_LUNGS -> vacuumLungsLoad;
                case LATTICE_SPINE -> latticeSpineLoad;
                case MONOCRYSTAL_EDGE -> edgeLoad;
                case ZERO_G_LEGS -> zeroGLoad;
                case CRYSTAL_SKIN -> crystalSkinLoad;
                case ORACLE_JACK -> oracleLoad;
                case VECTOR_LEGS -> vectorLoad;
                case RESONANCE_HEART -> resonanceLoad;
                case PHASE_SKIN -> phaseLoad;
                default -> old.load(i);
            });
        }

        /** Its power's strain (hundredths) and recharge (seconds); 0 for one without. */
        public int powerStrain(Implant i) {
            return Math.max(0, switch (i) {
                case ORACLE_JACK -> oracleStrain;
                case VECTOR_LEGS -> vectorStrain;
                default -> 0;
            });
        }

        public int powerRecharge(Implant i) {
            return Math.max(0, switch (i) {
                case ORACLE_JACK -> oracleRecharge;
                case VECTOR_LEGS -> vectorRecharge;
                case RESONANCE_HEART -> resonanceRecharge;
                default -> 0;
            });
        }
    }

    public record Rules(StationRules station, StrainRules strain, ToleranceRules tolerance, ImplantRules implants, MonoRules mono) {
        public static final Rules DEFAULT = new Rules(StationRules.DEFAULT, StrainRules.DEFAULT, ToleranceRules.DEFAULT, ImplantRules.DEFAULT, MonoRules.DEFAULT);

        /** The original four parts, with the Monocrystal numbers at their defaults. */
        public Rules(StationRules station, StrainRules strain, ToleranceRules tolerance, ImplantRules implants) {
            this(station, strain, tolerance, implants, MonoRules.DEFAULT);
        }

        public Rules {
            if (mono == null) mono = MonoRules.DEFAULT;
        }

        /** Any implant's load, with this server's numbers. */
        public int load(Implant i) {
            return i.tier == Tier.BASIC ? implants.load(i) : mono.load(i, implants);
        }
    }

    /** The Foundry's Implants page's line under the name: its slot and kind. */
    public static String foundryLine(Implant i) {
        return switch (i.tier) {
            case REFINED -> i.slot.title + " · an original, refined";
            case SPECIAL -> i.slot.title + " · special" + (i.power != null ? ": " + i.power : ", a save");
            case MONOCRYSTAL -> i.slot.title + " · Monocrystal tier";
            default -> i.slot.title;
        };
    }

    /** What the Zero-G Foundry takes to make each of the newer implants ("count item_id" lines, as the parts' are). */
    public static List<String> materials(Implant i) {
        if (i.refined()) return List.of("1 datealive:" + i.base().id(), "4 datealive:monocrystal_shard", "1 datealive:realizer_circuit");
        List<String> out = new ArrayList<>();
        if (i.tier == Tier.SPECIAL) out.addAll(List.of("1 datealive:dem_data_core", "8 datealive:monocrystal_shard", "2 datealive:realizer_circuit"));
        else if (i.tier == Tier.MONOCRYSTAL) out.addAll(List.of("6 datealive:monocrystal_shard", "2 datealive:nibelcol_fragment", "2 datealive:realizer_circuit",
                "1 datealive:adeptus_grade_alloy"));
        else return List.of();
        out.add(switch (i) {
            case LATTICE_CORTEX -> "1 datealive:adeptus_insignia";
            case LATTICE_SPINE -> "2 datealive:realizite_ingot";
            case MONOCRYSTAL_OPTICS -> "1 minecraft:ender_eye";
            case CRYSTAL_HEART -> "1 datealive:condensed_reiryoku_cell";
            case VACUUM_LUNGS -> "2 minecraft:phantom_membrane";
            case MONOCRYSTAL_EDGE -> "1 minecraft:netherite_scrap";
            case ZERO_G_LEGS -> "1 datealive:vector_thrusters";
            case CRYSTAL_SKIN -> "2 datealive:bandersnatch_plating";
            case ORACLE_JACK -> "1 minecraft:spyglass";
            case VECTOR_LEGS -> "1 datealive:burst_thrusters";
            case RESONANCE_HEART -> "1 datealive:quantum_battery_cell";
            default -> "1 minecraft:totem_of_undying";                  // the Phase Skin
        });
        return out;
    }

    // ================================================================================================================ what's installed
    /** Installed implants as text: "brain=cortex_overclock,eyes=direct_link_optics". Unknown or misplaced ones are dropped. */
    public static Map<Slot, Implant> parse(String s) {
        Map<Slot, Implant> out = new EnumMap<>(Slot.class);
        if (s == null || s.isBlank()) return out;
        for (String part : s.split(",")) {
            int e = part.indexOf('=');
            if (e <= 0) continue;
            Slot slot = Slot.of(part.substring(0, e));
            Implant imp = Implant.of(part.substring(e + 1));
            if (slot != null && imp != null && imp.slot == slot) out.put(slot, imp);
        }
        return out;
    }

    public static String format(Map<Slot, Implant> m) {
        StringBuilder sb = new StringBuilder();
        for (Slot s : Slot.values()) {
            Implant i = m.get(s);
            if (i == null) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(s.id()).append('=').append(i.id());
        }
        return sb.toString();
    }

    /** The load the installed implants put on her (the newer ones at their default numbers: use the Rules one). */
    public static int load(Map<Slot, Implant> m, ImplantRules r) {
        int n = 0;
        for (Implant i : m.values()) n += r.load(i);
        return n;
    }

    /** The load the installed implants put on her, with this server's numbers. */
    public static int load(Map<Slot, Implant> m, Rules r) {
        int n = 0;
        for (Implant i : m.values()) n += r.load(i);
        return n;
    }

    /** What a Wizard of this level tolerates. */
    public static int tolerance(int wizardLevel, ToleranceRules r) {
        return Math.max(0, r.base() + (r.levelsPerPoint() > 0 ? Math.max(0, wizardLevel) / r.levelsPerPoint() : 0));
    }

    public static int overload(int load, int tolerance) {
        return Math.max(0, load - tolerance);
    }

    // ================================================================================================================ what they do
    /**
     * Everything her implants do together. {@code online} false (a blackout's after-effect, or the gamerule off): nothing but the
     * overload still counts. {@code drawbacks} false: no drawbacks.
     */
    public record Effects(int bandwidth, int rechargePercent, int techniqueStrainPercent, int buildupPercent, int overloadPerSecond,
                          int weaponDamagePercent, int scannerPercent, boolean opticsBlind, int shotHeatPercent, int flightHeatPercent, int flightSpeedPercent,
                          int attackDamagePercent, int attackSpeedPercent, int moveSpeedPercent, int armor, int toughness, int maxHealth, int safeFall, int air,
                          int drainPercent, int blackoutPercent, boolean instantRecalibrate, boolean adrenal, int meleeStrain) {
        public static final Effects NONE = new Effects(0, 0, 100, 100, 0, 100, 100, false, 100, 100, 100, 0, 0, 0, 0, 0, 0, 0, 0, 100, 100, false, false, 0);
    }

    public static Effects effects(Map<Slot, Implant> m, int tolerance, Rules rules, boolean online, boolean drawbacks) {
        ImplantRules r = rules.implants();
        MonoRules mo = rules.mono();
        int over = overload(load(m, rules), tolerance);
        int bw = 0, recharge = 0, techStrain = 100, buildDown = 0, dmg = 100, scan = 100, shot = 100, flightHeat = 100, flightSpeed = 100;
        int atkDmg = 0, atkSpeed = 0, move = 0, armor = 0, tough = 0, health = 0, fall = 0, air = 0, drain = 100, blackout = 100, melee = 0;
        boolean blind = false, instant = false, adrenal = false;
        if (online) {
            for (Implant i0 : m.values()) {
                int up = i0.refined() ? mo.refinedBenefitPercent() : 100, dn = i0.refined() ? mo.refinedDrawbackPercent() : 100;
                switch (i0.base()) {
                    case CORTEX_OVERCLOCK -> {
                        bw += pct(r.cortexBandwidth(), up);
                        recharge += pct(r.cortexRechargePercent(), up);
                        if (drawbacks) techStrain += pct(r.cortexStrainPercent(), dn);
                    }
                    case SYNAPTIC_DAMPENER -> {
                        buildDown += pct(r.dampenerStrainPercent(), up);
                        if (drawbacks) atkSpeed -= pct(r.dampenerAttackSpeedPercent(), dn);
                    }
                    case DIRECT_LINK_OPTICS -> {
                        dmg += pct(r.opticsDamagePercent(), up);
                        scan += pct(r.opticsScannerPercent(), up);
                        blind |= drawbacks && pct(r.opticsBlindSeconds(), dn) > 0;
                    }
                    case ADRENAL_STABILIZER -> {
                        buildDown += pct(r.adrenalStrainPercent(), up);
                        adrenal = true;
                        if (drawbacks) health -= pct(r.adrenalMaxHealth(), dn);
                    }
                    case REINFORCED_LUNGS -> {
                        flightHeat -= pct(r.lungsHeatPercent(), up);
                        air += pct(r.lungsAir(), up);
                        if (drawbacks) drain -= pct(r.lungsDrainPercent(), dn);
                    }
                    case SPINAL_INTERFACE -> {
                        bw += pct(r.spineBandwidth(), up);
                        instant = true;
                        if (drawbacks) blackout += pct(r.spineBlackoutPercent(), dn);
                    }
                    case NEURAL_SHUNT -> {
                        drain += pct(r.shuntDrainPercent(), up);
                        if (drawbacks) bw -= pct(r.shuntBandwidth(), dn);
                    }
                    case MYOMER_FIBERS -> {
                        atkDmg += pct(r.myomerDamagePercent(), up);
                        atkSpeed += pct(r.myomerSpeedPercent(), up);
                        if (drawbacks) melee += pct(rules.strain().perMeleeHit(), dn);
                    }
                    case REALIZER_GRIP -> {
                        shot -= pct(r.gripHeatPercent(), up);
                        if (drawbacks) atkSpeed -= pct(r.gripSpeedPercent(), dn);
                    }
                    case KINETIC_LEGS -> {
                        move += pct(r.legsSpeedPercent(), up);
                        fall += pct(r.legsSafeFall(), up);
                        if (drawbacks) flightSpeed -= pct(r.legsFlightPercent(), dn);
                    }
                    case SUBDERMAL_WEAVE -> {
                        armor += pct(r.weaveArmor(), up);
                        tough += pct(r.weaveToughness(), up);
                        if (drawbacks) move -= pct(r.weaveSlowPercent(), dn);
                    }
                    // the Monocrystal tier
                    case LATTICE_CORTEX -> {
                        bw += mo.latticeBandwidth();
                        recharge += mo.latticeRechargePercent();
                        if (drawbacks) techStrain += mo.latticeStrainPercent();
                    }
                    case MONOCRYSTAL_OPTICS -> {
                        dmg += mo.monoOpticsDamagePercent();
                        scan += mo.monoOpticsScannerPercent();
                        blind |= drawbacks && mo.monoOpticsBlindSeconds() > 0;
                    }
                    case CRYSTAL_HEART -> {
                        health += mo.heartHealth();
                        buildDown += mo.heartStrainPercent();
                    }
                    case VACUUM_LUNGS -> {
                        flightHeat -= mo.vacuumHeatPercent();
                        if (drawbacks) drain -= mo.vacuumDrainPercent();
                    }
                    case LATTICE_SPINE -> {
                        bw += mo.latticeSpineBandwidth();
                        instant = true;
                        if (drawbacks) buildDown -= mo.latticeSpineStrainPercent();
                    }
                    case MONOCRYSTAL_EDGE -> {
                        atkDmg += mo.edgeDamagePercent();
                        atkSpeed += mo.edgeSpeedPercent();
                        if (drawbacks) melee += mo.edgeMeleeStrain();
                    }
                    case ZERO_G_LEGS -> {
                        move += mo.zeroGSpeedPercent();
                        fall += mo.zeroGSafeFall();
                        if (drawbacks) flightSpeed -= mo.zeroGFlightPercent();
                    }
                    case CRYSTAL_SKIN -> {
                        armor += mo.crystalSkinArmor();
                        tough += mo.crystalSkinToughness();
                        if (drawbacks) move -= mo.crystalSkinSlowPercent();
                    }
                    default -> { }                                     // the special ones: their powers (Extra), nothing here
                }
            }
        }
        int buildup = Math.max(10, 100 - buildDown + over * rules.tolerance().overloadGainPercent());
        return new Effects(bw, Math.min(90, recharge), Math.max(0, techStrain), buildup, over * rules.tolerance().overloadStrainPerSecond(),
                Math.max(0, dmg), Math.max(0, scan), blind, Math.max(0, shot), Math.max(0, flightHeat), Math.max(10, flightSpeed),
                atkDmg, Math.max(-90, atkSpeed), Math.max(-90, move), armor, tough, health, fall, air,
                Math.max(0, drain), Math.max(0, blackout), instant, adrenal, melee);
    }

    /** Hundredths of a percent as a percent: 400 is "4", 75 is "0.75". */
    static String pc(int hundredths) {
        return hundredths % 100 == 0 ? String.valueOf(hundredths / 100) : String.valueOf(hundredths / 100.0);
    }

    /** A share of a number: {@code v} at {@code percent}% (a refined implant's good, or its halved drawback). */
    static int pct(int v, int percent) {
        return (int) ((long) v * Math.max(0, percent) / 100);
    }

    /**
     * What the newer implants do beyond the numbers in Effects (docs/34): night vision; how long explosions and solar flares blind
     * her; fire's and projectiles' damage to her (percent); how fast the vacuum takes her air (percent); whether orbit's
     * knockback leaves her be; the Adrenal Stabilizer's seconds; the Phase Skin; the quick-wheel powers she has.
     */
    public record Extra(boolean nightVision, int explosionBlindSeconds, int flareBlindSeconds, int firePercent, int projectilePercent, int vacuumAirPercent,
                        boolean steadyInOrbit, int adrenalSeconds, boolean phase, List<Implant> powers) {
        public static final Extra NONE = new Extra(false, 0, 0, 100, 100, 100, false, 0, false, List.of());
    }

    public static Extra extra(Map<Slot, Implant> m, Rules rules, boolean online, boolean drawbacks) {
        if (!online || m.isEmpty()) return Extra.NONE;
        ImplantRules r = rules.implants();
        MonoRules mo = rules.mono();
        boolean night = false, steady = false, phase = false;
        int boom = 0, flare = 0, fire = 100, shots = 100, vacuum = 100, adrenal = 0;
        List<Implant> powers = new ArrayList<>();
        for (Implant i0 : m.values()) {
            int up = i0.refined() ? mo.refinedBenefitPercent() : 100, dn = i0.refined() ? mo.refinedDrawbackPercent() : 100;
            switch (i0.base()) {
                case DIRECT_LINK_OPTICS -> {
                    if (drawbacks) boom = Math.max(boom, pct(r.opticsBlindSeconds(), dn));
                }
                case ADRENAL_STABILIZER -> adrenal = Math.max(adrenal, pct(r.adrenalSeconds(), up));
                case MONOCRYSTAL_OPTICS -> {
                    night = true;
                    if (drawbacks) {
                        boom = Math.max(boom, mo.monoOpticsBlindSeconds());
                        flare = Math.max(flare, mo.monoOpticsBlindSeconds());
                    }
                }
                case CRYSTAL_HEART -> {
                    if (drawbacks) fire += mo.heartFirePercent();
                }
                case VACUUM_LUNGS -> vacuum = Math.min(vacuum, mo.vacuumAirPercent());
                case ZERO_G_LEGS -> steady = true;
                case CRYSTAL_SKIN -> shots -= mo.crystalSkinProjectilePercent();
                case PHASE_SKIN -> phase = true;
                default -> { }
            }
            if (i0.power != null) powers.add(i0);
        }
        return new Extra(night, boom, flare, Math.max(0, fire), Math.max(0, shots), Math.max(0, Math.min(100, vacuum)), steady, adrenal, phase, List.copyOf(powers));
    }

    // ================================================================================================================ the special ones
    /** The Phase Skin: whether it's ready (its cooldown over). */
    public static boolean phaseReady(long now, long lastSaved, MonoRules r) {
        return lastSaved <= 0 || now - lastSaved >= Math.max(0, r.phaseCooldown()) * 20L;
    }

    /** The Overpulse: strain (hundredths) for the heat it vents (heat in Wizards.UNIT a percent of the suit). */
    public static int overpulseStrain(long heatUnits, MonoRules r) {
        if (heatUnits <= 0) return 0;
        return (int) Math.min(MAX_STRAIN, heatUnits * 100 / Wizards.UNIT * Math.max(0, r.resonanceStrainPercent()) / 100);
    }

    /** The Zero-G Dash's push for a dash of about {@code distance} blocks (air drag eats about nine tenths of a tick's speed). */
    public static double dashSpeed(int distance) {
        return Math.max(0, distance) / 10.0;
    }

    // ================================================================================================================ strain
    /** Strain from heat added to her suit or weapons (in Wizards.UNIT a point), scaled by her buildup. */
    public static int fromHeat(long heatUnits, int buildupPercent, StrainRules r) {
        if (heatUnits <= 0 || r.perHeat() <= 0) return 0;
        long base = heatUnits * r.perHeat() / Wizards.UNIT;
        return (int) Math.min(MAX_STRAIN, base * Math.max(0, buildupPercent) / 100);
    }

    /** Strain from a technique. */
    public static int fromTechnique(int buildupPercent, int techniqueStrainPercent, StrainRules r) {
        long v = (long) Math.max(0, r.perTechnique()) * Math.max(0, techniqueStrainPercent) / 100 * Math.max(0, buildupPercent) / 100;
        return (int) Math.min(MAX_STRAIN, v);
    }

    /** Strain from anything else (surgery, a melee hit), scaled by her buildup. */
    public static int scaled(int hundredths, int buildupPercent) {
        return (int) Math.min(MAX_STRAIN, (long) Math.max(0, hundredths) * Math.max(0, buildupPercent) / 100);
    }

    /** Strain after adding {@code add} (never past the top; with blackouts off, never at it). */
    public static int add(int strain, int add, boolean blackouts) {
        int top = blackouts ? MAX_STRAIN : MAX_STRAIN - 1;
        return Math.max(0, Math.min(top, strain + Math.max(0, add)));
    }

    /**
     * A second of rest: strain drains once nothing has added to it for restDelaySeconds (scaled by her drain percent); while
     * overloaded, the overload adds to it instead of letting it drain fully.
     */
    public static int second(int strain, long secondsSinceGain, int drainPercent, int overloadPerSecond, boolean blackouts, StrainRules r) {
        int s = strain;
        if (overloadPerSecond > 0) s = add(s, overloadPerSecond, blackouts);
        if (secondsSinceGain >= Math.max(0, r.restDelaySeconds())) {
            int drain = (int) ((long) Math.max(0, r.drainPerSecond()) * Math.max(0, drainPercent) / 100);
            s = Math.max(0, s - drain);
        }
        return s;
    }

    public enum Stage {
        CLEAR("Clear"), HEADACHE("Migraine"), BLUR("Blurred vision"), HEAVY("Neural overload"), BLACKOUT("BLACKOUT");
        public final String title;
        Stage(String title) { this.title = title; }
    }

    public static Stage stage(int strain, StrainRules r) {
        int pct = strain / 100;
        if (strain >= MAX_STRAIN) return Stage.BLACKOUT;
        if (pct >= r.heavyPercent()) return Stage.HEAVY;
        if (pct >= r.blurPercent()) return Stage.BLUR;
        if (pct >= r.headachePercent()) return Stage.HEADACHE;
        return Stage.CLEAR;
    }

    /** How long a blackout lasts, in ticks. */
    public static int blackoutTicks(int blackoutPercent, StrainRules r) {
        return (int) Math.max(20, (long) Math.max(0, r.blackoutSeconds()) * 20 * Math.max(0, blackoutPercent) / 100);
    }

    /** Strain when she comes to. */
    public static int afterBlackout(StrainRules r) {
        return Math.max(0, Math.min(MAX_STRAIN - 1, r.blackoutAfterPercent() * 100));
    }

    /** The HUD's colour for her strain. */
    public static int colour(Stage s) {
        return switch (s) {
            case CLEAR -> 0xFFB48CFF;
            case HEADACHE -> 0xFFD070FF;
            case BLUR -> 0xFFFF60C0;
            case HEAVY -> 0xFFFF3060;
            case BLACKOUT -> 0xFFFF2020;
        };
    }

    /** The vignette's darkness over the screen edge (0-255) for her strain; full black in a blackout. */
    public static int vignette(int strain, StrainRules r) {
        Stage s = stage(strain, r);
        if (s == Stage.BLACKOUT) return 255;
        if (s.ordinal() < Stage.BLUR.ordinal()) return 0;
        int from = r.blurPercent() * 100, span = Math.max(1, MAX_STRAIN - from);
        return 60 + (int) ((long) 140 * Math.max(0, strain - from) / span);
    }

    public static String percent(int strain) {
        return strain / 100 + "%";
    }

    // ================================================================================================================ surgery
    /** What a surgery would do: implants to install (by slot), slots to empty, and its FE. */
    public record Plan(Map<Slot, Implant> install, List<Slot> remove, int changes, int fe) {
        public boolean empty() { return changes == 0; }
    }

    /**
     * The surgery from what's staged in the station's slots (null where empty; anything but an implant for that slot is left
     * out) and the slots marked to empty (bit per Slot ordinal).
     */
    public static Plan plan(Map<Slot, Implant> installed, Implant[] staged, int marks, StationRules r) {
        Map<Slot, Implant> in = new EnumMap<>(Slot.class);
        List<Slot> out = new ArrayList<>();
        for (Slot s : Slot.values()) {
            Implant st = staged != null && s.ordinal() < staged.length ? staged[s.ordinal()] : null;
            if (st != null && st.slot == s && st != installed.get(s)) in.put(s, st);
            else if (st == null && (marks & (1 << s.ordinal())) != 0 && installed.get(s) != null) out.add(s);
        }
        int changes = in.size() + out.size();
        return new Plan(in, out, changes, (int) Math.min(Integer.MAX_VALUE, (long) changes * Math.max(0, r.fePerImplant())));
    }

    /** What's installed after it. */
    public static Map<Slot, Implant> after(Map<Slot, Implant> installed, Plan p) {
        Map<Slot, Implant> m = new EnumMap<>(Slot.class);
        m.putAll(installed);
        for (Slot s : p.remove()) m.remove(s);
        m.putAll(p.install());
        return m;
    }

    /** Why she can't have this surgery (null: she can). */
    public static String refusal(boolean ruleOn, boolean wizard, Plan p, long energy, StationRules r) {
        if (!ruleOn || !r.enabled()) return "Neural implants are off on this server";
        if (r.wizardsOnly() && !wizard) return "Only a licensed Wizard's body takes DEM implants";
        if (p.empty()) return "Nothing to do: add an implant, or click one of yours to remove it";
        if (energy < p.fe()) return "Not enough power: it needs " + p.fe() + " FE";
        return null;
    }

    /** The damage surgery does (half-hearts), never more than leaves her at one. */
    public static float surgeryDamage(int changes, float health, StationRules r) {
        float d = (float) changes * Math.max(0, r.surgeryDamage());
        return Math.max(0F, Math.min(d, health - 1.0F));
    }

    // ================================================================================================================ the window
    /** The station's window (PowerScreen, Kind SURGERY): where each body slot sits, the figure, the side panel. */
    public static final class Station {
        private Station() {}
        public static final int LEFT_X = 8, RIGHT_X = 86, FIRST_Y = 18, STEP = 22, FIGURE_X = 30, FIGURE_W = 52, PANEL_X = 110, PANEL_W = 58;
        public static final int OPERATE_X = PANEL_X, OPERATE_Y = 84, OPERATE_W = PANEL_W, OPERATE_H = 14, OPERATE = 8;

        /** A slot's place: the left column top to bottom (brain, heart, arms, legs), the right (eyes, lungs, spine, skin). */
        public static int[] at(Slot s) {
            return switch (s) {
                case BRAIN -> new int[]{LEFT_X, FIRST_Y};
                case HEART -> new int[]{LEFT_X, FIRST_Y + STEP};
                case ARMS -> new int[]{LEFT_X, FIRST_Y + 2 * STEP};
                case LEGS -> new int[]{LEFT_X, FIRST_Y + 3 * STEP};
                case EYES -> new int[]{RIGHT_X, FIRST_Y};
                case LUNGS -> new int[]{RIGHT_X, FIRST_Y + STEP};
                case SPINE -> new int[]{RIGHT_X, FIRST_Y + 2 * STEP};
                case SKIN -> new int[]{RIGHT_X, FIRST_Y + 3 * STEP};
            };
        }

        /** Where on the figure each slot's line points (a point on the body). */
        public static int[] bodyPoint(Slot s) {
            int cx = FIGURE_X + FIGURE_W / 2;
            return switch (s) {
                case BRAIN -> new int[]{cx - 2, 22};
                case EYES -> new int[]{cx + 2, 26};
                case HEART -> new int[]{cx - 3, 44};
                case LUNGS -> new int[]{cx + 3, 44};
                case SPINE -> new int[]{cx + 1, 60};
                case ARMS -> new int[]{cx - 13, 62};
                case LEGS -> new int[]{cx - 5, 88};
                case SKIN -> new int[]{cx + 6, 76};
            };
        }

        public enum Status {
            IDLE("Add implants to their slots, or click yours to remove"), READY("Ready: press Operate"), OPERATING("Operating: hold still"),
            NO_POWER("Not enough power for this surgery"), DONE("Done. Give it a moment to settle");
            public final String text;
            Status(String text) { this.text = text; }
        }

        /** The side panel's lines for whoever is looking: {y, text}. */
        public static List<Object[]> panel(Map<Slot, Implant> installed, int tolerance, int strain, long energy, int changes, long fe, int secondsLeft, Rules r) {
            List<Object[]> out = new ArrayList<>();
            int load = load(installed, r);
            out.add(new Object[]{20, (load > tolerance ? "§c" : "") + "Load " + load + "/" + tolerance});
            out.add(new Object[]{32, "Strain " + percent(strain)});
            out.add(new Object[]{44, "Power " + Power.fe(energy).replace(" FE", "")});
            if (secondsLeft > 0) out.add(new Object[]{56, "Time " + secondsLeft + "s"});
            else if (changes > 0) {
                out.add(new Object[]{56, changes + (changes == 1 ? " change" : " changes")});
                out.add(new Object[]{68, "Needs " + Power.fe(fe).replace(" FE", "")});
            }
            return out;
        }
    }

    /** The tooltip's lines for an implant: its slot and load, what it gives (+) and what it costs (-). */
    public static List<String> describe(Implant i0, Rules rules) {
        ImplantRules r = rules.implants();
        MonoRules mo = rules.mono();
        StrainRules s = rules.strain();
        int up = i0.refined() ? mo.refinedBenefitPercent() : 100, dn = i0.refined() ? mo.refinedDrawbackPercent() : 100;
        List<String> out = new ArrayList<>();
        out.add("§7" + i0.slot.title + " · load " + rules.load(i0) + (i0.tier == Tier.BASIC ? "" : " · " + i0.tier.title));
        switch (i0.base()) {
            case CORTEX_OVERCLOCK -> {
                out.add("§a+" + pct(r.cortexBandwidth(), up) + " Realizer bandwidth");
                out.add("§a" + pct(r.cortexRechargePercent(), up) + "% faster technique recharge");
                out.add("§c-Techniques strain you " + pct(r.cortexStrainPercent(), dn) + "% more");
            }
            case SYNAPTIC_DAMPENER -> {
                out.add("§aStrain builds " + pct(r.dampenerStrainPercent(), up) + "% slower");
                out.add("§c-" + pct(r.dampenerAttackSpeedPercent(), dn) + "% attack speed");
            }
            case DIRECT_LINK_OPTICS -> {
                out.add("§a+" + pct(r.opticsDamagePercent(), up) + "% Realizer weapon damage");
                out.add("§a+" + pct(r.opticsScannerPercent(), up) + "% Reiryoku Scanner range");
                out.add("§c-Explosions blind you for " + pct(r.opticsBlindSeconds(), dn) + "s");
            }
            case ADRENAL_STABILIZER -> {
                out.add("§aStrain builds " + pct(r.adrenalStrainPercent(), up) + "% slower");
                out.add("§aUnder " + r.adrenalHealthPercent() + "% health: Speed and Resistance" + (i0.refined() ? " (" + pct(r.adrenalSeconds(), up) + "s)" : ""));
                out.add("§c-" + pct(r.adrenalMaxHealth(), dn) + " max health");
            }
            case REINFORCED_LUNGS -> {
                out.add("§aFlight makes " + pct(r.lungsHeatPercent(), up) + "% less heat");
                out.add("§a+" + pct(r.lungsAir(), up) + " air underwater");
                out.add("§c-Strain drains " + pct(r.lungsDrainPercent(), dn) + "% slower");
            }
            case SPINAL_INTERFACE -> {
                out.add("§a+" + pct(r.spineBandwidth(), up) + " Realizer bandwidth");
                out.add("§aLoadout changes need no recalibrating");
                out.add("§c-Blackouts last " + pct(r.spineBlackoutPercent(), dn) + "% longer");
            }
            case NEURAL_SHUNT -> {
                out.add("§aStrain drains " + pct(r.shuntDrainPercent(), up) + "% faster");
                out.add("§c-" + pct(r.shuntBandwidth(), dn) + " Realizer bandwidth");
            }
            case MYOMER_FIBERS -> {
                out.add("§a+" + pct(r.myomerDamagePercent(), up) + "% attack damage");
                out.add("§a+" + pct(r.myomerSpeedPercent(), up) + "% attack speed");
                out.add("§c-Each melee hit: +" + pc(pct(s.perMeleeHit(), dn)) + "% strain");
            }
            case REALIZER_GRIP -> {
                out.add("§aRealizer weapons heat " + pct(r.gripHeatPercent(), up) + "% slower");
                out.add("§c-" + pct(r.gripSpeedPercent(), dn) + "% attack speed");
            }
            case KINETIC_LEGS -> {
                out.add("§a+" + pct(r.legsSpeedPercent(), up) + "% speed");
                out.add("§a" + pct(r.legsSafeFall(), up) + " more blocks of safe falling");
                out.add("§c-" + pct(r.legsFlightPercent(), dn) + "% flight speed");
            }
            case SUBDERMAL_WEAVE -> {
                out.add("§a+" + pct(r.weaveArmor(), up) + " armor, +" + pct(r.weaveToughness(), up) + " toughness");
                out.add("§c-" + pct(r.weaveSlowPercent(), dn) + "% speed");
            }
            case LATTICE_CORTEX -> {
                out.add("§a+" + mo.latticeBandwidth() + " Realizer bandwidth");
                out.add("§a" + mo.latticeRechargePercent() + "% faster recharge (techniques, core powers)");
                out.add("§c-Techniques strain you " + mo.latticeStrainPercent() + "% more");
            }
            case MONOCRYSTAL_OPTICS -> {
                out.add("§a+" + mo.monoOpticsDamagePercent() + "% Realizer weapon damage");
                out.add("§a+" + mo.monoOpticsScannerPercent() + "% Reiryoku Scanner range");
                out.add("§aNight vision");
                out.add("§c-Explosions and solar flares blind you for " + mo.monoOpticsBlindSeconds() + "s");
            }
            case CRYSTAL_HEART -> {
                out.add("§a+" + mo.heartHealth() + " max health");
                out.add("§aStrain builds " + mo.heartStrainPercent() + "% slower");
                out.add("§c-Fire hurts you " + mo.heartFirePercent() + "% more");
            }
            case VACUUM_LUNGS -> {
                out.add("§aIn orbit's vacuum your air goes at " + mo.vacuumAirPercent() + "% of the speed");
                out.add("§aFlight makes " + mo.vacuumHeatPercent() + "% less heat");
                out.add("§c-Strain drains " + mo.vacuumDrainPercent() + "% slower");
            }
            case LATTICE_SPINE -> {
                out.add("§a+" + mo.latticeSpineBandwidth() + " Realizer bandwidth");
                out.add("§aLoadout changes need no recalibrating");
                out.add("§c-Strain builds " + mo.latticeSpineStrainPercent() + "% faster");
            }
            case MONOCRYSTAL_EDGE -> {
                out.add("§a+" + mo.edgeDamagePercent() + "% attack damage");
                out.add("§a+" + mo.edgeSpeedPercent() + "% attack speed");
                out.add("§c-Each melee hit: +" + pc(mo.edgeMeleeStrain()) + "% strain");
            }
            case ZERO_G_LEGS -> {
                out.add("§a+" + mo.zeroGSpeedPercent() + "% speed");
                out.add("§a" + mo.zeroGSafeFall() + " more blocks of safe falling");
                out.add("§aOrbit's low gravity doesn't throw you further");
                out.add("§c-" + mo.zeroGFlightPercent() + "% flight speed");
            }
            case CRYSTAL_SKIN -> {
                out.add("§a+" + mo.crystalSkinArmor() + " armor, +" + mo.crystalSkinToughness() + " toughness");
                out.add("§aProjectiles do " + mo.crystalSkinProjectilePercent() + "% less");
                out.add("§c-" + mo.crystalSkinSlowPercent() + "% speed");
            }
            case ORACLE_JACK -> {
                out.add("§aQuick wheel: " + i0.power);
                out.add("§aEverything living within " + mo.oracleRadius() + " blocks glows for " + mo.oracleSeconds() + "s");
                out.add("§c-Each scan: +" + pc(mo.oracleStrain()) + "% strain (" + mo.oracleRecharge() + "s to recharge)");
            }
            case VECTOR_LEGS -> {
                out.add("§aQuick wheel: " + i0.power);
                out.add("§aA dash of about " + mo.vectorDistance() + " blocks where you look, even in mid-air");
                out.add("§c-Each dash: +" + pc(mo.vectorStrain()) + "% strain (" + mo.vectorRecharge() + "s to recharge)");
            }
            case RESONANCE_HEART -> {
                out.add("§aQuick wheel: " + i0.power);
                out.add("§aVents all your suit's heat at once, even overheated");
                out.add("§c-" + mo.resonanceStrainPercent() + "% of the heat it vents becomes strain (" + mo.resonanceRecharge() + "s to recharge)");
            }
            case PHASE_SKIN -> {
                out.add("§aA killing blow leaves you at one heart, untouchable for " + (mo.phaseUntouchableTicks() % 20 == 0 ? String.valueOf(mo.phaseUntouchableTicks() / 20) : String.valueOf(mo.phaseUntouchableTicks() / 20.0)) + "s");
                out.add("§aOnce every " + mo.phaseCooldown() + "s");
                out.add("§c-Each save: +" + pc(mo.phaseStrain()) + "% strain");
            }
            default -> { }
        }
        return out;
    }
}
