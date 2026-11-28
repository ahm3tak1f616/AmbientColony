package com.ahmetakif.ambientcolony.model;

import java.util.List;
import java.util.Objects;

/**
 * Acoustic configuration describing how a MineColonies building type emits ambient and foley sounds.
 */
public record BuildingAcousticProfile(
        String buildingRegistryId,
        SoundCategoryType category,
        SoundAnchorMode anchorMode,
        int minOccupancy,
        boolean requireWorkingStatus,
        int baseCooldownTicks,
        List<SoundLayer> layers
) {
    public BuildingAcousticProfile {
        Objects.requireNonNull(buildingRegistryId, "buildingRegistryId must not be null");
        if (buildingRegistryId.isBlank()) {
            throw new IllegalArgumentException("buildingRegistryId must not be blank");
        }
        Objects.requireNonNull(category, "category must not be null");
        Objects.requireNonNull(anchorMode, "anchorMode must not be null");
        if (minOccupancy < 0) {
            throw new IllegalArgumentException("minOccupancy must be non-negative, got " + minOccupancy);
        }
        if (baseCooldownTicks <= 0) {
            throw new IllegalArgumentException("baseCooldownTicks must be positive, got " + baseCooldownTicks);
        }
        Objects.requireNonNull(layers, "layers must not be null");
        layers = List.copyOf(layers);
    }
}
