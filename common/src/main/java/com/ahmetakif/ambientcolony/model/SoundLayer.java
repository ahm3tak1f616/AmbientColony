package com.ahmetakif.ambientcolony.model;

import net.minecraft.resources.ResourceLocation;

import java.util.Objects;

public record SoundLayer(
        ResourceLocation soundId,
        int minLevel,
        int maxLevel,
        PropagationTier propagationTier,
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
    public SoundLayer(
            ResourceLocation soundId,
            int minLevel,
            int maxLevel,
            PropagationTier propagationTier,
            float weight,
            float pitchMin,
            float pitchMax,
            float volumeMultiplier,
            TimeWindow timeWindow,
            WeatherRule weatherRule
    ) {
        this(
                soundId,
                minLevel,
                maxLevel,
                propagationTier,
                weight,
                pitchMin,
                pitchMax,
                volumeMultiplier,
                timeWindow,
                weatherRule,
                MovementRule.ANY,
                false,
                1
        );
    }

    public SoundLayer {
        Objects.requireNonNull(soundId, "soundId must not be null");
        Objects.requireNonNull(propagationTier, "propagationTier must not be null");
        Objects.requireNonNull(timeWindow, "timeWindow must not be null");
        Objects.requireNonNull(weatherRule, "weatherRule must not be null");
        Objects.requireNonNull(movementRule, "movementRule must not be null");

        if (minLevel < 1 || minLevel > 5) {
            throw new IllegalArgumentException("minLevel must be between 1 and 5, got " + minLevel);
        }
        if (maxLevel < 1 || maxLevel > 5 || maxLevel < minLevel) {
            throw new IllegalArgumentException("maxLevel must be between minLevel and 5, got " + maxLevel);
        }
        if (weight <= 0.0f) {
            throw new IllegalArgumentException("weight must be positive, got " + weight);
        }
        if (pitchMin <= 0.0f || pitchMax < pitchMin) {
            throw new IllegalArgumentException("Invalid pitch range [" + pitchMin + ", " + pitchMax + "]");
        }
        if (volumeMultiplier < 0.0f) {
            throw new IllegalArgumentException("volumeMultiplier must be non-negative, got " + volumeMultiplier);
        }
        if (minActiveCitizens < 1) {
            throw new IllegalArgumentException("minActiveCitizens must be >= 1, got " + minActiveCitizens);
        }
    }
}
