package com.ahmetakif.ambientcolony.audio;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;

public interface SoundPlaybackBridge {
    int getActiveSoundCount();

    boolean isBuildingPlaying(BlockPos buildingId);

    boolean play(AcousticPlayRequest request);

    boolean playBed(ColonyLoopingBedSoundInstance instance);

    void stopBed(ColonyLoopingBedSoundInstance instance);

    boolean isBedActive(ColonyLoopingBedSoundInstance instance);

    SoundSource getConfiguredSoundSource();

    boolean isSoundSourceAudible(SoundSource source);

    void stopAll();
}
