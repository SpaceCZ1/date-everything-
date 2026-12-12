package datealive;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * The Date A Live advancements (data/datealive/advancement/*.json). Most of them can't be detected by vanilla triggers, so
 * their JSON uses the "impossible" trigger and the code grants them here when the moment happens.
 */
public final class ModAdvancements {
    private ModAdvancements() {}

    /** Every advancement the code grants (the tests check each one has its JSON and its texts). */
    public static final List<String> GRANTED = List.of("first_talk", "perfect_talk", "fraxinus", "first_gift", "loved_gift", "first_date",
            "date_event", "first_seal", "summon", "spirit_bed", "demon_king_rescue", "raid_won", "shield_breaker", "field_broken",
            "camp_rescue", "shelter", "true_spirit", "transform", "release", "formula_research", "realizer_license", "blueprint_research", "fabricator_tier3",
            "fissure_extractor", "spacequake_ritual", "dem_suit", "ship_cleared", "ship_loot", "blueprint_restored", "legendary_blueprint",
            "prototype_research", "prototype_research_all", "prototype_built",
            "geothermal_plant", "battery_bank", "fuel_canister", "fuel_cell", "rtg", "perimeter", "orbital_relay", "fusion",
            "dem_noticed", "dem_most_wanted", "dem_raid_won", "dem_territory_shield", "dem_adeptus", "dem_named",
            "bunker_built", "bunker_held", "bunker_repaired", "implant_installed", "full_conversion", "neural_blackout", "angel_at_work", "odd_jobs",
            "orbit_reached", "shuttle_built", "realizite_mined",
            "breathe_easy", "flare_survived", "derelict_cleared", "custom_piece", "custom_full", "core_power", "crystal_implant", "crystal_body", "phase_saved",
            "uplink_array", "uplink_scan", "uplink_decrypt", "orbital_strike",
            "lunar_booster", "moon_landing", "ratatoskr_beacon", "lunar_ark",
            "westcott_woken", "westcott_defeated", "zero_strain", "sephira_catalyst", "third_sephira",
            "first_chapter", "her_story");

    /** Grants it (once; nothing happens if the player already has it or the advancement is missing). */
    public static void award(ServerPlayer player, String id) {
        if (player == null) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;
        AdvancementHolder holder = server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath(DateALiveMod.MODID, id));
        if (holder == null) return;
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
        if (progress.isDone()) return;
        for (String criterion : progress.getRemainingCriteria()) player.getAdvancements().award(holder, criterion);
    }
}
