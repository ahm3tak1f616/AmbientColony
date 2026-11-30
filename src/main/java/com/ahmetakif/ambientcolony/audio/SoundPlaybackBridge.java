package com.ahmetakif.ambientcolony.audio;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;

/**
 * Abstraction bridging {@link AudioDirector} scheduling decisions to the 3D Minecraft sound playback engine.
 */
public interface SoundPlaybackBridge {
    /**
     * Returns the number of currently active one-shot/event AmbientColony sound instances.
     */
    int getActiveSoundCount();

    /**
     * Returns true if a one-shot sound anchored to {@code buildingId} is currently playing.
     */
    boolean isBuildingPlaying(BlockPos buildingId);

    /**
     * Attempts to play the requested positioned one-shot/event sound.
     *
     * @return true if playback was started, false if skipped or rejected.
     */
    boolean play(AcousticPlayRequest request);

    /**
     * Starts playback of a continuous looping ambient bed instance (separate from the one-shot budget).
     *
     * @return true if the bed instance was accepted by the sound engine.
     */
    boolean playBed(ColonyLoopingBedSoundInstance instance);

    /**
     * Stops a single looping ambient bed instance cleanly.
     */
    void stopBed(ColonyLoopingBedSoundInstance instance);

    /**
     * Returns true if the given looping bed instance is still alive in the underlying sound engine.
     */
    boolean isBedActive(ColonyLoopingBedSoundInstance instance);

    /**
     * Returns the configured Minecraft {@link SoundSource} mixer channel.
     */
    SoundSource getConfiguredSoundSource();

    /**
     * Returns true when both Master and {@code source} mixer sliders are greater than 0.
     */
    boolean isSoundSourceAudible(SoundSource source);

    /**
     * Stops all active AmbientColony sound instances cleanly.
     */
    void stopAll();
}
