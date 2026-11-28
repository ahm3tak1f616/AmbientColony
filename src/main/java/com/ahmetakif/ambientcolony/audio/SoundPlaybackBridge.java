package com.ahmetakif.ambientcolony.audio;

import net.minecraft.core.BlockPos;

/**
 * Abstraction bridging {@link AudioDirector} scheduling decisions to the 3D Minecraft sound playback engine.
 */
public interface SoundPlaybackBridge {
    /**
     * Returns the number of currently active AmbientColony sound instances.
     */
    int getActiveSoundCount();

    /**
     * Returns true if a sound anchored to {@code buildingId} is currently playing.
     */
    boolean isBuildingPlaying(BlockPos buildingId);

    /**
     * Attempts to play the requested positioned sound.
     *
     * @return true if playback was started, false if skipped or rejected.
     */
    boolean play(AcousticPlayRequest request);

    /**
     * Stops all active AmbientColony sound instances cleanly.
     */
    void stopAll();
}
