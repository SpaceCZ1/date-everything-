package datealive;

import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

@Mod(DateALiveMod.MODID)
public class DateALiveMod {
    public static final String MODID = "datealive";

    // === GAME RULES & DIMENSIONS ===
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.IntegerValue> MAX_SPIRITS_RULE =
            net.minecraft.world.level.GameRules.register("maxServerSpirits", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.IntegerValue.create(1));
    // Spirit progression (SpiritProgress), per world; its numbers are in the config's [progression]
    /** false: every spirit has every skill, the high astral dress and her full Reiryoku at once (no levels to earn). */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> PROGRESSION_RULE = net.minecraft.world.level.GameRules.register("spiritProgression", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Percent of the experience skills give (100 = as the config says, 200 = twice as fast, 0 = no leveling). */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.IntegerValue> XP_MULTIPLIER_RULE = net.minecraft.world.level.GameRules.register("spiritXpMultiplier", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.IntegerValue.create(100));
    /** Casting without enough Reiryoku, for health and Spiritual Instability. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> OVERDRAW_RULE = net.minecraft.world.level.GameRules.register("spiritOverdraw", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** The astral dress wearing out and tearing. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> DRESS_DAMAGE_RULE = net.minecraft.world.level.GameRules.register("astralDressDamage", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Shockwaves around a very unstable spirit. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> SHOCKWAVE_RULE = net.minecraft.world.level.GameRules.register("instabilityShockwaves", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Those shockwaves leaving small craters (only where mobGriefing is on too). */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> CRATER_RULE = net.minecraft.world.level.GameRules.register("instabilityCraters", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Formula Labs can research in this world. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> FORMULA_RESEARCH_RULE = net.minecraft.world.level.GameRules.register("formulaResearch", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** A research is a minigame; false = it just takes time (config autoResearchSeconds) and always succeeds. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> RESEARCH_MINIGAME_RULE = net.minecraft.world.level.GameRules.register("researchMinigame", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** How hard the research minigame is, in percent (25 to 300; 100 = the config's numbers). */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.IntegerValue> RESEARCH_DIFFICULTY_RULE = net.minecraft.world.level.GameRules.register("researchDifficulty", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.IntegerValue.create(100));
    /** Blank Formulas and Formula Blueprints turn up in structure chests. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> FORMULA_LOOT_RULE = net.minecraft.world.level.GameRules.register("formulaLoot", net.minecraft.world.level.GameRules.Category.DROPS, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    // Wizards (WizardProgress, WizardSuit), per world; their numbers are in the config's [wizard]
    /** false: every Wizard has every level's bandwidth and every technique at once (never the equipment: that's still crafted). */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> WIZARD_PROGRESSION_RULE = net.minecraft.world.level.GameRules.register("wizardProgression", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Percent of the experience Wizards earn (100 = as the config says, 0 = no leveling). */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.IntegerValue> WIZARD_XP_RULE = net.minecraft.world.level.GameRules.register("wizardXpMultiplier", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.IntegerValue.create(100));
    /** CR-Units and Realizer weapons heat up and lock out at the top. false: no heat at all. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> REALIZER_HEAT_RULE = net.minecraft.world.level.GameRules.register("realizerHeat", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Flight Thrusters let Wizards fly. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> WIZARD_FLIGHT_RULE = net.minecraft.world.level.GameRules.register("wizardFlight", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Realizer Licenses work: players can become Wizards. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> REALIZER_LICENSE_RULE = net.minecraft.world.level.GameRules.register("realizerLicenses", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** The Fabricator's tier II and III recipes need their blueprints (researched in a Formula Lab). false: none do. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> FABRICATOR_BLUEPRINT_RULE = net.minecraft.world.level.GameRules.register("fabricatorBlueprints", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** A Spirit Formula on a Blank Ritual with full Reiryoku Containers starts a spacequake. false: rituals do nothing. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> SPACEQUAKE_RITUAL_RULE = net.minecraft.world.level.GameRules.register("spacequakeRituals", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Spacequake fissures refill with time (config [fissures] rechargePerDay). false: once drawn, they stay empty. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> FISSURE_RECHARGE_RULE = net.minecraft.world.level.GameRules.register("fissureRecharge", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Spacequakes blast out a crater where no Spacequake Shelter is near. false: never (the spirit and the AST still come). */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> SPACEQUAKE_CRATER_RULE = net.minecraft.world.level.GameRules.register("spacequakeCraters", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** New chunks can get crashed DEM ships (config [ships] generate and rarity). false: no new ones. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> DEM_SHIPS_RULE = net.minecraft.world.level.GameRules.register("demShips", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Crashed ships launch Bandersnatch guards, and their crates stay locked until they're beaten. false: no guards, every crate opens. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> SHIP_GUARDS_RULE = net.minecraft.world.level.GameRules.register("shipGuards", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Skip the restoring and the research: wrecks hold finished Fabricator Blueprints (of a random quality) and Prototype Schematics instead of damaged blueprints and logbooks. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> DIRECT_BLUEPRINTS_RULE = net.minecraft.world.level.GameRules.register("directBlueprints", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(false));
    /** The Blueprint Restorer's circuit puzzle. false: a restoration just takes its time and scores the config's [restorer] autoScore. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> RESTORE_MINIGAME_RULE = net.minecraft.world.level.GameRules.register("restoreMinigame", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Prototype parts must be worked out in a Workshop (the deduction puzzle). false: every part is known from the start. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> PROTOTYPE_RESEARCH_RULE = net.minecraft.world.level.GameRules.register("prototypeResearch", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Blueprint quality gives what's made with it its bonus (config [quality]). false: no bonus from any quality. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> BLUEPRINT_QUALITY_RULE = net.minecraft.world.level.GameRules.register("blueprintQuality", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));

    // Power (docs/26): fuel cells rupture and fusion reactors melt down when neglected (off: they shut down safely); new chunks
    // get geysers; wild geysers erupt; perimeter pylons raise their wall; orbital relays send power
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> POWER_FAILURES_RULE = net.minecraft.world.level.GameRules.register("powerFailures", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> GEYSERS_RULE = net.minecraft.world.level.GameRules.register("geysers", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> GEYSER_ERUPTIONS_RULE = net.minecraft.world.level.GameRules.register("geyserEruptions", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> PERIMETER_PYLONS_RULE = net.minecraft.world.level.GameRules.register("perimeterPylons", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> ORBITAL_RELAYS_RULE = net.minecraft.world.level.GameRules.register("orbitalRelays", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    // DEM Threat (docs/27): Threat builds; DEM send strike teams; the stars show; Ellen Mathers and Artemisia can come; a breached
    // Base Core blows up (off by default)
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> DEM_THREAT_RULE = net.minecraft.world.level.GameRules.register("demThreat", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> DEM_RAIDS_RULE = net.minecraft.world.level.GameRules.register("demRaids", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> DEM_THREAT_VISIBLE_RULE = net.minecraft.world.level.GameRules.register("demThreatVisible", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> DEM_NAMED_RULE = net.minecraft.world.level.GameRules.register("demNamedAdepti", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> DEM_GRIEFING_RULE = net.minecraft.world.level.GameRules.register("demRaidGriefing", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(false));
    /** Bunker Kits build bunkers. false: kits do nothing (bunkers already built still work). */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> BUNKER_KITS_RULE = net.minecraft.world.level.GameRules.register("bunkerKits", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Spacequake Shelters lose HP (spacequakes, explosions, raids, mined walls). false: they never do. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> BUNKER_DAMAGE_RULE = net.minecraft.world.level.GameRules.register("bunkerDamage", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** A bunker whose core has HP holds against explosions, and its walls are hard to mine. false: ordinary blocks. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> BUNKER_WALLS_RULE = net.minecraft.world.level.GameRules.register("bunkerWalls", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** DEM and AST raids break into a shelter their target hides in. false: they don't. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> BUNKER_SIEGES_RULE = net.minecraft.world.level.GameRules.register("bunkerSieges", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Spacequake Shelters slowly repair themselves. false: only materials and FE repair them. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> BUNKER_SELF_REPAIR_RULE = net.minecraft.world.level.GameRules.register("bunkerSelfRepair", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    // DEM Neural Augmentation (docs/29)
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> NEURAL_IMPLANTS_RULE = net.minecraft.world.level.GameRules.register("neuralImplants", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> NEURAL_STRAIN_RULE = net.minecraft.world.level.GameRules.register("neuralStrain", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> STRAIN_DEBUFFS_RULE = net.minecraft.world.level.GameRules.register("strainDebuffs", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> STRAIN_BLACKOUTS_RULE = net.minecraft.world.level.GameRules.register("strainBlackouts", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> IMPLANT_DRAWBACKS_RULE = net.minecraft.world.level.GameRules.register("implantDrawbacks", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    // Non-combat Angel uses (docs/30)
    /** Spirits can use their Angels for more than fighting (the quick wheel's ✧ uses). false: none of them. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> ANGEL_USES_RULE = net.minecraft.world.level.GameRules.register("angelUses", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Angel uses may change blocks (felling, tunnels, bridges, ice, clearing, swaps, light orbs). false: those can't. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> ANGEL_BLOCK_EDITS_RULE = net.minecraft.world.level.GameRules.register("angelBlockEdits", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Angel uses for building and gathering. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> ANGEL_BUILDING_RULE = net.minecraft.world.level.GameRules.register("angelBuilding", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Angel uses for farming and time. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> ANGEL_FARMING_RULE = net.minecraft.world.level.GameRules.register("angelFarming", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Angel uses for travel and finding things. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> ANGEL_TRAVEL_RULE = net.minecraft.world.level.GameRules.register("angelTravel", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Angel uses for helping people. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> ANGEL_HELPING_RULE = net.minecraft.world.level.GameRules.register("angelHelping", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    // Orbit (docs/31)
    /** Shuttles can cross into orbit and back. false: they fly, but never leave their world. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> ORBIT_TRAVEL_RULE = net.minecraft.world.level.GameRules.register("orbitTravel", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Shuttles use their battery and burn cells to break orbit. false: they fly free. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> SHUTTLE_FUEL_RULE = net.minecraft.world.level.GameRules.register("shuttleFuel", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Shuttles can be damaged and destroyed. false: only /kill. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> SHUTTLE_DAMAGE_RULE = net.minecraft.world.level.GameRules.register("shuttleDamage", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    // Living in orbit (docs/32)
    /** Orbit has no air: you need a shuttle, a sealed room, a dome, Territory or a dress. false: it's breathable. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> ORBIT_VACUUM_RULE = net.minecraft.world.level.GameRules.register("orbitVacuum", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Low gravity in orbit (and knockback drift). false: normal gravity. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> ORBIT_GRAVITY_RULE = net.minecraft.world.level.GameRules.register("orbitLowGravity", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Solar flares in orbit. false: none. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> SOLAR_FLARES_RULE = net.minecraft.world.level.GameRules.register("solarFlares", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    // the custom CR-Unit (docs/33): a Foundry that works anywhere, and the Realizer Cores' powers
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> FOUNDRY_ANYWHERE_RULE = net.minecraft.world.level.GameRules.register("foundryAnywhere", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(false));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> IMPLANT_POWERS_RULE = net.minecraft.world.level.GameRules.register("implantPowers", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** The uplink (docs/35): orbital strikes at all, and whether they dig craters. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> ORBITAL_STRIKES_RULE = net.minecraft.world.level.GameRules.register("orbitalStrikes", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> ORBITAL_CRATERS_RULE = net.minecraft.world.level.GameRules.register("orbitalStrikeCraters", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(false));
    /** The Moon (docs/36): getting there, its low gravity, its vacuum. */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> MOON_TRAVEL_RULE = net.minecraft.world.level.GameRules.register("moonTravel", net.minecraft.world.level.GameRules.Category.MISC, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> MOON_GRAVITY_RULE = net.minecraft.world.level.GameRules.register("moonLowGravity", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> MOON_VACUUM_RULE = net.minecraft.world.level.GameRules.register("moonVacuum", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** Isaac Westcott, Demon King Sovereign, on his throne in the Lunar Ark (docs/37). */
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> WESTCOTT_RULE = net.minecraft.world.level.GameRules.register("westcottFight", net.minecraft.world.level.GameRules.Category.MOBS, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    public static final net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> CORE_POWERS_RULE = net.minecraft.world.level.GameRules.register("corePowers", net.minecraft.world.level.GameRules.Category.PLAYER, net.minecraft.world.level.GameRules.BooleanValue.create(true));
    /** The orbit above the world: the asteroid field (data/datealive/dimension/orbit.json). */
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> ORBIT =
            net.minecraft.resources.ResourceKey.create(Registries.DIMENSION, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, "orbit"));
    /** The Moon (data/datealive/dimension/moon.json, docs/36). */
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> MOON =
            net.minecraft.resources.ResourceKey.create(Registries.DIMENSION, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, "moon"));
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> SHADOW_REALM =
            net.minecraft.resources.ResourceKey.create(Registries.DIMENSION, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, "shadow_realm"));

    // === DEFERRED REGISTERS ===
    public static final DeferredRegister.Items ITEMS = DeferredRegister.Items.createItems(MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.Blocks.createBlocks(MODID);
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENU_TYPES = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.feature.Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MODID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MODID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> STRUCTURE_PIECE_TYPES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MODID);
    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.chunk.ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<net.minecraft.world.effect.MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MODID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);

    /** Spiritual Instability: from overdrawing Reiryoku (SpiritProgress). */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.effect.MobEffect, net.minecraft.world.effect.MobEffect> SPIRITUAL_INSTABILITY =
            MOB_EFFECTS.register("spiritual_instability", SpiritualInstabilityEffect::new);

    // === STRUCTURES ===
    public static final Supplier<net.minecraft.world.level.levelgen.structure.StructureType<AstTentStructure>> AST_TENT_STRUCTURE = STRUCTURE_TYPES.register("ast_tent", () -> () -> AstTentStructure.CODEC);
    public static final Supplier<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> AST_TENT_PIECE = STRUCTURE_PIECE_TYPES.register("ast_tent_piece", () -> (context, tag) -> new AstTentPiece(tag));

    // === SEPHIRA CRYSTALS ===
    public static final DeferredItem<Item> CRYSTAL_SANDALPHON = ITEMS.register("crystal_sandalphon", () -> new SephiraCrystalItem(new Item.Properties(), "sandalphon", false));
    public static final DeferredItem<Item> CRYSTAL_ZAFKIEL = ITEMS.register("crystal_zafkiel", () -> new SephiraCrystalItem(new Item.Properties(), "zafkiel", false));
    public static final DeferredItem<Item> CRYSTAL_CAMAEL = ITEMS.register("crystal_camael", () -> new SephiraCrystalItem(new Item.Properties(), "camael", false));
    public static final DeferredItem<Item> CRYSTAL_ZADKIEL = ITEMS.register("crystal_zadkiel", () -> new SephiraCrystalItem(new Item.Properties(), "zadkiel", false));
    public static final DeferredItem<Item> CRYSTAL_RAPHAEL = ITEMS.register("crystal_raphael", () -> new SephiraCrystalItem(new Item.Properties(), "raphael", false));
    public static final DeferredItem<Item> CRYSTAL_GABRIEL = ITEMS.register("crystal_gabriel", () -> new SephiraCrystalItem(new Item.Properties(), "gabriel", false));
    public static final DeferredItem<Item> CRYSTAL_HANIEL = ITEMS.register("crystal_haniel", () -> new SephiraCrystalItem(new Item.Properties(), "haniel", false));
    public static final DeferredItem<Item> CRYSTAL_METATRON = ITEMS.register("crystal_metatron", () -> new SephiraCrystalItem(new Item.Properties(), "metatron", false));
    public static final DeferredItem<Item> CRYSTAL_RASIEL = ITEMS.register("crystal_rasiel", () -> new SephiraCrystalItem(new Item.Properties(), "rasiel", false));
    public static final DeferredItem<Item> CRYSTAL_MICHAEL = ITEMS.register("crystal_michael", () -> new SephiraCrystalItem(new Item.Properties(), "michael", false));

    // Inverse Crystals
    public static final DeferredItem<Item> CRYSTAL_NAHEMAH = ITEMS.register("crystal_nahemah", () -> new SephiraCrystalItem(new Item.Properties(), "nahemah", true));
    public static final DeferredItem<Item> CRYSTAL_SATAN = ITEMS.register("crystal_satan", () -> new SephiraCrystalItem(new Item.Properties(), "satan", true));
    public static final DeferredItem<Item> CRYSTAL_BEELZEBUB = ITEMS.register("crystal_beelzebub", () -> new SephiraCrystalItem(new Item.Properties(), "beelzebub", true));
    public static final DeferredItem<Item> CRYSTAL_LUCIFUGUS = ITEMS.register("crystal_lucifugus", () -> new SephiraCrystalItem(new Item.Properties(), "lucifugus", true));

    // === INDUSTRIAL & CUSTOM BLOCKS ===
    public static final DeferredItem<Item> STEEL_INGOT = ITEMS.register("steel_ingot", () -> new Item(new Item.Properties()));
    public static final DeferredBlock<Block> STEEL_BLOCK = BLOCKS.registerSimpleBlock("steel_block", BlockBehaviour.Properties.of().strength(5.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.METAL));
    public static final DeferredItem<Item> STEEL_BLOCK_ITEM = ITEMS.register("steel_block", () -> new BlockItem(STEEL_BLOCK.get(), new Item.Properties()));

    // FIX: this used registerSimpleBlock, which creates a plain Block, so AstRadarBlock was never used.
    public static final DeferredBlock<Block> AST_RADAR_BLOCK = BLOCKS.register("ast_radar_block", () -> new AstRadarBlock(BlockBehaviour.Properties.of().strength(3.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final DeferredItem<Item> AST_RADAR_BLOCK_ITEM = ITEMS.register("ast_radar_block", () -> new BlockItem(AST_RADAR_BLOCK.get(), new Item.Properties()));

    public static final DeferredBlock<Block> SPACEQUAKE_SHELTER = BLOCKS.register("spacequake_shelter", () -> new SpacequakeShelterBlock(BlockBehaviour.Properties.of().strength(50.0f, 1200.0f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final DeferredItem<Item> SPACEQUAKE_SHELTER_ITEM = ITEMS.register("spacequake_shelter", () -> new BlockItem(SPACEQUAKE_SHELTER.get(), new Item.Properties()));

    public static final DeferredBlock<Block> SPIRIT_ORE = BLOCKS.registerSimpleBlock("spirit_ore", BlockBehaviour.Properties.of().strength(10.0f, 1200.0f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));
    public static final DeferredItem<Item> SPIRIT_ORE_ITEM = ITEMS.register("spirit_ore", () -> new BlockItem(SPIRIT_ORE.get(), new Item.Properties()));

    public static final DeferredBlock<Block> RESONANCE_CORE_BLOCK = BLOCKS.register("resonance_core_block", () -> new ResonanceCoreBlock(BlockBehaviour.Properties.of().strength(5.0f, 1200.0f).requiresCorrectToolForDrops().sound(SoundType.AMETHYST)));
    public static final DeferredItem<Item> RESONANCE_CORE_ITEM = ITEMS.register("resonance_core_block", () -> new BlockItem(RESONANCE_CORE_BLOCK.get(), new Item.Properties()));

    // === AST MACHINES (FABRICATOR & GENERATOR) ===
    public static final DeferredBlock<Block> AST_FABRICATOR_BLOCK = BLOCKS.register("ast_fabricator_block", () -> new AstFabricatorBlock(BlockBehaviour.Properties.of().strength(5.0f, 1200.0f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final DeferredItem<Item> AST_FABRICATOR_BLOCK_ITEM = ITEMS.register("ast_fabricator_block", () -> new BlockItem(AST_FABRICATOR_BLOCK.get(), new Item.Properties()));

    public static final DeferredBlock<Block> COAL_GENERATOR_BLOCK = BLOCKS.register("coal_generator_block", () -> new CoalGeneratorBlock(BlockBehaviour.Properties.of().strength(3.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final DeferredItem<Item> COAL_GENERATOR_BLOCK_ITEM = ITEMS.register("coal_generator_block", () -> new BlockItem(COAL_GENERATOR_BLOCK.get(), new Item.Properties()));

    // Steel Blast Furnace: the controller of a 3x3x3 brick multiblock that makes steel (glows while it burns)
    public static final DeferredBlock<Block> STEEL_FURNACE = BLOCKS.register("steel_blast_furnace", () -> new SteelFurnaceBlock(BlockBehaviour.Properties.of()
            .strength(3.5f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.STONE).lightLevel(state -> state.getValue(SteelFurnaceBlock.LIT) ? 13 : 0)));
    public static final DeferredItem<Item> STEEL_FURNACE_ITEM = ITEMS.register("steel_blast_furnace", () -> new BlockItem(STEEL_FURNACE.get(), new Item.Properties()));

    // Spirit Bed: a sealed spirit lives here (her area, her jobs, the chest next to it)
    public static final DeferredBlock<Block> SPIRIT_BED = BLOCKS.register("spirit_bed", () -> new SpiritBedBlock(BlockBehaviour.Properties.of()
            .strength(0.6f, 1.0f).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredItem<Item> SPIRIT_BED_ITEM = ITEMS.register("spirit_bed", () -> new BlockItem(SPIRIT_BED.get(), new Item.Properties().stacksTo(1)));

    // Purification Seal: give up your Sephira crystal and become human again (survival: the crystal is lost)
    public static final DeferredItem<Item> PURIFICATION_SEAL = ITEMS.register("purification_seal", () -> new PurificationSealItem(new Item.Properties().stacksTo(16)));

    // Formula Lab: a console in front of a 3x3x3 cube of Lab Casing researches Blank Formulas into Spirit Formulas
    public static final DeferredBlock<Block> FORMULA_LAB_CONSOLE = BLOCKS.register("formula_lab_console", () -> new FormulaLabConsoleBlock(BlockBehaviour.Properties.of()
            .strength(5.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.METAL)
            .lightLevel(state -> state.getValue(FormulaLabConsoleBlock.ACTIVE) ? 10 : 2)));
    public static final DeferredItem<Item> FORMULA_LAB_CONSOLE_ITEM = ITEMS.register("formula_lab_console", () -> new BlockItem(FORMULA_LAB_CONSOLE.get(), new Item.Properties()));
    public static final DeferredBlock<Block> FORMULA_LAB_CASING = BLOCKS.registerSimpleBlock("formula_lab_casing", BlockBehaviour.Properties.of()
            .strength(4.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.METAL));
    public static final DeferredItem<Item> FORMULA_LAB_CASING_ITEM = ITEMS.register("formula_lab_casing", () -> new BlockItem(FORMULA_LAB_CASING.get(), new Item.Properties()));

    // Block Entities
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<AstFabricatorBlockEntity>> AST_FABRICATOR_BE = BLOCK_ENTITY_TYPES.register("ast_fabricator_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(AstFabricatorBlockEntity::new, AST_FABRICATOR_BLOCK.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<SpiritBedBlockEntity>> SPIRIT_BED_BE = BLOCK_ENTITY_TYPES.register("spirit_bed_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(SpiritBedBlockEntity::new, SPIRIT_BED.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<SteelFurnaceBlockEntity>> STEEL_FURNACE_BE = BLOCK_ENTITY_TYPES.register("steel_blast_furnace_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(SteelFurnaceBlockEntity::new, STEEL_FURNACE.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<CoalGeneratorBlockEntity>> COAL_GENERATOR_BE = BLOCK_ENTITY_TYPES.register("coal_generator_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(CoalGeneratorBlockEntity::new, COAL_GENERATOR_BLOCK.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<FormulaLabConsoleBlockEntity>> FORMULA_LAB_BE = BLOCK_ENTITY_TYPES.register("formula_lab_console_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(FormulaLabConsoleBlockEntity::new, FORMULA_LAB_CONSOLE.get()).build(null));

    // === UTILITY ITEMS ===
    public static final DeferredItem<Item> AST_RADIO = ITEMS.register("ast_radio", () -> new AstRadioItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> CRYSTAL_RADAR = ITEMS.register("crystal_radar", () -> new CrystalRadarItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> SPIRIT_FORMULA = ITEMS.register("spirit_formula", () -> new SpiritFormulaItem(new Item.Properties()));
    // found in structure chests; a Formula Lab researches the first into a Spirit Formula with the second
    public static final DeferredItem<Item> BLANK_FORMULA = ITEMS.register("blank_formula", () -> new BlankFormulaItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> FORMULA_BLUEPRINT = ITEMS.register("formula_blueprint", () -> new FormulaBlueprintItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // === ENTITIES ===
    public static final Supplier<EntityType<AstLaserEntity>> AST_LASER = ENTITY_TYPES.register("ast_laser", () -> EntityType.Builder.<AstLaserEntity>of(AstLaserEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(10).build("ast_laser"));
    public static final Supplier<EntityType<AstMissileEntity>> AST_MISSILE = ENTITY_TYPES.register("ast_missile", () -> EntityType.Builder.<AstMissileEntity>of(AstMissileEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(10).build("ast_missile"));
    public static final Supplier<EntityType<LeoBulletEntity>> LEO_BULLET = ENTITY_TYPES.register("leo_bullet", () -> EntityType.Builder.<LeoBulletEntity>of(LeoBulletEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(2).build("leo_bullet"));
    public static final Supplier<EntityType<EnergySlashEntity>> ENERGY_SLASH = ENTITY_TYPES.register("energy_slash", () -> EntityType.Builder.<EnergySlashEntity>of(EnergySlashEntity::new, MobCategory.MISC).sized(1.0F, 0.5F).clientTrackingRange(4).updateInterval(10).build("energy_slash"));
    // Halvanhelev, Sandalphon's final sword: lives a few seconds, never saved
    public static final Supplier<EntityType<HalvanhelevEntity>> HALVANHELEV = ENTITY_TYPES.register("halvanhelev", () -> EntityType.Builder.<HalvanhelevEntity>of(HalvanhelevEntity::new, MobCategory.MISC).sized(1.0F, 1.0F).clientTrackingRange(10).updateInterval(20).noSave().fireImmune().build("halvanhelev"));
    /** The angels that appear in skills (Gabriel's organ, Haniel's broom, Rasiel's book, Metatron's cannons, Michael's keyhole). */
    public static final Supplier<EntityType<AngelEntity>> ANGEL = ENTITY_TYPES.register("angel", () -> EntityType.Builder.<AngelEntity>of(AngelEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(5).noSave().fireImmune().build("angel"));
    /** Zadkiel, the giant frost rabbit Yoshino's puppet becomes, that you ride. */
    public static final Supplier<EntityType<ZadkielEntity>> ZADKIEL = ENTITY_TYPES.register("zadkiel", () -> EntityType.Builder.<ZadkielEntity>of(ZadkielEntity::new, MobCategory.MISC).sized(ZadkielRide.WIDTH, ZadkielRide.HEIGHT).passengerAttachments(ZadkielRide.SEAT).clientTrackingRange(10).noSave().build("zadkiel"));
    public static final Supplier<EntityType<AstSoldierEntity>> AST_SOLDIER = ENTITY_TYPES.register("ast_soldier", () -> EntityType.Builder.<AstSoldierEntity>of(AstSoldierEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8).build("ast_soldier"));
    public static final Supplier<EntityType<SpiritEntity>> SPIRIT_MOB = ENTITY_TYPES.register("spirit_mob", () -> EntityType.Builder.<SpiritEntity>of(SpiritEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8).build("spirit_mob"));

    // === WEAPONS ===
    public static final DeferredItem<Item> AST_LASER_RIFLE = ITEMS.register("ast_laser_rifle", () -> new AstWeaponItem(new Item.Properties(), false));
    public static final DeferredItem<Item> AST_MISSILE_LAUNCHER = ITEMS.register("ast_missile_launcher", () -> new AstWeaponItem(new Item.Properties(), true));
    // the Realizer weapons Wizards can make besides: a laser sword, a sniper rifle (tier II), a heavy blaster (tier III)
    public static final DeferredItem<SwordItem> LASER_BLADE = ITEMS.register("laser_blade", () -> new LaserBladeItem(new Item.Properties()));
    public static final DeferredItem<Item> CR_SNIPER_RIFLE = ITEMS.register("cr_sniper_rifle", () -> new AstWeaponItem(new Item.Properties().stacksTo(1), Wizards.Weapon.SNIPER));
    public static final DeferredItem<Item> CR_HEAVY_BLASTER = ITEMS.register("cr_heavy_blaster", () -> new AstWeaponItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), Wizards.Weapon.BLASTER));

    // Spirit Weapons
    public static final DeferredItem<SwordItem> SANDALPHON_SWORD = ITEMS.register("sandalphon_sword", () -> new SandalphonSwordItem(Tiers.NETHERITE, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 9, -2.4F)).component(net.minecraft.core.component.DataComponents.UNBREAKABLE, new net.minecraft.world.item.component.Unbreakable(false))));
    public static final DeferredItem<SwordItem> MICHAEL_KEY = ITEMS.register("michael_key", () -> new SpiritWeaponItem(Tiers.NETHERITE, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 8, -2.4F)).component(net.minecraft.core.component.DataComponents.UNBREAKABLE, new net.minecraft.world.item.component.Unbreakable(false))));
    public static final DeferredItem<SwordItem> MICHAEL_HALBERD = ITEMS.register("michael_halberd", () -> new SpiritWeaponItem(Tiers.NETHERITE, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 16, -3.0F)).component(net.minecraft.core.component.DataComponents.UNBREAKABLE, new net.minecraft.world.item.component.Unbreakable(false))));
    public static final DeferredItem<SwordItem> CAMAEL_HALBERD = ITEMS.register("camael_halberd", () -> new SpiritWeaponItem(Tiers.NETHERITE, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 12, -3.0F)).component(net.minecraft.core.component.DataComponents.UNBREAKABLE, new net.minecraft.world.item.component.Unbreakable(false))));
    public static final DeferredItem<SwordItem> ZAFKIEL_PISTOL = ITEMS.register("zafkiel_pistol", () -> new ZafkielGunItem(Tiers.NETHERITE, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 6, -2.0F)).component(net.minecraft.core.component.DataComponents.UNBREAKABLE, new net.minecraft.world.item.component.Unbreakable(false)), false));
    public static final DeferredItem<SwordItem> ZAFKIEL_MUSKET = ITEMS.register("zafkiel_musket", () -> new ZafkielGunItem(Tiers.NETHERITE, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 10, -3.0F)).component(net.minecraft.core.component.DataComponents.UNBREAKABLE, new net.minecraft.world.item.component.Unbreakable(false)), true));
    public static final DeferredItem<SwordItem> NAHEMAH_SWORD = ITEMS.register("nahemah_sword", () -> new SpiritWeaponItem(Tiers.NETHERITE, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 14, -2.5F)).component(net.minecraft.core.component.DataComponents.UNBREAKABLE, new net.minecraft.world.item.component.Unbreakable(false))));
    // Gabriel's mic, Haniel's broom, Metatron's feathers and Rasiel's book are gone: their organ, broom, cannons and book now
    // appear in their skills (AngelEntity). So are Satan's dark feathers and Beelzebub's dark tome (their dark cannons and book). Yoshino's puppet becomes Zadkiel, the giant frost rabbit, when you right-click.
    public static final DeferredItem<SwordItem> YOSHINON_PUPPET = ITEMS.register("yoshinon_puppet", () -> new ZadkielPuppetItem(Tiers.NETHERITE, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 2, -1.0F)).component(net.minecraft.core.component.DataComponents.UNBREAKABLE, new net.minecraft.world.item.component.Unbreakable(false))));
    public static final DeferredItem<SwordItem> RAPHAEL_LANCE = ITEMS.register("raphael_lance", () -> new SpiritWeaponItem(Tiers.NETHERITE, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 8, -2.2F)).component(net.minecraft.core.component.DataComponents.UNBREAKABLE, new net.minecraft.world.item.component.Unbreakable(false))));
    public static final DeferredItem<SwordItem> LUCIFUGUS_SABER = ITEMS.register("lucifugus_saber", () -> new SpiritWeaponItem(Tiers.NETHERITE, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 12, -2.2F)).component(net.minecraft.core.component.DataComponents.UNBREAKABLE, new net.minecraft.world.item.component.Unbreakable(false))));

    // === ARMOR SETS ===
    // Sandalphon
    public static final DeferredItem<ArmorItem> SANDALPHON_HELMET = ITEMS.register("sandalphon_helmet", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.HELMET, new Item.Properties(), "Adonai Melek", false, 4, 3.0));
    public static final DeferredItem<ArmorItem> SANDALPHON_CHESTPLATE = ITEMS.register("sandalphon_chestplate", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.CHESTPLATE, new Item.Properties(), "Adonai Melek", false, 10, 3.0));
    public static final DeferredItem<ArmorItem> SANDALPHON_LEGGINGS = ITEMS.register("sandalphon_leggings", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.LEGGINGS, new Item.Properties(), "Adonai Melek", false, 7, 3.0));
    public static final DeferredItem<ArmorItem> SANDALPHON_BOOTS = ITEMS.register("sandalphon_boots", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.BOOTS, new Item.Properties(), "Adonai Melek", false, 4, 3.0));
    // Zafkiel
    public static final DeferredItem<ArmorItem> ZAFKIEL_HELMET = ITEMS.register("zafkiel_helmet", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.HELMET, new Item.Properties(), "Elohim", false, 2, 0.0));
    public static final DeferredItem<ArmorItem> ZAFKIEL_CHESTPLATE = ITEMS.register("zafkiel_chestplate", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.CHESTPLATE, new Item.Properties(), "Elohim", false, 5, 0.0));
    public static final DeferredItem<ArmorItem> ZAFKIEL_LEGGINGS = ITEMS.register("zafkiel_leggings", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.LEGGINGS, new Item.Properties(), "Elohim", false, 4, 0.0));
    public static final DeferredItem<ArmorItem> ZAFKIEL_BOOTS = ITEMS.register("zafkiel_boots", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.BOOTS, new Item.Properties(), "Elohim", false, 2, 0.0));
    // Camael
    public static final DeferredItem<ArmorItem> CAMAEL_HELMET = ITEMS.register("camael_helmet", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.HELMET, new Item.Properties(), "Elohim Gibor", false, 3, 1.0));
    public static final DeferredItem<ArmorItem> CAMAEL_CHESTPLATE = ITEMS.register("camael_chestplate", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.CHESTPLATE, new Item.Properties(), "Elohim Gibor", false, 7, 1.0));
    public static final DeferredItem<ArmorItem> CAMAEL_LEGGINGS = ITEMS.register("camael_leggings", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.LEGGINGS, new Item.Properties(), "Elohim Gibor", false, 5, 1.0));
    public static final DeferredItem<ArmorItem> CAMAEL_BOOTS = ITEMS.register("camael_boots", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.BOOTS, new Item.Properties(), "Elohim Gibor", false, 3, 1.0));
    // Zadkiel
    public static final DeferredItem<ArmorItem> ZADKIEL_HELMET = ITEMS.register("zadkiel_helmet", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.HELMET, new Item.Properties(), "El", false, 2, 1.0));
    public static final DeferredItem<ArmorItem> ZADKIEL_CHESTPLATE = ITEMS.register("zadkiel_chestplate", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.CHESTPLATE, new Item.Properties(), "El", false, 6, 1.0));
    public static final DeferredItem<ArmorItem> ZADKIEL_LEGGINGS = ITEMS.register("zadkiel_leggings", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.LEGGINGS, new Item.Properties(), "El", false, 5, 1.0));
    public static final DeferredItem<ArmorItem> ZADKIEL_BOOTS = ITEMS.register("zadkiel_boots", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.BOOTS, new Item.Properties(), "El", false, 2, 1.0));
    // Raphael
    public static final DeferredItem<ArmorItem> RAPHAEL_HELMET = ITEMS.register("raphael_helmet", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.HELMET, new Item.Properties(), "Eloah", false, 3, 1.0));
    public static final DeferredItem<ArmorItem> RAPHAEL_CHESTPLATE = ITEMS.register("raphael_chestplate", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.CHESTPLATE, new Item.Properties(), "Eloah", false, 7, 1.0));
    public static final DeferredItem<ArmorItem> RAPHAEL_LEGGINGS = ITEMS.register("raphael_leggings", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.LEGGINGS, new Item.Properties(), "Eloah", false, 5, 1.0));
    public static final DeferredItem<ArmorItem> RAPHAEL_BOOTS = ITEMS.register("raphael_boots", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.BOOTS, new Item.Properties(), "Eloah", false, 3, 1.0));
    // Gabriel
    public static final DeferredItem<ArmorItem> GABRIEL_HELMET = ITEMS.register("gabriel_helmet", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.HELMET, new Item.Properties(), "Shaddai El Chai", false, 2, 0.0));
    public static final DeferredItem<ArmorItem> GABRIEL_CHESTPLATE = ITEMS.register("gabriel_chestplate", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.CHESTPLATE, new Item.Properties(), "Shaddai El Chai", false, 5, 0.0));
    public static final DeferredItem<ArmorItem> GABRIEL_LEGGINGS = ITEMS.register("gabriel_leggings", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.LEGGINGS, new Item.Properties(), "Shaddai El Chai", false, 4, 0.0));
    public static final DeferredItem<ArmorItem> GABRIEL_BOOTS = ITEMS.register("gabriel_boots", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.BOOTS, new Item.Properties(), "Shaddai El Chai", false, 2, 0.0));
    // Haniel
    public static final DeferredItem<ArmorItem> HANIEL_HELMET = ITEMS.register("haniel_helmet", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.HELMET, new Item.Properties(), "YHVH Tzabaoth", false, 2, 0.0));
    public static final DeferredItem<ArmorItem> HANIEL_CHESTPLATE = ITEMS.register("haniel_chestplate", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.CHESTPLATE, new Item.Properties(), "YHVH Tzabaoth", false, 5, 0.0));
    public static final DeferredItem<ArmorItem> HANIEL_LEGGINGS = ITEMS.register("haniel_leggings", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.LEGGINGS, new Item.Properties(), "YHVH Tzabaoth", false, 4, 0.0));
    public static final DeferredItem<ArmorItem> HANIEL_BOOTS = ITEMS.register("haniel_boots", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.BOOTS, new Item.Properties(), "YHVH Tzabaoth", false, 2, 0.0));
    // Metatron
    public static final DeferredItem<ArmorItem> METATRON_HELMET = ITEMS.register("metatron_helmet", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.HELMET, new Item.Properties(), "Ehyeh", false, 4, 2.0));
    public static final DeferredItem<ArmorItem> METATRON_CHESTPLATE = ITEMS.register("metatron_chestplate", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.CHESTPLATE, new Item.Properties(), "Ehyeh", false, 9, 2.0));
    public static final DeferredItem<ArmorItem> METATRON_LEGGINGS = ITEMS.register("metatron_leggings", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.LEGGINGS, new Item.Properties(), "Ehyeh", false, 7, 2.0));
    public static final DeferredItem<ArmorItem> METATRON_BOOTS = ITEMS.register("metatron_boots", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.BOOTS, new Item.Properties(), "Ehyeh", false, 4, 2.0));
    // Rasiel
    public static final DeferredItem<ArmorItem> RASIEL_HELMET = ITEMS.register("rasiel_helmet", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.HELMET, new Item.Properties(), "YHVH", false, 1, 0.0));
    public static final DeferredItem<ArmorItem> RASIEL_CHESTPLATE = ITEMS.register("rasiel_chestplate", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.CHESTPLATE, new Item.Properties(), "YHVH", false, 3, 0.0));
    public static final DeferredItem<ArmorItem> RASIEL_LEGGINGS = ITEMS.register("rasiel_leggings", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.LEGGINGS, new Item.Properties(), "YHVH", false, 2, 0.0));
    public static final DeferredItem<ArmorItem> RASIEL_BOOTS = ITEMS.register("rasiel_boots", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.BOOTS, new Item.Properties(), "YHVH", false, 1, 0.0));
    // Michael
    public static final DeferredItem<ArmorItem> MICHAEL_HELMET = ITEMS.register("michael_helmet", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.HELMET, new Item.Properties(), "El Shaddai", false, 4, 2.0));
    public static final DeferredItem<ArmorItem> MICHAEL_CHESTPLATE = ITEMS.register("michael_chestplate", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.CHESTPLATE, new Item.Properties(), "El Shaddai", false, 9, 2.0));
    public static final DeferredItem<ArmorItem> MICHAEL_LEGGINGS = ITEMS.register("michael_leggings", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.LEGGINGS, new Item.Properties(), "El Shaddai", false, 7, 2.0));
    public static final DeferredItem<ArmorItem> MICHAEL_BOOTS = ITEMS.register("michael_boots", () -> new AstralDressItem(ArmorMaterials.DIAMOND, ArmorItem.Type.BOOTS, new Item.Properties(), "El Shaddai", false, 4, 2.0));

    // Nahemah (Inverse Tohka)
    public static final DeferredItem<ArmorItem> NAHEMAH_HELMET = ITEMS.register("nahemah_helmet", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.HELMET, new Item.Properties(), "Nahemah", true, 5, 4.0));
    public static final DeferredItem<ArmorItem> NAHEMAH_CHESTPLATE = ITEMS.register("nahemah_chestplate", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.CHESTPLATE, new Item.Properties(), "Nahemah", true, 12, 4.0));
    public static final DeferredItem<ArmorItem> NAHEMAH_LEGGINGS = ITEMS.register("nahemah_leggings", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.LEGGINGS, new Item.Properties(), "Nahemah", true, 8, 4.0));
    public static final DeferredItem<ArmorItem> NAHEMAH_BOOTS = ITEMS.register("nahemah_boots", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.BOOTS, new Item.Properties(), "Nahemah", true, 5, 4.0));
    // Satan (Inverse Origami)
    public static final DeferredItem<ArmorItem> SATAN_HELMET = ITEMS.register("satan_helmet", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.HELMET, new Item.Properties(), "Satan", true, 5, 4.0));
    public static final DeferredItem<ArmorItem> SATAN_CHESTPLATE = ITEMS.register("satan_chestplate", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.CHESTPLATE, new Item.Properties(), "Satan", true, 11, 4.0));
    public static final DeferredItem<ArmorItem> SATAN_LEGGINGS = ITEMS.register("satan_leggings", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.LEGGINGS, new Item.Properties(), "Satan", true, 8, 4.0));
    public static final DeferredItem<ArmorItem> SATAN_BOOTS = ITEMS.register("satan_boots", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.BOOTS, new Item.Properties(), "Satan", true, 5, 4.0));
    // Beelzebub (Inverse Nia)
    public static final DeferredItem<ArmorItem> BEELZEBUB_HELMET = ITEMS.register("beelzebub_helmet", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.HELMET, new Item.Properties(), "Beelzebub", true, 4, 3.0));
    public static final DeferredItem<ArmorItem> BEELZEBUB_CHESTPLATE = ITEMS.register("beelzebub_chestplate", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.CHESTPLATE, new Item.Properties(), "Beelzebub", true, 10, 3.0));
    public static final DeferredItem<ArmorItem> BEELZEBUB_LEGGINGS = ITEMS.register("beelzebub_leggings", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.LEGGINGS, new Item.Properties(), "Beelzebub", true, 7, 3.0));
    public static final DeferredItem<ArmorItem> BEELZEBUB_BOOTS = ITEMS.register("beelzebub_boots", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.BOOTS, new Item.Properties(), "Beelzebub", true, 4, 3.0));
    // Lucifugus (Inverse Kurumi)
    public static final DeferredItem<ArmorItem> LUCIFUGUS_HELMET = ITEMS.register("lucifugus_helmet", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.HELMET, new Item.Properties(), "Lucifugus", true, 4, 3.0));
    public static final DeferredItem<ArmorItem> LUCIFUGUS_CHESTPLATE = ITEMS.register("lucifugus_chestplate", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.CHESTPLATE, new Item.Properties(), "Lucifugus", true, 10, 3.0));
    public static final DeferredItem<ArmorItem> LUCIFUGUS_LEGGINGS = ITEMS.register("lucifugus_leggings", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.LEGGINGS, new Item.Properties(), "Lucifugus", true, 7, 3.0));
    public static final DeferredItem<ArmorItem> LUCIFUGUS_BOOTS = ITEMS.register("lucifugus_boots", () -> new AstralDressItem(ArmorMaterials.NETHERITE, ArmorItem.Type.BOOTS, new Item.Properties(), "Lucifugus", true, 4, 3.0));

    // CR-Unit (AST Gear)
    public static final DeferredItem<ArmorItem> CR_UNIT_HELMET = ITEMS.register("cr_unit_helmet", () -> new CrUnitArmorItem(ArmorMaterials.IRON, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final DeferredItem<ArmorItem> CR_UNIT_CHESTPLATE = ITEMS.register("cr_unit_chestplate", () -> new CrUnitArmorItem(ArmorMaterials.IRON, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final DeferredItem<ArmorItem> CR_UNIT_LEGGINGS = ITEMS.register("cr_unit_leggings", () -> new CrUnitArmorItem(ArmorMaterials.IRON, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final DeferredItem<ArmorItem> CR_UNIT_BOOTS = ITEMS.register("cr_unit_boots", () -> new CrUnitArmorItem(ArmorMaterials.IRON, ArmorItem.Type.BOOTS, new Item.Properties()));
    // Mk II (Assault) and Mk III (Elite) CR-Units: more Realizer Bandwidth for a Wizard, and their own look
    public static final net.minecraft.core.Holder<ArmorMaterial> CR_UNIT_MK2_MATERIAL = crUnitMaterial("cr_unit_mk2", 2);
    public static final net.minecraft.core.Holder<ArmorMaterial> CR_UNIT_MK3_MATERIAL = crUnitMaterial("cr_unit_mk3", 3);
    public static final DeferredItem<ArmorItem> CR_UNIT_MK2_HELMET = ITEMS.register("cr_unit_mk2_helmet", () -> new CrUnitArmorItem(CR_UNIT_MK2_MATERIAL, ArmorItem.Type.HELMET, new Item.Properties(), 2));
    public static final DeferredItem<ArmorItem> CR_UNIT_MK2_CHESTPLATE = ITEMS.register("cr_unit_mk2_chestplate", () -> new CrUnitArmorItem(CR_UNIT_MK2_MATERIAL, ArmorItem.Type.CHESTPLATE, new Item.Properties(), 2));
    public static final DeferredItem<ArmorItem> CR_UNIT_MK2_LEGGINGS = ITEMS.register("cr_unit_mk2_leggings", () -> new CrUnitArmorItem(CR_UNIT_MK2_MATERIAL, ArmorItem.Type.LEGGINGS, new Item.Properties(), 2));
    public static final DeferredItem<ArmorItem> CR_UNIT_MK2_BOOTS = ITEMS.register("cr_unit_mk2_boots", () -> new CrUnitArmorItem(CR_UNIT_MK2_MATERIAL, ArmorItem.Type.BOOTS, new Item.Properties(), 2));
    public static final DeferredItem<ArmorItem> CR_UNIT_MK3_HELMET = ITEMS.register("cr_unit_mk3_helmet", () -> new CrUnitArmorItem(CR_UNIT_MK3_MATERIAL, ArmorItem.Type.HELMET, new Item.Properties().rarity(Rarity.RARE), 3));
    public static final DeferredItem<ArmorItem> CR_UNIT_MK3_CHESTPLATE = ITEMS.register("cr_unit_mk3_chestplate", () -> new CrUnitArmorItem(CR_UNIT_MK3_MATERIAL, ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(Rarity.RARE), 3));
    public static final DeferredItem<ArmorItem> CR_UNIT_MK3_LEGGINGS = ITEMS.register("cr_unit_mk3_leggings", () -> new CrUnitArmorItem(CR_UNIT_MK3_MATERIAL, ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(Rarity.RARE), 3));
    public static final DeferredItem<ArmorItem> CR_UNIT_MK3_BOOTS = ITEMS.register("cr_unit_mk3_boots", () -> new CrUnitArmorItem(CR_UNIT_MK3_MATERIAL, ArmorItem.Type.BOOTS, new Item.Properties().rarity(Rarity.RARE), 3));
    // DEM Industry's CR-Units: more bandwidth and power than the AST's, made with raw Reiryoku, and they run hot (config [wizard.dem])
    public static final net.minecraft.core.Holder<ArmorMaterial> DEM_MK2_MATERIAL = crUnitMaterial("dem_mk2", 2);
    public static final net.minecraft.core.Holder<ArmorMaterial> DEM_MK3_MATERIAL = crUnitMaterial("dem_mk3", 3);
    public static final DeferredItem<ArmorItem> DEM_MK2_HELMET = ITEMS.register("dem_mk2_helmet", () -> new CrUnitArmorItem(DEM_MK2_MATERIAL, ArmorItem.Type.HELMET, new Item.Properties().rarity(Rarity.UNCOMMON), 2, true));
    public static final DeferredItem<ArmorItem> DEM_MK2_CHESTPLATE = ITEMS.register("dem_mk2_chestplate", () -> new CrUnitArmorItem(DEM_MK2_MATERIAL, ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(Rarity.UNCOMMON), 2, true));
    public static final DeferredItem<ArmorItem> DEM_MK2_LEGGINGS = ITEMS.register("dem_mk2_leggings", () -> new CrUnitArmorItem(DEM_MK2_MATERIAL, ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(Rarity.UNCOMMON), 2, true));
    public static final DeferredItem<ArmorItem> DEM_MK2_BOOTS = ITEMS.register("dem_mk2_boots", () -> new CrUnitArmorItem(DEM_MK2_MATERIAL, ArmorItem.Type.BOOTS, new Item.Properties().rarity(Rarity.UNCOMMON), 2, true));
    public static final DeferredItem<ArmorItem> DEM_MK3_HELMET = ITEMS.register("dem_mk3_helmet", () -> new CrUnitArmorItem(DEM_MK3_MATERIAL, ArmorItem.Type.HELMET, new Item.Properties().rarity(Rarity.EPIC), 3, true));
    public static final DeferredItem<ArmorItem> DEM_MK3_CHESTPLATE = ITEMS.register("dem_mk3_chestplate", () -> new CrUnitArmorItem(DEM_MK3_MATERIAL, ArmorItem.Type.CHESTPLATE, new Item.Properties().rarity(Rarity.EPIC), 3, true));
    public static final DeferredItem<ArmorItem> DEM_MK3_LEGGINGS = ITEMS.register("dem_mk3_leggings", () -> new CrUnitArmorItem(DEM_MK3_MATERIAL, ArmorItem.Type.LEGGINGS, new Item.Properties().rarity(Rarity.EPIC), 3, true));
    public static final DeferredItem<ArmorItem> DEM_MK3_BOOTS = ITEMS.register("dem_mk3_boots", () -> new CrUnitArmorItem(DEM_MK3_MATERIAL, ArmorItem.Type.BOOTS, new Item.Properties().rarity(Rarity.EPIC), 3, true));

    /** A CR-Unit armor material: its look is textures/models/armor/<name>_layer_1.png and _layer_2.png (the pieces set their own armor). */
    private static net.minecraft.core.Holder<ArmorMaterial> crUnitMaterial(String name, int tier) {
        java.util.EnumMap<ArmorItem.Type, Integer> defense = new java.util.EnumMap<>(ArmorItem.Type.class);
        for (ArmorItem.Type t : new ArmorItem.Type[]{ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS}) {
            defense.put(t, CrUnitArmorItem.armor(t, tier));
        }
        return ARMOR_MATERIALS.register(name, () -> new ArmorMaterial(defense, 15, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_IRON,
                () -> net.minecraft.world.item.crafting.Ingredient.of(STEEL_INGOT.get()),
                java.util.List.of(new ArmorMaterial.Layer(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, name))), 3.0F + tier, tier >= 3 ? 0.1F : 0.05F));
    }

    // === WIZARDS: the License, Realizer modules and coils, the Fabricator's blueprints and add-ons ===
    public static final DeferredItem<Item> REALIZER_LICENSE = ITEMS.register("realizer_license", () -> new RealizerLicenseItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> REALIZER_CIRCUIT = ITEMS.register("realizer_circuit", () -> new InfoItem(new Item.Properties(), "A Fabricator part: the heart of Realizer gear."));
    public static final DeferredItem<Item> BLANK_SCHEMATIC = ITEMS.register("blank_schematic", () -> new InfoItem(new Item.Properties().stacksTo(16),
            "Research it in a Formula Lab into a", "Fabricator Blueprint (pick one with the arrows)."));
    public static final DeferredItem<Item> FABRICATOR_BLUEPRINT = ITEMS.register("fabricator_blueprint", () -> new FabricatorBlueprintItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> BANDWIDTH_COIL = ITEMS.register("bandwidth_coil", () -> new RealizerModuleItem(new Item.Properties().stacksTo(16), null, 0));
    /** The twelve modules, by item id (module_flight_1 ... module_scanner_3). */
    public static final java.util.Map<String, DeferredItem<Item>> MODULES = new java.util.LinkedHashMap<>();

    static {
        for (Wizards.Kind kind : Wizards.Kind.values()) {
            for (int tier = 1; tier <= 3; tier++) {
                final Wizards.Kind k = kind;
                final int t = tier;
                String id = RealizerModuleItem.id(k, t);
                MODULES.put(id, ITEMS.register(id, () -> new RealizerModuleItem(new Item.Properties().stacksTo(1)
                        .rarity(t == 3 ? Rarity.RARE : t == 2 ? Rarity.UNCOMMON : Rarity.COMMON), k, t)));
            }
        }
    }

    public static final DeferredBlock<Block> FABRICATOR_CALIBRATOR = addon("fabricator_calibrator", FabricatorRecipes.Addon.CALIBRATOR);
    public static final DeferredBlock<Block> FABRICATOR_FORGE = addon("fabricator_forge", FabricatorRecipes.Addon.FORGE);
    public static final DeferredBlock<Block> FABRICATOR_REACTOR = addon("fabricator_reactor", FabricatorRecipes.Addon.REACTOR);
    public static final DeferredBlock<Block> FABRICATOR_ARM = addon("fabricator_arm", FabricatorRecipes.Addon.ARM);

    /** A Fabricator add-on block and its item. */
    private static DeferredBlock<Block> addon(String id, FabricatorRecipes.Addon kind) {
        DeferredBlock<Block> block = BLOCKS.register(id, () -> new FabricatorAddonBlock(BlockBehaviour.Properties.of().strength(5.0f, 6.0f)
                .requiresCorrectToolForDrops().sound(SoundType.METAL).lightLevel(state -> kind == FabricatorRecipes.Addon.REACTOR ? 7 : 0), kind));
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    // === SPACEQUAKES: fissures, the Fissure Extractor, Reiryoku Containers, the Blank Ritual ===
    /** A spacequake fissure: raw Reiryoku seeps out. Unbreakable (its item is for creative mode); glows by how full it is. */
    public static final DeferredBlock<Block> SPACEQUAKE_FISSURE = BLOCKS.register("spacequake_fissure", () -> new SpacequakeFissureBlock(BlockBehaviour.Properties.of()
            .strength(-1.0f, 3600000.0f).noLootTable().sound(SoundType.AMETHYST).lightLevel(SpacequakeFissureBlock::light)));
    public static final DeferredItem<Item> SPACEQUAKE_FISSURE_ITEM = ITEMS.register("spacequake_fissure", () -> new BlockItem(SPACEQUAKE_FISSURE.get(), new Item.Properties().rarity(Rarity.EPIC)));
    /** A Reiryoku Container: carries raw Reiryoku (on the item, and in the block when it's placed). */
    public static final DeferredBlock<Block> REIRYOKU_CONTAINER = BLOCKS.register("reiryoku_container", () -> new ReiryokuContainerBlock(BlockBehaviour.Properties.of()
            .strength(1.5f, 6.0f).sound(SoundType.GLASS).noOcclusion().lightLevel(ReiryokuContainerBlock::light)));
    public static final DeferredItem<Item> REIRYOKU_CONTAINER_ITEM = ITEMS.register("reiryoku_container", () -> new ReiryokuContainerItem(REIRYOKU_CONTAINER.get(), new Item.Properties().stacksTo(16)));
    /** Eight of these around a fissure, at its height, and the Fissure Extractor on top. */
    public static final DeferredBlock<Block> EXTRACTOR_CASING = BLOCKS.register("extractor_casing", () -> new Block(BlockBehaviour.Properties.of()
            .strength(4.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final DeferredItem<Item> EXTRACTOR_CASING_ITEM = ITEMS.register("extractor_casing", () -> new BlockItem(EXTRACTOR_CASING.get(), new Item.Properties()));
    public static final DeferredBlock<Block> REIRYOKU_EXTRACTOR = BLOCKS.register("fissure_extractor", () -> new ReiryokuExtractorBlock(BlockBehaviour.Properties.of()
            .strength(5.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.METAL).lightLevel(state -> state.getValue(ReiryokuExtractorBlock.ACTIVE) ? 11 : 0)));
    public static final DeferredItem<Item> REIRYOKU_EXTRACTOR_ITEM = ITEMS.register("fissure_extractor", () -> new BlockItem(REIRYOKU_EXTRACTOR.get(), new Item.Properties()));
    /** The circle for the spacequake ritual. */
    public static final DeferredBlock<Block> BLANK_RITUAL = BLOCKS.register("blank_ritual", () -> new BlankRitualBlock(BlockBehaviour.Properties.of()
            .strength(0.5f).sound(SoundType.WOOL).noOcclusion().lightLevel(BlankRitualBlock::light)));
    public static final DeferredItem<Item> BLANK_RITUAL_ITEM = ITEMS.register("blank_ritual", () -> new BlockItem(BLANK_RITUAL.get(), new Item.Properties().stacksTo(16)));

    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<SpacequakeFissureBlockEntity>> SPACEQUAKE_FISSURE_BE = BLOCK_ENTITY_TYPES.register("spacequake_fissure_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(SpacequakeFissureBlockEntity::new, SPACEQUAKE_FISSURE.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<ReiryokuContainerBlockEntity>> REIRYOKU_CONTAINER_BE = BLOCK_ENTITY_TYPES.register("reiryoku_container_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(ReiryokuContainerBlockEntity::new, REIRYOKU_CONTAINER.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<ReiryokuExtractorBlockEntity>> REIRYOKU_EXTRACTOR_BE = BLOCK_ENTITY_TYPES.register("fissure_extractor_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(ReiryokuExtractorBlockEntity::new, REIRYOKU_EXTRACTOR.get()).build(null));
    /** World generation: fissures on the surface (placed by data/datealive/neoforge/biome_modifier/spacequake_fissures.json). */
    public static final Supplier<net.minecraft.world.level.levelgen.feature.Feature<net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration>> SPACEQUAKE_FISSURE_FEATURE =
            FEATURES.register("spacequake_fissure", () -> new SpacequakeFissureFeature(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));

    // === AST AND DEM: crashed ships, the Bandersnatch, the Blueprint Restorer, the Prototype Workshop ===
    public static final DeferredBlock<Block> DEM_HULL = BLOCKS.register("dem_hull", () -> new Block(BlockBehaviour.Properties.of()
            .strength(5.0f, 12.0f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final DeferredItem<Item> DEM_HULL_ITEM = ITEMS.register("dem_hull", () -> new BlockItem(DEM_HULL.get(), new Item.Properties()));
    public static final DeferredBlock<Block> DEM_HULL_DARK = BLOCKS.register("dem_hull_dark", () -> new Block(BlockBehaviour.Properties.of()
            .strength(5.0f, 12.0f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final DeferredItem<Item> DEM_HULL_DARK_ITEM = ITEMS.register("dem_hull_dark", () -> new BlockItem(DEM_HULL_DARK.get(), new Item.Properties()));
    public static final DeferredBlock<Block> DEM_HULL_LIGHT = BLOCKS.register("dem_hull_light", () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.METAL).lightLevel(state -> 12)));
    public static final DeferredItem<Item> DEM_HULL_LIGHT_ITEM = ITEMS.register("dem_hull_light", () -> new BlockItem(DEM_HULL_LIGHT.get(), new Item.Properties()));
    public static final DeferredBlock<Block> DEM_DECK = BLOCKS.register("dem_deck", () -> new Block(BlockBehaviour.Properties.of()
            .strength(5.0f, 12.0f).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK)));
    public static final DeferredItem<Item> DEM_DECK_ITEM = ITEMS.register("dem_deck", () -> new BlockItem(DEM_DECK.get(), new Item.Properties()));
    /** A wreck's core: it launches the Bandersnatch guard, and can't be broken until the guard is beaten. */
    public static final DeferredBlock<Block> SHIP_CORE = BLOCKS.register("ship_core", () -> new ShipCoreBlock(BlockBehaviour.Properties.of()
            .strength(25.0f, 1200.0f).requiresCorrectToolForDrops().sound(SoundType.METAL).lightLevel(state -> 10)));
    public static final DeferredItem<Item> SHIP_CORE_ITEM = ITEMS.register("ship_core", () -> new BlockItem(SHIP_CORE.get(), new Item.Properties().rarity(Rarity.EPIC)));
    /** A wreck's cargo: locked until the guard is beaten; it drops what's in it, never itself. */
    public static final DeferredBlock<Block> CARGO_CRATE = BLOCKS.register("cargo_crate", () -> new CargoCrateBlock(BlockBehaviour.Properties.of()
            .strength(4.0f, 1200.0f).noLootTable().sound(SoundType.METAL)));
    public static final DeferredItem<Item> CARGO_CRATE_ITEM = ITEMS.register("cargo_crate", () -> new BlockItem(CARGO_CRATE.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final DeferredBlock<Block> BLUEPRINT_RESTORER = BLOCKS.register("blueprint_restorer", () -> new RestorerBlock(BlockBehaviour.Properties.of()
            .strength(5.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.METAL).lightLevel(state -> 7)));
    public static final DeferredItem<Item> BLUEPRINT_RESTORER_ITEM = ITEMS.register("blueprint_restorer", () -> new BlockItem(BLUEPRINT_RESTORER.get(), new Item.Properties()));
    public static final DeferredBlock<Block> RESTORER_FRAME = BLOCKS.register("restorer_frame", () -> new Block(BlockBehaviour.Properties.of()
            .strength(4.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final DeferredItem<Item> RESTORER_FRAME_ITEM = ITEMS.register("restorer_frame", () -> new BlockItem(RESTORER_FRAME.get(), new Item.Properties()));
    public static final DeferredBlock<Block> HOLO_EMITTER = BLOCKS.register("holo_emitter", () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.GLASS).lightLevel(state -> 10)));
    public static final DeferredItem<Item> HOLO_EMITTER_ITEM = ITEMS.register("holo_emitter", () -> new BlockItem(HOLO_EMITTER.get(), new Item.Properties()));
    public static final DeferredBlock<Block> WORKSHOP_PLATING = BLOCKS.register("workshop_plating", () -> new Block(BlockBehaviour.Properties.of()
            .strength(4.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final DeferredItem<Item> WORKSHOP_PLATING_ITEM = ITEMS.register("workshop_plating", () -> new BlockItem(WORKSHOP_PLATING.get(), new Item.Properties()));
    public static final DeferredBlock<Block> WORKSHOP_CONTROLLER = BLOCKS.register("workshop_controller", () -> new WorkshopControllerBlock(BlockBehaviour.Properties.of()
            .strength(5.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.METAL).lightLevel(state -> 6)));
    public static final DeferredItem<Item> WORKSHOP_CONTROLLER_ITEM = ITEMS.register("workshop_controller", () -> new BlockItem(WORKSHOP_CONTROLLER.get(), new Item.Properties()));
    public static final DeferredBlock<Block> PROTOTYPE_ASSEMBLER = workshopModule("prototype_assembler", WorkshopShape.Module.ASSEMBLER, 0);
    public static final DeferredItem<Item> PROTOTYPE_ASSEMBLER_ITEM = ITEMS.register("prototype_assembler", () -> new BlockItem(PROTOTYPE_ASSEMBLER.get(), new Item.Properties()));
    public static final DeferredBlock<Block> RESEARCH_ANALYZER = workshopModule("research_analyzer", WorkshopShape.Module.ANALYZER, 5);
    public static final DeferredItem<Item> RESEARCH_ANALYZER_ITEM = ITEMS.register("research_analyzer", () -> new BlockItem(RESEARCH_ANALYZER.get(), new Item.Properties()));
    public static final DeferredBlock<Block> CAPACITOR_BANK = workshopModule("capacitor_bank", WorkshopShape.Module.CAPACITOR, 3);
    public static final DeferredItem<Item> CAPACITOR_BANK_ITEM = ITEMS.register("capacitor_bank", () -> new BlockItem(CAPACITOR_BANK.get(), new Item.Properties()));
    public static final DeferredBlock<Block> FUSION_FORGE = workshopModule("fusion_forge", WorkshopShape.Module.FORGE, 13);
    public static final DeferredItem<Item> FUSION_FORGE_ITEM = ITEMS.register("fusion_forge", () -> new BlockItem(FUSION_FORGE.get(), new Item.Properties()));

    static DeferredBlock<Block> workshopModule(String id, WorkshopShape.Module module, int light) {
        return BLOCKS.register(id, () -> new WorkshopModuleBlock(BlockBehaviour.Properties.of().strength(4.0f, 6.0f).requiresCorrectToolForDrops()
                .sound(SoundType.METAL).lightLevel(state -> light), module));
    }

    public static final DeferredItem<Item> DAMAGED_BLUEPRINT = ITEMS.register("damaged_blueprint", () -> new DamagedBlueprintItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> PROTOTYPE_SCHEMATIC = ITEMS.register("prototype_schematic", () -> new PrototypeSchematicItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> PROTOTYPE_WEAPON = ITEMS.register("prototype_weapon", () -> new PrototypeWeaponItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> PROTOTYPE_MODULE = ITEMS.register("prototype_module", () -> new PrototypeModuleItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> BANDERSNATCH_PLATING = ITEMS.register("bandersnatch_plating", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> BANDERSNATCH_CORE = ITEMS.register("bandersnatch_core", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final Supplier<EntityType<BandersnatchEntity>> BANDERSNATCH = ENTITY_TYPES.register("bandersnatch", () -> EntityType.Builder.<BandersnatchEntity>of(BandersnatchEntity::new, MobCategory.MONSTER).sized(0.9F, 1.7F).clientTrackingRange(10).build("bandersnatch"));
    public static final DeferredItem<Item> BANDERSNATCH_SPAWN_EGG = ITEMS.register("bandersnatch_spawn_egg", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(BANDERSNATCH, 0x2B2F36, 0xE03040, new Item.Properties()));

    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<ShipCoreBlockEntity>> SHIP_CORE_BE = BLOCK_ENTITY_TYPES.register("ship_core_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(ShipCoreBlockEntity::new, SHIP_CORE.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<CargoCrateBlockEntity>> CARGO_CRATE_BE = BLOCK_ENTITY_TYPES.register("cargo_crate_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(CargoCrateBlockEntity::new, CARGO_CRATE.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<RestorerBlockEntity>> RESTORER_BE = BLOCK_ENTITY_TYPES.register("blueprint_restorer_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(RestorerBlockEntity::new, BLUEPRINT_RESTORER.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<WorkshopControllerBlockEntity>> WORKSHOP_BE = BLOCK_ENTITY_TYPES.register("workshop_controller_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(WorkshopControllerBlockEntity::new, WORKSHOP_CONTROLLER.get()).build(null));
    /** World generation: crashed DEM ships (placed by data/datealive/neoforge/biome_modifier/dem_ships.json). */
    public static final Supplier<net.minecraft.world.level.levelgen.feature.Feature<net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration>> DEM_SHIP_FEATURE =
            FEATURES.register("dem_ship", () -> new DemShipFeature(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));

    // === POWER (docs/26): solar, geothermal, battery banks, cables and pipes, the electrolyzer and processor, fuel cells, RTGs,
    // perimeter pylons, orbital relays, the fusion reactor ===
    public static final DeferredBlock<Block> SOLAR_PANEL = machine("solar_panel", SolarPanelBlockEntity::new, false, Block.box(0, 0, 0, 16, 6, 16), 0, SoundType.METAL, true);
    public static final DeferredItem<Item> SOLAR_PANEL_ITEM = blockItem("solar_panel", SOLAR_PANEL);
    public static final DeferredBlock<Block> ADVANCED_SOLAR_PANEL = machine("advanced_solar_panel", SolarPanelBlockEntity::new, false, Block.box(0, 0, 0, 16, 6, 16), 0, SoundType.METAL, true);
    public static final DeferredItem<Item> ADVANCED_SOLAR_PANEL_ITEM = blockItem("advanced_solar_panel", ADVANCED_SOLAR_PANEL);
    /** A geyser vent: deep underground, in clusters (GeyserFeature); it can't be broken. A Geothermal Turbine caps it. */
    public static final DeferredBlock<Block> GEYSER_VENT = BLOCKS.register("geyser_vent", () -> new PowerMachineBlock(BlockBehaviour.Properties.of()
            .strength(-1.0f, 3_600_000.0f).noLootTable().sound(SoundType.BASALT).lightLevel(state -> 7), GeyserVentBlockEntity::new, false));
    public static final DeferredItem<Item> GEYSER_VENT_ITEM = blockItem("geyser_vent", GEYSER_VENT);
    public static final DeferredBlock<Block> LITHIUM_DEPOSIT = BLOCKS.register("lithium_deposit", () -> new Block(BlockBehaviour.Properties.of()
            .strength(3.0f, 3.0f).requiresCorrectToolForDrops().sound(SoundType.AMETHYST).lightLevel(state -> 4)));
    public static final DeferredItem<Item> LITHIUM_DEPOSIT_ITEM = blockItem("lithium_deposit", LITHIUM_DEPOSIT);
    public static final DeferredBlock<Block> GEOTHERMAL_CASING = part("geothermal_casing", 4.0f, SoundType.NETHERITE_BLOCK, 0);
    public static final DeferredItem<Item> GEOTHERMAL_CASING_ITEM = blockItem("geothermal_casing", GEOTHERMAL_CASING);
    public static final DeferredBlock<Block> GEOTHERMAL_TURBINE = machine("geothermal_turbine", GeothermalTurbineBlockEntity::new, true, null, 6, SoundType.METAL, false);
    public static final DeferredItem<Item> GEOTHERMAL_TURBINE_ITEM = blockItem("geothermal_turbine", GEOTHERMAL_TURBINE);
    public static final DeferredBlock<Block> HEAT_EXCHANGER = part("heat_exchanger", 4.0f, SoundType.COPPER, 0);
    public static final DeferredItem<Item> HEAT_EXCHANGER_ITEM = blockItem("heat_exchanger", HEAT_EXCHANGER);
    public static final DeferredBlock<Block> BATTERY_CONTROLLER = machine("battery_controller", BatteryControllerBlockEntity::new, true, null, 5, SoundType.METAL, false);
    public static final DeferredItem<Item> BATTERY_CONTROLLER_ITEM = blockItem("battery_controller", BATTERY_CONTROLLER);
    public static final DeferredBlock<Block> BATTERY_CELL = part("battery_cell", 3.0f, SoundType.METAL, 0);
    public static final DeferredItem<Item> BATTERY_CELL_ITEM = blockItem("battery_cell", BATTERY_CELL);
    public static final DeferredBlock<Block> ADVANCED_BATTERY_CELL = part("advanced_battery_cell", 3.0f, SoundType.METAL, 3);
    public static final DeferredItem<Item> ADVANCED_BATTERY_CELL_ITEM = blockItem("advanced_battery_cell", ADVANCED_BATTERY_CELL);
    public static final DeferredBlock<Block> QUANTUM_BATTERY_CELL = part("quantum_battery_cell", 3.0f, SoundType.METAL, 7);
    public static final DeferredItem<Item> QUANTUM_BATTERY_CELL_ITEM = ITEMS.register("quantum_battery_cell", () -> new BlockItem(QUANTUM_BATTERY_CELL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredBlock<Block> BATTERY_PORT = BLOCKS.register("battery_port", () -> new BatteryPortBlock(BlockBehaviour.Properties.of()
            .strength(3.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final DeferredItem<Item> BATTERY_PORT_ITEM = blockItem("battery_port", BATTERY_PORT);
    public static final DeferredBlock<Block> COPPER_CABLE = line("copper_cable", Power.Line.COPPER, SoundType.COPPER, 0);
    public static final DeferredItem<Item> COPPER_CABLE_ITEM = blockItem("copper_cable", COPPER_CABLE);
    public static final DeferredBlock<Block> GOLD_CABLE = line("gold_cable", Power.Line.GOLD, SoundType.METAL, 0);
    public static final DeferredItem<Item> GOLD_CABLE_ITEM = blockItem("gold_cable", GOLD_CABLE);
    public static final DeferredBlock<Block> SUPERCONDUCTING_CABLE = line("superconducting_cable", Power.Line.SUPERCONDUCTOR, SoundType.METAL, 5);
    public static final DeferredItem<Item> SUPERCONDUCTING_CABLE_ITEM = blockItem("superconducting_cable", SUPERCONDUCTING_CABLE);
    public static final DeferredBlock<Block> FLUID_PIPE = line("fluid_pipe", Power.Line.PIPE, SoundType.COPPER, 0);
    public static final DeferredItem<Item> FLUID_PIPE_ITEM = blockItem("fluid_pipe", FLUID_PIPE);
    public static final DeferredBlock<Block> REINFORCED_FLUID_PIPE = line("reinforced_fluid_pipe", Power.Line.REINFORCED_PIPE, SoundType.NETHERITE_BLOCK, 0);
    public static final DeferredItem<Item> REINFORCED_FLUID_PIPE_ITEM = blockItem("reinforced_fluid_pipe", REINFORCED_FLUID_PIPE);
    public static final DeferredBlock<Block> FLUID_TANK = BLOCKS.register("fluid_tank", () -> new FluidTankBlock(BlockBehaviour.Properties.of()
            .strength(3.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.GLASS).noOcclusion()
            .isRedstoneConductor((st, l, p) -> false).isSuffocating((st, l, p) -> false).isViewBlocking((st, l, p) -> false)));
    public static final DeferredItem<Item> FLUID_TANK_ITEM = blockItem("fluid_tank", FLUID_TANK);
    public static final DeferredBlock<Block> ELECTRIC_PUMP = machine("electric_pump", PumpBlockEntity::new, false, null, 0, SoundType.METAL, false);
    public static final DeferredItem<Item> ELECTRIC_PUMP_ITEM = blockItem("electric_pump", ELECTRIC_PUMP);
    public static final DeferredBlock<Block> ELECTROLYZER = machine("electrolyzer", ElectrolyzerBlockEntity::new, true, null, 8, SoundType.METAL, false);
    public static final DeferredItem<Item> ELECTROLYZER_ITEM = blockItem("electrolyzer", ELECTROLYZER);
    public static final DeferredBlock<Block> CHEMICAL_PROCESSOR = machine("chemical_processor", ChemicalProcessorBlockEntity::new, true, null, 8, SoundType.METAL, false);
    public static final DeferredItem<Item> CHEMICAL_PROCESSOR_ITEM = blockItem("chemical_processor", CHEMICAL_PROCESSOR);
    public static final DeferredBlock<Block> FUEL_CELL_CONTROLLER = machine("fuel_cell_controller", FuelCellControllerBlockEntity::new, true, null, 8, SoundType.METAL, false);
    public static final DeferredItem<Item> FUEL_CELL_CONTROLLER_ITEM = blockItem("fuel_cell_controller", FUEL_CELL_CONTROLLER);
    public static final DeferredBlock<Block> FUEL_CELL = part("fuel_cell", 3.0f, SoundType.METAL, 0);
    public static final DeferredItem<Item> FUEL_CELL_ITEM = blockItem("fuel_cell", FUEL_CELL);
    public static final DeferredBlock<Block> PRESSURE_REGULATOR = part("pressure_regulator", 3.0f, SoundType.COPPER, 0);
    public static final DeferredItem<Item> PRESSURE_REGULATOR_ITEM = blockItem("pressure_regulator", PRESSURE_REGULATOR);
    public static final DeferredBlock<Block> MILITARY_RTG = machine("military_rtg", RtgBlockEntity::new, false, Block.box(1, 0, 1, 15, 16, 15), 5, SoundType.NETHERITE_BLOCK, true);
    public static final DeferredItem<Item> MILITARY_RTG_ITEM = ITEMS.register("military_rtg", () -> new RtgItem(MILITARY_RTG.get(), new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredBlock<Block> PERIMETER_PYLON = machine("perimeter_pylon", PylonBlockEntity::new, false, Block.box(2, 0, 2, 14, 16, 14), 10, SoundType.METAL, true);
    public static final DeferredItem<Item> PERIMETER_PYLON_ITEM = blockItem("perimeter_pylon", PERIMETER_PYLON);
    public static final DeferredBlock<Block> ORBITAL_RELAY = machine("orbital_relay", RelayBlockEntity::new, false, Block.box(1, 0, 1, 15, 14, 15), 6, SoundType.METAL, true);
    public static final DeferredItem<Item> ORBITAL_RELAY_ITEM = ITEMS.register("orbital_relay", () -> new BlockItem(ORBITAL_RELAY.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredBlock<Block> FUSION_CONTROLLER = machine("fusion_controller", FusionControllerBlockEntity::new, true, null, 14, SoundType.NETHERITE_BLOCK, false);
    public static final DeferredItem<Item> FUSION_CONTROLLER_ITEM = ITEMS.register("fusion_controller", () -> new BlockItem(FUSION_CONTROLLER.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final DeferredBlock<Block> REACTOR_CASING = part("reactor_casing", 5.0f, SoundType.NETHERITE_BLOCK, 0);
    public static final DeferredItem<Item> REACTOR_CASING_ITEM = blockItem("reactor_casing", REACTOR_CASING);
    public static final DeferredBlock<Block> REACTOR_GLASS = BLOCKS.register("reactor_glass", () -> new net.minecraft.world.level.block.TransparentBlock(BlockBehaviour.Properties.of()
            .strength(3.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.GLASS).noOcclusion().isValidSpawn((st, l, p, type) -> false)
            .isRedstoneConductor((st, l, p) -> false).isSuffocating((st, l, p) -> false).isViewBlocking((st, l, p) -> false)));
    public static final DeferredItem<Item> REACTOR_GLASS_ITEM = blockItem("reactor_glass", REACTOR_GLASS);
    public static final DeferredBlock<Block> MAGNETIC_COIL = part("magnetic_coil", 5.0f, SoundType.COPPER, 4);
    public static final DeferredItem<Item> MAGNETIC_COIL_ITEM = blockItem("magnetic_coil", MAGNETIC_COIL);
    public static final DeferredBlock<Block> REACTOR_COOLANT_PORT = part("reactor_coolant_port", 5.0f, SoundType.NETHERITE_BLOCK, 0);
    public static final DeferredItem<Item> REACTOR_COOLANT_PORT_ITEM = blockItem("reactor_coolant_port", REACTOR_COOLANT_PORT);
    public static final DeferredBlock<Block> REACTOR_POWER_PORT = part("reactor_power_port", 5.0f, SoundType.NETHERITE_BLOCK, 0);
    public static final DeferredItem<Item> REACTOR_POWER_PORT_ITEM = blockItem("reactor_power_port", REACTOR_POWER_PORT);

    public static final DeferredItem<Item> EMPTY_CANISTER = canister("empty_canister", CanisterItem.Content.EMPTY);
    public static final DeferredItem<Item> HYDROGEN_CANISTER = canister("hydrogen_canister", CanisterItem.Content.HYDROGEN);
    public static final DeferredItem<Item> HYDRAZINE_CANISTER = canister("hydrazine_canister", CanisterItem.Content.HYDRAZINE);
    public static final DeferredItem<Item> DEUTERIUM_CANISTER = canister("deuterium_canister", CanisterItem.Content.DEUTERIUM);
    public static final DeferredItem<Item> TRITIUM_CANISTER = canister("tritium_canister", CanisterItem.Content.TRITIUM);
    public static final DeferredItem<Item> LITHIUM_CRYSTAL = ITEMS.register("lithium_crystal", () -> new InfoItem(new Item.Properties(),
            "Found around geyser vents. A Chemical Processor", "breeds it into Tritium for the fusion reactor."));
    public static final DeferredItem<Item> ISOTOPE_CAPSULE = ITEMS.register("isotope_capsule", () -> new InfoItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
            "Salvaged from a crashed DEM ship's core.", "Seal it into an RTG Core."));
    public static final DeferredItem<Item> RTG_CORE = ITEMS.register("rtg_core", () -> new InfoItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
            "The heart of a Military RTG."));
    public static final DeferredItem<Item> GEO_PROBE = ITEMS.register("geo_probe", () -> new GeoProbeItem(new Item.Properties().stacksTo(1)));

    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<SolarPanelBlockEntity>> SOLAR_PANEL_BE = BLOCK_ENTITY_TYPES.register("solar_panel_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(SolarPanelBlockEntity::new, SOLAR_PANEL.get(), ADVANCED_SOLAR_PANEL.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<GeyserVentBlockEntity>> GEYSER_VENT_BE = BLOCK_ENTITY_TYPES.register("geyser_vent_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(GeyserVentBlockEntity::new, GEYSER_VENT.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<GeothermalTurbineBlockEntity>> GEOTHERMAL_TURBINE_BE = BLOCK_ENTITY_TYPES.register("geothermal_turbine_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(GeothermalTurbineBlockEntity::new, GEOTHERMAL_TURBINE.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<BatteryControllerBlockEntity>> BATTERY_CONTROLLER_BE = BLOCK_ENTITY_TYPES.register("battery_controller_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(BatteryControllerBlockEntity::new, BATTERY_CONTROLLER.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<FluidTankBlockEntity>> FLUID_TANK_BE = BLOCK_ENTITY_TYPES.register("fluid_tank_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(FluidTankBlockEntity::new, FLUID_TANK.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<PumpBlockEntity>> PUMP_BE = BLOCK_ENTITY_TYPES.register("electric_pump_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(PumpBlockEntity::new, ELECTRIC_PUMP.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<ElectrolyzerBlockEntity>> ELECTROLYZER_BE = BLOCK_ENTITY_TYPES.register("electrolyzer_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(ElectrolyzerBlockEntity::new, ELECTROLYZER.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<ChemicalProcessorBlockEntity>> CHEMICAL_PROCESSOR_BE = BLOCK_ENTITY_TYPES.register("chemical_processor_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(ChemicalProcessorBlockEntity::new, CHEMICAL_PROCESSOR.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<FuelCellControllerBlockEntity>> FUEL_CELL_CONTROLLER_BE = BLOCK_ENTITY_TYPES.register("fuel_cell_controller_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(FuelCellControllerBlockEntity::new, FUEL_CELL_CONTROLLER.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<RtgBlockEntity>> RTG_BE = BLOCK_ENTITY_TYPES.register("military_rtg_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(RtgBlockEntity::new, MILITARY_RTG.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<PylonBlockEntity>> PYLON_BE = BLOCK_ENTITY_TYPES.register("perimeter_pylon_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(PylonBlockEntity::new, PERIMETER_PYLON.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<RelayBlockEntity>> RELAY_BE = BLOCK_ENTITY_TYPES.register("orbital_relay_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(RelayBlockEntity::new, ORBITAL_RELAY.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<FusionControllerBlockEntity>> FUSION_CONTROLLER_BE = BLOCK_ENTITY_TYPES.register("fusion_controller_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(FusionControllerBlockEntity::new, FUSION_CONTROLLER.get()).build(null));
    // === DEM THREAT (docs/27): the Base Core, the Territory Shield, Reiryoku turrets and conduits, Nibelcol, Adepti, drop pods ===
    public static final DeferredBlock<Block> BASE_CORE = machine("base_core", BaseCoreBlockEntity::new, true, null, 9, SoundType.NETHERITE_BLOCK, false);
    public static final DeferredItem<Item> BASE_CORE_ITEM = ITEMS.register("base_core", () -> new BlockItem(BASE_CORE.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredBlock<Block> TERRITORY_SHIELD = machine("territory_shield", ShieldGeneratorBlockEntity::new, false, Block.box(1, 0, 1, 15, 14, 15), 12, SoundType.NETHERITE_BLOCK, true);
    public static final DeferredItem<Item> TERRITORY_SHIELD_ITEM = ITEMS.register("territory_shield", () -> new BlockItem(TERRITORY_SHIELD.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredBlock<Block> REIRYOKU_BEAM_TURRET = machine("reiryoku_beam_turret", ReiryokuTurretBlockEntity::new, false, Block.box(2, 0, 2, 14, 15, 14), 7, SoundType.METAL, true);
    public static final DeferredItem<Item> REIRYOKU_BEAM_TURRET_ITEM = ITEMS.register("reiryoku_beam_turret", () -> new BlockItem(REIRYOKU_BEAM_TURRET.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredBlock<Block> REIRYOKU_PULSE_TURRET = machine("reiryoku_pulse_turret", ReiryokuTurretBlockEntity::new, false, Block.box(2, 0, 2, 14, 13, 14), 7, SoundType.METAL, true);
    public static final DeferredItem<Item> REIRYOKU_PULSE_TURRET_ITEM = ITEMS.register("reiryoku_pulse_turret", () -> new BlockItem(REIRYOKU_PULSE_TURRET.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredBlock<Block> REIRYOKU_CONDUIT = BLOCKS.register("reiryoku_conduit", () -> new ConduitBlock(BlockBehaviour.Properties.of()
            .strength(0.8f, 3.0f).sound(SoundType.AMETHYST).noOcclusion().lightLevel(state -> 6)));
    public static final DeferredItem<Item> REIRYOKU_CONDUIT_ITEM = blockItem("reiryoku_conduit", REIRYOKU_CONDUIT);
    public static final DeferredItem<Item> NIBELCOL_FRAGMENT = ITEMS.register("nibelcol_fragment", () -> new InfoItem(new Item.Properties(),
            "What's left of a Nibelcol: a sliver of black,", "still cold. Westcott's work."));
    public static final DeferredItem<Item> ADEPTUS_INSIGNIA = ITEMS.register("adeptus_insignia", () -> new InfoItem(new Item.Properties().rarity(Rarity.RARE),
            "Worn by DEM's ranked Wizards.", "It makes Territory Amplifiers."));
    public static final DeferredItem<Item> TERRITORY_AMPLIFIER = ITEMS.register("territory_amplifier", () -> new InfoItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
            "Goes into a Territory Shield (two slots):", "each makes it stronger."));
    public static final DeferredItem<Item> SIGNAL_SCRAMBLER = ITEMS.register("signal_scrambler", () -> new SignalScramblerItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<BaseCoreBlockEntity>> BASE_CORE_BE = BLOCK_ENTITY_TYPES.register("base_core_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(BaseCoreBlockEntity::new, BASE_CORE.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<ShieldGeneratorBlockEntity>> TERRITORY_SHIELD_BE = BLOCK_ENTITY_TYPES.register("territory_shield_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(ShieldGeneratorBlockEntity::new, TERRITORY_SHIELD.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<ReiryokuTurretBlockEntity>> REIRYOKU_TURRET_BE = BLOCK_ENTITY_TYPES.register("reiryoku_turret_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(ReiryokuTurretBlockEntity::new, REIRYOKU_BEAM_TURRET.get(), REIRYOKU_PULSE_TURRET.get()).build(null));
    public static final Supplier<EntityType<NibelcolEntity>> NIBELCOL = ENTITY_TYPES.register("nibelcol", () -> EntityType.Builder.<NibelcolEntity>of(NibelcolEntity::new, MobCategory.MONSTER).sized(0.5F, 1.6F).clientTrackingRange(10).build("nibelcol"));
    public static final DeferredItem<Item> NIBELCOL_SPAWN_EGG = ITEMS.register("nibelcol_spawn_egg", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(NIBELCOL, 0x111018, 0x6B2A8C, new Item.Properties()));
    public static final Supplier<EntityType<WestcottEntity>> WESTCOTT = ENTITY_TYPES.register("isaac_westcott", () -> EntityType.Builder.<WestcottEntity>of(WestcottEntity::new, MobCategory.MONSTER).sized(0.65F, 2.1F).fireImmune().clientTrackingRange(10).build("isaac_westcott"));
    public static final Supplier<EntityType<AdeptusWizardEntity>> ADEPTUS_WIZARD = ENTITY_TYPES.register("adeptus_wizard", () -> EntityType.Builder.<AdeptusWizardEntity>of(AdeptusWizardEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(10).build("adeptus_wizard"));
    public static final DeferredItem<Item> WESTCOTT_SPAWN_EGG = ITEMS.register("isaac_westcott_spawn_egg", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(WESTCOTT, 0x14121A, 0xD8C690, new Item.Properties()));
    public static final DeferredItem<Item> ADEPTUS_WIZARD_SPAWN_EGG = ITEMS.register("adeptus_wizard_spawn_egg", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ADEPTUS_WIZARD, 0x2A2D3A, 0xC02848, new Item.Properties()));

    // === BUNKERS (docs/28): the Spacequake Shelter's core, Bunker Kits, Bunker Wall and Glass ===
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<ShelterCoreBlockEntity>> SHELTER_CORE_BE = BLOCK_ENTITY_TYPES.register("shelter_core_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(ShelterCoreBlockEntity::new, SPACEQUAKE_SHELTER.get()).build(null));
    public static final DeferredBlock<Block> BUNKER_WALL = BLOCKS.register("bunker_wall", () -> new BunkerWallBlock(BlockBehaviour.Properties.of().strength(8.0f, 1200.0f).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final DeferredItem<Item> BUNKER_WALL_ITEM = blockItem("bunker_wall", BUNKER_WALL);
    public static final DeferredBlock<Block> BUNKER_GLASS = BLOCKS.register("bunker_glass", () -> new BunkerWallBlock(BlockBehaviour.Properties.of().strength(6.0f, 1200.0f).requiresCorrectToolForDrops().sound(SoundType.GLASS).noOcclusion()
            .isViewBlocking((st, lvl, pos) -> false).isSuffocating((st, lvl, pos) -> false).isRedstoneConductor((st, lvl, pos) -> false)));
    public static final DeferredItem<Item> BUNKER_GLASS_ITEM = blockItem("bunker_glass", BUNKER_GLASS);
    public static final DeferredItem<Item> SMALL_BUNKER_KIT = ITEMS.register("small_bunker_kit", () -> new BunkerKitItem(new Item.Properties(), 1));
    public static final DeferredItem<Item> MEDIUM_BUNKER_KIT = ITEMS.register("medium_bunker_kit", () -> new BunkerKitItem(new Item.Properties().rarity(Rarity.UNCOMMON), 2));
    public static final DeferredItem<Item> LARGE_BUNKER_KIT = ITEMS.register("large_bunker_kit", () -> new BunkerKitItem(new Item.Properties().rarity(Rarity.RARE), 3));

    // === DEM NEURAL AUGMENTATION (docs/29): the Neural Surgery Station and the implants ===
    public static final DeferredBlock<Block> NEURAL_SURGERY_STATION = machine("neural_surgery_station", SurgeryStationBlockEntity::new, true, Block.box(0, 0, 0, 16, 14, 16), 8, SoundType.METAL, true);
    /** What an Angel builds for a while (docs/30): ice bridges, throne steps, light orbs. No item: only Angels make it. */
    public static final DeferredBlock<Block> ANGEL_CONSTRUCT = BLOCKS.register("angel_construct", () -> new AngelConstructBlock(BlockBehaviour.Properties.of().strength(0.3F)
            .noLootTable().noOcclusion().lightLevel(AngelConstructBlock::light).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
            .sound(SoundType.GLASS).isValidSpawn((st, l, ps, t) -> false).isRedstoneConductor((st, l, ps) -> false).isSuffocating((st, l, ps) -> false).isViewBlocking((st, l, ps) -> false)));
    public static final DeferredItem<Item> NEURAL_SURGERY_STATION_ITEM = ITEMS.register("neural_surgery_station", () -> new BlockItem(NEURAL_SURGERY_STATION.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<SurgeryStationBlockEntity>> SURGERY_STATION_BE = BLOCK_ENTITY_TYPES.register("neural_surgery_station_be", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(SurgeryStationBlockEntity::new, NEURAL_SURGERY_STATION.get()).build(null));
    public static final DeferredItem<Item> CORTEX_OVERCLOCK = ITEMS.register("cortex_overclock", () -> new ImplantItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), Implants.Implant.CORTEX_OVERCLOCK));
    public static final DeferredItem<Item> SYNAPTIC_DAMPENER = ITEMS.register("synaptic_dampener", () -> new ImplantItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), Implants.Implant.SYNAPTIC_DAMPENER));
    public static final DeferredItem<Item> DIRECT_LINK_OPTICS = ITEMS.register("direct_link_optics", () -> new ImplantItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), Implants.Implant.DIRECT_LINK_OPTICS));
    public static final DeferredItem<Item> ADRENAL_STABILIZER = ITEMS.register("adrenal_stabilizer", () -> new ImplantItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), Implants.Implant.ADRENAL_STABILIZER));
    public static final DeferredItem<Item> REINFORCED_LUNGS = ITEMS.register("reinforced_lungs", () -> new ImplantItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), Implants.Implant.REINFORCED_LUNGS));
    public static final DeferredItem<Item> SPINAL_INTERFACE = ITEMS.register("spinal_interface", () -> new ImplantItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), Implants.Implant.SPINAL_INTERFACE));
    public static final DeferredItem<Item> NEURAL_SHUNT = ITEMS.register("neural_shunt", () -> new ImplantItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), Implants.Implant.NEURAL_SHUNT));
    public static final DeferredItem<Item> MYOMER_FIBERS = ITEMS.register("myomer_fibers", () -> new ImplantItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), Implants.Implant.MYOMER_FIBERS));
    public static final DeferredItem<Item> REALIZER_GRIP = ITEMS.register("realizer_grip", () -> new ImplantItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), Implants.Implant.REALIZER_GRIP));
    public static final DeferredItem<Item> KINETIC_LEGS = ITEMS.register("kinetic_legs", () -> new ImplantItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), Implants.Implant.KINETIC_LEGS));
    public static final DeferredItem<Item> SUBDERMAL_WEAVE = ITEMS.register("subdermal_weave", () -> new ImplantItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), Implants.Implant.SUBDERMAL_WEAVE));
    /** The Monocrystal cyberware (docs/34): the Monocrystal tier, the special ones, the refined originals; made in the Zero-G Foundry. */
    public static final java.util.Map<Implants.Implant, DeferredItem<Item>> MONO_IMPLANTS = monoImplants();

    static java.util.Map<Implants.Implant, DeferredItem<Item>> monoImplants() {
        java.util.Map<Implants.Implant, DeferredItem<Item>> out = new java.util.EnumMap<>(Implants.Implant.class);
        for (Implants.Implant i : Implants.Implant.foundry()) {
            Rarity rarity = i.tier == Implants.Tier.REFINED ? Rarity.RARE : Rarity.EPIC;
            out.put(i, ITEMS.register(i.id(), () -> new ImplantItem(new Item.Properties().stacksTo(1).rarity(rarity), i)));
        }
        return out;
    }
    // === ORBIT (docs/31): the asteroid field, its ores, the launch pad, shuttles and their fuel ===
    public static final Supplier<com.mojang.serialization.MapCodec<AsteroidFieldGenerator>> ASTEROID_FIELD = CHUNK_GENERATORS.register("asteroid_field", () -> AsteroidFieldGenerator.CODEC);
    public static final DeferredBlock<Block> ASTEROID_ROCK = BLOCKS.register("asteroid_rock", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_GRAY).strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.TUFF)));
    public static final DeferredBlock<Block> DENSE_ASTEROID_ROCK = BLOCKS.register("dense_asteroid_rock", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(net.minecraft.world.level.material.MapColor.METAL).strength(4.0F, 9.0F).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK)));
    public static final DeferredBlock<Block> REALIZITE_ORE = BLOCKS.register("exospheric_realizite_ore", () -> new net.minecraft.world.level.block.DropExperienceBlock(
            net.minecraft.util.valueproviders.UniformInt.of(3, 7), BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.METAL)
            .strength(6.0F, 12.0F).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK).lightLevel(st -> 6)));
    public static final DeferredBlock<Block> MONOCRYSTAL = BLOCKS.register("zero_g_monocrystal", () -> new MonocrystalClusterBlock(BlockBehaviour.Properties.of()
            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_BLUE).strength(1.5F).noOcclusion().sound(SoundType.AMETHYST_CLUSTER)
            .lightLevel(st -> 7).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final DeferredBlock<Block> LAUNCH_PAD = BLOCKS.register("launch_pad", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_GRAY).strength(5.0F, 12.0F).requiresCorrectToolForDrops().sound(SoundType.METAL)));
    public static final DeferredBlock<Block> LAUNCH_CONTROL = machine("launch_control", LaunchControlBlockEntity::new, true, Block.box(0, 0, 0, 16, 16, 16), 6, SoundType.METAL, false);
    public static final DeferredBlock<Block> REIRYOKU_CONDENSER = machine("reiryoku_condenser", ReiryokuCondenserBlockEntity::new, true, Block.box(0, 0, 0, 16, 16, 16), 9, SoundType.METAL, false);
    public static final DeferredItem<Item> ASTEROID_ROCK_ITEM = ITEMS.register("asteroid_rock", () -> new BlockItem(ASTEROID_ROCK.get(), new Item.Properties()));
    public static final DeferredItem<Item> DENSE_ASTEROID_ROCK_ITEM = ITEMS.register("dense_asteroid_rock", () -> new BlockItem(DENSE_ASTEROID_ROCK.get(), new Item.Properties()));
    public static final DeferredItem<Item> REALIZITE_ORE_ITEM = ITEMS.register("exospheric_realizite_ore", () -> new BlockItem(REALIZITE_ORE.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<Item> MONOCRYSTAL_ITEM = ITEMS.register("zero_g_monocrystal", () -> new BlockItem(MONOCRYSTAL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<Item> LAUNCH_PAD_ITEM = ITEMS.register("launch_pad", () -> new BlockItem(LAUNCH_PAD.get(), new Item.Properties()));
    public static final DeferredItem<Item> LAUNCH_CONTROL_ITEM = ITEMS.register("launch_control", () -> new BlockItem(LAUNCH_CONTROL.get(), new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<Item> REIRYOKU_CONDENSER_ITEM = ITEMS.register("reiryoku_condenser", () -> new BlockItem(REIRYOKU_CONDENSER.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<LaunchControlBlockEntity>> LAUNCH_CONTROL_BE = BLOCK_ENTITY_TYPES.register("launch_control_be",
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(LaunchControlBlockEntity::new, LAUNCH_CONTROL.get()).build(null));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<ReiryokuCondenserBlockEntity>> CONDENSER_BE = BLOCK_ENTITY_TYPES.register("reiryoku_condenser_be",
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(ReiryokuCondenserBlockEntity::new, REIRYOKU_CONDENSER.get()).build(null));
    public static final DeferredItem<Item> RAW_REALIZITE = ITEMS.register("raw_realizite", () -> new InfoItem(new Item.Properties().rarity(Rarity.RARE),
            "Mined from the cores of dense metallic asteroids in orbit.", "Refine it in a blast furnace."));
    public static final DeferredItem<Item> REALIZITE_INGOT = ITEMS.register("realizite_ingot", () -> new InfoItem(new Item.Properties().rarity(Rarity.RARE),
            "With steel and a Realizer Circuit: Adeptus-Grade Alloy."));
    public static final DeferredItem<Item> ADEPTUS_ALLOY = ITEMS.register("adeptus_grade_alloy", () -> new InfoItem(new Item.Properties().rarity(Rarity.EPIC),
            "DEM's top-grade alloy: for pushing CR-Units past their", "limits and the highest-tier chassis (part 3 of orbit)."));
    public static final DeferredItem<Item> MONOCRYSTAL_SHARD = ITEMS.register("monocrystal_shard", () -> new InfoItem(new Item.Properties().rarity(Rarity.RARE),
            "Grown in vacuum, without gravity's distortion.", "For the finest DEM Neural Cyberware (part 3 of orbit)."));
    public static final DeferredItem<Item> EMPTY_REIRYOKU_CELL = ITEMS.register("empty_reiryoku_cell", () -> new InfoItem(new Item.Properties().stacksTo(16),
            "Fill it in a Reiryoku Condenser."));
    public static final DeferredItem<Item> CONDENSED_REIRYOKU_CELL = ITEMS.register("condensed_reiryoku_cell", () -> new InfoItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON),
            "Shuttle fuel: breaking orbit burns these.", "Load them into a Launch Control console."));
    public static final DeferredItem<Item> SHUTTLE_HULL_PLATING = ITEMS.register("shuttle_hull_plating", () -> new InfoItem(new Item.Properties(), "Shuttle part (Launch Control)."));
    public static final DeferredItem<Item> HEAT_SHIELD_TILE = ITEMS.register("heat_shield_tile", () -> new InfoItem(new Item.Properties(), "Shuttle part (Launch Control): it takes re-entry's heat."));
    public static final DeferredItem<Item> SHUTTLE_ENERGY_CORE = ITEMS.register("shuttle_energy_core", () -> new InfoItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE),
            "Shuttle part (Launch Control): one for each shuttle."));
    // === LIVING IN ORBIT (docs/32): the Atmosphere Generator, and what derelicts give ===
    public static final DeferredBlock<Block> ATMOSPHERE_GENERATOR = machine("atmosphere_generator", AtmosphereBlockEntity::new, true, Block.box(0, 0, 0, 16, 16, 16), 7, SoundType.METAL, false);
    public static final DeferredItem<Item> ATMOSPHERE_GENERATOR_ITEM = ITEMS.register("atmosphere_generator", () -> new BlockItem(ATMOSPHERE_GENERATOR.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<AtmosphereBlockEntity>> ATMOSPHERE_BE = BLOCK_ENTITY_TYPES.register("atmosphere_generator_be",
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(AtmosphereBlockEntity::new, ATMOSPHERE_GENERATOR.get()).build(null));
    public static final DeferredItem<Item> DEM_DATA_CORE = ITEMS.register("dem_data_core", () -> new InfoItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE),
            "Pulled from a derelict's DEM core in orbit.", "DEM's orbital records: the Zero-G Foundry builds a", "custom CR-Unit's Realizer Core around one,",
            "and an Uplink Dish decrypts one into a blueprint."));
    // === THE CUSTOM CR-UNIT (docs/33): the Zero-G Foundry, its parts, the four pieces ===
    public static final DeferredBlock<Block> ZERO_G_FOUNDRY = machine("zero_g_foundry", FoundryBlockEntity::new, true, Block.box(0, 0, 0, 16, 16, 16), 10, SoundType.NETHERITE_BLOCK, false);
    public static final DeferredItem<Item> ZERO_G_FOUNDRY_ITEM = ITEMS.register("zero_g_foundry", () -> new BlockItem(ZERO_G_FOUNDRY.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<FoundryBlockEntity>> FOUNDRY_BE = BLOCK_ENTITY_TYPES.register("zero_g_foundry_be",
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(FoundryBlockEntity::new, ZERO_G_FOUNDRY.get()).build(null));
    public static final java.util.Map<CustomSuit.Part, DeferredItem<Item>> FOUNDRY_PARTS = foundryParts();
    // === THE EARTH–ORBIT UPLINK (docs/35): the Uplink Dish on Earth, the Uplink Array in orbit ===
    public static final DeferredBlock<Block> UPLINK_DISH = machine("uplink_dish", UplinkDishBlockEntity::new, true, Block.box(0, 0, 0, 16, 16, 16), 7, SoundType.METAL, true);
    public static final DeferredItem<Item> UPLINK_DISH_ITEM = ITEMS.register("uplink_dish", () -> new BlockItem(UPLINK_DISH.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<UplinkDishBlockEntity>> UPLINK_DISH_BE = BLOCK_ENTITY_TYPES.register("uplink_dish_be",
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(UplinkDishBlockEntity::new, UPLINK_DISH.get()).build(null));
    public static final DeferredBlock<Block> UPLINK_ARRAY = machine("uplink_array", UplinkArrayBlockEntity::new, false, Block.box(0, 0, 0, 16, 10, 16), 5, SoundType.METAL, true);
    public static final DeferredItem<Item> UPLINK_ARRAY_ITEM = ITEMS.register("uplink_array", () -> new BlockItem(UPLINK_ARRAY.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<UplinkArrayBlockEntity>> UPLINK_ARRAY_BE = BLOCK_ENTITY_TYPES.register("uplink_array_be",
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(UplinkArrayBlockEntity::new, UPLINK_ARRAY.get()).build(null));
    // === THE MOON (docs/36): its land, the Ratatoskr Beacon, the Adeptus Lunar Booster ===
    public static final Supplier<com.mojang.serialization.MapCodec<LunarSurfaceGenerator>> LUNAR_SURFACE = CHUNK_GENERATORS.register("lunar_surface", () -> LunarSurfaceGenerator.CODEC);
    public static final DeferredBlock<Block> LUNAR_REGOLITH = BLOCKS.register("lunar_regolith", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_GRAY).strength(0.6F).sound(SoundType.SAND)));
    public static final DeferredBlock<Block> LUNAR_MARE = BLOCKS.register("lunar_mare_regolith", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_GRAY).strength(0.6F).sound(SoundType.SAND)));
    public static final DeferredBlock<Block> LUNAR_ROCK = BLOCKS.register("lunar_rock", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(net.minecraft.world.level.material.MapColor.STONE).strength(1.6F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.TUFF)));
    public static final DeferredItem<Item> LUNAR_REGOLITH_ITEM = ITEMS.register("lunar_regolith", () -> new BlockItem(LUNAR_REGOLITH.get(), new Item.Properties()));
    public static final DeferredItem<Item> LUNAR_MARE_ITEM = ITEMS.register("lunar_mare_regolith", () -> new BlockItem(LUNAR_MARE.get(), new Item.Properties()));
    public static final DeferredItem<Item> LUNAR_ROCK_ITEM = ITEMS.register("lunar_rock", () -> new BlockItem(LUNAR_ROCK.get(), new Item.Properties()));
    public static final DeferredBlock<Block> RATATOSKR_BEACON = machine("ratatoskr_beacon", RatatoskrBeaconBlockEntity::new, false, Block.box(3, 0, 3, 13, 16, 13), 12, SoundType.METAL, true);
    public static final DeferredItem<Item> RATATOSKR_BEACON_ITEM = ITEMS.register("ratatoskr_beacon", () -> new BlockItem(RATATOSKR_BEACON.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<RatatoskrBeaconBlockEntity>> RATATOSKR_BEACON_BE = BLOCK_ENTITY_TYPES.register("ratatoskr_beacon_be",
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(RatatoskrBeaconBlockEntity::new, RATATOSKR_BEACON.get()).build(null));
    public static final DeferredItem<Item> LUNAR_BOOSTER = ITEMS.register("adeptus_lunar_booster", () -> new InfoItem(new Item.Properties().rarity(Rarity.EPIC).stacksTo(1),
            "Use it on a shuttle to install it: the shuttle can then", "climb out of orbit for the Moon.",
            "Used up on the way, unless your Ratatoskr Beacon", "on the Moon guides the shuttle there."));
    /** The Ratatoskr Manual, the in-game guide (docs/39). */
    public static final DeferredItem<Item> RATATOSKR_MANUAL = ITEMS.register("ratatoskr_manual", () -> new ManualItem(new Item.Properties().stacksTo(1)));
    /** Isaac Westcott's fall (docs/37): the crystal, the two gifts it crafts into, and his Beelzebub (his alone). */
    public static final DeferredItem<Item> SOVEREIGN_CRYSTAL = ITEMS.register("sovereign_crystal", () -> new SovereignItem(new Item.Properties().rarity(Rarity.EPIC).stacksTo(16).fireResistant(), null));
    public static final DeferredItem<Item> ZERO_STRAIN_CORE = ITEMS.register("zero_strain_adeptus_core", () -> new SovereignItem(new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant(), Westcott.Gift.ZERO_STRAIN));
    public static final DeferredItem<Item> SEPHIRA_CATALYST = ITEMS.register("omnipotent_sephira_catalyst", () -> new SovereignItem(new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant(), Westcott.Gift.CATALYST));
    public static final DeferredItem<Item> BEELZEBUB = ITEMS.register("westcott_beelzebub", () -> new InfoItem(new Item.Properties().rarity(Rarity.EPIC).stacksTo(1),
            "Beelzebub, the Demon King of Omniscience,", "in Isaac Westcott's hand. It answers only to him."));
    public static final DeferredItem<ArmorItem> CUSTOM_HELMET = ITEMS.register("custom_cr_unit_helmet", () -> new CustomCrUnitItem(CR_UNIT_MK3_MATERIAL, ArmorItem.Type.HELMET, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<ArmorItem> CUSTOM_SUIT = ITEMS.register("custom_cr_unit_chestplate", () -> new CustomCrUnitItem(CR_UNIT_MK3_MATERIAL, ArmorItem.Type.CHESTPLATE, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<ArmorItem> CUSTOM_LEGS = ITEMS.register("custom_cr_unit_leggings", () -> new CustomCrUnitItem(CR_UNIT_MK3_MATERIAL, ArmorItem.Type.LEGGINGS, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<ArmorItem> CUSTOM_BOOTS = ITEMS.register("custom_cr_unit_boots", () -> new CustomCrUnitItem(CR_UNIT_MK3_MATERIAL, ArmorItem.Type.BOOTS, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    /** The Foundry's parts, as items (what each is for in its tooltip). */
    static java.util.Map<CustomSuit.Part, DeferredItem<Item>> foundryParts() {
        java.util.Map<CustomSuit.Part, DeferredItem<Item>> out = new java.util.EnumMap<>(CustomSuit.Part.class);
        for (CustomSuit.Part p : CustomSuit.Part.values()) {
            String[] lines = switch (p) {
                case LIGHT_FRAME, BALANCED_FRAME, HEAVY_FRAME -> new String[]{"Frame plating for a custom CR-Unit piece (Zero-G Foundry)."};
                case STANDARD_REACTOR, OVERCHARGED_REACTOR, MONOCRYSTAL_REACTOR -> new String[]{"A custom Wiring Suit's reactor (Zero-G Foundry)."};
                case VECTOR_THRUSTERS, BURST_THRUSTERS, CRUISE_THRUSTERS -> new String[]{"Custom Thruster Boots' thrusters (Zero-G Foundry)."};
                default -> new String[]{"A custom Wiring Suit's Realizer Core (Zero-G Foundry):",
                        "its power: " + CustomSuit.Core.values()[p.ordinal() - CustomSuit.Part.LANCE_CORE.ordinal()].power + "."};
            };
            boolean core = p.ordinal() >= CustomSuit.Part.LANCE_CORE.ordinal();
            out.put(p, ITEMS.register(p.id, () -> new InfoItem(new Item.Properties().stacksTo(core ? 1 : 64).rarity(core ? Rarity.EPIC : Rarity.RARE), lines)));
        }
        return out;
    }
    public static final Supplier<EntityType<ShuttleEntity>> RATATOSKR_POD = ENTITY_TYPES.register("ratatoskr_pod", () -> EntityType.Builder.<ShuttleEntity>of(ShuttleEntity::new, MobCategory.MISC)
            .sized(2.2F, 2.2F).passengerAttachments(new net.minecraft.world.phys.Vec3(0, 0.55, 0.1)).clientTrackingRange(10).build("ratatoskr_pod"));
    public static final Supplier<EntityType<ShuttleEntity>> DROP_CRUISER = ENTITY_TYPES.register("dem_drop_cruiser", () -> EntityType.Builder.<ShuttleEntity>of(ShuttleEntity::new, MobCategory.MISC)
            .sized(3.6F, 2.8F).passengerAttachments(new net.minecraft.world.phys.Vec3(0, 0.8, -0.9), new net.minecraft.world.phys.Vec3(-0.8, 0.8, 0.6), new net.minecraft.world.phys.Vec3(0.8, 0.8, 0.6))
            .clientTrackingRange(10).build("dem_drop_cruiser"));
    public static final Supplier<EntityType<DemDropPodEntity>> DEM_DROP_POD = ENTITY_TYPES.register("dem_drop_pod", () -> EntityType.Builder.<DemDropPodEntity>of(DemDropPodEntity::new, MobCategory.MISC).sized(1.4F, 2.6F).clientTrackingRange(10).build("dem_drop_pod"));

    /** World generation: geyser clusters deep underground (placed by data/datealive/neoforge/biome_modifier/geysers.json). */
    public static final Supplier<net.minecraft.world.level.levelgen.feature.Feature<net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration>> GEYSER_FEATURE =
            FEATURES.register("geysers", () -> new GeyserFeature(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));

    /** A power block with a block entity: metal, a pickaxe to break it, lit (to {@code light}) while it works. */
    static DeferredBlock<Block> machine(String id, java.util.function.BiFunction<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, net.minecraft.world.level.block.entity.BlockEntity> factory,
                                        boolean faces, net.minecraft.world.phys.shapes.VoxelShape shape, int light, SoundType sound, boolean seeThrough) {
        return BLOCKS.register(id, () -> {
            BlockBehaviour.Properties p = BlockBehaviour.Properties.of().strength(4.0f, 6.0f).requiresCorrectToolForDrops().sound(sound)
                    .lightLevel(state -> state.getValue(PowerMachineBlock.ACTIVE) ? light : 0);
            return new PowerMachineBlock(seeThrough ? p.noOcclusion() : p, factory, faces, shape);
        });
    }

    /** A multiblock's part (a casing, a cell, a coil): no block entity of its own. */
    static DeferredBlock<Block> part(String id, float strength, SoundType sound, int light) {
        return BLOCKS.register(id, () -> new Block(BlockBehaviour.Properties.of().strength(strength, 6.0f).requiresCorrectToolForDrops().sound(sound).lightLevel(state -> light)));
    }

    /** A cable or pipe. */
    static DeferredBlock<Block> line(String id, Power.Line kind, SoundType sound, int light) {
        return BLOCKS.register(id, () -> new CableBlock(BlockBehaviour.Properties.of().strength(0.8f, 3.0f).sound(sound).noOcclusion().lightLevel(state -> light), kind));
    }

    static DeferredItem<Item> blockItem(String id, DeferredBlock<Block> block) {
        return ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    static DeferredItem<Item> canister(String id, CanisterItem.Content content) {
        return ITEMS.register(id, () -> new CanisterItem(new Item.Properties().stacksTo(16), content));
    }

    // === MENUS ===
    public static final Supplier<net.minecraft.world.inventory.MenuType<AstFabricatorMenu>> AST_FABRICATOR_MENU = MENU_TYPES.register("ast_fabricator_menu", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create((windowId, inv, data) -> new AstFabricatorMenu(windowId, inv, (AstFabricatorBlockEntity) inv.player.level().getBlockEntity(data.readBlockPos()))));
    public static final Supplier<net.minecraft.world.inventory.MenuType<GiftMenu>> GIFT_MENU = MENU_TYPES.register("gift_menu", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(GiftMenu::new));
    public static final Supplier<net.minecraft.world.inventory.MenuType<SteelFurnaceMenu>> STEEL_FURNACE_MENU = MENU_TYPES.register("steel_blast_furnace_menu", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create((windowId, inv, data) -> new SteelFurnaceMenu(windowId, inv, (SteelFurnaceBlockEntity) inv.player.level().getBlockEntity(data.readBlockPos()))));
    public static final Supplier<net.minecraft.world.inventory.MenuType<CoalGeneratorMenu>> COAL_GENERATOR_MENU = MENU_TYPES.register("coal_generator_menu", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create((windowId, inv, data) -> new CoalGeneratorMenu(windowId, inv, (CoalGeneratorBlockEntity) inv.player.level().getBlockEntity(data.readBlockPos()))));
    public static final Supplier<net.minecraft.world.inventory.MenuType<WizardLoadoutMenu>> WIZARD_LOADOUT_MENU = MENU_TYPES.register("wizard_loadout_menu", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create((windowId, inv, data) -> new WizardLoadoutMenu(windowId, inv)));
    public static final Supplier<net.minecraft.world.inventory.MenuType<ReiryokuExtractorMenu>> REIRYOKU_EXTRACTOR_MENU = MENU_TYPES.register("fissure_extractor_menu", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create((windowId, inv, data) -> new ReiryokuExtractorMenu(windowId, inv, (ReiryokuExtractorBlockEntity) inv.player.level().getBlockEntity(data.readBlockPos()))));
    public static final Supplier<net.minecraft.world.inventory.MenuType<FormulaLabMenu>> FORMULA_LAB_MENU = MENU_TYPES.register("formula_lab_menu", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create((windowId, inv, data) -> new FormulaLabMenu(windowId, inv, data)));
    public static final Supplier<net.minecraft.world.inventory.MenuType<RestorerMenu>> RESTORER_MENU = MENU_TYPES.register("blueprint_restorer_menu", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create((windowId, inv, data) -> new RestorerMenu(windowId, inv, (RestorerBlockEntity) inv.player.level().getBlockEntity(data.readBlockPos()))));
    public static final Supplier<net.minecraft.world.inventory.MenuType<WorkshopMenu>> WORKSHOP_MENU = MENU_TYPES.register("workshop_menu", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create((windowId, inv, data) -> new WorkshopMenu(windowId, inv, (WorkshopControllerBlockEntity) inv.player.level().getBlockEntity(data.readBlockPos()))));
    /** Every power block's window (PowerMenu: its slots, numbers and buttons come from the block entity). */
    public static final Supplier<net.minecraft.world.inventory.MenuType<PowerMenu>> POWER_MENU = MENU_TYPES.register("power_menu", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(PowerMenu::client));
    public static final Supplier<net.minecraft.world.inventory.MenuType<FoundryMenu>> FOUNDRY_MENU = MENU_TYPES.register("foundry_menu", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(FoundryMenu::client));
    public static final Supplier<net.minecraft.world.inventory.MenuType<UplinkMenu>> UPLINK_MENU = MENU_TYPES.register("uplink_menu", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(UplinkMenu::client));

    // Formula research: the chests that hold Blank Formulas and blueprints, and the switch on the old Spirit Formula recipe
    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MODID);
    public static final Supplier<com.mojang.serialization.MapCodec<ResearchLootModifier>> RESEARCH_LOOT = LOOT_MODIFIERS.register("research_loot", () -> ResearchLootModifier.CODEC);
    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.conditions.ICondition>> CONDITION_CODECS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, MODID);
    public static final Supplier<com.mojang.serialization.MapCodec<ConfigCondition>> CONFIG_CONDITION = CONDITION_CODECS.register("config", () -> ConfigCondition.CODEC);

    // === PLAYER ATTACHMENTS (DATA) ===
    public static final Supplier<AttachmentType<Integer>> REIRYOKU = ATTACHMENT_TYPES.register("reiryoku", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().sync(ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<String>> SPIRIT_TYPE = ATTACHMENT_TYPES.register("spirit_type", () -> AttachmentType.builder(() -> "none").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    public static final Supplier<AttachmentType<Boolean>> IS_INVERSE = ATTACHMENT_TYPES.register("is_inverse", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().sync(ByteBufCodecs.BOOL).build());
    public static final Supplier<AttachmentType<Boolean>> IS_TRANSFORMED = ATTACHMENT_TYPES.register("is_transformed", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().sync(ByteBufCodecs.BOOL).build());
    public static final Supplier<AttachmentType<String>> ABILITY_SLOT_1 = ATTACHMENT_TYPES.register("ability_slot_1", () -> AttachmentType.builder(() -> "none").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    public static final Supplier<AttachmentType<String>> ABILITY_SLOT_2 = ATTACHMENT_TYPES.register("ability_slot_2", () -> AttachmentType.builder(() -> "none").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    public static final Supplier<AttachmentType<String>> SEALED_SPIRITS = ATTACHMENT_TYPES.register("sealed_spirits", () -> AttachmentType.builder(() -> "").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    public static final Supplier<AttachmentType<Integer>> ABILITY_POWER_MULTIPLIER = ATTACHMENT_TYPES.register("ability_power_multiplier", () -> AttachmentType.builder(() -> 4).serialize(Codec.INT).copyOnDeath().sync(ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<String>> FAVORITE_ITEM = ATTACHMENT_TYPES.register("favorite_item", () -> AttachmentType.builder(() -> "none").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    public static final Supplier<AttachmentType<Long>> LAST_DATE_TIME = ATTACHMENT_TYPES.register("last_date_time", () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG).copyOnDeath().sync(ByteBufCodecs.VAR_LONG).build());
    public static final Supplier<AttachmentType<String>> ACTIVE_SONG = ATTACHMENT_TYPES.register("active_song", () -> AttachmentType.builder(() -> "none").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    public static final Supplier<AttachmentType<Boolean>> RASIEL_DODGE_ACTIVE = ATTACHMENT_TYPES.register("rasiel_dodge_active", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().sync(ByteBufCodecs.BOOL).build());
    public static final Supplier<AttachmentType<String>> MORPH_IDENTITY = ATTACHMENT_TYPES.register("morph_identity", () -> AttachmentType.builder(() -> "none").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    public static final Supplier<AttachmentType<String>> HANIEL_MIMIC_TARGET = ATTACHMENT_TYPES.register("haniel_mimic_target", () -> AttachmentType.builder(() -> "none").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    /** When Megiddo was last cast (game time): Camael's halberd shows its cannon form for a moment after (CamaelCannon). */
    public static final Supplier<AttachmentType<Long>> MEGIDDO_AT = ATTACHMENT_TYPES.register("megiddo_at", () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG).sync(ByteBufCodecs.VAR_LONG).build());
    /** Whether Metatron's (and Satan's) cannons shoot by themselves ("Cannon Auto-Fire"). */
    public static final Supplier<AttachmentType<Boolean>> CANNON_AUTO_FIRE = ATTACHMENT_TYPES.register("cannon_auto_fire", () -> AttachmentType.builder(() -> true).serialize(Codec.BOOL).copyOnDeath().sync(ByteBufCodecs.BOOL).build());
    /** Which astral dress design the player picked for each spirit ("sandalphon:1,zafkiel:0", AstralDresses). Known to their game for the picker. */
    public static final Supplier<AttachmentType<String>> DRESS_STYLES = ATTACHMENT_TYPES.register("dress_styles", () -> AttachmentType.builder(() -> "").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    // spirit progression (SpiritProgress): each power's tree (SpiritTree.formatAll), Spiritual Instability (tenths of a percent; gone
    // after dying), the astral dress's integrity (-1: full) and how long it still has to mend (ticks; 0: not torn)
    public static final Supplier<AttachmentType<String>> SPIRIT_TREES = ATTACHMENT_TYPES.register("spirit_trees", () -> AttachmentType.builder(() -> "").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    public static final Supplier<AttachmentType<Integer>> INSTABILITY = ATTACHMENT_TYPES.register("instability", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<Integer>> DRESS_INTEGRITY = ATTACHMENT_TYPES.register("dress_integrity", () -> AttachmentType.builder(() -> -1).serialize(Codec.INT).copyOnDeath().sync(ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<Integer>> DRESS_REPAIR = ATTACHMENT_TYPES.register("dress_repair", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().sync(ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<Boolean>> HANIEL_DODGE_ACTIVE = ATTACHMENT_TYPES.register("haniel_dodge_active", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().sync(ByteBufCodecs.BOOL).build());
    public static final Supplier<AttachmentType<Integer>> ZAFKIEL_TIME = ATTACHMENT_TYPES.register("zafkiel_time", () -> AttachmentType.builder(() -> 12000).serialize(Codec.INT).copyOnDeath().sync(ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<Boolean>> DEVOURING_TIME_ACTIVE = ATTACHMENT_TYPES.register("devouring_time_active", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().sync(ByteBufCodecs.BOOL).build());
    public static final Supplier<AttachmentType<Integer>> DODGE_COOLDOWN = ATTACHMENT_TYPES.register("dodge_cooldown", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().sync(ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<int[]>> ZAFKIEL_RECALL_DATA = ATTACHMENT_TYPES.register("zafkiel_recall_data", () -> AttachmentType.builder(() -> new int[]{0, -999, 0, 0}).serialize(Codec.INT_STREAM.xmap(java.util.stream.IntStream::toArray, java.util.Arrays::stream)).copyOnDeath().build());
    // Wizards (WizardProgress, WizardSuit): whether she is one and her tree (both kept through death); her CR-Unit's heat (hundredths
    // of a point), whether it's locked out, ticks its modules are off (venting, recalibrating), her Territory (tenths; -1: full)
    // and when her Overdrive ends (game time; 0: none). Known to her game for the HUD and the screens.
    public static final Supplier<AttachmentType<Boolean>> WIZARD = ATTACHMENT_TYPES.register("wizard", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().sync(ByteBufCodecs.BOOL).build());
    public static final Supplier<AttachmentType<String>> WIZARD_TREE = ATTACHMENT_TYPES.register("wizard_tree", () -> AttachmentType.builder(() -> "").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    public static final Supplier<AttachmentType<Integer>> SUIT_HEAT = ATTACHMENT_TYPES.register("suit_heat", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<Boolean>> SUIT_LOCKED = ATTACHMENT_TYPES.register("suit_locked", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).sync(ByteBufCodecs.BOOL).build());
    public static final Supplier<AttachmentType<Integer>> SUIT_OFFLINE = ATTACHMENT_TYPES.register("suit_offline", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<Integer>> TERRITORY = ATTACHMENT_TYPES.register("territory", () -> AttachmentType.builder(() -> -1).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());
    /** Air in orbit (ticks; 300 full), shown as the air bar (docs/32). */
    public static final Supplier<AttachmentType<Integer>> ORBIT_AIR = ATTACHMENT_TYPES.register("orbit_air", () -> AttachmentType.builder(() -> 300).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<Long>> OVERDRIVE = ATTACHMENT_TYPES.register("overdrive", () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG).sync(ByteBufCodecs.VAR_LONG).build());
    // DEM Neural Augmentation (docs/29): the implants (kept for good), Neural Strain (hundredths of a percent), the blackout's end, implants offline until
    public static final Supplier<AttachmentType<String>> IMPLANTS = ATTACHMENT_TYPES.register("implants", () -> AttachmentType.builder(() -> "").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    public static final Supplier<AttachmentType<Integer>> NEURAL_STRAIN = ATTACHMENT_TYPES.register("neural_strain", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().sync(ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<Long>> NEURAL_BLACKOUT = ATTACHMENT_TYPES.register("neural_blackout", () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG).sync(ByteBufCodecs.VAR_LONG).build());
    public static final Supplier<AttachmentType<Long>> IMPLANTS_OFF = ATTACHMENT_TYPES.register("implants_off", () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG).sync(ByteBufCodecs.VAR_LONG).build());
    /** The third Sub-Sephira slot the Omnipotent Sephira Catalyst opens, and the gifts bound to her (Westcott.Gift's bits): docs/37. */
    public static final Supplier<AttachmentType<String>> TERTIARY_SPIRIT_TYPE = ATTACHMENT_TYPES.register("tertiary_spirit_type", () -> AttachmentType.builder(() -> "none").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    /** Whether she's been given her first Ratatoskr Manual (docs/39): kept through death, never sent to anyone. */
    public static final Supplier<AttachmentType<Boolean>> MANUAL_GIVEN = ATTACHMENT_TYPES.register("manual_given", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());
    public static final Supplier<AttachmentType<Integer>> SOVEREIGN_GIFTS = ATTACHMENT_TYPES.register("sovereign_gifts", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().sync(ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<String>> SECONDARY_SPIRIT_TYPE = ATTACHMENT_TYPES.register("secondary_spirit_type", () -> AttachmentType.builder(() -> "none").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    /** Each player's gender ("male", "female", "other"; "": not chosen yet), body ("feminine", "masculine": Other's pick) and chest
     *  size (0 to 100) (docs/43; GenderService). Synced to everyone who sees them (their model), kept through death. */
    public static final Supplier<AttachmentType<String>> GENDER = ATTACHMENT_TYPES.register("gender", () -> AttachmentType.builder(() -> "").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    public static final Supplier<AttachmentType<String>> BODY = ATTACHMENT_TYPES.register("body", () -> AttachmentType.builder(() -> "").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    public static final Supplier<AttachmentType<Integer>> CHEST = ATTACHMENT_TYPES.register("chest", () -> AttachmentType.builder(() -> PlayerGender.SIZE_DEFAULT).serialize(Codec.INT).copyOnDeath().sync(ByteBufCodecs.INT).build());
    /** The other seven body sliders (docs/44): "30,50,50,35,50,50,50" (separation, height, depth, rotation, bounce, floppiness,
     *  firmness); "" until she moves one (the defaults). Saved, kept through death, sent to everyone (they see her shape). */
    public static final Supplier<AttachmentType<String>> SHAPE = ATTACHMENT_TYPES.register("shape", () -> AttachmentType.builder(() -> "").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());
    /** Inverting by choice (docs/42; QliphaService): how long it lasts (0: she isn't inverted) and how much is left (ticks), synced for
     *  the quick wheel and the HUD; not kept through death (dying ends it). And when her crystal can invert again (game time). */
    public static final Supplier<AttachmentType<Integer>> QLIPHA_TOTAL = ATTACHMENT_TYPES.register("qlipha_total", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<Integer>> QLIPHA_LEFT = ATTACHMENT_TYPES.register("qlipha_left", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<Long>> QLIPHA_AGAIN = ATTACHMENT_TYPES.register("qlipha_again", () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG).copyOnDeath().sync(ByteBufCodecs.VAR_LONG).build());
    /** A player's prototype research (Prototypes.Research as text): synced to her game so her Workshop window knows it. */
    public static final Supplier<AttachmentType<String>> PROTO_RESEARCH = ATTACHMENT_TYPES.register("prototype_research", () -> AttachmentType.builder(() -> "").serialize(Codec.STRING).copyOnDeath().sync(ByteBufCodecs.STRING_UTF8).build());


    // === CREATIVE TAB ===
    // FIX: the mod had no creative tab, so none of its items or blocks could be found in creative mode.
    // It sits below every item on purpose: Java refuses a reference to a static field that is declared further down,
    // even from inside a lambda.
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final Supplier<CreativeModeTab> DATE_A_LIVE_TAB = CREATIVE_TABS.register("datealive", () -> CreativeModeTab.builder()
            .title(net.minecraft.network.chat.Component.translatable("itemGroup.datealive"))
            .icon(() -> new ItemStack(CRYSTAL_SANDALPHON.get()))
            .displayItems((parameters, output) -> {
                for (var entry : ITEMS.getEntries()) {
                    Item item = entry.get();
                    // Astral Dresses and Spirit weapons are deleted from anyone who is not a transformed Spirit (see
                    // SpiritFormEvents.cleanInventory), so listing them would only hand out items that vanish next tick.
                    if (item instanceof AstralDressItem || item instanceof SpiritWeaponItem) continue;
                    if (item == BEELZEBUB.get()) continue;                    // Westcott's alone (docs/37)
                    if (item instanceof CustomCrUnitItem c) {                 // a custom piece with its design (and so its armour) set
                        output.accept(CustomCrUnitItem.make(c.piece(), CustomSuit.Design.DEFAULT));
                        continue;
                    }
                    if (item instanceof FabricatorBlueprintItem) {           // one of each family (a blank one does nothing)
                        for (FabricatorRecipes.Family f : FabricatorRecipes.Family.values()) output.accept(FabricatorBlueprintItem.of(f));
                        continue;
                    }
                    if (item instanceof DamagedBlueprintItem) {              // one of each family a wreck can hold, half damaged
                        for (String id : Salvage.LootRules.FAMILIES) {
                            FabricatorRecipes.Family f = FabricatorRecipes.Family.of(id);
                            if (f != null) output.accept(DamagedBlueprintItem.of(f, 50));
                        }
                        continue;
                    }
                    if (item instanceof PrototypeSchematicItem) {
                        for (Prototypes.Part part : Prototypes.techs()) output.accept(PrototypeSchematicItem.of(part));
                        continue;
                    }
                    if (item instanceof PrototypeWeaponItem) {               // the simplest design of each (the module item is listed here too)
                        for (Prototypes.Gear g : Prototypes.Gear.values()) output.accept(PrototypeWeaponItem.of(Prototypes.Design.basic(g)));
                        continue;
                    }
                    if (item instanceof PrototypeModuleItem) continue;
                    output.accept(item);
                }
            })
            .build());

    public DateALiveMod(IEventBus modEventBus, net.neoforged.fml.ModContainer modContainer) {
        // The settings, in three files. config/datealive-common.toml: the AI's (which one, its API key, its limits), never sent
        // anywhere. config/datealive-server.toml (a world's own serverconfig/datealive-server.toml overrides it): the game's,
        // sent to each player who joins, so their windows and tooltips show the server's numbers. config/datealive-client.toml:
        // each player's own view. Once, before they load: what was changed in the old one-file config is copied into the new ones.
        java.util.List<String> moved = ConfigSplit.migrate(net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get(), net.neoforged.fml.loading.FMLEnvironment.dist.isClient());
        if (!moved.isEmpty()) com.mojang.logging.LogUtils.getLogger().info("Date A Live: copied your settings from {} into {}", ConfigSplit.COMMON_FILE, String.join(" and ", moved));
        modContainer.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON, DateALiveConfig.SPEC);
        modContainer.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, DateALiveConfig.SERVER_SPEC);
        modContainer.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT, DateALiveConfig.CLIENT_SPEC);
        ITEMS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        BLOCKS.register(modEventBus);
        FEATURES.register(modEventBus);
        MENU_TYPES.register(modEventBus);
        ATTACHMENT_TYPES.register(modEventBus);
        MOB_EFFECTS.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        CHUNK_GENERATORS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        STRUCTURE_TYPES.register(modEventBus);
        STRUCTURE_PIECE_TYPES.register(modEventBus);
        LOOT_MODIFIERS.register(modEventBus);
        CONDITION_CODECS.register(modEventBus);

        modEventBus.addListener(CommonModEvents::onAttributeCreate);
        modEventBus.addListener(CommonModEvents::registerCapabilities);
        modEventBus.addListener(DifficultyService::onConfigReload);         // enemies follow the difficulty when the settings change (docs/40)
        Compat.detect();                                                     // other mods' bridges, only for mods that are installed (docs/40)
        modEventBus.addListener(ReiryokuPool::onAddPackFinders);             // with Tensura: its Magicule called Reiryoku (docs/41)

        // === FIXED: REGISTERING LIVE GAMEPLAY EVENTS EXACTLY WHERE THEY BELONG ===
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(DateALiveMod::onEntityTick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(DateALiveMod::onLivingDamage);

        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            modEventBus.addListener(ClientModEvents::onClientSetup);
            modEventBus.addListener(ClientModEvents::registerGuiOverlays);
            modEventBus.addListener(ClientModEvents::registerScreens);
            modEventBus.addListener(ClientModEvents::itemColours);             // the custom CR-Unit pieces' icons (docs/38: it was never hooked up)
            modEventBus.addListener(ManualClient::onRegisterReload);           // the manual read again when the resources change (docs/39)
            SettingsClient.registerConfigScreen(modContainer);                   // the Mods list's Config button, unless Configured brings its own (docs/40)
            // FIX: onRenderScreenOverlay existed but was never registered, so Camael still saw the fire overlay.
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(ClientModEvents::onRenderScreenOverlay);
        }
    }
    public static void onLivingDamage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.player.Player player) {
            boolean isCamael = "camael".equals(player.getData(DateALiveMod.SPIRIT_TYPE))
                    || player.getData(DateALiveMod.SEALED_SPIRITS).contains("camael");

            if (isCamael) {
                if (event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) {
                    if (!event.getSource().is(net.minecraft.world.damagesource.DamageTypes.LAVA)) {
                        event.setCanceled(true);
                    }
                }
            }
        }
    }
    public static void onEntityTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.player.Player player) {
            boolean isCamael = "camael".equals(player.getData(DateALiveMod.SPIRIT_TYPE))
                    || player.getData(DateALiveMod.SEALED_SPIRITS).contains("camael");

            if (isCamael && player.getRemainingFireTicks() > 0) {
                player.clearFire();
            }
        }
    }

    public static class ClientModEvents {
        @net.neoforged.bus.api.SubscribeEvent
        public static void onClientSetup(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ENERGY_SLASH.get(), EnergySlashRenderer::new);
            event.registerEntityRenderer(HALVANHELEV.get(), HalvanhelevRenderer::new);
            event.registerEntityRenderer(ANGEL.get(), AngelRenderer::new);
            event.registerEntityRenderer(ZADKIEL.get(), ZadkielRenderer::new);
            event.registerEntityRenderer(BANDERSNATCH.get(), BandersnatchRenderer::new);
            event.registerEntityRenderer(NIBELCOL.get(), NibelcolRenderer::new);
            event.registerEntityRenderer(ADEPTUS_WIZARD.get(), AdeptusRenderer::new);
            event.registerEntityRenderer(WESTCOTT.get(), WestcottRenderer::new);
            event.registerEntityRenderer(DEM_DROP_POD.get(), DemDropPodRenderer::new);
            event.registerBlockEntityRenderer(REIRYOKU_TURRET_BE.get(), ReiryokuTurretRenderer::new);
            event.registerBlockEntityRenderer(TERRITORY_SHIELD_BE.get(), ShieldDomeRenderer::new);
            event.registerEntityRenderer(AST_SOLDIER.get(), AstSoldierRenderer::new);
            event.registerEntityRenderer(SPIRIT_MOB.get(), SpiritRenderer::new);
            event.registerEntityRenderer(AST_LASER.get(), InvisibleRenderer::new);
            event.registerEntityRenderer(AST_MISSILE.get(), InvisibleRenderer::new);
            event.registerEntityRenderer(LEO_BULLET.get(), InvisibleRenderer::new);
        }

        @net.neoforged.bus.api.SubscribeEvent
        public static void registerGuiOverlays(net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) {
            // the strain vignette and blackout first, so the HUDs (the BLACKOUT row among them) stay readable over it
            event.registerAboveAll(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, "neural_hud"), NeuralHud::render);
            event.registerAboveAll(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, "reiryoku_hud"), ReiryokuHud::render);
            event.registerAboveAll(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, "wizard_hud"), WizardHud::render);
            event.registerAboveAll(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, "dem_threat_hud"), DemThreatHud::render);
            WizardHud.install();
        }
        @net.neoforged.bus.api.SubscribeEvent
        public static void onRenderScreenOverlay(net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent event) {
            if (event.getOverlayType() == net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent.OverlayType.FIRE) {
                net.minecraft.world.entity.player.Player player = net.minecraft.client.Minecraft.getInstance().player;
                if (player != null) {
                    boolean isCamael = "camael".equals(player.getData(DateALiveMod.SPIRIT_TYPE))
                            || player.getData(DateALiveMod.SEALED_SPIRITS).contains("camael");
                    if (isCamael) {
                        event.setCanceled(true); // Cancels the fire overlay from being drawn on screen
                    }
                }
            }
        }

        @net.neoforged.bus.api.SubscribeEvent
        public static void registerScreens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
            event.register(GIFT_MENU.get(), GiftScreen::new);
            event.register(AST_FABRICATOR_MENU.get(), AstFabricatorScreen::new);
            event.register(COAL_GENERATOR_MENU.get(), CoalGeneratorScreen::new);
            event.register(STEEL_FURNACE_MENU.get(), SteelFurnaceScreen::new);
            event.register(FORMULA_LAB_MENU.get(), FormulaLabScreen::new);
            event.register(WIZARD_LOADOUT_MENU.get(), WizardLoadoutScreen::new);
            event.register(REIRYOKU_EXTRACTOR_MENU.get(), ReiryokuExtractorScreen::new);
            event.register(RESTORER_MENU.get(), RestorerScreen::new);
            event.register(WORKSHOP_MENU.get(), WorkshopScreen::new);
            event.register(POWER_MENU.get(), PowerScreen::new);
            event.register(FOUNDRY_MENU.get(), FoundryScreen::new);
            event.register(UPLINK_MENU.get(), UplinkScreen::new);
        }

        /** A custom CR-Unit piece's icon in its colours: layer 0 main, 1 trim, 2 glow (docs/33). */
        @net.neoforged.bus.api.SubscribeEvent
        public static void itemColours(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) {
            event.register((stack, layer) -> layer < 0 || layer >= CustomSuit.Colour.values().length ? -1
                    : 0xFF000000 | CustomCrUnitItem.design(stack).look().rgb(CustomSuit.Colour.values()[layer]),
                    CUSTOM_HELMET.get(), CUSTOM_SUIT.get(), CUSTOM_LEGS.get(), CUSTOM_BOOTS.get());
        }
    }

    public static class CommonModEvents {
        @net.neoforged.bus.api.SubscribeEvent
        public static void onAttributeCreate(net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) {
            event.put(AST_SOLDIER.get(), AstSoldierEntity.createAttributes().build());
            event.put(SPIRIT_MOB.get(), SpiritEntity.createAttributes().build());
            event.put(ZADKIEL.get(), ZadkielEntity.createAttributes().build());
            event.put(BANDERSNATCH.get(), BandersnatchEntity.createAttributes().build());
            event.put(NIBELCOL.get(), NibelcolEntity.createAttributes().build());
            event.put(ADEPTUS_WIZARD.get(), AdeptusWizardEntity.createAttributes().build());
            event.put(WESTCOTT.get(), WestcottEntity.createAttributes().build());
            event.put(RATATOSKR_POD.get(), ShuttleEntity.createAttributes().build());
            event.put(DROP_CRUISER.get(), ShuttleEntity.createAttributes().build());
        }

        @net.neoforged.bus.api.SubscribeEvent
        public static void registerCapabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
            event.registerBlockEntity(
                    net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                    AST_FABRICATOR_BE.get(),
                    (be, side) -> be.energyStorage
            );

            event.registerBlockEntity(
                    net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                    COAL_GENERATOR_BE.get(),
                    (be, side) -> be.energyStorage
            );

            // hoppers and pipes can feed the steel furnace and take the steel out
            event.registerBlockEntity(
                    net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                    STEEL_FURNACE_BE.get(),
                    (be, side) -> be.automation
            );

            // the Formula Lab takes power through its console or any of its casings (while the lab is whole), and hoppers
            // can feed it Blank Formulas, blueprints and materials and take the finished formulas out
            event.registerBlockEntity(
                    net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                    FORMULA_LAB_BE.get(),
                    (be, side) -> be.energy
            );
            event.registerBlock(
                    net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                    (level, pos, state, be, side) -> FormulaLabConsoleBlockEntity.energyFor(level, pos),
                    FORMULA_LAB_CASING.get()
            );
            event.registerBlockEntity(
                    net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                    FORMULA_LAB_BE.get(),
                    (be, side) -> be.automation
            );

            // the Fissure Extractor takes power through itself or its casings; hoppers can feed it containers and take the full ones
            event.registerBlockEntity(
                    net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                    REIRYOKU_EXTRACTOR_BE.get(),
                    (be, side) -> be.energy
            );
            event.registerBlock(
                    net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                    (level, pos, state, be, side) -> ReiryokuExtractorBlockEntity.energyFor(level, pos),
                    EXTRACTOR_CASING.get()
            );
            event.registerBlockEntity(
                    net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                    REIRYOKU_EXTRACTOR_BE.get(),
                    (be, side) -> be.automation
            );

            // the Blueprint Restorer takes power and damaged blueprints, and gives restored ones; the Workshop takes power
            // through its controller
            event.registerBlockEntity(
                    net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                    RESTORER_BE.get(),
                    (be, side) -> be.energy
            );
            event.registerBlockEntity(
                    net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                    RESTORER_BE.get(),
                    (be, side) -> be.automation
            );
            event.registerBlockEntity(
                    net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                    WORKSHOP_BE.get(),
                    (be, side) -> be.energy
            );

            // the power blocks: power, water and slots (PowerCapabilities says which block offers what)
            PowerCapabilities.register(event);
        }
    }
}
