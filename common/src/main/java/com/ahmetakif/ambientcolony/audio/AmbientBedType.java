package com.ahmetakif.ambientcolony.audio;

import com.ahmetakif.ambientcolony.registry.ModSoundIds;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public enum AmbientBedType {
    TAVERN_CHATTER(ModSoundIds.BED_TAVERN_CHATTER_BED, 24, true, 0.85f, ModSoundIds.SOCIAL_TAVERN_MURMUR_SOFT),
    STUDY_MURMUR(ModSoundIds.BED_STUDY_MURMUR_BED, 12, true, 0.78f, ModSoundIds.CIVIC_SCHOOL_MURMUR),
    FORGE_ROAR(ModSoundIds.BED_FORGE_ROAR_BED, 24, false, 0.85f, null),
    HEARTH_LOOP(ModSoundIds.BED_HEARTH_LOOP_BED, 24, false, 0.75f, ModSoundIds.SOCIAL_HEARTH_CRACKLE),
    CAULDRON_SIMMER(ModSoundIds.BED_CAULDRON_SIMMER_BED, 12, false, 0.72f, null),
    BEES_BUZZ(ModSoundIds.BED_BEES_BUZZ_BED, 12, false, 0.68f, null),
    ARCANE_HUM(ModSoundIds.BED_ARCANE_HUM_BED, 12, false, 0.65f, null),
    TOWN_BUSTLE(ModSoundIds.BED_TOWN_BUSTLE_BED, 16, false, 0.30f, null);

    private final ResourceLocation soundId;
    private final int attenuationDistance;
    private final boolean crowdBed;
    private final float baseVolume;
    @Nullable
    private final ResourceLocation suppressedOneShotId;

    AmbientBedType(
            ResourceLocation soundId,
            int attenuationDistance,
            boolean crowdBed,
            float baseVolume,
            @Nullable ResourceLocation suppressedOneShotId
    ) {
        this.soundId = soundId;
        this.attenuationDistance = attenuationDistance;
        this.crowdBed = crowdBed;
        this.baseVolume = baseVolume;
        this.suppressedOneShotId = suppressedOneShotId;
    }

    public ResourceLocation soundId() {
        return soundId;
    }

    public int attenuationDistance() {
        return attenuationDistance;
    }

    public boolean isCrowdBed() {
        return crowdBed;
    }

    public float baseVolume() {
        return baseVolume;
    }

    @Nullable
    public ResourceLocation suppressedOneShotId() {
        return suppressedOneShotId;
    }
}
