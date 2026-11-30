package com.ahmetakif.ambientcolony.registry;

import com.ahmetakif.ambientcolony.model.BuildingAcousticProfile;
import com.ahmetakif.ambientcolony.model.MovementRule;
import com.ahmetakif.ambientcolony.model.PropagationTier;
import com.ahmetakif.ambientcolony.model.SoundAnchorMode;
import com.ahmetakif.ambientcolony.model.SoundCategoryType;
import com.ahmetakif.ambientcolony.model.SoundLayer;
import com.ahmetakif.ambientcolony.model.TimeWindow;
import com.ahmetakif.ambientcolony.model.WeatherRule;
import com.minecolonies.api.colony.buildings.ModBuildings;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;
import java.util.Objects;

/**
 * Registers individualized {@link BuildingAcousticProfile}s for every functional MineColonies 1.21.1 building.
 * <p>
 * Decorative or workerless logistics blocks ({@code postbox}, {@code stash}) are intentionally omitted.
 * Nature ambience and animal vocalizations are left to AmbientSounds and vanilla mobs.
 */
public final class DefaultBuildingProfiles {
    private DefaultBuildingProfiles() {
    }

    /**
     * Populates {@code registry} with all default MineColonies building acoustic profiles.
     */
    public static void registerAll(BuildingProfileRegistry registry) {
        Objects.requireNonNull(registry, "registry must not be null");
        registerCivicAndSocialProfiles(registry);
        registerLogisticsProfiles(registry);
        registerHeavyCraftProfiles(registry);
        registerFineCraftAndMagicProfiles(registry);
        registerGatheringProfiles(registry);
        registerAgricultureAndFoodProfiles(registry);
        registerMilitaryProfiles(registry);
    }

    private static void registerCivicAndSocialProfiles(BuildingProfileRegistry registry) {
        registry.register(profile(
                ModBuildings.TOWNHALL_ID, SoundCategoryType.CIVIC, SoundAnchorMode.BUILDING_CENTER,
                1, false, 180,
                List.of(
                        layer(ModSounds.CIVIC_PARCHMENT_RUSTLE, 1, PropagationTier.INTIMATE, 1.4f, 0.95f, 1.05f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 0.8f, 0.88f, 1.02f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_QUILL_WRITE, 3, PropagationTier.INTIMATE, 1.1f, 0.96f, 1.08f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_PAGE_TURN, 5, PropagationTier.INTIMATE, 1.0f, 0.94f, 1.04f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        // Tavern max level in MineColonies is 3.
        registry.register(profile(
                ModBuildings.TAVERN_ID, SoundCategoryType.SOCIAL, SoundAnchorMode.BUILDING_CENTER,
                1, false, 120,
                List.of(
                        layer(ModSounds.SOCIAL_HEARTH_CRACKLE, 1, PropagationTier.LOCAL, 1.2f, 0.92f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.SOCIAL_MUG_CLINK, 1, PropagationTier.LOCAL, 1.1f, 1.05f, 1.18f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.SOCIAL_TAVERN_MURMUR_SOFT, 1, PropagationTier.LOCAL, 1.3f, 0.92f, 1.02f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_WOOD_CREAK, 2, PropagationTier.INTIMATE, 0.7f, 0.85f, 0.98f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.SOCIAL_TAVERN_MURMUR_LIVELY, 3, PropagationTier.LOCAL, 1.5f, 0.98f, 1.08f, 0.80f, TimeWindow.EVENING_AND_NIGHT, WeatherRule.ANY),
                        layer(ModSounds.SOCIAL_LUTE_STRUM_DISTANT, 3, PropagationTier.LOCAL, 0.7f, 0.96f, 1.04f, 0.70f, TimeWindow.EVENING_AND_NIGHT, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.HOME_ID, SoundCategoryType.SOCIAL, SoundAnchorMode.BUILDING_CENTER,
                1, false, 240,
                List.of(
                        layer(ModSounds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 1.3f, 0.85f, 0.98f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.SOCIAL_POT_SIMMER, 3, PropagationTier.INTIMATE, 0.9f, 0.92f, 1.04f, 0.65f, TimeWindow.EVENING_AND_NIGHT, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_PAGE_TURN, 5, PropagationTier.INTIMATE, 0.8f, 0.94f, 1.05f, 0.70f, TimeWindow.EVENING_AND_NIGHT, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.UNIVERSITY_ID, SoundCategoryType.CIVIC, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 135,
                List.of(
                        layer(ModSounds.CIVIC_PAGE_TURN, 1, PropagationTier.INTIMATE, 1.5f, 0.94f, 1.04f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_QUILL_WRITE, 1, PropagationTier.INTIMATE, 1.2f, 0.95f, 1.06f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_PARCHMENT_RUSTLE, 3, PropagationTier.INTIMATE, 1.1f, 0.94f, 1.04f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_GEARS_TICK, 5, PropagationTier.INTIMATE, 0.8f, 0.96f, 1.06f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.LIBRARY_ID, SoundCategoryType.CIVIC, SoundAnchorMode.BUILDING_CENTER,
                1, false, 150,
                List.of(
                        layer(ModSounds.CIVIC_PAGE_TURN, 1, PropagationTier.INTIMATE, 1.6f, 0.94f, 1.04f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 0.8f, 0.90f, 1.00f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_QUILL_WRITE, 3, PropagationTier.INTIMATE, 1.1f, 0.96f, 1.05f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_PARCHMENT_RUSTLE, 5, PropagationTier.INTIMATE, 1.0f, 0.95f, 1.04f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.SCHOOL_ID, SoundCategoryType.CIVIC, SoundAnchorMode.BUILDING_CENTER,
                1, false, 135,
                List.of(
                        layer(ModSounds.CIVIC_PAGE_TURN, 1, PropagationTier.INTIMATE, 1.2f, 0.98f, 1.08f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_QUILL_WRITE, 1, PropagationTier.INTIMATE, 1.1f, 1.02f, 1.14f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_SCHOOL_MURMUR, 1, PropagationTier.LOCAL, 1.3f, 1.08f, 1.20f, 0.65f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_WOOD_CREAK, 5, PropagationTier.INTIMATE, 0.8f, 0.92f, 1.02f, 0.65f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.HOSPITAL_ID, SoundCategoryType.CIVIC, SoundAnchorMode.BUILDING_CENTER,
                1, false, 165,
                List.of(
                        layer(ModSounds.CIVIC_GLASS_VIAL, 1, PropagationTier.INTIMATE, 1.2f, 1.05f, 1.18f, 0.70f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 0.9f, 0.86f, 0.98f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_MORTAR_PESTLE, 3, PropagationTier.INTIMATE, 1.3f, 0.95f, 1.05f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_PARCHMENT_RUSTLE, 5, PropagationTier.INTIMATE, 0.9f, 0.94f, 1.04f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.GRAVEYARD_ID, SoundCategoryType.CIVIC, SoundAnchorMode.BUILDING_CENTER,
                1, false, 210,
                List.of(
                        layer(ModSounds.CIVIC_GRAVE_SHOVEL, 1, PropagationTier.LOCAL, 1.3f, 0.85f, 0.96f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSounds.CIVIC_IRON_GATE_CREAK, 3, PropagationTier.LOCAL, 0.9f, 0.78f, 0.88f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_WOOD_CREAK, 5, PropagationTier.INTIMATE, 0.8f, 0.75f, 0.86f, 0.60f, TimeWindow.EVENING_AND_NIGHT, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.MYSTICAL_SITE_ID, SoundCategoryType.CIVIC, SoundAnchorMode.BUILDING_CENTER,
                0, false, 220,
                List.of(
                        layer(ModSounds.CRAFT_ENCHANT_HUM, 1, PropagationTier.INTIMATE, 1.2f, 0.92f, 1.02f, 0.50f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_MYSTICAL_CHIME, 3, PropagationTier.LOCAL, 0.9f, 0.96f, 1.08f, 0.55f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_MYSTICAL_CHIME, 5, PropagationTier.LOCAL, 0.7f, 0.90f, 1.00f, 0.60f, TimeWindow.EVENING_AND_NIGHT, WeatherRule.ANY)
                )
        ));
    }

    private static void registerLogisticsProfiles(BuildingProfileRegistry registry) {
        registry.register(profile(
                ModBuildings.BUILDER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 100,
                List.of(
                        stationaryLayer(ModSounds.CRAFT_WOOD_HAMMER, 1, PropagationTier.LOCAL, 1.5f, 0.92f, 1.06f, 0.90f, TimeWindow.ANY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSounds.CRAFT_HAND_SAW, 1, PropagationTier.LOCAL, 1.1f, 0.95f, 1.06f, 0.85f, TimeWindow.ANY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSounds.CRAFT_CHISEL_STONE, 3, PropagationTier.LOCAL, 1.1f, 0.94f, 1.08f, 0.85f, TimeWindow.ANY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSounds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.9f, 0.90f, 1.00f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.WAREHOUSE_ID, SoundCategoryType.CRAFT, SoundAnchorMode.BUILDING_CENTER,
                1, false, 150,
                List.of(
                        layer(ModSounds.GATHERING_CRATE_DRAG, 1, PropagationTier.LOCAL, 1.4f, 0.88f, 1.00f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 1.0f, 0.90f, 1.02f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_PARCHMENT_RUSTLE, 3, PropagationTier.INTIMATE, 0.8f, 0.95f, 1.05f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_WINCH_CHAIN, 5, PropagationTier.LOCAL, 0.8f, 0.90f, 1.02f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.DELIVERYMAN_ID, SoundCategoryType.CRAFT, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 135,
                List.of(
                        movingLayer(ModSounds.GATHERING_CRATE_DRAG, 1, PropagationTier.LOCAL, 1.3f, 0.95f, 1.08f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        movingLayer(ModSounds.MILITARY_LEATHER_ARMOR, 3, PropagationTier.INTIMATE, 1.2f, 0.98f, 1.08f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        movingLayer(ModSounds.CIVIC_PARCHMENT_RUSTLE, 5, PropagationTier.INTIMATE, 0.8f, 0.96f, 1.05f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));
    }

    private static void registerHeavyCraftProfiles(BuildingProfileRegistry registry) {
        registry.register(profile(
                ModBuildings.BLACKSMITH_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 105,
                List.of(
                        layer(ModSounds.CRAFT_ANVIL_HIT_LIGHT, 1, PropagationTier.CARRYING, 1.5f, 0.94f, 1.08f, 0.95f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_BELLOWS_PUFF, 1, PropagationTier.LOCAL, 0.9f, 0.88f, 0.98f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_METAL_QUENCH, 3, PropagationTier.LOCAL, 1.0f, 1.02f, 1.15f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_GRINDSTONE, 3, PropagationTier.LOCAL, 1.1f, 0.94f, 1.05f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_ANVIL_HIT_HEAVY, 5, PropagationTier.CARRYING, 1.2f, 0.85f, 0.96f, 1.00f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.SMELTERY_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 120,
                List.of(
                        layer(ModSounds.CRAFT_FURNACE_ROAR, 1, PropagationTier.LOCAL, 1.4f, 0.88f, 1.00f, 0.90f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_BELLOWS_PUFF, 1, PropagationTier.LOCAL, 1.1f, 0.86f, 0.98f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_METAL_QUENCH, 3, PropagationTier.LOCAL, 1.0f, 0.96f, 1.08f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_BUCKET_METAL, 3, PropagationTier.LOCAL, 0.8f, 0.92f, 1.04f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_ANVIL_HIT_HEAVY, 5, PropagationTier.CARRYING, 0.9f, 0.88f, 0.98f, 0.90f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.SAWMILL_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 115,
                List.of(
                        layer(ModSounds.CRAFT_HAND_SAW, 1, PropagationTier.LOCAL, 1.5f, 0.94f, 1.06f, 0.90f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_WOOD_HAMMER, 1, PropagationTier.LOCAL, 1.0f, 0.92f, 1.04f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_GRINDSTONE, 3, PropagationTier.LOCAL, 0.9f, 0.95f, 1.05f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_LARGE_SAW, 5, PropagationTier.CARRYING, 1.3f, 0.85f, 0.96f, 0.95f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.STONE_MASON_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 120,
                List.of(
                        layer(ModSounds.CRAFT_CHISEL_STONE, 1, PropagationTier.LOCAL, 1.6f, 0.94f, 1.08f, 0.90f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_WOOD_HAMMER, 1, PropagationTier.LOCAL, 0.9f, 0.88f, 1.00f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_GRINDSTONE, 3, PropagationTier.LOCAL, 1.1f, 0.92f, 1.04f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_CRUSHER_POUND, 5, PropagationTier.CARRYING, 1.0f, 0.86f, 0.96f, 0.90f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.STONE_SMELTERY_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 130,
                List.of(
                        layer(ModSounds.CRAFT_FURNACE_ROAR, 1, PropagationTier.LOCAL, 1.4f, 0.90f, 1.02f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_CHISEL_STONE, 1, PropagationTier.LOCAL, 1.0f, 0.94f, 1.06f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_BELLOWS_PUFF, 3, PropagationTier.LOCAL, 1.0f, 0.90f, 1.00f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.9f, 0.88f, 0.98f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.CRUSHER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 115,
                List.of(
                        layer(ModSounds.CRAFT_CHISEL_STONE, 1, PropagationTier.LOCAL, 1.2f, 0.88f, 1.00f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_CRUSHER_POUND, 3, PropagationTier.CARRYING, 1.5f, 0.84f, 0.96f, 0.95f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_SIFTER_SHAKE, 5, PropagationTier.LOCAL, 1.0f, 0.92f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.SIFTER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 120,
                List.of(
                        layer(ModSounds.CRAFT_SIFTER_SHAKE, 1, PropagationTier.LOCAL, 1.6f, 0.94f, 1.08f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_CRATE_DRAG, 3, PropagationTier.LOCAL, 1.0f, 0.92f, 1.04f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_WOOD_HAMMER, 5, PropagationTier.LOCAL, 0.8f, 0.94f, 1.04f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.MECHANIC_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 120,
                List.of(
                        layer(ModSounds.CRAFT_GEARS_TICK, 1, PropagationTier.INTIMATE, 1.4f, 0.96f, 1.08f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_WOOD_HAMMER, 1, PropagationTier.LOCAL, 1.1f, 0.94f, 1.05f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_HAND_SAW, 3, PropagationTier.LOCAL, 1.0f, 0.95f, 1.06f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_ANVIL_HIT_LIGHT, 5, PropagationTier.CARRYING, 0.9f, 1.00f, 1.12f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.GLASSBLOWER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 130,
                List.of(
                        layer(ModSounds.CRAFT_FURNACE_ROAR, 1, PropagationTier.LOCAL, 1.3f, 0.94f, 1.06f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_GLASS_VIAL, 1, PropagationTier.INTIMATE, 1.3f, 1.00f, 1.14f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_BELLOWS_PUFF, 3, PropagationTier.LOCAL, 1.0f, 0.96f, 1.08f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_METAL_QUENCH, 5, PropagationTier.LOCAL, 0.9f, 1.02f, 1.12f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.CONCRETE_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 130,
                List.of(
                        layer(ModSounds.GATHERING_BUCKET_METAL, 1, PropagationTier.LOCAL, 1.3f, 0.92f, 1.04f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_SIFTER_SHAKE, 1, PropagationTier.LOCAL, 1.1f, 0.90f, 1.02f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_DYE_STIR, 3, PropagationTier.INTIMATE, 1.0f, 0.92f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_CRUSHER_POUND, 5, PropagationTier.CARRYING, 0.9f, 0.86f, 0.96f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));
    }

    private static void registerFineCraftAndMagicProfiles(BuildingProfileRegistry registry) {
        registry.register(profile(
                ModBuildings.FLETCHER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 130,
                List.of(
                        layer(ModSounds.CRAFT_HAND_SAW, 1, PropagationTier.LOCAL, 1.3f, 1.00f, 1.12f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.MILITARY_LEATHER_ARMOR, 1, PropagationTier.INTIMATE, 1.1f, 0.96f, 1.06f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_SHEARS_SNIP, 3, PropagationTier.INTIMATE, 1.0f, 1.02f, 1.14f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.MILITARY_BOW_RELEASE, 5, PropagationTier.CARRYING, 0.9f, 0.96f, 1.08f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.DYER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 135,
                List.of(
                        layer(ModSounds.CRAFT_DYE_STIR, 1, PropagationTier.INTIMATE, 1.5f, 0.95f, 1.08f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_WATERING_CAN, 1, PropagationTier.INTIMATE, 1.0f, 0.94f, 1.04f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_POTION_BUBBLE, 3, PropagationTier.INTIMATE, 1.1f, 0.96f, 1.06f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_FURNACE_ROAR, 5, PropagationTier.LOCAL, 0.8f, 0.94f, 1.04f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.ALCHEMIST_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 130,
                List.of(
                        layer(ModSounds.CIVIC_GLASS_VIAL, 1, PropagationTier.INTIMATE, 1.3f, 0.98f, 1.10f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_POTION_BUBBLE, 1, PropagationTier.INTIMATE, 1.3f, 0.94f, 1.06f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_MORTAR_PESTLE, 3, PropagationTier.INTIMATE, 1.1f, 0.96f, 1.08f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_DYE_STIR, 5, PropagationTier.INTIMATE, 0.9f, 0.95f, 1.06f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.ENCHANTER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 145,
                List.of(
                        layer(ModSounds.CIVIC_PAGE_TURN, 1, PropagationTier.INTIMATE, 1.3f, 0.94f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_ENCHANT_HUM, 1, PropagationTier.INTIMATE, 1.2f, 0.96f, 1.06f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_QUILL_WRITE, 3, PropagationTier.INTIMATE, 1.0f, 0.96f, 1.06f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_MYSTICAL_CHIME, 5, PropagationTier.LOCAL, 1.0f, 0.98f, 1.10f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));
    }

    private static void registerGatheringProfiles(BuildingProfileRegistry registry) {
        registry.register(profile(
                ModBuildings.MINER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 115,
                List.of(
                        stationaryLayer(ModSounds.GATHERING_PICKAXE_ECHO, 1, PropagationTier.CARRYING, 1.6f, 0.88f, 1.02f, 0.95f, TimeWindow.ANY, WeatherRule.ANY),
                        stationaryLayer(ModSounds.GATHERING_WINCH_CHAIN, 1, PropagationTier.LOCAL, 0.9f, 0.88f, 1.00f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        stationaryLayer(ModSounds.GATHERING_MINECART_CREAK, 3, PropagationTier.LOCAL, 1.1f, 0.86f, 0.98f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        stationaryLayer(ModSounds.CRAFT_CRUSHER_POUND, 5, PropagationTier.CARRYING, 0.9f, 0.84f, 0.94f, 0.90f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        // Quarries have max level 1 in MineColonies.
        registry.register(profile(
                ModBuildings.SIMPLE_QUARRY_ID, SoundCategoryType.CRAFT, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 120,
                List.of(
                        stationaryLayer(ModSounds.GATHERING_PICKAXE_ECHO, 1, PropagationTier.CARRYING, 1.5f, 0.88f, 1.00f, 0.95f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSounds.CRAFT_CHISEL_STONE, 1, PropagationTier.LOCAL, 1.1f, 0.92f, 1.04f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSounds.GATHERING_CRATE_DRAG, 1, PropagationTier.LOCAL, 0.8f, 0.88f, 0.98f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN)
                )
        ));

        registry.register(profile(
                ModBuildings.MEDIUM_QUARRY_ID, SoundCategoryType.CRAFT, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 115,
                List.of(
                        stationaryLayer(ModSounds.GATHERING_PICKAXE_ECHO, 1, PropagationTier.CARRYING, 1.4f, 0.86f, 0.98f, 0.95f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSounds.GATHERING_WINCH_CHAIN, 1, PropagationTier.LOCAL, 1.1f, 0.88f, 1.00f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSounds.GATHERING_MINECART_CREAK, 1, PropagationTier.LOCAL, 1.0f, 0.86f, 0.96f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSounds.CRAFT_CRUSHER_POUND, 1, PropagationTier.CARRYING, 0.9f, 0.84f, 0.94f, 0.90f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN)
                )
        ));

        registry.register(profile(
                ModBuildings.NETHERWORKER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 135,
                List.of(
                        layer(ModSounds.GATHERING_PICKAXE_ECHO, 1, PropagationTier.CARRYING, 1.3f, 0.84f, 0.96f, 0.90f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_FURNACE_ROAR, 1, PropagationTier.LOCAL, 1.0f, 0.86f, 0.96f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_CRATE_DRAG, 3, PropagationTier.LOCAL, 1.0f, 0.90f, 1.00f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_WINCH_CHAIN, 5, PropagationTier.LOCAL, 0.9f, 0.85f, 0.96f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.LUMBERJACK_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 115,
                List.of(
                        stationaryLayer(ModSounds.GATHERING_AXE_CHOP, 1, PropagationTier.CARRYING, 1.6f, 0.88f, 1.02f, 0.95f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSounds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 0.9f, 0.84f, 0.96f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSounds.CRAFT_HAND_SAW, 3, PropagationTier.LOCAL, 1.1f, 0.92f, 1.04f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSounds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.8f, 0.88f, 0.98f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN)
                )
        ));

        registry.register(profile(
                ModBuildings.FISHERMAN_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 150,
                List.of(
                        stationaryLayer(ModSounds.GATHERING_FISHING_CAST, 1, PropagationTier.LOCAL, 1.5f, 0.94f, 1.06f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        stationaryLayer(ModSounds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 0.9f, 0.88f, 0.98f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        stationaryLayer(ModSounds.GATHERING_BUCKET_METAL, 3, PropagationTier.LOCAL, 1.0f, 0.96f, 1.06f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        stationaryLayer(ModSounds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.8f, 0.92f, 1.02f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.PLANTATION_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 135,
                List.of(
                        stationaryLayer(ModSounds.GATHERING_HOE_TILL, 1, PropagationTier.LOCAL, 1.3f, 0.94f, 1.06f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSounds.GATHERING_SCYTHE_CUT, 1, PropagationTier.LOCAL, 1.2f, 0.96f, 1.08f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.CLEAR_ONLY),
                        stationaryLayer(ModSounds.GATHERING_WATERING_CAN, 3, PropagationTier.INTIMATE, 1.0f, 0.96f, 1.08f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.CLEAR_ONLY),
                        stationaryLayer(ModSounds.GATHERING_SHEARS_SNIP, 5, PropagationTier.INTIMATE, 0.9f, 1.00f, 1.12f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN)
                )
        ));

        registry.register(profile(
                ModBuildings.FLORIST_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 150,
                List.of(
                        layer(ModSounds.GATHERING_SHEARS_SNIP, 1, PropagationTier.INTIMATE, 1.4f, 1.02f, 1.14f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_WATERING_CAN, 1, PropagationTier.INTIMATE, 1.2f, 0.98f, 1.08f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.CLEAR_ONLY),
                        layer(ModSounds.CIVIC_MORTAR_PESTLE, 3, PropagationTier.INTIMATE, 0.9f, 0.96f, 1.06f, 0.70f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.8f, 0.95f, 1.04f, 0.70f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.COMPOSTER_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 145,
                List.of(
                        layer(ModSounds.CIVIC_GRAVE_SHOVEL, 1, PropagationTier.LOCAL, 1.4f, 0.90f, 1.02f, 0.80f, TimeWindow.ANY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSounds.GATHERING_HOE_TILL, 1, PropagationTier.LOCAL, 1.0f, 0.92f, 1.04f, 0.75f, TimeWindow.ANY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSounds.GATHERING_BUCKET_METAL, 3, PropagationTier.LOCAL, 0.9f, 0.92f, 1.02f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_SIFTER_SHAKE, 5, PropagationTier.LOCAL, 0.9f, 0.90f, 1.00f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));
    }

    private static void registerAgricultureAndFoodProfiles(BuildingProfileRegistry registry) {
        registry.register(profile(
                ModBuildings.FARMER_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 130,
                List.of(
                        stationaryLayer(ModSounds.GATHERING_HOE_TILL, 1, PropagationTier.LOCAL, 1.4f, 0.94f, 1.06f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSounds.GATHERING_SCYTHE_CUT, 1, PropagationTier.LOCAL, 1.3f, 0.95f, 1.06f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.CLEAR_ONLY),
                        stationaryLayer(ModSounds.GATHERING_GRAIN_SCATTER, 3, PropagationTier.INTIMATE, 1.0f, 0.96f, 1.08f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.CLEAR_ONLY),
                        stationaryLayer(ModSounds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.9f, 0.92f, 1.02f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN)
                )
        ));

        registry.register(profile(
                ModBuildings.BAKERY_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 120,
                List.of(
                        layer(ModSounds.SOCIAL_HEARTH_CRACKLE, 1, PropagationTier.LOCAL, 1.3f, 0.94f, 1.04f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_SIFTER_SHAKE, 1, PropagationTier.LOCAL, 1.1f, 1.02f, 1.12f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.SOCIAL_DISHES_CLATTER, 3, PropagationTier.INTIMATE, 1.1f, 0.96f, 1.08f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CRAFT_FURNACE_ROAR, 5, PropagationTier.LOCAL, 0.9f, 0.92f, 1.02f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.COOK_ID, SoundCategoryType.SOCIAL, SoundAnchorMode.BUILDING_CENTER,
                1, false, 120,
                List.of(
                        layer(ModSounds.SOCIAL_DISHES_CLATTER, 1, PropagationTier.INTIMATE, 1.4f, 0.96f, 1.08f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.SOCIAL_HEARTH_CRACKLE, 1, PropagationTier.LOCAL, 1.1f, 0.94f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.SOCIAL_TAVERN_MURMUR_SOFT, 3, PropagationTier.LOCAL, 1.2f, 0.94f, 1.04f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.SOCIAL_MUG_CLINK, 5, PropagationTier.LOCAL, 1.0f, 1.00f, 1.12f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.KITCHEN_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 115,
                List.of(
                        layer(ModSounds.SOCIAL_KITCHEN_CHOP, 1, PropagationTier.INTIMATE, 1.5f, 1.02f, 1.14f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.SOCIAL_POT_SIMMER, 1, PropagationTier.INTIMATE, 1.2f, 0.94f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.SOCIAL_DISHES_CLATTER, 3, PropagationTier.INTIMATE, 1.1f, 0.98f, 1.10f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.SOCIAL_HEARTH_CRACKLE, 1, PropagationTier.LOCAL, 0.9f, 0.94f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.COWBOY_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 145,
                List.of(
                        layer(ModSounds.GATHERING_BUCKET_METAL, 1, PropagationTier.LOCAL, 1.4f, 0.94f, 1.06f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 1.0f, 0.88f, 0.98f, 0.70f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_GRAIN_SCATTER, 3, PropagationTier.INTIMATE, 1.1f, 0.95f, 1.05f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.9f, 0.90f, 1.00f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.SHEPHERD_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 145,
                List.of(
                        layer(ModSounds.GATHERING_SHEARS_SNIP, 1, PropagationTier.INTIMATE, 1.5f, 0.98f, 1.10f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 0.9f, 0.88f, 0.98f, 0.70f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_GRAIN_SCATTER, 3, PropagationTier.INTIMATE, 1.0f, 0.96f, 1.06f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.8f, 0.92f, 1.02f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.SWINE_HERDER_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 145,
                List.of(
                        layer(ModSounds.GATHERING_BUCKET_METAL, 1, PropagationTier.LOCAL, 1.3f, 0.92f, 1.02f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_GRAIN_SCATTER, 1, PropagationTier.INTIMATE, 1.2f, 0.94f, 1.04f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_GRAVE_SHOVEL, 3, PropagationTier.LOCAL, 0.9f, 0.90f, 1.00f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSounds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.8f, 0.90f, 1.00f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.CHICKENHERDER_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 145,
                List.of(
                        layer(ModSounds.GATHERING_GRAIN_SCATTER, 1, PropagationTier.INTIMATE, 1.5f, 1.00f, 1.12f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 1.0f, 0.92f, 1.02f, 0.70f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_WATERING_CAN, 3, PropagationTier.INTIMATE, 1.0f, 0.96f, 1.08f, 0.70f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.8f, 0.94f, 1.04f, 0.70f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.RABBIT_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 160,
                List.of(
                        layer(ModSounds.GATHERING_GRAIN_SCATTER, 1, PropagationTier.INTIMATE, 1.4f, 1.02f, 1.12f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 1.0f, 0.94f, 1.04f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_WATERING_CAN, 3, PropagationTier.INTIMATE, 0.9f, 0.98f, 1.08f, 0.70f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_SHEARS_SNIP, 5, PropagationTier.INTIMATE, 0.8f, 1.00f, 1.10f, 0.70f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.BEEKEEPER_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 150,
                List.of(
                        layer(ModSounds.GATHERING_BEEHIVE_SMOKER, 1, PropagationTier.INTIMATE, 1.5f, 0.95f, 1.06f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.CLEAR_ONLY),
                        layer(ModSounds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 0.9f, 0.92f, 1.02f, 0.65f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSounds.CIVIC_GLASS_VIAL, 3, PropagationTier.INTIMATE, 1.1f, 0.98f, 1.08f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_SHEARS_SNIP, 5, PropagationTier.INTIMATE, 0.9f, 1.00f, 1.10f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.CLEAR_ONLY)
                )
        ));
    }

    private static void registerMilitaryProfiles(BuildingProfileRegistry registry) {
        registry.register(profile(
                ModBuildings.GUARD_TOWER_ID, SoundCategoryType.MILITARY, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 160,
                List.of(
                        layer(ModSounds.MILITARY_LEATHER_ARMOR, 1, PropagationTier.INTIMATE, 1.3f, 0.94f, 1.05f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        raidLayer(ModSounds.MILITARY_BOW_RELEASE, 1, PropagationTier.CARRYING, 1.1f, 0.94f, 1.08f, 0.90f),
                        raidLayer(ModSounds.MILITARY_SWORD_STEEL_CLASH, 1, PropagationTier.CARRYING, 1.1f, 0.95f, 1.08f, 0.90f),
                        layer(ModSounds.MILITARY_CHAINMAIL_CLINK, 1, PropagationTier.LOCAL, 1.2f, 0.94f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.MILITARY_PLATE_ARMOR, 5, PropagationTier.LOCAL, 1.1f, 0.90f, 1.00f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.BARRACKS_ID, SoundCategoryType.MILITARY, SoundAnchorMode.BUILDING_CENTER,
                1, false, 145,
                List.of(
                        layer(ModSounds.MILITARY_LEATHER_ARMOR, 1, PropagationTier.INTIMATE, 1.2f, 0.92f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        raidLayer(ModSounds.MILITARY_SWORD_STEEL_CLASH, 1, PropagationTier.CARRYING, 1.0f, 0.94f, 1.08f, 0.90f),
                        layer(ModSounds.MILITARY_CHAINMAIL_CLINK, 1, PropagationTier.LOCAL, 1.3f, 0.92f, 1.04f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.MILITARY_PLATE_ARMOR, 5, PropagationTier.LOCAL, 1.2f, 0.88f, 0.98f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.BARRACKS_TOWER_ID, SoundCategoryType.MILITARY, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 150,
                List.of(
                        layer(ModSounds.MILITARY_LEATHER_ARMOR, 1, PropagationTier.INTIMATE, 1.2f, 0.94f, 1.06f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        raidLayer(ModSounds.MILITARY_BOW_RELEASE, 1, PropagationTier.CARRYING, 1.1f, 0.94f, 1.08f, 0.90f),
                        raidLayer(ModSounds.MILITARY_SWORD_STEEL_CLASH, 1, PropagationTier.CARRYING, 1.1f, 0.95f, 1.08f, 0.90f),
                        layer(ModSounds.MILITARY_CHAINMAIL_CLINK, 1, PropagationTier.LOCAL, 1.2f, 0.94f, 1.05f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.MILITARY_PLATE_ARMOR, 5, PropagationTier.LOCAL, 1.1f, 0.90f, 1.00f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.ARCHERY_ID, SoundCategoryType.MILITARY, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 105,
                List.of(
                        layer(ModSounds.MILITARY_BOW_RELEASE, 1, PropagationTier.CARRYING, 1.6f, 0.94f, 1.08f, 0.90f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSounds.MILITARY_LEATHER_ARMOR, 3, PropagationTier.INTIMATE, 1.0f, 0.95f, 1.05f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.MILITARY_CHAINMAIL_CLINK, 5, PropagationTier.LOCAL, 0.9f, 0.94f, 1.04f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN)
                )
        ));

        registry.register(profile(
                ModBuildings.COMBAT_ACADEMY_ID, SoundCategoryType.MILITARY, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 100,
                List.of(
                        layer(ModSounds.MILITARY_SWORD_WOOD_CLASH, 1, PropagationTier.LOCAL, 1.5f, 0.95f, 1.08f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSounds.MILITARY_LEATHER_ARMOR, 1, PropagationTier.INTIMATE, 0.9f, 0.94f, 1.05f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.MILITARY_SWORD_STEEL_CLASH, 3, PropagationTier.CARRYING, 1.4f, 0.96f, 1.10f, 0.90f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSounds.MILITARY_PLATE_ARMOR, 5, PropagationTier.LOCAL, 1.0f, 0.90f, 1.02f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.GATE_HOUSE_ID, SoundCategoryType.MILITARY, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 150,
                List.of(
                        layer(ModSounds.MILITARY_LEATHER_ARMOR, 1, PropagationTier.INTIMATE, 1.2f, 0.94f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.CIVIC_IRON_GATE_CREAK, 1, PropagationTier.LOCAL, 0.9f, 0.86f, 0.96f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        raidLayer(ModSounds.MILITARY_BOW_RELEASE, 1, PropagationTier.CARRYING, 1.0f, 0.94f, 1.08f, 0.90f),
                        raidLayer(ModSounds.MILITARY_SWORD_STEEL_CLASH, 1, PropagationTier.CARRYING, 1.0f, 0.95f, 1.08f, 0.90f),
                        layer(ModSounds.MILITARY_CHAINMAIL_CLINK, 3, PropagationTier.LOCAL, 1.2f, 0.92f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.MILITARY_PLATE_ARMOR, 5, PropagationTier.LOCAL, 1.0f, 0.90f, 1.00f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.STABLE_ID, SoundCategoryType.MILITARY, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 140,
                List.of(
                        layer(ModSounds.MILITARY_LEATHER_ARMOR, 1, PropagationTier.INTIMATE, 1.3f, 0.92f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_BUCKET_METAL, 1, PropagationTier.LOCAL, 1.1f, 0.94f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSounds.GATHERING_GRAIN_SCATTER, 3, PropagationTier.INTIMATE, 1.0f, 0.94f, 1.04f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSounds.MILITARY_CHAINMAIL_CLINK, 5, PropagationTier.LOCAL, 0.9f, 0.92f, 1.02f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));
    }

    private static BuildingAcousticProfile profile(
            String buildingRegistryId,
            SoundCategoryType category,
            SoundAnchorMode anchorMode,
            int minOccupancy,
            boolean requireWorkingStatus,
            int baseCooldownTicks,
            List<SoundLayer> layers
    ) {
        return new BuildingAcousticProfile(
                buildingRegistryId,
                category,
                anchorMode,
                minOccupancy,
                requireWorkingStatus,
                baseCooldownTicks,
                layers
        );
    }

    private static SoundLayer layer(
            DeferredHolder<SoundEvent, SoundEvent> sound,
            int minLevel,
            PropagationTier tier,
            float weight,
            float pitchMin,
            float pitchMax,
            float volumeMultiplier,
            TimeWindow timeWindow,
            WeatherRule weatherRule
    ) {
        return createLayer(sound, minLevel, tier, weight, pitchMin, pitchMax, volumeMultiplier, timeWindow, weatherRule, MovementRule.ANY, false);
    }

    private static SoundLayer stationaryLayer(
            DeferredHolder<SoundEvent, SoundEvent> sound,
            int minLevel,
            PropagationTier tier,
            float weight,
            float pitchMin,
            float pitchMax,
            float volumeMultiplier,
            TimeWindow timeWindow,
            WeatherRule weatherRule
    ) {
        return createLayer(sound, minLevel, tier, weight, pitchMin, pitchMax, volumeMultiplier, timeWindow, weatherRule, MovementRule.STATIONARY_ONLY, false);
    }

    private static SoundLayer movingLayer(
            DeferredHolder<SoundEvent, SoundEvent> sound,
            int minLevel,
            PropagationTier tier,
            float weight,
            float pitchMin,
            float pitchMax,
            float volumeMultiplier,
            TimeWindow timeWindow,
            WeatherRule weatherRule
    ) {
        return createLayer(sound, minLevel, tier, weight, pitchMin, pitchMax, volumeMultiplier, timeWindow, weatherRule, MovementRule.MOVING_ONLY, false);
    }

    private static SoundLayer raidLayer(
            DeferredHolder<SoundEvent, SoundEvent> sound,
            int minLevel,
            PropagationTier tier,
            float weight,
            float pitchMin,
            float pitchMax,
            float volumeMultiplier
    ) {
        return createLayer(sound, minLevel, tier, weight, pitchMin, pitchMax, volumeMultiplier, TimeWindow.ANY, WeatherRule.ANY, MovementRule.ANY, true);
    }

    private static SoundLayer createLayer(
            DeferredHolder<SoundEvent, SoundEvent> sound,
            int minLevel,
            PropagationTier tier,
            float weight,
            float pitchMin,
            float pitchMax,
            float volumeMultiplier,
            TimeWindow timeWindow,
            WeatherRule weatherRule,
            MovementRule movementRule,
            boolean raidOnly
    ) {
        return new SoundLayer(
                sound.getId(),
                minLevel,
                5,
                tier,
                weight,
                pitchMin,
                pitchMax,
                volumeMultiplier,
                timeWindow,
                weatherRule,
                movementRule,
                raidOnly
        );
    }
}
