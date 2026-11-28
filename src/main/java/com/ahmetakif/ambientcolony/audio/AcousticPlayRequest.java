package com.ahmetakif.ambientcolony.audio;

import com.ahmetakif.ambientcolony.model.SoundCategoryType;
import com.ahmetakif.ambientcolony.model.SoundLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Immutable playback request emitted by {@link AudioDirector} to the {@link SoundPlaybackBridge}.
 */
public record AcousticPlayRequest(
        BlockPos buildingId,
        String profileId,
        SoundLayer layer,
        SoundCategoryType category,
        Vec3 position,
        @Nullable Integer anchorEntityId,
        float computedVolume,
        float computedPitch,
        int attenuationDistance,
        boolean isColonyEvent
) {
    public AcousticPlayRequest {
        Objects.requireNonNull(buildingId, "buildingId must not be null");
        Objects.requireNonNull(profileId, "profileId must not be null");
        Objects.requireNonNull(layer, "layer must not be null");
        Objects.requireNonNull(category, "category must not be null");
        Objects.requireNonNull(position, "position must not be null");
        if (computedVolume < 0.0f) {
            throw new IllegalArgumentException("computedVolume must be non-negative, got " + computedVolume);
        }
        if (computedPitch <= 0.0f) {
            throw new IllegalArgumentException("computedPitch must be positive, got " + computedPitch);
        }
        if (attenuationDistance <= 0) {
            throw new IllegalArgumentException("attenuationDistance must be positive, got " + attenuationDistance);
        }
    }
}
