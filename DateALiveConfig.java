package datealive;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The mod's settings, in three files (each made the first time the game needs it):
 * <ul>
 *   <li>config/datealive-server.toml (SERVER_SPEC): the game itself, from the spirits' timers to the prototypes' numbers. NeoForge
 *   sends it to every player who joins, so their windows and tooltips work from the numbers the server uses. A world can have
 *   its own: saves/&lt;world&gt;/serverconfig/datealive-server.toml (on a server, world/serverconfig/) overrides the shared one.</li>
 *   <li>config/datealive-common.toml (SPEC): the AI's settings, API keys included, and the one switch the recipes read before a
 *   world has loaded. It stays on the machine that runs the world and is never sent to anyone, so an API key in it stays
 *   private. Nothing secret may ever go in the server file.</li>
 *   <li>config/datealive-client.toml (CLIENT_SPEC): what each player sees and feels in first person, their own choice.</li>
 * </ul>
 * Until a file has loaded (the server one, before a world is open), every getter gives the defaults. ConfigSplit copies the
 * settings someone had changed in the old one-file config into the new files, once.
 */
public final class DateALiveConfig {
    private DateALiveConfig() {}

    /** config/datealive-common.toml: the AI (with its keys; never sent anywhere) and the recipe switch. */
    public static final ModConfigSpec SPEC;
    /** config/datealive-server.toml (or the world's own): the game's settings, sent to players when they join. */
    public static final ModConfigSpec SERVER_SPEC;
    /** config/datealive-client.toml: each player's own view. */
    public static final ModConfigSpec CLIENT_SPEC;

    public static final ModConfigSpec.EnumValue<AiProvider> PROVIDER;
    public static final ModConfigSpec.BooleanValue FALLBACK_TO_SCRIPTED;

    public static final ModConfigSpec.ConfigValue<String> CLAUDE_KEY;
    public static final ModConfigSpec.ConfigValue<String> CLAUDE_MODEL;
    public static final ModConfigSpec.ConfigValue<String> CHATGPT_KEY;
    public static final ModConfigSpec.ConfigValue<String> CHATGPT_MODEL;
    public static final ModConfigSpec.ConfigValue<String> CHATGPT_URL;
    public static final ModConfigSpec.ConfigValue<String> CHATGPT_REASONING;
    public static final ModConfigSpec.ConfigValue<String> GEMINI_KEY;
    public static final ModConfigSpec.ConfigValue<String> GEMINI_MODEL;
    public static final ModConfigSpec.ConfigValue<String> OLLAMA_URL;
    public static final ModConfigSpec.ConfigValue<String> OLLAMA_MODEL;

    public static final ModConfigSpec.IntValue MAX_OUTPUT_TOKENS;
    public static final ModConfigSpec.IntValue TIMEOUT_SECONDS;
    public static final ModConfigSpec.IntValue MESSAGES_PER_TALK;
    public static final ModConfigSpec.IntValue MAX_MESSAGE_LENGTH;
    public static final ModConfigSpec.IntValue MAX_GAIN_PER_MESSAGE;
    public static final ModConfigSpec.IntValue MAX_LOSS_PER_MESSAGE;
    public static final ModConfigSpec.IntValue WALKOUT_PENALTY;
    public static final ModConfigSpec.IntValue MAX_GAIN_PER_TALK;

    public static final ModConfigSpec.BooleanValue AI_FOR_REACTIONS;
    public static final ModConfigSpec.IntValue TALK_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue GIFT_COOLDOWN_SECONDS;
    public static final ModConfigSpec.BooleanValue COMMENTS_ENABLED;
    public static final ModConfigSpec.IntValue COMMENT_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue QUIET_MINUTES;
    public static final ModConfigSpec.IntValue DATE_TIME_LIMIT_MINUTES;
    public static final ModConfigSpec.IntValue DATE_COOLDOWN_MINUTES;
    public static final ModConfigSpec.IntValue DATE_BONUS;
    public static final ModConfigSpec.IntValue DATE_MISS_PENALTY;
    public static final ModConfigSpec.IntValue SUMMON_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue DATE_EVENT_CHANCE;
    public static final ModConfigSpec.IntValue DATE_EVENT_BONUS;
    public static final ModConfigSpec.IntValue DATE_EVENT_PENALTY;
    public static final ModConfigSpec.BooleanValue AST_ENABLED;
    public static final ModConfigSpec.IntValue AST_RAID_THRESHOLD;
    public static final ModConfigSpec.IntValue AST_DECAY_PER_MINUTE;
    public static final ModConfigSpec.IntValue AST_RAID_COOLDOWN_MINUTES;
    public static final ModConfigSpec.IntValue AST_RAID_MINUTES;
    public static final ModConfigSpec.BooleanValue INVERSE_EVERYONE;
    public static final ModConfigSpec.IntValue INVERSE_BROKEN_SECONDS;
    public static final ModConfigSpec.IntValue INVERSE_GOOD_NEEDED;
    public static final ModConfigSpec.BooleanValue AST_CAPTURE;
    public static final ModConfigSpec.BooleanValue FRAXINUS_ENABLED;
    public static final ModConfigSpec.IntValue FRAXINUS_HINTS;
    public static final ModConfigSpec.IntValue FRAXINUS_WRONG;
    public static final ModConfigSpec.IntValue HOME_WORK_SECONDS;
    public static final ModConfigSpec.BooleanValue SANDALPHON_FIRST_PERSON;
    public static final ModConfigSpec.BooleanValue SANDALPHON_BREAK_TERRAIN;
    public static final ModConfigSpec.BooleanValue WEAPONS_HEAVY_ATTACKS;
    public static final ModConfigSpec.BooleanValue WEAPONS_SCREEN_SHAKE;
    public static final ModConfigSpec.BooleanValue WEAPONS_CAMERA_RECOIL;
    /** [body] (client): how players' bodies look to you (docs/43). */
    public static final ModConfigSpec.BooleanValue BODY_CHEST, BODY_SLIM_ARMS, BODY_BOUNCE, BODY_OVER_ARMOR;

    // [progression]: levels, the skill tree, the astral dress tiers, overdraw (the on/off switches are gamerules)
    public static final ModConfigSpec.BooleanValue OFF_MAXES_UPGRADES;
    public static final ModConfigSpec.IntValue MAX_LEVEL, XP_BASE, XP_PER_LEVEL, XP_PER_CAST, XP_PER_REIRYOKU, POINTS_PER_LEVEL, BONUS_POINT_EVERY,
            START_REIRYOKU, FULL_REIRYOKU_LEVEL;
    public static final ModConfigSpec.BooleanValue XP_IN_CREATIVE;
    public static final ModConfigSpec.IntValue STARTING_SKILLS, FIRST_SKILL_LEVEL, LAST_SKILL_LEVEL, SKILL_COST_MIN, SKILL_COST_MAX, MAX_RANK, RANK_COST;
    public static final ModConfigSpec.IntValue[] PER_RANK = new ModConfigSpec.IntValue[6];
    public static final ModConfigSpec.IntValue MIDDLE_TIER_LEVEL, HIGH_TIER_LEVEL, WEAR, TORN_ARMOR, REPAIR_SECONDS, REPAIR_COST, MEND_DELAY, MEND_PER_SECOND;
    public static final ModConfigSpec.IntValue[] TIER_ARMOR = new ModConfigSpec.IntValue[3], TIER_DETECT = new ModConfigSpec.IntValue[3],
            TIER_UPKEEP = new ModConfigSpec.IntValue[3], TIER_INTEGRITY = new ModConfigSpec.IntValue[3];
    public static final ModConfigSpec.IntValue OVERDRAW_HEALTH, OVERDRAW_MIN_HEALTH, INSTABILITY_PER_REIRYOKU, INSTABILITY_DECAY, INSTABILITY_DELAY,
            SHOCKWAVE_THRESHOLD, SHOCKWAVE_CHANCE, SHOCKWAVE_RADIUS, SHOCKWAVE_DAMAGE, SHOCKWAVE_SELF_DAMAGE, CRATER_RADIUS, CRATER_HARDNESS;
    public static final ModConfigSpec.BooleanValue FORMULA_CRAFTING_RECIPE;
    public static final ModConfigSpec.IntValue RESEARCH_ENERGY_COST, RESEARCH_ENERGY_CAPACITY, RESEARCH_MAX_INPUT, RESEARCH_FORMULAS, BLUEPRINT_USES,
            AUTO_RESEARCH_SECONDS, RESEARCH_TIMEOUT;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> RESEARCH_MATERIALS;
    public static final ModConfigSpec.EnumValue<FormulaResearch.Loss> FAILURE_LOSES;
    public static final ModConfigSpec.IntValue WAVE_GOAL, WAVE_TIME_LIMIT, WAVE_HEARTS, WAVE_HEART_TICKS, WAVE_LOSS, WAVE_BAND_WIDTH, WAVE_SHRINK,
            WAVE_BAND_SPEED, WAVE_REST_MIN, WAVE_REST_MAX, WAVE_LIFT, WAVE_FALL, WAVE_MAX_SPEED;
    @SuppressWarnings("unchecked")
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>>[] LOOT_TABLES = new ModConfigSpec.ConfigValue[3];
    public static final ModConfigSpec.IntValue[] LOOT_BLANK = new ModConfigSpec.IntValue[3], LOOT_BLUEPRINT = new ModConfigSpec.IntValue[3];
    // [research.blueprints]: researching Fabricator Blueprints
    public static final java.util.Map<String, ModConfigSpec.ConfigValue<java.util.List<? extends String>>> BLUEPRINT_MATERIALS = new java.util.LinkedHashMap<>();
    public static final ModConfigSpec.IntValue[] BLUEPRINT_ENERGY = new ModConfigSpec.IntValue[3], BLUEPRINT_DIFFICULTY = new ModConfigSpec.IntValue[3];

    // [wizard]: Wizards (the on/off switches are gamerules)
    public static final ModConfigSpec.BooleanValue WIZARD_OFF_MAXES, RESIGN_KEEPS, WIZARD_XP_CREATIVE, SLOW_FALL;
    public static final ModConfigSpec.IntValue W_MAX_LEVEL, W_XP_BASE, W_XP_PER_LEVEL, W_XP_DAMAGE, W_XP_KILL, W_XP_SPIRIT_KILL, W_XP_TECHNIQUE, W_XP_ABSORBED,
            W_POINTS, W_BONUS_EVERY, W_START_TECH, W_FIRST_LEVEL, W_LAST_LEVEL, W_COST_MIN, W_COST_MAX, W_MAX_RANK, W_RANK_COST,
            BASE_CAPACITY, CAPACITY_PER_LEVEL, COIL_BANDWIDTH, RECALIBRATE, MAX_HEAT, COOL_PER_SECOND, ACTIVE_COOL, COOL_DELAY, RESUME, TERRITORY_HEAT,
            WEAPON_RESUME, SHIELD_DELAY, VENT_PERCENT, VENT_SECONDS, BURST_POWER, PULSE_RADIUS, PULSE_SECONDS, BIND_RADIUS, BIND_SECONDS, OVERDRIVE_SECONDS,
            OVERDRIVE_DAMAGE, OVERDRIVE_AFTER, CRUSH_RADIUS, CRUSH_DAMAGE;
    public static final ModConfigSpec.IntValue[] W_PER_RANK = new ModConfigSpec.IntValue[6], SUIT_BW = new ModConfigSpec.IntValue[Wizards.MODELS],
            PIECE_BW = new ModConfigSpec.IntValue[Wizards.MODELS], MAX_COILS = new ModConfigSpec.IntValue[Wizards.MODELS], MODULE_COST = new ModConfigSpec.IntValue[12],
            FLIGHT_HEAT = new ModConfigSpec.IntValue[3], FLIGHT_SPEED = new ModConfigSpec.IntValue[3], SHIELD = new ModConfigSpec.IntValue[3],
            REGEN = new ModConfigSpec.IntValue[3], OC_DAMAGE = new ModConfigSpec.IntValue[3], OC_SPEED = new ModConfigSpec.IntValue[3],
            OC_HEAT = new ModConfigSpec.IntValue[3], SCAN_RANGE = new ModConfigSpec.IntValue[3], WEAPON_DAMAGE = new ModConfigSpec.IntValue[5],
            WEAPON_COOLDOWN = new ModConfigSpec.IntValue[5], WEAPON_HEAT = new ModConfigSpec.IntValue[5], WEAPON_COOL = new ModConfigSpec.IntValue[5],
            TECH_HEAT = new ModConfigSpec.IntValue[6], TECH_COOLDOWN = new ModConfigSpec.IntValue[6];
    // [fabricator]: the CR-Unit Fabricator
    public static final ModConfigSpec.IntValue FAB_CAPACITY, FAB_INPUT, FAB_ARM_PERCENT, FAB_MAX_ARMS, FAB_BLUEPRINT_USES;
    public static final ModConfigSpec.IntValue[] FAB_SECONDS = new ModConfigSpec.IntValue[3], FAB_FE = new ModConfigSpec.IntValue[3];
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> FAB_FREE;
    // [wizard.dem]: what a DEM Wiring Suit does besides its bandwidth
    public static final ModConfigSpec.IntValue DEM_DAMAGE, DEM_COOLING;
    // [reiryoku], [fissures], [extractor], [ritual], [spacequakes]: raw Reiryoku and the spacequakes it starts
    public static final ModConfigSpec.IntValue CONTAINER_CAPACITY, SUIT_REIRYOKU, FISSURE_RARITY, FISSURE_MIN, FISSURE_MAX, FISSURE_RECHARGE, EXTRACT_PER_SECOND,
            EXTRACT_FE, EXTRACT_CAPACITY, EXTRACT_INPUT, RITUAL_CONTAINERS, RITUAL_PER_CONTAINER, RITUAL_CLEAR_RADIUS, RITUAL_COOLDOWN, QUAKE_COUNTDOWN,
            QUAKE_CRATER, QUAKE_SQUAD, QUAKE_FISSURE_CHANCE;
    public static final ModConfigSpec.BooleanValue FISSURE_GENERATE;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> QUAKE_SPIRITS;

    // [ships], [cargo], [bandersnatch], [restorer], [quality], [prototypes]: crashed DEM ships, their guards and cargo, restoring
    // blueprints, their quality, and the players' own prototypes (the on/off switches are gamerules)
    public static final ModConfigSpec.BooleanValue SHIP_GENERATE;
    public static final ModConfigSpec.IntValue SHIP_RARITY, SHIP_MIN_LENGTH, SHIP_MAX_LENGTH, SHIP_GUARDS, SHIP_WAVES, SHIP_GUARD_RANGE, SHIP_CRATES;
    public static final ModConfigSpec.IntValue CARGO_ROLLS, CARGO_BLUEPRINT_WEIGHT, CARGO_LOGBOOK_WEIGHT, CARGO_SALVAGE_WEIGHT, CARGO_SUPPLIES_WEIGHT, CARGO_DAMAGE_MIN, CARGO_DAMAGE_MAX;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> CARGO_FAMILIES, CARGO_SUPPLIES;
    public static final ModConfigSpec.IntValue BS_HEALTH, BS_ARMOR, BS_LASER, BS_BLADE, BS_SHIELD, BS_SHIELD_REGEN, BS_SHIELD_DELAY, BS_FIRE_TICKS, BS_KEEP_AWAY;
    public static final ModConfigSpec.IntValue RESTORE_CAPACITY, RESTORE_INPUT, RESTORE_FE, RESTORE_BASE_SECONDS, RESTORE_PER_TEN, RESTORE_WIDTH, RESTORE_HEIGHT,
            RESTORE_MIN_SCORE, RESTORE_FAILURE_DAMAGE, RESTORE_AUTO_SCORE;
    public static final ModConfigSpec.IntValue[] QUALITY_WEIGHT = new ModConfigSpec.IntValue[5], QUALITY_BONUS = new ModConfigSpec.IntValue[5];
    public static final ModConfigSpec.IntValue QUALITY_SCORE_SHIFT;
    public static final ModConfigSpec.IntValue PROTO_DAMAGE, PROTO_COOLDOWN, PROTO_HEAT, PROTO_EFFECT;
    public static final ModConfigSpec.IntValue CODE_LENGTH, CODE_ELEMENTS, CODE_TEST_ENERGY, CODE_CLUES, CODE_HISTORY;
    public static final ModConfigSpec.BooleanValue CODE_REPEATS;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> CODE_TEST_MATERIALS;
    public static final ModConfigSpec.IntValue WS_MIN, WS_MAX, WS_MAX_EACH, WS_BASE_ENERGY, WS_CAPACITOR, WS_INPUT, WS_BUILD_SECONDS, WS_BUILD_FE, WS_ASSEMBLER, WS_ANALYZER;
    public static final java.util.Map<String, ModConfigSpec.ConfigValue<java.util.List<? extends String>>> PART_MATERIALS = new java.util.LinkedHashMap<>();

    // [power]: solar, geysers and geothermal, the battery bank, cables and pipes, the electrolyzer and processor, fuel cells, the RTG,
    // perimeter pylons, orbital relays, the fusion reactor
    public static final ModConfigSpec.BooleanValue EXPLOSIONS_BREAK_BLOCKS;
    public static final ModConfigSpec.IntValue SOLAR_BASIC, SOLAR_ADVANCED, SOLAR_RAIN, SOLAR_THUNDER, SOLAR_BASIC_CAP, SOLAR_ADVANCED_CAP;
    public static final ModConfigSpec.BooleanValue GEYSERS_GENERATE;
    public static final ModConfigSpec.IntValue GEYSERS_RARITY, GEYSERS_MIN_VENTS, GEYSERS_MAX_VENTS, GEYSERS_SPREAD, GEYSERS_MIN_Y, GEYSERS_MAX_Y, GEYSERS_HEAT_MIN,
            GEYSERS_HEAT_MAX, GEYSERS_LITHIUM, GEYSERS_ERUPT_MIN, GEYSERS_ERUPT_MAX, GEYSERS_ERUPT_SECONDS, GEYSERS_ERUPT_HEIGHT, GEYSERS_ERUPT_DAMAGE;
    public static final ModConfigSpec.IntValue GEO_BASE, GEO_EXCHANGER, GEO_CAPACITY, GEO_PUSH;
    public static final ModConfigSpec.LongValue BATTERY_BASIC, BATTERY_ADVANCED, BATTERY_QUANTUM;
    public static final ModConfigSpec.IntValue BATTERY_PORT_RATE, BATTERY_MAX_BLOCKS;
    public static final ModConfigSpec.IntValue CABLE_COPPER, CABLE_GOLD, CABLE_SUPER, PIPE_RATE, PIPE_REINFORCED, CABLE_MAX_NETWORK;
    public static final ModConfigSpec.IntValue TANK_CAPACITY, PUMP_PER_TICK, PUMP_FE, PUMP_BUFFER, PUMP_CAPACITY;
    public static final ModConfigSpec.BooleanValue INFINITE_WATER;
    public static final ModConfigSpec.IntValue ELEC_TANK, ELEC_CAPACITY, ELEC_INPUT, ELEC_FE, ELEC_H_WATER, ELEC_H_ENERGY, ELEC_D_WATER, ELEC_D_ENERGY;
    public static final ModConfigSpec.IntValue PROC_TANK, PROC_CAPACITY, PROC_INPUT, PROC_FE, PROC_N2H4_HYDROGEN, PROC_N2H4_WATER, PROC_N2H4_ENERGY, PROC_T_ENERGY;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> PROC_N2H4_CATALYST, PROC_T_INPUT;
    public static final ModConfigSpec.IntValue CELL_H, CELL_N2H4, CELL_H_ENERGY, CELL_N2H4_ENERGY, CELL_H_REG, CELL_N2H4_REG, CELL_RISE, CELL_FALL, CELL_CAPACITY,
            CELL_MAX, CELL_RUPTURE_BASE, CELL_RUPTURE_PER, CELL_RUPTURE_MAX;
    public static final ModConfigSpec.IntValue RTG_OUTPUT, RTG_CAPACITY, RTG_PUSH, RTG_LIFE;
    public static final ModConfigSpec.IntValue PYLON_FE, PYLON_RANGE, PYLON_LINKS, PYLON_REPEL, PYLON_HEIGHT, PYLON_CAPACITY, PYLON_DAMAGE;
    public static final ModConfigSpec.IntValue RELAY_UPKEEP, RELAY_TRANSFER, RELAY_LOSS, RELAY_CAPACITY, RELAY_CHANNELS;
    public static final ModConfigSpec.BooleanValue RELAY_CROSS_DIMENSION;
    public static final ModConfigSpec.EnumValue<Power.FusionFuel> FUSION_FUEL;
    public static final ModConfigSpec.IntValue FUSION_IGNITION, FUSION_CAPACITY, FUSION_OUTPUT, FUSION_COILS, FUSION_HEATUP, FUSION_BURN_DT, FUSION_BURN_REIRYOKU,
            FUSION_COOLANT, FUSION_HEAT, FUSION_COOLING, FUSION_MAX_HEAT, FUSION_WARN, FUSION_EXPLOSION, FUSION_PUSH;
    public static final ModConfigSpec.BooleanValue FUSION_FIRE;
    // [dem]
    public static final ModConfigSpec.BooleanValue DEM_ENABLED, DEM_WARNINGS;
    public static final ModConfigSpec.EnumValue<DemThreat.Display> DEM_DISPLAY;
    public static final ModConfigSpec.IntValue DEM_SEAL, DEM_FISSURE, DEM_FREE_EXTRACTORS, DEM_EXTRA_EXTRACTOR, DEM_KILLED, DEM_ADEPTUS_KILLED, DEM_WRECK,
            DEM_QUIET, DEM_DECAY;
    public static final ModConfigSpec.IntValue[] DEM_STARS = new ModConfigSpec.IntValue[DemThreat.STARS];
    public static final ModConfigSpec.BooleanValue RAID_ENABLED, RAID_HUNT_IN_FIELD, RAID_OVERWORLD_ONLY;
    public static final ModConfigSpec.IntValue RAID_MIN_STARS, RAID_WARNING, RAID_MAX_MINUTES, RAID_WAVE, RAID_BASE_RADIUS, RAID_OUTPOST_RADIUS, RAID_LEASH,
            RAID_WON_DROP, RAID_HELD_DROP, RAID_BREACHED_DROP, RAID_DOWNED_DROP;
    public static final ModConfigSpec.IntValue[] RAID_COOLDOWN = new ModConfigSpec.IntValue[4];
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> RAID_REWARDS;
    public static final ModConfigSpec.IntValue SQUAD_PER_POD, SQUAD_BANDERSNATCH, SQUAD_BANDERSNATCH_PER_STAR, SQUAD_NIBELCOL_STARS, SQUAD_NIBELCOL,
            SQUAD_NIBELCOL_PER_STAR, SQUAD_ADEPTUS_STARS, SQUAD_ADEPTUS, SQUAD_ADEPTUS_PER_STAR, SQUAD_NAMED_STARS, SQUAD_NAMED_CHANCE, SQUAD_MAX;
    public static final ModConfigSpec.IntValue NIBELCOL_HEALTH, NIBELCOL_DAMAGE, NIBELCOL_DROP;
    public static final ModConfigSpec.IntValue ADEPTUS_HEALTH, ADEPTUS_HEALTH_RANK, ADEPTUS_SHIELD, ADEPTUS_SHIELD_RANK, ADEPTUS_LASER, ADEPTUS_BLADE,
            ADEPTUS_FIRE, ELLEN_HEALTH, ELLEN_SHIELD, ARTEMISIA_HEALTH, ARTEMISIA_SHIELD, NAMED_BLADE, NAMED_RETREAT;
    public static final ModConfigSpec.IntValue BASE_INTEGRITY, BASE_REGEN, BASE_REGEN_DELAY, BASE_OFFLINE, BASE_STEAL, BASE_STEAL_RADIUS, BASE_GRIEF;
    public static final ModConfigSpec.IntValue[] BASE_STRIKE = new ModConfigSpec.IntValue[4];
    public static final ModConfigSpec.IntValue SHIELD_CAPACITY, SHIELD_INPUT, SHIELD_RADIUS, SHIELD_MIN_RADIUS, SHIELD_MAX_RADIUS, SHIELD_UPKEEP,
            SHIELD_STRENGTH, SHIELD_AMPLIFIER, SHIELD_REGEN, SHIELD_FE_PER_POINT, SHIELD_REBOOT, SHIELD_PUSH_COST;
    public static final ModConfigSpec.BooleanValue SHIELD_BLOCKS_AST, SHIELD_BLOCKS_MONSTERS;
    public static final ModConfigSpec.IntValue TURRET_BEAM_RANGE, TURRET_BEAM_DAMAGE, TURRET_BEAM_TICKS, TURRET_BEAM_COST, TURRET_TERRITORY,
            TURRET_PULSE_RANGE, TURRET_PULSE_DAMAGE, TURRET_PULSE_TICKS, TURRET_PULSE_COST, TURRET_BUFFER;
    public static final ModConfigSpec.BooleanValue TURRET_TARGET_AST, TURRET_TARGET_MONSTERS;
    public static final ModConfigSpec.IntValue CONDUIT_RATE, CONDUIT_MAX;
    public static final ModConfigSpec.BooleanValue CONDUIT_EXTRACTORS;
    public static final ModConfigSpec.IntValue SCRAMBLER_DROP, SCRAMBLER_COOLDOWN;

    // [bunkers] (server): Bunker Kits and the Spacequake Shelter's HP
    // [angelUses] (docs/30): non-combat Angel uses
    public static ModConfigSpec.BooleanValue AU_ENABLED, AU_ALERT_AST, AU_SPAWN_PROTECTION, AU_BUNKERS, AU_BUNKER_OWNERS, AU_CLAIM_EVENTS, AU_DROPS_AT_FEET;
    public static ModConfigSpec.IntValue AU_SHIDO_COST_PERCENT, AU_SHIDO_POWER_PERCENT, AU_MIMIC_POWER_PERCENT;
    public static ModConfigSpec.ConfigValue<java.util.List<? extends String>> AU_STRUCTURES;
    /** One use's settings in the file. */
    public record UseValues(ModConfigSpec.BooleanValue enabled, ModConfigSpec.IntValue cost, ModConfigSpec.IntValue cooldownSeconds, ModConfigSpec.IntValue level,
                            java.util.List<ModConfigSpec.IntValue> params) {}
    public static final java.util.Map<AngelUses.Use, UseValues> AU_LIST = new java.util.EnumMap<>(AngelUses.Use.class);

    // [orbit] (docs/31): the asteroid field, its ores, getting there, shuttles, the pad and the condenser
    public static ModConfigSpec.IntValue OR_CELL, OR_DENSITY, OR_MIN_RADIUS, OR_MAX_RADIUS, OR_MIN_Y, OR_MAX_Y, OR_ROUGHNESS,
            OR_W_ROCKY, OR_W_ICY, OR_W_METALLIC, OR_W_CRYSTALLINE;
    public static ModConfigSpec.IntValue OR_CORE, OR_REALIZITE, OR_IRON, OR_COPPER, OR_CLUSTER, OR_FISSURE;
    public static ModConfigSpec.IntValue OR_LAUNCH_ALTITUDE, OR_ARRIVAL_Y, OR_REENTRY_Y, OR_RETURN_Y, OR_SCALE;
    public static ModConfigSpec.BooleanValue OR_FALL_TO_EARTH;
    /** Each design's 11 numbers, in DesignRules order. */
    public static final ModConfigSpec.IntValue[] OR_POD = new ModConfigSpec.IntValue[11], OR_CRUISER = new ModConfigSpec.IntValue[11];
    public static ModConfigSpec.IntValue OR_PAD_CAPACITY, OR_PAD_INPUT, OR_PAD_ASSEMBLE, OR_PAD_CHARGE;
    public static ModConfigSpec.BooleanValue OR_PAD_ANYONE;
    public static ModConfigSpec.IntValue OR_CON_CAPACITY, OR_CON_INPUT, OR_CON_PER_CELL, OR_CON_FE, OR_CON_SECONDS;
    // [orbit.life] [orbit.atmosphere] [orbit.gravity] [orbit.flares] [orbit.derelicts] (docs/32)
    public static ModConfigSpec.BooleanValue LF_VACUUM;
    public static ModConfigSpec.IntValue LF_MAX_AIR, LF_DRAIN, LF_REFILL, LF_BASIC_PERCENT, LF_DRESS_REIRYOKU, LF_DRESS_SECONDS, LF_TERRITORY, LF_TERRITORY_HEAT, LF_SHARE;
    public static ModConfigSpec.IntValue LF_DAMAGE;
    public static ModConfigSpec.IntValue AT_CAPACITY, AT_INPUT, AT_MAX_VOLUME, AT_RADIUS, AT_BASE_FE, AT_FE_PER_100, AT_ROOM_PER_ICE, AT_SECONDS_PER_ICE;
    public static ModConfigSpec.BooleanValue GR_LOW;
    public static ModConfigSpec.IntValue GR_GRAVITY, GR_FALL, GR_JUMP, GR_KNOCKBACK, GR_THINGS;
    public static ModConfigSpec.BooleanValue FL_ON;
    public static ModConfigSpec.IntValue FL_MIN, FL_MAX, FL_WARNING, FL_SECONDS, FL_SHADE, FL_SHUTTLE, FL_HEAT, FL_SOLAR, FL_FLARE_SOLAR;
    public static ModConfigSpec.IntValue FL_DAMAGE;
    // [customSuit] (docs/33): the custom CR-Unit's numbers, the Zero-G Foundry, the Realizer Cores' powers
    public static ModConfigSpec.IntValue SU_SUIT, SU_PIECE;
    public static final ModConfigSpec.IntValue[][] SU_FRAME = new ModConfigSpec.IntValue[3][8], SU_REACTOR = new ModConfigSpec.IntValue[3][3],
            SU_THRUSTERS = new ModConfigSpec.IntValue[3][2];
    public static ModConfigSpec.IntValue FO_CAPACITY, FO_INPUT, FO_FE, FO_PART_SECONDS, FO_PIECE_SECONDS;
    public static final ModConfigSpec.IntValue[] FO_PLATING = new ModConfigSpec.IntValue[4];
    @SuppressWarnings("unchecked")
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>>[] FO_MATERIALS = new ModConfigSpec.ConfigValue[CustomSuit.Part.values().length];
    /** [cyberware] (docs/34): MonoRules' numbers in its order, and what the Foundry takes for each of Implants.Implant.foundry(). */
    public static ModConfigSpec.IntValue[] CY_LIST;
    @SuppressWarnings("unchecked")
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>>[] CY_MATERIALS = new ModConfigSpec.ConfigValue[Implants.Implant.foundry().size()];
    /** [moon]'s settings (docs/36), "section.name" to its value: each section is a rules record's numbers, by their own names.
     *  Declared before the settings are built (they fill it). */
    static final java.util.Map<String, ModConfigSpec.ConfigValue<?>> MOON = new java.util.LinkedHashMap<>();
    /** How each of those sections is read (moonRules), worked out on first use. Declared here, before anything can read one. */
    static final java.util.Map<String, Reader> READERS = new java.util.concurrent.ConcurrentHashMap<>();
    /** [uplink] (docs/35): the Uplink Dish's numbers (Uplink.Rules), what a decrypted core can become, and its quality's weights. */
    public static ModConfigSpec.IntValue UP_CAPACITY, UP_INPUT, UP_DECRYPT_SECONDS, UP_DECRYPT_FE, UP_SCAN_RADIUS, UP_SCAN_FE, UP_SCAN_COOLDOWN,
            UP_STRIKE_FE, UP_STRIKE_COOLDOWN, UP_STRIKE_WARNING, UP_STRIKE_RADIUS, UP_STRIKE_DAMAGE, UP_STRIKE_EDGE, UP_CRATER;
    public static ModConfigSpec.ConfigValue<java.util.List<? extends String>> UP_FAMILIES;
    public static final ModConfigSpec.IntValue[] UP_QUALITY = new ModConfigSpec.IntValue[5];
    public static final ModConfigSpec.IntValue[] PO_LANCE = new ModConfigSpec.IntValue[5], PO_AEGIS = new ModConfigSpec.IntValue[4], PO_PHANTOM = new ModConfigSpec.IntValue[4],
            PO_GRAVITON = new ModConfigSpec.IntValue[6];
    public static ModConfigSpec.BooleanValue DE_GENERATE;
    public static ModConfigSpec.IntValue DE_PER_MILLE, DE_CRUISERS;

    // [implants] (docs/29)
    public static ModConfigSpec.BooleanValue IMP_ENABLED_ST;
    public static ModConfigSpec.BooleanValue IMP_WIZARDS_ONLY;
    public static ModConfigSpec.IntValue IMP_CAPACITY_ST;
    public static ModConfigSpec.IntValue IMP_MAX_INPUT_ST;
    public static ModConfigSpec.IntValue IMP_FE_PER_IMPLANT;
    public static ModConfigSpec.IntValue IMP_SURGERY_SECONDS;
    public static ModConfigSpec.IntValue IMP_SURGERY_DAMAGE;
    public static ModConfigSpec.IntValue IMP_SURGERY_STRAIN;
    public static ModConfigSpec.IntValue IMP_REACH_ST;
    public static ModConfigSpec.IntValue IMP_PER_HEAT;
    public static ModConfigSpec.IntValue IMP_PER_TECHNIQUE;
    public static ModConfigSpec.IntValue IMP_PER_MELEE_HIT;
    public static ModConfigSpec.IntValue IMP_REST_DELAY_SECONDS;
    public static ModConfigSpec.IntValue IMP_DRAIN_PER_SECOND;
    public static ModConfigSpec.BooleanValue IMP_SLEEP_CLEARS;
    public static ModConfigSpec.IntValue IMP_HEADACHE_PERCENT;
    public static ModConfigSpec.IntValue IMP_BLUR_PERCENT;
    public static ModConfigSpec.IntValue IMP_HEAVY_PERCENT;
    public static ModConfigSpec.IntValue IMP_BLACKOUT_SECONDS;
    public static ModConfigSpec.IntValue IMP_BLACKOUT_AFTER_PERCENT;
    public static ModConfigSpec.IntValue IMP_IMPLANTS_OFF_SECONDS;
    public static ModConfigSpec.BooleanValue IMP_RESET_ON_DEATH;
    public static ModConfigSpec.IntValue IMP_BASE;
    public static ModConfigSpec.IntValue IMP_LEVELS_PER_POINT;
    public static ModConfigSpec.IntValue IMP_OVERLOAD_GAIN_PERCENT;
    public static ModConfigSpec.IntValue IMP_OVERLOAD_STRAIN_PER_SECOND;
    public static ModConfigSpec.IntValue IMP_CORTEX_LOAD;
    public static ModConfigSpec.IntValue IMP_CORTEX_BANDWIDTH;
    public static ModConfigSpec.IntValue IMP_CORTEX_RECHARGE_PERCENT;
    public static ModConfigSpec.IntValue IMP_CORTEX_STRAIN_PERCENT;
    public static ModConfigSpec.IntValue IMP_DAMPENER_LOAD;
    public static ModConfigSpec.IntValue IMP_DAMPENER_STRAIN_PERCENT;
    public static ModConfigSpec.IntValue IMP_DAMPENER_ATTACK_SPEED_PERCENT;
    public static ModConfigSpec.IntValue IMP_OPTICS_LOAD;
    public static ModConfigSpec.IntValue IMP_OPTICS_DAMAGE_PERCENT;
    public static ModConfigSpec.IntValue IMP_OPTICS_SCANNER_PERCENT;
    public static ModConfigSpec.IntValue IMP_OPTICS_BLIND_SECONDS;
    public static ModConfigSpec.IntValue IMP_ADRENAL_LOAD;
    public static ModConfigSpec.IntValue IMP_ADRENAL_STRAIN_PERCENT;
    public static ModConfigSpec.IntValue IMP_ADRENAL_HEALTH_PERCENT;
    public static ModConfigSpec.IntValue IMP_ADRENAL_SECONDS;
    public static ModConfigSpec.IntValue IMP_ADRENAL_COOLDOWN_SECONDS;
    public static ModConfigSpec.IntValue IMP_ADRENAL_MAX_HEALTH;
    public static ModConfigSpec.IntValue IMP_LUNGS_LOAD;
    public static ModConfigSpec.IntValue IMP_LUNGS_HEAT_PERCENT;
    public static ModConfigSpec.IntValue IMP_LUNGS_AIR;
    public static ModConfigSpec.IntValue IMP_LUNGS_DRAIN_PERCENT;
    public static ModConfigSpec.IntValue IMP_SPINE_LOAD;
    public static ModConfigSpec.IntValue IMP_SPINE_BANDWIDTH;
    public static ModConfigSpec.IntValue IMP_SPINE_BLACKOUT_PERCENT;
    public static ModConfigSpec.IntValue IMP_SHUNT_LOAD;
    public static ModConfigSpec.IntValue IMP_SHUNT_DRAIN_PERCENT;
    public static ModConfigSpec.IntValue IMP_SHUNT_BANDWIDTH;
    public static ModConfigSpec.IntValue IMP_MYOMER_LOAD;
    public static ModConfigSpec.IntValue IMP_MYOMER_DAMAGE_PERCENT;
    public static ModConfigSpec.IntValue IMP_MYOMER_SPEED_PERCENT;
    public static ModConfigSpec.IntValue IMP_GRIP_LOAD;
    public static ModConfigSpec.IntValue IMP_GRIP_HEAT_PERCENT;
    public static ModConfigSpec.IntValue IMP_GRIP_SPEED_PERCENT;
    public static ModConfigSpec.IntValue IMP_LEGS_LOAD;
    public static ModConfigSpec.IntValue IMP_LEGS_SPEED_PERCENT;
    public static ModConfigSpec.IntValue IMP_LEGS_SAFE_FALL;
    public static ModConfigSpec.IntValue IMP_LEGS_FLIGHT_PERCENT;
    public static ModConfigSpec.IntValue IMP_WEAVE_LOAD;
    public static ModConfigSpec.IntValue IMP_WEAVE_ARMOR;
    public static ModConfigSpec.IntValue IMP_WEAVE_TOUGHNESS;
    public static ModConfigSpec.IntValue IMP_WEAVE_SLOW_PERCENT;
    public static final ModConfigSpec.BooleanValue BUNKER_ENABLED, BUNKER_CONSUME_KIT, BUNKER_CLEAR_FLUIDS, BUNKER_SKIP_BLOCKED, BUNKER_DROP_REPLACED;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> BUNKER_DISABLED, BUNKER_REPAIRS;
    public static final ModConfigSpec.IntValue BUNKER_MAX_DISTANCE, BUNKER_MAX_OFFSET, BUNKER_REPLACE_HARDNESS, BUNKER_PER_TICK, BUNKER_PREVIEW, BUNKER_MAX_PER_PLAYER;
    public static final ModConfigSpec.IntValue CORE_RADIUS, CORE_STANDALONE_HP, CORE_HP_PERCENT, CORE_REGEN, CORE_REGEN_DELAY, CORE_FE_PER_HP, CORE_FE_REPAIR,
            CORE_CAPACITY, CORE_MAX_INPUT, CORE_ZONE_MARGIN;
    public static final ModConfigSpec.BooleanValue CORE_WHOLE_QUAKE;
    public static final ModConfigSpec.IntValue BUNKER_DMG_QUAKE, BUNKER_DMG_EXPLOSION, BUNKER_DMG_EXPLOSION_MAX, BUNKER_DMG_MINING, BUNKER_WALL_MINING,
            BUNKER_DEM_PERCENT, BUNKER_AST_STRIKE, BUNKER_AST_RANGE;
    public static final ModConfigSpec.BooleanValue BUNKER_OWNER_EXEMPT;
    static final java.util.List<String> DEFAULT_REPAIRS = java.util.List.of("20 minecraft:iron_ingot", "50 datealive:steel_ingot", "30 minecraft:obsidian",
            "180 minecraft:iron_block", "450 datealive:steel_block");

    static {
        // common: this machine only. client: each player's own. b: the game's, sent to the players.
        ModConfigSpec.Builder common = new ModConfigSpec.Builder(), client = new ModConfigSpec.Builder(), b = new ModConfigSpec.Builder();

        common.comment("AI conversations: spirits answer what you type, and how much they like it becomes affection.").push("ai");
        PROVIDER = common.comment("Which AI writes what the spirits say: NONE, CLAUDE, CHATGPT, GEMINI or OLLAMA.",
                        "NONE uses the scripted conversations instead. CLAUDE, CHATGPT and GEMINI need an API key (they cost a little per message).",
                        "OLLAMA runs a model on your own computer: free and offline, but it needs a strong PC (install it from ollama.com,",
                        "then run 'ollama pull gemma4').")
                .defineEnum("provider", AiProvider.NONE);
        FALLBACK_TO_SCRIPTED = common.comment("If the AI cannot be reached when a conversation starts, use a scripted conversation instead.")
                .define("fallbackToScripted", true);
        AI_FOR_REACTIONS = common.comment("Let the AI also write her one-line reactions (speech bubbles): gifts, comments on the world, dates, summons.",
                        "Each one is a small request. Turn this off to keep the AI for conversations only (scripted lines are used instead).")
                .define("aiForReactions", true);

        common.comment("Anthropic's Claude. Key: platform.claude.com. Leave apiKey empty to read the ANTHROPIC_API_KEY environment variable.").push("claude");
        CLAUDE_KEY = common.comment("Keep this private.").define("apiKey", "");
        CLAUDE_MODEL = common.comment("claude-haiku-5-5 is the fastest and cheapest; claude-sonnet-5-5 writes better but costs more.")
                .define("model", AiProvider.CLAUDE.defaultModel);
        common.pop();

        common.comment("OpenAI's ChatGPT models. Key: platform.openai.com. Leave apiKey empty to read the OPENAI_API_KEY environment variable.").push("chatgpt");
        CHATGPT_KEY = common.comment("Keep this private.").define("apiKey", "");
        CHATGPT_MODEL = common.comment("gpt-6-luna is the fast, cheap one.").define("model", AiProvider.CHATGPT.defaultModel);
        CHATGPT_URL = common.comment("Change this to use another service with the same format (OpenRouter, LM Studio, ...).")
                .define("baseUrl", AiProvider.CHATGPT.defaultBaseUrl);
        CHATGPT_REASONING = common.comment("How long the model thinks first: none, low, medium, high. 'none' answers fastest.",
                        "Leave it empty for models that do not think (they reject the setting).")
                .define("reasoningEffort", "none");
        common.pop();

        common.comment("Google's Gemini. Key: aistudio.google.com. Leave apiKey empty to read the GEMINI_API_KEY environment variable.").push("gemini");
        GEMINI_KEY = common.comment("Keep this private.").define("apiKey", "");
        GEMINI_MODEL = common.comment("gemini-3.5-flash-lite is the fast, cheap one.").define("model", AiProvider.GEMINI.defaultModel);
        common.pop();

        common.comment("A model on your own computer through Ollama. No key needed.").push("ollama");
        OLLAMA_URL = common.comment("Where Ollama runs. The default is your own computer.").define("url", AiProvider.OLLAMA.defaultBaseUrl);
        OLLAMA_MODEL = common.comment("Any model you have pulled with 'ollama pull <name>'. gemma4 is about a 7 GB download.")
                .define("model", AiProvider.OLLAMA.defaultModel);
        common.pop();

        common.comment("Limits. These keep conversations short, cheap and fair.").push("limits");
        MAX_OUTPUT_TOKENS = common.comment("The most the AI may write per answer, thinking included. Her replies are short; this is a safety cap.")
                .defineInRange("maxOutputTokens", 2048, 64, 32000);
        TIMEOUT_SECONDS = common.comment("How long to wait for the AI before giving up.").defineInRange("timeoutSeconds", 30, 5, 120);
        MESSAGES_PER_TALK = common.comment("How many messages the player can send in one conversation.").defineInRange("messagesPerTalk", 6, 1, 20);
        MAX_MESSAGE_LENGTH = common.comment("Longest message a player can type.").defineInRange("maxMessageLength", 200, 20, 500);
        MAX_GAIN_PER_MESSAGE = common.comment("Most affection one message can earn, whatever the AI says.").defineInRange("maxGainPerMessage", 8, 0, 50);
        MAX_LOSS_PER_MESSAGE = common.comment("Most affection one bad message can cost.").defineInRange("maxLossPerMessage", 12, 0, 100);
        WALKOUT_PENALTY = common.comment("Affection lost when a message makes her leave on the spot.").defineInRange("walkoutPenalty", 20, 0, 100);
        MAX_GAIN_PER_TALK = common.comment("Most affection one whole conversation can earn.").defineInRange("maxGainPerTalk", 30, 0, 200);
        common.pop();
        common.pop();   // end of [ai]

        // read by the recipes when the data packs load, before any world (and its server file) has: so it stays here
        common.comment("Formula research's recipe switch (the rest of [research] is in datealive-server.toml).").push("research");
        FORMULA_CRAFTING_RECIPE = common.comment("The old Spirit Formula recipe (8 diamonds around spirit ore) works too. false = research is the only way.",
                "Takes effect when a world loads (or on /reload).").define("formulaCraftingRecipe", false);
        common.pop();

        b.comment("Talking to spirits (scripted and AI talks).").push("talks");
        TALK_COOLDOWN_SECONDS = b.comment("Seconds before you can talk to the same spirit again. 0 = no wait. 600 = 10 minutes.",
                "Date talks and Demon King rescue talks never wait.").defineInRange("cooldownSeconds", 600, 0, 86400);
        b.pop();

        b.comment("Giving gifts to spirits.").push("gifts");
        GIFT_COOLDOWN_SECONDS = b.comment("Seconds before the same spirit takes another gift. 0 = no wait. 600 = 10 minutes.",
                "For a player who is a spirit, this is also how long before she can be asked out again.").defineInRange("cooldownSeconds", 600, 0, 86400);
        b.pop();

        b.comment("Spirits who follow you (sealed ones, or a date) comment on the world: nightfall, rain, a new biome, the Nether...").push("comments");
        COMMENTS_ENABLED = b.define("enabled", true);
        COMMENT_COOLDOWN_SECONDS = b.comment("At least this long between two comments.").defineInRange("cooldownSeconds", 120, 20, 3600);
        QUIET_MINUTES = b.comment("After this long without a word she makes small talk.").defineInRange("quietMinutes", 8, 1, 120);
        b.pop();

        b.comment("Dates: ask a spirit out from the dating menu, take her to the place she names, then talk to her there.").push("dates");
        DATE_TIME_LIMIT_MINUTES = b.comment("How long you have to get there together.").defineInRange("timeLimitMinutes", 15, 2, 120);
        DATE_COOLDOWN_MINUTES = b.comment("How long before the same spirit can be asked out again.").defineInRange("cooldownMinutes", 20, 0, 600);
        DATE_BONUS = b.comment("Extra affection when the date talk goes well (she does not walk out).").defineInRange("bonus", 10, 0, 100);
        DATE_MISS_PENALTY = b.comment("Affection lost if you never get her there.").defineInRange("missPenalty", 5, 0, 100);
        DATE_EVENT_CHANCE = b.comment("Percent of dates where something happens at the spot (she wishes for something, monsters, she lost her ribbon...).")
                .defineInRange("eventChance", 75, 0, 100);
        DATE_EVENT_BONUS = b.comment("Added to the date bonus when you handle it well.").defineInRange("eventBonus", 5, 0, 100);
        DATE_EVENT_PENALTY = b.comment("Taken from the date bonus when it goes wrong.").defineInRange("eventPenalty", 3, 0, 100);
        b.pop();

        b.comment("Summoning a sealed spirit from the Spirit Journal.").push("summon");
        SUMMON_COOLDOWN_SECONDS = b.comment("How long before the same spirit can be summoned again.").defineInRange("cooldownSeconds", 300, 0, 7200);
        b.pop();

        b.comment("The AST hunt your spirits. Spirit activity (transforming, powers, sealing, spacequakes, Demon Kings) raises your alert;",
                "at the raid threshold they send a strike team after a sealed spirit near you.").push("ast");
        AST_ENABLED = b.comment("false = no raids (the alert is still counted).").define("raids", true);
        AST_RAID_THRESHOLD = b.comment("Alert (0-100) at which a strike team comes.").defineInRange("raidThreshold", 70, 10, 100);
        AST_DECAY_PER_MINUTE = b.comment("How much the alert drops every minute.").defineInRange("decayPerMinute", 1, 0, 100);
        AST_RAID_COOLDOWN_MINUTES = b.comment("Least time between two raids on the same player.").defineInRange("raidCooldownMinutes", 20, 1, 600);
        AST_RAID_MINUTES = b.comment("How long a strike team keeps trying before it gives up.").defineInRange("raidMinutes", 5, 1, 60);
        AST_CAPTURE = b.comment("When a raid's target is weak, the AST try to trap her and take her to a camp (you can break her out).")
                .define("capture", true);
        b.pop();

        b.comment("Demon Kings: spirits who fall into despair, and bringing them back.").push("inverse");
        INVERSE_EVERYONE = b.comment("Every spirit can turn into a Demon King. false = only the four with a canon inverse form.")
                .define("everySpiritCanInvert", true);
        INVERSE_BROKEN_SECONDS = b.comment("How long a beaten Demon King stays down: the time you have to start talking to her.")
                .defineInRange("brokenSeconds", 60, 10, 600);
        INVERSE_GOOD_NEEDED = b.comment("Good answers needed in that talk to bring her back.").defineInRange("goodAnswersNeeded", 2, 1, 10);
        moonSection(b, "qlipha", "A player Spirit inverting by choice (docs/42): far stronger, fading until she dies and loses her crystal, "
                + "unless an ally reaches her first.", Qlipha.Rules.DEFAULT, notes(
                "enabled", "Player Spirits can invert (the quick wheel's Invert, with a confirm).",
                "minutes", "How long it lasts: everything it gives fades over this time, and when it runs out she dies.",
                "damagePercent", "More damage she deals at the start (skills and blows), fading to nothing.",
                "guardPercent", "Less damage she takes at the start (at most 90), fading to nothing.",
                "healthPercent", "More max health at the start, fading to nothing.",
                "speedPercent", "More speed at the start, fading to nothing.",
                "costPercent", "Her skills' cost at the start, in percent of their own (0: free), back to all of it at the end.",
                "cooldownPercent", "Her skills' recharge at the start, in percent of their own (50: twice as fast), back to all of it at the end.",
                "failingPercent", "The last part of the time (percent) when she's failing: her max health shrinks to one heart.",
                "handSeconds", "How long she has to take an ally's hand (right-click them back) after they right-click her.",
                "reachSeconds", "How long they must then stay close to bring her back.",
                "reachRange", "How close (blocks).",
                "againMinutes", "After she's brought back: how long before her crystal can invert again.",
                "demonDress", "The four Spirits with a Demon King of their own wear its dress while inverted (Sandalphon: Nahemah's...).",
                "announce", "Every player is told when she inverts, and how it ends.",
                "alertAst", "The AST notice a Demon King nearby when she inverts."));
        b.pop();

        b.comment("\"Ask Fraxinus\" in conversations: the Fraxinus crew whispers advice.").push("fraxinus");
        FRAXINUS_ENABLED = b.comment("Show the button.").define("enabled", true);
        FRAXINUS_HINTS = b.comment("Hints per talk.").defineInRange("hintsPerTalk", 1, 0, 5);
        FRAXINUS_WRONG = b.comment("Percent of hints where Kannazuki grabs the microphone (bad advice).").defineInRange("wrongChance", 25, 0, 100);
        b.pop();

        b.comment("Spirit beds: where your spirits live and work.").push("home");
        HOME_WORK_SECONDS = b.comment("How long one round of fishing, mining, woodcutting or gathering takes.").defineInRange("workSeconds", 60, 10, 1200);
        b.pop();

        client.comment("Sandalphon's broadsword.").push("sandalphon");
        SANDALPHON_FIRST_PERSON = client.comment("In first person, hold it with both hands and animate it (breathing, swings, charge, sprint), like the guns",
                        "in Timeless and Classics Zero. false = the normal one-handed view. Only changes what you see.")
                .define("twoHandedFirstPerson", true);
        client.pop();
        b.comment("Sandalphon's broadsword.").push("sandalphon");
        SANDALPHON_BREAK_TERRAIN = b.comment("The charged Energy Slash flies through the ground and cuts a trench, and Halvanhelev carves one where it",
                        "strikes. Chests, machines, beds and anything else holding things are never touched. false = they leave the ground alone.")
                .define("breakTerrain", true);
        b.pop();

        client.comment("The heavy spirit weapons: Sandalphon, Camael's and Michael's halberds, Nahemah; and Zafkiel's guns.").push("weapons");
        WEAPONS_HEAVY_ATTACKS = client.comment("In first person, an attack with a heavy weapon lands when the swing reaches it (like Better Combat), and a",
                        "click during a swing starts the next one as soon as it can. false = attacks land the moment you click, like vanilla.")
                .define("heavyAttacks", true);
        WEAPONS_SCREEN_SHAKE = client.comment("A short shake of the view when a heavy blow lands, an Energy Slash flies, or Halvanhelev strikes.")
                .define("screenShake", true);
        WEAPONS_CAMERA_RECOIL = client.comment("Zafkiel's guns kick your aim up a little with each shot.")
                .define("cameraRecoil", true);
        client.pop();
        client.comment("How players' bodies look to you (docs/43, docs/44), without the Female Gender Mod (with it, its own settings decide;",
                "the Astral Dresses still get this mod's).").push("body");
        BODY_CHEST = client.comment("A feminine body has a natural chest shape, drawn from the player's skin and shaped by their sliders.")
                .define("chestShape", true);
        BODY_SLIM_ARMS = client.comment("A feminine body has slim arms and a masculine one wide arms, whatever the skin says. A skin drawn for",
                        "the other width loses or repeats a strip of each arm. Applies with the Female Gender Mod too (it doesn't touch arms).")
                .define("slimArms", true);
        BODY_BOUNCE = client.comment("The chest shape moves with them: walking, jumping, landing, turning, getting hit, animations (each",
                "player's Bounce, Floppiness and Firmness sliders say how much).").define("bounce", true);
        BODY_OVER_ARMOR = client.comment("The shape over a chestplate (in its armor texture) and over an Astral Dress (in its cloth). Off: flat.")
                .define("overArmor", true);
        client.pop();

        b.comment("Spirit progression: levels, the skill tree, the astral dress tiers, Reiryoku overdraw and Spiritual Instability.",
                "Each spirit power a player has (her own, a Resonance partner, each spirit a Shido sealed) has its own tree.",
                "The on/off switches are GAMERULES, per world: spiritProgression, spiritXpMultiplier, spiritOverdraw, astralDressDamage,",
                "instabilityShockwaves, instabilityCraters (e.g. /gamerule spiritProgression false: every spirit gets everything at once).").push("progression");
        OFF_MAXES_UPGRADES = b.comment("With spiritProgression off: every upgrade at its top rank too (false = no upgrades, as before progression).")
                .define("offMaxesUpgrades", true);
        b.comment("Levels and experience. Using a skill gives its tree experience: xpPerCast for the use, and xpPerReiryoku per 100 Reiryoku it costs.").push("leveling");
        MAX_LEVEL = b.comment("The highest level.").defineInRange("maxLevel", 60, 2, 1000);
        XP_BASE = b.comment("Experience from level 1 to 2.").defineInRange("xpBase", 60, 1, 1000000);
        XP_PER_LEVEL = b.comment("How much more each further level needs.").defineInRange("xpPerLevel", 25, 0, 1000000);
        XP_PER_CAST = b.comment("Experience for each use of a skill.").defineInRange("xpPerCast", 4, 0, 10000);
        XP_PER_REIRYOKU = b.comment("Experience per 100 Reiryoku a skill uses (100 = 1 per Reiryoku).").defineInRange("xpPerReiryoku", 100, 0, 10000);
        XP_IN_CREATIVE = b.comment("Whether creative players earn experience (operators can use /spirit level instead).").define("xpInCreative", false);
        POINTS_PER_LEVEL = b.comment("Points for each level.").defineInRange("pointsPerLevel", 1, 0, 100);
        BONUS_POINT_EVERY = b.comment("One extra point every this many levels (0 = never).").defineInRange("bonusPointEvery", 5, 0, 1000);
        START_REIRYOKU = b.comment("Percent of a spirit's full Reiryoku she has at level 1. It grows with her level.").defineInRange("startReiryokuPercent", 40, 1, 100);
        FULL_REIRYOKU_LEVEL = b.comment("The level at which she has her full Reiryoku.").defineInRange("fullReiryokuLevel", 50, 1, 1000);
        b.pop();
        b.comment("The skill tree: skills open up in a set order, each needing a level and points; upgrades are bought rank by rank.").push("tree");
        STARTING_SKILLS = b.comment("Skills each spirit knows from the start (her weapon and a first skill).").defineInRange("startingSkills", 2, 1, 20);
        FIRST_SKILL_LEVEL = b.comment("The level the first skill to learn needs at the earliest.").defineInRange("firstSkillLevel", 2, 1, 1000);
        LAST_SKILL_LEVEL = b.comment("The level her last, strongest skill needs (the others are spread up to it).").defineInRange("lastSkillLevel", 30, 1, 1000);
        SKILL_COST_MIN = b.comment("Points the first skill to learn costs.").defineInRange("skillCostMin", 1, 0, 100);
        SKILL_COST_MAX = b.comment("Points the last skill costs.").defineInRange("skillCostMax", 3, 0, 100);
        MAX_RANK = b.comment("Ranks in each upgrade.").defineInRange("maxRank", 5, 1, 100);
        RANK_COST = b.comment("Points per rank.").defineInRange("rankCost", 1, 0, 100);
        String[] names = {"attack", "defense", "efficiency", "castingSpeed", "capacity", "recovery"};
        String[] about = {"More damage dealt, percent per rank.", "Less damage taken, percent per rank.", "Less Reiryoku per skill, percent per rank.",
                "Shorter recharges, percent per rank.", "More max Reiryoku, percent per rank.", "Faster Reiryoku recovery, percent per rank."};
        int[] defaults = Progression.TreeRules.DEFAULT.perRank();
        for (int i = 0; i < 6; i++) PER_RANK[i] = b.comment(about[i]).defineInRange(names[i] + "PerRank", defaults[i], 0, 100);
        b.pop();
        b.comment("The astral dress: basic at first, middle and high tiers at higher levels. A higher tier protects more and shows more of",
                "the dress (shoes at middle, the crown at high), but the AST notice it more and it costs more Reiryoku to keep on.",
                "Damage wears it down; at 0 it tears: back to the dress itself, far less armor, until it has mended (time and Reiryoku).").push("dress");
        MIDDLE_TIER_LEVEL = b.comment("The level that brings the middle tier.").defineInRange("middleTierLevel", 10, 1, 1000);
        HIGH_TIER_LEVEL = b.comment("The level that brings the high tier.").defineInRange("highTierLevel", 50, 1, 1000);
        String[] tiers = {"basic", "middle", "high"};
        Progression.DressRules dd = Progression.DressRules.DEFAULT;
        for (int i = 0; i < 3; i++) {
            TIER_ARMOR[i] = b.comment("Percent of the dress's armor at the " + tiers[i] + " tier.").defineInRange(tiers[i] + "ArmorPercent", dd.armor()[i], 0, 1000);
            TIER_DETECT[i] = b.comment("Percent of the AST alert her transforming and skills raise at the " + tiers[i] + " tier.")
                    .defineInRange(tiers[i] + "DetectPercent", dd.detect()[i], 0, 1000);
            TIER_UPKEEP[i] = b.comment("Reiryoku per minute to keep the " + tiers[i] + " dress on while transformed.").defineInRange(tiers[i] + "UpkeepPerMinute", dd.upkeep()[i], 0, 6000);
            TIER_INTEGRITY[i] = b.comment("How much damage the " + tiers[i] + " dress takes before it tears.").defineInRange(tiers[i] + "Integrity", dd.integrity()[i], 1, 100000);
        }
        WEAR = b.comment("Integrity lost per 100 damage taken.").defineInRange("wearPercent", 100, 0, 10000);
        TORN_ARMOR = b.comment("Percent of its armor a torn dress gives.").defineInRange("tornArmorPercent", 25, 0, 100);
        REPAIR_SECONDS = b.comment("How long a torn dress takes to mend.").defineInRange("repairSeconds", 60, 1, 3600);
        REPAIR_COST = b.comment("Reiryoku per second while it mends (it waits while she has too little).").defineInRange("repairCostPerSecond", 2, 0, 1000);
        MEND_DELAY = b.comment("Seconds without being hit before a worn (not torn) dress starts mending on its own.").defineInRange("mendDelaySeconds", 8, 0, 3600);
        MEND_PER_SECOND = b.comment("Integrity a worn dress gets back each second (free).").defineInRange("mendPerSecond", 1, 0, 1000);
        b.pop();
        b.comment("Reiryoku overdraw: a skill can be cast without enough Reiryoku, paid for with health and Spiritual Instability.",
                "Past the threshold, small spacequake shockwaves go off around her at random until it fades.").push("overdraw");
        OVERDRAW_HEALTH = b.comment("Health lost per 100 Reiryoku short (10 = half a heart for every 10 Reiryoku).").defineInRange("healthPer100Reiryoku", 10, 0, 10000);
        OVERDRAW_MIN_HEALTH = b.comment("An overdraw that would leave her with less health than this is refused (4 = two hearts).").defineInRange("minHealth", 4, 1, 1000);
        INSTABILITY_PER_REIRYOKU = b.comment("Instability per Reiryoku short, in tenths of a percent (5 = 0.5%).").defineInRange("instabilityPerReiryoku", 5, 0, 1000);
        INSTABILITY_DECAY = b.comment("Instability that fades each second, in tenths of a percent (10 = 1%).").defineInRange("decayPerSecond", 10, 0, 1000);
        INSTABILITY_DELAY = b.comment("Seconds after the last overdraw before it starts fading.").defineInRange("decayDelaySeconds", 5, 0, 3600);
        SHOCKWAVE_THRESHOLD = b.comment("Percent of instability from which shockwaves can go off.").defineInRange("shockwaveThreshold", 90, 1, 100);
        SHOCKWAVE_CHANCE = b.comment("Percent chance each second of a shockwave past the threshold.").defineInRange("shockwaveChance", 20, 0, 100);
        SHOCKWAVE_RADIUS = b.comment("How far a shockwave reaches, in blocks.").defineInRange("shockwaveRadius", 4, 1, 32);
        SHOCKWAVE_DAMAGE = b.comment("Damage a shockwave does to everything else in reach.").defineInRange("shockwaveDamage", 4, 0, 1000);
        SHOCKWAVE_SELF_DAMAGE = b.comment("Damage a shockwave does to her.").defineInRange("shockwaveSelfDamage", 1, 0, 1000);
        CRATER_RADIUS = b.comment("Size of the crater a shockwave leaves (gamerule instabilityCraters, and only where mobGriefing is on). 0 = none.")
                .defineInRange("craterRadius", 2, 0, 8);
        CRATER_HARDNESS = b.comment("The hardest block a crater breaks, in tenths (20 = stone and cobblestone; 5 = only dirt, sand and the like).",
                "Blocks that hold things (chests, furnaces...) and spacequake shelters are never broken.").defineInRange("craterMaxHardness", 20, 0, 500);
        b.pop();
        b.pop();

        b.comment("Formula research: a Blank Formula (found in chests), a Formula Blueprint, materials and power go into a Formula Lab,",
                "and a minigame writes the Spirit Formula. Gamerules: formulaResearch (the labs work), formulaLoot (the chests have them),",
                "researchMinigame (false = a research just takes time) and researchDifficulty (percent; 100 = normal).").push("research");
        RESEARCH_ENERGY_COST = b.comment("Power (FE) one research needs: all of it must be stored to start, and it's used up as the research goes.")
                .defineInRange("energyCost", 100_000, 0, 100_000_000);
        RESEARCH_ENERGY_CAPACITY = b.comment("Power the console stores (never less than energyCost).").defineInRange("energyCapacity", 200_000, 1, 100_000_000);
        RESEARCH_MAX_INPUT = b.comment("The most power it takes in per tick.").defineInRange("maxEnergyInput", 2_000, 1, 1_000_000);
        RESEARCH_MATERIALS = b.comment("The materials one research uses, besides the Blank Formula: \"count item\" or \"count #tag\". The lab has 4",
                "material slots, so at most 4 kinds.").defineListAllowEmpty("materials", ResearchMaterials.DEFAULT, o -> o instanceof String);
        RESEARCH_FORMULAS = b.comment("Spirit Formulas a successful research makes.").defineInRange("formulasPerResearch", 1, 1, 64);
        BLUEPRINT_USES = b.comment("Researches a Formula Blueprint lasts. 0 = it never wears out.").defineInRange("blueprintUses", 0, 0, 1000);
        FAILURE_LOSES = b.comment("What a failed research costs (its power is always gone): NOTHING, MATERIALS (the Blank Formula and the",
                "blueprint come back), MATERIALS_AND_BLANK, or EVERYTHING.").defineEnum("failureLoses", FormulaResearch.Loss.MATERIALS);
        AUTO_RESEARCH_SECONDS = b.comment("How long a research takes when gamerule researchMinigame is off (it always succeeds then).")
                .defineInRange("autoResearchSeconds", 60, 1, 3600);
        RESEARCH_TIMEOUT = b.comment("A minigame that hears nothing from its player for this long has been given up (they left, or lost connection).")
                .defineInRange("inputTimeoutSeconds", 15, 5, 300);

        FormulaWave.Rules w = FormulaWave.Rules.DEFAULT;
        b.comment("The minigame: keep the Reiryoku needle inside the drifting band. Times in ticks (20 = a second), the gauge runs 0-1000.",
                "These are for difficulty 100; gamerule researchDifficulty makes the band faster and narrower (or slower and wider).").push("minigame");
        WAVE_GOAL = b.comment("Ticks inside the band it takes to write the formula.").defineInRange("goalTicks", w.goal(), 20, 72000);
        WAVE_TIME_LIMIT = b.comment("Ticks before the research's power runs out (and it fails).").defineInRange("timeLimitTicks", w.timeLimit(), 40, 72000);
        WAVE_HEARTS = b.comment("Stability: how many slips it takes to fail.").defineInRange("hearts", w.hearts(), 1, 20);
        WAVE_HEART_TICKS = b.comment("Ticks in a row outside the band that cost a heart.").defineInRange("ticksOutsidePerHeart", w.heartTicks(), 1, 1200);
        WAVE_LOSS = b.comment("Progress lost per tick outside, in percent of a tick inside.").defineInRange("progressLossPercent", w.lossPercent(), 0, 1000);
        WAVE_BAND_WIDTH = b.comment("The band's width at the start.").defineInRange("bandWidth", w.bandWidth(), 40, 900);
        WAVE_SHRINK = b.comment("Percent narrower the band is by the end.").defineInRange("bandShrinkPercent", w.shrinkPercent(), 0, 90);
        WAVE_BAND_SPEED = b.comment("The most the band moves in a tick.").defineInRange("bandSpeed", w.bandSpeed(), 1, 100);
        WAVE_REST_MIN = b.comment("Shortest rest between the band's moves, in ticks.").defineInRange("bandRestMin", w.restMin(), 0, 400);
        WAVE_REST_MAX = b.comment("Longest rest.").defineInRange("bandRestMax", w.restMax(), 0, 400);
        WAVE_LIFT = b.comment("How hard holding the button pushes the needle up.").defineInRange("needleLift", w.lift(), 1, 50);
        WAVE_FALL = b.comment("How fast it falls when you let go.").defineInRange("needleFall", w.fall(), 1, 50);
        WAVE_MAX_SPEED = b.comment("The needle's top speed.").defineInRange("needleMaxSpeed", w.maxSpeed(), 2, 200);
        b.pop();

        b.comment("Where Blank Formulas and Formula Blueprints turn up. Each group: its loot tables (one ending in * covers every table",
                "starting with what comes before it; an empty list turns the group off) and the percent chance a chest has each.").push("loot");
        String[] groups = {"village", "ruins", "archives"};
        java.util.List<java.util.List<String>> tables = java.util.List.of(ResearchLoot.VILLAGE_TABLES, ResearchLoot.RUIN_TABLES, ResearchLoot.ARCHIVE_TABLES);
        String[] lootAbout = {"Villages.", "Temples, ruins, shipwrecks, outposts, dungeons and mineshafts.",
                "Strongholds, woodland mansions, ancient cities, end cities and trial chamber vaults."};
        for (int i = 0; i < 3; i++) {
            LOOT_TABLES[i] = b.comment(lootAbout[i]).defineListAllowEmpty(groups[i] + "Tables", tables.get(i), o -> o instanceof String);
            LOOT_BLANK[i] = b.defineInRange(groups[i] + "BlankChance", ResearchLoot.BLANK_CHANCE[i], 0, 100);
            LOOT_BLUEPRINT[i] = b.defineInRange(groups[i] + "BlueprintChance", ResearchLoot.BLUEPRINT_CHANCE[i], 0, 100);
        }
        b.pop();

        b.comment("Researching Fabricator Blueprints (pick one with the arrows in a Formula Lab): a Blank Schematic, these materials (up to 4",
                "kinds, as above) and power. Tier III blueprints also need the tier II blueprint they build on in the lab (it comes back).",
                "Only the families the Fabricator needs a blueprint for are offered (see [fabricator] freeBlueprints).").push("blueprints");
        ResearchProjects.Rules pr = ResearchProjects.Rules.DEFAULT;
        for (FabricatorRecipes.Family f : FabricatorRecipes.Family.values()) {
            BLUEPRINT_MATERIALS.put(f.id, b.comment(f.title + " (tier " + Wizards.roman(f.tier) + ").")
                    .defineListAllowEmpty(f.id + "Materials", pr.materials(f), o -> o instanceof String));
        }
        String[] tierNames = {"tier1", "tier2", "tier3"};
        for (int i = 0; i < 3; i++) {
            BLUEPRINT_ENERGY[i] = b.comment("Power (FE) a " + tierNames[i] + " blueprint research needs.").defineInRange(tierNames[i] + "Energy", pr.energy()[i], 0, 100_000_000);
            BLUEPRINT_DIFFICULTY[i] = b.comment("Its minigame's difficulty, in percent of the world's researchDifficulty.").defineInRange(tierNames[i] + "Difficulty", pr.difficulty()[i], 25, 300);
        }
        b.pop();
        b.pop();

        b.comment("The CR-Unit Fabricator: its platform (a 3x3 of iron blocks with redstone blocks in the corners, under it) and its add-ons",
                "around it on that platform. Gamerule fabricatorBlueprints (false = no recipe needs a blueprint).").push("fabricator");
        FabricatorRecipes.Rules fr = FabricatorRecipes.Rules.DEFAULT;
        FAB_CAPACITY = b.comment("Power the Fabricator stores (FE).").defineInRange("energyCapacity", fr.energyCapacity(), 1000, 100_000_000);
        FAB_INPUT = b.comment("The most power it takes in per tick.").defineInRange("maxEnergyInput", fr.maxInput(), 1, 1_000_000);
        for (int i = 0; i < 3; i++) {
            FAB_SECONDS[i] = b.comment("Seconds a tier " + Wizards.roman(i + 1) + " craft takes (modules, coils, the License and the blade: half).")
                    .defineInRange("craftSecondsTier" + (i + 1), fr.craftSeconds()[i], 1, 3600);
            FAB_FE[i] = b.comment("Power a tier " + Wizards.roman(i + 1) + " craft uses each tick (it waits while there's too little).")
                    .defineInRange("fePerTickTier" + (i + 1), fr.fePerTick()[i], 0, 100_000);
        }
        FAB_ARM_PERCENT = b.comment("Percent of the time each Assembly Arm takes off (the power stays the same in all).").defineInRange("armSpeedPercent", fr.armPercent(), 0, 45);
        FAB_MAX_ARMS = b.comment("How many Assembly Arms count.").defineInRange("maxArms", fr.maxArms(), 0, 8);
        FAB_FREE = b.comment("The recipe families that need no blueprint: mk1_suit, basic_weapons, license, modules_1, mk2_suit, modules_2,",
                "sniper, mk3_suit, modules_3, blaster. The others need theirs, researched in a Formula Lab.")
                .defineListAllowEmpty("freeBlueprints", FabricatorRecipes.FREE, o -> o instanceof String);
        FAB_BLUEPRINT_USES = b.comment("Crafts a Fabricator Blueprint lasts. 0 = it never wears out.").defineInRange("blueprintUses", fr.blueprintUses(), 0, 1000);
        b.pop();

        // ---- [wizard]: everything about Wizards, CR-Units, modules, heat, the weapons and the techniques
        Wizards.Rules d = Wizards.Rules.DEFAULT;
        b.comment("Wizards: players who took a Realizer License and fight in a CR-Unit instead of with spirit powers (never both).",
                "Gamerules, per world: wizardProgression (false = every Wizard has every level's bandwidth and every technique at once;",
                "never the equipment), wizardXpMultiplier, realizerHeat (false = no heat), wizardFlight, realizerLicenses.").push("wizard");
        WIZARD_OFF_MAXES = b.comment("With wizardProgression off: every upgrade at its top rank too (false = none).").define("offMaxesUpgrades", d.offMaxesUpgrades());
        RESIGN_KEEPS = b.comment("A Wizard who resigns keeps her level and tree, should she take a License again.").define("resignKeepsProgress", true);

        Wizards.Leveling l = d.leveling();
        b.comment("Levels and experience: Wizards learn by fighting with Realizer weapons, using techniques, and taking hits on their Territory.").push("leveling");
        W_MAX_LEVEL = b.comment("The highest level.").defineInRange("maxLevel", l.maxLevel(), 2, 1000);
        W_XP_BASE = b.comment("Experience from level 1 to 2.").defineInRange("xpBase", l.xpBase(), 1, 1_000_000);
        W_XP_PER_LEVEL = b.comment("How much more each further level needs.").defineInRange("xpPerLevel", l.xpPerLevel(), 0, 1_000_000);
        W_XP_DAMAGE = b.comment("Experience per point of damage dealt with a Realizer weapon (to hostile mobs and spirits).").defineInRange("xpPerDamage", l.xpPerDamage(), 0, 10_000);
        W_XP_KILL = b.comment("Experience for a kill with one.").defineInRange("xpPerKill", l.xpPerKill(), 0, 100_000);
        W_XP_SPIRIT_KILL = b.comment("Experience for defeating a spirit with one.").defineInRange("xpPerSpiritKill", l.xpPerSpiritKill(), 0, 100_000);
        W_XP_TECHNIQUE = b.comment("Experience for each technique used.").defineInRange("xpPerTechnique", l.xpPerTechnique(), 0, 10_000);
        W_XP_ABSORBED = b.comment("Experience per point of damage the Territory absorbs.").defineInRange("xpPerAbsorbed", l.xpPerAbsorbed(), 0, 10_000);
        WIZARD_XP_CREATIVE = b.comment("Whether creative players earn experience.").define("xpInCreative", l.xpInCreative());
        W_POINTS = b.comment("Points for each level.").defineInRange("pointsPerLevel", l.pointsPerLevel(), 0, 100);
        W_BONUS_EVERY = b.comment("One extra point every this many levels (0 = never).").defineInRange("bonusPointEvery", l.bonusPointEvery(), 0, 1000);
        b.pop();

        Wizards.TreeRules t = d.tree();
        b.comment("The Wizard Tree: techniques open up in a set order (Emergency Vent, Thruster Burst, Scanner Pulse, Territory Bind,",
                "Overdrive, Territory Crush), each needing a level and points; upgrades are bought rank by rank.").push("tree");
        W_START_TECH = b.comment("Techniques every Wizard knows from the start.").defineInRange("startingTechniques", t.startingTechniques(), 1, 6);
        W_FIRST_LEVEL = b.comment("The level the first technique to learn needs.").defineInRange("firstTechniqueLevel", t.firstLevel(), 1, 1000);
        W_LAST_LEVEL = b.comment("The level the last needs (the others are spread up to it).").defineInRange("lastTechniqueLevel", t.lastLevel(), 1, 1000);
        W_COST_MIN = b.comment("Points the first technique to learn costs.").defineInRange("techniqueCostMin", t.costMin(), 0, 100);
        W_COST_MAX = b.comment("Points the last costs.").defineInRange("techniqueCostMax", t.costMax(), 0, 100);
        W_MAX_RANK = b.comment("Ranks in each upgrade.").defineInRange("maxRank", t.maxRank(), 1, 100);
        W_RANK_COST = b.comment("Points per rank.").defineInRange("rankCost", t.rankCost(), 0, 100);
        String[] branches = {"capacity", "cooling", "tolerance", "territory", "firepower", "mobility"};
        String[] branchAbout = {"Realizer Capacity: bandwidth per rank.", "Heat Sinks: percent more cooling (suit and weapons) per rank.",
                "Heat Tolerance: percent more heat the suit holds per rank.", "Territory: percent stronger Territory per rank.",
                "Firepower: percent more Realizer weapon damage per rank.", "Thrusters: percent faster flight per rank."};
        for (int i = 0; i < 6; i++) W_PER_RANK[i] = b.comment(branchAbout[i]).defineInRange(branches[i] + "PerRank", t.perRank()[i], 0, 100);
        b.pop();

        Wizards.Bandwidth bw = d.bandwidth();
        b.comment("Realizer Bandwidth: a Wizard runs the smaller of what her CR-Unit can run (its Wiring Suit, its other pieces, its coils)",
                "and what she can handle (her level and Realizer Capacity ranks). Each module costs bandwidth; one of each kind at most.").push("bandwidth");
        BASE_CAPACITY = b.comment("What a level-1 Wizard can handle.").defineInRange("baseCapacity", bw.baseCapacity(), 0, 1000);
        CAPACITY_PER_LEVEL = b.comment("What each level adds, in tenths (5 = one more every two levels).").defineInRange("capacityPerLevelTenths", bw.perLevelTenths(), 0, 1000);
        String[] models = {"mk1", "mk2", "mk3", "dem2", "dem3"};
        for (int i = 0; i < Wizards.MODELS; i++) {
            String mk = models[i], name = Wizards.modelName(i + 1);
            SUIT_BW[i] = b.comment("What a " + name + " Wiring Suit (the chest piece) runs.").defineInRange(mk + "SuitBandwidth", bw.suit()[i], 0, 1000);
            PIECE_BW[i] = b.comment("What each other " + name + " piece worn adds.").defineInRange(mk + "PieceBandwidth", bw.piece()[i], 0, 1000);
            MAX_COILS[i] = b.comment("Bandwidth Coils a " + name + " Wiring Suit takes.").defineInRange(mk + "MaxCoils", bw.maxCoils()[i], 0, 64);
        }
        COIL_BANDWIDTH = b.comment("What one Bandwidth Coil adds.").defineInRange("coilBandwidth", bw.coil(), 0, 1000);
        for (Wizards.Kind k : Wizards.Kind.values()) {
            for (int tier = 1; tier <= 3; tier++) {
                MODULE_COST[k.ordinal() * 3 + tier - 1] = b.comment(k.title + " " + Wizards.roman(tier) + ": its bandwidth.")
                        .defineInRange(k.id + "Cost" + Wizards.roman(tier), bw.cost()[k.ordinal() * 3 + tier - 1], 0, 1000);
            }
        }
        RECALIBRATE = b.comment("Seconds the modules are off after the loadout changes.").defineInRange("recalibrateSeconds", bw.recalibrateTicks() / 20, 0, 600);
        b.pop();

        Wizards.HeatRules h = d.heat();
        b.comment("Heat, in points: a CR-Unit holds maxHeat (Heat Tolerance adds to it), a weapon 100. At the top it locks out until it has",
                "cooled to its resume point: the suit's modules shut down (the flight cuts out), the weapon stops firing.",
                "Creative players don't heat up. Gamerule realizerHeat false: no heat at all.").push("heat");
        MAX_HEAT = b.comment("Heat a CR-Unit holds.").defineInRange("maxHeat", h.maxHeat(), 1, 100_000);
        COOL_PER_SECOND = b.comment("Heat it sheds each second.").defineInRange("coolPerSecond", h.coolPerSecond(), 0, 100_000);
        ACTIVE_COOL = b.comment("Percent of that it sheds while working hard (flying, or heat added in the last coolDelayTicks).").defineInRange("activeCoolingPercent", h.activeCoolPercent(), 0, 100);
        COOL_DELAY = b.comment("Ticks after heat is added that the suit still counts as working hard.").defineInRange("coolDelayTicks", h.recentTicks(), 0, 1200);
        RESUME = b.comment("A locked-out suit runs again once it's down to this percent.").defineInRange("resumePercent", h.resumePercent(), 0, 99);
        for (int i = 0; i < 3; i++) FLIGHT_HEAT[i] = b.comment("Heat a second of flying adds, Flight Thrusters " + Wizards.roman(i + 1) + ".")
                .defineInRange("flightHeat" + Wizards.roman(i + 1), h.flightHeat()[i], 0, 10_000);
        TERRITORY_HEAT = b.comment("Heat per point of damage the Territory absorbs.").defineInRange("territoryHeatPerDamage", h.territoryHeat(), 0, 10_000);
        SLOW_FALL = b.comment("A suit that cuts out (or vents) in the air gives slow falling until its wearer lands.").define("lockoutSlowFall", h.slowFall());
        WEAPON_RESUME = b.comment("An overheated weapon fires again once it's down to this percent.").defineInRange("weaponResumePercent", h.weaponResumePercent(), 0, 99);
        b.pop();

        Wizards.Modules m = d.modules();
        b.comment("What the modules do, tier I, II, III.").push("modules");
        for (int i = 0; i < 3; i++) {
            String r = Wizards.roman(i + 1);
            FLIGHT_SPEED[i] = b.comment("Flight Thrusters " + r + ": flying speed in hundredths (5 = a creative player's).").defineInRange("flightSpeed" + r, m.flightSpeed()[i], 1, 100);
            SHIELD[i] = b.comment("Territory Shielding " + r + ": damage it absorbs before it's down.").defineInRange("territoryShield" + r, m.shield()[i], 0, 10_000);
            REGEN[i] = b.comment("...what it gets back each second, in tenths of a point.").defineInRange("territoryRegenTenths" + r, m.regen()[i], 0, 10_000);
            OC_DAMAGE[i] = b.comment("Weapon Overclock " + r + ": percent more weapon damage.").defineInRange("overclockDamage" + r, m.overclockDamage()[i], 0, 1000);
            OC_SPEED[i] = b.comment("...percent shorter cooldowns.").defineInRange("overclockCooldown" + r, m.overclockSpeed()[i], 0, 90);
            OC_HEAT[i] = b.comment("...percent more heat per shot.").defineInRange("overclockHeat" + r, m.overclockHeat()[i], 0, 1000);
            SCAN_RANGE[i] = b.comment("Reiryoku Scanner " + r + ": how far it reaches, in blocks.").defineInRange("scannerRange" + r, m.scannerRange()[i], 1, 256);
        }
        SHIELD_DELAY = b.comment("Seconds without a hit before the Territory starts coming back.").defineInRange("territoryDelaySeconds", m.shieldDelay(), 0, 600);
        b.pop();

        Wizards.Weapons wp = d.weapons();
        b.comment("The Realizer weapons. Damage in tenths (the missile launcher's: its explosion's power; the laser blade's is its attack",
                "damage, 9). Heat per shot (a blade: per hit) out of 100, and the heat it sheds each second.").push("weapons");
        String[] weapons = {"rifle", "missile", "blade", "sniper", "blaster"};
        for (int i = 0; i < 5; i++) {
            if (i == Wizards.Weapon.BLADE.ordinal()) {
                WEAPON_DAMAGE[i] = null;
                WEAPON_COOLDOWN[i] = null;
            } else {
                WEAPON_DAMAGE[i] = b.defineInRange(weapons[i] + "Damage", wp.damage()[i], 0, 100_000);
                WEAPON_COOLDOWN[i] = b.defineInRange(weapons[i] + "CooldownTicks", wp.cooldown()[i], 0, 1200);
            }
            WEAPON_HEAT[i] = b.defineInRange(weapons[i] + "Heat", wp.heat()[i], 0, 100);
            WEAPON_COOL[i] = b.defineInRange(weapons[i] + "CoolingPerSecond", wp.cool()[i], 0, 10_000);
        }
        b.pop();

        Wizards.Techniques tq = d.techniques();
        b.comment("The techniques: the heat each adds to the suit and its recharge in seconds, and what each does.").push("techniques");
        String[] techs = {"vent", "burst", "pulse", "bind", "overdrive", "crush"};
        for (int i = 0; i < 6; i++) {
            TECH_HEAT[i] = b.defineInRange(techs[i] + "Heat", tq.heat()[i], 0, 10_000);
            TECH_COOLDOWN[i] = b.defineInRange(techs[i] + "CooldownSeconds", tq.cooldown()[i], 0, 3600);
        }
        VENT_PERCENT = b.comment("Emergency Vent: percent of the top heat it dumps.").defineInRange("ventPercent", tq.ventPercent(), 0, 100);
        VENT_SECONDS = b.comment("...seconds the modules are off while it vents.").defineInRange("ventSeconds", tq.ventSeconds(), 0, 60);
        BURST_POWER = b.comment("Thruster Burst: its speed, in tenths of a block a tick.").defineInRange("burstPower", tq.burstPower(), 1, 100);
        PULSE_RADIUS = b.comment("Scanner Pulse: how far, in blocks.").defineInRange("pulseRadius", tq.pulseRadius(), 1, 256);
        PULSE_SECONDS = b.comment("...seconds what it finds glows.").defineInRange("pulseSeconds", tq.pulseSeconds(), 1, 600);
        BIND_RADIUS = b.comment("Territory Bind: how far.").defineInRange("bindRadius", tq.bindRadius(), 1, 64);
        BIND_SECONDS = b.comment("...seconds they're held.").defineInRange("bindSeconds", tq.bindSeconds(), 1, 60);
        OVERDRIVE_SECONDS = b.comment("Overdrive: seconds of weapons that make no heat.").defineInRange("overdriveSeconds", tq.overdriveSeconds(), 1, 600);
        OVERDRIVE_DAMAGE = b.comment("...percent more weapon damage.").defineInRange("overdriveDamagePercent", tq.overdriveDamage(), 0, 1000);
        OVERDRIVE_AFTER = b.comment("...heat the suit takes when it ends.").defineInRange("overdriveAfterHeat", tq.overdriveAfterHeat(), 0, 10_000);
        CRUSH_RADIUS = b.comment("Territory Crush: how far.").defineInRange("crushRadius", tq.crushRadius(), 1, 64);
        CRUSH_DAMAGE = b.comment("...its damage.").defineInRange("crushDamage", tq.crushDamage(), 0, 10_000);
        b.pop();

        Wizards.Dem dm = d.dem();
        b.comment("DEM Industries' CR-Units (DEM Mk II and Mk III): more bandwidth (see [wizard.bandwidth] dem2..., dem3...), and while a Wizard",
                "wears a DEM Wiring Suit her Realizer hits harder, but the suit runs hot.").push("dem");
        DEM_DAMAGE = b.comment("Percent more Realizer weapon damage.").defineInRange("damagePercent", dm.damagePercent(), 0, 1000);
        DEM_COOLING = b.comment("Percent of the usual cooling the suit sheds heat at (100 = like any other).").defineInRange("coolingPercent", dm.coolingPercent(), 0, 1000);
        b.pop();
        b.pop();

        // ---- raw Reiryoku: fissures, the Fissure Extractor, the containers, the ritual, spacequakes
        Reiryoku.Rules rr = Reiryoku.Rules.DEFAULT;
        b.comment("Raw Reiryoku: drawn from fissures by a Fissure Extractor into Reiryoku Containers. Full containers start the spacequake ritual,",
                "and the Fabricator's Mk II, Mk III and DEM pieces take them.").push("reiryoku");
        CONTAINER_CAPACITY = b.comment("Reiryoku one container holds.").defineInRange("containerCapacity", rr.containerCapacity(), 1, 1_000_000);
        SUIT_REIRYOKU = b.comment("How full each container in a Fabricator recipe must be (it's taken out, and the empty container stays in the grid).",
                "0 = an empty container will do.").defineInRange("suitReiryokuPerContainer", rr.suitPerContainer(), 0, 1_000_000);
        b.pop();

        Reiryoku.FissureRules fr2 = rr.fissures();
        b.comment("Fissures: rare glowing cracks on the surface that hold raw Reiryoku and refill over time (gamerule fissureRecharge).",
                "Spacequakes can leave one where they strike ([spacequakes] fissureChance).").push("fissures");
        FISSURE_GENERATE = b.comment("Whether new chunks get fissures.").define("generate", fr2.generate());
        FISSURE_RARITY = b.comment("One fissure in this many chunks, on average.").defineInRange("rarity", fr2.rarity(), 1, 100_000);
        FISSURE_MIN = b.comment("The least Reiryoku a fissure holds (each one's is rolled between these).").defineInRange("capacityMin", fr2.capacityMin(), 1, 10_000_000);
        FISSURE_MAX = b.comment("The most.").defineInRange("capacityMax", fr2.capacityMax(), 1, 10_000_000);
        FISSURE_RECHARGE = b.comment("Reiryoku a fissure gets back each Minecraft day (20 minutes), loaded or not.").defineInRange("rechargePerDay", fr2.rechargePerDay(), 0, 10_000_000);
        b.pop();

        Reiryoku.ExtractorRules er = rr.extractor();
        b.comment("The Fissure Extractor: on top of a fissure, with 8 Extractor Casings around the fissure at its height.").push("extractor");
        EXTRACT_PER_SECOND = b.comment("Reiryoku it draws each second.").defineInRange("perSecond", er.perSecond(), 1, 1_000_000);
        EXTRACT_FE = b.comment("Power it uses each tick while it draws (0 = it needs none).").defineInRange("energyPerTick", er.fePerTick(), 0, 100_000);
        EXTRACT_CAPACITY = b.comment("Power it holds.").defineInRange("energyCapacity", er.energyCapacity(), 1, 100_000_000);
        EXTRACT_INPUT = b.comment("The most power it takes in a tick.").defineInRange("maxEnergyInput", er.maxInput(), 1, 1_000_000);
        b.pop();

        Reiryoku.RitualRules rt = rr.ritual();
        b.comment("The spacequake ritual: a Blank Ritual with full Reiryoku Containers on the 8 spots two blocks out, and a Spirit Formula used on it.",
                "Gamerule spacequakeRituals (false = it doesn't work).").push("ritual");
        RITUAL_CONTAINERS = b.comment("Full containers it needs (1 to 8).").defineInRange("containers", rt.containers(), 1, 8);
        RITUAL_PER_CONTAINER = b.comment("Reiryoku it takes from each (at most a container's capacity).").defineInRange("reiryokuPerContainer", rt.perContainer(), 0, 1_000_000);
        RITUAL_CLEAR_RADIUS = b.comment("No other player may be this close (0 = anyone may be).").defineInRange("clearRadius", rt.clearRadius(), 0, 1000);
        RITUAL_COOLDOWN = b.comment("Real minutes before the same player can start another (0 = none).").defineInRange("cooldownMinutes", rt.cooldownMinutes(), 0, 100_000);
        b.pop();

        Reiryoku.QuakeRules qr = rr.quakes();
        b.comment("Spacequakes: a countdown, a crater unless a Spacequake Shelter is near (gamerule spacequakeCraters), a random spirit, and an AST squad.").push("spacequakes");
        QUAKE_COUNTDOWN = b.comment("Seconds of warning.").defineInRange("countdownSeconds", qr.countdownSeconds(), 5, 3600);
        QUAKE_CRATER = b.comment("The crater's radius.").defineInRange("craterRadius", qr.craterRadius(), 1, 60);
        QUAKE_SQUAD = b.comment("AST Wizards who come for the spirit.").defineInRange("astSquadSize", qr.squadSize(), 0, 16);
        QUAKE_FISSURE_CHANCE = b.comment("Percent chance a spacequake leaves a fissure where it struck.").defineInRange("fissureChance", qr.fissureChance(), 0, 100);
        QUAKE_SPIRITS = b.comment("The spirits a spacequake can bring (one at random): " + String.join(", ", Reiryoku.SPIRITS) + ".")
                .defineListAllowEmpty("spirits", qr.spirits(), o -> o instanceof String str && Reiryoku.SPIRITS.contains(str));
        b.pop();

        // ---- AST and DEM: crashed ships, the Bandersnatch, restoring blueprints, quality, prototypes
        Salvage.ShipRules sr = Salvage.ShipRules.DEFAULT;
        b.comment("Crashed DEM ships: wrecks dug into the ground, guarded by Bandersnatch, with cargo crates in their holds.",
                "Gamerules demShips (false = no new ones), shipGuards (false = no guards, every crate opens) and directBlueprints",
                "(true = finished blueprints and Prototype Schematics in the crates: no restoring, no research).").push("ships");
        SHIP_GENERATE = b.comment("Whether new chunks get ships.").define("generate", sr.generate());
        SHIP_RARITY = b.comment("One ship in this many chunks, on average.").defineInRange("rarity", sr.rarity(), 1, 100_000);
        SHIP_MIN_LENGTH = b.comment("The shortest hull, in blocks (11 to 25).").defineInRange("minLength", sr.minLength(), 11, 25);
        SHIP_MAX_LENGTH = b.comment("The longest.").defineInRange("maxLength", sr.maxLength(), 11, 25);
        SHIP_GUARDS = b.comment("Bandersnatch in each wave of a ship's guard (0 = none: the crates open).").defineInRange("guardsPerWave", sr.guards(), 0, 12);
        SHIP_WAVES = b.comment("Waves to beat before the crates open (0 = none).").defineInRange("waves", sr.waves(), 0, 20);
        SHIP_GUARD_RANGE = b.comment("How close a player (not in creative) comes before the guard launches, in blocks.").defineInRange("guardRange", sr.guardRange(), 8, 64);
        SHIP_CRATES = b.comment("Cargo crates aboard a ship.").defineInRange("crates", sr.crates(), 0, 8);
        b.pop();

        Salvage.LootRules lr = Salvage.LootRules.DEFAULT;
        b.comment("What a cargo crate holds: it draws this many times, each draw one kind by weight (0 = never).").push("cargo");
        CARGO_ROLLS = b.comment("Draws per crate.").defineInRange("draws", lr.rolls(), 0, 27);
        CARGO_BLUEPRINT_WEIGHT = b.comment("A damaged Fabricator Blueprint (with directBlueprints: a finished one).").defineInRange("blueprintWeight", lr.blueprintWeight(), 0, 1000);
        CARGO_LOGBOOK_WEIGHT = b.comment("A DEM logbook with clues to a prototype part's code (with directBlueprints: that part's Prototype Schematic).",
                "None while gamerule prototypeResearch is false.").defineInRange("logbookWeight", lr.logbookWeight(), 0, 1000);
        CARGO_SALVAGE_WEIGHT = b.comment("Bandersnatch Plating (1 to 3), or a Bandersnatch Core (1 in 4).").defineInRange("salvageWeight", lr.salvageWeight(), 0, 1000);
        CARGO_SUPPLIES_WEIGHT = b.comment("One of the supplies below.").defineInRange("suppliesWeight", lr.suppliesWeight(), 0, 1000);
        CARGO_DAMAGE_MIN = b.comment("The least damage a damaged blueprint has, in percent (5 to 95).").defineInRange("damageMin", lr.damageMin(), 5, 95);
        CARGO_DAMAGE_MAX = b.comment("The most.").defineInRange("damageMax", lr.damageMax(), 5, 95);
        CARGO_FAMILIES = b.comment("The Fabricator Blueprint families a wreck can hold: " + familyIds() + ".")
                .defineListAllowEmpty("families", lr.families(), o -> o instanceof String str && FabricatorRecipes.Family.of(str) != null);
        CARGO_SUPPLIES = b.comment("Supplies, as \"count item_id\" (one picked per supplies draw).")
                .defineListAllowEmpty("supplies", lr.supplies(), o -> o instanceof String);
        b.pop();

        Salvage.BandersnatchRules br = Salvage.BandersnatchRules.DEFAULT;
        b.comment("The Bandersnatch: DEM's unmanned Wizard units that guard the wrecks. Damage is in tenths (50 = 5 damage, 2.5 hearts).").push("bandersnatch");
        BS_HEALTH = b.comment("Health.").defineInRange("health", br.health(), 1, 2000);
        BS_ARMOR = b.comment("Armor.").defineInRange("armor", br.armor(), 0, 30);
        BS_LASER = b.comment("A laser bolt's damage, in tenths.").defineInRange("laserDamage", br.laserDamage(), 0, 1000);
        BS_BLADE = b.comment("Its blade's damage, in tenths.").defineInRange("bladeDamage", br.bladeDamage(), 0, 1000);
        BS_SHIELD = b.comment("Its Territory: damage it soaks up before the unit takes any, in tenths (0 = none).").defineInRange("territory", br.shield(), 0, 10_000);
        BS_SHIELD_REGEN = b.comment("What the Territory gets back each second, in tenths.").defineInRange("territoryRegen", br.shieldRegen(), 0, 10_000);
        BS_SHIELD_DELAY = b.comment("Seconds without a hit before it comes back.").defineInRange("territoryDelay", br.shieldDelay(), 0, 600);
        BS_FIRE_TICKS = b.comment("Ticks between its laser shots.").defineInRange("fireTicks", br.fireTicks(), 5, 600);
        BS_KEEP_AWAY = b.comment("How far it likes to stay from its target, in blocks.").defineInRange("keepAway", br.keepAway(), 3, 24);
        b.pop();

        Salvage.RestoreRules rs = Salvage.RestoreRules.DEFAULT;
        b.comment("The Blueprint Restorer: a console on a 3x3 floor of Restorer Frames, a Holo Emitter on each side. It runs on power (FE).",
                "A restoration's circuit puzzle scores 0-100%; the score shifts the quality's odds ([quality] scoreShift).",
                "Gamerule restoreMinigame false: no puzzle, every restoration scores autoScore.").push("restorer");
        RESTORE_CAPACITY = b.comment("Power it holds.").defineInRange("energyCapacity", rs.energyCapacity(), 1, 100_000_000);
        RESTORE_INPUT = b.comment("The most power it takes in a tick.").defineInRange("maxEnergyInput", rs.maxInput(), 1, 1_000_000);
        RESTORE_FE = b.comment("Power a restoration uses each tick (the clock stops while it's short).").defineInRange("energyPerTick", rs.fePerTick(), 0, 100_000);
        RESTORE_BASE_SECONDS = b.comment("Seconds a restoration has.").defineInRange("baseSeconds", rs.baseSeconds(), 5, 3600);
        RESTORE_PER_TEN = b.comment("More seconds for each 10% of damage.").defineInRange("secondsPerTenDamage", rs.secondsPerTenDamage(), 0, 600);
        RESTORE_WIDTH = b.comment("The circuit's width, in tiles (3 to " + RestorePuzzle.MAX_W + ").").defineInRange("circuitWidth", rs.width(), 3, RestorePuzzle.MAX_W);
        RESTORE_HEIGHT = b.comment("Its height (3 to " + RestorePuzzle.MAX_H + ").").defineInRange("circuitHeight", rs.height(), 3, RestorePuzzle.MAX_H);
        RESTORE_MIN_SCORE = b.comment("A restoration scoring less fails (0 = none fail).").defineInRange("minScore", rs.minScore(), 0, 100);
        RESTORE_FAILURE_DAMAGE = b.comment("Damage a failure adds to the blueprint (at 100% it crumbles).").defineInRange("failureDamage", rs.failureDamage(), 0, 100);
        RESTORE_AUTO_SCORE = b.comment("The score every restoration gets with gamerule restoreMinigame false (and a found blueprint's, with directBlueprints).")
                .defineInRange("autoScore", rs.autoScore(), 0, 100);
        b.pop();

        Salvage.QualityRules qq = Salvage.QualityRules.DEFAULT;
        String[] qn = {"common", "uncommon", "rare", "epic", "legendary"};
        b.comment("Blueprint quality: Common to Legendary. What the Fabricator makes with a blueprint takes its quality: CR-Unit pieces more armor and",
                "toughness (a Wiring Suit also more bandwidth), Realizer weapons more damage, module crafts a chance of a second module (twice the bonus).",
                "Gamerule blueprintQuality false: no bonus from any quality.").push("quality");
        for (int i = 0; i < 5; i++) {
            QUALITY_WEIGHT[i] = b.comment("How likely " + qn[i] + " is (a weight).").defineInRange(qn[i] + "Weight", qq.weights()[i], 0, 10_000);
            QUALITY_BONUS[i] = b.comment("Its bonus, in percent.").defineInRange(qn[i] + "Bonus", qq.bonus()[i], 0, 500);
        }
        QUALITY_SCORE_SHIFT = b.comment("How much a restoration's score favours the better qualities (0 = not at all; 100 = a perfect score makes Legendary",
                "five times as likely).").defineInRange("scoreShift", qq.scoreShift(), 0, 1000);
        b.pop();

        Prototypes.StatRules pst = Prototypes.StatRules.DEFAULT;
        b.comment("Prototypes: the players' own weapons and CR-Unit modules, designed from parts in a Prototype Workshop. Its parts' numbers are scaled by these.",
                "Gamerule prototypeResearch false: every part is known from the start.").push("prototypes");
        PROTO_DAMAGE = b.comment("Prototype weapons' damage, in percent.").defineInRange("damagePercent", pst.damagePercent(), 1, 1000);
        PROTO_COOLDOWN = b.comment("Their time between shots, in percent.").defineInRange("cooldownPercent", pst.cooldownPercent(), 10, 1000);
        PROTO_HEAT = b.comment("Their heat a shot, in percent.").defineInRange("heatPercent", pst.heatPercent(), 0, 1000);
        PROTO_EFFECT = b.comment("Prototype modules' effect, in percent.").defineInRange("effectPercent", pst.effectPercent(), 10, 1000);

        Prototypes.CodeRules cr = Prototypes.CodeRules.DEFAULT;
        b.comment("Research: each part that isn't basic has a hidden code in each world (from its seed). A test of a guess says how many elements",
                "are right and in the right place, and how many are right but in the wrong place. Logbooks from the wrecks hold true clues.").push("research");
        CODE_LENGTH = b.comment("Elements in a code (3 to 6).").defineInRange("codeLength", cr.length(), 3, 6);
        CODE_ELEMENTS = b.comment("Kinds of element (4 to 8: " + String.join(", ", Prototypes.ELEMENTS) + ").").defineInRange("elements", cr.elements(), 4, 8);
        CODE_REPEATS = b.comment("Whether an element can appear more than once in a code.").define("repeats", cr.repeats());
        CODE_TEST_ENERGY = b.comment("Power one test uses (each Research Analyzer after the first takes off [workshop] analyzerPercent).").defineInRange("testEnergy", cr.testEnergy(), 0, 10_000_000);
        CODE_TEST_MATERIALS = b.comment("What one test uses, from the player's inventory (\"count item_id\").").defineListAllowEmpty("testMaterials", cr.testMaterials(), o -> o instanceof String);
        CODE_CLUES = b.comment("True clues in each logbook.").defineInRange("cluesPerLogbook", cr.clues(), 1, 10);
        CODE_HISTORY = b.comment("Tests a player keeps to look back on, for each part.").defineInRange("testsKept", cr.history(), 1, 50);
        b.pop();

        WorkshopShape.Rules wr = WorkshopShape.Rules.DEFAULT;
        b.comment("The Prototype Workshop: a rectangle of Workshop Plating, the Workshop Controller standing on it, and modules anywhere else on it",
                "(Prototype Assembler, Research Analyzer, Capacitor Bank, Fusion Forge). Power goes into the controller.").push("workshop");
        WS_MIN = b.comment("The floor's smallest side.").defineInRange("minSize", wr.minSize(), 2, 16);
        WS_MAX = b.comment("Its largest side.").defineInRange("maxSize", wr.maxSize(), 2, 16);
        WS_MAX_EACH = b.comment("The most modules of one kind that count.").defineInRange("maxEach", wr.maxEach(), 1, 64);
        WS_BASE_ENERGY = b.comment("Power the Workshop holds with no Capacitor Bank.").defineInRange("baseEnergy", wr.baseEnergy(), 1, 100_000_000);
        WS_CAPACITOR = b.comment("Power each Capacitor Bank adds.").defineInRange("capacitorEnergy", wr.capacitorEnergy(), 0, 100_000_000);
        WS_INPUT = b.comment("The most power it takes in a tick.").defineInRange("maxEnergyInput", wr.maxInput(), 1, 1_000_000);
        WS_BUILD_SECONDS = b.comment("A build's seconds with one Assembler (each part adds a quarter).").defineInRange("buildSeconds", wr.buildSeconds(), 1, 3600);
        WS_BUILD_FE = b.comment("Power a build uses each tick (it waits while it's short).").defineInRange("buildEnergyPerTick", wr.buildFePerTick(), 0, 100_000);
        WS_ASSEMBLER = b.comment("How much faster each Assembler after the first builds, in percent.").defineInRange("assemblerPercent", wr.assemblerPercent(), 0, 1000);
        WS_ANALYZER = b.comment("How much cheaper each Analyzer after the first makes a test, in percent (a test always costs at least a quarter).")
                .defineInRange("analyzerPercent", wr.analyzerPercent(), 0, 100);
        b.pop();

        b.comment("What each part costs to build into a prototype (\"count item_id\"; a design costs the sum of its parts).").push("materials");
        java.util.Map<String, java.util.List<String>> pm = Prototypes.defaultMaterials();
        for (Prototypes.Part part : Prototypes.Part.values()) {
            PART_MATERIALS.put(part.id, b.comment(part.title + " (" + part.slot.title.toLowerCase(java.util.Locale.ROOT) + (part.basic ? ", basic" : "")
                    + (part.forge ? ", needs a Fusion Forge" : "") + ").").defineListAllowEmpty(part.id, pm.getOrDefault(part.id, java.util.List.of()), o -> o instanceof String));
        }
        b.pop();
        b.pop();   // end of [prototypes]

        b.comment("Power: solar panels, geysers and geothermal plants, battery banks, cables and pipes, the electrolyzer and chemical processor,",
                "fuel cell stacks, military RTGs, perimeter pylons, orbital relays and the fusion reactor. Gamerules: powerFailures (fuel cells rupture",
                "and fusion reactors melt down when neglected; false: they shut down safely), geysers, geyserEruptions, perimeterPylons, orbitalRelays.").push("power");
        EXPLOSIONS_BREAK_BLOCKS = b.comment("Whether a ruptured fuel cell stack's or a melted-down reactor's explosion breaks blocks.").define("explosionsBreakBlocks", true);

        Power.SolarRules solR = Power.SolarRules.DEFAULT;
        b.comment("Solar panels: power from the sun, the most at noon under a clear sky, none at night, under a roof, or without a sun.").push("solar");
        SOLAR_BASIC = b.comment("A Solar Panel's FE/t at noon.").defineInRange("basicPeak", solR.basicPeak(), 0, 100_000);
        SOLAR_ADVANCED = b.comment("An Advanced Solar Panel's.").defineInRange("advancedPeak", solR.advancedPeak(), 0, 100_000);
        SOLAR_RAIN = b.comment("What's left in the rain, in percent.").defineInRange("rainPercent", solR.rainPercent(), 0, 100);
        SOLAR_THUNDER = b.comment("...in a thunderstorm.").defineInRange("thunderPercent", solR.thunderPercent(), 0, 100);
        SOLAR_BASIC_CAP = b.comment("Power a Solar Panel holds.").defineInRange("basicCapacity", solR.basicCapacity(), 1, 100_000_000);
        SOLAR_ADVANCED_CAP = b.comment("...an Advanced one.").defineInRange("advancedCapacity", solR.advancedCapacity(), 1, 100_000_000);
        b.pop();

        Power.GeyserRules geyR = Power.GeyserRules.DEFAULT;
        b.comment("Geysers: clusters of vents deep underground, in new chunks of the overworld (gamerule geysers). Wild ones erupt now and then",
                "(gamerule geyserEruptions); a Geothermal Turbine on top caps one.").push("geysers");
        GEYSERS_GENERATE = b.comment("Whether new chunks get geysers.").define("generate", geyR.generate());
        GEYSERS_RARITY = b.comment("One cluster in this many chunks, on average.").defineInRange("rarity", geyR.rarity(), 1, 100_000);
        GEYSERS_MIN_VENTS = b.comment("The fewest vents in a cluster.").defineInRange("minVents", geyR.minVents(), 1, 12);
        GEYSERS_MAX_VENTS = b.comment("The most.").defineInRange("maxVents", geyR.maxVents(), 1, 12);
        GEYSERS_SPREAD = b.comment("How far from a cluster's middle a vent can be, in blocks.").defineInRange("spread", geyR.spread(), 4, 12);
        GEYSERS_MIN_Y = b.comment("The lowest a cluster can be.").defineInRange("minY", geyR.minY(), -60, 300);
        GEYSERS_MAX_Y = b.comment("The highest (it's always at least 8 blocks under the surface).").defineInRange("maxY", geyR.maxY(), -60, 300);
        GEYSERS_HEAT_MIN = b.comment("The coolest a vent is, in percent.").defineInRange("heatMin", geyR.heatMin(), 1, 100);
        GEYSERS_HEAT_MAX = b.comment("The hottest.").defineInRange("heatMax", geyR.heatMax(), 1, 100);
        GEYSERS_LITHIUM = b.comment("Lithium deposits around a vent, at most.").defineInRange("lithium", geyR.lithium(), 0, 20);
        GEYSERS_ERUPT_MIN = b.comment("The shortest wait between a wild vent's eruptions, in seconds.").defineInRange("eruptMinSeconds", geyR.eruptMinSeconds(), 10, 86_400);
        GEYSERS_ERUPT_MAX = b.comment("The longest.").defineInRange("eruptMaxSeconds", geyR.eruptMaxSeconds(), 10, 86_400);
        GEYSERS_ERUPT_SECONDS = b.comment("How long an eruption lasts, in seconds.").defineInRange("eruptSeconds", geyR.eruptSeconds(), 1, 600);
        GEYSERS_ERUPT_HEIGHT = b.comment("How high its steam reaches, in blocks.").defineInRange("eruptHeight", geyR.eruptHeight(), 1, 64);
        GEYSERS_ERUPT_DAMAGE = b.comment("What it does a second to anyone in it, in tenths (20 = 2 damage, a heart).").defineInRange("eruptDamage", geyR.eruptDamage(), 0, 1000);
        b.pop();

        Power.GeothermalRules geoR = Power.GeothermalRules.DEFAULT;
        b.comment("Geothermal plants: a Geothermal Turbine on a geyser vent, 8 Geothermal Casings around the vent, up to 8 Heat Exchangers on them.").push("geothermal");
        GEO_BASE = b.comment("A plant's FE/t on a vent at 100% heat, without Heat Exchangers.").defineInRange("baseOutput", geoR.baseOutput(), 0, 1_000_000);
        GEO_EXCHANGER = b.comment("What each Heat Exchanger adds, in percent.").defineInRange("exchangerPercent", geoR.exchangerPercent(), 0, 1000);
        GEO_CAPACITY = b.comment("Power a turbine holds.").defineInRange("capacity", geoR.capacity(), 1, 100_000_000);
        GEO_PUSH = b.comment("The most it sends out a tick.").defineInRange("push", geoR.pushRate(), 1, 10_000_000);
        b.pop();

        Power.BatteryRules batR = Power.BatteryRules.DEFAULT;
        b.comment("Battery banks: a Battery Controller, and Battery Cells and Battery Ports joined to it face to face, any shape.").push("battery");
        BATTERY_BASIC = b.comment("FE a Battery Cell holds.").defineInRange("basicCell", batR.basicCell(), 0L, 1_000_000_000_000L);
        BATTERY_ADVANCED = b.comment("...an Advanced Battery Cell.").defineInRange("advancedCell", batR.advancedCell(), 0L, 1_000_000_000_000L);
        BATTERY_QUANTUM = b.comment("...a Quantum Battery Cell.").defineInRange("quantumCell", batR.quantumCell(), 0L, 1_000_000_000_000L);
        BATTERY_PORT_RATE = b.comment("The most FE a Battery Port moves a tick.").defineInRange("portRate", batR.portRate(), 1, 100_000_000);
        BATTERY_MAX_BLOCKS = b.comment("The most cells and ports one controller takes in.").defineInRange("maxBlocks", batR.maxBlocks(), 1, 100_000);
        b.pop();

        Power.CableRules cabR = Power.CableRules.DEFAULT;
        b.comment("Cables and pipes: joined ones make a network that moves at most its slowest line's rate a tick, shared among what it touches.").push("cables");
        CABLE_COPPER = b.comment("A Copper Cable network's FE a tick.").defineInRange("copper", cabR.copper(), 1, 100_000_000);
        CABLE_GOLD = b.comment("A Gold Cable network's.").defineInRange("gold", cabR.gold(), 1, 100_000_000);
        CABLE_SUPER = b.comment("A Superconducting Cable network's.").defineInRange("superconductor", cabR.superconductor(), 1, 1_000_000_000);
        PIPE_RATE = b.comment("A Fluid Pipe network's mB a tick.").defineInRange("pipe", cabR.pipe(), 1, 100_000_000);
        PIPE_REINFORCED = b.comment("A Reinforced Fluid Pipe network's.").defineInRange("reinforcedPipe", cabR.reinforcedPipe(), 1, 100_000_000);
        CABLE_MAX_NETWORK = b.comment("The most cables (or pipes) in one network.").defineInRange("maxNetwork", cabR.maxNetwork(), 1, 1_000_000);
        b.pop();

        Power.FluidRules fluR = Power.FluidRules.DEFAULT;
        b.comment("Fluid Tanks and Electric Pumps.").push("fluids");
        TANK_CAPACITY = b.comment("mB a Fluid Tank holds.").defineInRange("tankCapacity", fluR.tankCapacity(), 1_000, 100_000_000);
        PUMP_PER_TICK = b.comment("mB an Electric Pump draws a tick.").defineInRange("pumpPerTick", fluR.pumpPerTick(), 0, 100_000);
        PUMP_FE = b.comment("Power it uses a tick.").defineInRange("pumpEnergyPerTick", fluR.pumpFePerTick(), 0, 100_000);
        INFINITE_WATER = b.comment("true: a pump never uses up its water source. false: each bucket it draws takes a source block.").define("infiniteWater", fluR.infiniteWater());
        PUMP_BUFFER = b.comment("mB a pump holds.").defineInRange("pumpBuffer", fluR.pumpBuffer(), 100, 1_000_000);
        PUMP_CAPACITY = b.comment("Power a pump holds.").defineInRange("pumpCapacity", fluR.pumpCapacity(), 1, 100_000_000);
        b.pop();

        Power.ElectrolyzerRules eleR = Power.ElectrolyzerRules.DEFAULT;
        b.comment("The High-Voltage Electrolyzer: water and power into Hydrogen (or Deuterium) Canisters.").push("electrolyzer");
        ELEC_TANK = b.comment("mB of water it holds.").defineInRange("waterTank", eleR.waterTank(), 1_000, 1_000_000);
        ELEC_CAPACITY = b.comment("Power it holds.").defineInRange("capacity", eleR.capacity(), 1, 100_000_000);
        ELEC_INPUT = b.comment("The most power it takes in a tick.").defineInRange("maxEnergyInput", eleR.maxInput(), 1, 10_000_000);
        ELEC_FE = b.comment("Power it uses a tick while working.").defineInRange("energyPerTick", eleR.fePerTick(), 1, 1_000_000);
        ELEC_H_WATER = b.comment("mB of water a Hydrogen Canister takes.").defineInRange("hydrogenWater", eleR.hydrogenWater(), 0, 1_000_000);
        ELEC_H_ENERGY = b.comment("FE it takes.").defineInRange("hydrogenEnergy", eleR.hydrogenEnergy(), 1, 1_000_000_000);
        ELEC_D_WATER = b.comment("mB of water a Deuterium Canister takes (heavy water is rare).").defineInRange("deuteriumWater", eleR.deuteriumWater(), 0, 1_000_000);
        ELEC_D_ENERGY = b.comment("FE it takes.").defineInRange("deuteriumEnergy", eleR.deuteriumEnergy(), 1, 1_000_000_000);
        b.pop();

        Power.ProcessorRules proR = Power.ProcessorRules.DEFAULT;
        b.comment("The Chemical Processor: Hydrazine from Hydrogen Canisters, water and a catalyst; Tritium from an empty canister and lithium.").push("processor");
        PROC_TANK = b.comment("mB of water it holds.").defineInRange("waterTank", proR.waterTank(), 1_000, 1_000_000);
        PROC_CAPACITY = b.comment("Power it holds.").defineInRange("capacity", proR.capacity(), 1, 100_000_000);
        PROC_INPUT = b.comment("The most power it takes in a tick.").defineInRange("maxEnergyInput", proR.maxInput(), 1, 10_000_000);
        PROC_FE = b.comment("Power it uses a tick while working.").defineInRange("energyPerTick", proR.fePerTick(), 1, 1_000_000);
        PROC_N2H4_HYDROGEN = b.comment("Hydrogen Canisters a Hydrazine Canister takes (it gives back all but one, empty).").defineInRange("hydrazineHydrogen", proR.hydrazineHydrogen(), 1, 16);
        PROC_N2H4_WATER = b.comment("mB of water it takes.").defineInRange("hydrazineWater", proR.hydrazineWater(), 0, 1_000_000);
        PROC_N2H4_ENERGY = b.comment("FE it takes.").defineInRange("hydrazineEnergy", proR.hydrazineEnergy(), 1, 1_000_000_000);
        PROC_N2H4_CATALYST = b.comment("The catalyst it takes (\"count item_id\"; the first line counts).").defineListAllowEmpty("hydrazineCatalyst", proR.hydrazineCatalyst(), o -> o instanceof String);
        PROC_T_ENERGY = b.comment("FE a Tritium Canister takes.").defineInRange("tritiumEnergy", proR.tritiumEnergy(), 1, 1_000_000_000);
        PROC_T_INPUT = b.comment("What else it takes (\"count item_id\"; the first line counts).").defineListAllowEmpty("tritiumInput", proR.tritiumInput(), o -> o instanceof String);
        b.pop();

        Power.FuelCellRules fcR = Power.FuelCellRules.DEFAULT;
        b.comment("Fuel cell stacks: a Fuel Cell Controller, and Fuel Cells and Pressure Regulators joined to it. Past what the regulators handle the",
                "pressure climbs; at 100% the stack ruptures (gamerule powerFailures) or shuts down.").push("fuelCells");
        CELL_H = b.comment("FE/t a Fuel Cell makes on hydrogen.").defineInRange("hydrogenPerCell", fcR.hydrogenPerCell(), 0, 1_000_000);
        CELL_N2H4 = b.comment("...on hydrazine.").defineInRange("hydrazinePerCell", fcR.hydrazinePerCell(), 0, 1_000_000);
        CELL_H_ENERGY = b.comment("FE in a Hydrogen Canister.").defineInRange("hydrogenEnergy", fcR.hydrogenEnergy(), 1, 1_000_000_000);
        CELL_N2H4_ENERGY = b.comment("FE in a Hydrazine Canister.").defineInRange("hydrazineEnergy", fcR.hydrazineEnergy(), 1, 1_000_000_000);
        CELL_H_REG = b.comment("Fuel Cells a Pressure Regulator keeps safe on hydrogen.").defineInRange("hydrogenPerRegulator", fcR.hydrogenPerRegulator(), 0, 64);
        CELL_N2H4_REG = b.comment("...on hydrazine.").defineInRange("hydrazinePerRegulator", fcR.hydrazinePerRegulator(), 0, 64);
        CELL_RISE = b.comment("Tenths of a percent the pressure climbs a second for each cell past that.").defineInRange("pressureRise", fcR.pressureRise(), 0, 1000);
        CELL_FALL = b.comment("Tenths of a percent it falls a second while the regulators keep up.").defineInRange("pressureFall", fcR.pressureFall(), 0, 1000);
        CELL_CAPACITY = b.comment("Power a controller holds.").defineInRange("capacity", fcR.capacity(), 1, 100_000_000);
        CELL_MAX = b.comment("The most cells a stack takes.").defineInRange("maxCells", fcR.maxCells(), 1, 1024);
        CELL_RUPTURE_BASE = b.comment("A rupture's explosion, in tenths (TNT is 40).").defineInRange("ruptureBase", fcR.ruptureBase(), 0, 200);
        CELL_RUPTURE_PER = b.comment("What each cell adds to it, in tenths.").defineInRange("rupturePerCell", fcR.rupturePerCell(), 0, 100);
        CELL_RUPTURE_MAX = b.comment("The biggest it gets, in tenths.").defineInRange("ruptureMax", fcR.ruptureMax(), 0, 200);
        b.pop();

        Power.RtgRules rtgR = Power.RtgRules.DEFAULT;
        b.comment("Military RTGs: a small, steady output forever, for outposts.").push("rtg");
        RTG_OUTPUT = b.comment("Its FE/t.").defineInRange("output", rtgR.output(), 0, 1_000_000);
        RTG_CAPACITY = b.comment("Power it holds.").defineInRange("capacity", rtgR.capacity(), 1, 100_000_000);
        RTG_PUSH = b.comment("The most it sends out a tick.").defineInRange("push", rtgR.pushRate(), 1, 10_000_000);
        RTG_LIFE = b.comment("How long a core lasts, in hours of play (0: forever).").defineInRange("coreLifeHours", rtgR.coreLifeHours(), 0, 100_000);
        b.pop();

        Power.PylonRules pyR = Power.PylonRules.DEFAULT;
        b.comment("Territory Perimeter Pylons: powered, linked pylons raise a wall enemies can't cross (gamerule perimeterPylons).").push("pylons");
        PYLON_FE = b.comment("Power a pylon uses a tick while it's up.").defineInRange("energyPerTick", pyR.fePerTick(), 0, 1_000_000);
        PYLON_RANGE = b.comment("How far apart two pylons can link, in blocks.").defineInRange("linkRange", pyR.linkRange(), 2, 128);
        PYLON_LINKS = b.comment("The most links a pylon makes (2: a ring).").defineInRange("maxLinks", pyR.maxLinks(), 1, 8);
        PYLON_REPEL = b.comment("How close to a pylon an enemy may come.").defineInRange("repelRadius", pyR.repelRadius(), 0, 32);
        PYLON_HEIGHT = b.comment("How high the wall reaches, in blocks.").defineInRange("height", pyR.height(), 1, 64);
        PYLON_CAPACITY = b.comment("Power a pylon holds.").defineInRange("capacity", pyR.capacity(), 1, 100_000_000);
        PYLON_DAMAGE = b.comment("What the wall does to an enemy that meets it, in tenths.").defineInRange("damage", pyR.damage(), 0, 1000);
        b.pop();

        Power.RelayRules relR = Power.RelayRules.DEFAULT;
        b.comment("Orbital Relays: power without cables to the owner's relays on the same channel (gamerule orbitalRelays).").push("relays");
        RELAY_UPKEEP = b.comment("Power a sending relay uses a tick for its uplink (receivers need only the sky).").defineInRange("upkeep", relR.upkeep(), 0, 1_000_000);
        RELAY_TRANSFER = b.comment("The most a sending relay sends a tick.").defineInRange("maxTransfer", relR.maxTransfer(), 1, 100_000_000);
        RELAY_LOSS = b.comment("What's lost on the way, in percent.").defineInRange("lossPercent", relR.lossPercent(), 0, 100);
        RELAY_CROSS_DIMENSION = b.comment("Whether relays reach other dimensions.").define("crossDimension", relR.crossDimension());
        RELAY_CAPACITY = b.comment("Power a relay holds.").defineInRange("capacity", relR.capacity(), 1, 100_000_000);
        RELAY_CHANNELS = b.comment("Channels to choose from.").defineInRange("channels", relR.channels(), 1, 10_000);
        b.pop();

        Power.FusionRules fusR = Power.FusionRules.DEFAULT;
        b.comment("The fusion reactor (5x5x5). Too hot, it melts down (gamerule powerFailures) or scrams.").push("fusion");
        FUSION_FUEL = b.comment("What it burns: DT (Deuterium and Tritium Canisters), REIRYOKU (a Hydrogen Canister with a full Reiryoku Container), or EITHER.")
                .defineEnum("fuel", fusR.fuel());
        FUSION_IGNITION = b.comment("FE it takes to light it (all of it stored first).").defineInRange("ignitionEnergy", fusR.ignitionEnergy(), 0, 2_000_000_000);
        FUSION_CAPACITY = b.comment("Power it holds.").defineInRange("capacity", fusR.capacity(), 1, 2_000_000_000);
        FUSION_OUTPUT = b.comment("FE/t it makes while burning.").defineInRange("output", fusR.output(), 0, 100_000_000);
        FUSION_COILS = b.comment("What its magnetic coils use of that a tick.").defineInRange("coilUpkeep", fusR.coilUpkeep(), 0, 100_000_000);
        FUSION_HEATUP = b.comment("Seconds lighting it takes.").defineInRange("heatupSeconds", fusR.heatupTicks() / 20, 1, 3600);
        FUSION_BURN_DT = b.comment("Seconds a Deuterium and a Tritium Canister burn.").defineInRange("burnSecondsDT", fusR.burnTicksDT() / 20, 1, 86_400);
        FUSION_BURN_REIRYOKU = b.comment("Seconds a Hydrogen Canister and a full Reiryoku Container burn.").defineInRange("burnSecondsReiryoku", fusR.burnTicksReiryoku() / 20, 1, 86_400);
        FUSION_COOLANT = b.comment("The most water it takes a tick to cool down, in mB.").defineInRange("coolantPerTick", fusR.coolantPerTick(), 0, 100_000);
        FUSION_HEAT = b.comment("Heat the burn adds a tick.").defineInRange("heatPerTick", fusR.heatPerTick(), 0, 1_000_000);
        FUSION_COOLING = b.comment("Heat each mB of water takes away.").defineInRange("coolingPerMb", fusR.coolingPerMb(), 1, 1_000_000);
        FUSION_MAX_HEAT = b.comment("The heat it melts down at.").defineInRange("maxHeat", fusR.maxHeat(), 1, 1_000_000_000);
        FUSION_WARN = b.comment("The heat it warns at, in percent of that.").defineInRange("warnPercent", fusR.warnPercent(), 1, 100);
        FUSION_EXPLOSION = b.comment("A meltdown's explosion, in tenths (TNT is 40).").defineInRange("explosionPower", fusR.explosionPower(), 0, 1000);
        FUSION_FIRE = b.comment("Whether a meltdown sets fires.").define("fire", fusR.fire());
        FUSION_PUSH = b.comment("The most its Power Ports send out a tick.").defineInRange("push", fusR.pushRate(), 1, 1_000_000_000);
        b.pop();
        b.pop();   // end of [power]

        b.comment("DEM Industries' Threat, like a wanted level: 0-100, shown as stars. Only spirits and Shidos build it. Sealing spirits,",
                "harvesting fissures' Reiryoku, killing DEM's units and clearing their wrecks raise it; it fades once you lie low. At high Threat,",
                "DEM send strike teams (Bandersnatch in drop pods, Nibelcol swarms, Adepti) at your Base Core, a Fissure Extractor of yours, or you.",
                "Gamerules: demThreat, demRaids, demThreatVisible, demNamedAdepti, demRaidGriefing.").push("dem");
        DemThreat.ThreatRules thR = DemThreat.ThreatRules.DEFAULT;
        b.comment("The Threat meter.").push("threat");
        DEM_ENABLED = b.comment("Whether Threat builds at all.").define("enabled", thR.enabled());
        DEM_DISPLAY = b.comment("Where the stars show: HUD (on the screen, and in the Spirit Journal), JOURNAL (only there), or HIDDEN.",
                "Hidden or not, the radio still warns you before a raid (warnings).").defineEnum("display", thR.display());
        DEM_WARNINGS = b.comment("Whether DEM's radio chatter warns you: a star gained, a strike team inbound.").define("warnings", thR.warnings());
        DEM_SEAL = b.comment("Threat for sealing a spirit.").defineInRange("seal", thR.seal(), 0, 100);
        DEM_FISSURE = b.comment("Threat for every 1,000 Reiryoku harvested from fissures (containers and conduits).").defineInRange("fissurePerThousand", thR.fissurePerThousand(), 0, 100);
        DEM_FREE_EXTRACTORS = b.comment("How many of your Fissure Extractors at work DEM shrug off.").defineInRange("freeExtractors", thR.freeExtractors(), 0, 1000);
        DEM_EXTRA_EXTRACTOR = b.comment("How much more harvesting counts for each Extractor past those, in percent.").defineInRange("extraExtractorPercent", thR.extraExtractorPercent(), 0, 1000);
        DEM_KILLED = b.comment("Threat for killing a DEM unit outside a raid (a Bandersnatch, a Nibelcol).").defineInRange("demKilled", thR.demKilled(), 0, 100);
        DEM_ADEPTUS_KILLED = b.comment("...an Adeptus.").defineInRange("adeptusKilled", thR.adeptusKilled(), 0, 100);
        DEM_WRECK = b.comment("Threat for clearing a crashed DEM ship's guard.").defineInRange("wreckCleared", thR.wreckCleared(), 0, 100);
        DEM_QUIET = b.comment("Minutes after Threat last rose before it starts to fade.").defineInRange("quietMinutes", thR.quietMinutes(), 0, 1440);
        DEM_DECAY = b.comment("How much it fades a minute after that (never during a raid).").defineInRange("decayPerMinute", thR.decayPerMinute(), 0, 100);
        for (int i = 0; i < DemThreat.STARS; i++) {
            DEM_STARS[i] = b.comment(i == 0 ? "The Threat the first star starts at." : "...star " + (i + 1) + ".")
                    .defineInRange("star" + (i + 1), thR.stars()[i], 1, 100);
        }
        b.pop();

        DemThreat.RaidRules raR = DemThreat.RaidRules.DEFAULT;
        b.comment("Strike teams.").push("raids");
        RAID_ENABLED = b.comment("Whether DEM raid at all.").define("enabled", raR.enabled());
        RAID_MIN_STARS = b.comment("The stars at which they start.").defineInRange("minStars", raR.minStars(), 1, DemThreat.STARS);
        for (int i = 0; i < 4; i++) {
            RAID_COOLDOWN[i] = b.comment(i == 0 ? "The least minutes between raids at 2 stars (or fewer)." : "...at " + (i + 2) + " stars.")
                    .defineInRange("cooldown" + (i + 2) + "Stars", raR.cooldownMinutes()[i], 0, 10_080);
        }
        RAID_WARNING = b.comment("Seconds from DEM's radio warning to the first drop.").defineInRange("warningSeconds", raR.warningSeconds(), 0, 600);
        RAID_MAX_MINUTES = b.comment("Minutes a raid lasts before whoever is left withdraws (you held out).").defineInRange("maxMinutes", raR.maxMinutes(), 1, 120);
        RAID_WAVE = b.comment("Seconds between the waves: Bandersnatch, then Nibelcol, then Adepti.").defineInRange("waveSeconds", raR.waveSeconds(), 0, 600);
        RAID_BASE_RADIUS = b.comment("How near your Base Core you must be for them to go for it.").defineInRange("baseRadius", raR.baseRadius(), 8, 1024);
        RAID_OUTPOST_RADIUS = b.comment("With no Base Core near: how near one of your Fissure Extractors.").defineInRange("outpostRadius", raR.outpostRadius(), 8, 1024);
        RAID_HUNT_IN_FIELD = b.comment("With neither near, whether they come at you where you are (false: they wait for you to go home).").define("huntInField", raR.huntInField());
        RAID_OVERWORLD_ONLY = b.comment("Whether they only come in the overworld.").define("overworldOnly", raR.overworldOnly());
        RAID_LEASH = b.comment("Go this far from a raid and they call it off (and come back sooner).").defineInRange("leashRadius", raR.leashRadius(), 16, 4096);
        RAID_WON_DROP = b.comment("Threat that beating the whole strike team takes off.").defineInRange("wonDrop", raR.wonDrop(), 0, 100);
        RAID_HELD_DROP = b.comment("...holding out until they withdraw.").defineInRange("heldDrop", raR.heldDrop(), 0, 100);
        RAID_BREACHED_DROP = b.comment("...their breaching your Base Core (they got what they came for).").defineInRange("breachedDrop", raR.breachedDrop(), 0, 100);
        RAID_DOWNED_DROP = b.comment("...their downing you, in a raid on you.").defineInRange("downedDrop", raR.downedDrop(), 0, 100);
        RAID_REWARDS = b.comment("What beating a strike team salvages: \"count item\" lines, each given. Each star past the raid's lowest gives them",
                        "once more.").defineListAllowEmpty("rewards", java.util.List.of("4 datealive:steel_ingot", "2 datealive:realizer_circuit", "1 minecraft:diamond"),
                o -> o instanceof String);
        b.pop();

        DemThreat.SquadRules sqR = DemThreat.SquadRules.DEFAULT;
        b.comment("What a strike team is.").push("squads");
        SQUAD_PER_POD = b.comment("Bandersnatch in each drop pod.").defineInRange("perPod", sqR.perPod(), 1, 16);
        SQUAD_BANDERSNATCH = b.comment("Bandersnatch at the raids' lowest stars.").defineInRange("bandersnatch", sqR.bandersnatch(), 0, 64);
        SQUAD_BANDERSNATCH_PER_STAR = b.comment("...more for each star past that.").defineInRange("bandersnatchPerStar", sqR.bandersnatchPerStar(), 0, 64);
        SQUAD_NIBELCOL_STARS = b.comment("The stars from which a Nibelcol swarm comes too.").defineInRange("nibelcolStars", sqR.nibelcolStars(), 1, 6);
        SQUAD_NIBELCOL = b.comment("Nibelcol in it, at those stars.").defineInRange("nibelcol", sqR.nibelcol(), 0, 64);
        SQUAD_NIBELCOL_PER_STAR = b.comment("...more for each star past that.").defineInRange("nibelcolPerStar", sqR.nibelcolPerStar(), 0, 64);
        SQUAD_ADEPTUS_STARS = b.comment("The stars from which ranked Adepti come (6: never).").defineInRange("adeptusStars", sqR.adeptusStars(), 1, 6);
        SQUAD_ADEPTUS = b.comment("Adepti, at those stars.").defineInRange("adeptus", sqR.adeptus(), 0, 16);
        SQUAD_ADEPTUS_PER_STAR = b.comment("...more for each star past that.").defineInRange("adeptusPerStar", sqR.adeptusPerStar(), 0, 16);
        SQUAD_NAMED_STARS = b.comment("The stars at which a named Adeptus (Ellen Mathers or Artemisia Bell Ashcroft) may come (6: never).",
                "Gamerule demNamedAdepti false: never.").defineInRange("namedStars", sqR.namedStars(), 1, 6);
        SQUAD_NAMED_CHANCE = b.comment("The chance she comes with a raid at those stars, in percent.").defineInRange("namedChance", sqR.namedChance(), 0, 100);
        SQUAD_MAX = b.comment("The most units in one raid (the swarm shrinks first).").defineInRange("maxUnits", sqR.maxUnits(), 1, 128);
        b.pop();

        DemThreat.NibelcolRules niR = DemThreat.NibelcolRules.DEFAULT;
        b.comment("Nibelcol: Westcott's dolls, fast and fragile, in swarms. Damage in tenths (20 = a heart).").push("nibelcol");
        NIBELCOL_HEALTH = b.comment("Health.").defineInRange("health", niR.health(), 1, 1000);
        NIBELCOL_DAMAGE = b.comment("A strike's damage.").defineInRange("damage", niR.damage(), 0, 1000);
        NIBELCOL_DROP = b.comment("The chance one drops a Nibelcol Fragment, in percent.").defineInRange("dropChance", niR.dropChance(), 0, 100);
        b.pop();

        DemThreat.AdeptusRules adR = DemThreat.AdeptusRules.DEFAULT;
        b.comment("Adepti: DEM's ranked Wizards (3 to 10, lower is stronger), and the two named ones. Damage in tenths.").push("adeptus");
        ADEPTUS_HEALTH = b.comment("A rank-10 Adeptus's health.").defineInRange("health", adR.health(), 1, 10_000);
        ADEPTUS_HEALTH_RANK = b.comment("...more for each rank above 10.").defineInRange("healthPerRank", adR.healthPerRank(), 0, 1000);
        ADEPTUS_SHIELD = b.comment("A rank-10 Adeptus's Territory, in tenths of a point of damage.").defineInRange("shield", adR.shield(), 0, 100_000);
        ADEPTUS_SHIELD_RANK = b.comment("...more for each rank above 10.").defineInRange("shieldPerRank", adR.shieldPerRank(), 0, 10_000);
        ADEPTUS_LASER = b.comment("Their laser bolts' damage.").defineInRange("laserDamage", adR.laserDamage(), 0, 1000);
        ADEPTUS_BLADE = b.comment("Their laser blades'.").defineInRange("bladeDamage", adR.bladeDamage(), 0, 1000);
        ADEPTUS_FIRE = b.comment("Ticks between their shots.").defineInRange("fireTicks", adR.fireTicks(), 5, 200);
        ELLEN_HEALTH = b.comment("Ellen Mathers' health (Adeptus 1).").defineInRange("ellenHealth", adR.ellenHealth(), 1, 100_000);
        ELLEN_SHIELD = b.comment("...her Territory, in tenths.").defineInRange("ellenShield", adR.ellenShield(), 0, 1_000_000);
        ARTEMISIA_HEALTH = b.comment("Artemisia Bell Ashcroft's health (Adeptus 2).").defineInRange("artemisiaHealth", adR.artemisiaHealth(), 1, 100_000);
        ARTEMISIA_SHIELD = b.comment("...her Territory, in tenths.").defineInRange("artemisiaShield", adR.artemisiaShield(), 0, 1_000_000);
        NAMED_BLADE = b.comment("Their blades' damage.").defineInRange("namedBladeDamage", adR.namedBladeDamage(), 0, 10_000);
        NAMED_RETREAT = b.comment("The health, in percent, at which a named Adeptus withdraws, beaten (0: she fights to the end).").defineInRange("retreatPercent", adR.retreatPercent(), 0, 100);
        b.pop();

        DemThreat.BaseRules baR = DemThreat.BaseRules.DEFAULT;
        b.comment("The Base Core: where DEM strike, if you're near it. Breached, it goes offline, DEM take Reiryoku stored near it, and with",
                "gamerule demRaidGriefing on, it blows up.").push("base");
        BASE_INTEGRITY = b.comment("Its integrity.").defineInRange("integrity", baR.integrity(), 1, 100_000);
        BASE_REGEN = b.comment("What it regains a second, once it hasn't been hit for a while.").defineInRange("regenPerSecond", baR.regenPerSecond(), 0, 100_000);
        BASE_REGEN_DELAY = b.comment("That while, in seconds.").defineInRange("regenDelaySeconds", baR.regenDelaySeconds(), 0, 3600);
        BASE_OFFLINE = b.comment("Minutes a breached core stays offline.").defineInRange("offlineMinutes", baR.offlineMinutes(), 0, 1440);
        BASE_STEAL = b.comment("The Reiryoku DEM take in a breach, in percent of what's stored (containers and turrets).").defineInRange("stealPercent", baR.stealPercent(), 0, 100);
        BASE_STEAL_RADIUS = b.comment("How far from the core they take it.").defineInRange("stealRadius", baR.stealRadius(), 0, 128);
        BASE_GRIEF = b.comment("A breach's explosion with demRaidGriefing on, in tenths (TNT is 40).").defineInRange("griefPower", baR.griefPower(), 0, 1000);
        String[] strikers = {"a Bandersnatch's", "a Nibelcol's", "an Adeptus's", "a named Adeptus's"};
        String[] strikeIds = {"bandersnatchStrike", "nibelcolStrike", "adeptusStrike", "namedStrike"};
        for (int i = 0; i < 4; i++) {
            BASE_STRIKE[i] = b.comment((i == 0 ? "Damage a second to the core (or a shield) from " : "...from ") + strikers[i] + " strikes.")
                    .defineInRange(strikeIds[i], baR.strike()[i], 0, 100_000);
        }
        b.pop();

        DemThreat.ShieldRules shR = DemThreat.ShieldRules.DEFAULT;
        b.comment("The Territory Shield: a dome that keeps DEM's units out and stops their shots until it's knocked down. Runs on FE.").push("shield");
        SHIELD_CAPACITY = b.comment("Power it holds.").defineInRange("capacity", shR.capacity(), 1, 2_000_000_000);
        SHIELD_INPUT = b.comment("The most it takes in a tick.").defineInRange("maxInput", shR.maxInput(), 1, 2_000_000_000);
        SHIELD_RADIUS = b.comment("Its radius when placed (the window changes it).").defineInRange("radius", shR.radius(), 1, 128);
        SHIELD_MIN_RADIUS = b.comment("The smallest it goes.").defineInRange("minRadius", shR.minRadius(), 1, 128);
        SHIELD_MAX_RADIUS = b.comment("The largest.").defineInRange("maxRadius", shR.maxRadius(), 1, 128);
        SHIELD_UPKEEP = b.comment("FE/t to hold it up at the placing radius (it grows with the dome's area).").defineInRange("upkeep", shR.upkeep(), 0, 1_000_000);
        SHIELD_STRENGTH = b.comment("Its strength: the damage it stops before it falls.").defineInRange("strength", shR.strength(), 1, 10_000_000);
        SHIELD_AMPLIFIER = b.comment("What each Territory Amplifier adds to that, in percent (two slots).").defineInRange("amplifierPercent", shR.amplifierPercent(), 0, 1000);
        SHIELD_REGEN = b.comment("Strength it wins back a second.").defineInRange("regenPerSecond", shR.regenPerSecond(), 0, 1_000_000);
        SHIELD_FE_PER_POINT = b.comment("FE each point won back costs.").defineInRange("fePerPoint", shR.fePerPoint(), 0, 1_000_000);
        SHIELD_REBOOT = b.comment("Seconds a fallen shield takes to come back up.").defineInRange("rebootSeconds", shR.rebootSeconds(), 0, 3600);
        SHIELD_PUSH_COST = b.comment("Strength it spends throwing a unit back out.").defineInRange("pushCost", shR.pushCost(), 0, 100_000);
        SHIELD_BLOCKS_AST = b.comment("Whether it keeps the AST out too.").define("blocksAst", shR.blocksAst());
        SHIELD_BLOCKS_MONSTERS = b.comment("Whether it keeps every monster out.").define("blocksMonsters", shR.blocksMonsters());
        b.pop();

        DemThreat.TurretRules tuR = DemThreat.TurretRules.DEFAULT;
        b.comment("Reiryoku turrets: fed by Reiryoku Conduits from a Fissure Extractor, or Reiryoku Containers. They never fire at players,",
                "spirits, pets or villagers. Damage in tenths.").push("turrets");
        TURRET_BEAM_RANGE = b.comment("A Beam Turret's range.").defineInRange("beamRange", tuR.beamRange(), 1, 128);
        TURRET_BEAM_DAMAGE = b.comment("...its beam's damage.").defineInRange("beamDamage", tuR.beamDamage(), 0, 10_000);
        TURRET_BEAM_TICKS = b.comment("...ticks between beams.").defineInRange("beamTicks", tuR.beamTicks(), 1, 1200);
        TURRET_BEAM_COST = b.comment("...Reiryoku a beam costs.").defineInRange("beamCost", tuR.beamCost(), 0, 10_000);
        TURRET_TERRITORY = b.comment("What a beam does to a target whose Territory is up, in percent.").defineInRange("territoryPercent", tuR.territoryPercent(), 0, 1000);
        TURRET_PULSE_RANGE = b.comment("A Pulse Turret's range: it hits everything in it at once.").defineInRange("pulseRange", tuR.pulseRange(), 1, 64);
        TURRET_PULSE_DAMAGE = b.comment("...a pulse's damage.").defineInRange("pulseDamage", tuR.pulseDamage(), 0, 10_000);
        TURRET_PULSE_TICKS = b.comment("...ticks between pulses.").defineInRange("pulseTicks", tuR.pulseTicks(), 1, 1200);
        TURRET_PULSE_COST = b.comment("...Reiryoku a pulse costs.").defineInRange("pulseCost", tuR.pulseCost(), 0, 10_000);
        TURRET_BUFFER = b.comment("Reiryoku a turret holds.").defineInRange("buffer", tuR.buffer(), 1, 1_000_000);
        TURRET_TARGET_AST = b.comment("Whether they fire at the AST too.").define("targetAst", tuR.targetAst());
        TURRET_TARGET_MONSTERS = b.comment("Whether they fire at monsters too.").define("targetMonsters", tuR.targetMonsters());
        b.pop();

        DemThreat.ConduitRules coR = DemThreat.ConduitRules.DEFAULT;
        b.comment("Reiryoku Conduits.").push("conduits");
        CONDUIT_RATE = b.comment("Reiryoku a network moves a tick.").defineInRange("rate", coR.rate(), 1, 1_000_000);
        CONDUIT_MAX = b.comment("The most conduits in one network.").defineInRange("maxNetwork", coR.maxNetwork(), 1, 100_000);
        CONDUIT_EXTRACTORS = b.comment("Whether a Fissure Extractor feeds conduits straight from its fissure (at its own rate and power).")
                .define("extractorFeeds", coR.extractorFeeds());
        b.pop();

        DemThreat.ScramblerRules scR = DemThreat.ScramblerRules.DEFAULT;
        b.comment("The Signal Scrambler: floods DEM's sensors to lower your Threat.").push("scrambler");
        SCRAMBLER_DROP = b.comment("Threat it takes away.").defineInRange("drop", scR.drop(), 0, 100);
        SCRAMBLER_COOLDOWN = b.comment("Minutes before another works.").defineInRange("cooldownMinutes", scR.cooldownMinutes(), 0, 1440);
        b.pop();
        b.pop();   // end of [dem]

        // ============================================================================================ [bunkers]
        b.comment("Bunkers: Bunker Kits build bunker designs around a Spacequake Shelter, and the shelter's HP. Gamerules: bunkerKits, bunkerDamage,",
                "bunkerWalls, bunkerSieges, bunkerSelfRepair.").push("bunkers");
        Bunker.BuildRules buR = Bunker.BuildRules.DEFAULT;
        b.comment("Building from a kit.").push("build");
        BUNKER_ENABLED = b.comment("false: kits build nothing (as gamerule bunkerKits false).").define("enabled", buR.enabled());
        BUNKER_DISABLED = b.comment("Designs switched off, by id (\"datealive:deep_vault\", or just \"deep_vault\"). Data packs can add designs in",
                        "data/<namespace>/bunker_designs/.").defineListAllowEmpty("disabledDesigns", java.util.List.of(), o -> o instanceof String);
        BUNKER_CONSUME_KIT = b.comment("Whether building uses the kit up (never in creative).").define("consumeKit", buR.consumeKit());
        BUNKER_MAX_DISTANCE = b.comment("How far from where it goes you may stand.").defineInRange("maxDistance", buR.maxDistance(), 1, 256);
        BUNKER_MAX_OFFSET = b.comment("How far the picker's Up/Down/Left/Right/Fwd/Back buttons may move it from the block clicked.")
                .defineInRange("maxOffset", buR.maxOffset(), 0, 64);
        BUNKER_REPLACE_HARDNESS = b.comment("The hardest block it replaces, in tenths (30: stone, deepslate and ores, not obsidian). Chests, machines",
                "and anything unbreakable are never replaced.").defineInRange("replaceHardness", buR.replaceHardness(), 0, 1000);
        BUNKER_CLEAR_FLUIDS = b.comment("Whether it clears water and lava in its way.").define("clearFluids", buR.clearFluids());
        BUNKER_SKIP_BLOCKED = b.comment("false: anything in the way stops the build. true: it builds around it.").define("skipBlocked", buR.skipBlocked());
        BUNKER_DROP_REPLACED = b.comment("Whether the blocks it replaces drop as items.").define("dropReplaced", buR.dropReplaced());
        BUNKER_PER_TICK = b.comment("Blocks placed a tick (0: all at once).").defineInRange("blocksPerTick", buR.blocksPerTick(), 0, 100000);
        BUNKER_PREVIEW = b.comment("Seconds the preview shows.").defineInRange("previewSeconds", buR.previewSeconds(), 5, 3600);
        BUNKER_MAX_PER_PLAYER = b.comment("Spacequake Shelters each player may have (lone ones and bunkers'; 0: no limit).")
                .defineInRange("maxPerPlayer", buR.maxPerPlayer(), 0, 1000);
        b.pop();

        Bunker.CoreRules coR2 = Bunker.CoreRules.DEFAULT;
        b.comment("The Spacequake Shelter's core: what it protects, its HP and repairs.").push("core");
        CORE_RADIUS = b.comment("A lone shelter (not in a bunker) protects everyone within this many blocks. A bunker protects everyone inside it.")
                .defineInRange("standaloneRadius", coR2.standaloneRadius(), 0, 64);
        CORE_STANDALONE_HP = b.comment("A lone shelter's HP (a bunker's comes from its design).").defineInRange("standaloneHp", coR2.standaloneHp(), 1, 1000000);
        CORE_HP_PERCENT = b.comment("Every shelter's HP, in percent.").defineInRange("hpPercent", coR2.hpPercent(), 1, 10000);
        CORE_REGEN = b.comment("HP a minute it repairs by itself (gamerule bunkerSelfRepair).").defineInRange("regenPerMinute", coR2.regenPerMinute(), 0, 1000000);
        CORE_REGEN_DELAY = b.comment("Minutes without damage before it does.").defineInRange("regenDelayMinutes", coR2.regenDelayMinutes(), 0, 1440);
        CORE_FE_PER_HP = b.comment("FE a point of HP costs (0: power doesn't repair it).").defineInRange("fePerHp", coR2.fePerHp(), 0, 1000000);
        CORE_FE_REPAIR = b.comment("Most HP a second power repairs.").defineInRange("feRepairPerSecond", coR2.feRepairPerSecond(), 0, 1000000);
        CORE_CAPACITY = b.comment("FE it holds.").defineInRange("capacity", coR2.capacity(), 0, 100000000);
        CORE_MAX_INPUT = b.comment("FE a tick it takes in.").defineInRange("maxInput", coR2.maxInput(), 0, 10000000);
        CORE_ZONE_MARGIN = b.comment("Blocks added around a bunker's protected space, each way.").defineInRange("zoneMargin", coR2.zoneMargin(), 0, 16);
        BUNKER_REPAIRS = b.comment("Repair materials: \"HP item\" lines (each item repairs that much), used in its slot or on it by hand.")
                .defineListAllowEmpty("repairMaterials", DEFAULT_REPAIRS, o -> o instanceof String);
        CORE_WHOLE_QUAKE = b.comment("true: any shelter with HP in a spacequake's reach stops its whole crater and blast (the old way). false: only",
                "what's inside shelters is spared.").define("wholeQuake", false);
        b.pop();

        Bunker.DamageRules daR = Bunker.DamageRules.DEFAULT;
        b.comment("What wears a shelter's HP down (gamerule bunkerDamage).").push("damage");
        BUNKER_DMG_QUAKE = b.comment("A spacequake that reaches it.").defineInRange("spacequake", daR.spacequake(), 0, 1000000);
        BUNKER_DMG_EXPLOSION = b.comment("An explosion: for each of its bunker's blocks it holds (gamerule bunkerWalls)...")
                .defineInRange("explosionPerBlock", daR.explosionPerBlock(), 0, 100000);
        BUNKER_DMG_EXPLOSION_MAX = b.comment("...up to this much an explosion.").defineInRange("explosionMax", daR.explosionMax(), 0, 1000000);
        BUNKER_DMG_MINING = b.comment("Each Bunker Wall or Bunker Glass of its bunker someone mines.").defineInRange("mining", daR.mining(), 0, 1000000);
        BUNKER_WALL_MINING = b.comment("How long a bunker's walls take to mine, in percent of normal (gamerule bunkerWalls).")
                .defineInRange("wallMiningPercent", daR.wallMiningPercent(), 100, 100000);
        BUNKER_OWNER_EXEMPT = b.comment("Whether its owner mines its walls at the normal speed and for free.").define("ownerExempt", daR.ownerExempt());
        BUNKER_DEM_PERCENT = b.comment("DEM's strikes on it, in percent of their strikes on a Base Core (gamerule bunkerSieges).")
                .defineInRange("demStrikePercent", daR.demStrikePercent(), 0, 10000);
        BUNKER_AST_STRIKE = b.comment("Each AST wizard in reach of it, each second.").defineInRange("astStrike", daR.astStrike(), 0, 100000);
        BUNKER_AST_RANGE = b.comment("How close (to its bunker) they have to be.").defineInRange("astRange", daR.astRange(), 1, 128);
        b.pop();
        b.pop();   // end of [bunkers]

        b.comment("DEM Neural Augmentation (the Wizard Path): implants and Neural Strain. Gamerules: neuralImplants, neuralStrain, strainDebuffs,",
                "strainBlackouts, implantDrawbacks.").push("implants");
        b.comment("The Neural Surgery Station.").push("station");
        Implants.StationRules stationD = Implants.StationRules.DEFAULT;
        IMP_ENABLED_ST = b.comment("false: the station does no surgery (as gamerule neuralImplants false).").define("enabled", stationD.enabled());
        IMP_WIZARDS_ONLY = b.comment("true: only a licensed Wizard's body takes implants.").define("wizardsOnly", stationD.wizardsOnly());
        IMP_CAPACITY_ST = b.comment("FE the station holds.").defineInRange("capacity", stationD.capacity(), 0, 100000000);
        IMP_MAX_INPUT_ST = b.comment("FE a tick it takes in.").defineInRange("maxInput", stationD.maxInput(), 0, 10000000);
        IMP_FE_PER_IMPLANT = b.comment("FE each implant put in or taken out costs.").defineInRange("fePerImplant", stationD.fePerImplant(), 0, 100000000);
        IMP_SURGERY_SECONDS = b.comment("How long surgery takes (stay within reach).").defineInRange("surgerySeconds", stationD.surgerySeconds(), 0, 600);
        IMP_SURGERY_DAMAGE = b.comment("Damage each change does to the patient, in half-hearts (never below one heart).").defineInRange("surgeryDamage", stationD.surgeryDamage(), 0, 100);
        IMP_SURGERY_STRAIN = b.comment("Strain (percent) each implant put in adds.").defineInRange("surgeryStrain", stationD.surgeryStrain(), 0, 100);
        IMP_REACH_ST = b.comment("How close the patient has to stay, in blocks.").defineInRange("reach", stationD.reach(), 1, 32);
        b.pop();
        b.comment("Neural Strain: what builds it, resting, its stages and the blackout (gamerules neuralStrain, strainDebuffs, strainBlackouts).").push("strain");
        Implants.StrainRules strainD = Implants.StrainRules.DEFAULT;
        IMP_PER_HEAT = b.comment("Strain from heat: hundredths of a percent for each point of heat your suit or weapons take.").defineInRange("perHeat", strainD.perHeat(), 0, 10000);
        IMP_PER_TECHNIQUE = b.comment("Strain from a technique, in hundredths of a percent.").defineInRange("perTechnique", strainD.perTechnique(), 0, 10000);
        IMP_PER_MELEE_HIT = b.comment("Strain from a melee hit with Myomer Arm Fibers (their drawback), in hundredths of a percent.").defineInRange("perMeleeHit", strainD.perMeleeHit(), 0, 10000);
        IMP_REST_DELAY_SECONDS = b.comment("Seconds without new strain before it drains.").defineInRange("restDelaySeconds", strainD.restDelaySeconds(), 0, 3600);
        IMP_DRAIN_PER_SECOND = b.comment("Hundredths of a percent it drains a second.").defineInRange("drainPerSecond", strainD.drainPerSecond(), 0, 10000);
        IMP_SLEEP_CLEARS = b.comment("Whether sleeping in a bed clears it.").define("sleepClears", strainD.sleepClears());
        IMP_HEADACHE_PERCENT = b.comment("From here: migraines (nausea now and then).").defineInRange("headachePercent", strainD.headachePercent(), 1, 100);
        IMP_BLUR_PERCENT = b.comment("From here: blurred vision and slowness.").defineInRange("blurPercent", strainD.blurPercent(), 1, 100);
        IMP_HEAVY_PERCENT = b.comment("From here: weakness and mining fatigue too.").defineInRange("heavyPercent", strainD.heavyPercent(), 1, 100);
        IMP_BLACKOUT_SECONDS = b.comment("At 100%: a blackout this long (gamerule strainBlackouts): you can't see or move, your suit's modules are off, you fall slowly.").defineInRange("blackoutSeconds", strainD.blackoutSeconds(), 1, 600);
        IMP_BLACKOUT_AFTER_PERCENT = b.comment("Strain when you come to.").defineInRange("blackoutAfterPercent", strainD.blackoutAfterPercent(), 0, 99);
        IMP_IMPLANTS_OFF_SECONDS = b.comment("Seconds your implants stay offline after a blackout.").defineInRange("implantsOffSeconds", strainD.implantsOffSeconds(), 0, 3600);
        IMP_RESET_ON_DEATH = b.comment("Whether dying clears strain (implants are always kept).").define("resetOnDeath", strainD.resetOnDeath());
        b.pop();
        b.comment("How much implant load a Wizard takes, and what going past it does.").push("tolerance");
        Implants.ToleranceRules toleranceD = Implants.ToleranceRules.DEFAULT;
        IMP_BASE = b.comment("The implant load a Wizard tolerates...").defineInRange("base", toleranceD.base(), 0, 1000);
        IMP_LEVELS_PER_POINT = b.comment("...plus one for each this many Wizard levels (0: none).").defineInRange("levelsPerPoint", toleranceD.levelsPerPoint(), 0, 1000);
        IMP_OVERLOAD_GAIN_PERCENT = b.comment("Each point of load past it: strain builds this much faster, in percent...").defineInRange("overloadGainPercent", toleranceD.overloadGainPercent(), 0, 1000);
        IMP_OVERLOAD_STRAIN_PER_SECOND = b.comment("...and adds this much strain a second, in hundredths of a percent.").defineInRange("overloadStrainPerSecond", toleranceD.overloadStrainPerSecond(), 0, 10000);
        b.pop();
        b.comment("Each implant's load and numbers. Percents unless said. Drawbacks (gamerule implantDrawbacks) are the ones marked -.").push("list");
        Implants.ImplantRules listD = Implants.ImplantRules.DEFAULT;
        IMP_CORTEX_LOAD = b.comment("Cortex Overclock: load (counts toward your tolerance).").defineInRange("cortexLoad", listD.cortexLoad(), 0, 100);
        IMP_CORTEX_BANDWIDTH = b.comment("Cortex Overclock: Realizer bandwidth.").defineInRange("cortexBandwidth", listD.cortexBandwidth(), 0, 10000);
        IMP_CORTEX_RECHARGE_PERCENT = b.comment("Cortex Overclock: faster technique recharge, percent.").defineInRange("cortexRechargePercent", listD.cortexRechargePercent(), 0, 10000);
        IMP_CORTEX_STRAIN_PERCENT = b.comment("Cortex Overclock: - techniques strain you more, percent.").defineInRange("cortexStrainPercent", listD.cortexStrainPercent(), 0, 10000);
        IMP_DAMPENER_LOAD = b.comment("Synaptic Dampener: load (counts toward your tolerance).").defineInRange("dampenerLoad", listD.dampenerLoad(), 0, 100);
        IMP_DAMPENER_STRAIN_PERCENT = b.comment("Synaptic Dampener: slower strain buildup, percent.").defineInRange("dampenerStrainPercent", listD.dampenerStrainPercent(), 0, 10000);
        IMP_DAMPENER_ATTACK_SPEED_PERCENT = b.comment("Synaptic Dampener: - attack speed, percent.").defineInRange("dampenerAttackSpeedPercent", listD.dampenerAttackSpeedPercent(), 0, 10000);
        IMP_OPTICS_LOAD = b.comment("Direct-Link Optics: load (counts toward your tolerance).").defineInRange("opticsLoad", listD.opticsLoad(), 0, 100);
        IMP_OPTICS_DAMAGE_PERCENT = b.comment("Direct-Link Optics: Realizer weapon damage, percent.").defineInRange("opticsDamagePercent", listD.opticsDamagePercent(), 0, 10000);
        IMP_OPTICS_SCANNER_PERCENT = b.comment("Direct-Link Optics: scanner range, percent.").defineInRange("opticsScannerPercent", listD.opticsScannerPercent(), 0, 10000);
        IMP_OPTICS_BLIND_SECONDS = b.comment("Direct-Link Optics: - seconds explosions blind you.").defineInRange("opticsBlindSeconds", listD.opticsBlindSeconds(), 0, 10000);
        IMP_ADRENAL_LOAD = b.comment("Adrenal Stabilizer: load (counts toward your tolerance).").defineInRange("adrenalLoad", listD.adrenalLoad(), 0, 100);
        IMP_ADRENAL_STRAIN_PERCENT = b.comment("Adrenal Stabilizer: slower strain buildup, percent.").defineInRange("adrenalStrainPercent", listD.adrenalStrainPercent(), 0, 10000);
        IMP_ADRENAL_HEALTH_PERCENT = b.comment("Adrenal Stabilizer: health (percent) under which it kicks in.").defineInRange("adrenalHealthPercent", listD.adrenalHealthPercent(), 0, 10000);
        IMP_ADRENAL_SECONDS = b.comment("Adrenal Stabilizer: seconds of Speed and Resistance.").defineInRange("adrenalSeconds", listD.adrenalSeconds(), 0, 10000);
        IMP_ADRENAL_COOLDOWN_SECONDS = b.comment("Adrenal Stabilizer: seconds before it can again.").defineInRange("adrenalCooldownSeconds", listD.adrenalCooldownSeconds(), 0, 10000);
        IMP_ADRENAL_MAX_HEALTH = b.comment("Adrenal Stabilizer: - max health lost (half-hearts).").defineInRange("adrenalMaxHealth", listD.adrenalMaxHealth(), 0, 10000);
        IMP_LUNGS_LOAD = b.comment("Reinforced Lungs: load (counts toward your tolerance).").defineInRange("lungsLoad", listD.lungsLoad(), 0, 100);
        IMP_LUNGS_HEAT_PERCENT = b.comment("Reinforced Lungs: less flight heat, percent.").defineInRange("lungsHeatPercent", listD.lungsHeatPercent(), 0, 10000);
        IMP_LUNGS_AIR = b.comment("Reinforced Lungs: air bonus.").defineInRange("lungsAir", listD.lungsAir(), 0, 10000);
        IMP_LUNGS_DRAIN_PERCENT = b.comment("Reinforced Lungs: - slower strain drain, percent.").defineInRange("lungsDrainPercent", listD.lungsDrainPercent(), 0, 10000);
        IMP_SPINE_LOAD = b.comment("Direct Spinal Interface: load (counts toward your tolerance).").defineInRange("spineLoad", listD.spineLoad(), 0, 100);
        IMP_SPINE_BANDWIDTH = b.comment("Direct Spinal Interface: Realizer bandwidth.").defineInRange("spineBandwidth", listD.spineBandwidth(), 0, 10000);
        IMP_SPINE_BLACKOUT_PERCENT = b.comment("Direct Spinal Interface: - longer blackouts, percent.").defineInRange("spineBlackoutPercent", listD.spineBlackoutPercent(), 0, 10000);
        IMP_SHUNT_LOAD = b.comment("Neural Shunt: load (counts toward your tolerance).").defineInRange("shuntLoad", listD.shuntLoad(), 0, 100);
        IMP_SHUNT_DRAIN_PERCENT = b.comment("Neural Shunt: faster strain drain, percent.").defineInRange("shuntDrainPercent", listD.shuntDrainPercent(), 0, 10000);
        IMP_SHUNT_BANDWIDTH = b.comment("Neural Shunt: - Realizer bandwidth lost.").defineInRange("shuntBandwidth", listD.shuntBandwidth(), 0, 10000);
        IMP_MYOMER_LOAD = b.comment("Myomer Arm Fibers: load (counts toward your tolerance).").defineInRange("myomerLoad", listD.myomerLoad(), 0, 100);
        IMP_MYOMER_DAMAGE_PERCENT = b.comment("Myomer Arm Fibers: attack damage, percent.").defineInRange("myomerDamagePercent", listD.myomerDamagePercent(), 0, 10000);
        IMP_MYOMER_SPEED_PERCENT = b.comment("Myomer Arm Fibers: speed, percent.").defineInRange("myomerSpeedPercent", listD.myomerSpeedPercent(), 0, 10000);
        IMP_GRIP_LOAD = b.comment("Realizer Grip: load (counts toward your tolerance).").defineInRange("gripLoad", listD.gripLoad(), 0, 100);
        IMP_GRIP_HEAT_PERCENT = b.comment("Realizer Grip: less Realizer weapon heat, percent.").defineInRange("gripHeatPercent", listD.gripHeatPercent(), 0, 10000);
        IMP_GRIP_SPEED_PERCENT = b.comment("Realizer Grip: - speed, percent.").defineInRange("gripSpeedPercent", listD.gripSpeedPercent(), 0, 10000);
        IMP_LEGS_LOAD = b.comment("Kinetic Legs: load (counts toward your tolerance).").defineInRange("legsLoad", listD.legsLoad(), 0, 100);
        IMP_LEGS_SPEED_PERCENT = b.comment("Kinetic Legs: speed, percent.").defineInRange("legsSpeedPercent", listD.legsSpeedPercent(), 0, 10000);
        IMP_LEGS_SAFE_FALL = b.comment("Kinetic Legs: blocks of safe falling.").defineInRange("legsSafeFall", listD.legsSafeFall(), 0, 10000);
        IMP_LEGS_FLIGHT_PERCENT = b.comment("Kinetic Legs: - flight speed lost, percent.").defineInRange("legsFlightPercent", listD.legsFlightPercent(), 0, 10000);
        IMP_WEAVE_LOAD = b.comment("Subdermal Weave: load (counts toward your tolerance).").defineInRange("weaveLoad", listD.weaveLoad(), 0, 100);
        IMP_WEAVE_ARMOR = b.comment("Subdermal Weave: armor.").defineInRange("weaveArmor", listD.weaveArmor(), 0, 10000);
        IMP_WEAVE_TOUGHNESS = b.comment("Subdermal Weave: armor toughness.").defineInRange("weaveToughness", listD.weaveToughness(), 0, 10000);
        IMP_WEAVE_SLOW_PERCENT = b.comment("Subdermal Weave: - speed lost, percent.").defineInRange("weaveSlowPercent", listD.weaveSlowPercent(), 0, 10000);
        b.pop();
        b.pop();   // end of [implants]

        b.comment("Non-combat Angel uses: what a spirit's Angel does besides fighting, from the quick wheel (✧). Gamerules: angelUses,",
                "angelBlockEdits, angelBuilding, angelFarming, angelTravel, angelHelping.").push("angelUses");
        b.comment("Who pays what, and what protects blocks.").push("general");
        AngelUses.GeneralRules auD = AngelUses.GeneralRules.DEFAULT;
        AU_ENABLED = b.comment("false: no Angel uses at all (as gamerule angelUses false).").define("enabled", auD.enabled());
        AU_SHIDO_COST_PERCENT = b.comment("What a Shido pays, in percent of a use's cost (he draws on sealed spirits).").defineInRange("shidoCostPercent", auD.shidoCostPercent(), 0, 1000);
        AU_SHIDO_POWER_PERCENT = b.comment("How much of a use's reach and size a Shido gets, in percent.").defineInRange("shidoPowerPercent", auD.shidoPowerPercent(), 1, 1000);
        AU_MIMIC_POWER_PERCENT = b.comment("How much of a use's reach and size Haniel gets mimicking someone else's Angel, in percent.").defineInRange("mimicPowerPercent", auD.mimicPowerPercent(), 1, 1000);
        AU_ALERT_AST = b.comment("Whether using one sets off AST alerts, as a combat skill does.").define("alertAst", auD.alertAst());
        AU_SPAWN_PROTECTION = b.comment("Whether spawn protection and the world border stop them changing blocks.").define("spawnProtection", auD.spawnProtection());
        AU_BUNKERS = b.comment("Whether they leave a bunker's blocks alone (while its core has HP).").define("bunkers", auD.bunkers());
        AU_BUNKER_OWNERS = b.comment("...except in the owner's own bunker.").define("bunkerOwners", auD.bunkerOwners());
        AU_CLAIM_EVENTS = b.comment("Whether each block they change asks other mods first (the break and place events a player's own would send), so land",
                "claims hold.").define("claimEvents", auD.claimEvents());
        AU_DROPS_AT_FEET = b.comment("Whether what they cut drops at her feet (false: where it stood).").define("dropsAtFeet", auD.dropsAtFeet());
        AU_STRUCTURES = b.comment("The kinds of structure Seek Structure and Grim Index (Places) look for, one after another: structure tags.")
                .defineListAllowEmpty("structures", auD.structures(), o -> o instanceof String);
        b.pop();
        b.comment("Each use: on or off, its Reiryoku cost, recharge, the spirit level it needs, and its numbers.").push("list");
        for (AngelUses.Use u : AngelUses.Use.values()) {
            AngelUses.UseRules ud = u.defaults();
            b.comment(u.title + " (" + AngelUses.spiritTitle(u.spirit) + ", " + u.group.title + "): " + AngelUses.describe(u, AngelUses.Rules.DEFAULT)).push(u.id());
            ModConfigSpec.BooleanValue en = b.comment("false: it's off.").define("enabled", ud.enabled());
            ModConfigSpec.IntValue cost = b.comment("Reiryoku it costs.").defineInRange("cost", ud.cost(), 0, 10000);
            ModConfigSpec.IntValue cd = b.comment("Seconds it recharges.").defineInRange("cooldownSeconds", ud.cooldownSeconds(), 0, 86400);
            ModConfigSpec.IntValue lv = b.comment("The spirit level it needs.").defineInRange("level", ud.level(), 0, 1000);
            java.util.List<ModConfigSpec.IntValue> ps = new java.util.ArrayList<>();
            for (int i = 0; i < u.kind.params.size(); i++) {
                AngelUses.Param pa = u.kind.params.get(i);
                ps.add(b.comment(pa.about() + ".").defineInRange(pa.name(), ud.params()[i], pa.min(), pa.max()));
            }
            AU_LIST.put(u, new UseValues(en, cost, cd, lv, java.util.List.copyOf(ps)));
            b.pop();
        }
        b.pop();
        b.pop();   // end of [angelUses]

        b.comment("Orbit: the asteroid field above the world, its ores, and shuttles to get there. Gamerules: orbitTravel, shuttleFuel,",
                "shuttleDamage. The field's shape is fixed when its chunks are made: changing it only changes chunks not yet made.").push("orbit");
        Orbit.FieldRules fD = Orbit.FieldRules.DEFAULT;
        b.comment("The asteroid field: a grid of cells, some with an asteroid.").push("field");
        OR_CELL = b.comment("Cell size, blocks (one asteroid at most in each).").defineInRange("cell", fD.cell(), 16, 256);
        OR_DENSITY = b.comment("Share of cells with an asteroid, percent.").defineInRange("densityPercent", fD.densityPercent(), 0, 100);
        OR_MIN_RADIUS = b.comment("Smallest asteroid radius, blocks.").defineInRange("minRadius", fD.minRadius(), 2, 120);
        OR_MAX_RADIUS = b.comment("Largest asteroid radius, blocks (kept inside its cell).").defineInRange("maxRadius", fD.maxRadius(), 2, 120);
        OR_MIN_Y = b.comment("Lowest an asteroid's centre sits.").defineInRange("minY", fD.minY(), 0, 319);
        OR_MAX_Y = b.comment("Highest an asteroid's centre sits.").defineInRange("maxY", fD.maxY(), 0, 319);
        OR_ROUGHNESS = b.comment("How rough their surfaces are, percent of radius.").defineInRange("roughnessPercent", fD.roughnessPercent(), 0, 60);
        OR_W_ROCKY = b.comment("How often rocky ones come (weight).").defineInRange("rockyWeight", fD.rockyWeight(), 0, 1000);
        OR_W_ICY = b.comment("How often icy ones come (weight).").defineInRange("icyWeight", fD.icyWeight(), 0, 1000);
        OR_W_METALLIC = b.comment("How often dense metallic ones (with Realizite cores) come (weight).").defineInRange("metallicWeight", fD.metallicWeight(), 0, 1000);
        OR_W_CRYSTALLINE = b.comment("How often hollow crystalline ones (lined with Monocrystal) come (weight).").defineInRange("crystallineWeight", fD.crystallineWeight(), 0, 1000);
        b.pop();
        Orbit.OreRules oD = Orbit.OreRules.DEFAULT;
        b.comment("What's inside them.").push("ores");
        OR_CORE = b.comment("A metallic asteroid's core, percent of its radius.").defineInRange("corePercent", oD.corePercent(), 0, 100);
        OR_REALIZITE = b.comment("Share of the core that's Exospheric Realizite, percent.").defineInRange("realizitePercent", oD.realizitePercent(), 0, 100);
        OR_IRON = b.comment("Iron ore in rocky and metallic rock, percent.").defineInRange("ironPercent", oD.ironPercent(), 0, 100);
        OR_COPPER = b.comment("Copper ore in rocky rock, percent.").defineInRange("copperPercent", oD.copperPercent(), 0, 100);
        OR_CLUSTER = b.comment("How thickly Zero-G Monocrystal lines a crystalline hollow, percent.").defineInRange("clusterPercent", oD.clusterPercent(), 0, 100);
        OR_FISSURE = b.comment("Asteroids with a Spacequake Fissure on them, per thousand (very rare).").defineInRange("fissurePerMille", oD.fissurePerMille(), 0, 1000);
        b.pop();
        Orbit.TravelRules tD = Orbit.TravelRules.DEFAULT;
        b.comment("Getting there and back.").push("travel");
        OR_LAUNCH_ALTITUDE = b.comment("The height a shuttle crosses into orbit at, over the overworld.").defineInRange("launchAltitude", tD.launchAltitude(), 64, 2000);
        OR_ARRIVAL_Y = b.comment("Where it comes out in orbit.").defineInRange("arrivalY", tD.arrivalY(), 1, 319);
        OR_REENTRY_Y = b.comment("How low in orbit it falls back to the world.").defineInRange("reentryY", tD.reentryY(), -64, 319);
        OR_RETURN_Y = b.comment("Where it comes out above the world.").defineInRange("returnY", tD.returnY(), -64, 2000);
        OR_FALL_TO_EARTH = b.comment("Whether anyone falling out of the field without a shuttle falls to Earth (false: the void).").define("fallToEarth", tD.fallToEarth());
        OR_SCALE = b.comment("The x/z scale between them, percent (100: right above where you left).").defineInRange("scalePercent", tD.scalePercent(), 1, 10000);
        b.pop();
        String[] dn = {"hull", "thrusters", "shields", "hullHp", "battery", "cellCapacity", "orbitCells", "speedPercent", "accelPercent", "idleFe", "thrustFe"};
        String[] da = {"Hull plating it's built from", "Flight Thrusters III it's built from", "Heat shield tiles it's built from", "Its hull (health)",
                "Its battery, FE", "Condensed Reiryoku Cells it carries", "Cells breaking orbit burns", "Its top speed, percent of a block a tick",
                "How quickly it gets there, percent of a block a tick", "FE a tick while flown", "FE a tick at full thrust"};
        int[] dmax = {64, 4, 64, 1000, 100_000_000, 64, 64, 1000, 100, 100_000, 100_000};
        int[] dmin = {0, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0};
        for (int k = 0; k < 2; k++) {
            Orbit.DesignRules dr = k == 0 ? Orbit.DesignRules.POD : Orbit.DesignRules.CRUISER;
            int[] v = {dr.hull(), dr.thrusters(), dr.shields(), dr.hullHp(), dr.battery(), dr.cellCapacity(), dr.orbitCells(), dr.speedPercent(), dr.accelPercent(), dr.idleFe(), dr.thrustFe()};
            b.comment(k == 0 ? "The Ratatoskr Pod: one seat, quick and light." : "The DEM Drop-Cruiser: three seats, a big hold, slower.").push(k == 0 ? "pod" : "cruiser");
            for (int i = 0; i < 11; i++) (k == 0 ? OR_POD : OR_CRUISER)[i] = b.comment(da[i] + ".").defineInRange(dn[i], v[i], dmin[i], dmax[i]);
            b.pop();
        }
        Orbit.PadRules pD = Orbit.PadRules.DEFAULT;
        b.comment("The Orbital Launch Pad's Launch Control console.").push("pad");
        OR_PAD_CAPACITY = b.comment("Its FE store.").defineInRange("capacity", pD.capacity(), 1, 100_000_000);
        OR_PAD_INPUT = b.comment("FE a tick it takes in.").defineInRange("maxInput", pD.maxInput(), 1, 10_000_000);
        OR_PAD_ASSEMBLE = b.comment("FE building a shuttle costs.").defineInRange("assembleFe", pD.assembleFe(), 0, 100_000_000);
        OR_PAD_CHARGE = b.comment("FE a tick it charges a docked shuttle with.").defineInRange("chargePerTick", pD.chargePerTick(), 0, 10_000_000);
        OR_PAD_ANYONE = b.comment("Whether anyone may board a shuttle (false: only whoever built it).").define("anyoneBoards", pD.anyoneBoards());
        b.pop();
        Orbit.CondenserRules cD = Orbit.CondenserRules.DEFAULT;
        b.comment("The Reiryoku Condenser: full Reiryoku Containers into Condensed Reiryoku Cells.").push("condenser");
        OR_CON_CAPACITY = b.comment("Its FE store.").defineInRange("capacity", cD.capacity(), 1, 100_000_000);
        OR_CON_INPUT = b.comment("FE a tick it takes in.").defineInRange("maxInput", cD.maxInput(), 1, 10_000_000);
        OR_CON_PER_CELL = b.comment("Reiryoku in a cell.").defineInRange("reiryokuPerCell", cD.reiryokuPerCell(), 1, 1_000_000);
        OR_CON_FE = b.comment("FE a cell costs.").defineInRange("fePerCell", cD.fePerCell(), 0, 100_000_000);
        OR_CON_SECONDS = b.comment("Seconds a cell takes.").defineInRange("seconds", cD.seconds(), 1, 3600);
        b.pop();
        OrbitLife.LifeRules lD = OrbitLife.LifeRules.DEFAULT;
        b.comment("Air in orbit: what keeps you breathing (a shuttle, a sealed room, a Territory Shield's dome, a Wizard's Territory, an Astral Dress).").push("life");
        LF_VACUUM = b.comment("false: orbit is breathable (as gamerule orbitVacuum false).").define("vacuum", lD.vacuum());
        LF_MAX_AIR = b.comment("Air, in ticks (300: the air bar's ten bubbles, 15 seconds).").defineInRange("maxAir", lD.maxAir(), 20, 72000);
        LF_DRAIN = b.comment("Air lost a tick in open vacuum.").defineInRange("drainPerTick", lD.drainPerTick(), 0, 300);
        LF_REFILL = b.comment("Air back a tick wherever there's air.").defineInRange("refillPerTick", lD.refillPerTick(), 1, 300);
        LF_DAMAGE = b.comment("Damage a second once the air's gone (2: a heart).").defineInRange("damage", Math.round(lD.damage()), 0, 1000);
        LF_BASIC_PERCENT = b.comment("A basic-tier Astral Dress: the air goes at this percent of the open vacuum's speed (middle and high tiers keep it all in).").defineInRange("basicDressPercent", lD.basicDressPercent(), 0, 100);
        LF_DRESS_REIRYOKU = b.comment("Reiryoku an Astral Dress uses holding the vacuum out...").defineInRange("dressReiryoku", lD.dressReiryoku(), 0, 1000);
        LF_DRESS_SECONDS = b.comment("...every this many seconds.").defineInRange("dressEverySeconds", lD.dressEverySeconds(), 1, 3600);
        LF_TERRITORY = b.comment("A Wizard's Territory holding the air in: strength it gives up a second, in tenths of a point.").defineInRange("territoryPerSecond", lD.territoryPerSecond(), 0, 10000);
        LF_TERRITORY_HEAT = b.comment("...and heat a second (points).").defineInRange("territoryHeat", lD.territoryHeat(), 0, 100);
        LF_SHARE = b.comment("How close (blocks) an ally must be to breathe in a Wizard's Territory (who pays for it). 0: nobody shares.").defineInRange("territoryShare", lD.territoryShare(), 0, 16);
        b.pop();
        OrbitLife.AtmosphereRules aD = OrbitLife.AtmosphereRules.DEFAULT;
        b.comment("The Atmosphere Generator: ice and FE into air for a sealed room.").push("atmosphere");
        AT_CAPACITY = b.comment("Its FE store.").defineInRange("capacity", aD.capacity(), 1, 100_000_000);
        AT_INPUT = b.comment("FE a tick it takes in.").defineInRange("maxInput", aD.maxInput(), 1, 10_000_000);
        AT_MAX_VOLUME = b.comment("The biggest room it fills, in blocks of air.").defineInRange("maxVolume", aD.maxVolume(), 1, 32768);
        AT_RADIUS = b.comment("How far from it a room may reach (any further: a leak).").defineInRange("radius", aD.radius(), 2, 64);
        AT_BASE_FE = b.comment("FE a tick while it holds a room...").defineInRange("baseFe", aD.baseFe(), 0, 100_000);
        AT_FE_PER_100 = b.comment("...plus this for every 100 blocks of it.").defineInRange("fePer100", aD.fePer100(), 0, 100_000);
        AT_ROOM_PER_ICE = b.comment("A block of ice keeps this many blocks of room breathable...").defineInRange("roomPerIce", aD.roomPerIce(), 1, 100_000);
        AT_SECONDS_PER_ICE = b.comment("...for this many seconds (packed ice 9 times as long, blue ice 81).").defineInRange("secondsPerIce", aD.secondsPerIce(), 1, 1_000_000);
        b.pop();
        OrbitLife.GravityRules gD = OrbitLife.GravityRules.DEFAULT;
        b.comment("Low gravity in orbit.").push("gravity");
        GR_LOW = b.comment("false: normal gravity (as gamerule orbitLowGravity false).").define("lowGravity", gD.lowGravity());
        GR_GRAVITY = b.comment("Gravity, percent.").defineInRange("gravityPercent", gD.gravityPercent(), 1, 100);
        GR_FALL = b.comment("Fall damage, percent.").defineInRange("fallDamagePercent", gD.fallDamagePercent(), 0, 100);
        GR_JUMP = b.comment("Jump strength, percent (low gravity already makes jumps higher).").defineInRange("jumpPercent", gD.jumpPercent(), 0, 200);
        GR_KNOCKBACK = b.comment("Knockback, percent: nothing up there stops you drifting.").defineInRange("knockbackPercent", gD.knockbackPercent(), 0, 1000);
        GR_THINGS = b.comment("Arrows, thrown things and drops: percent of their gravity.").defineInRange("thingsPercent", gD.thingsPercent(), 0, 100);
        b.pop();
        OrbitLife.FlareRules flD = OrbitLife.FlareRules.DEFAULT;
        b.comment("Solar flares in orbit.").push("flares");
        FL_ON = b.comment("false: none (as gamerule solarFlares false).").define("flares", flD.flares());
        FL_MIN = b.comment("The shortest gap between flares, minutes.").defineInRange("minMinutes", flD.minMinutes(), 1, 1440);
        FL_MAX = b.comment("The longest, minutes.").defineInRange("maxMinutes", flD.maxMinutes(), 1, 1440);
        FL_WARNING = b.comment("The warning before one, seconds.").defineInRange("warningSeconds", flD.warningSeconds(), 0, 600);
        FL_SECONDS = b.comment("How long one lasts, seconds.").defineInRange("flareSeconds", flD.flareSeconds(), 1, 600);
        FL_DAMAGE = b.comment("Its damage every two seconds to anyone in the open (2: a heart).").defineInRange("damage", Math.round(flD.damage()), 0, 1000);
        FL_SHADE = b.comment("How far away rock still shades you from it, blocks.").defineInRange("shadeRange", flD.shadeRange(), 1, 256);
        FL_SHUTTLE = b.comment("FE it drains a second from a shuttle in the open.").defineInRange("shuttleDrain", flD.shuttleDrain(), 0, 10_000_000);
        FL_HEAT = b.comment("Heat it adds to an exposed Wizard's CR-Unit a second (points).").defineInRange("heat", flD.heat(), 0, 100);
        FL_SOLAR = b.comment("Solar panels in orbit: percent of their noon output, always.").defineInRange("solarPercent", flD.solarPercent(), 0, 1000);
        FL_FLARE_SOLAR = b.comment("...and during a flare.").defineInRange("flareSolarPercent", flD.flareSolarPercent(), 0, 1000);
        b.pop();
        OrbitLife.DerelictRules dD = OrbitLife.DerelictRules.DEFAULT;
        b.comment("Derelicts in the asteroid field: DEM satellites and wrecked cruisers. Their guards and loot are the DEM wrecks' ([ships], [loot]).").push("derelicts");
        DE_GENERATE = b.comment("Whether new chunks of the field get them.").define("generate", dD.generate());
        DE_PER_MILLE = b.comment("How many of the field's empty cells hold one, per thousand.").defineInRange("perMille", dD.perMille(), 0, 1000);
        DE_CRUISERS = b.comment("How many of them are wrecked cruisers (the rest satellites), percent.").defineInRange("cruiserPercent", dD.cruiserPercent(), 0, 100);
        b.pop();
        b.pop();   // end of [orbit]

        b.comment("The custom CR-Unit (docs/33): what its parts do, the Zero-G Foundry that makes them, and the Realizer Cores' powers.").push("customSuit");
        CustomSuit.SuitRules suD = CustomSuit.SuitRules.DEFAULT;
        b.comment("What a custom suit gives. Each piece's armour comes from its frame; the Wiring Suit's reactor and core, and the boots'",
                "thrusters, do the rest. A suit's numbers are set when a piece is built (armour) or worn (the rest).").push("suit");
        SU_SUIT = b.comment("Realizer bandwidth a custom Wiring Suit runs by itself (a Mk III's runs 16).").defineInRange("suitBandwidth", suD.suitBandwidth(), 0, 100);
        SU_PIECE = b.comment("Bandwidth each other custom piece worn adds (a Mk III piece adds 3).").defineInRange("pieceBandwidth", suD.pieceBandwidth(), 0, 30);
        String[] pieceNames = {"Headgear", "Suit", "Legs", "Boots"};
        for (CustomSuit.Frame f : CustomSuit.Frame.values()) {
            int i = f.ordinal();
            b.comment("The " + f.title + " frame.").push(f.name().toLowerCase(java.util.Locale.ROOT));
            for (int k = 0; k < 4; k++) {
                SU_FRAME[i][k] = b.comment("Armour of its " + pieceNames[k].toLowerCase(java.util.Locale.ROOT) + ".")
                        .defineInRange("armor" + pieceNames[k], suD.frameArmor()[i * 4 + k], 0, 30);
            }
            SU_FRAME[i][4] = b.comment("Armour toughness of each piece.").defineInRange("toughness", suD.frameToughness()[i], 0, 20);
            SU_FRAME[i][5] = b.comment("Knockback resistance of each piece, in hundredths.").defineInRange("knockback", suD.frameKnockback()[i], 0, 100);
            SU_FRAME[i][6] = b.comment("A whole set's walking speed, in percent more (or less); each piece gives a quarter.").defineInRange("speedPercent", suD.frameSpeed()[i], -50, 100);
            SU_FRAME[i][7] = b.comment("The Territory's strength with this frame's Wiring Suit, in percent.").defineInRange("territoryPercent", suD.frameTerritory()[i], 0, 500);
            b.pop();
        }
        for (CustomSuit.Reactor rc : CustomSuit.Reactor.values()) {
            int i = rc.ordinal();
            b.comment("The " + rc.title + " Reactor.").push(rc.name().toLowerCase(java.util.Locale.ROOT) + "Reactor");
            SU_REACTOR[i][0] = b.comment("Bandwidth it adds.").defineInRange("bandwidth", suD.reactorBandwidth()[i], 0, 50);
            SU_REACTOR[i][1] = b.comment("Heat the suit holds on top (a suit holds 100).").defineInRange("heat", suD.reactorHeat()[i], 0, 200);
            SU_REACTOR[i][2] = b.comment("How fast the suit sheds heat, in percent.").defineInRange("coolingPercent", suD.reactorCooling()[i], 0, 500);
            b.pop();
        }
        for (CustomSuit.Thrusters th : CustomSuit.Thrusters.values()) {
            int i = th.ordinal();
            b.comment("The " + th.title + " Thrusters (in the boots).").push(th.name().toLowerCase(java.util.Locale.ROOT) + "Thrusters");
            SU_THRUSTERS[i][0] = b.comment("Flight speed, in percent.").defineInRange("speedPercent", suD.thrusterSpeed()[i], 0, 500);
            SU_THRUSTERS[i][1] = b.comment("Flight heat, in percent.").defineInRange("heatPercent", suD.thrusterHeat()[i], 0, 500);
            b.pop();
        }
        b.pop();
        CustomSuit.FoundryRules foD = CustomSuit.FoundryRules.DEFAULT;
        b.comment("The Zero-G Foundry: it only works in orbit (gamerule foundryAnywhere: anywhere). One job at a time.").push("foundry");
        FO_CAPACITY = b.comment("FE it holds.").defineInRange("capacity", foD.capacity(), 1000, 100_000_000);
        FO_INPUT = b.comment("FE it takes in a tick.").defineInRange("maxInput", foD.maxInput(), 1, 1_000_000);
        FO_FE = b.comment("FE a job uses each tick.").defineInRange("fePerTick", foD.fePerTick(), 0, 1_000_000);
        FO_PART_SECONDS = b.comment("Seconds to make a part.").defineInRange("partSeconds", foD.partSeconds(), 1, 3600);
        FO_PIECE_SECONDS = b.comment("Seconds to build a piece.").defineInRange("pieceSeconds", foD.pieceSeconds(), 1, 3600);
        for (int k = 0; k < 4; k++) {
            FO_PLATING[k] = b.comment("Frame plating a " + pieceNames[k].toLowerCase(java.util.Locale.ROOT) + " piece takes.").defineInRange("plating" + pieceNames[k], foD.plating()[k], 0, 64);
        }
        b.comment("What making each part takes from the maker's inventory: \"count item_id\" lines (tags with #).").push("partMaterials");
        for (CustomSuit.Part pt : CustomSuit.Part.values()) {
            FO_MATERIALS[pt.ordinal()] = b.comment(pt.title + (pt.makes > 1 ? " (makes " + pt.makes + ")." : "."))
                    .defineListAllowEmpty(camel(pt.id), CustomSuit.MATERIALS.get(pt.ordinal()), o -> o instanceof String);
        }
        b.pop();
        b.pop();
        CustomSuit.PowerRules poD = CustomSuit.PowerRules.DEFAULT;
        b.comment("The Realizer Cores' powers (quick wheel, with a custom Wiring Suit). Heat in percent of the suit's; recharge in seconds.",
                "Gamerule corePowers false turns them off.").push("powers");
        String[][] what = {{"heat", "recharge", "damage", "range", "through"}, {"heat", "recharge", "seconds", "radius"},
                {"heat", "recharge", "distance", "untouchableTicks"}, {"heat", "recharge", "range", "radius", "seconds", "damage"}};
        String[][] powerAbout = {{"Heat.", "Recharge (s).", "Damage (raised as a sniper shot is, by Firepower, Overclock...).", "How far (blocks).", "How many it goes through."},
                {"Heat.", "Recharge (s).", "How long the dome lasts (s).", "Its radius (blocks)."},
                {"Heat.", "Recharge (s).", "How far she blinks (blocks).", "Ticks nothing can hurt her after."},
                {"Heat.", "Recharge (s).", "How far away it can be (blocks).", "What it pulls in (blocks round).", "How long it pulls (s).", "The slam's damage."}};
        ModConfigSpec.IntValue[][] into = {PO_LANCE, PO_AEGIS, PO_PHANTOM, PO_GRAVITON};
        for (CustomSuit.Core c : CustomSuit.Core.values()) {
            int i = c.ordinal();
            b.comment(c.power.substring(2) + " (" + c.title + " Core).").push(c.name().toLowerCase(java.util.Locale.ROOT));
            for (int k = 0; k < what[i].length; k++) into[i][k] = b.comment(powerAbout[i][k]).defineInRange(what[i][k], poD.of(c)[k], 0, 10_000);
            b.pop();
        }
        b.pop();
        b.pop();   // end of [customSuit]

        b.comment("Monocrystal cyberware (docs/34): implants refined with Monocrystal, the Monocrystal tier, the special ones. The",
                "originals' numbers are under [implants]; gamerule implantPowers turns the special ones' powers off.").push("cyberware");
        b.comment("Every number. Percents unless said; seconds unless said.").push("list");
        String[] cyAbout = {
            "refinedBenefitPercent", "A refined implant's good, in percent of the original's.",
            "refinedDrawbackPercent", "A refined implant's drawback, in percent of the original's.",
            "refinedExtraLoad", "A refined implant's load: the original's and this.",
            "latticeLoad", "Lattice Cortex: its load.",
            "latticeBandwidth", "Lattice Cortex: Realizer bandwidth.",
            "latticeRechargePercent", "Lattice Cortex: faster recharge (techniques, core and implant powers), percent.",
            "latticeStrainPercent", "Lattice Cortex: techniques strain her this much more, percent.",
            "monoOpticsLoad", "Monocrystal Optics: its load.",
            "monoOpticsDamagePercent", "Monocrystal Optics: Realizer weapon damage, percent more.",
            "monoOpticsScannerPercent", "Monocrystal Optics: Reiryoku Scanner range, percent more.",
            "monoOpticsBlindSeconds", "Monocrystal Optics: how long explosions and solar flares blind her.",
            "heartLoad", "Crystal Heart: its load.",
            "heartHealth", "Crystal Heart: max health (2 is a heart).",
            "heartStrainPercent", "Crystal Heart: strain builds this much slower, percent.",
            "heartFirePercent", "Crystal Heart: fire hurts her this much more, percent.",
            "vacuumLungsLoad", "Vacuum Lungs: its load.",
            "vacuumAirPercent", "Vacuum Lungs: how fast orbit's vacuum takes her air, percent of the usual.",
            "vacuumHeatPercent", "Vacuum Lungs: flight makes this much less heat, percent.",
            "vacuumDrainPercent", "Vacuum Lungs: strain drains this much slower, percent.",
            "latticeSpineLoad", "Lattice Spine: its load.",
            "latticeSpineBandwidth", "Lattice Spine: Realizer bandwidth.",
            "latticeSpineStrainPercent", "Lattice Spine: strain builds this much faster, percent.",
            "edgeLoad", "Monocrystal Edge: its load.",
            "edgeDamagePercent", "Monocrystal Edge: attack damage, percent more.",
            "edgeSpeedPercent", "Monocrystal Edge: attack speed, percent more.",
            "edgeMeleeStrain", "Monocrystal Edge: strain each melee hit, hundredths of a percent.",
            "zeroGLoad", "Zero-G Legs: its load.",
            "zeroGSpeedPercent", "Zero-G Legs: speed, percent more.",
            "zeroGSafeFall", "Zero-G Legs: blocks more of safe falling.",
            "zeroGFlightPercent", "Zero-G Legs: flight speed, percent less.",
            "crystalSkinLoad", "Crystal Skin: its load.",
            "crystalSkinArmor", "Crystal Skin: armor.",
            "crystalSkinToughness", "Crystal Skin: armor toughness.",
            "crystalSkinProjectilePercent", "Crystal Skin: projectiles do this much less, percent.",
            "crystalSkinSlowPercent", "Crystal Skin: speed, percent less.",
            "oracleLoad", "Oracle Jack: its load.",
            "oracleRadius", "Neural Scan: how far (blocks).",
            "oracleSeconds", "Neural Scan: how long they glow.",
            "oracleStrain", "Neural Scan: strain, hundredths of a percent.",
            "oracleRecharge", "Neural Scan: recharge.",
            "vectorLoad", "Vector Legs: its load.",
            "vectorDistance", "Zero-G Dash: about how far (blocks).",
            "vectorStrain", "Zero-G Dash: strain, hundredths of a percent.",
            "vectorRecharge", "Zero-G Dash: recharge.",
            "resonanceLoad", "Resonance Heart: its load.",
            "resonanceStrainPercent", "Overpulse: the share of the heat it vents that becomes strain, percent.",
            "resonanceRecharge", "Overpulse: recharge.",
            "phaseLoad", "Phase Skin: its load.",
            "phaseCooldown", "Phase Skin: seconds between saves.",
            "phaseUntouchableTicks", "Phase Skin: ticks nothing can hurt her after.",
            "phaseStrain", "Phase Skin: strain each save, hundredths of a percent.",
            "foundrySeconds", "Seconds the Zero-G Foundry takes to make one."
        };
        java.util.Map<String, String> cyWords = new java.util.HashMap<>();
        for (int k = 0; k + 1 < cyAbout.length; k += 2) cyWords.put(cyAbout[k], cyAbout[k + 1]);
        java.lang.reflect.RecordComponent[] cyParts = Implants.MonoRules.class.getRecordComponents();
        CY_LIST = new ModConfigSpec.IntValue[cyParts.length];
        for (int k = 0; k < cyParts.length; k++) {
            String name = cyParts[k].getName();
            CY_LIST[k] = b.comment(cyWords.getOrDefault(name, name)).defineInRange(name, monoDefault(k), 0, 100_000);
        }
        b.pop();
        b.comment("What the Zero-G Foundry takes to make each: \"count item_id\" lines (tags with #).").push("implantMaterials");
        java.util.List<Implants.Implant> made = Implants.Implant.foundry();
        for (int k = 0; k < made.size(); k++) {
            Implants.Implant im = made.get(k);
            CY_MATERIALS[k] = b.comment(im.title + ".").defineListAllowEmpty(camel(im.id()), Implants.materials(im), o -> o instanceof String);
        }
        b.pop();
        b.pop();   // end of [cyberware]

        b.comment("The Earth–orbit uplink (docs/35): an Uplink Dish on Earth, linked to its owner's Uplink Array in orbit. Gamerule",
                "orbitalStrikes turns strikes off; gamerule orbitalStrikeCraters lets them dig craters.").push("uplink");
        Uplink.Rules upD = Uplink.Rules.DEFAULT;
        UP_CAPACITY = b.comment("FE the dish holds.").defineInRange("capacity", upD.capacity(), 1, 1_000_000_000);
        UP_INPUT = b.comment("FE a tick it takes in.").defineInRange("maxInput", upD.maxInput(), 1, 1_000_000_000);
        UP_DECRYPT_SECONDS = b.comment("Seconds decrypting a DEM Data Core takes.").defineInRange("decryptSeconds", upD.decryptSeconds(), 1, 36_000);
        UP_DECRYPT_FE = b.comment("FE a tick while decrypting.").defineInRange("decryptFePerTick", upD.decryptFePerTick(), 0, 1_000_000);
        UP_SCAN_RADIUS = b.comment("How far a scan looks, blocks each way (it can strike as far, round).").defineInRange("scanRadius", upD.scanRadius(), 16, 512);
        UP_SCAN_FE = b.comment("FE a scan takes.").defineInRange("scanFe", upD.scanFe(), 0, 1_000_000_000);
        UP_SCAN_COOLDOWN = b.comment("Seconds between scans.").defineInRange("scanCooldown", upD.scanCooldown(), 0, 36_000);
        UP_STRIKE_FE = b.comment("FE a strike takes.").defineInRange("strikeFe", upD.strikeFe(), 0, 1_000_000_000);
        UP_STRIKE_COOLDOWN = b.comment("Seconds between strikes (from one dish).").defineInRange("strikeCooldown", upD.strikeCooldown(), 0, 360_000);
        UP_STRIKE_WARNING = b.comment("Ticks of warning (the beam from the sky) before a strike lands.").defineInRange("strikeWarningTicks", upD.strikeWarningTicks(), 0, 1200);
        UP_STRIKE_RADIUS = b.comment("How far from where it lands a strike hurts, blocks.").defineInRange("strikeRadius", upD.strikeRadius(), 0, 32);
        UP_STRIKE_DAMAGE = b.comment("Its damage where it lands (2 is a heart).").defineInRange("strikeDamage", upD.strikeDamage(), 0, 10_000);
        UP_STRIKE_EDGE = b.comment("Its damage at the edge, percent of that.").defineInRange("strikeEdgePercent", upD.strikeEdgePercent(), 0, 100);
        UP_CRATER = b.comment("A crater's radius, blocks (only with gamerule orbitalStrikeCraters).").defineInRange("craterRadius", upD.craterRadius(), 0, 8);
        UP_FAMILIES = b.comment("What a decrypted core can become: \"family weight\" lines (Fabricator Blueprint families: mk1_suit, basic_weapons,",
                "license, modules_1, mk2_suit, modules_2, sniper, mk3_suit, modules_3, blaster, dem_mk2, dem_mk3).")
                .defineListAllowEmpty("families", Uplink.FAMILIES, o -> o instanceof String);
        b.comment("The blueprint's quality: each one's weight.").push("blueprintQuality");
        String[] qualities = {"common", "uncommon", "rare", "epic", "legendary"};
        for (int k = 0; k < 5; k++) UP_QUALITY[k] = b.defineInRange(qualities[k], Uplink.QUALITY[k], 0, 10_000);
        b.pop();
        b.pop();   // end of [uplink]

        b.comment("The Moon (docs/36): getting there from orbit, its low gravity, its land, DEM's Hidden Lunar Ark, the crashed ships.",
                "Gamerules moonTravel, moonLowGravity and moonVacuum switch them. The land, the Ark and the ships are fixed when their",
                "chunks are made: changing them only changes chunks not yet made.").push("moon");
        moonSection(b, "moonTravel", "Getting there and back.", Moon.TravelRules.DEFAULT, java.util.Map.of(
                "leaveOrbitY", "A shuttle climbing past this height in orbit leaves for the Moon.", "arrivalY", "It comes out this high on the Moon.",
                "returnY", "Climbing past this height on the Moon takes it back to orbit.", "orbitArrivalY", "It comes out this high in orbit.",
                "scalePercent", "Orbit's x/z to the Moon's, percent (no beacon: it lands below where it left, scaled).",
                "maxLanding", "No landing further than this from the Moon's middle.", "boosterUsedUp", "Whether the trip uses up the Adeptus Lunar Booster (never with a beacon)."));
        moonSection(b, "lowGravity", "The Moon's low gravity (percent of Earth's).", Moon.GRAVITY, java.util.Map.of(
                "lowGravity", "Low gravity at all.", "gravityPercent", "How hard things fall.", "fallDamagePercent", "How much falls hurt.",
                "jumpPercent", "How strong a jump is.", "knockbackPercent", "How far knockback carries.", "thingsPercent", "How hard arrows and dropped things fall."));
        moonSection(b, "land", "Its land.", Moon.TerrainRules.DEFAULT, java.util.Map.of(
                "baseY", "The plains' height.", "hillsHeight", "The hills' height.", "craterCell", "One crater at most in each square this wide.",
                "craterChancePercent", "The chance a square has one.", "craterMinRadius", "The smallest craters' radius.", "craterMaxRadius", "The largest craters' radius.",
                "marePercent", "How much of it is dark maria, roughly."));
        moonSection(b, "lunarArk", "DEM's Hidden Lunar Ark: one, in one giant crater.", Moon.ArkRules.DEFAULT, java.util.Map.of(
                "distance", "How far from the Moon's middle.", "craterRadius", "Its crater's radius (keep it 80 or more: the Ark reaches 54 from its middle).",
                "craterDepth", "Its crater's depth."));
        moonSection(b, "crashedShips", "Crashed DEM ships.", Moon.WreckRules.DEFAULT, java.util.Map.of(
                "cell", "One ship at most in each square this wide.", "chancePercent", "The chance a square has one.", "minLength", "Their shortest length (11-25).",
                "maxLength", "Their longest length.", "crates", "Cargo crates in each.", "clearOfArk", "How far from the Ark's crater they keep."));
        b.pop();   // end of [moon]

        moonSection(b, "westcott", "Isaac Westcott, Demon King Sovereign (docs/37): the fight on his throne in the Lunar Ark. Gamerule westcottFight switches it. "
                + "Damage is in tenths of a health point (80 = 8 health = 4 hearts); times are in ticks unless they say seconds.", Westcott.Rules.DEFAULT, notes(
                "health", "His health.", "armor", "His armour.", "pageDamage", "His storm of pages' damage, tenths (80 = 8 health).",
                "bladeDamage", "His ink blades' damage, tenths.", "pageTicks", "Ticks between page storms (shorter in later phases).",
                "bladeTicks", "Ticks between blade swings.", "blinkTicks", "Ticks between blinks.", "blinkRange", "How far a blink away takes him.",
                "waveSeconds", "Seconds between waves of summons (shorter in later phases).",
                "nibelcol1", "Nibelcol in each wave, first phase (Director).", "nibelcol2", "...second phase (Demon King).", "nibelcol3", "...third phase (Sovereign).",
                "bandersnatch1", "Corrupted Bandersnatches in each wave, first phase.", "bandersnatch2", "...second phase.", "bandersnatch3", "...third phase.",
                "maxSummons", "No more of his summons than this up at once.",
                "counterPercent", "How much less damage the kind of weapon he's countering does, percent (100: none at all).",
                "rewriteTicks", "The least ticks between his rewrites.", "drainReiryoku", "Reiryoku a spirit-power hit on him drains from its caster while he counters spirit powers.",
                "wakeRange", "He wakes when a player who hasn't beaten him comes this close to his throne.",
                "arenaRange", "His arena: how far from his throne he fights and follows.", "resetSeconds", "Seconds with nobody to fight before he goes back to his throne, healed."));

        moonSection(b, "manual", "The Ratatoskr Manual (docs/39): the in-game guide.", ManualBook.Rules.DEFAULT, notes(
                "giveOnFirstJoin", "Everyone gets a copy the first time they join (once each; it can also be crafted: a book, redstone and a copper ingot).",
                "lockEntries", "Late-game pages (the Moon, Westcott, the third Sephira...) show as ??? until you've found them. false: everything readable from the start."));

        difficultySection(b);

        SPEC = common.build();
        SERVER_SPEC = b.build();
        CLIENT_SPEC = client.build();
    }

    private static String familyIds() {
        StringBuilder sb = new StringBuilder();
        for (FabricatorRecipes.Family f : FabricatorRecipes.Family.values()) sb.append(sb.length() == 0 ? "" : ", ").append(f.id);
        return sb.toString();
    }

    // =================================================================================================================
    // AST AND DEM (the defaults before the config loads)
    // =================================================================================================================

    public static Salvage.ShipRules shipRules() {
        try {
            return new Salvage.ShipRules(SHIP_GENERATE.get(), SHIP_RARITY.get(), SHIP_MIN_LENGTH.get(), SHIP_MAX_LENGTH.get(), SHIP_GUARDS.get(), SHIP_WAVES.get(),
                    SHIP_GUARD_RANGE.get(), SHIP_CRATES.get());
        } catch (IllegalStateException notLoaded) {
            return Salvage.ShipRules.DEFAULT;
        }
    }

    public static Salvage.LootRules lootRules() {
        try {
            java.util.List<String> families = new java.util.ArrayList<>();
            for (String f : CARGO_FAMILIES.get()) if (FabricatorRecipes.Family.of(f) != null) families.add(f);
            return new Salvage.LootRules(CARGO_ROLLS.get(), CARGO_BLUEPRINT_WEIGHT.get(), CARGO_LOGBOOK_WEIGHT.get(), CARGO_SALVAGE_WEIGHT.get(), CARGO_SUPPLIES_WEIGHT.get(),
                    CARGO_DAMAGE_MIN.get(), CARGO_DAMAGE_MAX.get(), java.util.List.copyOf(families), java.util.List.copyOf(CARGO_SUPPLIES.get()));
        } catch (IllegalStateException notLoaded) {
            return Salvage.LootRules.DEFAULT;
        }
    }

    public static Salvage.BandersnatchRules bandersnatchRules() {
        try {
            return new Salvage.BandersnatchRules(BS_HEALTH.get(), BS_ARMOR.get(), BS_LASER.get(), BS_BLADE.get(), BS_SHIELD.get(), BS_SHIELD_REGEN.get(),
                    BS_SHIELD_DELAY.get(), BS_FIRE_TICKS.get(), BS_KEEP_AWAY.get());
        } catch (IllegalStateException notLoaded) {
            return Salvage.BandersnatchRules.DEFAULT;
        }
    }

    public static Salvage.RestoreRules restoreRules() {
        try {
            return new Salvage.RestoreRules(RESTORE_CAPACITY.get(), RESTORE_INPUT.get(), RESTORE_FE.get(), RESTORE_BASE_SECONDS.get(), RESTORE_PER_TEN.get(),
                    RESTORE_WIDTH.get(), RESTORE_HEIGHT.get(), RESTORE_MIN_SCORE.get(), RESTORE_FAILURE_DAMAGE.get(), RESTORE_AUTO_SCORE.get());
        } catch (IllegalStateException notLoaded) {
            return Salvage.RestoreRules.DEFAULT;
        }
    }

    public static Salvage.QualityRules qualityRules() {
        Salvage.QualityRules d = Salvage.QualityRules.DEFAULT;
        try {
            return new Salvage.QualityRules(ints(QUALITY_WEIGHT, d.weights()), ints(QUALITY_BONUS, d.bonus()), QUALITY_SCORE_SHIFT.get());
        } catch (IllegalStateException notLoaded) {
            return d;
        }
    }

    public static Prototypes.StatRules statRules() {
        try {
            return new Prototypes.StatRules(PROTO_DAMAGE.get(), PROTO_COOLDOWN.get(), PROTO_HEAT.get(), PROTO_EFFECT.get());
        } catch (IllegalStateException notLoaded) {
            return Prototypes.StatRules.DEFAULT;
        }
    }

    public static Prototypes.CodeRules codeRules() {
        try {
            return new Prototypes.CodeRules(CODE_LENGTH.get(), CODE_ELEMENTS.get(), CODE_REPEATS.get(), CODE_TEST_ENERGY.get(),
                    java.util.List.copyOf(CODE_TEST_MATERIALS.get()), CODE_CLUES.get(), CODE_HISTORY.get());
        } catch (IllegalStateException notLoaded) {
            return Prototypes.CodeRules.DEFAULT;
        }
    }

    public static WorkshopShape.Rules workshopRules() {
        try {
            return new WorkshopShape.Rules(WS_MIN.get(), WS_MAX.get(), WS_MAX_EACH.get(), WS_BASE_ENERGY.get(), WS_CAPACITOR.get(), WS_INPUT.get(),
                    WS_BUILD_SECONDS.get(), WS_BUILD_FE.get(), WS_ASSEMBLER.get(), WS_ANALYZER.get());
        } catch (IllegalStateException notLoaded) {
            return WorkshopShape.Rules.DEFAULT;
        }
    }

    /** Each part's materials ("count id" lines), by part id. */
    public static java.util.Map<String, java.util.List<String>> partMaterials() {
        try {
            java.util.Map<String, java.util.List<String>> out = new java.util.LinkedHashMap<>();
            for (java.util.Map.Entry<String, ModConfigSpec.ConfigValue<java.util.List<? extends String>>> e : PART_MATERIALS.entrySet()) {
                out.put(e.getKey(), java.util.List.copyOf(e.getValue().get()));
            }
            return out;
        } catch (IllegalStateException notLoaded) {
            return Prototypes.defaultMaterials();
        }
    }

    private static int[] ints(ModConfigSpec.IntValue[] values, int[] fallback) {
        int[] out = new int[values.length];
        for (int i = 0; i < values.length; i++) out[i] = values[i] == null ? fallback[i] : values[i].get();
        return out;
    }

    /** The Wizard rules: these numbers with the world's gamerules (WizardProgress.serverRules reads those). */
    public static Wizards.Rules wizardRules(boolean enabled, int xpMultiplier, boolean heat, boolean flight, boolean licenses) {
        Wizards.Rules d = Wizards.Rules.DEFAULT;
        try {
            Wizards.Leveling l = new Wizards.Leveling(W_MAX_LEVEL.get(), W_XP_BASE.get(), W_XP_PER_LEVEL.get(), W_XP_DAMAGE.get(), W_XP_KILL.get(),
                    W_XP_SPIRIT_KILL.get(), W_XP_TECHNIQUE.get(), W_XP_ABSORBED.get(), Math.max(0, xpMultiplier), WIZARD_XP_CREATIVE.get(), W_POINTS.get(),
                    W_BONUS_EVERY.get());
            Wizards.TreeRules t = new Wizards.TreeRules(W_START_TECH.get(), W_FIRST_LEVEL.get(), Math.max(W_FIRST_LEVEL.get(), W_LAST_LEVEL.get()),
                    W_COST_MIN.get(), Math.max(W_COST_MIN.get(), W_COST_MAX.get()), W_MAX_RANK.get(), W_RANK_COST.get(), ints(W_PER_RANK, d.tree().perRank()));
            Wizards.Bandwidth bw = new Wizards.Bandwidth(BASE_CAPACITY.get(), CAPACITY_PER_LEVEL.get(), ints(SUIT_BW, d.bandwidth().suit()),
                    ints(PIECE_BW, d.bandwidth().piece()), COIL_BANDWIDTH.get(), ints(MAX_COILS, d.bandwidth().maxCoils()), ints(MODULE_COST, d.bandwidth().cost()),
                    RECALIBRATE.get() * 20);
            Wizards.HeatRules h = new Wizards.HeatRules(heat, MAX_HEAT.get(), COOL_PER_SECOND.get(), ACTIVE_COOL.get(), COOL_DELAY.get(), RESUME.get(),
                    ints(FLIGHT_HEAT, d.heat().flightHeat()), TERRITORY_HEAT.get(), SLOW_FALL.get(), WEAPON_RESUME.get());
            Wizards.Modules m = new Wizards.Modules(ints(FLIGHT_SPEED, d.modules().flightSpeed()), ints(SHIELD, d.modules().shield()),
                    ints(REGEN, d.modules().regen()), SHIELD_DELAY.get(), ints(OC_DAMAGE, d.modules().overclockDamage()), ints(OC_SPEED, d.modules().overclockSpeed()),
                    ints(OC_HEAT, d.modules().overclockHeat()), ints(SCAN_RANGE, d.modules().scannerRange()));
            Wizards.Weapons wp = new Wizards.Weapons(ints(WEAPON_DAMAGE, d.weapons().damage()), ints(WEAPON_COOLDOWN, d.weapons().cooldown()),
                    ints(WEAPON_HEAT, d.weapons().heat()), ints(WEAPON_COOL, d.weapons().cool()));
            Wizards.Techniques tq = new Wizards.Techniques(ints(TECH_HEAT, d.techniques().heat()), ints(TECH_COOLDOWN, d.techniques().cooldown()),
                    VENT_PERCENT.get(), VENT_SECONDS.get(), BURST_POWER.get(), PULSE_RADIUS.get(), PULSE_SECONDS.get(), BIND_RADIUS.get(), BIND_SECONDS.get(),
                    OVERDRIVE_SECONDS.get(), OVERDRIVE_DAMAGE.get(), OVERDRIVE_AFTER.get(), CRUSH_RADIUS.get(), CRUSH_DAMAGE.get());
            return new Wizards.Rules(enabled, WIZARD_OFF_MAXES.get(), licenses, flight, l, t, bw, h, m, wp, tq, new Wizards.Dem(DEM_DAMAGE.get(), DEM_COOLING.get()));
        } catch (IllegalStateException notLoaded) {
            return new Wizards.Rules(enabled, d.offMaxesUpgrades(), licenses, flight, d.leveling().withMultiplier(Math.max(0, xpMultiplier)), d.tree(),
                    d.bandwidth(), d.heat().withEnabled(heat), d.modules(), d.weapons(), d.techniques());
        }
    }

    /** Whether a Wizard who resigns keeps her tree. */
    public static boolean resignKeepsProgress() { return read(RESIGN_KEEPS::get, true); }

    /** The raw Reiryoku rules (the config's numbers; the defaults before it loads). */
    public static Reiryoku.Rules reiryokuRules() {
        try {
            int lo = Math.min(FISSURE_MIN.get(), FISSURE_MAX.get()), hi = Math.max(FISSURE_MIN.get(), FISSURE_MAX.get());
            java.util.List<String> spirits = new java.util.ArrayList<>();
            for (String s : QUAKE_SPIRITS.get()) if (Reiryoku.SPIRITS.contains(s)) spirits.add(s);
            return new Reiryoku.Rules(CONTAINER_CAPACITY.get(), SUIT_REIRYOKU.get(),
                    new Reiryoku.FissureRules(FISSURE_GENERATE.get(), FISSURE_RARITY.get(), lo, hi, FISSURE_RECHARGE.get()),
                    new Reiryoku.ExtractorRules(EXTRACT_PER_SECOND.get(), EXTRACT_FE.get(), EXTRACT_CAPACITY.get(), EXTRACT_INPUT.get()),
                    new Reiryoku.RitualRules(RITUAL_CONTAINERS.get(), RITUAL_PER_CONTAINER.get(), RITUAL_CLEAR_RADIUS.get(), RITUAL_COOLDOWN.get()),
                    new Reiryoku.QuakeRules(QUAKE_COUNTDOWN.get(), QUAKE_CRATER.get(), QUAKE_SQUAD.get(), QUAKE_FISSURE_CHANCE.get(), java.util.List.copyOf(spirits)));
        } catch (IllegalStateException notLoaded) {
            return Reiryoku.Rules.DEFAULT;
        }
    }

    public static FabricatorRecipes.Rules fabricatorRules(boolean blueprints) {
        FabricatorRecipes.Rules d = FabricatorRecipes.Rules.DEFAULT;
        try {
            return new FabricatorRecipes.Rules(FAB_CAPACITY.get(), FAB_INPUT.get(), ints(FAB_SECONDS, d.craftSeconds()), ints(FAB_FE, d.fePerTick()),
                    FAB_ARM_PERCENT.get(), FAB_MAX_ARMS.get(), java.util.List.copyOf(FAB_FREE.get()), FAB_BLUEPRINT_USES.get(), blueprints);
        } catch (IllegalStateException notLoaded) {
            return d.withBlueprints(blueprints);
        }
    }

    /** Researching Fabricator Blueprints: the config's [research.blueprints]. */
    public static ResearchProjects.Rules projectRules() {
        try {
            java.util.Map<String, java.util.List<String>> mats = new java.util.LinkedHashMap<>();
            for (java.util.Map.Entry<String, ModConfigSpec.ConfigValue<java.util.List<? extends String>>> e : BLUEPRINT_MATERIALS.entrySet()) {
                mats.put(e.getKey(), java.util.List.copyOf(e.getValue().get()));
            }
            return new ResearchProjects.Rules(mats, ints(BLUEPRINT_ENERGY, ResearchProjects.Rules.DEFAULT.energy()),
                    ints(BLUEPRINT_DIFFICULTY, ResearchProjects.Rules.DEFAULT.difficulty()));
        } catch (IllegalStateException notLoaded) {
            return ResearchProjects.Rules.DEFAULT;
        }
    }

    /** The settings for the chosen provider, or NONE if the config cannot be read yet. */
    public static AiSettings aiSettings() {
        try {
            AiProvider p = PROVIDER.get();
            int tokens = MAX_OUTPUT_TOKENS.get();
            int timeout = TIMEOUT_SECONDS.get();
            return switch (p) {
                case CLAUDE -> AiSettings.of(p, CLAUDE_KEY.get(), CLAUDE_MODEL.get(), "", "", tokens, timeout);
                case CHATGPT -> AiSettings.of(p, CHATGPT_KEY.get(), CHATGPT_MODEL.get(), CHATGPT_URL.get(), CHATGPT_REASONING.get(), tokens, timeout);
                case GEMINI -> AiSettings.of(p, GEMINI_KEY.get(), GEMINI_MODEL.get(), "", "", tokens, timeout);
                case OLLAMA -> AiSettings.of(p, "", OLLAMA_MODEL.get(), OLLAMA_URL.get(), "", tokens, timeout);
                case NONE -> AiSettings.of(AiProvider.NONE, "", "", "", "", tokens, timeout);
            };
        } catch (IllegalStateException notLoaded) {
            return AiSettings.of(AiProvider.NONE, "", "", "", "", 2048, 30);
        }
    }

    public static boolean fallbackToScripted() {
        try {
            return FALLBACK_TO_SCRIPTED.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    public static AiTalk.Rules talkRules() {
        try {
            return new AiTalk.Rules(MESSAGES_PER_TALK.get(), MAX_GAIN_PER_MESSAGE.get(), MAX_LOSS_PER_MESSAGE.get(),
                    WALKOUT_PENALTY.get(), MAX_GAIN_PER_TALK.get());
        } catch (IllegalStateException notLoaded) {
            return AiTalk.Rules.DEFAULT;
        }
    }

    private static <T> T read(java.util.function.Supplier<T> value, T fallback) {
        try {
            return value.get();
        } catch (IllegalStateException notLoaded) {
            return fallback;
        }
    }

    public static boolean aiForReactions() { return read(AI_FOR_REACTIONS::get, true); }
    public static boolean commentsEnabled() { return read(COMMENTS_ENABLED::get, true); }
    public static int commentCooldownTicks() { return read(COMMENT_COOLDOWN_SECONDS::get, 120) * 20; }
    public static int quietTicks() { return read(QUIET_MINUTES::get, 8) * 1200; }
    public static int summonCooldownTicks() { return read(SUMMON_COOLDOWN_SECONDS::get, 300) * 20; }
    /** Ticks between two talks with the same spirit (0 = no wait). */
    public static int talkCooldownTicks() { return Math.max(0, read(TALK_COOLDOWN_SECONDS::get, 600)) * 20; }
    /** Ticks before the same spirit takes another gift (0 = no wait). */
    public static int giftCooldownTicks() { return Math.max(0, read(GIFT_COOLDOWN_SECONDS::get, 600)) * 20; }

    public static DateEvent.Rules dateEventRules() {
        return new DateEvent.Rules(read(DATE_EVENT_CHANCE::get, 75), read(DATE_EVENT_BONUS::get, 5), read(DATE_EVENT_PENALTY::get, 3));
    }

    public static boolean astCapture() {
        return read(AST_CAPTURE::get, true);
    }

    public static Fraxinus.Rules fraxinusRules() {
        return new Fraxinus.Rules(read(FRAXINUS_ENABLED::get, true), read(FRAXINUS_HINTS::get, 1), read(FRAXINUS_WRONG::get, 25));
    }

    /** Draw Sandalphon held in both hands in first person (SandalphonFirstPerson). */
    public static boolean sandalphonFirstPerson() {
        return read(SANDALPHON_FIRST_PERSON::get, true);
    }

    /** The charged Energy Slash and Halvanhelev cut the ground. */
    public static boolean sandalphonBreakTerrain() {
        return read(SANDALPHON_BREAK_TERRAIN::get, true);
    }

    /** Heavy weapons' attacks land when the swing gets there, not on the click (SpiritWeaponAttacks). */
    public static boolean weaponsHeavyAttacks() {
        return read(WEAPONS_HEAVY_ATTACKS::get, true);
    }

    /** The view shakes with heavy blows (ScreenShake). */
    public static boolean weaponsScreenShake() {
        return read(WEAPONS_SCREEN_SHAKE::get, true);
    }

    /** Zafkiel's guns kick your aim up (SpiritWeaponFirstPerson). */
    public static boolean weaponsCameraRecoil() {
        return read(WEAPONS_CAMERA_RECOIL::get, true);
    }

    /** [body] (client, docs/43): the chest shape, slim and wide arms, the bounce. */
    public static PlayerGender.Look bodyLook() {
        return new PlayerGender.Look(read(BODY_CHEST::get, true), read(BODY_SLIM_ARMS::get, true), read(BODY_BOUNCE::get, true));
    }

    /** [body] overArmor (client, docs/44): the shape over chestplates and Astral Dresses. */
    public static boolean bodyOverArmor() {
        return read(BODY_OVER_ARMOR::get, true);
    }

    public static int homeWorkTicks() {
        return read(HOME_WORK_SECONDS::get, 60) * 20;
    }

    public static AstAlert.Rules astRules() {
        AstAlert.Rules d = AstAlert.Rules.DEFAULT;
        return new AstAlert.Rules(read(AST_ENABLED::get, d.enabled()), read(AST_RAID_THRESHOLD::get, d.raidThreshold()),
                read(AST_DECAY_PER_MINUTE::get, d.decayPerMinute()), read(AST_RAID_COOLDOWN_MINUTES::get, 20) * 1200,
                read(AST_RAID_MINUTES::get, 5) * 1200);
    }

    public static Qlipha.Rules qliphaRules() { return moonRules("qlipha", Qlipha.Rules.DEFAULT); }

    public static InverseRules.Rules inverseRules() {
        return new InverseRules.Rules(read(INVERSE_EVERYONE::get, true), read(INVERSE_BROKEN_SECONDS::get, 60) * 20,
                read(INVERSE_GOOD_NEEDED::get, 2));
    }

    public static DatePlan.Rules dateRules() {
        try {
            return new DatePlan.Rules(DATE_TIME_LIMIT_MINUTES.get() * 1200, DATE_COOLDOWN_MINUTES.get() * 1200, DATE_BONUS.get(),
                    DATE_MISS_PENALTY.get(), DatePlan.Rules.DEFAULT.minAffection());
        } catch (IllegalStateException notLoaded) {
            return DatePlan.Rules.DEFAULT;
        }
    }

    public static int maxMessageLength() {
        try {
            return MAX_MESSAGE_LENGTH.get();
        } catch (IllegalStateException notLoaded) {
            return 200;
        }
    }

    /** The progression rules: these numbers, with the world's gamerules (SpiritProgress.serverRules reads those). */
    public static Progression.Rules progressionRules(boolean enabled, int xpMultiplier, boolean overdraw, boolean dressDamage, boolean shockwaves, boolean craters) {
        Progression.Rules d = Progression.Rules.DEFAULT;
        try {
            Progression.Leveling l = new Progression.Leveling(MAX_LEVEL.get(), XP_BASE.get(), XP_PER_LEVEL.get(), XP_PER_CAST.get(), XP_PER_REIRYOKU.get(),
                    Math.max(0, xpMultiplier), XP_IN_CREATIVE.get(), POINTS_PER_LEVEL.get(), BONUS_POINT_EVERY.get(), START_REIRYOKU.get(), FULL_REIRYOKU_LEVEL.get());
            int[] per = new int[6];
            for (int i = 0; i < 6; i++) per[i] = PER_RANK[i].get();
            Progression.TreeRules t = new Progression.TreeRules(STARTING_SKILLS.get(), FIRST_SKILL_LEVEL.get(), LAST_SKILL_LEVEL.get(),
                    SKILL_COST_MIN.get(), Math.max(SKILL_COST_MIN.get(), SKILL_COST_MAX.get()), MAX_RANK.get(), RANK_COST.get(), per);
            int[] armor = new int[3], detect = new int[3], upkeep = new int[3], integrity = new int[3];
            for (int i = 0; i < 3; i++) {
                armor[i] = TIER_ARMOR[i].get(); detect[i] = TIER_DETECT[i].get(); upkeep[i] = TIER_UPKEEP[i].get(); integrity[i] = TIER_INTEGRITY[i].get();
            }
            Progression.DressRules dr = new Progression.DressRules(MIDDLE_TIER_LEVEL.get(), Math.max(MIDDLE_TIER_LEVEL.get(), HIGH_TIER_LEVEL.get()), armor, detect,
                    upkeep, integrity, dressDamage, WEAR.get(), TORN_ARMOR.get(), REPAIR_SECONDS.get(), REPAIR_COST.get(), MEND_DELAY.get(), MEND_PER_SECOND.get());
            Progression.OverdrawRules o = new Progression.OverdrawRules(overdraw, OVERDRAW_HEALTH.get(), OVERDRAW_MIN_HEALTH.get(), INSTABILITY_PER_REIRYOKU.get(),
                    INSTABILITY_DECAY.get(), INSTABILITY_DELAY.get(), SHOCKWAVE_THRESHOLD.get(), shockwaves, SHOCKWAVE_CHANCE.get(), SHOCKWAVE_RADIUS.get(),
                    SHOCKWAVE_DAMAGE.get(), SHOCKWAVE_SELF_DAMAGE.get(), craters, CRATER_RADIUS.get(), CRATER_HARDNESS.get());
            return new Progression.Rules(enabled, OFF_MAXES_UPGRADES.get(), l, t, dr, o);
        } catch (IllegalStateException notLoaded) {
            return new Progression.Rules(enabled, d.offMaxesUpgrades(), d.leveling().withMultiplier(Math.max(0, xpMultiplier)), d.tree(),
                    d.dress().withDamage(dressDamage), d.overdraw().withSwitches(overdraw, shockwaves, craters));
        }
    }

    /** The old Spirit Formula recipe (ConfigCondition). Off unless the config turns it on. */
    public static boolean formulaCraftingRecipe() { return read(FORMULA_CRAFTING_RECIPE::get, false); }

    /** Formula research: the config's [research] numbers (the world's gamerules are read where they apply). */
    public static FormulaResearch.Rules researchRules() {
        FormulaResearch.Rules d = FormulaResearch.Rules.DEFAULT;
        try {
            FormulaWave.Rules wave = new FormulaWave.Rules(WAVE_GOAL.get(), WAVE_TIME_LIMIT.get(), WAVE_HEARTS.get(), WAVE_HEART_TICKS.get(), WAVE_LOSS.get(),
                    WAVE_BAND_WIDTH.get(), WAVE_SHRINK.get(), WAVE_BAND_SPEED.get(), WAVE_REST_MIN.get(), WAVE_REST_MAX.get(), WAVE_LIFT.get(),
                    WAVE_FALL.get(), WAVE_MAX_SPEED.get()).sane();
            java.util.Map<ResearchLoot.Group, ResearchLoot.GroupRules> groups = new java.util.EnumMap<>(ResearchLoot.Group.class);
            ResearchLoot.Group[] all = ResearchLoot.Group.values();
            for (int i = 0; i < all.length; i++) {
                groups.put(all[i], new ResearchLoot.GroupRules(java.util.List.copyOf(LOOT_TABLES[i].get()), LOOT_BLANK[i].get(), LOOT_BLUEPRINT[i].get()));
            }
            return new FormulaResearch.Rules(RESEARCH_ENERGY_COST.get(), RESEARCH_ENERGY_CAPACITY.get(), RESEARCH_MAX_INPUT.get(),
                    java.util.List.copyOf(RESEARCH_MATERIALS.get()), RESEARCH_FORMULAS.get(), BLUEPRINT_USES.get(), FAILURE_LOSES.get(),
                    AUTO_RESEARCH_SECONDS.get() * 20, RESEARCH_TIMEOUT.get(), wave, new ResearchLoot.Rules(groups));
        } catch (IllegalStateException notLoaded) {
            return d;
        }
    }

    // ================================================================================================================ [power]
    public static boolean explosionsBreakBlocks() { return read(EXPLOSIONS_BREAK_BLOCKS::get, true); }

    public static Power.SolarRules solarRules() {
        try {
            return new Power.SolarRules(SOLAR_BASIC.get(), SOLAR_ADVANCED.get(), SOLAR_RAIN.get(), SOLAR_THUNDER.get(), SOLAR_BASIC_CAP.get(), SOLAR_ADVANCED_CAP.get());
        } catch (IllegalStateException notLoaded) {
            return Power.SolarRules.DEFAULT;
        }
    }

    public static Power.GeyserRules geyserRules() {
        try {
            return new Power.GeyserRules(GEYSERS_GENERATE.get(), GEYSERS_RARITY.get(), GEYSERS_MIN_VENTS.get(), GEYSERS_MAX_VENTS.get(), GEYSERS_SPREAD.get(), GEYSERS_MIN_Y.get(),
                    GEYSERS_MAX_Y.get(), GEYSERS_HEAT_MIN.get(), GEYSERS_HEAT_MAX.get(), GEYSERS_LITHIUM.get(), GEYSERS_ERUPT_MIN.get(), GEYSERS_ERUPT_MAX.get(),
                    GEYSERS_ERUPT_SECONDS.get(), GEYSERS_ERUPT_HEIGHT.get(), GEYSERS_ERUPT_DAMAGE.get());
        } catch (IllegalStateException notLoaded) {
            return Power.GeyserRules.DEFAULT;
        }
    }

    public static Power.GeothermalRules geothermalRules() {
        try {
            return new Power.GeothermalRules(GEO_BASE.get(), GEO_EXCHANGER.get(), GEO_CAPACITY.get(), GEO_PUSH.get());
        } catch (IllegalStateException notLoaded) {
            return Power.GeothermalRules.DEFAULT;
        }
    }

    public static Power.BatteryRules batteryRules() {
        try {
            return new Power.BatteryRules(BATTERY_BASIC.get(), BATTERY_ADVANCED.get(), BATTERY_QUANTUM.get(), BATTERY_PORT_RATE.get(), BATTERY_MAX_BLOCKS.get());
        } catch (IllegalStateException notLoaded) {
            return Power.BatteryRules.DEFAULT;
        }
    }

    public static Power.CableRules cableRules() {
        try {
            return new Power.CableRules(CABLE_COPPER.get(), CABLE_GOLD.get(), CABLE_SUPER.get(), PIPE_RATE.get(), PIPE_REINFORCED.get(), CABLE_MAX_NETWORK.get());
        } catch (IllegalStateException notLoaded) {
            return Power.CableRules.DEFAULT;
        }
    }

    public static Power.FluidRules fluidRules() {
        try {
            return new Power.FluidRules(TANK_CAPACITY.get(), PUMP_PER_TICK.get(), PUMP_FE.get(), INFINITE_WATER.get(), PUMP_BUFFER.get(), PUMP_CAPACITY.get());
        } catch (IllegalStateException notLoaded) {
            return Power.FluidRules.DEFAULT;
        }
    }

    public static Power.ElectrolyzerRules electrolyzerRules() {
        try {
            return new Power.ElectrolyzerRules(ELEC_TANK.get(), ELEC_CAPACITY.get(), ELEC_INPUT.get(), ELEC_FE.get(), ELEC_H_WATER.get(), ELEC_H_ENERGY.get(),
                    ELEC_D_WATER.get(), ELEC_D_ENERGY.get());
        } catch (IllegalStateException notLoaded) {
            return Power.ElectrolyzerRules.DEFAULT;
        }
    }

    public static Power.ProcessorRules processorRules() {
        try {
            return new Power.ProcessorRules(PROC_TANK.get(), PROC_CAPACITY.get(), PROC_INPUT.get(), PROC_FE.get(), PROC_N2H4_HYDROGEN.get(), PROC_N2H4_WATER.get(),
                    PROC_N2H4_ENERGY.get(), java.util.List.copyOf(PROC_N2H4_CATALYST.get()), PROC_T_ENERGY.get(), java.util.List.copyOf(PROC_T_INPUT.get()));
        } catch (IllegalStateException notLoaded) {
            return Power.ProcessorRules.DEFAULT;
        }
    }

    public static Power.FuelCellRules fuelCellRules() {
        try {
            return new Power.FuelCellRules(CELL_H.get(), CELL_N2H4.get(), CELL_H_ENERGY.get(), CELL_N2H4_ENERGY.get(), CELL_H_REG.get(), CELL_N2H4_REG.get(), CELL_RISE.get(),
                    CELL_FALL.get(), CELL_CAPACITY.get(), CELL_MAX.get(), CELL_RUPTURE_BASE.get(), CELL_RUPTURE_PER.get(), CELL_RUPTURE_MAX.get());
        } catch (IllegalStateException notLoaded) {
            return Power.FuelCellRules.DEFAULT;
        }
    }

    public static Power.RtgRules rtgRules() {
        try {
            return new Power.RtgRules(RTG_OUTPUT.get(), RTG_CAPACITY.get(), RTG_PUSH.get(), RTG_LIFE.get());
        } catch (IllegalStateException notLoaded) {
            return Power.RtgRules.DEFAULT;
        }
    }

    public static Power.PylonRules pylonRules() {
        try {
            return new Power.PylonRules(PYLON_FE.get(), PYLON_RANGE.get(), PYLON_LINKS.get(), PYLON_REPEL.get(), PYLON_HEIGHT.get(), PYLON_CAPACITY.get(), PYLON_DAMAGE.get());
        } catch (IllegalStateException notLoaded) {
            return Power.PylonRules.DEFAULT;
        }
    }

    public static Power.RelayRules relayRules() {
        try {
            return new Power.RelayRules(RELAY_UPKEEP.get(), RELAY_TRANSFER.get(), RELAY_LOSS.get(), RELAY_CROSS_DIMENSION.get(), RELAY_CAPACITY.get(), RELAY_CHANNELS.get());
        } catch (IllegalStateException notLoaded) {
            return Power.RelayRules.DEFAULT;
        }
    }

    public static Power.FusionRules fusionRules() {
        try {
            return new Power.FusionRules(FUSION_FUEL.get(), FUSION_IGNITION.get(), FUSION_CAPACITY.get(), FUSION_OUTPUT.get(), FUSION_COILS.get(), FUSION_HEATUP.get() * 20,
                    FUSION_BURN_DT.get() * 20, FUSION_BURN_REIRYOKU.get() * 20, FUSION_COOLANT.get(), FUSION_HEAT.get(), FUSION_COOLING.get(), FUSION_MAX_HEAT.get(),
                    FUSION_WARN.get(), FUSION_EXPLOSION.get(), FUSION_FIRE.get(), FUSION_PUSH.get());
        } catch (IllegalStateException notLoaded) {
            return Power.FusionRules.DEFAULT;
        }
    }

    // ================================================================================================================ [dem]
    public static DemThreat.ThreatRules threatRules() {
        try {
            int[] stars = new int[DemThreat.STARS];
            for (int i = 0; i < stars.length; i++) stars[i] = DEM_STARS[i].get();
            return new DemThreat.ThreatRules(DEM_ENABLED.get(), DEM_SEAL.get(), DEM_FISSURE.get(), DEM_FREE_EXTRACTORS.get(), DEM_EXTRA_EXTRACTOR.get(),
                    DEM_KILLED.get(), DEM_ADEPTUS_KILLED.get(), DEM_WRECK.get(), DEM_QUIET.get(), DEM_DECAY.get(), stars, DEM_DISPLAY.get(), DEM_WARNINGS.get());
        } catch (IllegalStateException notLoaded) {
            return DemThreat.ThreatRules.DEFAULT;
        }
    }

    public static DemThreat.RaidRules raidRules() {
        try {
            int[] cool = new int[RAID_COOLDOWN.length];
            for (int i = 0; i < cool.length; i++) cool[i] = RAID_COOLDOWN[i].get();
            return new DemThreat.RaidRules(RAID_ENABLED.get(), RAID_MIN_STARS.get(), cool, RAID_WARNING.get(), RAID_MAX_MINUTES.get(), RAID_WAVE.get(),
                    RAID_BASE_RADIUS.get(), RAID_OUTPOST_RADIUS.get(), RAID_HUNT_IN_FIELD.get(), RAID_OVERWORLD_ONLY.get(), RAID_LEASH.get(),
                    RAID_WON_DROP.get(), RAID_HELD_DROP.get(), RAID_BREACHED_DROP.get(), RAID_DOWNED_DROP.get());
        } catch (IllegalStateException notLoaded) {
            return DemThreat.RaidRules.DEFAULT;
        }
    }

    /** What beating a strike team salvages: "count item" lines. */
    public static java.util.List<String> raidRewards() {
        try {
            return java.util.List.copyOf(RAID_REWARDS.get());
        } catch (IllegalStateException notLoaded) {
            return java.util.List.of("4 datealive:steel_ingot", "2 datealive:realizer_circuit", "1 minecraft:diamond");
        }
    }

    public static DemThreat.SquadRules squadRules() {
        try {
            return new DemThreat.SquadRules(SQUAD_PER_POD.get(), SQUAD_BANDERSNATCH.get(), SQUAD_BANDERSNATCH_PER_STAR.get(), SQUAD_NIBELCOL_STARS.get(),
                    SQUAD_NIBELCOL.get(), SQUAD_NIBELCOL_PER_STAR.get(), SQUAD_ADEPTUS_STARS.get(), SQUAD_ADEPTUS.get(), SQUAD_ADEPTUS_PER_STAR.get(),
                    SQUAD_NAMED_STARS.get(), SQUAD_NAMED_CHANCE.get(), SQUAD_MAX.get());
        } catch (IllegalStateException notLoaded) {
            return DemThreat.SquadRules.DEFAULT;
        }
    }

    public static DemThreat.NibelcolRules nibelcolRules() {
        try {
            return new DemThreat.NibelcolRules(NIBELCOL_HEALTH.get(), NIBELCOL_DAMAGE.get(), NIBELCOL_DROP.get());
        } catch (IllegalStateException notLoaded) {
            return DemThreat.NibelcolRules.DEFAULT;
        }
    }

    public static DemThreat.AdeptusRules adeptusRules() {
        try {
            return new DemThreat.AdeptusRules(ADEPTUS_HEALTH.get(), ADEPTUS_HEALTH_RANK.get(), ADEPTUS_SHIELD.get(), ADEPTUS_SHIELD_RANK.get(), ADEPTUS_LASER.get(),
                    ADEPTUS_BLADE.get(), ADEPTUS_FIRE.get(), ELLEN_HEALTH.get(), ELLEN_SHIELD.get(), ARTEMISIA_HEALTH.get(), ARTEMISIA_SHIELD.get(),
                    NAMED_BLADE.get(), NAMED_RETREAT.get());
        } catch (IllegalStateException notLoaded) {
            return DemThreat.AdeptusRules.DEFAULT;
        }
    }

    public static DemThreat.BaseRules baseRules() {
        try {
            int[] strike = new int[BASE_STRIKE.length];
            for (int i = 0; i < strike.length; i++) strike[i] = BASE_STRIKE[i].get();
            return new DemThreat.BaseRules(BASE_INTEGRITY.get(), BASE_REGEN.get(), BASE_REGEN_DELAY.get(), BASE_OFFLINE.get(), BASE_STEAL.get(),
                    BASE_STEAL_RADIUS.get(), BASE_GRIEF.get(), strike);
        } catch (IllegalStateException notLoaded) {
            return DemThreat.BaseRules.DEFAULT;
        }
    }

    public static DemThreat.ShieldRules shieldRules() {
        try {
            return new DemThreat.ShieldRules(SHIELD_CAPACITY.get(), SHIELD_INPUT.get(), SHIELD_RADIUS.get(), SHIELD_MIN_RADIUS.get(), SHIELD_MAX_RADIUS.get(),
                    SHIELD_UPKEEP.get(), SHIELD_STRENGTH.get(), SHIELD_AMPLIFIER.get(), SHIELD_REGEN.get(), SHIELD_FE_PER_POINT.get(), SHIELD_REBOOT.get(),
                    SHIELD_PUSH_COST.get(), SHIELD_BLOCKS_AST.get(), SHIELD_BLOCKS_MONSTERS.get());
        } catch (IllegalStateException notLoaded) {
            return DemThreat.ShieldRules.DEFAULT;
        }
    }

    public static DemThreat.TurretRules turretRules() {
        try {
            return new DemThreat.TurretRules(TURRET_BEAM_RANGE.get(), TURRET_BEAM_DAMAGE.get(), TURRET_BEAM_TICKS.get(), TURRET_BEAM_COST.get(), TURRET_TERRITORY.get(),
                    TURRET_PULSE_RANGE.get(), TURRET_PULSE_DAMAGE.get(), TURRET_PULSE_TICKS.get(), TURRET_PULSE_COST.get(), TURRET_BUFFER.get(),
                    TURRET_TARGET_AST.get(), TURRET_TARGET_MONSTERS.get());
        } catch (IllegalStateException notLoaded) {
            return DemThreat.TurretRules.DEFAULT;
        }
    }

    public static DemThreat.ConduitRules conduitRules() {
        try {
            return new DemThreat.ConduitRules(CONDUIT_RATE.get(), CONDUIT_MAX.get(), CONDUIT_EXTRACTORS.get());
        } catch (IllegalStateException notLoaded) {
            return DemThreat.ConduitRules.DEFAULT;
        }
    }

    public static Bunker.BuildRules buildRules() {
        try {
            return new Bunker.BuildRules(BUNKER_ENABLED.get(), BUNKER_CONSUME_KIT.get(), BUNKER_MAX_DISTANCE.get(), BUNKER_MAX_OFFSET.get(),
                    BUNKER_REPLACE_HARDNESS.get(), BUNKER_CLEAR_FLUIDS.get(), BUNKER_SKIP_BLOCKED.get(), BUNKER_DROP_REPLACED.get(), BUNKER_PER_TICK.get(),
                    BUNKER_PREVIEW.get(), BUNKER_MAX_PER_PLAYER.get());
        } catch (IllegalStateException notLoaded) {
            return Bunker.BuildRules.DEFAULT;
        }
    }

    public static Bunker.CoreRules coreRules() {
        try {
            return new Bunker.CoreRules(CORE_RADIUS.get(), CORE_STANDALONE_HP.get(), CORE_HP_PERCENT.get(), CORE_REGEN.get(), CORE_REGEN_DELAY.get(),
                    CORE_FE_PER_HP.get(), CORE_FE_REPAIR.get(), CORE_CAPACITY.get(), CORE_MAX_INPUT.get(), CORE_ZONE_MARGIN.get());
        } catch (IllegalStateException notLoaded) {
            return Bunker.CoreRules.DEFAULT;
        }
    }

    public static Bunker.DamageRules bunkerDamageRules() {
        try {
            return new Bunker.DamageRules(BUNKER_DMG_QUAKE.get(), BUNKER_DMG_EXPLOSION.get(), BUNKER_DMG_EXPLOSION_MAX.get(), BUNKER_DMG_MINING.get(),
                    BUNKER_WALL_MINING.get(), BUNKER_OWNER_EXEMPT.get(), BUNKER_DEM_PERCENT.get(), BUNKER_AST_STRIKE.get(), BUNKER_AST_RANGE.get());
        } catch (IllegalStateException notLoaded) {
            return Bunker.DamageRules.DEFAULT;
        }
    }

    /** The designs switched off. */
    public static java.util.List<String> disabledDesigns() {
        try {
            return java.util.List.copyOf(BUNKER_DISABLED.get());
        } catch (IllegalStateException notLoaded) {
            return java.util.List.of();
        }
    }

    /** Repair materials: item id -> HP each. */
    public static java.util.Map<String, Integer> repairMaterials() {
        java.util.List<String> lines;
        try {
            lines = java.util.List.copyOf(BUNKER_REPAIRS.get());
        } catch (IllegalStateException notLoaded) {
            lines = DEFAULT_REPAIRS;
        }
        return Power.items(lines);
    }

    /** Non-combat Angel uses (docs/30). */
    public static AngelUses.Rules angelUseRules() {
        try {
            AngelUses.GeneralRules g = new AngelUses.GeneralRules(AU_ENABLED.get(), AU_SHIDO_COST_PERCENT.get(), AU_SHIDO_POWER_PERCENT.get(), AU_MIMIC_POWER_PERCENT.get(),
                    AU_ALERT_AST.get(), AU_SPAWN_PROTECTION.get(), AU_BUNKERS.get(), AU_BUNKER_OWNERS.get(), AU_CLAIM_EVENTS.get(), AU_DROPS_AT_FEET.get(),
                    java.util.List.copyOf(AU_STRUCTURES.get().stream().map(String::valueOf).toList()));
            java.util.Map<AngelUses.Use, AngelUses.UseRules> m = new java.util.EnumMap<>(AngelUses.Use.class);
            for (java.util.Map.Entry<AngelUses.Use, UseValues> e : AU_LIST.entrySet()) {
                UseValues v = e.getValue();
                int[] ps = new int[v.params().size()];
                for (int i = 0; i < ps.length; i++) ps[i] = v.params().get(i).get();
                m.put(e.getKey(), new AngelUses.UseRules(v.enabled().get(), v.cost().get(), v.cooldownSeconds().get(), v.level().get(), ps));
            }
            return new AngelUses.Rules(g, m);
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return AngelUses.Rules.DEFAULT;
        }
    }

    // ================================================================================================================ [orbit]
    public static Orbit.FieldRules orbitFieldRules() {
        try {
            return new Orbit.FieldRules(OR_CELL.get(), OR_DENSITY.get(), OR_MIN_RADIUS.get(), OR_MAX_RADIUS.get(), OR_MIN_Y.get(), OR_MAX_Y.get(),
                    OR_ROUGHNESS.get(), OR_W_ROCKY.get(), OR_W_ICY.get(), OR_W_METALLIC.get(), OR_W_CRYSTALLINE.get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return Orbit.FieldRules.DEFAULT;
        }
    }

    public static Orbit.OreRules orbitOreRules() {
        try {
            return new Orbit.OreRules(OR_CORE.get(), OR_REALIZITE.get(), OR_IRON.get(), OR_COPPER.get(), OR_CLUSTER.get(), OR_FISSURE.get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return Orbit.OreRules.DEFAULT;
        }
    }

    public static Orbit.TravelRules orbitTravelRules() {
        try {
            return new Orbit.TravelRules(OR_LAUNCH_ALTITUDE.get(), OR_ARRIVAL_Y.get(), OR_REENTRY_Y.get(), OR_RETURN_Y.get(), OR_FALL_TO_EARTH.get(), OR_SCALE.get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return Orbit.TravelRules.DEFAULT;
        }
    }

    private static Orbit.DesignRules design(ModConfigSpec.IntValue[] v, Orbit.DesignRules fallback) {
        try {
            return new Orbit.DesignRules(v[0].get(), v[1].get(), v[2].get(), v[3].get(), v[4].get(), v[5].get(), v[6].get(), v[7].get(), v[8].get(), v[9].get(), v[10].get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return fallback;
        }
    }

    public static Orbit.DesignRules podRules() {
        return design(OR_POD, Orbit.DesignRules.POD);
    }

    public static Orbit.DesignRules cruiserRules() {
        return design(OR_CRUISER, Orbit.DesignRules.CRUISER);
    }

    public static Orbit.PadRules padRules() {
        try {
            return new Orbit.PadRules(OR_PAD_CAPACITY.get(), OR_PAD_INPUT.get(), OR_PAD_ASSEMBLE.get(), OR_PAD_CHARGE.get(), OR_PAD_ANYONE.get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return Orbit.PadRules.DEFAULT;
        }
    }

    public static OrbitLife.LifeRules lifeRules() {
        try {
            return new OrbitLife.LifeRules(LF_VACUUM.get(), LF_MAX_AIR.get(), LF_DRAIN.get(), LF_REFILL.get(), (float) LF_DAMAGE.get(), LF_BASIC_PERCENT.get(),
                    LF_DRESS_REIRYOKU.get(), LF_DRESS_SECONDS.get(), LF_TERRITORY.get(), LF_TERRITORY_HEAT.get(), LF_SHARE.get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return OrbitLife.LifeRules.DEFAULT;
        }
    }

    public static OrbitLife.AtmosphereRules atmosphereRules() {
        try {
            return new OrbitLife.AtmosphereRules(AT_CAPACITY.get(), AT_INPUT.get(), AT_MAX_VOLUME.get(), AT_RADIUS.get(), AT_BASE_FE.get(), AT_FE_PER_100.get(),
                    AT_ROOM_PER_ICE.get(), AT_SECONDS_PER_ICE.get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return OrbitLife.AtmosphereRules.DEFAULT;
        }
    }

    public static OrbitLife.GravityRules gravityRules() {
        try {
            return new OrbitLife.GravityRules(GR_LOW.get(), GR_GRAVITY.get(), GR_FALL.get(), GR_JUMP.get(), GR_KNOCKBACK.get(), GR_THINGS.get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return OrbitLife.GravityRules.DEFAULT;
        }
    }

    public static OrbitLife.FlareRules flareRules() {
        try {
            return new OrbitLife.FlareRules(FL_ON.get(), FL_MIN.get(), FL_MAX.get(), FL_WARNING.get(), FL_SECONDS.get(), (float) FL_DAMAGE.get(), FL_SHADE.get(),
                    FL_SHUTTLE.get(), FL_HEAT.get(), FL_SOLAR.get(), FL_FLARE_SOLAR.get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return OrbitLife.FlareRules.DEFAULT;
        }
    }

    /** "light_frame_plating" as "lightFramePlating". */
    static String camel(String id) {
        StringBuilder sb = new StringBuilder();
        boolean up = false;
        for (char ch : id.toCharArray()) {
            if (ch == '_') {
                up = true;
                continue;
            }
            sb.append(up ? Character.toUpperCase(ch) : ch);
            up = false;
        }
        return sb.toString();
    }

    public static CustomSuit.SuitRules suitRules() {
        try {
            CustomSuit.SuitRules d = CustomSuit.SuitRules.DEFAULT;
            int[] armor = new int[12], tough = new int[3], kb = new int[3], speed = new int[3], terr = new int[3], rbw = new int[3], rheat = new int[3],
                    rcool = new int[3], tspeed = new int[3], theat = new int[3];
            for (int i = 0; i < 3; i++) {
                for (int k = 0; k < 4; k++) armor[i * 4 + k] = SU_FRAME[i][k].get();
                tough[i] = SU_FRAME[i][4].get();
                kb[i] = SU_FRAME[i][5].get();
                speed[i] = SU_FRAME[i][6].get();
                terr[i] = SU_FRAME[i][7].get();
                rbw[i] = SU_REACTOR[i][0].get();
                rheat[i] = SU_REACTOR[i][1].get();
                rcool[i] = SU_REACTOR[i][2].get();
                tspeed[i] = SU_THRUSTERS[i][0].get();
                theat[i] = SU_THRUSTERS[i][1].get();
            }
            return new CustomSuit.SuitRules(SU_SUIT.get(), SU_PIECE.get(), armor, tough, kb, speed, terr, rbw, rheat, rcool, tspeed, theat);
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return CustomSuit.SuitRules.DEFAULT;
        }
    }

    public static CustomSuit.FoundryRules foundryRules() {
        try {
            int[] plating = new int[4];
            for (int k = 0; k < 4; k++) plating[k] = FO_PLATING[k].get();
            return new CustomSuit.FoundryRules(FO_CAPACITY.get(), FO_INPUT.get(), FO_FE.get(), FO_PART_SECONDS.get(), FO_PIECE_SECONDS.get(), plating);
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return CustomSuit.FoundryRules.DEFAULT;
        }
    }

    /** What making a part takes ("count item_id" lines). */
    public static java.util.List<String> foundryMaterials(CustomSuit.Part part) {
        try {
            return java.util.List.copyOf(FO_MATERIALS[part.ordinal()].get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return CustomSuit.MATERIALS.get(part.ordinal());
        }
    }

    public static CustomSuit.PowerRules powerRules() {
        try {
            return new CustomSuit.PowerRules(ints(PO_LANCE, CustomSuit.PowerRules.DEFAULT.lance()), ints(PO_AEGIS, CustomSuit.PowerRules.DEFAULT.aegis()),
                    ints(PO_PHANTOM, CustomSuit.PowerRules.DEFAULT.phantom()), ints(PO_GRAVITON, CustomSuit.PowerRules.DEFAULT.graviton()));
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return CustomSuit.PowerRules.DEFAULT;
        }
    }

    public static OrbitLife.DerelictRules derelictRules() {
        try {
            return new OrbitLife.DerelictRules(DE_GENERATE.get(), DE_PER_MILLE.get(), DE_CRUISERS.get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return OrbitLife.DerelictRules.DEFAULT;
        }
    }

    public static Orbit.CondenserRules condenserRules() {
        try {
            return new Orbit.CondenserRules(OR_CON_CAPACITY.get(), OR_CON_INPUT.get(), OR_CON_PER_CELL.get(), OR_CON_FE.get(), OR_CON_SECONDS.get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return Orbit.CondenserRules.DEFAULT;
        }
    }

    /** The default of MonoRules' k-th number (DEM Neural Augmentation, docs/29). */
    static int monoDefault(int k) {
        try {
            return (Integer) Implants.MonoRules.class.getRecordComponents()[k].getAccessor().invoke(Implants.MonoRules.DEFAULT);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    // ================================================================================================================ [moon] (docs/36)

    static Object component(Record r, java.lang.reflect.RecordComponent c) {
        try {
            return c.getAccessor().invoke(r);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(c.getName(), e);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void moonSection(ModConfigSpec.Builder b, String section, String comment, Record defaults, java.util.Map<String, String> notes) {
        b.comment(comment).push(section);
        for (java.lang.reflect.RecordComponent c : defaults.getClass().getRecordComponents()) {
            Object v = component(defaults, c);
            String note = notes.getOrDefault(c.getName(), c.getName());
            ModConfigSpec.ConfigValue<?> value = v instanceof Boolean on ? b.comment(note).define(c.getName(), on.booleanValue())
                    : v instanceof Enum<?> e ? b.comment(note).defineEnum(c.getName(), (Enum) e)
                    : b.comment(note).defineInRange(c.getName(), (Integer) v, 0, (Integer) v > 1_000_000 || section.equals("tensura") ? Integer.MAX_VALUE : 1_000_000);
            MOON.put(section + "." + c.getName(), value);
        }
        b.pop();
    }

    /** How a section is read: its settings in order (null: none, its default used), its defaults, the rules' constructor. Worked out
     *  once per section (docs/38: low gravity reads its section for every entity on the Moon, every tick). */
    record Reader(ModConfigSpec.ConfigValue<?>[] values, Object[] defaults, java.lang.reflect.Constructor<?> make) {}

    static Reader reader(String section, Record defaults) {
        Reader r = READERS.get(section);
        if (r != null && r.make().getDeclaringClass() == defaults.getClass()) return r;
        java.lang.reflect.RecordComponent[] cs = defaults.getClass().getRecordComponents();
        ModConfigSpec.ConfigValue<?>[] values = new ModConfigSpec.ConfigValue<?>[cs.length];
        Object[] defs = new Object[cs.length];
        Class<?>[] types = new Class<?>[cs.length];
        for (int i = 0; i < cs.length; i++) {
            values[i] = MOON.get(section + "." + cs[i].getName());
            defs[i] = component(defaults, cs[i]);
            types[i] = cs[i].getType();
        }
        try {
            r = new Reader(values, defs, defaults.getClass().getDeclaredConstructor(types));
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(section, e);
        }
        READERS.put(section, r);
        return r;
    }

    /** A [moon] section read into its rules (before the settings load, or if anything's amiss: the defaults). */
    @SuppressWarnings("unchecked")
    static <T extends Record> T moonRules(String section, T defaults) {
        try {
            Reader r = reader(section, defaults);
            Object[] args = new Object[r.values().length];
            for (int i = 0; i < args.length; i++) args[i] = r.values()[i] == null ? r.defaults()[i] : r.values()[i].get();
            return (T) r.make().newInstance(args);
        } catch (IllegalStateException | NullPointerException | ClassCastException | IllegalArgumentException notLoaded) {
            return defaults;
        } catch (ReflectiveOperationException broken) {
            return defaults;
        }
    }

    public static Moon.TravelRules moonTravel() { return moonRules("moonTravel", Moon.TravelRules.DEFAULT); }
    public static OrbitLife.GravityRules moonGravity() { return moonRules("lowGravity", Moon.GRAVITY); }
    public static Moon.TerrainRules moonTerrain() { return moonRules("land", Moon.TerrainRules.DEFAULT); }
    public static Moon.ArkRules moonArk() { return moonRules("lunarArk", Moon.ArkRules.DEFAULT); }
    public static Moon.WreckRules moonWrecks() { return moonRules("crashedShips", Moon.WreckRules.DEFAULT); }

    public static Westcott.Rules westcottRules() { return moonRules("westcott", Westcott.Rules.DEFAULT); }

    public static ManualBook.Rules manualRules() { return moonRules("manual", ManualBook.Rules.DEFAULT); }

    // =================================================================================================================
    // DIFFICULTY AND COMPATIBILITY (docs/40)
    // =================================================================================================================

    /** The [difficulty], [compat] and [tensura] sections: presets on top of every other setting, and other mods' power. */
    static void difficultySection(ModConfigSpec.Builder b) {
        java.util.Map<String, String> d = new java.util.LinkedHashMap<>();
        d.put("preset", "STORY, NORMAL, HARD or NIGHTMARE: a layer on top of every other setting (none of them change). Each category "
                + "below gets the preset's share of what its own settings say; NORMAL changes nothing. Story: enemies 70% health, "
                + "60% damage; skills 75% cost and recharge; 150% affection and experience; 60% attention; 50% space hazards. "
                + "Hard: 150/140/115/110/85/85/130/140. Nightmare: 250/200/130/125/70/70/170/200.");
        for (Difficulty.Category c : Difficulty.Category.values())
            d.put(c.key, c.label + " (" + c.about + "): this category's own adjustment on top of the preset, in percent (100: as the "
                    + "preset says; 200: twice that). The result stays between 10% and 1000%.");
        moonSection(b, "difficulty", "Difficulty presets (docs/40). /datealive difficulty, or the settings screen (/datealive settings).",
                Difficulty.Rules.DEFAULT, d);
        moonSection(b, "compat", "Other mods (docs/40): scaling this mod's enemies to players made stronger by other mods.", PowerScale.Rules.DEFAULT, notes(
                "mode", "OFF: never. AUTO: enemies get stronger only against players past the threshold (playing without such mods "
                        + "changes nothing). ALWAYS: by a player's power both ways (weaker against weaker players too).",
                "baselineHealth", "A power-1 player's max health (vanilla: 20).",
                "baselineAttack", "A power-1 player's attack damage (vanilla with a diamond sword: 7).",
                "baselineArmor", "A power-1 player's armor plus armor toughness (vanilla full diamond: 28).",
                "threshold", "AUTO: the power (in percent of a power-1 player) past which enemies scale. 300: three times as strong.",
                "minPercent", "ALWAYS: the weakest enemies get (percent).",
                "maxPercent", "The strongest enemies get (percent).",
                "scaleHealth", "Enemies' health scales with the strongest player near when they appear.",
                "scaleDamage", "Enemies' damage scales with the player they hit.",
                "range", "How near (blocks) a player must be when an enemy appears to count."));
        b.push("compat");
        COMPAT_EXTRAS = b.comment("Other mods' attributes that count toward a player's power, as \"namespace:attribute=weight\": each point "
                + "of the attribute adds the weight to her power multiplier (1 + points × weight). Attributes that aren't there are "
                + "skipped. Example: \"examplemod:max_mana=0.001\" (1,000 mana: twice as strong).")
                .defineListAllowEmpty("extraAttributes", java.util.List.of(), o -> o instanceof String);
        b.pop();
        moonSection(b, "tensura", "Tensura: Reincarnated (docs/40, docs/41). Used only when it's installed.", PowerScale.TensuraRules.DEFAULT, notes(
                "enabled", "false: this mod ignores Tensura.",
                "powerFromEP", "A player's max EP counts toward her power: past epBaseline, by the square root of how far past it.",
                "epBaseline", "The max EP of a player who counts as power 1 for this.",
                "giveEP", "This mod's creatures get EP when they appear (so beating them gives EP, as Tensura's own monsters do).",
                "astEP", "An AST soldier's EP.", "bandersnatchEP", "A Bandersnatch's EP.", "nibelcolEP", "A Nibelcol's EP.",
                "adeptusEP", "A DEM Adeptus's EP.", "spiritEP", "A Spirit's EP.", "demonKingEP", "A Demon King's EP.",
                "westcottEP", "Isaac Westcott's EP.",
                "reiryokuIsMagicules", "Reiryoku is Tensura's magicules (docs/41): costs, drains and refills use them, this mod's "
                        + "Reiryoku bar is hidden, and Tensura's menus say Reiryoku. false: this mod keeps its own Reiryoku.",
                "reiryokuToMagicules", "How many magicules 1 Reiryoku is (a Spirit's 200 to 600 Reiryoku: 200,000 to 600,000 magicules "
                        + "at 1,000, a Demon Lord's). Also what the magicule bridge pays for each Reiryoku short.",
                "spiritMagicules", "A Spirit's Reiryoku (and Shido's share of each Spirit he sealed) raises her max magicules by that "
                        + "many Reiryoku, and comes off again if she loses it.",
                "ownRegen", "This mod's Reiryoku regen also fills the magicules (on top of Tensura's own).",
                "magiculeBridge", "Only when reiryokuIsMagicules is false: a Spirit or Shido short of Reiryoku pays the rest with "
                        + "magicules before overdrawing.",
                "demonLordAttention", "A True Demon Lord or True Hero draws the AST's and DEM's attention this much faster (percent; 100: no "
                        + "different)."));
        moonSection(b, "gender", "Each player's gender and body (docs/43): chosen on the first join, it decides how the mod speaks of "
                + "them, their model, and what the Female Gender Mod shows.", PlayerGender.Rules.DEFAULT, notes(
                "askOnJoin", "A player who hasn't chosen yet is asked when they join (Male, Female or Other; Other picks a body too).",
                "spiritsAreGirls", "A Spirit transformed is a girl: \"she\", a feminine body, and the Female Gender Mod shows Female while it lasts.",
                "allowChange", "Players can change their choice later (/datealive gender, or the Female Gender Mod's own menu).",
                "femaleGenderMod", "With the Female Gender Mod installed: its gender and this mod's stay the same, both ways."));
        moonSection(b, "routes", "Spirit routes (docs/45): each Spirit's own story, in five chapters unlocked as her affection grows. Its "
                + "ending decides whether she can be sealed. Stories so far: Sandalphon, Zadkiel and Camael.", Route.Rules.DEFAULT, notes(
                "enabled", "The stories are on (off: no \"Her Story\" button, and sealing only needs affection 100 as before).",
                "gateSealing", "A Spirit with a story can only be sealed after its good ending.",
                "daysBetween", "Minecraft days (20 minutes each) between one chapter and the next.",
                "chapterAffection", "Affection each finished chapter adds.",
                "aiVoice", "With an AI set up: she says her story's lines in her own words and personality (the meaning stays the same).",
                "retryDays", "After the \"just friends\" ending: Minecraft days before you can ask her again (the last chapter, again).",
                "canLeave", "A bad enough ending makes her leave for good (off: just friends instead).",
                "canInvert", "Betraying her at the end makes her invert into a Demon King (off: she leaves instead)."));
    }

    /** The [routes] settings (docs/45). */
    public static Route.Rules routeRules() { return moonRules("routes", Route.Rules.DEFAULT); }

    /** The [gender] settings (docs/43). */
    public static PlayerGender.Rules genderRules() { return moonRules("gender", PlayerGender.Rules.DEFAULT); }

    /** Other mods' attributes for power ([compat] extraAttributes). */
    public static ModConfigSpec.ConfigValue<java.util.List<? extends String>> COMPAT_EXTRAS;

    public static Difficulty.Rules difficultyRules() { return moonRules("difficulty", Difficulty.Rules.DEFAULT); }

    public static PowerScale.Rules compatRules() { return moonRules("compat", PowerScale.Rules.DEFAULT); }

    public static PowerScale.TensuraRules tensuraRules() { return moonRules("tensura", PowerScale.TensuraRules.DEFAULT); }

    /** The extraAttributes lines (none before the settings load). */
    public static java.util.List<? extends String> compatExtras() {
        try {
            return COMPAT_EXTRAS == null ? java.util.List.of() : COMPAT_EXTRAS.get();
        } catch (IllegalStateException e) {
            return java.util.List.of();
        }
    }

    /** Pairs of name, note. */
    static java.util.Map<String, String> notes(String... pairs) {
        java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) m.put(pairs[i], pairs[i + 1]);
        return m;
    }

    public static Uplink.Rules uplinkRules() {
        try {
            return new Uplink.Rules(UP_CAPACITY.get(), UP_INPUT.get(), UP_DECRYPT_SECONDS.get(), UP_DECRYPT_FE.get(), UP_SCAN_RADIUS.get(), UP_SCAN_FE.get(),
                    UP_SCAN_COOLDOWN.get(), UP_STRIKE_FE.get(), UP_STRIKE_COOLDOWN.get(), UP_STRIKE_WARNING.get(), UP_STRIKE_RADIUS.get(), UP_STRIKE_DAMAGE.get(),
                    UP_STRIKE_EDGE.get(), UP_CRATER.get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return Uplink.Rules.DEFAULT;
        }
    }

    /** What a decrypted core can become ("family weight" lines). */
    public static java.util.List<String> uplinkFamilies() {
        try {
            return new java.util.ArrayList<>(UP_FAMILIES.get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return Uplink.FAMILIES;
        }
    }

    /** The decrypted blueprint's quality weights, Common to Legendary. */
    public static int[] uplinkQuality() {
        try {
            int[] w = new int[5];
            for (int k = 0; k < 5; k++) w[k] = UP_QUALITY[k].get();
            return w;
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return Uplink.QUALITY.clone();
        }
    }

    public static Implants.MonoRules monoRules() {
        try {
            java.lang.reflect.RecordComponent[] parts = Implants.MonoRules.class.getRecordComponents();
            Class<?>[] types = new Class<?>[parts.length];
            Object[] values = new Object[parts.length];
            for (int k = 0; k < parts.length; k++) {
                types[k] = int.class;
                values[k] = CY_LIST[k].get();
            }
            return Implants.MonoRules.class.getDeclaredConstructor(types).newInstance(values);
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return Implants.MonoRules.DEFAULT;
        } catch (ReflectiveOperationException e) {
            return Implants.MonoRules.DEFAULT;
        }
    }

    /** What the Foundry takes to make one of the newer implants ([cyberware.materials]). */
    public static java.util.List<String> monoMaterials(Implants.Implant i) {
        int k = Implants.Implant.foundry().indexOf(i);
        if (k < 0) return java.util.List.of();
        try {
            return java.util.List.copyOf(CY_MATERIALS[k].get());
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return Implants.materials(i);
        }
    }

    public static Implants.Rules implantRules() {
        try {
            Implants.StationRules station = new Implants.StationRules(IMP_ENABLED_ST.get(), IMP_WIZARDS_ONLY.get(), IMP_CAPACITY_ST.get(), IMP_MAX_INPUT_ST.get(), IMP_FE_PER_IMPLANT.get(), IMP_SURGERY_SECONDS.get(), IMP_SURGERY_DAMAGE.get(), IMP_SURGERY_STRAIN.get(), IMP_REACH_ST.get());
            Implants.StrainRules strain = new Implants.StrainRules(IMP_PER_HEAT.get(), IMP_PER_TECHNIQUE.get(), IMP_PER_MELEE_HIT.get(), IMP_REST_DELAY_SECONDS.get(), IMP_DRAIN_PER_SECOND.get(), IMP_SLEEP_CLEARS.get(), IMP_HEADACHE_PERCENT.get(), IMP_BLUR_PERCENT.get(), IMP_HEAVY_PERCENT.get(), IMP_BLACKOUT_SECONDS.get(), IMP_BLACKOUT_AFTER_PERCENT.get(), IMP_IMPLANTS_OFF_SECONDS.get(), IMP_RESET_ON_DEATH.get());
            Implants.ToleranceRules tolerance = new Implants.ToleranceRules(IMP_BASE.get(), IMP_LEVELS_PER_POINT.get(), IMP_OVERLOAD_GAIN_PERCENT.get(), IMP_OVERLOAD_STRAIN_PER_SECOND.get());
            Implants.ImplantRules list = new Implants.ImplantRules(IMP_CORTEX_LOAD.get(), IMP_CORTEX_BANDWIDTH.get(), IMP_CORTEX_RECHARGE_PERCENT.get(), IMP_CORTEX_STRAIN_PERCENT.get(), IMP_DAMPENER_LOAD.get(), IMP_DAMPENER_STRAIN_PERCENT.get(), IMP_DAMPENER_ATTACK_SPEED_PERCENT.get(), IMP_OPTICS_LOAD.get(), IMP_OPTICS_DAMAGE_PERCENT.get(), IMP_OPTICS_SCANNER_PERCENT.get(), IMP_OPTICS_BLIND_SECONDS.get(), IMP_ADRENAL_LOAD.get(), IMP_ADRENAL_STRAIN_PERCENT.get(), IMP_ADRENAL_HEALTH_PERCENT.get(), IMP_ADRENAL_SECONDS.get(), IMP_ADRENAL_COOLDOWN_SECONDS.get(), IMP_ADRENAL_MAX_HEALTH.get(), IMP_LUNGS_LOAD.get(), IMP_LUNGS_HEAT_PERCENT.get(), IMP_LUNGS_AIR.get(), IMP_LUNGS_DRAIN_PERCENT.get(), IMP_SPINE_LOAD.get(), IMP_SPINE_BANDWIDTH.get(), IMP_SPINE_BLACKOUT_PERCENT.get(), IMP_SHUNT_LOAD.get(), IMP_SHUNT_DRAIN_PERCENT.get(), IMP_SHUNT_BANDWIDTH.get(), IMP_MYOMER_LOAD.get(), IMP_MYOMER_DAMAGE_PERCENT.get(), IMP_MYOMER_SPEED_PERCENT.get(), IMP_GRIP_LOAD.get(), IMP_GRIP_HEAT_PERCENT.get(), IMP_GRIP_SPEED_PERCENT.get(), IMP_LEGS_LOAD.get(), IMP_LEGS_SPEED_PERCENT.get(), IMP_LEGS_SAFE_FALL.get(), IMP_LEGS_FLIGHT_PERCENT.get(), IMP_WEAVE_LOAD.get(), IMP_WEAVE_ARMOR.get(), IMP_WEAVE_TOUGHNESS.get(), IMP_WEAVE_SLOW_PERCENT.get());
            return new Implants.Rules(station, strain, tolerance, list, monoRules());
        } catch (IllegalStateException notLoaded) {
            return Implants.Rules.DEFAULT;
        }
    }
    public static boolean wholeQuake() {
        try {
            return CORE_WHOLE_QUAKE.get();
        } catch (IllegalStateException notLoaded) {
            return false;
        }
    }

    public static DemThreat.ScramblerRules scramblerRules() {
        try {
            return new DemThreat.ScramblerRules(SCRAMBLER_DROP.get(), SCRAMBLER_COOLDOWN.get());
        } catch (IllegalStateException notLoaded) {
            return DemThreat.ScramblerRules.DEFAULT;
        }
    }
}
