package com.ahmetakif.ambientcolony.tracker;

import com.ahmetakif.ambientcolony.model.BuildingAcousticProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Snapshot of an eligible MineColonies building discovered during a client acoustic scan.
 */
public record TrackedBuildingCandidate(
        BlockPos buildingId,
        BuildingAcousticProfile profile,
        int buildingLevel,
        int activeCitizenCount,
        Vec3 anchorPos,
        double distanceSqToPlayer,
        @Nullable Integer anchorEntityId,
        boolean anchorCitizenMoving
) {
    public TrackedBuildingCandidate(
            BlockPos buildingId,
            BuildingAcousticProfile profile,
            int buildingLevel,
            int activeCitizenCount,
            Vec3 anchorPos,
            double distanceSqToPlayer,
            @Nullable Integer anchorEntityId
    ) {
        this(
                buildingId,
                profile,
                buildingLevel,
                activeCitizenCount,
                anchorPos,
                distanceSqToPlayer,
                anchorEntityId,
                false
        );
    }

    public TrackedBuildingCandidate {
        Objects.requireNonNull(buildingId, "buildingId must not be null");
        Objects.requireNonNull(profile, "profile must not be null");
        Objects.requireNonNull(anchorPos, "anchorPos must not be null");
        if (buildingLevel < 1) {
            throw new IllegalArgumentException("buildingLevel must be >= 1, got " + buildingLevel);
        }
        if (activeCitizenCount < 0) {
            throw new IllegalArgumentException("activeCitizenCount must be non-negative, got " + activeCitizenCount);
        }
        if (distanceSqToPlayer < 0.0) {
            throw new IllegalArgumentException("distanceSqToPlayer must be non-negative, got " + distanceSqToPlayer);
        }
    }
}
