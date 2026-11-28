package com.ahmetakif.ambientcolony.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Positioned 3D mono {@link SoundInstance} that optionally tracks a live MineColonies citizen entity
 * and maintains strict linear attenuation and non-relative coordinates for Sound Physics compatibility.
 */
public class ColonyAcousticSoundInstance extends AbstractTickableSoundInstance {
    private static final double ENTITY_CHEST_HEIGHT_OFFSET = 1.0;

    private final BlockPos buildingId;
    @Nullable
    private final Integer anchorEntityId;
    private final boolean colonyEvent;

    public ColonyAcousticSoundInstance(
            SoundEvent soundEvent,
            SoundSource source,
            BlockPos buildingId,
            Vec3 initialPos,
            float volume,
            float pitch,
            @Nullable Integer anchorEntityId,
            boolean colonyEvent
    ) {
        super(
                Objects.requireNonNull(soundEvent, "soundEvent must not be null"),
                Objects.requireNonNull(source, "source must not be null"),
                SoundInstance.createUnseededRandom()
        );
        this.buildingId = Objects.requireNonNull(buildingId, "buildingId must not be null");
        Objects.requireNonNull(initialPos, "initialPos must not be null");
        this.anchorEntityId = anchorEntityId;
        this.colonyEvent = colonyEvent;

        this.relative = false;
        this.attenuation = SoundInstance.Attenuation.LINEAR;
        this.looping = false;
        this.delay = 0;

        this.volume = volume;
        this.pitch = pitch;
        this.x = initialPos.x;
        this.y = initialPos.y;
        this.z = initialPos.z;
    }

    @Override
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            stop();
            return;
        }

        if (anchorEntityId != null) {
            Entity entity = level.getEntity(anchorEntityId);
            if (entity != null && entity.isAlive()) {
                this.x = entity.getX();
                this.y = entity.getY() + ENTITY_CHEST_HEIGHT_OFFSET;
                this.z = entity.getZ();
            }
        }
    }

    public BlockPos getBuildingId() {
        return buildingId;
    }

    public boolean isColonyEvent() {
        return colonyEvent;
    }

    @Nullable
    public Integer getAnchorEntityId() {
        return anchorEntityId;
    }

    /**
     * Marks this sound instance stopped so it is cleaned up on the next audio engine tick.
     */
    public void markStopped() {
        stop();
    }
}
