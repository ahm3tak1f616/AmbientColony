package com.ahmetakif.ambientcolony.config;

import com.ahmetakif.ambientcolony.AmbientColonyMod;
import com.ahmetakif.ambientcolony.model.SoundCategoryType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Client-side configuration specification for AmbientColony ({@code ambientcolony-client.toml}).
 */
public final class AmbientColonyConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final General GENERAL = new General(BUILDER);
    public static final Categories CATEGORIES = new Categories(BUILDER);
    public static final Realism REALISM = new Realism(BUILDER);
    public static final Debug DEBUG = new Debug(BUILDER);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private AmbientColonyConfig() {
    }

    /**
     * Returns the configured volume multiplier for a given acoustic category and optional sound ID.
     */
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

    /**
     * Checks whether a MineColonies building profile ID is muted via {@code disabledBuildings}.
     */
    public static boolean isBuildingDisabled(@Nullable String buildingRegistryId) {
        if (buildingRegistryId == null || buildingRegistryId.isBlank()) {
            return false;
        }
        String normalizedTarget = normalizeBuildingId(buildingRegistryId);
        for (String entry : REALISM.disabledBuildings.get()) {
            if (entry != null && !entry.isBlank() && normalizedTarget.equals(normalizeBuildingId(entry))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks whether a sound event ID is muted via {@code disabledSounds}.
     * Accepts both {@code "event/raid_horn"} and {@code "ambientcolony:event/raid_horn"} case-insensitively.
     */
    public static boolean isSoundDisabled(@Nullable ResourceLocation soundId) {
        if (soundId == null) {
            return false;
        }
        String normalizedPath = soundId.getPath().trim().toLowerCase(Locale.ROOT);
        for (String entry : REALISM.disabledSounds.get()) {
            if (entry != null && !entry.isBlank() && normalizedPath.equals(normalizeSoundPath(entry))) {
                return true;
            }
        }
        return false;
    }

    private static String normalizeBuildingId(String raw) {
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        int colonIdx = trimmed.indexOf(':');
        return colonIdx >= 0 ? trimmed.substring(colonIdx + 1) : trimmed;
    }

    private static String normalizeSoundPath(String raw) {
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        String prefix = AmbientColonyMod.MOD_ID + ":";
        if (trimmed.startsWith(prefix)) {
            return trimmed.substring(prefix.length());
        }
        int colonIdx = trimmed.indexOf(':');
        return colonIdx >= 0 ? trimmed.substring(colonIdx + 1) : trimmed;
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
        public final ModConfigSpec.BooleanValue enabled;
        public final ModConfigSpec.DoubleValue masterVolume;
        public final ModConfigSpec.DoubleValue ambientBedVolume;
        public final ModConfigSpec.DoubleValue townAmbienceVolume;
        public final ModConfigSpec.DoubleValue cooldownMultiplier;
        public final ModConfigSpec.EnumValue<SoundChannel> soundChannel;
        public final ModConfigSpec.IntValue maxConcurrentSounds;
        public final ModConfigSpec.IntValue maxConcurrentBeds;
        public final ModConfigSpec.IntValue scanIntervalTicks;
        public final ModConfigSpec.IntValue maxScanRadius;

        private General(ModConfigSpec.Builder builder) {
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
        public final ModConfigSpec.DoubleValue craft;
        public final ModConfigSpec.DoubleValue military;
        public final ModConfigSpec.DoubleValue social;
        public final ModConfigSpec.DoubleValue agriculture;
        public final ModConfigSpec.DoubleValue gathering;
        public final ModConfigSpec.DoubleValue civic;
        public final ModConfigSpec.DoubleValue event;

        private Categories(ModConfigSpec.Builder builder) {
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
        public final ModConfigSpec.BooleanValue requireActiveCitizen;
        public final ModConfigSpec.BooleanValue scaleWithBuildingLevel;
        public final ModConfigSpec.BooleanValue enableColonyBells;
        public final ModConfigSpec.BooleanValue enableRaidHorn;
        public final ModConfigSpec.ConfigValue<List<? extends String>> disabledBuildings;
        public final ModConfigSpec.ConfigValue<List<? extends String>> disabledSounds;

        private Realism(ModConfigSpec.Builder builder) {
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
                    .defineListAllowEmpty("disabledBuildings", List.of(), () -> "", obj -> obj instanceof String s && !s.isBlank());

            disabledSounds = builder
                    .comment("List of AmbientColony sound paths to mute without a resource pack (e.g., [\"social/lute_strum_distant\", \"event/raid_horn\"]).")
                    .defineListAllowEmpty("disabledSounds", List.of(), () -> "", obj -> obj instanceof String s && !s.isBlank());

            builder.pop();
        }
    }

    public static final class Debug {
        public final ModConfigSpec.BooleanValue showDebugHud;
        public final ModConfigSpec.BooleanValue debugLogging;

        private Debug(ModConfigSpec.Builder builder) {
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
