package com.ahmetakif.ambientcolony.audio;

import com.ahmetakif.ambientcolony.AmbientColonyMod;
import com.ahmetakif.ambientcolony.config.AmbientColonyConfig;
import com.ahmetakif.ambientcolony.model.BuildingAcousticProfile;
import com.ahmetakif.ambientcolony.model.MovementRule;
import com.ahmetakif.ambientcolony.model.PropagationTier;
import com.ahmetakif.ambientcolony.model.SoundCategoryType;
import com.ahmetakif.ambientcolony.model.SoundLayer;
import com.ahmetakif.ambientcolony.model.TimeWindow;
import com.ahmetakif.ambientcolony.model.WeatherRule;
import com.ahmetakif.ambientcolony.registry.BuildingProfileRegistry;
import com.ahmetakif.ambientcolony.tracker.ColonyAcousticTracker;
import com.ahmetakif.ambientcolony.tracker.ColonyEventTracker;
import com.ahmetakif.ambientcolony.tracker.TrackedBuildingCandidate;
import com.minecolonies.api.colony.IColonyView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Throttled client-side coordinator that polls MineColonies views, evaluates acoustic eligibility,
 * enforces voice budgets/cooldowns, and dispatches {@link AcousticPlayRequest}s to a {@link SoundPlaybackBridge}.
 */
public class AudioDirector {
    private static final int MAX_SOUNDS_PER_SCAN = 2;
    private static final double PROPAGATION_DISTANCE_MARGIN = 1.15;
    private static final float COOLDOWN_JITTER_MIN = 0.80f;
    private static final float COOLDOWN_JITTER_RANGE = 0.40f;
    private static final int MAX_RECENT_PLAYED_LOG = 8;
    private static final int MAX_TRACKED_COOLDOWNS = 256;
    private static final float RAID_MILITARY_COOLDOWN_MULTIPLIER = 0.65f;

    /**
     * Structured record of a recently dispatched sound for debug commands and HUD rendering.
     */
    public record PlayedSoundRecord(
            String buildingProfileId,
            BlockPos buildingPos,
            String soundKey,
            PropagationTier tier,
            double distanceBlocks,
            float volume,
            float pitch,
            boolean isColonyEvent
    ) {
    }

    /**
     * Read-only diagnostic snapshot of the most recent scan cycle for debug HUD and commands.
     */
    public record DebugSnapshot(
            long scanGameTime,
            @Nullable String activeColonyName,
            int candidateCount,
            int activeVoiceCount,
            List<PlayedSoundRecord> recentSounds
    ) {
        public static final DebugSnapshot EMPTY = new DebugSnapshot(0L, null, 0, 0, List.of());
    }

    private record ScoredCandidate(
            TrackedBuildingCandidate candidate,
            List<SoundLayer> eligibleLayers,
            double score
    ) {
    }

    private final BuildingProfileRegistry profileRegistry;
    private final ColonyAcousticTracker acousticTracker;
    private final ColonyEventTracker eventTracker;
    private final SoundPlaybackBridge playbackBridge;

    private final Map<BlockPos, Long> buildingCooldowns = new HashMap<>();
    private final Deque<PlayedSoundRecord> recentSoundRecords = new ArrayDeque<>(MAX_RECENT_PLAYED_LOG);
    private final RandomSource random = RandomSource.create();

    private int ticksUntilNextScan = 0;
    @Nullable
    private ResourceKey<Level> lastDimension;
    private volatile DebugSnapshot debugSnapshot = DebugSnapshot.EMPTY;

    public AudioDirector(
            BuildingProfileRegistry profileRegistry,
            ColonyAcousticTracker acousticTracker,
            ColonyEventTracker eventTracker,
            SoundPlaybackBridge playbackBridge
    ) {
        this.profileRegistry = Objects.requireNonNull(profileRegistry, "profileRegistry must not be null");
        this.acousticTracker = Objects.requireNonNull(acousticTracker, "acousticTracker must not be null");
        this.eventTracker = Objects.requireNonNull(eventTracker, "eventTracker must not be null");
        this.playbackBridge = Objects.requireNonNull(playbackBridge, "playbackBridge must not be null");
    }

    /**
     * Registers client tick, disconnect, and client-level unload listeners on the NeoForge event bus.
     */
    public void register(IEventBus eventBus) {
        eventBus.addListener(this::onClientTick);
        eventBus.addListener(this::onClientLogout);
        eventBus.addListener(this::onLevelUnload);
    }

    public ColonyEventTracker getEventTracker() {
        return eventTracker;
    }

    public int getActiveVoiceCount() {
        return playbackBridge.getActiveSoundCount();
    }

    public void stopAllSounds() {
        playbackBridge.stopAll();
    }

    /**
     * Plays a single registered sound event directly at {@code position} for in-game auditioning.
     */
    public boolean playDebugPreview(ResourceLocation soundId, Vec3 position) {
        Objects.requireNonNull(soundId, "soundId must not be null");
        Objects.requireNonNull(position, "position must not be null");

        SoundLayer referenceLayer = findReferenceLayer(soundId);
        PropagationTier tier = referenceLayer != null ? referenceLayer.propagationTier() : inferTierFromPath(soundId.getPath());
        SoundCategoryType category = inferCategoryFromPath(soundId.getPath());

        SoundLayer previewLayer = new SoundLayer(
                soundId,
                1,
                5,
                tier,
                1.0f,
                0.96f,
                1.04f,
                1.0f,
                TimeWindow.ANY,
                WeatherRule.ANY
        );

        float pitch = samplePitch(previewLayer.pitchMin(), previewLayer.pitchMax());
        float volume = tier.getDefaultMaxVolume() * AmbientColonyConfig.GENERAL.masterVolume.get().floatValue();
        AcousticPlayRequest request = new AcousticPlayRequest(
                BlockPos.containing(position),
                "debug_preview",
                previewLayer,
                category,
                position,
                null,
                Math.max(0.25f, volume),
                pitch,
                tier.getAttenuationDistance(),
                tier == PropagationTier.COLONY_WIDE
        );

        if (playbackBridge.play(request)) {
            recordPlayedSound(request, 0.0);
            return true;
        }
        return false;
    }

    public DebugSnapshot getDebugSnapshot() {
        return debugSnapshot;
    }

    public void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isPaused()) {
            return;
        }

        ClientLevel level = minecraft.level;
        Player player = minecraft.player;
        if (level == null || player == null) {
            return;
        }

        if (!Objects.equals(lastDimension, level.dimension())) {
            resetForWorldChange();
            lastDimension = level.dimension();
        }

        if (!AmbientColonyConfig.GENERAL.enabled.get()) {
            if (playbackBridge.getActiveSoundCount() > 0) {
                playbackBridge.stopAll();
            }
            debugSnapshot = new DebugSnapshot(
                    level.getGameTime(),
                    null,
                    0,
                    0,
                    List.copyOf(recentSoundRecords)
            );
            return;
        }

        if (ticksUntilNextScan > 0) {
            ticksUntilNextScan--;
            return;
        }
        ticksUntilNextScan = AmbientColonyConfig.GENERAL.scanIntervalTicks.get();

        runScanCycle(level, player);
    }

    public void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        resetAll();
    }

    public void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            resetForWorldChange();
        }
    }

    private void runScanCycle(ClientLevel level, Player player) {
        long gameTime = level.getGameTime();
        int maxScanRadius = AmbientColonyConfig.GENERAL.maxScanRadius.get();
        boolean requireActiveCitizen = AmbientColonyConfig.REALISM.requireActiveCitizen.get();

        ColonyAcousticTracker.ScanResult scanResult = acousticTracker.scan(
                level,
                player,
                profileRegistry,
                maxScanRadius,
                requireActiveCitizen
        );

        IColonyView colony = scanResult.colony();
        if (colony == null) {
            debugSnapshot = new DebugSnapshot(
                    gameTime,
                    null,
                    0,
                    playbackBridge.getActiveSoundCount(),
                    List.copyOf(recentSoundRecords)
            );
            return;
        }

        int maxConcurrent = AmbientColonyConfig.GENERAL.maxConcurrentSounds.get();
        float masterVolume = AmbientColonyConfig.GENERAL.masterVolume.get().floatValue();
        boolean scaleWithLevel = AmbientColonyConfig.REALISM.scaleWithBuildingLevel.get();
        Vec3 listenerPos = player.getEyePosition();

        // Dispatch edge-triggered colony events (bells & raid horns) if budget permits.
        List<ColonyEventTracker.ColonyEventTrigger> events = eventTracker.pollEvents(
                level,
                colony,
                listenerPos,
                AmbientColonyConfig.REALISM.enableColonyBells.get(),
                AmbientColonyConfig.REALISM.enableRaidHorn.get()
        );
        for (ColonyEventTracker.ColonyEventTrigger trigger : events) {
            if (playbackBridge.getActiveSoundCount() >= maxConcurrent) {
                break;
            }
            dispatchColonyEvent(trigger, listenerPos, masterVolume);
        }

        // Score and schedule ambient building layers within remaining voice budget.
        int remainingBudget = maxConcurrent - playbackBridge.getActiveSoundCount();
        List<TrackedBuildingCandidate> candidates = scanResult.candidates();
        boolean isRaiding = colony.isRaiding();
        if (remainingBudget > 0 && !candidates.isEmpty()) {
            scheduleAmbientCandidates(level, candidates, listenerPos, gameTime, remainingBudget, masterVolume, scaleWithLevel, isRaiding);
        }

        if (buildingCooldowns.size() > MAX_TRACKED_COOLDOWNS) {
            pruneExpiredCooldowns(gameTime);
        }

        debugSnapshot = new DebugSnapshot(
                gameTime,
                colony.getName(),
                candidates.size(),
                playbackBridge.getActiveSoundCount(),
                List.copyOf(recentSoundRecords)
        );
    }

    private void dispatchColonyEvent(ColonyEventTracker.ColonyEventTrigger trigger, Vec3 listenerPos, float masterVolume) {
        SoundLayer layer = trigger.layer();
        if (AmbientColonyConfig.isSoundDisabled(layer.soundId())) {
            return;
        }
        float categoryVolume = (float) AmbientColonyConfig.getCategoryVolume(SoundCategoryType.EVENTS, layer.soundId());
        float volume = computeBaseTierVolume(layer.propagationTier()) * layer.volumeMultiplier() * masterVolume * categoryVolume;
        if (volume <= 0.0f) {
            return;
        }

        float pitch = samplePitch(layer.pitchMin(), layer.pitchMax());
        AcousticPlayRequest request = new AcousticPlayRequest(
                trigger.anchorBuildingId(),
                trigger.sourceProfileId(),
                layer,
                SoundCategoryType.EVENTS,
                trigger.anchorPos(),
                null,
                volume,
                pitch,
                layer.propagationTier().getAttenuationDistance(),
                true
        );

        if (playbackBridge.play(request)) {
            recordPlayedSound(request, listenerPos.distanceTo(request.position()));
        }
    }

    private void scheduleAmbientCandidates(
            ClientLevel level,
            List<TrackedBuildingCandidate> candidates,
            Vec3 listenerPos,
            long gameTime,
            int remainingBudget,
            float masterVolume,
            boolean scaleWithLevel,
            boolean isRaiding
    ) {
        List<ScoredCandidate> scored = new ArrayList<>();

        for (TrackedBuildingCandidate candidate : candidates) {
            if (playbackBridge.isBuildingPlaying(candidate.buildingId())) {
                continue;
            }

            long nextEligibleTick = buildingCooldowns.getOrDefault(candidate.buildingId(), 0L);
            if (gameTime < nextEligibleTick) {
                continue;
            }

            List<SoundLayer> eligibleLayers = filterEligibleLayers(level, candidate, isRaiding);
            if (eligibleLayers.isEmpty()) {
                continue;
            }

            double score = scoreCandidate(candidate, nextEligibleTick, gameTime);
            scored.add(new ScoredCandidate(candidate, eligibleLayers, score));
        }

        if (scored.isEmpty()) {
            return;
        }

        scored.sort(Comparator.comparingDouble(ScoredCandidate::score).reversed());

        int toPlay = Math.min(MAX_SOUNDS_PER_SCAN, remainingBudget);
        int played = 0;

        for (ScoredCandidate entry : scored) {
            if (played >= toPlay || playbackBridge.getActiveSoundCount() >= AmbientColonyConfig.GENERAL.maxConcurrentSounds.get()) {
                break;
            }

            TrackedBuildingCandidate candidate = entry.candidate();
            SoundLayer chosenLayer = selectWeightedLayer(entry.eligibleLayers());
            if (chosenLayer == null) {
                continue;
            }

            float volume = computeAmbientVolume(level, candidate, chosenLayer, masterVolume, scaleWithLevel);
            if (volume <= 0.0f) {
                continue;
            }

            float pitch = computeAmbientPitch(candidate.buildingLevel(), chosenLayer, scaleWithLevel);
            AcousticPlayRequest request = new AcousticPlayRequest(
                    candidate.buildingId(),
                    candidate.profile().buildingRegistryId(),
                    chosenLayer,
                    candidate.profile().category(),
                    candidate.anchorPos(),
                    candidate.anchorEntityId(),
                    volume,
                    pitch,
                    chosenLayer.propagationTier().getAttenuationDistance(),
                    false
            );

            if (playbackBridge.play(request)) {
                long cooldownTicks = computeNextCooldown(candidate, scaleWithLevel, isRaiding);
                buildingCooldowns.put(candidate.buildingId(), gameTime + cooldownTicks);
                recordPlayedSound(request, listenerPos.distanceTo(request.position()));
                played++;
            }
        }
    }

    private List<SoundLayer> filterEligibleLayers(ClientLevel level, TrackedBuildingCandidate candidate, boolean isRaiding) {
        List<SoundLayer> allLayers = candidate.profile().layers();
        if (allLayers.isEmpty()) {
            return List.of();
        }

        double distance = Math.sqrt(candidate.distanceSqToPlayer());
        int levelVal = candidate.buildingLevel();
        boolean isMilitary = candidate.profile().category() == SoundCategoryType.MILITARY;
        boolean citizenMoving = candidate.anchorCitizenMoving();
        List<SoundLayer> eligible = null;

        for (SoundLayer layer : allLayers) {
            if (levelVal < layer.minLevel() || levelVal > layer.maxLevel()) {
                continue;
            }
            if (AmbientColonyConfig.isSoundDisabled(layer.soundId())) {
                continue;
            }
            if (layer.raidOnly() && !isRaiding) {
                continue;
            }
            if (!(isRaiding && isMilitary && layer.timeWindow() == TimeWindow.DAY_ONLY)
                    && !eventTracker.matchesTimeWindow(level, layer.timeWindow())) {
                continue;
            }
            if (!eventTracker.matchesWeatherRule(level, layer.weatherRule())) {
                continue;
            }
            if (layer.movementRule() == MovementRule.STATIONARY_ONLY && citizenMoving) {
                continue;
            }
            if (layer.movementRule() == MovementRule.MOVING_ONLY && !citizenMoving) {
                continue;
            }
            double maxHearingDistance = layer.propagationTier().getAttenuationDistance() * PROPAGATION_DISTANCE_MARGIN;
            if (distance > maxHearingDistance) {
                continue;
            }

            if (eligible == null) {
                eligible = new ArrayList<>(allLayers.size());
            }
            eligible.add(layer);
        }

        return eligible == null ? List.of() : eligible;
    }

    private static double scoreCandidate(TrackedBuildingCandidate candidate, long nextEligibleTick, long gameTime) {
        double distance = Math.sqrt(candidate.distanceSqToPlayer());
        double proximityScore = 100.0 / (1.0 + distance);
        double levelScore = candidate.buildingLevel() * 5.0;
        double overdueScore = nextEligibleTick == 0L
                ? 10.0
                : Math.min(30.0, (gameTime - nextEligibleTick) * 0.1);
        return proximityScore + levelScore + overdueScore;
    }

    @Nullable
    private SoundLayer selectWeightedLayer(List<SoundLayer> layers) {
        float totalWeight = 0.0f;
        for (SoundLayer layer : layers) {
            totalWeight += layer.weight();
        }
        if (totalWeight <= 0.0f) {
            return null;
        }

        float roll = random.nextFloat() * totalWeight;
        float cumulative = 0.0f;
        for (SoundLayer layer : layers) {
            cumulative += layer.weight();
            if (roll <= cumulative) {
                return layer;
            }
        }
        return layers.getLast();
    }

    private float computeAmbientVolume(
            ClientLevel level,
            TrackedBuildingCandidate candidate,
            SoundLayer layer,
            float masterVolume,
            boolean scaleWithLevel
    ) {
        float baseVolume = computeBaseTierVolume(layer.propagationTier());
        float levelScale = scaleWithLevel ? (0.88f + 0.04f * candidate.buildingLevel()) : 1.0f;
        float weatherFactor = eventTracker.getWeatherVolumeFactor(level, layer.weatherRule());
        float categoryVolume = (float) AmbientColonyConfig.getCategoryVolume(candidate.profile().category(), layer.soundId());
        return Math.max(0.0f, baseVolume * layer.volumeMultiplier() * levelScale * weatherFactor * masterVolume * categoryVolume);
    }

    private float computeBaseTierVolume(PropagationTier tier) {
        float min = tier.getDefaultMinVolume();
        float max = tier.getDefaultMaxVolume();
        if (max <= min) {
            return min;
        }
        return min + random.nextFloat() * (max - min);
    }

    private float computeAmbientPitch(int buildingLevel, SoundLayer layer, boolean scaleWithLevel) {
        float pitch = samplePitch(layer.pitchMin(), layer.pitchMax());
        if (scaleWithLevel) {
            float levelPitchScale = 1.03f - 0.015f * buildingLevel;
            pitch = Math.max(0.5f, pitch * levelPitchScale);
        }
        return pitch;
    }

    private float samplePitch(float min, float max) {
        if (max <= min) {
            return min;
        }
        return min + random.nextFloat() * (max - min);
    }

    private long computeNextCooldown(TrackedBuildingCandidate candidate, boolean scaleWithLevel, boolean isRaiding) {
        int baseCooldown = candidate.profile().baseCooldownTicks();
        float levelMultiplier = scaleWithLevel
                ? Math.max(0.75f, 1.25f - (candidate.buildingLevel() - 1) * 0.125f)
                : 1.0f;
        float raidMultiplier = (isRaiding && candidate.profile().category() == SoundCategoryType.MILITARY)
                ? RAID_MILITARY_COOLDOWN_MULTIPLIER
                : 1.0f;
        float configMultiplier = AmbientColonyConfig.GENERAL.cooldownMultiplier.get().floatValue();
        float jitter = COOLDOWN_JITTER_MIN + random.nextFloat() * COOLDOWN_JITTER_RANGE;
        return Math.max(20L, Math.round(baseCooldown * levelMultiplier * raidMultiplier * configMultiplier * jitter));
    }

    @Nullable
    private SoundLayer findReferenceLayer(ResourceLocation soundId) {
        for (SoundLayer layer : ColonyEventTracker.getEventLayers()) {
            if (layer.soundId().equals(soundId)) {
                return layer;
            }
        }
        for (BuildingAcousticProfile profile : profileRegistry.getAllProfiles()) {
            for (SoundLayer layer : profile.layers()) {
                if (layer.soundId().equals(soundId)) {
                    return layer;
                }
            }
        }
        return null;
    }

    private static PropagationTier inferTierFromPath(String path) {
        if (path.startsWith("event/")) {
            return PropagationTier.COLONY_WIDE;
        }
        return PropagationTier.LOCAL;
    }

    private static SoundCategoryType inferCategoryFromPath(String path) {
        if (path.startsWith("civic/")) {
            return SoundCategoryType.CIVIC;
        }
        if (path.startsWith("social/")) {
            return SoundCategoryType.SOCIAL;
        }
        if (path.startsWith("gathering/")) {
            return SoundCategoryType.AGRICULTURE;
        }
        if (path.startsWith("military/")) {
            return SoundCategoryType.MILITARY;
        }
        if (path.startsWith("event/")) {
            return SoundCategoryType.EVENTS;
        }
        return SoundCategoryType.CRAFT;
    }

    private void recordPlayedSound(AcousticPlayRequest request, double distanceBlocks) {
        PlayedSoundRecord record = new PlayedSoundRecord(
                request.profileId(),
                request.buildingId(),
                request.layer().soundId().getPath(),
                request.layer().propagationTier(),
                distanceBlocks,
                request.computedVolume(),
                request.computedPitch(),
                request.isColonyEvent()
        );
        if (recentSoundRecords.size() >= MAX_RECENT_PLAYED_LOG) {
            recentSoundRecords.removeFirst();
        }
        recentSoundRecords.addLast(record);

        if (AmbientColonyConfig.DEBUG.debugLogging.get()) {
            AmbientColonyMod.LOGGER.debug(
                    "[AudioDirector] Dispatched {}",
                    String.format(
                            Locale.ROOT,
                            "%s (%s) [%s] %.1fm v=%.2f p=%.2f",
                            record.soundKey(),
                            record.buildingProfileId(),
                            record.tier(),
                            record.distanceBlocks(),
                            record.volume(),
                            record.pitch()
                    )
            );
        }
    }

    private void pruneExpiredCooldowns(long gameTime) {
        buildingCooldowns.entrySet().removeIf(entry -> entry.getValue() <= gameTime);
    }

    private void resetForWorldChange() {
        playbackBridge.stopAll();
        buildingCooldowns.clear();
        eventTracker.reset();
        ticksUntilNextScan = 0;
        debugSnapshot = DebugSnapshot.EMPTY;
    }

    private void resetAll() {
        resetForWorldChange();
        lastDimension = null;
        recentSoundRecords.clear();
    }
}
