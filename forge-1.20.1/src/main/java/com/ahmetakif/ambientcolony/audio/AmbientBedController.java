package com.ahmetakif.ambientcolony.audio;

import com.ahmetakif.ambientcolony.config.AmbientColonyConfig;
import com.ahmetakif.ambientcolony.model.SoundCategoryType;
import com.ahmetakif.ambientcolony.model.TimeWindow;
import com.ahmetakif.ambientcolony.registry.ModSounds;
import com.ahmetakif.ambientcolony.tracker.ColonyAcousticTracker.ColonyBedScanData;
import com.ahmetakif.ambientcolony.tracker.ColonyAcousticTracker.TrackedBedBuilding;
import com.ahmetakif.ambientcolony.tracker.ColonyEventTracker;
import com.minecolonies.api.colony.IColonyView;
import com.minecolonies.api.colony.buildings.ModBuildings;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class AmbientBedController {
    private static final int REQUIRED_APPROACH_SCANS = 2;
    private static final double DISTANCE_HYSTERESIS_METERS = 4.0;
    private static final long INELIGIBILITY_GRACE_TICKS = 60L;

    private static final float TOWN_RAIN_SCALE = 0.30f;
    private static final float TOWN_INDOOR_SCALE = 0.45f;
    private static final float TAVERN_LATE_NIGHT_HEARTH_SCALE = 0.55f;
    private static final int TOWN_MIN_GLOBAL_BUILDINGS = 10;
    private static final int TOWN_MIN_GLOBAL_CITIZENS = 12;
    private static final int TOWN_MIN_NEARBY_BUILDINGS = 4;
    private static final int TOWN_MIN_NEARBY_CITIZENS = 3;
    private static final int TOWN_FULL_NEARBY_CITIZENS = 10;
    private static final int INDOOR_ROOF_SCAN_HEIGHT = 12;

    private static final Set<String> CIVILIAN_RAID_MUTED_BUILDINGS = Set.of(
            ModBuildings.TAVERN_ID,
            ModBuildings.COOK_ID,
            ModBuildings.SCHOOL_ID,
            ModBuildings.UNIVERSITY_ID,
            ModBuildings.LIBRARY_ID,
            ModBuildings.BAKERY_ID,
            ModBuildings.KITCHEN_ID,
            ModBuildings.ALCHEMIST_ID,
            ModBuildings.DYER_ID,
            ModBuildings.BEEKEEPER_ID
    );

    private static final int[][] PHYSICAL_ANCHOR_FALLBACK_OFFSETS = {
            {0, 2, 0},
            {1, 1, 0}, {-1, 1, 0}, {0, 1, 1}, {0, 1, -1},
            {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1},
            {1, 1, 1}, {1, 1, -1}, {-1, 1, 1}, {-1, 1, -1},
            {0, 3, 0}
    };

    public record ActiveBedSummary(String profileId, String soundPath, float currentVolume, float targetVolume) {
    }

    public record BedDebugSummary(int activeCount, int maxBeds, List<ActiveBedSummary> activeBeds, float townVolume) {
        public String formatSummaryLine() {
            StringBuilder sb = new StringBuilder(64);
            sb.append("Loops: ").append(activeCount).append('/').append(maxBeds);
            if (!activeBeds.isEmpty()) {
                sb.append(" (");
                for (int i = 0; i < activeBeds.size(); i++) {
                    if (i > 0) {
                        sb.append(", ");
                    }
                    ActiveBedSummary entry = activeBeds.get(i);
                    sb.append(entry.profileId())
                            .append(' ')
                            .append(String.format(Locale.ROOT, "%.2f", entry.currentVolume()));
                }
                sb.append(')');
            }
            sb.append(" | Town: ").append(String.format(Locale.ROOT, "%.2f", townVolume));
            return sb.toString();
        }
    }

    public record BedInspectionInfo(
            boolean active,
            @Nullable String soundPath,
            float currentVolume,
            float targetVolume,
            @Nullable String inactiveReason
    ) {
    }

    private static final class ActiveBuildingBed {
        final BlockPos buildingId;
        String profileId;
        SoundCategoryType category;
        AmbientBedType bedType;
        ColonyLoopingBedSoundInstance instance;
        Vec3 anchorPos;
        int buildingLevel;
        float preConfigVolume;
        double priorityScore;
        long ineligibleSinceGameTime = -1L;

        ActiveBuildingBed(
                BlockPos buildingId,
                String profileId,
                SoundCategoryType category,
                AmbientBedType bedType,
                ColonyLoopingBedSoundInstance instance,
                Vec3 anchorPos,
                int buildingLevel,
                float preConfigVolume,
                double priorityScore
        ) {
            this.buildingId = buildingId;
            this.profileId = profileId;
            this.category = category;
            this.bedType = bedType;
            this.instance = instance;
            this.anchorPos = anchorPos;
            this.buildingLevel = buildingLevel;
            this.preConfigVolume = preConfigVolume;
            this.priorityScore = priorityScore;
        }
    }

    private record EvaluatedBedCandidate(
            TrackedBedBuilding building,
            AmbientBedType bedType,
            Vec3 anchorPos,
            double distance,
            float preConfigVolume,
            float targetVolume,
            double priorityScore
    ) {
    }

    private record ContenderSlot(
            BlockPos buildingId,
            String profileId,
            SoundCategoryType category,
            AmbientBedType bedType,
            Vec3 anchorPos,
            int buildingLevel,
            float preConfigVolume,
            float targetVolume,
            double priorityScore,
            boolean alreadyActive
    ) {
    }

    private final SoundPlaybackBridge playbackBridge;
    private final Map<BlockPos, ActiveBuildingBed> activeBuildingBeds = new HashMap<>();
    private final Map<BlockPos, Integer> approachScanCounts = new HashMap<>();
    private final List<ColonyLoopingBedSoundInstance> drainingBeds = new ArrayList<>();

    @Nullable
    private ColonyLoopingBedSoundInstance townBustleBed;
    private float lastTownPreConfigVolume = 0.0f;

    public AmbientBedController(SoundPlaybackBridge playbackBridge) {
        this.playbackBridge = Objects.requireNonNull(playbackBridge, "playbackBridge must not be null");
    }

    public void updateScan(
            ClientLevel level,
            Player player,
            @Nullable IColonyView colony,
            ColonyBedScanData bedScanData,
            ColonyEventTracker eventTracker,
            long gameTime
    ) {
        pruneGhostSlots();

        if (!AmbientColonyConfig.GENERAL.enabled.get()) {
            stopAll();
            return;
        }

        SoundSource configuredSource = playbackBridge.getConfiguredSoundSource();
        handleChannelChanges(configuredSource);

        float masterVolume = AmbientColonyConfig.GENERAL.masterVolume.get().floatValue();
        if (!playbackBridge.isSoundSourceAudible(configuredSource) || masterVolume <= 0.0f) {
            drainAllActiveBeds();
            drainTownBustle();
            approachScanCounts.clear();
            return;
        }

        if (colony == null) {
            handleNoColony();
            return;
        }

        updateTownBustleBed(level, player, colony, bedScanData, eventTracker, configuredSource, masterVolume);
        updateBuildingBeds(level, player, colony, bedScanData, eventTracker, configuredSource, masterVolume, gameTime);
    }

    public void handleNoColony() {
        drainAllActiveBeds();
        drainTownBustle();
        approachScanCounts.clear();
    }

    public void refreshLiveConfig() {
        pruneGhostSlots();

        if (!AmbientColonyConfig.GENERAL.enabled.get()) {
            stopAll();
            return;
        }

        SoundSource configuredSource = playbackBridge.getConfiguredSoundSource();
        handleChannelChanges(configuredSource);

        float masterVolume = AmbientColonyConfig.GENERAL.masterVolume.get().floatValue();
        float ambientBedVolume = AmbientColonyConfig.GENERAL.ambientBedVolume.get().floatValue();
        float townAmbienceVolume = AmbientColonyConfig.GENERAL.townAmbienceVolume.get().floatValue();
        int maxConcurrentBeds = AmbientColonyConfig.GENERAL.maxConcurrentBeds.get();
        boolean audible = playbackBridge.isSoundSourceAudible(configuredSource) && masterVolume > 0.0f;

        if (!audible || townAmbienceVolume <= 0.0f || AmbientColonyConfig.isSoundDisabled(AmbientBedType.TOWN_BUSTLE.soundId())) {
            drainTownBustle();
        } else if (townBustleBed != null) {
            float updatedTownTarget = clampVolume(lastTownPreConfigVolume * masterVolume * townAmbienceVolume);
            if (updatedTownTarget <= ColonyLoopingBedSoundInstance.STOP_VOLUME_THRESHOLD) {
                drainTownBustle();
            } else {
                townBustleBed.setTargetVolume(updatedTownTarget);
            }
        }

        if (!audible || ambientBedVolume <= 0.0f || maxConcurrentBeds <= 0) {
            drainAllActiveBeds();
            approachScanCounts.clear();
            return;
        }

        Iterator<Map.Entry<BlockPos, ActiveBuildingBed>> it = activeBuildingBeds.entrySet().iterator();
        while (it.hasNext()) {
            ActiveBuildingBed active = it.next().getValue();
            if (AmbientColonyConfig.isBuildingDisabled(active.profileId)
                    || AmbientColonyConfig.isSoundDisabled(active.bedType.soundId())) {
                moveToDraining(active.instance);
                it.remove();
                continue;
            }
            float newTarget = computeBuildingTargetVolume(active.preConfigVolume, active.category, active.bedType, masterVolume, ambientBedVolume);
            if (newTarget <= ColonyLoopingBedSoundInstance.STOP_VOLUME_THRESHOLD) {
                moveToDraining(active.instance);
                it.remove();
            } else {
                active.instance.setTargetVolume(newTarget);
            }
        }

        if (activeBuildingBeds.size() > maxConcurrentBeds) {
            List<ActiveBuildingBed> sorted = new ArrayList<>(activeBuildingBeds.values());
            sorted.sort(Comparator.comparingDouble((ActiveBuildingBed b) -> b.priorityScore).reversed());
            for (int i = maxConcurrentBeds; i < sorted.size(); i++) {
                ActiveBuildingBed excess = sorted.get(i);
                moveToDraining(excess.instance);
                activeBuildingBeds.remove(excess.buildingId);
            }
        }
    }

    public BedInspectionInfo inspectBuildingBed(
            ClientLevel level,
            Player player,
            IColonyView colony,
            com.ahmetakif.ambientcolony.tracker.ColonyAcousticTracker.BuildingInspectionContext ctx,
            ColonyEventTracker eventTracker
    ) {
        pruneGhostSlots();

        ActiveBuildingBed active = activeBuildingBeds.get(ctx.building().getID());
        if (active != null && !active.instance.isStopped() && !active.instance.isDraining()) {
            return new BedInspectionInfo(
                    true,
                    active.bedType.soundId().getPath(),
                    active.instance.getCurrentVolume(),
                    active.instance.getTargetVolume(),
                    null
            );
        }

        if (ctx.profile() == null) {
            return new BedInspectionInfo(false, null, 0.0f, 0.0f, "no_profile");
        }
        String id = ctx.profile().buildingRegistryId();
        if (!com.ahmetakif.ambientcolony.tracker.ColonyAcousticTracker.isBedSupportedBuilding(id)) {
            return new BedInspectionInfo(false, null, 0.0f, 0.0f, "not_supported");
        }
        if (AmbientColonyConfig.isBuildingDisabled(id)) {
            return new BedInspectionInfo(false, null, 0.0f, 0.0f, "disabled");
        }
        if (AmbientColonyConfig.GENERAL.ambientBedVolume.get() <= 0.0
                || AmbientColonyConfig.GENERAL.masterVolume.get() <= 0.0
                || AmbientColonyConfig.GENERAL.maxConcurrentBeds.get() <= 0) {
            return new BedInspectionInfo(false, null, 0.0f, 0.0f, "volume_zero");
        }
        if (colony.isRaiding() && CIVILIAN_RAID_MUTED_BUILDINGS.contains(id)) {
            return new BedInspectionInfo(false, null, 0.0f, 0.0f, "raid_muted");
        }

        boolean requireActiveCitizen = AmbientColonyConfig.REALISM.requireActiveCitizen.get();
        boolean isDaytime = eventTracker.matchesTimeWindow(level, TimeWindow.DAY_ONLY);
        boolean isEvening = eventTracker.isEvening(level);
        boolean isLateNight = eventTracker.isLateNight(level);
        boolean isEveningOrNight = eventTracker.matchesTimeWindow(level, TimeWindow.EVENING_AND_NIGHT);
        boolean isRaining = level.isRaining() || level.isThundering();
        boolean hasActiveWorkerInside = !requireActiveCitizen || ctx.activeAssignedInside() > 0;
        boolean hasAssignedOrInside = !requireActiveCitizen || ctx.assignedCount() > 0 || ctx.totalInside() > 0;
        int crowdOcc = requireActiveCitizen ? ctx.awakeInside() : Math.max(ctx.awakeInside(), 2);

        AmbientBedType expected = switch (id) {
            case ModBuildings.TAVERN_ID -> {
                if (isLateNight) {
                    yield hasAssignedOrInside ? AmbientBedType.HEARTH_LOOP : null;
                }
                if (crowdOcc >= 2) {
                    yield AmbientBedType.TAVERN_CHATTER;
                }
                yield (ctx.awakeInside() == 1 || ((isEveningOrNight || isRaining) && hasAssignedOrInside))
                        ? AmbientBedType.HEARTH_LOOP : null;
            }
            case ModBuildings.COOK_ID -> (!isLateNight && crowdOcc >= 2) ? AmbientBedType.TAVERN_CHATTER : null;
            case ModBuildings.SCHOOL_ID, ModBuildings.UNIVERSITY_ID, ModBuildings.LIBRARY_ID ->
                    (isDaytime && crowdOcc >= 2) ? AmbientBedType.STUDY_MURMUR : null;
            case ModBuildings.BLACKSMITH_ID, ModBuildings.SMELTERY_ID, ModBuildings.STONE_SMELTERY_ID, ModBuildings.GLASSBLOWER_ID ->
                    hasActiveWorkerInside ? AmbientBedType.FORGE_ROAR : null;
            case ModBuildings.BAKERY_ID, ModBuildings.KITCHEN_ID ->
                    (hasActiveWorkerInside || ((isEvening || isRaining) && ctx.assignedCount() > 0)) ? AmbientBedType.HEARTH_LOOP : null;
            case ModBuildings.ALCHEMIST_ID, ModBuildings.DYER_ID -> hasActiveWorkerInside ? AmbientBedType.CAULDRON_SIMMER : null;
            case ModBuildings.BEEKEEPER_ID -> (isDaytime && !isRaining) ? AmbientBedType.BEES_BUZZ : null;
            case ModBuildings.ENCHANTER_ID, ModBuildings.MYSTICAL_SITE_ID -> AmbientBedType.ARCANE_HUM;
            default -> null;
        };

        if (expected == null) {
            String reason = switch (id) {
                case ModBuildings.COOK_ID -> isLateNight ? "late_night" : "low_occupancy";
                case ModBuildings.SCHOOL_ID, ModBuildings.UNIVERSITY_ID, ModBuildings.LIBRARY_ID ->
                        !isDaytime ? "time_window" : "low_occupancy";
                case ModBuildings.BEEKEEPER_ID -> !isDaytime ? "time_window" : "weather";
                default -> "no_active_worker";
            };
            return new BedInspectionInfo(false, null, 0.0f, 0.0f, reason);
        }

        if (AmbientColonyConfig.isSoundDisabled(expected.soundId())) {
            return new BedInspectionInfo(false, expected.soundId().getPath(), 0.0f, 0.0f, "disabled");
        }

        Vec3 anchor = resolveSafeBuildingAnchor(level, ctx.building().getPosition(), expected.isCrowdBed());
        double dist = anchor.distanceTo(player.getEyePosition());
        double limit = Math.min(AmbientColonyConfig.GENERAL.maxScanRadius.get(), expected.attenuationDistance());
        if (dist > limit) {
            return new BedInspectionInfo(false, expected.soundId().getPath(), 0.0f, 0.0f, "out_of_range");
        }
        return new BedInspectionInfo(false, expected.soundId().getPath(), 0.0f, 0.0f, "slot_budget");
    }

    public boolean isOneShotSuppressedByActiveBed(BlockPos buildingId, ResourceLocation oneShotSoundId) {
        if (buildingId == null || oneShotSoundId == null) {
            return false;
        }
        ActiveBuildingBed active = activeBuildingBeds.get(buildingId);
        if (active == null || active.instance.isStopped() || active.instance.isDraining()) {
            return false;
        }
        ResourceLocation suppressed = active.bedType.suppressedOneShotId();
        return suppressed != null && suppressed.equals(oneShotSoundId);
    }

    public void stopAll() {
        for (ActiveBuildingBed active : activeBuildingBeds.values()) {
            playbackBridge.stopBed(active.instance);
        }
        activeBuildingBeds.clear();

        for (ColonyLoopingBedSoundInstance draining : drainingBeds) {
            playbackBridge.stopBed(draining);
        }
        drainingBeds.clear();

        if (townBustleBed != null) {
            playbackBridge.stopBed(townBustleBed);
            townBustleBed = null;
        }
        lastTownPreConfigVolume = 0.0f;
        approachScanCounts.clear();
    }

    public BedDebugSummary getDebugSummary() {
        pruneGhostSlots();

        int maxBeds = AmbientColonyConfig.GENERAL.maxConcurrentBeds.get();
        List<ActiveBuildingBed> ordered = new ArrayList<>(activeBuildingBeds.values());
        ordered.sort(Comparator.comparingDouble((ActiveBuildingBed b) -> b.priorityScore).reversed());

        List<ActiveBedSummary> summaries = new ArrayList<>(ordered.size());
        for (ActiveBuildingBed active : ordered) {
            summaries.add(new ActiveBedSummary(
                    active.profileId,
                    active.bedType.soundId().getPath(),
                    active.instance.getCurrentVolume(),
                    active.instance.getTargetVolume()
            ));
        }

        float townVolume = 0.0f;
        if (townBustleBed != null && !townBustleBed.isStopped()) {
            townVolume = townBustleBed.getCurrentVolume();
        } else {
            for (ColonyLoopingBedSoundInstance draining : drainingBeds) {
                if (AmbientBedType.TOWN_BUSTLE.soundId().equals(draining.getSoundId()) && !draining.isStopped()) {
                    townVolume = Math.max(townVolume, draining.getCurrentVolume());
                }
            }
        }

        return new BedDebugSummary(summaries.size(), maxBeds, List.copyOf(summaries), townVolume);
    }

    private void updateTownBustleBed(
            ClientLevel level,
            Player player,
            IColonyView colony,
            ColonyBedScanData bedScanData,
            ColonyEventTracker eventTracker,
            SoundSource configuredSource,
            float masterVolume
    ) {
        float townAmbienceVolume = AmbientColonyConfig.GENERAL.townAmbienceVolume.get().floatValue();
        float timeScale = eventTracker.getTownBustleTimeScale(level);
        if (townAmbienceVolume <= 0.0f
                || AmbientColonyConfig.isSoundDisabled(AmbientBedType.TOWN_BUSTLE.soundId())
                || colony.isRaiding()
                || timeScale <= 0.0f
                || bedScanData.totalBuiltBuildings() < TOWN_MIN_GLOBAL_BUILDINGS
                || bedScanData.totalColonyCitizens() < TOWN_MIN_GLOBAL_CITIZENS
                || bedScanData.nearbyBuiltBuildings() < TOWN_MIN_NEARBY_BUILDINGS
                || bedScanData.nearbyAwakeCitizens() < TOWN_MIN_NEARBY_CITIZENS) {
            lastTownPreConfigVolume = 0.0f;
            drainTownBustle();
            return;
        }

        int cappedNearby = Math.min(bedScanData.nearbyAwakeCitizens(), TOWN_FULL_NEARBY_CITIZENS);
        float localScale = Mth.clamp(
                0.25f + (cappedNearby - TOWN_MIN_NEARBY_CITIZENS) * (0.75f / (TOWN_FULL_NEARBY_CITIZENS - TOWN_MIN_NEARBY_CITIZENS)),
                0.25f,
                1.0f
        );

        float citizenProgress = Mth.clamp((bedScanData.totalColonyCitizens() - TOWN_MIN_GLOBAL_CITIZENS) / 28.0f, 0.0f, 1.0f);
        float buildingProgress = Mth.clamp((bedScanData.totalBuiltBuildings() - TOWN_MIN_GLOBAL_BUILDINGS) / 20.0f, 0.0f, 1.0f);
        float colonyTierWeight = 0.80f + 0.20f * (0.60f * citizenProgress + 0.40f * buildingProgress);

        float weatherScale = (level.isRaining() || level.isThundering()) ? TOWN_RAIN_SCALE : 1.0f;
        float indoorScale = isPlayerIndoors(level, player) ? TOWN_INDOOR_SCALE : 1.0f;

        float preConfigVolume = AmbientBedType.TOWN_BUSTLE.baseVolume() * localScale * colonyTierWeight * timeScale * weatherScale * indoorScale;
        lastTownPreConfigVolume = preConfigVolume;

        float targetVolume = clampVolume(preConfigVolume * masterVolume * townAmbienceVolume);
        if (targetVolume <= ColonyLoopingBedSoundInstance.STOP_VOLUME_THRESHOLD) {
            drainTownBustle();
            return;
        }

        if (townBustleBed == null) {
            ColonyLoopingBedSoundInstance reclaimed = reclaimDrainingBed(null, AmbientBedType.TOWN_BUSTLE.soundId(), configuredSource);
            if (reclaimed != null) {
                reclaimed.cancelDraining(targetVolume);
                townBustleBed = reclaimed;
                return;
            }
            ColonyLoopingBedSoundInstance created = ColonyLoopingBedSoundInstance.forColonyWide(
                    resolveBedSoundEvent(AmbientBedType.TOWN_BUSTLE),
                    configuredSource,
                    targetVolume
            );
            if (playbackBridge.playBed(created)) {
                townBustleBed = created;
            }
        } else {
            townBustleBed.setTargetVolume(targetVolume);
        }
    }

    private void updateBuildingBeds(
            ClientLevel level,
            Player player,
            IColonyView colony,
            ColonyBedScanData bedScanData,
            ColonyEventTracker eventTracker,
            SoundSource configuredSource,
            float masterVolume,
            long gameTime
    ) {
        float ambientBedVolume = AmbientColonyConfig.GENERAL.ambientBedVolume.get().floatValue();
        int maxConcurrentBeds = AmbientColonyConfig.GENERAL.maxConcurrentBeds.get();
        if (ambientBedVolume <= 0.0f || maxConcurrentBeds <= 0) {
            drainAllActiveBeds();
            approachScanCounts.clear();
            return;
        }

        boolean isRaiding = colony.isRaiding();
        boolean requireActiveCitizen = AmbientColonyConfig.REALISM.requireActiveCitizen.get();
        boolean scaleWithLevel = AmbientColonyConfig.REALISM.scaleWithBuildingLevel.get();
        int maxScanRadius = AmbientColonyConfig.GENERAL.maxScanRadius.get();
        Vec3 listenerPos = player.getEyePosition();

        Map<BlockPos, TrackedBedBuilding> scannedById = new HashMap<>(bedScanData.bedBuildings().size() * 2 + 1);
        Map<BlockPos, EvaluatedBedCandidate> evaluatedById = new HashMap<>(bedScanData.bedBuildings().size() * 2 + 1);

        for (TrackedBedBuilding building : bedScanData.bedBuildings()) {
            scannedById.put(building.buildingId(), building);
            EvaluatedBedCandidate evaluated = evaluateBedCandidate(
                    level,
                    building,
                    listenerPos,
                    eventTracker,
                    isRaiding,
                    requireActiveCitizen,
                    scaleWithLevel,
                    masterVolume,
                    ambientBedVolume
            );
            if (evaluated != null) {
                evaluatedById.put(building.buildingId(), evaluated);
            }
        }

        approachScanCounts.keySet().removeIf(id -> {
            if (activeBuildingBeds.containsKey(id)) {
                return true;
            }
            EvaluatedBedCandidate evaluated = evaluatedById.get(id);
            if (evaluated == null) {
                return true;
            }
            double approachLimit = Math.min(maxScanRadius, evaluated.bedType().attenuationDistance());
            return evaluated.distance() > approachLimit;
        });

        for (EvaluatedBedCandidate evaluated : evaluatedById.values()) {
            BlockPos id = evaluated.building().buildingId();
            if (activeBuildingBeds.containsKey(id)) {
                continue;
            }
            double approachLimit = Math.min(maxScanRadius, evaluated.bedType().attenuationDistance());
            if (evaluated.distance() <= approachLimit) {
                approachScanCounts.merge(id, 1, (prev, one) -> Math.min(100, prev + one));
            }
        }

        List<ContenderSlot> contenders = new ArrayList<>();
        Set<BlockPos> handledActiveIds = new HashSet<>();

        Iterator<Map.Entry<BlockPos, ActiveBuildingBed>> activeIt = activeBuildingBeds.entrySet().iterator();
        while (activeIt.hasNext()) {
            ActiveBuildingBed active = activeIt.next().getValue();
            BlockPos id = active.buildingId;
            TrackedBedBuilding scanned = scannedById.get(id);
            EvaluatedBedCandidate evaluated = evaluatedById.get(id);

            boolean forceDrain = (scanned == null && !isBuildingPresentInColony(colony, id))
                    || AmbientColonyConfig.isBuildingDisabled(active.profileId)
                    || AmbientColonyConfig.isSoundDisabled(active.bedType.soundId())
                    || (isRaiding && CIVILIAN_RAID_MUTED_BUILDINGS.contains(active.profileId));

            if (forceDrain) {
                moveToDraining(active.instance);
                activeIt.remove();
                continue;
            }

            double liveDistance = active.anchorPos.distanceTo(listenerPos);
            double keepLimit = Math.min(maxScanRadius + DISTANCE_HYSTERESIS_METERS, active.bedType.attenuationDistance() + DISTANCE_HYSTERESIS_METERS);
            if (liveDistance > keepLimit) {
                moveToDraining(active.instance);
                activeIt.remove();
                continue;
            }

            if (evaluated != null) {
                active.ineligibleSinceGameTime = -1L;
                handledActiveIds.add(id);
                contenders.add(new ContenderSlot(
                        id,
                        evaluated.building().registryId(),
                        evaluated.building().category(),
                        evaluated.bedType(),
                        evaluated.anchorPos(),
                        evaluated.building().buildingLevel(),
                        evaluated.preConfigVolume(),
                        evaluated.targetVolume(),
                        evaluated.priorityScore() + 0.5,
                        true
                ));
            } else {
                if (active.ineligibleSinceGameTime < 0L) {
                    active.ineligibleSinceGameTime = gameTime;
                }
                if ((gameTime - active.ineligibleSinceGameTime) >= INELIGIBILITY_GRACE_TICKS) {
                    moveToDraining(active.instance);
                    activeIt.remove();
                    continue;
                }
                float graceTarget = computeBuildingTargetVolume(
                        active.preConfigVolume,
                        active.category,
                        active.bedType,
                        masterVolume,
                        ambientBedVolume
                );
                if (graceTarget <= ColonyLoopingBedSoundInstance.STOP_VOLUME_THRESHOLD) {
                    moveToDraining(active.instance);
                    activeIt.remove();
                    continue;
                }
                double updatedScore = computePriorityScore(liveDistance, 1, false, active.buildingLevel) + 0.5;
                active.priorityScore = updatedScore;
                handledActiveIds.add(id);
                contenders.add(new ContenderSlot(
                        id,
                        active.profileId,
                        active.category,
                        active.bedType,
                        active.anchorPos,
                        active.buildingLevel,
                        active.preConfigVolume,
                        graceTarget,
                        updatedScore,
                        true
                ));
            }
        }

        for (EvaluatedBedCandidate evaluated : evaluatedById.values()) {
            BlockPos id = evaluated.building().buildingId();
            if (handledActiveIds.contains(id)) {
                continue;
            }
            if (approachScanCounts.getOrDefault(id, 0) < REQUIRED_APPROACH_SCANS) {
                continue;
            }
            contenders.add(new ContenderSlot(
                    id,
                    evaluated.building().registryId(),
                    evaluated.building().category(),
                    evaluated.bedType(),
                    evaluated.anchorPos(),
                    evaluated.building().buildingLevel(),
                    evaluated.preConfigVolume(),
                    evaluated.targetVolume(),
                    evaluated.priorityScore(),
                    false
            ));
        }

        contenders.sort(Comparator.comparingDouble(ContenderSlot::priorityScore).reversed());

        Map<BlockPos, ContenderSlot> winners = new HashMap<>(maxConcurrentBeds * 2 + 1);
        Set<AmbientBedType> usedBedTypes = EnumSet.noneOf(AmbientBedType.class);
        for (ContenderSlot contender : contenders) {
            if (winners.size() >= maxConcurrentBeds) {
                break;
            }
            if (!usedBedTypes.add(contender.bedType())) {
                continue;
            }
            winners.put(contender.buildingId(), contender);
        }

        Iterator<Map.Entry<BlockPos, ActiveBuildingBed>> loserIt = activeBuildingBeds.entrySet().iterator();
        while (loserIt.hasNext()) {
            ActiveBuildingBed active = loserIt.next().getValue();
            if (!winners.containsKey(active.buildingId)) {
                moveToDraining(active.instance);
                loserIt.remove();
            }
        }

        for (ContenderSlot winner : winners.values()) {
            ActiveBuildingBed existing = activeBuildingBeds.get(winner.buildingId());
            if (existing != null && existing.bedType == winner.bedType()) {
                existing.profileId = winner.profileId();
                existing.category = winner.category();
                existing.buildingLevel = winner.buildingLevel();
                existing.preConfigVolume = winner.preConfigVolume();
                existing.priorityScore = winner.priorityScore();
                if (existing.anchorPos.distanceToSqr(winner.anchorPos()) > 1.0e-4) {
                    existing.anchorPos = winner.anchorPos();
                    existing.instance.setAnchorPos(winner.anchorPos());
                }
                existing.instance.setTargetVolume(winner.targetVolume());
                continue;
            }

            if (existing != null) {
                moveToDraining(existing.instance);
                activeBuildingBeds.remove(winner.buildingId());
            }

            ColonyLoopingBedSoundInstance instance = reclaimDrainingBed(
                    winner.buildingId(),
                    winner.bedType().soundId(),
                    configuredSource
            );
            boolean started;
            if (instance != null) {
                instance.setAnchorPos(winner.anchorPos());
                instance.cancelDraining(winner.targetVolume());
                started = true;
            } else {
                instance = ColonyLoopingBedSoundInstance.forBuilding(
                        resolveBedSoundEvent(winner.bedType()),
                        configuredSource,
                        winner.buildingId(),
                        winner.anchorPos(),
                        winner.targetVolume()
                );
                started = playbackBridge.playBed(instance);
            }

            if (started) {
                approachScanCounts.remove(winner.buildingId());
                activeBuildingBeds.put(
                        winner.buildingId(),
                        new ActiveBuildingBed(
                                winner.buildingId(),
                                winner.profileId(),
                                winner.category(),
                                winner.bedType(),
                                instance,
                                winner.anchorPos(),
                                winner.buildingLevel(),
                                winner.preConfigVolume(),
                                winner.priorityScore()
                        )
                );
            }
        }
    }

    @Nullable
    private EvaluatedBedCandidate evaluateBedCandidate(
            ClientLevel level,
            TrackedBedBuilding building,
            Vec3 listenerPos,
            ColonyEventTracker eventTracker,
            boolean isRaiding,
            boolean requireActiveCitizen,
            boolean scaleWithLevel,
            float masterVolume,
            float ambientBedVolume
    ) {
        String id = building.registryId();
        if (AmbientColonyConfig.isBuildingDisabled(id)) {
            return null;
        }
        if (isRaiding && CIVILIAN_RAID_MUTED_BUILDINGS.contains(id)) {
            return null;
        }

        boolean isDaytime = eventTracker.matchesTimeWindow(level, TimeWindow.DAY_ONLY);
        boolean isEvening = eventTracker.isEvening(level);
        boolean isLateNight = eventTracker.isLateNight(level);
        boolean isEveningOrNight = eventTracker.matchesTimeWindow(level, TimeWindow.EVENING_AND_NIGHT);
        boolean isRaining = level.isRaining() || level.isThundering();
        boolean hasActiveWorkerInside = !requireActiveCitizen || building.activeAssignedInsideCount() > 0;
        boolean hasAssignedOrInside = !requireActiveCitizen || building.hasAssignedCitizens() || building.totalInsideOccupancy() > 0;
        int occ = building.awakeOccupancy();
        int crowdOcc = requireActiveCitizen ? occ : Math.max(occ, 2);

        AmbientBedType bedType = null;
        float bedScalar = 1.0f;

        switch (id) {
            case ModBuildings.TAVERN_ID -> {
                if (isLateNight) {
                    if (hasAssignedOrInside) {
                        bedType = AmbientBedType.HEARTH_LOOP;
                        bedScalar = TAVERN_LATE_NIGHT_HEARTH_SCALE;
                    }
                } else if (crowdOcc >= 2) {
                    bedType = AmbientBedType.TAVERN_CHATTER;
                    bedScalar = computeOccupancyScale(crowdOcc);
                } else if (occ == 1 || ((isEveningOrNight || isRaining) && hasAssignedOrInside)) {
                    bedType = AmbientBedType.HEARTH_LOOP;
                }
            }
            case ModBuildings.COOK_ID -> {
                if (!isLateNight && crowdOcc >= 2) {
                    bedType = AmbientBedType.TAVERN_CHATTER;
                    bedScalar = computeOccupancyScale(crowdOcc);
                }
            }
            case ModBuildings.SCHOOL_ID, ModBuildings.UNIVERSITY_ID, ModBuildings.LIBRARY_ID -> {
                if (isDaytime && crowdOcc >= 2) {
                    bedType = AmbientBedType.STUDY_MURMUR;
                    bedScalar = computeOccupancyScale(crowdOcc);
                }
            }
            case ModBuildings.BLACKSMITH_ID, ModBuildings.SMELTERY_ID, ModBuildings.STONE_SMELTERY_ID, ModBuildings.GLASSBLOWER_ID -> {
                if (hasActiveWorkerInside) {
                    bedType = AmbientBedType.FORGE_ROAR;
                    bedScalar = scaleWithLevel ? (0.75f + 0.05f * building.buildingLevel()) : 1.0f;
                }
            }
            case ModBuildings.BAKERY_ID, ModBuildings.KITCHEN_ID -> {
                if (hasActiveWorkerInside || ((isEvening || isRaining) && building.hasAssignedCitizens())) {
                    bedType = AmbientBedType.HEARTH_LOOP;
                }
            }
            case ModBuildings.ALCHEMIST_ID, ModBuildings.DYER_ID -> {
                if (hasActiveWorkerInside) {
                    bedType = AmbientBedType.CAULDRON_SIMMER;
                }
            }
            case ModBuildings.BEEKEEPER_ID -> {
                if (isDaytime && !isRaining) {
                    bedType = AmbientBedType.BEES_BUZZ;
                }
            }
            case ModBuildings.ENCHANTER_ID, ModBuildings.MYSTICAL_SITE_ID -> bedType = AmbientBedType.ARCANE_HUM;
            default -> {
                return null;
            }
        }

        if (bedType == null || AmbientColonyConfig.isSoundDisabled(bedType.soundId())) {
            return null;
        }

        float preConfigVolume = bedType.baseVolume() * bedScalar;
        float targetVolume = computeBuildingTargetVolume(preConfigVolume, building.category(), bedType, masterVolume, ambientBedVolume);
        if (targetVolume <= ColonyLoopingBedSoundInstance.STOP_VOLUME_THRESHOLD) {
            return null;
        }

        Vec3 anchorPos = resolveSafeBuildingAnchor(level, building.hutPos(), bedType.isCrowdBed());
        double distance = anchorPos.distanceTo(listenerPos);
        double priorityScore = computePriorityScore(
                distance,
                Math.max(occ, building.activeAssignedInsideCount()),
                building.activeAssignedInsideCount() > 0,
                building.buildingLevel()
        );

        return new EvaluatedBedCandidate(building, bedType, anchorPos, distance, preConfigVolume, targetVolume, priorityScore);
    }

    public static Vec3 resolveSafeBuildingAnchor(ClientLevel level, BlockPos hutPos, boolean isCrowdBed) {
        if (!level.isLoaded(hutPos)) {
            return new Vec3(hutPos.getX() + 0.5, hutPos.getY() + (isCrowdBed ? 1.3 : 1.5), hutPos.getZ() + 0.5);
        }

        if (isCrowdBed) {
            if (isOpenBlock(level, hutPos.above(2))) {
                return new Vec3(hutPos.getX() + 0.5, hutPos.getY() + 2.2, hutPos.getZ() + 0.5);
            }
            if (isOpenBlock(level, hutPos.above())) {
                return new Vec3(hutPos.getX() + 0.5, hutPos.getY() + 1.3, hutPos.getZ() + 0.5);
            }
            return findNearestOpenFallback(level, hutPos, 1.3);
        }

        if (isOpenBlock(level, hutPos.above())) {
            return new Vec3(hutPos.getX() + 0.5, hutPos.getY() + 1.5, hutPos.getZ() + 0.5);
        }
        return findNearestOpenFallback(level, hutPos, 1.5);
    }

    private static Vec3 findNearestOpenFallback(ClientLevel level, BlockPos hutPos, double defaultYOffset) {
        for (int[] offset : PHYSICAL_ANCHOR_FALLBACK_OFFSETS) {
            BlockPos candidate = hutPos.offset(offset[0], offset[1], offset[2]);
            if (isOpenBlock(level, candidate)) {
                return Vec3.atCenterOf(candidate);
            }
        }
        return new Vec3(hutPos.getX() + 0.5, hutPos.getY() + defaultYOffset, hutPos.getZ() + 0.5);
    }

    private static boolean isOpenBlock(ClientLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static boolean isPlayerIndoors(ClientLevel level, Player player) {
        BlockPos eyePos = BlockPos.containing(player.getEyePosition());
        if (!level.isLoaded(eyePos) || level.canSeeSky(eyePos)) {
            return false;
        }

        boolean hasNonLeafRoof = false;
        for (int dy = 1; dy <= INDOOR_ROOF_SCAN_HEIGHT; dy++) {
            BlockPos above = eyePos.above(dy);
            if (!level.isLoaded(above)) {
                break;
            }
            BlockState state = level.getBlockState(above);
            if (!state.is(BlockTags.LEAVES) && !state.getCollisionShape(level, above).isEmpty()) {
                hasNonLeafRoof = true;
                break;
            }
        }
        if (!hasNonLeafRoof) {
            return false;
        }

        int skyBlockedNeighbors = 0;
        BlockPos[] neighbors = {eyePos.north(), eyePos.south(), eyePos.east(), eyePos.west()};
        for (BlockPos neighbor : neighbors) {
            if (level.isLoaded(neighbor) && !level.canSeeSky(neighbor)) {
                skyBlockedNeighbors++;
            }
        }
        return skyBlockedNeighbors >= 2;
    }

    private static boolean isBuildingPresentInColony(IColonyView colony, BlockPos buildingId) {
        var building = colony.getClientBuildingManager().getBuilding(buildingId);
        return building != null && !building.isDeconstructed() && building.getBuildingLevel() >= 1;
    }

    private static float computeOccupancyScale(int occupancy) {
        if (occupancy <= 2) {
            return 0.45f;
        }
        if (occupancy == 3) {
            return 0.60f;
        }
        if (occupancy == 4) {
            return 0.75f;
        }
        if (occupancy == 5) {
            return 0.875f;
        }
        return 1.0f;
    }

    private static float computeBuildingTargetVolume(
            float preConfigVolume,
            SoundCategoryType category,
            AmbientBedType bedType,
            float masterVolume,
            float ambientBedVolume
    ) {
        float categoryVolume = (float) AmbientColonyConfig.getCategoryVolume(category, bedType.soundId());
        return clampVolume(preConfigVolume * categoryVolume * ambientBedVolume * masterVolume);
    }

    private static double computePriorityScore(double distance, int occupancy, boolean hasActiveWorker, int buildingLevel) {
        double proximityScore = 200.0 / (1.0 + distance);
        double activityScore = occupancy * 3.0 + (hasActiveWorker ? 5.0 : 0.0) + buildingLevel * 0.5;
        return proximityScore + activityScore;
    }

    private static SoundEvent resolveBedSoundEvent(AmbientBedType bedType) {
        ResourceLocation id = bedType.soundId();
        return ModSounds.getSoundEvent(id).orElseGet(() -> SoundEvent.createVariableRangeEvent(id));
    }

    private static float clampVolume(float volume) {
        return Mth.clamp(volume, 0.0f, ColonyLoopingBedSoundInstance.MAX_TARGET_VOLUME);
    }

    private void pruneGhostSlots() {
        drainingBeds.removeIf(instance -> !playbackBridge.isBedActive(instance));
        activeBuildingBeds.entrySet().removeIf(entry -> !playbackBridge.isBedActive(entry.getValue().instance));
        if (townBustleBed != null && !playbackBridge.isBedActive(townBustleBed)) {
            townBustleBed = null;
        }
    }

    private void handleChannelChanges(SoundSource configuredSource) {
        Iterator<Map.Entry<BlockPos, ActiveBuildingBed>> it = activeBuildingBeds.entrySet().iterator();
        while (it.hasNext()) {
            ActiveBuildingBed active = it.next().getValue();
            if (active.instance.getSource() != configuredSource) {
                moveToDraining(active.instance);
                it.remove();
            }
        }
        if (townBustleBed != null && townBustleBed.getSource() != configuredSource) {
            moveToDraining(townBustleBed);
            townBustleBed = null;
        }
    }

    private void drainAllActiveBeds() {
        for (ActiveBuildingBed active : activeBuildingBeds.values()) {
            moveToDraining(active.instance);
        }
        activeBuildingBeds.clear();
    }

    private void drainTownBustle() {
        if (townBustleBed != null) {
            moveToDraining(townBustleBed);
            townBustleBed = null;
        }
    }

    private void moveToDraining(ColonyLoopingBedSoundInstance instance) {
        instance.startDraining();
        if (!drainingBeds.contains(instance) && playbackBridge.isBedActive(instance)) {
            drainingBeds.add(instance);
        }
    }

    @Nullable
    private ColonyLoopingBedSoundInstance reclaimDrainingBed(
            @Nullable BlockPos buildingId,
            ResourceLocation soundId,
            SoundSource requiredSource
    ) {
        Iterator<ColonyLoopingBedSoundInstance> it = drainingBeds.iterator();
        while (it.hasNext()) {
            ColonyLoopingBedSoundInstance candidate = it.next();
            if (candidate.getSource() == requiredSource
                    && Objects.equals(candidate.getBuildingId(), buildingId)
                    && soundId.equals(candidate.getSoundId())
                    && playbackBridge.isBedActive(candidate)) {
                it.remove();
                return candidate;
            }
        }
        return null;
    }
}
