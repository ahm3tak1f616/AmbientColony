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
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Objects;

/**
 * Registers individualized {@link BuildingAcousticProfile}s for all 52 functional MineColonies buildings.
 * Workerless logistics blocks ({@code postbox}, {@code stash}) and nature/mob ambience are omitted intentionally.
 */
public final class DefaultBuildingProfiles {
    private DefaultBuildingProfiles() {
    }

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
                        layer(ModSoundIds.CIVIC_PARCHMENT_RUSTLE, 1, PropagationTier.INTIMATE, 1.4f, 0.95f, 1.05f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 0.8f, 0.88f, 1.02f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_QUILL_WRITE, 3, PropagationTier.INTIMATE, 1.1f, 0.96f, 1.08f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_PAGE_TURN, 5, PropagationTier.INTIMATE, 1.0f, 0.94f, 1.04f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        // Tavern max level in MineColonies is 3.
        registry.register(profile(
                ModBuildings.TAVERN_ID, SoundCategoryType.SOCIAL, SoundAnchorMode.BUILDING_CENTER,
                1, false, 120,
                List.of(
                        layer(ModSoundIds.SOCIAL_HEARTH_CRACKLE, 1, PropagationTier.LOCAL, 1.2f, 0.92f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.SOCIAL_MUG_CLINK, 1, PropagationTier.LOCAL, 1.1f, 1.05f, 1.18f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        crowdLayer(ModSoundIds.SOCIAL_TAVERN_MURMUR_SOFT, 1, PropagationTier.LOCAL, 1.3f, 0.92f, 1.02f, 0.65f, TimeWindow.ANY, WeatherRule.ANY, 2),
                        layer(ModSoundIds.CIVIC_WOOD_CREAK, 2, PropagationTier.INTIMATE, 0.7f, 0.85f, 0.98f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        crowdLayer(ModSoundIds.SOCIAL_TAVERN_MURMUR_LIVELY, 3, PropagationTier.LOCAL, 1.5f, 0.98f, 1.08f, 0.80f, TimeWindow.EVENING_AND_NIGHT, WeatherRule.ANY, 3),
                        layer(ModSoundIds.SOCIAL_LUTE_STRUM_DISTANT, 3, PropagationTier.LOCAL, 0.7f, 0.96f, 1.04f, 0.70f, TimeWindow.EVENING_AND_NIGHT, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.HOME_ID, SoundCategoryType.SOCIAL, SoundAnchorMode.BUILDING_CENTER,
                1, false, 240,
                List.of(
                        layer(ModSoundIds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 1.3f, 0.85f, 0.98f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.SOCIAL_POT_SIMMER, 3, PropagationTier.INTIMATE, 0.9f, 0.92f, 1.04f, 0.65f, TimeWindow.EVENING_AND_NIGHT, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_PAGE_TURN, 5, PropagationTier.INTIMATE, 0.8f, 0.94f, 1.05f, 0.70f, TimeWindow.EVENING_AND_NIGHT, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.UNIVERSITY_ID, SoundCategoryType.CIVIC, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 135,
                List.of(
                        layer(ModSoundIds.CIVIC_PAGE_TURN, 1, PropagationTier.INTIMATE, 1.5f, 0.94f, 1.04f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_QUILL_WRITE, 1, PropagationTier.INTIMATE, 1.2f, 0.95f, 1.06f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_PARCHMENT_RUSTLE, 3, PropagationTier.INTIMATE, 1.1f, 0.94f, 1.04f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_GEARS_TICK, 5, PropagationTier.INTIMATE, 0.8f, 0.96f, 1.06f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.LIBRARY_ID, SoundCategoryType.CIVIC, SoundAnchorMode.BUILDING_CENTER,
                1, false, 150,
                List.of(
                        layer(ModSoundIds.CIVIC_PAGE_TURN, 1, PropagationTier.INTIMATE, 1.6f, 0.94f, 1.04f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 0.8f, 0.90f, 1.00f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_QUILL_WRITE, 3, PropagationTier.INTIMATE, 1.1f, 0.96f, 1.05f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_PARCHMENT_RUSTLE, 5, PropagationTier.INTIMATE, 1.0f, 0.95f, 1.04f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.SCHOOL_ID, SoundCategoryType.CIVIC, SoundAnchorMode.BUILDING_CENTER,
                1, false, 135,
                List.of(
                        layer(ModSoundIds.CIVIC_PAGE_TURN, 1, PropagationTier.INTIMATE, 1.2f, 0.98f, 1.08f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_QUILL_WRITE, 1, PropagationTier.INTIMATE, 1.1f, 1.02f, 1.14f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        crowdLayer(ModSoundIds.CIVIC_SCHOOL_MURMUR, 1, PropagationTier.LOCAL, 1.3f, 1.08f, 1.20f, 0.65f, TimeWindow.DAY_ONLY, WeatherRule.ANY, 2),
                        layer(ModSoundIds.CIVIC_WOOD_CREAK, 5, PropagationTier.INTIMATE, 0.8f, 0.92f, 1.02f, 0.65f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.HOSPITAL_ID, SoundCategoryType.CIVIC, SoundAnchorMode.BUILDING_CENTER,
                1, false, 165,
                List.of(
                        layer(ModSoundIds.CIVIC_GLASS_VIAL, 1, PropagationTier.INTIMATE, 1.2f, 1.05f, 1.18f, 0.70f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 0.9f, 0.86f, 0.98f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_MORTAR_PESTLE, 3, PropagationTier.INTIMATE, 1.3f, 0.95f, 1.05f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_PARCHMENT_RUSTLE, 5, PropagationTier.INTIMATE, 0.9f, 0.94f, 1.04f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.GRAVEYARD_ID, SoundCategoryType.CIVIC, SoundAnchorMode.BUILDING_CENTER,
                1, false, 210,
                List.of(
                        layer(ModSoundIds.CIVIC_GRAVE_SHOVEL, 1, PropagationTier.LOCAL, 1.3f, 0.85f, 0.96f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSoundIds.CIVIC_IRON_GATE_CREAK, 3, PropagationTier.LOCAL, 0.9f, 0.78f, 0.88f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_WOOD_CREAK, 5, PropagationTier.INTIMATE, 0.8f, 0.75f, 0.86f, 0.60f, TimeWindow.EVENING_AND_NIGHT, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.MYSTICAL_SITE_ID, SoundCategoryType.CIVIC, SoundAnchorMode.BUILDING_CENTER,
                0, false, 220,
                List.of(
                        layer(ModSoundIds.CRAFT_ENCHANT_HUM, 1, PropagationTier.INTIMATE, 1.2f, 0.92f, 1.02f, 0.50f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_MYSTICAL_CHIME, 3, PropagationTier.LOCAL, 0.9f, 0.96f, 1.08f, 0.55f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_MYSTICAL_CHIME, 5, PropagationTier.LOCAL, 0.7f, 0.90f, 1.00f, 0.60f, TimeWindow.EVENING_AND_NIGHT, WeatherRule.ANY)
                )
        ));
    }

    private static void registerLogisticsProfiles(BuildingProfileRegistry registry) {
        registry.register(profile(
                ModBuildings.BUILDER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 100,
                List.of(
                        stationaryLayer(ModSoundIds.CRAFT_WOOD_HAMMER, 1, PropagationTier.LOCAL, 1.5f, 0.92f, 1.06f, 0.90f, TimeWindow.ANY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSoundIds.CRAFT_HAND_SAW, 1, PropagationTier.LOCAL, 1.1f, 0.95f, 1.06f, 0.85f, TimeWindow.ANY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSoundIds.CRAFT_CHISEL_STONE, 3, PropagationTier.LOCAL, 1.1f, 0.94f, 1.08f, 0.85f, TimeWindow.ANY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSoundIds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.9f, 0.90f, 1.00f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.WAREHOUSE_ID, SoundCategoryType.CRAFT, SoundAnchorMode.BUILDING_CENTER,
                1, false, 150,
                List.of(
                        layer(ModSoundIds.GATHERING_CRATE_DRAG, 1, PropagationTier.LOCAL, 1.4f, 0.88f, 1.00f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 1.0f, 0.90f, 1.02f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_PARCHMENT_RUSTLE, 3, PropagationTier.INTIMATE, 0.8f, 0.95f, 1.05f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_WINCH_CHAIN, 5, PropagationTier.LOCAL, 0.8f, 0.90f, 1.02f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.DELIVERYMAN_ID, SoundCategoryType.CRAFT, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 135,
                List.of(
                        movingLayer(ModSoundIds.GATHERING_CRATE_DRAG, 1, PropagationTier.LOCAL, 1.3f, 0.95f, 1.08f, 0.75f),
                        movingLayer(ModSoundIds.MILITARY_LEATHER_ARMOR, 3, PropagationTier.INTIMATE, 1.2f, 0.98f, 1.08f, 0.80f),
                        movingLayer(ModSoundIds.CIVIC_PARCHMENT_RUSTLE, 5, PropagationTier.INTIMATE, 0.8f, 0.96f, 1.05f, 0.75f)
                )
        ));
    }

    private static void registerHeavyCraftProfiles(BuildingProfileRegistry registry) {
        registry.register(profile(
                ModBuildings.BLACKSMITH_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 105,
                List.of(
                        layer(ModSoundIds.CRAFT_ANVIL_HIT_LIGHT, 1, PropagationTier.CARRYING, 1.5f, 0.94f, 1.08f, 0.95f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_BELLOWS_PUFF, 1, PropagationTier.LOCAL, 0.9f, 0.88f, 0.98f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_METAL_QUENCH, 3, PropagationTier.LOCAL, 1.0f, 1.02f, 1.15f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_GRINDSTONE, 3, PropagationTier.LOCAL, 1.1f, 0.94f, 1.05f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_ANVIL_HIT_HEAVY, 5, PropagationTier.CARRYING, 1.2f, 0.85f, 0.96f, 1.00f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.SMELTERY_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 120,
                List.of(
                        layer(ModSoundIds.CRAFT_FURNACE_ROAR, 1, PropagationTier.LOCAL, 1.4f, 0.88f, 1.00f, 0.90f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_BELLOWS_PUFF, 1, PropagationTier.LOCAL, 1.1f, 0.86f, 0.98f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_METAL_QUENCH, 3, PropagationTier.LOCAL, 1.0f, 0.96f, 1.08f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_BUCKET_METAL, 3, PropagationTier.LOCAL, 0.8f, 0.92f, 1.04f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_ANVIL_HIT_HEAVY, 5, PropagationTier.CARRYING, 0.9f, 0.88f, 0.98f, 0.90f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.SAWMILL_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 115,
                List.of(
                        layer(ModSoundIds.CRAFT_HAND_SAW, 1, PropagationTier.LOCAL, 1.5f, 0.94f, 1.06f, 0.90f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_WOOD_HAMMER, 1, PropagationTier.LOCAL, 1.0f, 0.92f, 1.04f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_GRINDSTONE, 3, PropagationTier.LOCAL, 0.9f, 0.95f, 1.05f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_LARGE_SAW, 5, PropagationTier.CARRYING, 1.3f, 0.85f, 0.96f, 0.95f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.STONE_MASON_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 120,
                List.of(
                        layer(ModSoundIds.CRAFT_CHISEL_STONE, 1, PropagationTier.LOCAL, 1.6f, 0.94f, 1.08f, 0.90f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_WOOD_HAMMER, 1, PropagationTier.LOCAL, 0.9f, 0.88f, 1.00f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_GRINDSTONE, 3, PropagationTier.LOCAL, 1.1f, 0.92f, 1.04f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_CRUSHER_POUND, 5, PropagationTier.CARRYING, 1.0f, 0.86f, 0.96f, 0.90f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.STONE_SMELTERY_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 130,
                List.of(
                        layer(ModSoundIds.CRAFT_FURNACE_ROAR, 1, PropagationTier.LOCAL, 1.4f, 0.90f, 1.02f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_CHISEL_STONE, 1, PropagationTier.LOCAL, 1.0f, 0.94f, 1.06f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_BELLOWS_PUFF, 3, PropagationTier.LOCAL, 1.0f, 0.90f, 1.00f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.9f, 0.88f, 0.98f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.CRUSHER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 115,
                List.of(
                        layer(ModSoundIds.CRAFT_CHISEL_STONE, 1, PropagationTier.LOCAL, 1.2f, 0.88f, 1.00f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_CRUSHER_POUND, 3, PropagationTier.CARRYING, 1.5f, 0.84f, 0.96f, 0.95f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_SIFTER_SHAKE, 5, PropagationTier.LOCAL, 1.0f, 0.92f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.SIFTER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 120,
                List.of(
                        layer(ModSoundIds.CRAFT_SIFTER_SHAKE, 1, PropagationTier.LOCAL, 1.6f, 0.94f, 1.08f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_CRATE_DRAG, 3, PropagationTier.LOCAL, 1.0f, 0.92f, 1.04f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_WOOD_HAMMER, 5, PropagationTier.LOCAL, 0.8f, 0.94f, 1.04f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.MECHANIC_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 120,
                List.of(
                        layer(ModSoundIds.CRAFT_GEARS_TICK, 1, PropagationTier.INTIMATE, 1.4f, 0.96f, 1.08f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_WOOD_HAMMER, 1, PropagationTier.LOCAL, 1.1f, 0.94f, 1.05f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_HAND_SAW, 3, PropagationTier.LOCAL, 1.0f, 0.95f, 1.06f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_ANVIL_HIT_LIGHT, 5, PropagationTier.CARRYING, 0.9f, 1.00f, 1.12f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.GLASSBLOWER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 130,
                List.of(
                        layer(ModSoundIds.CRAFT_FURNACE_ROAR, 1, PropagationTier.LOCAL, 1.3f, 0.94f, 1.06f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_GLASS_VIAL, 1, PropagationTier.INTIMATE, 1.3f, 1.00f, 1.14f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_BELLOWS_PUFF, 3, PropagationTier.LOCAL, 1.0f, 0.96f, 1.08f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_METAL_QUENCH, 5, PropagationTier.LOCAL, 0.9f, 1.02f, 1.12f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.CONCRETE_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 130,
                List.of(
                        layer(ModSoundIds.GATHERING_BUCKET_METAL, 1, PropagationTier.LOCAL, 1.3f, 0.92f, 1.04f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_SIFTER_SHAKE, 1, PropagationTier.LOCAL, 1.1f, 0.90f, 1.02f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_DYE_STIR, 3, PropagationTier.INTIMATE, 1.0f, 0.92f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_CRUSHER_POUND, 5, PropagationTier.CARRYING, 0.9f, 0.86f, 0.96f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));
    }

    private static void registerFineCraftAndMagicProfiles(BuildingProfileRegistry registry) {
        registry.register(profile(
                ModBuildings.FLETCHER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 130,
                List.of(
                        layer(ModSoundIds.CRAFT_HAND_SAW, 1, PropagationTier.LOCAL, 1.3f, 1.00f, 1.12f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.MILITARY_LEATHER_ARMOR, 1, PropagationTier.INTIMATE, 1.1f, 0.96f, 1.06f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_SHEARS_SNIP, 3, PropagationTier.INTIMATE, 1.0f, 1.02f, 1.14f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.MILITARY_BOW_RELEASE, 5, PropagationTier.CARRYING, 0.9f, 0.96f, 1.08f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.DYER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 135,
                List.of(
                        layer(ModSoundIds.CRAFT_DYE_STIR, 1, PropagationTier.INTIMATE, 1.5f, 0.95f, 1.08f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_WATERING_CAN, 1, PropagationTier.INTIMATE, 1.0f, 0.94f, 1.04f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_POTION_BUBBLE, 3, PropagationTier.INTIMATE, 1.1f, 0.96f, 1.06f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_FURNACE_ROAR, 5, PropagationTier.LOCAL, 0.8f, 0.94f, 1.04f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.ALCHEMIST_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 130,
                List.of(
                        layer(ModSoundIds.CIVIC_GLASS_VIAL, 1, PropagationTier.INTIMATE, 1.3f, 0.98f, 1.10f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_POTION_BUBBLE, 1, PropagationTier.INTIMATE, 1.3f, 0.94f, 1.06f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_MORTAR_PESTLE, 3, PropagationTier.INTIMATE, 1.1f, 0.96f, 1.08f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_DYE_STIR, 5, PropagationTier.INTIMATE, 0.9f, 0.95f, 1.06f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.ENCHANTER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 145,
                List.of(
                        layer(ModSoundIds.CIVIC_PAGE_TURN, 1, PropagationTier.INTIMATE, 1.3f, 0.94f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_ENCHANT_HUM, 1, PropagationTier.INTIMATE, 1.2f, 0.96f, 1.06f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_QUILL_WRITE, 3, PropagationTier.INTIMATE, 1.0f, 0.96f, 1.06f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_MYSTICAL_CHIME, 5, PropagationTier.LOCAL, 1.0f, 0.98f, 1.10f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));
    }

    private static void registerGatheringProfiles(BuildingProfileRegistry registry) {
        registry.register(profile(
                ModBuildings.MINER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 115,
                List.of(
                        stationaryLayer(ModSoundIds.GATHERING_PICKAXE_ECHO, 1, PropagationTier.CARRYING, 1.6f, 0.88f, 1.02f, 0.95f, TimeWindow.ANY, WeatherRule.ANY),
                        stationaryLayer(ModSoundIds.GATHERING_WINCH_CHAIN, 1, PropagationTier.LOCAL, 0.9f, 0.88f, 1.00f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        stationaryLayer(ModSoundIds.GATHERING_MINECART_CREAK, 3, PropagationTier.LOCAL, 1.1f, 0.86f, 0.98f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        stationaryLayer(ModSoundIds.CRAFT_CRUSHER_POUND, 5, PropagationTier.CARRYING, 0.9f, 0.84f, 0.94f, 0.90f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        // Quarries have max level 1 in MineColonies.
        registry.register(profile(
                ModBuildings.SIMPLE_QUARRY_ID, SoundCategoryType.CRAFT, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 120,
                List.of(
                        stationaryLayer(ModSoundIds.GATHERING_PICKAXE_ECHO, 1, PropagationTier.CARRYING, 1.5f, 0.88f, 1.00f, 0.95f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSoundIds.CRAFT_CHISEL_STONE, 1, PropagationTier.LOCAL, 1.1f, 0.92f, 1.04f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSoundIds.GATHERING_CRATE_DRAG, 1, PropagationTier.LOCAL, 0.8f, 0.88f, 0.98f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN)
                )
        ));

        registry.register(profile(
                ModBuildings.MEDIUM_QUARRY_ID, SoundCategoryType.CRAFT, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 115,
                List.of(
                        stationaryLayer(ModSoundIds.GATHERING_PICKAXE_ECHO, 1, PropagationTier.CARRYING, 1.4f, 0.86f, 0.98f, 0.95f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSoundIds.GATHERING_WINCH_CHAIN, 1, PropagationTier.LOCAL, 1.1f, 0.88f, 1.00f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSoundIds.GATHERING_MINECART_CREAK, 1, PropagationTier.LOCAL, 1.0f, 0.86f, 0.96f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSoundIds.CRAFT_CRUSHER_POUND, 1, PropagationTier.CARRYING, 0.9f, 0.84f, 0.94f, 0.90f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN)
                )
        ));

        registry.register(profile(
                ModBuildings.NETHERWORKER_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 135,
                List.of(
                        layer(ModSoundIds.GATHERING_PICKAXE_ECHO, 1, PropagationTier.CARRYING, 1.3f, 0.84f, 0.96f, 0.90f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_FURNACE_ROAR, 1, PropagationTier.LOCAL, 1.0f, 0.86f, 0.96f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_CRATE_DRAG, 3, PropagationTier.LOCAL, 1.0f, 0.90f, 1.00f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_WINCH_CHAIN, 5, PropagationTier.LOCAL, 0.9f, 0.85f, 0.96f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.LUMBERJACK_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 115,
                List.of(
                        stationaryLayer(ModSoundIds.GATHERING_AXE_CHOP, 1, PropagationTier.CARRYING, 1.6f, 0.88f, 1.02f, 0.95f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSoundIds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 0.9f, 0.84f, 0.96f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSoundIds.CRAFT_HAND_SAW, 3, PropagationTier.LOCAL, 1.1f, 0.92f, 1.04f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSoundIds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.8f, 0.88f, 0.98f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN)
                )
        ));

        registry.register(profile(
                ModBuildings.FISHERMAN_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 150,
                List.of(
                        stationaryLayer(ModSoundIds.GATHERING_FISHING_CAST, 1, PropagationTier.LOCAL, 1.5f, 0.94f, 1.06f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        stationaryLayer(ModSoundIds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 0.9f, 0.88f, 0.98f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        stationaryLayer(ModSoundIds.GATHERING_BUCKET_METAL, 3, PropagationTier.LOCAL, 1.0f, 0.96f, 1.06f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        stationaryLayer(ModSoundIds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.8f, 0.92f, 1.02f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.PLANTATION_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 135,
                List.of(
                        stationaryLayer(ModSoundIds.GATHERING_HOE_TILL, 1, PropagationTier.LOCAL, 1.3f, 0.94f, 1.06f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSoundIds.GATHERING_SCYTHE_CUT, 1, PropagationTier.LOCAL, 1.2f, 0.96f, 1.08f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.CLEAR_ONLY),
                        stationaryLayer(ModSoundIds.GATHERING_WATERING_CAN, 3, PropagationTier.INTIMATE, 1.0f, 0.96f, 1.08f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.CLEAR_ONLY),
                        stationaryLayer(ModSoundIds.GATHERING_SHEARS_SNIP, 5, PropagationTier.INTIMATE, 0.9f, 1.00f, 1.12f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN)
                )
        ));

        registry.register(profile(
                ModBuildings.FLORIST_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 150,
                List.of(
                        layer(ModSoundIds.GATHERING_SHEARS_SNIP, 1, PropagationTier.INTIMATE, 1.4f, 1.02f, 1.14f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_WATERING_CAN, 1, PropagationTier.INTIMATE, 1.2f, 0.98f, 1.08f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.CLEAR_ONLY),
                        layer(ModSoundIds.CIVIC_MORTAR_PESTLE, 3, PropagationTier.INTIMATE, 0.9f, 0.96f, 1.06f, 0.70f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.8f, 0.95f, 1.04f, 0.70f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.COMPOSTER_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 145,
                List.of(
                        layer(ModSoundIds.CIVIC_GRAVE_SHOVEL, 1, PropagationTier.LOCAL, 1.4f, 0.90f, 1.02f, 0.80f, TimeWindow.ANY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSoundIds.GATHERING_HOE_TILL, 1, PropagationTier.LOCAL, 1.0f, 0.92f, 1.04f, 0.75f, TimeWindow.ANY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSoundIds.GATHERING_BUCKET_METAL, 3, PropagationTier.LOCAL, 0.9f, 0.92f, 1.02f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_SIFTER_SHAKE, 5, PropagationTier.LOCAL, 0.9f, 0.90f, 1.00f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));
    }

    private static void registerAgricultureAndFoodProfiles(BuildingProfileRegistry registry) {
        registry.register(profile(
                ModBuildings.FARMER_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 130,
                List.of(
                        stationaryLayer(ModSoundIds.GATHERING_HOE_TILL, 1, PropagationTier.LOCAL, 1.4f, 0.94f, 1.06f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        stationaryLayer(ModSoundIds.GATHERING_SCYTHE_CUT, 1, PropagationTier.LOCAL, 1.3f, 0.95f, 1.06f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.CLEAR_ONLY),
                        stationaryLayer(ModSoundIds.GATHERING_GRAIN_SCATTER, 3, PropagationTier.INTIMATE, 1.0f, 0.96f, 1.08f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.CLEAR_ONLY),
                        stationaryLayer(ModSoundIds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.9f, 0.92f, 1.02f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN)
                )
        ));

        registry.register(profile(
                ModBuildings.BAKERY_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 120,
                List.of(
                        layer(ModSoundIds.SOCIAL_HEARTH_CRACKLE, 1, PropagationTier.LOCAL, 1.3f, 0.94f, 1.04f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_SIFTER_SHAKE, 1, PropagationTier.LOCAL, 1.1f, 1.02f, 1.12f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.SOCIAL_DISHES_CLATTER, 3, PropagationTier.INTIMATE, 1.1f, 0.96f, 1.08f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CRAFT_FURNACE_ROAR, 5, PropagationTier.LOCAL, 0.9f, 0.92f, 1.02f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.COOK_ID, SoundCategoryType.SOCIAL, SoundAnchorMode.BUILDING_CENTER,
                1, false, 120,
                List.of(
                        layer(ModSoundIds.SOCIAL_DISHES_CLATTER, 1, PropagationTier.INTIMATE, 1.4f, 0.96f, 1.08f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.SOCIAL_HEARTH_CRACKLE, 1, PropagationTier.LOCAL, 1.1f, 0.94f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        crowdLayer(ModSoundIds.SOCIAL_TAVERN_MURMUR_SOFT, 3, PropagationTier.LOCAL, 1.2f, 0.94f, 1.04f, 0.65f, TimeWindow.ANY, WeatherRule.ANY, 2),
                        layer(ModSoundIds.SOCIAL_MUG_CLINK, 5, PropagationTier.LOCAL, 1.0f, 1.00f, 1.12f, 0.75f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.KITCHEN_ID, SoundCategoryType.CRAFT, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 115,
                List.of(
                        layer(ModSoundIds.SOCIAL_KITCHEN_CHOP, 1, PropagationTier.INTIMATE, 1.5f, 1.02f, 1.14f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.SOCIAL_POT_SIMMER, 1, PropagationTier.INTIMATE, 1.2f, 0.94f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.SOCIAL_DISHES_CLATTER, 3, PropagationTier.INTIMATE, 1.1f, 0.98f, 1.10f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.SOCIAL_HEARTH_CRACKLE, 1, PropagationTier.LOCAL, 0.9f, 0.94f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.COWBOY_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 145,
                List.of(
                        layer(ModSoundIds.GATHERING_BUCKET_METAL, 1, PropagationTier.LOCAL, 1.4f, 0.94f, 1.06f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 1.0f, 0.88f, 0.98f, 0.70f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_GRAIN_SCATTER, 3, PropagationTier.INTIMATE, 1.1f, 0.95f, 1.05f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.9f, 0.90f, 1.00f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.SHEPHERD_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 145,
                List.of(
                        layer(ModSoundIds.GATHERING_SHEARS_SNIP, 1, PropagationTier.INTIMATE, 1.5f, 0.98f, 1.10f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 0.9f, 0.88f, 0.98f, 0.70f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_GRAIN_SCATTER, 3, PropagationTier.INTIMATE, 1.0f, 0.96f, 1.06f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.8f, 0.92f, 1.02f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.SWINE_HERDER_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 145,
                List.of(
                        layer(ModSoundIds.GATHERING_BUCKET_METAL, 1, PropagationTier.LOCAL, 1.3f, 0.92f, 1.02f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_GRAIN_SCATTER, 1, PropagationTier.INTIMATE, 1.2f, 0.94f, 1.04f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_GRAVE_SHOVEL, 3, PropagationTier.LOCAL, 0.9f, 0.90f, 1.00f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSoundIds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.8f, 0.90f, 1.00f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.CHICKENHERDER_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 145,
                List.of(
                        layer(ModSoundIds.GATHERING_GRAIN_SCATTER, 1, PropagationTier.INTIMATE, 1.5f, 1.00f, 1.12f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 1.0f, 0.92f, 1.02f, 0.70f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_WATERING_CAN, 3, PropagationTier.INTIMATE, 1.0f, 0.96f, 1.08f, 0.70f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_CRATE_DRAG, 5, PropagationTier.LOCAL, 0.8f, 0.94f, 1.04f, 0.70f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.RABBIT_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 160,
                List.of(
                        layer(ModSoundIds.GATHERING_GRAIN_SCATTER, 1, PropagationTier.INTIMATE, 1.4f, 1.02f, 1.12f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 1.0f, 0.94f, 1.04f, 0.65f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_WATERING_CAN, 3, PropagationTier.INTIMATE, 0.9f, 0.98f, 1.08f, 0.70f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_SHEARS_SNIP, 5, PropagationTier.INTIMATE, 0.8f, 1.00f, 1.10f, 0.70f, TimeWindow.DAY_ONLY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.BEEKEEPER_ID, SoundCategoryType.AGRICULTURE, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 150,
                List.of(
                        layer(ModSoundIds.GATHERING_BEEHIVE_SMOKER, 1, PropagationTier.INTIMATE, 1.5f, 0.95f, 1.06f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.CLEAR_ONLY),
                        layer(ModSoundIds.CIVIC_WOOD_CREAK, 1, PropagationTier.INTIMATE, 0.9f, 0.92f, 1.02f, 0.65f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSoundIds.CIVIC_GLASS_VIAL, 3, PropagationTier.INTIMATE, 1.1f, 0.98f, 1.08f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_SHEARS_SNIP, 5, PropagationTier.INTIMATE, 0.9f, 1.00f, 1.10f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.CLEAR_ONLY)
                )
        ));
    }

    private static void registerMilitaryProfiles(BuildingProfileRegistry registry) {
        registry.register(profile(
                ModBuildings.GUARD_TOWER_ID, SoundCategoryType.MILITARY, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 160,
                List.of(
                        layer(ModSoundIds.MILITARY_LEATHER_ARMOR, 1, PropagationTier.INTIMATE, 1.3f, 0.94f, 1.05f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        raidLayer(ModSoundIds.MILITARY_BOW_RELEASE, 1.1f, 0.94f),
                        raidLayer(ModSoundIds.MILITARY_SWORD_STEEL_CLASH, 1.1f, 0.95f),
                        layer(ModSoundIds.MILITARY_CHAINMAIL_CLINK, 1, PropagationTier.LOCAL, 1.2f, 0.94f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.MILITARY_PLATE_ARMOR, 5, PropagationTier.LOCAL, 1.1f, 0.90f, 1.00f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.BARRACKS_ID, SoundCategoryType.MILITARY, SoundAnchorMode.BUILDING_CENTER,
                1, false, 145,
                List.of(
                        layer(ModSoundIds.MILITARY_LEATHER_ARMOR, 1, PropagationTier.INTIMATE, 1.2f, 0.92f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        raidLayer(ModSoundIds.MILITARY_SWORD_STEEL_CLASH, 1.0f, 0.94f),
                        layer(ModSoundIds.MILITARY_CHAINMAIL_CLINK, 1, PropagationTier.LOCAL, 1.3f, 0.92f, 1.04f, 0.85f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.MILITARY_PLATE_ARMOR, 5, PropagationTier.LOCAL, 1.2f, 0.88f, 0.98f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.BARRACKS_TOWER_ID, SoundCategoryType.MILITARY, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 150,
                List.of(
                        layer(ModSoundIds.MILITARY_LEATHER_ARMOR, 1, PropagationTier.INTIMATE, 1.2f, 0.94f, 1.06f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        raidLayer(ModSoundIds.MILITARY_BOW_RELEASE, 1.1f, 0.94f),
                        raidLayer(ModSoundIds.MILITARY_SWORD_STEEL_CLASH, 1.1f, 0.95f),
                        layer(ModSoundIds.MILITARY_CHAINMAIL_CLINK, 1, PropagationTier.LOCAL, 1.2f, 0.94f, 1.05f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.MILITARY_PLATE_ARMOR, 5, PropagationTier.LOCAL, 1.1f, 0.90f, 1.00f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.ARCHERY_ID, SoundCategoryType.MILITARY, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 105,
                List.of(
                        layer(ModSoundIds.MILITARY_BOW_RELEASE, 1, PropagationTier.CARRYING, 1.6f, 0.94f, 1.08f, 0.90f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSoundIds.MILITARY_LEATHER_ARMOR, 3, PropagationTier.INTIMATE, 1.0f, 0.95f, 1.05f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.MILITARY_CHAINMAIL_CLINK, 5, PropagationTier.LOCAL, 0.9f, 0.94f, 1.04f, 0.80f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN)
                )
        ));

        registry.register(profile(
                ModBuildings.COMBAT_ACADEMY_ID, SoundCategoryType.MILITARY, SoundAnchorMode.ACTIVE_CITIZEN,
                1, true, 100,
                List.of(
                        layer(ModSoundIds.MILITARY_SWORD_WOOD_CLASH, 1, PropagationTier.LOCAL, 1.5f, 0.95f, 1.08f, 0.85f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSoundIds.MILITARY_LEATHER_ARMOR, 1, PropagationTier.INTIMATE, 0.9f, 0.94f, 1.05f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.MILITARY_SWORD_STEEL_CLASH, 3, PropagationTier.CARRYING, 1.4f, 0.96f, 1.10f, 0.90f, TimeWindow.DAY_ONLY, WeatherRule.REDUCED_IN_RAIN),
                        layer(ModSoundIds.MILITARY_PLATE_ARMOR, 5, PropagationTier.LOCAL, 1.0f, 0.90f, 1.02f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.GATE_HOUSE_ID, SoundCategoryType.MILITARY, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 150,
                List.of(
                        layer(ModSoundIds.MILITARY_LEATHER_ARMOR, 1, PropagationTier.INTIMATE, 1.2f, 0.94f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.CIVIC_IRON_GATE_CREAK, 1, PropagationTier.LOCAL, 0.9f, 0.86f, 0.96f, 0.75f, TimeWindow.ANY, WeatherRule.ANY),
                        raidLayer(ModSoundIds.MILITARY_BOW_RELEASE, 1.0f, 0.94f),
                        raidLayer(ModSoundIds.MILITARY_SWORD_STEEL_CLASH, 1.0f, 0.95f),
                        layer(ModSoundIds.MILITARY_CHAINMAIL_CLINK, 3, PropagationTier.LOCAL, 1.2f, 0.92f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.MILITARY_PLATE_ARMOR, 5, PropagationTier.LOCAL, 1.0f, 0.90f, 1.00f, 0.85f, TimeWindow.ANY, WeatherRule.ANY)
                )
        ));

        registry.register(profile(
                ModBuildings.STABLE_ID, SoundCategoryType.MILITARY, SoundAnchorMode.WORKSITE_CITIZEN,
                1, true, 140,
                List.of(
                        layer(ModSoundIds.MILITARY_LEATHER_ARMOR, 1, PropagationTier.INTIMATE, 1.3f, 0.92f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_BUCKET_METAL, 1, PropagationTier.LOCAL, 1.1f, 0.94f, 1.04f, 0.80f, TimeWindow.ANY, WeatherRule.ANY),
                        layer(ModSoundIds.GATHERING_GRAIN_SCATTER, 3, PropagationTier.INTIMATE, 1.0f, 0.94f, 1.04f, 0.75f, TimeWindow.DAY_ONLY, WeatherRule.ANY),
                        layer(ModSoundIds.MILITARY_CHAINMAIL_CLINK, 5, PropagationTier.LOCAL, 0.9f, 0.92f, 1.02f, 0.80f, TimeWindow.ANY, WeatherRule.ANY)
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
            ResourceLocation soundId,
            int minLevel,
            PropagationTier tier,
            float weight,
            float pitchMin,
            float pitchMax,
            float volumeMultiplier,
            TimeWindow timeWindow,
            WeatherRule weatherRule
    ) {
        return createLayer(soundId, minLevel, tier, weight, pitchMin, pitchMax, volumeMultiplier, timeWindow, weatherRule, MovementRule.ANY, false, 1);
    }

    private static SoundLayer crowdLayer(
            ResourceLocation soundId,
            int minLevel,
            PropagationTier tier,
            float weight,
            float pitchMin,
            float pitchMax,
            float volumeMultiplier,
            TimeWindow timeWindow,
            WeatherRule weatherRule,
            int minActiveCitizens
    ) {
        return createLayer(soundId, minLevel, tier, weight, pitchMin, pitchMax, volumeMultiplier, timeWindow, weatherRule, MovementRule.ANY, false, minActiveCitizens);
    }

    private static SoundLayer stationaryLayer(
            ResourceLocation soundId,
            int minLevel,
            PropagationTier tier,
            float weight,
            float pitchMin,
            float pitchMax,
            float volumeMultiplier,
            TimeWindow timeWindow,
            WeatherRule weatherRule
    ) {
        return createLayer(soundId, minLevel, tier, weight, pitchMin, pitchMax, volumeMultiplier, timeWindow, weatherRule, MovementRule.STATIONARY_ONLY, false, 1);
    }

    private static SoundLayer movingLayer(
            ResourceLocation soundId,
            int minLevel,
            PropagationTier tier,
            float weight,
            float pitchMin,
            float pitchMax,
            float volumeMultiplier
    ) {
        return createLayer(soundId, minLevel, tier, weight, pitchMin, pitchMax, volumeMultiplier, TimeWindow.ANY, WeatherRule.ANY, MovementRule.MOVING_ONLY, false, 1);
    }

    private static SoundLayer raidLayer(
            ResourceLocation soundId,
            float weight,
            float pitchMin
    ) {
        return createLayer(soundId, 1, PropagationTier.CARRYING, weight, pitchMin, 1.08f, 0.90f, TimeWindow.ANY, WeatherRule.ANY, MovementRule.ANY, true, 1);
    }

    private static SoundLayer createLayer(
            ResourceLocation soundId,
            int minLevel,
            PropagationTier tier,
            float weight,
            float pitchMin,
            float pitchMax,
            float volumeMultiplier,
            TimeWindow timeWindow,
            WeatherRule weatherRule,
            MovementRule movementRule,
            boolean raidOnly,
            int minActiveCitizens
    ) {
        return new SoundLayer(
                soundId,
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
                raidOnly,
                minActiveCitizens
        );
    }
}
