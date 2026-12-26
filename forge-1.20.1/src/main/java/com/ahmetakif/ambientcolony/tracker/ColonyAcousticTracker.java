package com.ahmetakif.ambientcolony.tracker;

import com.ahmetakif.ambientcolony.config.AmbientColonyConfig;
import com.ahmetakif.ambientcolony.model.BuildingAcousticProfile;
import com.ahmetakif.ambientcolony.model.MovementRule;
import com.ahmetakif.ambientcolony.model.SoundAnchorMode;
import com.ahmetakif.ambientcolony.model.SoundCategoryType;
import com.ahmetakif.ambientcolony.model.SoundLayer;
import com.ahmetakif.ambientcolony.registry.BuildingProfileRegistry;
import com.minecolonies.api.colony.ICitizenDataView;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.IColonyView;
import com.minecolonies.api.colony.buildings.ModBuildings;
import com.minecolonies.api.colony.buildings.views.IBuildingView;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.minecolonies.api.entity.citizen.VisibleCitizenStatus;
import com.minecolonies.api.tileentities.AbstractTileEntityColonyBuilding;
import com.minecolonies.api.util.ColonyUtils;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Tuple;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class ColonyAcousticTracker {
    private static final double BUILDING_AABB_PADDING = 1.0;
    private static final double FALLBACK_HUT_HORIZONTAL_RADIUS = 4.0;
    private static final double FALLBACK_HUT_VERTICAL_RADIUS = 3.0;
    private static final double BUILDING_PRE_CULL_MARGIN = 24.0;
    private static final long COLONY_CENTER_FALLBACK_MARGIN = 64L;
    private static final double HORIZONTAL_MOVEMENT_EPSILON = 0.015;
    private static final float WALK_ANIM_MOVEMENT_THRESHOLD = 0.05f;
    public static final double TOWN_PROXIMITY_RADIUS_BLOCKS = 48.0;
    private static final double TOWN_PROXIMITY_RADIUS_SQ = TOWN_PROXIMITY_RADIUS_BLOCKS * TOWN_PROXIMITY_RADIUS_BLOCKS;
    private static final double MIN_BED_PRE_CULL_RADIUS = 32.0;

    private static final Set<String> BED_SUPPORTED_BUILDINGS = Set.of(
            ModBuildings.TAVERN_ID,
            ModBuildings.COOK_ID,
            ModBuildings.SCHOOL_ID,
            ModBuildings.UNIVERSITY_ID,
            ModBuildings.LIBRARY_ID,
            ModBuildings.BLACKSMITH_ID,
            ModBuildings.SMELTERY_ID,
            ModBuildings.STONE_SMELTERY_ID,
            ModBuildings.GLASSBLOWER_ID,
            ModBuildings.BAKERY_ID,
            ModBuildings.KITCHEN_ID,
            ModBuildings.ALCHEMIST_ID,
            ModBuildings.DYER_ID,
            ModBuildings.BEEKEEPER_ID,
            ModBuildings.ENCHANTER_ID,
            ModBuildings.MYSTICAL_SITE_ID
    );

    private static final Set<VisibleCitizenStatus> INACTIVE_STATUSES = Set.of(
            VisibleCitizenStatus.EAT,
            VisibleCitizenStatus.HOUSE,
            VisibleCitizenStatus.RAIDED,
            VisibleCitizenStatus.MOURNING,
            VisibleCitizenStatus.BAD_WEATHER,
            VisibleCitizenStatus.SLEEP,
            VisibleCitizenStatus.SICK
    );

    public record TrackedBedBuilding(
            BlockPos buildingId,
            String registryId,
            SoundCategoryType category,
            int buildingLevel,
            BlockPos hutPos,
            int awakeOccupancy,
            int totalInsideOccupancy,
            int activeAssignedInsideCount,
            boolean hasAssignedCitizens
    ) {
        public TrackedBedBuilding {
            Objects.requireNonNull(buildingId, "buildingId must not be null");
            Objects.requireNonNull(registryId, "registryId must not be null");
            Objects.requireNonNull(category, "category must not be null");
            Objects.requireNonNull(hutPos, "hutPos must not be null");
        }
    }

    public record ColonyBedScanData(
            int totalBuiltBuildings,
            int totalColonyCitizens,
            int nearbyBuiltBuildings,
            int nearbyAwakeCitizens,
            List<TrackedBedBuilding> bedBuildings
    ) {
        public static final ColonyBedScanData EMPTY =
                new ColonyBedScanData(0, 0, 0, 0, Collections.emptyList());
    }

    private record InsideCounts(int totalInside, int awakeInside, int workingInside) {
    }

    private record ResolvedCitizen(ICitizenDataView citizen, @Nullable AbstractEntityCitizen liveEntity, Vec3 pos) {
    }

    public record BuildingInspectionContext(
            IColonyView colony,
            IBuildingView building,
            @Nullable BuildingAcousticProfile profile,
            AABB buildingAabb,
            double distanceBlocks,
            int assignedCount,
            int totalInside,
            int awakeInside,
            int workingInside,
            int activeAssignedInside,
            boolean anchorCitizenMoving,
            boolean insideBuilding
    ) {
    }

    @Nullable
    public BuildingInspectionContext inspectBuilding(
            @Nullable ClientLevel level,
            @Nullable Player player,
            BuildingProfileRegistry registry,
            int maxScanRadius
    ) {
        if (level == null || player == null) {
            return null;
        }

        BlockPos playerBlockPos = player.blockPosition();
        IColonyView colony = IColonyManager.getInstance().getClosestColonyView(level, playerBlockPos);
        if (colony == null || !isWithinColonyBounds(level, colony, playerBlockPos, maxScanRadius)) {
            return null;
        }

        Vec3 playerPos = player.position();
        Vec3 listenerPos = player.getEyePosition();
        double maxSearchDistSq = Math.pow(Math.max(maxScanRadius, 64), 2);

        IBuildingView insideMatch = null;
        AABB insideAabb = null;
        double insideDistSq = Double.MAX_VALUE;

        IBuildingView nearestMatch = null;
        AABB nearestAabb = null;
        double nearestDistSq = Double.MAX_VALUE;

        for (IBuildingView building : colony.getClientBuildingManager().getBuildings().values()) {
            if (building == null || building.isDeconstructed() || building.getBuildingLevel() < 1) {
                continue;
            }
            AABB aabb = resolveBuildingAabb(level, building);
            double distSq = aabb.getCenter().distanceToSqr(listenerPos);
            if (aabb.contains(playerPos) || aabb.contains(listenerPos)) {
                if (distSq < insideDistSq) {
                    insideDistSq = distSq;
                    insideMatch = building;
                    insideAabb = aabb;
                }
            } else if (distSq <= maxSearchDistSq && distSq < nearestDistSq) {
                nearestDistSq = distSq;
                nearestMatch = building;
                nearestAabb = aabb;
            }
        }

        boolean insideBuilding = insideMatch != null;
        IBuildingView chosen = insideBuilding ? insideMatch : nearestMatch;
        AABB chosenAabb = insideBuilding ? insideAabb : nearestAabb;
        if (chosen == null || chosenAabb == null) {
            return null;
        }

        BuildingAcousticProfile profile = registry.getProfile(chosen).orElse(null);
        boolean isMilitary = profile != null && profile.category() == SoundCategoryType.MILITARY;
        InsideCounts counts = collectInsideCounts(level, colony, chosen, chosenAabb, isMilitary, true);
        int activeAssignedInside = countActiveAssignedInside(level, colony, chosen, chosenAabb, isMilitary);
        int assignedCount = chosen.getAllAssignedCitizens().size();
        boolean anchorCitizenMoving = false;
        double distanceBlocks = Math.sqrt(chosenAabb.getCenter().distanceToSqr(listenerPos));

        if (profile != null && (profile.anchorMode() == SoundAnchorMode.WORKSITE_CITIZEN
                || profile.anchorMode() == SoundAnchorMode.ACTIVE_CITIZEN)) {
            double closestCitizenDistSq = Double.MAX_VALUE;
            Vec3 bestAnchor = null;
            for (int citizenId : chosen.getAllAssignedCitizens()) {
                ICitizenDataView citizen = colony.getCitizen(citizenId);
                if (citizen == null) {
                    continue;
                }
                AbstractEntityCitizen liveEntity = resolveCitizenEntity(level, citizen);
                if (liveEntity != null && !liveEntity.isAlive()) {
                    continue;
                }
                Vec3 citizenPos = resolveCitizenPos(citizen, liveEntity);
                if (profile.anchorMode() == SoundAnchorMode.ACTIVE_CITIZEN && !chosenAabb.contains(citizenPos)) {
                    continue;
                }
                double cDistSq = citizenPos.distanceToSqr(listenerPos);
                if (cDistSq < closestCitizenDistSq) {
                    closestCitizenDistSq = cDistSq;
                    bestAnchor = citizenPos;
                    anchorCitizenMoving = isCitizenMoving(liveEntity);
                }
            }
            if (bestAnchor != null) {
                distanceBlocks = Math.sqrt(closestCitizenDistSq);
            }
        }

        return new BuildingInspectionContext(
                colony,
                chosen,
                profile,
                chosenAabb,
                distanceBlocks,
                assignedCount,
                counts.totalInside(),
                counts.awakeInside(),
                counts.workingInside(),
                activeAssignedInside,
                anchorCitizenMoving,
                insideBuilding
        );
    }

    public static boolean isBedSupportedBuilding(String registryId) {
        return BED_SUPPORTED_BUILDINGS.contains(registryId);
    }

    public record ScanResult(
            @Nullable IColonyView colony,
            List<TrackedBuildingCandidate> candidates,
            ColonyBedScanData bedScanData
    ) {
        public static final ScanResult EMPTY =
                new ScanResult(null, Collections.emptyList(), ColonyBedScanData.EMPTY);
    }

    public ScanResult scan(
            @Nullable ClientLevel level,
            @Nullable Player player,
            BuildingProfileRegistry registry,
            int maxScanRadius,
            boolean requireActiveCitizen
    ) {
        if (level == null || player == null) {
            return ScanResult.EMPTY;
        }

        BlockPos playerBlockPos = player.blockPosition();
        IColonyView colony = IColonyManager.getInstance().getClosestColonyView(level, playerBlockPos);
        if (colony == null || !isWithinColonyBounds(level, colony, playerBlockPos, maxScanRadius)) {
            return ScanResult.EMPTY;
        }

        if (registry.isEmpty()) {
            return new ScanResult(colony, Collections.emptyList(), ColonyBedScanData.EMPTY);
        }

        Vec3 listenerPos = player.getEyePosition();
        double maxScanRadiusSq = (double) maxScanRadius * maxScanRadius;
        double preCullRadiusSq = (maxScanRadius + BUILDING_PRE_CULL_MARGIN) * (maxScanRadius + BUILDING_PRE_CULL_MARGIN);
        double bedPreCullRadius = Math.max(maxScanRadius, MIN_BED_PRE_CULL_RADIUS) + BUILDING_PRE_CULL_MARGIN;
        double bedPreCullRadiusSq = bedPreCullRadius * bedPreCullRadius;

        int totalBuiltBuildings = 0;
        int nearbyBuiltBuildings = 0;
        List<TrackedBuildingCandidate> candidates = null;
        List<TrackedBedBuilding> bedBuildings = null;

        for (IBuildingView building : colony.getClientBuildingManager().getBuildings().values()) {
            if (building == null || building.isDeconstructed() || building.getBuildingLevel() < 1) {
                continue;
            }

            totalBuiltBuildings++;
            double hutDistSq = building.getPosition().distToCenterSqr(listenerPos);
            if (hutDistSq <= TOWN_PROXIMITY_RADIUS_SQ) {
                nearbyBuiltBuildings++;
            }

            BuildingAcousticProfile profile = registry.getProfile(building).orElse(null);
            if (profile == null || AmbientColonyConfig.isBuildingDisabled(profile.buildingRegistryId())) {
                continue;
            }

            boolean withinOneShotPreCull = profile.anchorMode() == SoundAnchorMode.WORKSITE_CITIZEN
                    || hutDistSq <= preCullRadiusSq;
            boolean isBedBuilding = BED_SUPPORTED_BUILDINGS.contains(profile.buildingRegistryId())
                    && hutDistSq <= bedPreCullRadiusSq;

            if (!withinOneShotPreCull && !isBedBuilding) {
                continue;
            }

            AABB buildingAabb = resolveBuildingAabb(level, building);
            if (isBedBuilding) {
                if (bedBuildings == null) {
                    bedBuildings = new ArrayList<>();
                }
                bedBuildings.add(evaluateBedBuilding(level, colony, building, profile, buildingAabb));
            }

            if (!withinOneShotPreCull) {
                continue;
            }

            TrackedBuildingCandidate candidate = evaluateBuilding(
                    level,
                    colony,
                    building,
                    profile,
                    buildingAabb,
                    listenerPos,
                    maxScanRadiusSq,
                    requireActiveCitizen
            );

            if (candidate != null) {
                if (candidates == null) {
                    candidates = new ArrayList<>();
                }
                candidates.add(candidate);
            }
        }

        int totalColonyCitizens = colony.getCitizens().size();
        int nearbyAwakeCitizens = countNearbyAwakeCitizens(level, colony, listenerPos);
        ColonyBedScanData bedScanData = new ColonyBedScanData(
                totalBuiltBuildings,
                totalColonyCitizens,
                nearbyBuiltBuildings,
                nearbyAwakeCitizens,
                bedBuildings == null ? Collections.emptyList() : bedBuildings
        );

        return candidates == null
                ? new ScanResult(colony, Collections.emptyList(), bedScanData)
                : new ScanResult(colony, candidates, bedScanData);
    }

    private static boolean isWithinColonyBounds(
            ClientLevel level,
            IColonyView colony,
            BlockPos playerPos,
            int maxScanRadius
    ) {
        int playerChunkX = SectionPos.blockToSectionCoord(playerPos.getX());
        int playerChunkZ = SectionPos.blockToSectionCoord(playerPos.getZ());
        if (level.hasChunk(playerChunkX, playerChunkZ) && colony.isCoordInColony(level, playerPos)) {
            return true;
        }

        int chunkSpan = Math.max(1, (maxScanRadius + 15) >> 4);
        int colonyId = colony.getID();
        for (int dx = -chunkSpan; dx <= chunkSpan; dx++) {
            for (int dz = -chunkSpan; dz <= chunkSpan; dz++) {
                int cx = playerChunkX + dx;
                int cz = playerChunkZ + dz;
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(cx, cz);
                if (ColonyUtils.getOwningColony(chunk) == colonyId) {
                    return true;
                }
            }
        }

        long centerRadius = maxScanRadius + COLONY_CENTER_FALLBACK_MARGIN;
        return colony.getCenter() != null && colony.getDistanceSquared(playerPos) <= centerRadius * centerRadius;
    }

    @Nullable
    private static TrackedBuildingCandidate evaluateBuilding(
            ClientLevel level,
            IColonyView colony,
            IBuildingView building,
            BuildingAcousticProfile profile,
            AABB buildingAabb,
            Vec3 listenerPos,
            double maxScanRadiusSq,
            boolean requireActiveCitizen
    ) {
        return switch (profile.anchorMode()) {
            case ACTIVE_CITIZEN -> evaluateActiveCitizenBuilding(
                    level, colony, building, profile, buildingAabb, listenerPos, maxScanRadiusSq, requireActiveCitizen
            );
            case WORKSITE_CITIZEN -> evaluateWorksiteCitizenBuilding(
                    level, colony, building, profile, buildingAabb, listenerPos, maxScanRadiusSq, requireActiveCitizen
            );
            case BUILDING_CENTER -> evaluateBuildingCenter(
                    level, colony, building, profile, buildingAabb, listenerPos, maxScanRadiusSq, requireActiveCitizen
            );
        };
    }

    @Nullable
    private static TrackedBuildingCandidate evaluateActiveCitizenBuilding(
            ClientLevel level,
            IColonyView colony,
            IBuildingView building,
            BuildingAcousticProfile profile,
            AABB buildingAabb,
            Vec3 listenerPos,
            double maxScanRadiusSq,
            boolean requireActiveCitizen
    ) {
        if (buildingAabb.distanceToSqr(listenerPos) > maxScanRadiusSq) {
            return null;
        }

        boolean isMilitary = profile.category() == SoundCategoryType.MILITARY;
        int activeCount = 0;
        Vec3 bestAnchor = null;
        Integer bestEntityId = null;
        boolean bestMoving = false;
        double bestDistSq = Double.MAX_VALUE;

        for (int citizenId : building.getAllAssignedCitizens()) {
            ResolvedCitizen resolved = resolveCitizenInside(level, colony.getCitizen(citizenId), buildingAabb);
            if (resolved == null) {
                continue;
            }
            if (requireActiveCitizen && profile.requireWorkingStatus()
                    && !isActivelyWorking(resolved.citizen(), resolved.liveEntity(), isMilitary)) {
                continue;
            }

            activeCount++;
            double distSq = resolved.pos().distanceToSqr(listenerPos);
            if (distSq <= maxScanRadiusSq && distSq < bestDistSq) {
                bestDistSq = distSq;
                bestAnchor = resolved.pos();
                bestEntityId = resolved.liveEntity() != null ? resolved.liveEntity().getId() : null;
                bestMoving = isCitizenMoving(resolved.liveEntity());
            }
        }

        if (requireActiveCitizen && activeCount < profile.minOccupancy()) {
            return null;
        }

        return finalizeCitizenCandidate(
                building,
                profile,
                buildingAabb,
                listenerPos,
                maxScanRadiusSq,
                requireActiveCitizen,
                activeCount,
                bestAnchor,
                bestDistSq,
                bestEntityId,
                bestMoving
        );
    }

    @Nullable
    private static TrackedBuildingCandidate evaluateWorksiteCitizenBuilding(
            ClientLevel level,
            IColonyView colony,
            IBuildingView building,
            BuildingAcousticProfile profile,
            AABB buildingAabb,
            Vec3 listenerPos,
            double maxScanRadiusSq,
            boolean requireActiveCitizen
    ) {
        boolean isMilitary = profile.category() == SoundCategoryType.MILITARY;
        MovementRule requiredMovement = inferUniformMovementRule(profile);

        int activeCount = 0;
        Vec3 bestAnchor = null;
        Integer bestEntityId = null;
        boolean bestMoving = false;
        double bestDistSq = Double.MAX_VALUE;

        for (int citizenId : building.getAllAssignedCitizens()) {
            ICitizenDataView citizen = colony.getCitizen(citizenId);
            if (citizen == null) {
                continue;
            }

            AbstractEntityCitizen liveEntity = resolveCitizenEntity(level, citizen);
            if (liveEntity != null && !liveEntity.isAlive()) {
                continue;
            }

            if (requireActiveCitizen && profile.requireWorkingStatus() && !isActivelyWorking(citizen, liveEntity, isMilitary)) {
                continue;
            }

            Vec3 citizenPos = resolveCitizenPos(citizen, liveEntity);
            double distSq = citizenPos.distanceToSqr(listenerPos);
            if (distSq > maxScanRadiusSq) {
                continue;
            }

            boolean moving = isCitizenMoving(liveEntity);
            if (requireActiveCitizen && !matchesMovementRule(requiredMovement, moving)) {
                continue;
            }

            activeCount++;
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                bestAnchor = citizenPos;
                bestEntityId = liveEntity != null ? liveEntity.getId() : null;
                bestMoving = moving;
            }
        }

        if (requireActiveCitizen && activeCount < Math.max(1, profile.minOccupancy())) {
            return null;
        }

        return finalizeCitizenCandidate(
                building,
                profile,
                buildingAabb,
                listenerPos,
                maxScanRadiusSq,
                requireActiveCitizen,
                activeCount,
                bestAnchor,
                bestDistSq,
                bestEntityId,
                bestMoving
        );
    }

    @Nullable
    private static TrackedBuildingCandidate finalizeCitizenCandidate(
            IBuildingView building,
            BuildingAcousticProfile profile,
            AABB buildingAabb,
            Vec3 listenerPos,
            double maxScanRadiusSq,
            boolean requireActiveCitizen,
            int activeCount,
            @Nullable Vec3 bestAnchor,
            double bestDistSq,
            @Nullable Integer bestEntityId,
            boolean bestMoving
    ) {
        if (bestAnchor == null) {
            if (requireActiveCitizen) {
                return null;
            }
            bestAnchor = buildingAabb.getCenter();
            bestDistSq = bestAnchor.distanceToSqr(listenerPos);
            if (bestDistSq > maxScanRadiusSq) {
                return null;
            }
        }

        return new TrackedBuildingCandidate(
                building.getID(),
                profile,
                building.getBuildingLevel(),
                activeCount,
                bestAnchor,
                bestDistSq,
                bestEntityId,
                bestMoving
        );
    }

    @Nullable
    private static TrackedBuildingCandidate evaluateBuildingCenter(
            ClientLevel level,
            IColonyView colony,
            IBuildingView building,
            BuildingAcousticProfile profile,
            AABB buildingAabb,
            Vec3 listenerPos,
            double maxScanRadiusSq,
            boolean requireActiveCitizen
    ) {
        Vec3 center = buildingAabb.getCenter();
        double distSq = center.distanceToSqr(listenerPos);
        if (distSq > maxScanRadiusSq) {
            return null;
        }

        InsideCounts counts = collectInsideCounts(level, colony, building, buildingAabb, profile.category() == SoundCategoryType.MILITARY, false);
        int occupancy = (requireActiveCitizen && profile.requireWorkingStatus())
                ? counts.workingInside()
                : counts.totalInside();
        if (requireActiveCitizen && occupancy < profile.minOccupancy()) {
            boolean allowOccupiedHome = ModBuildings.HOME_ID.equals(profile.buildingRegistryId())
                    && hasAssignedResident(colony, building);
            if (!allowOccupiedHome) {
                return null;
            }
        }

        return new TrackedBuildingCandidate(
                building.getID(),
                profile,
                building.getBuildingLevel(),
                occupancy,
                center,
                distSq,
                null
        );
    }

    private static boolean hasAssignedResident(IColonyView colony, IBuildingView building) {
        for (int citizenId : building.getAllAssignedCitizens()) {
            if (colony.getCitizen(citizenId) != null) {
                return true;
            }
        }
        return false;
    }

    private static TrackedBedBuilding evaluateBedBuilding(
            ClientLevel level,
            IColonyView colony,
            IBuildingView building,
            BuildingAcousticProfile profile,
            AABB buildingAabb
    ) {
        boolean isMilitary = profile.category() == SoundCategoryType.MILITARY;
        InsideCounts counts = collectInsideCounts(level, colony, building, buildingAabb, isMilitary, true);
        int activeAssignedInside = countActiveAssignedInside(level, colony, building, buildingAabb, isMilitary);
        return new TrackedBedBuilding(
                building.getID(),
                profile.buildingRegistryId(),
                profile.category(),
                building.getBuildingLevel(),
                building.getPosition(),
                counts.awakeInside(),
                counts.totalInside(),
                activeAssignedInside,
                !building.getAllAssignedCitizens().isEmpty()
        );
    }

    private static int countActiveAssignedInside(
            ClientLevel level,
            IColonyView colony,
            IBuildingView building,
            AABB buildingAabb,
            boolean isMilitary
    ) {
        int active = 0;
        for (int citizenId : building.getAllAssignedCitizens()) {
            ResolvedCitizen resolved = resolveCitizenInside(level, colony.getCitizen(citizenId), buildingAabb);
            if (resolved != null && isActivelyWorking(resolved.citizen(), resolved.liveEntity(), isMilitary)) {
                active++;
            }
        }
        return active;
    }

    private static int countNearbyAwakeCitizens(
            ClientLevel level,
            IColonyView colony,
            Vec3 listenerPos
    ) {
        int count = 0;
        for (ICitizenDataView citizen : colony.getCitizens().values()) {
            if (citizen == null) {
                continue;
            }
            AbstractEntityCitizen liveEntity = resolveCitizenEntity(level, citizen);
            if (!isCitizenAwake(citizen, liveEntity)) {
                continue;
            }
            Vec3 pos = resolveCitizenPos(citizen, liveEntity);
            if (pos.distanceToSqr(listenerPos) <= TOWN_PROXIMITY_RADIUS_SQ) {
                count++;
            }
        }
        return count;
    }

    private static InsideCounts collectInsideCounts(
            ClientLevel level,
            IColonyView colony,
            IBuildingView building,
            AABB buildingAabb,
            boolean isMilitary,
            boolean includeVisitorsAlways
    ) {
        int totalInside = 0;
        int awakeInside = 0;
        int workingInside = 0;
        Set<Integer> countedEntityIds = null;

        for (ICitizenDataView citizen : colony.getCitizens().values()) {
            ResolvedCitizen resolved = resolveCitizenInside(level, citizen, buildingAabb);
            if (resolved == null) {
                continue;
            }

            totalInside++;
            if (isCitizenAwake(resolved.citizen(), resolved.liveEntity())) {
                awakeInside++;
            }
            if (isActivelyWorking(resolved.citizen(), resolved.liveEntity(), isMilitary)) {
                workingInside++;
            }
            if (resolved.liveEntity() != null) {
                if (countedEntityIds == null) {
                    countedEntityIds = new HashSet<>();
                }
                countedEntityIds.add(resolved.liveEntity().getId());
            }
        }

        // Loaded colony visitors (e.g., Tavern visitors) are omitted from colony.getCitizens().
        if ((includeVisitorsAlways || !isMilitary) && level.isLoaded(building.getPosition())) {
            int colonyId = colony.getID();
            for (AbstractEntityCitizen entity : level.getEntitiesOfClass(AbstractEntityCitizen.class, buildingAabb)) {
                if (!entity.isAlive() || entity.getEntityData().get(AbstractEntityCitizen.DATA_COLONY_ID) != colonyId) {
                    continue;
                }
                if (countedEntityIds != null && countedEntityIds.contains(entity.getId())) {
                    continue;
                }
                totalInside++;
                if (!entity.isSleeping()) {
                    awakeInside++;
                }
            }
        }

        return new InsideCounts(totalInside, awakeInside, workingInside);
    }

    private static boolean isCitizenAwake(ICitizenDataView citizen, @Nullable AbstractEntityCitizen liveEntity) {
        if (liveEntity != null && (!liveEntity.isAlive() || liveEntity.isSleeping())) {
            return false;
        }
        return citizen.getVisibleStatus() != VisibleCitizenStatus.SLEEP;
    }

    private static AABB resolveBuildingAabb(ClientLevel level, IBuildingView building) {
        BlockPos hutPos = building.getPosition();
        if (level.isLoaded(hutPos)) {
            BlockEntity blockEntity = level.getBlockEntity(hutPos);
            if (blockEntity instanceof AbstractTileEntityColonyBuilding colonyTile) {
                Tuple<BlockPos, BlockPos> corners = colonyTile.getInWorldCorners();
                if (corners != null && (!corners.getA().equals(hutPos) || !corners.getB().equals(hutPos))) {
                    return encapsulatingFullBlocks(corners.getA(), corners.getB()).inflate(BUILDING_AABB_PADDING);
                }
            }
        }

        return encapsulatingFullBlocks(hutPos, hutPos)
                .inflate(FALLBACK_HUT_HORIZONTAL_RADIUS, FALLBACK_HUT_VERTICAL_RADIUS, FALLBACK_HUT_HORIZONTAL_RADIUS);
    }

    private static AABB encapsulatingFullBlocks(BlockPos a, BlockPos b) {
        return new AABB(
                Math.min(a.getX(), b.getX()),
                Math.min(a.getY(), b.getY()),
                Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1.0,
                Math.max(a.getY(), b.getY()) + 1.0,
                Math.max(a.getZ(), b.getZ()) + 1.0
        );
    }

    @Nullable
    private static ResolvedCitizen resolveCitizenInside(
            ClientLevel level,
            @Nullable ICitizenDataView citizen,
            AABB buildingAabb
    ) {
        if (citizen == null) {
            return null;
        }
        AbstractEntityCitizen liveEntity = resolveCitizenEntity(level, citizen);
        if (liveEntity != null && !liveEntity.isAlive()) {
            return null;
        }
        Vec3 pos = resolveCitizenPos(citizen, liveEntity);
        if (!buildingAabb.contains(pos)) {
            return null;
        }
        return new ResolvedCitizen(citizen, liveEntity, pos);
    }

    @Nullable
    private static AbstractEntityCitizen resolveCitizenEntity(ClientLevel level, ICitizenDataView citizen) {
        int entityId = citizen.getEntityId();
        if (entityId <= 0) {
            return null;
        }
        Entity entity = level.getEntity(entityId);
        return entity instanceof AbstractEntityCitizen citizenEntity ? citizenEntity : null;
    }

    private static Vec3 resolveCitizenPos(ICitizenDataView citizen, @Nullable AbstractEntityCitizen liveEntity) {
        if (liveEntity != null) {
            return liveEntity.position();
        }
        return Vec3.atCenterOf(citizen.getPosition());
    }

    private static boolean isCitizenMoving(@Nullable AbstractEntityCitizen liveEntity) {
        if (liveEntity == null) {
            return false;
        }
        double horizontalDelta = Math.hypot(liveEntity.getX() - liveEntity.xo, liveEntity.getZ() - liveEntity.zo);
        return horizontalDelta > HORIZONTAL_MOVEMENT_EPSILON || liveEntity.walkAnimation.speed() > WALK_ANIM_MOVEMENT_THRESHOLD;
    }

    private static MovementRule inferUniformMovementRule(BuildingAcousticProfile profile) {
        MovementRule common = null;
        for (SoundLayer layer : profile.layers()) {
            MovementRule rule = layer.movementRule();
            if (rule == MovementRule.ANY) {
                return MovementRule.ANY;
            }
            if (common == null) {
                common = rule;
            } else if (common != rule) {
                return MovementRule.ANY;
            }
        }
        return common == null ? MovementRule.ANY : common;
    }

    private static boolean matchesMovementRule(MovementRule rule, boolean citizenMoving) {
        return switch (rule) {
            case ANY -> true;
            case STATIONARY_ONLY -> !citizenMoving;
            case MOVING_ONLY -> citizenMoving;
        };
    }

    private static boolean isActivelyWorking(
            ICitizenDataView citizen,
            @Nullable AbstractEntityCitizen liveEntity,
            boolean isMilitaryProfile
    ) {
        if (citizen.isPaused() || citizen.isSick()) {
            return false;
        }
        if (liveEntity != null && (!liveEntity.isAlive() || liveEntity.isSleeping())) {
            return false;
        }
        VisibleCitizenStatus status = citizen.getVisibleStatus();
        if (status == null) {
            return false;
        }
        if (status == VisibleCitizenStatus.RAIDED) {
            return isMilitaryProfile;
        }
        return !INACTIVE_STATUSES.contains(status);
    }
}
