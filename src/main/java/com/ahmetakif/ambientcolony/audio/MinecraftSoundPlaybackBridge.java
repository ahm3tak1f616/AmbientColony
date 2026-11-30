package com.ahmetakif.ambientcolony.audio;

import com.ahmetakif.ambientcolony.AmbientColonyMod;
import com.ahmetakif.ambientcolony.config.AmbientColonyConfig;
import com.ahmetakif.ambientcolony.model.PropagationTier;
import com.ahmetakif.ambientcolony.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Real Minecraft 1.21.1 {@link SoundPlaybackBridge} backed by {@link SoundManager} and {@link ColonyAcousticSoundInstance}.
 */
public class MinecraftSoundPlaybackBridge implements SoundPlaybackBridge {
    private static final float INTIMATE_MAX_VOLUME = 0.95f;
    private static final float LOCAL_MAX_VOLUME = 1.50f;
    private static final float CARRYING_MAX_VOLUME = 1.50f;
    private static final float COLONY_WIDE_MAX_VOLUME = 2.00f;

    private final List<ColonyAcousticSoundInstance> activeInstances = new ArrayList<>();

    @Override
    public int getActiveSoundCount() {
        SoundManager soundManager = getSoundManagerOrNull();
        if (soundManager == null) {
            activeInstances.clear();
            return 0;
        }
        pruneInactive(soundManager);
        return activeInstances.size();
    }

    @Override
    public boolean isBuildingPlaying(BlockPos buildingId) {
        if (buildingId == null) {
            return false;
        }
        SoundManager soundManager = getSoundManagerOrNull();
        if (soundManager == null) {
            activeInstances.clear();
            return false;
        }
        pruneInactive(soundManager);
        for (ColonyAcousticSoundInstance instance : activeInstances) {
            if (instance.getBuildingId().equals(buildingId)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean play(AcousticPlayRequest request) {
        if (request == null) {
            return false;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        Player player = minecraft.player;
        if (level == null || player == null) {
            return false;
        }

        SoundManager soundManager = minecraft.getSoundManager();
        pruneInactive(soundManager);

        if (!request.isColonyEvent()
                && activeInstances.size() >= AmbientColonyConfig.GENERAL.maxConcurrentSounds.get()) {
            return false;
        }

        PropagationTier tier = request.layer().propagationTier();
        if (tier == PropagationTier.INTIMATE) {
            double maxIntimateDistSq = (double) tier.getAttenuationDistance() * tier.getAttenuationDistance();
            if (request.position().distanceToSqr(player.getEyePosition()) > maxIntimateDistSq) {
                return false;
            }
        }

        SoundSource soundSource = getConfiguredSoundSource();
        if (!isChannelAudible(minecraft, soundSource)) {
            return false;
        }

        ResourceLocation soundId = request.layer().soundId();
        if (!hasValidSoundEvent(soundManager, soundId)) {
            if (AmbientColonyConfig.DEBUG.debugLogging.get()) {
                AmbientColonyMod.LOGGER.debug("[MinecraftSoundPlaybackBridge] Skipped missing sound {}", soundId);
            }
            return false;
        }

        float adjustedVolume = computePlaybackVolume(request);
        if (adjustedVolume <= 0.0f) {
            return false;
        }

        SoundEvent soundEvent = ModSounds.getSoundEvent(soundId)
                .orElseGet(() -> SoundEvent.createVariableRangeEvent(soundId));

        ColonyAcousticSoundInstance instance = new ColonyAcousticSoundInstance(
                soundEvent,
                soundSource,
                request.buildingId(),
                request.position(),
                adjustedVolume,
                request.computedPitch(),
                request.anchorEntityId(),
                request.isColonyEvent()
        );

        soundManager.play(instance);
        if (!soundManager.isActive(instance)) {
            instance.markStopped();
            return false;
        }

        activeInstances.add(instance);

        if (AmbientColonyConfig.DEBUG.debugLogging.get()) {
            AmbientColonyMod.LOGGER.debug(
                    "[MinecraftSoundPlaybackBridge] Playing {} (tier={}) at {} vol={} pitch={} source={}",
                    soundId,
                    tier,
                    request.position(),
                    String.format(Locale.ROOT, "%.2f", adjustedVolume),
                    String.format(Locale.ROOT, "%.2f", request.computedPitch()),
                    soundSource
            );
        }

        return true;
    }

    @Override
    public boolean playBed(ColonyLoopingBedSoundInstance instance) {
        if (instance == null) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return false;
        }
        if (!isChannelAudible(minecraft, instance.getSource())) {
            return false;
        }

        SoundManager soundManager = minecraft.getSoundManager();
        if (!hasValidSoundEvent(soundManager, instance.getLocation())) {
            if (AmbientColonyConfig.DEBUG.debugLogging.get()) {
                AmbientColonyMod.LOGGER.debug("[MinecraftSoundPlaybackBridge] Skipped missing bed sound {}", instance.getLocation());
            }
            return false;
        }

        soundManager.play(instance);
        if (!soundManager.isActive(instance)) {
            instance.markStopped();
            return false;
        }

        if (AmbientColonyConfig.DEBUG.debugLogging.get()) {
            AmbientColonyMod.LOGGER.debug(
                    "[MinecraftSoundPlaybackBridge] Started bed {} (building={}, target={}, pitch={}, source={})",
                    instance.getSoundId(),
                    instance.getBuildingId(),
                    String.format(Locale.ROOT, "%.2f", instance.getTargetVolume()),
                    String.format(Locale.ROOT, "%.2f", instance.getPitch()),
                    instance.getSource()
            );
        }
        return true;
    }

    @Override
    public void stopBed(ColonyLoopingBedSoundInstance instance) {
        if (instance == null) {
            return;
        }
        instance.markStopped();
        SoundManager soundManager = getSoundManagerOrNull();
        if (soundManager != null) {
            soundManager.stop(instance);
        }
    }

    @Override
    public boolean isBedActive(ColonyLoopingBedSoundInstance instance) {
        if (instance == null || instance.isStopped()) {
            return false;
        }
        SoundManager soundManager = getSoundManagerOrNull();
        return soundManager != null && soundManager.isActive(instance);
    }

    @Override
    public SoundSource getConfiguredSoundSource() {
        return AmbientColonyConfig.GENERAL.soundChannel.get().toSoundSource();
    }

    @Override
    public boolean isSoundSourceAudible(SoundSource source) {
        return isChannelAudible(Minecraft.getInstance(), source);
    }

    @Override
    public void stopAll() {
        SoundManager soundManager = getSoundManagerOrNull();
        for (ColonyAcousticSoundInstance instance : activeInstances) {
            instance.markStopped();
            if (soundManager != null) {
                soundManager.stop(instance);
            }
        }
        activeInstances.clear();
    }

    private void pruneInactive(SoundManager soundManager) {
        Iterator<ColonyAcousticSoundInstance> iterator = activeInstances.iterator();
        while (iterator.hasNext()) {
            ColonyAcousticSoundInstance instance = iterator.next();
            if (instance.isStopped() || !soundManager.isActive(instance)) {
                iterator.remove();
            }
        }
    }

    @Nullable
    private static SoundManager getSoundManagerOrNull() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft != null ? minecraft.getSoundManager() : null;
    }

    private static boolean hasValidSoundEvent(SoundManager soundManager, ResourceLocation soundId) {
        WeighedSoundEvents weighed = soundManager.getSoundEvent(soundId);
        return weighed != null && weighed.getWeight() > 0;
    }

    private static boolean isChannelAudible(Minecraft minecraft, SoundSource source) {
        return minecraft.options.getSoundSourceVolume(SoundSource.MASTER) > 0.0f
                && minecraft.options.getSoundSourceVolume(source) > 0.0f;
    }

    private static float computePlaybackVolume(AcousticPlayRequest request) {
        float baseVolume = request.computedVolume();
        if (baseVolume <= 0.0f) {
            return 0.0f;
        }

        return switch (request.layer().propagationTier()) {
            case INTIMATE -> Mth.clamp(baseVolume, 0.0f, INTIMATE_MAX_VOLUME);
            case LOCAL -> Mth.clamp(baseVolume, 0.0f, LOCAL_MAX_VOLUME);
            case CARRYING -> Mth.clamp(baseVolume, 0.0f, CARRYING_MAX_VOLUME);
            case COLONY_WIDE -> Mth.clamp(baseVolume, 0.0f, COLONY_WIDE_MAX_VOLUME);
        };
    }
}
