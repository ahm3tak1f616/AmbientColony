package com.ahmetakif.ambientcolony.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Looping ambient bed {@link SoundInstance} supporting smooth fade-in/out, pause protection,
 * deterministic per-building pitch dispersion, and positional or colony-wide non-positional playback.
 */
public class ColonyLoopingBedSoundInstance extends AbstractTickableSoundInstance {
    public static final float INITIAL_VOLUME = 0.01f;
    public static final float FADE_RATE_PER_SECOND = 0.4f;
    public static final float FADE_STEP_PER_TICK = FADE_RATE_PER_SECOND / 20.0f;
    public static final float STOP_VOLUME_THRESHOLD = 0.005f;
    public static final float MAX_TARGET_VOLUME = 1.0f;

    private static final float PITCH_MIN = 0.96f;
    private static final float PITCH_MAX = 1.04f;

    @Nullable
    private final BlockPos buildingId;
    private final ResourceLocation soundId;
    private float targetVolume;
    private boolean draining;

    private ColonyLoopingBedSoundInstance(
            SoundEvent soundEvent,
            SoundSource source,
            @Nullable BlockPos buildingId,
            Vec3 anchorPos,
            float targetVolume,
            float pitch,
            boolean relative,
            SoundInstance.Attenuation attenuation
    ) {
        super(
                Objects.requireNonNull(soundEvent, "soundEvent must not be null"),
                Objects.requireNonNull(source, "source must not be null"),
                SoundInstance.createUnseededRandom()
        );
        this.buildingId = buildingId;
        this.soundId = soundEvent.getLocation();
        this.targetVolume = clampTargetVolume(targetVolume);
        this.draining = false;

        this.looping = true;
        this.delay = 0;
        this.relative = relative;
        this.attenuation = attenuation;

        this.volume = INITIAL_VOLUME;
        this.pitch = pitch;
        this.x = anchorPos.x;
        this.y = anchorPos.y;
        this.z = anchorPos.z;
    }

    /**
     * Creates a 3D positional building bed anchored to a fixed world coordinate.
     */
    public static ColonyLoopingBedSoundInstance forBuilding(
            SoundEvent soundEvent,
            SoundSource source,
            BlockPos buildingId,
            Vec3 anchorPos,
            float targetVolume
    ) {
        Objects.requireNonNull(buildingId, "buildingId must not be null");
        Objects.requireNonNull(anchorPos, "anchorPos must not be null");
        return new ColonyLoopingBedSoundInstance(
                soundEvent,
                source,
                buildingId,
                anchorPos,
                targetVolume,
                computeDeterministicPitch(buildingId),
                false,
                SoundInstance.Attenuation.LINEAR
        );
    }

    /**
     * Creates the non-positional colony-wide ambient bed ({@code bed/town_bustle_bed}).
     */
    public static ColonyLoopingBedSoundInstance forColonyWide(
            SoundEvent soundEvent,
            SoundSource source,
            float targetVolume
    ) {
        return new ColonyLoopingBedSoundInstance(
                soundEvent,
                source,
                null,
                Vec3.ZERO,
                targetVolume,
                1.0f,
                true,
                SoundInstance.Attenuation.NONE
        );
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            stop();
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }

        float goal = draining ? 0.0f : targetVolume;
        if (this.volume < goal) {
            this.volume = Math.min(goal, this.volume + FADE_STEP_PER_TICK);
        } else if (this.volume > goal) {
            this.volume = Math.max(goal, this.volume - FADE_STEP_PER_TICK);
        }

        if (draining && this.volume <= STOP_VOLUME_THRESHOLD) {
            this.volume = 0.0f;
            stop();
        }
    }

    public void setTargetVolume(float targetVolume) {
        this.targetVolume = clampTargetVolume(targetVolume);
    }

    public void startDraining() {
        this.draining = true;
        this.targetVolume = 0.0f;
    }

    public void cancelDraining(float newTargetVolume) {
        this.draining = false;
        this.targetVolume = clampTargetVolume(newTargetVolume);
    }

    public void setAnchorPos(Vec3 anchorPos) {
        Objects.requireNonNull(anchorPos, "anchorPos must not be null");
        this.x = anchorPos.x;
        this.y = anchorPos.y;
        this.z = anchorPos.z;
    }

    @Nullable
    public BlockPos getBuildingId() {
        return buildingId;
    }

    public ResourceLocation getSoundId() {
        return soundId;
    }

    public float getCurrentVolume() {
        return this.volume;
    }

    public float getTargetVolume() {
        return targetVolume;
    }

    public boolean isDraining() {
        return draining;
    }

    public void markStopped() {
        stop();
    }

    /**
     * Derives a subtle deterministic pitch offset in {@code [0.96, 1.04]} from {@code buildingId}
     * to prevent phasing across adjacent buildings without drifting on replay.
     */
    public static float computeDeterministicPitch(BlockPos buildingId) {
        int h = buildingId.hashCode();
        h ^= (h >>> 16);
        h *= 0x85ebca6b;
        h ^= (h >>> 13);
        h *= 0xc2b2ae35;
        h ^= (h >>> 16);
        float normalized = (h & 0xFFFF) / 65535.0f;
        return PITCH_MIN + normalized * (PITCH_MAX - PITCH_MIN);
    }

    private static float clampTargetVolume(float value) {
        return Mth.clamp(value, 0.0f, MAX_TARGET_VOLUME);
    }
}
