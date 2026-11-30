package com.ahmetakif.ambientcolony.audio;

import com.ahmetakif.ambientcolony.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

/**
 * Catalog of continuous looping ambient bed layers, attenuation bounds, and one-shot deduplication pairs.
 */
public enum AmbientBedType {
    TAVERN_CHATTER(ModSounds.BED_TAVERN_CHATTER_BED, 24, true, 0.85f, ModSounds.SOCIAL_TAVERN_MURMUR_SOFT.getId()),
    STUDY_MURMUR(ModSounds.BED_STUDY_MURMUR_BED, 12, true, 0.78f, ModSounds.CIVIC_SCHOOL_MURMUR.getId()),
    FORGE_ROAR(ModSounds.BED_FORGE_ROAR_BED, 24, false, 0.85f, null),
    HEARTH_LOOP(ModSounds.BED_HEARTH_LOOP_BED, 24, false, 0.75f, ModSounds.SOCIAL_HEARTH_CRACKLE.getId()),
    CAULDRON_SIMMER(ModSounds.BED_CAULDRON_SIMMER_BED, 12, false, 0.72f, null),
    BEES_BUZZ(ModSounds.BED_BEES_BUZZ_BED, 12, false, 0.68f, null),
    ARCANE_HUM(ModSounds.BED_ARCANE_HUM_BED, 12, false, 0.65f, null),
    TOWN_BUSTLE(ModSounds.BED_TOWN_BUSTLE_BED, 16, false, 0.30f, null);

    private final DeferredHolder<SoundEvent, SoundEvent> soundHolder;
    private final int attenuationDistance;
    private final boolean crowdBed;
    private final float baseVolume;
    @Nullable
    private final ResourceLocation suppressedOneShotId;

    AmbientBedType(
            DeferredHolder<SoundEvent, SoundEvent> soundHolder,
            int attenuationDistance,
            boolean crowdBed,
            float baseVolume,
            @Nullable ResourceLocation suppressedOneShotId
    ) {
        this.soundHolder = soundHolder;
        this.attenuationDistance = attenuationDistance;
        this.crowdBed = crowdBed;
        this.baseVolume = baseVolume;
        this.suppressedOneShotId = suppressedOneShotId;
    }

    public ResourceLocation soundId() {
        return soundHolder.getId();
    }

    public SoundEvent resolveSoundEvent() {
        return ModSounds.getSoundEvent(soundHolder.getId())
                .orElseGet(() -> SoundEvent.createVariableRangeEvent(soundHolder.getId()));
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
