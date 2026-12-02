package com.ahmetakif.ambientcolony.config;

import com.ahmetakif.ambientcolony.model.SoundCategoryType;
import com.ahmetakif.ambientcolony.registry.BuildingProfileRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.common.ForgeConfigSpec;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

public final class AmbientColonyConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final General GENERAL = new General(BUILDER);
    public static final Categories CATEGORIES = new Categories(BUILDER);
    public static final Realism REALISM = new Realism(BUILDER);
    public static final Debug DEBUG = new Debug(BUILDER);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private AmbientColonyConfig() {
    }

    public static double getCategoryVolume(SoundCategoryType category, @Nullable ResourceLocation soundId) {
        double base = switch (category) {
            case CRAFT -> CATEGORIES.craft.get();
            case SOCIAL -> CATEGORIES.social.get();
            case CIVIC -> CATEGORIES.civic.get();
            case AGRICULTURE -> CATEGORIES.agriculture.get();
            case MILITARY -> CATEGORIES.military.get();
            case EVENTS -> CATEGORIES.event.get();
        };

        if (soundId != null) {
            String path = soundId.getPath();
            if (path.startsWith("gathering/")) {
                base *= CATEGORIES.gathering.get();
            } else if (path.startsWith("civic/") && category != SoundCategoryType.CIVIC) {
                base *= CATEGORIES.civic.get();
            }
        }
        return base;
    }

    public static boolean isBuildingDisabled(@Nullable String buildingRegistryId) {
        if (buildingRegistryId == null || buildingRegistryId.isBlank()) {
            return false;
        }
        String normalizedTarget = BuildingProfileRegistry.normalizeKey(buildingRegistryId);
        for (String entry : REALISM.disabledBuildings.get()) {
            if (entry != null && !entry.isBlank() && normalizedTarget.equals(BuildingProfileRegistry.normalizeKey(entry))) {
                return true;
            }
        }
        return false;
    }

    public static boolean isSoundDisabled(@Nullable ResourceLocation soundId) {
        if (soundId == null) {
            return false;
        }
        String normalizedPath = soundId.getPath().trim().toLowerCase(Locale.ROOT);
        for (String entry : REALISM.disabledSounds.get()) {
            if (entry != null && !entry.isBlank() && normalizedPath.equals(BuildingProfileRegistry.normalizeKey(entry))) {
                return true;
            }
        }
        return false;
    }

    public enum SoundChannel {
        AMBIENT(SoundSource.AMBIENT),
        BLOCKS(SoundSource.BLOCKS),
        NEUTRAL(SoundSource.NEUTRAL),
        PLAYERS(SoundSource.PLAYERS);

        private final SoundSource soundSource;

        SoundChannel(SoundSource soundSource) {
            this.soundSource = soundSource;
        }

        public SoundSource toSoundSource() {
            return soundSource;
        }
    }

    public static final class General {
        public final ForgeConfigSpec.BooleanValue enabled;
        public final ForgeConfigSpec.DoubleValue masterVolume;
        public final ForgeConfigSpec.DoubleValue ambientBedVolume;
        public final ForgeConfigSpec.DoubleValue townAmbienceVolume;
        public final ForgeConfigSpec.DoubleValue cooldownMultiplier;
        public final ForgeConfigSpec.EnumValue<SoundChannel> soundChannel;
        public final ForgeConfigSpec.IntValue maxConcurrentSounds;
        public final ForgeConfigSpec.IntValue maxConcurrentBeds;
        public final ForgeConfigSpec.IntValue scanIntervalTicks;
        public final ForgeConfigSpec.IntValue maxScanRadius;

        private General(ForgeConfigSpec.Builder builder) {
            builder.comment("General audio engine settings").push("general");

            enabled = builder
                    .comment("Enable or disable all AmbientColony sounds.")
                    .define("enabled", true);

            masterVolume = builder
                    .comment("Master volume multiplier applied to all AmbientColony sounds.")
                    .defineInRange("masterVolume", 1.0, 0.0, 2.0);

            ambientBedVolume = builder
                    .comment("Volume multiplier for continuous looping building ambience loops.")
                    .defineInRange("ambientBedVolume", 1.0, 0.0, 2.0);

            townAmbienceVolume = builder
                    .comment("Volume multiplier for the non-positional colony-wide settlement bustle ambience.")
                    .defineInRange("townAmbienceVolume", 1.0, 0.0, 2.0);

            cooldownMultiplier = builder
                    .comment("Global cooldown scalar applied to building foley pacing (<1.0 = livelier, >1.0 = sparser).")
                    .defineInRange("cooldownMultiplier", 1.0, 0.25, 4.0);

            soundChannel = builder
                    .comment("Minecraft sound mixer channel used for AmbientColony playback. BLOCKS avoids muting colony ambience when AmbientSounds lowers the Ambient slider.")
                    .defineEnum("soundChannel", SoundChannel.BLOCKS);

            maxConcurrentSounds = builder
                    .comment("Maximum number of simultaneous AmbientColony sound instances.")
                    .defineInRange("maxConcurrentSounds", 8, 1, 16);

            maxConcurrentBeds = builder
                    .comment("Maximum number of simultaneous continuous building ambient loops (excludes town ambience).")
                    .defineInRange("maxConcurrentBeds", 3, 0, 8);

            scanIntervalTicks = builder
                    .comment("Interval in client ticks between colony acoustic scans.")
                    .defineInRange("scanIntervalTicks", 20, 10, 100);

            maxScanRadius = builder
                    .comment("Maximum horizontal scan radius (in blocks) around the player for colony buildings and citizens.")
                    .defineInRange("maxScanRadius", 48, 16, 96);

            builder.pop();
        }
    }

    public static final class Categories {
        public final ForgeConfigSpec.DoubleValue craft;
        public final ForgeConfigSpec.DoubleValue military;
        public final ForgeConfigSpec.DoubleValue social;
        public final ForgeConfigSpec.DoubleValue agriculture;
        public final ForgeConfigSpec.DoubleValue gathering;
        public final ForgeConfigSpec.DoubleValue civic;
        public final ForgeConfigSpec.DoubleValue event;

        private Categories(ForgeConfigSpec.Builder builder) {
            builder.comment("Per-category volume multipliers").push("categories");

            craft = builder
                    .comment("Volume multiplier for workshops and crafting buildings.")
                    .defineInRange("craft", 1.0, 0.0, 2.0);

            military = builder
                    .comment("Volume multiplier for guard towers, barracks, and combat training.")
                    .defineInRange("military", 1.0, 0.0, 2.0);

            social = builder
                    .comment("Volume multiplier for social buildings (tavern, residence, restaurant).")
                    .defineInRange("social", 1.0, 0.0, 2.0);

            agriculture = builder
                    .comment("Volume multiplier for farming, herding, and forestry buildings.")
                    .defineInRange("agriculture", 1.0, 0.0, 2.0);

            gathering = builder
                    .comment("Volume multiplier for gathering foley (mining, chopping, fishing, harvesting).")
                    .defineInRange("gathering", 1.0, 0.0, 2.0);

            civic = builder
                    .comment("Volume multiplier for civic and scholarly buildings (town hall, library, school, hospital, etc.).")
                    .defineInRange("civic", 1.0, 0.0, 2.0);

            event = builder
                    .comment("Volume multiplier for colony-wide events such as bells and raid horns.")
                    .defineInRange("event", 1.0, 0.0, 2.0);

            builder.pop();
        }
    }

    public static final class Realism {
        public final ForgeConfigSpec.BooleanValue requireActiveCitizen;
        public final ForgeConfigSpec.BooleanValue scaleWithBuildingLevel;
        public final ForgeConfigSpec.BooleanValue enableColonyBells;
        public final ForgeConfigSpec.BooleanValue enableRaidHorn;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> disabledBuildings;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> disabledSounds;

        private Realism(ForgeConfigSpec.Builder builder) {
            builder.comment("Realism, colony state rules, and modpack filters").push("realism");

            requireActiveCitizen = builder
                    .comment("Prevent buildings from emitting work/activity sounds when no citizen is present or working.")
                    .define("requireActiveCitizen", true);

            scaleWithBuildingLevel = builder
                    .comment("Scale sound layer selection and cadence based on building upgrade level.")
                    .define("scaleWithBuildingLevel", true);

            enableColonyBells = builder
                    .comment("Enable town hall colony bells.")
                    .define("enableColonyBells", true);

            enableRaidHorn = builder
                    .comment("Enable guard tower raid horns during colony attacks.")
                    .define("enableRaidHorn", true);

            disabledBuildings = builder
                    .comment("List of MineColonies building profile IDs to mute completely (e.g., [\"tavern\", \"school\"]).")
                    .defineListAllowEmpty("disabledBuildings", List.of(), obj -> obj instanceof String s && !s.isBlank());

            disabledSounds = builder
                    .comment("List of AmbientColony sound paths to mute without a resource pack (e.g., [\"social/lute_strum_distant\", \"event/raid_horn\"]).")
                    .defineListAllowEmpty("disabledSounds", List.of(), obj -> obj instanceof String s && !s.isBlank());

            builder.pop();
        }
    }

    public static final class Debug {
        public final ForgeConfigSpec.BooleanValue showDebugHud;
        public final ForgeConfigSpec.BooleanValue debugLogging;

        private Debug(ForgeConfigSpec.Builder builder) {
            builder.comment("Diagnostics and debug overlay options").push("debug");

            showDebugHud = builder
                    .comment("Show the compact top-left AmbientColony debug HUD overlay.")
                    .define("showDebugHud", false);

            debugLogging = builder
                    .comment("Log verbose acoustic scheduling and playback diagnostics.")
                    .define("debugLogging", false);

            builder.pop();
        }
    }
}
